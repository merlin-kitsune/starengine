package com.merlinkitsune.starengine.api.astral.research;

import com.merlinkitsune.starengine.api.astral.AstralDiceApi;
import com.merlinkitsune.starengine.api.astral.ResearchAccess.Ingredient;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * Namespaced addon research in a held community terminal with its flash slot empty.
 * Register the project and its tasks and rewards together via {@link AstralDiceApi#registerResearchProject}.
 * IDs are save keys. Never repurpose one for unrelated content. Labels are translation keys.
 * No per-player methods may be called off the server thread.
 */
public interface ResearchProjects {
    int MAX_TASKS = 32;
    int MAX_COSTS = 16;
    int MAX_REWARDS = 16;
    int MAX_KEY = 160;

    /** Prerequisites reference earlier task IDs. A zero goal means a material-only task.
     * Set crafted for automatic crafting progress, or leave it empty and report actual gameplay with advance.
     * Costs are paid together by SUBMIT after the counter reaches the goal.
     */
    record Task(String id, String nameKey, String descriptionKey, int goal, Optional<Item> crafted,
                List<String> prerequisites, List<Ingredient> costs) {
        public Task {
            localId(id);
            key(nameKey);
            key(descriptionKey);
            Objects.requireNonNull(crafted);
            if (crafted.isPresent() && crafted.get().getDefaultInstance().isEmpty())
                throw new IllegalArgumentException("An empty item cannot be crafted");
            prerequisites = List.copyOf(prerequisites);
            costs = List.copyOf(costs);
            if (goal < 0 || goal == 0 && (costs.isEmpty() || crafted.isPresent()))
                throw new IllegalArgumentException("Task needs a positive goal or a material bill");
            if (costs.size() > MAX_COSTS || costs.stream().map(Ingredient::item).distinct().count() != costs.size())
                throw new IllegalArgumentException("Oversized bill or duplicate item");
            long slots = 0;
            for (var cost : costs) {
                ItemStack stack = cost.item().getDefaultInstance();
                if (stack.isEmpty() || stack.getMaxStackSize() <= 0)
                    throw new IllegalArgumentException("Empty or invalid material");
                int limit = Math.min(64, stack.getMaxStackSize());
                slots += (cost.count() + (long) limit - 1) / limit;
            }
            if (slots > 36) throw new IllegalArgumentException("Material bill cannot fit in 36 inventory slots");
            if (prerequisites.stream().distinct().count() != prerequisites.size())
                throw new IllegalArgumentException("Duplicate prerequisite");
        }

        public Task(String id, String nameKey, String descriptionKey, int goal) {
            this(id, nameKey, descriptionKey, goal, Optional.empty(), List.of(), List.of());
        }
    }

    /**
     * Item components are preserved. Each permission is a namespaced addon entitlement shared with
     * the player's registered companions. Built-in licences remain under the normal pack policy.
     * Preflight checks all items together. An inventory shortage or a locked chip leaves the entire claim pending.
     */
    record Reward(String id, String nameKey, List<ItemStack> items, List<String> permissions) {
        public Reward {
            localId(id);
            key(nameKey);
            permissions = List.copyOf(permissions);
            permissions.forEach(ResearchProjects::qualified);
            if (permissions.size() > MAX_REWARDS || items.size() > 36 || items.isEmpty() && permissions.isEmpty())
                throw new IllegalArgumentException("Empty or oversized reward");
            if (items.stream().anyMatch(stack -> stack.isEmpty() || stack.getCount() > stack.getMaxStackSize()))
                throw new IllegalArgumentException("Invalid reward stack");
            items = items.stream().map(ItemStack::copy).toList();
        }

        @Override public List<ItemStack> items() { return items.stream().map(ItemStack::copy).toList(); }
    }

    /** Project, task and reward order is for display only. Persistent progress is keyed by ID. */
    record Project(String id, String nameKey, String descriptionKey, List<Task> tasks, List<Reward> rewards) {
        public Project {
            qualified(id);
            key(nameKey);
            key(descriptionKey);
            tasks = List.copyOf(tasks);
            rewards = List.copyOf(rewards);
            if (tasks.isEmpty() || tasks.size() > MAX_TASKS || rewards.isEmpty() || rewards.size() > MAX_REWARDS)
                throw new IllegalArgumentException("Invalid task or reward count");
            var known = new HashSet<String>();
            for (var task : tasks) {
                if (!known.containsAll(task.prerequisites()) || !known.add(task.id()))
                    throw new IllegalArgumentException("Duplicate, cyclic or unknown task: " + task.id());
            }
            if (rewards.stream().map(Reward::id).distinct().count() != rewards.size())
                throw new IllegalArgumentException("Duplicate reward");
            if (rewards.stream().flatMap(r -> r.items().stream()).count() > 36)
                throw new IllegalArgumentException("Reward bundle exceeds 36 stacks");
            var grants = new HashSet<String>();
            for (Reward reward : rewards) for (String permission : reward.permissions()) {
                if (!grants.add(permission)) throw new IllegalArgumentException("Duplicate permission: " + permission);
            }
        }
    }

    record Progress(String task, int count, int goal, boolean available, boolean complete) {}
    record State(String project, boolean accepted, boolean claimed, List<Progress> tasks) {
        public State { tasks = List.copyOf(tasks); }
        public boolean ready() { return accepted && !claimed && tasks.stream().allMatch(Progress::complete); }
    }
    record Change(ServerPlayer player, State before, State after) {}
    record Receipt(ServerPlayer player, String project, List<String> rewards, List<String> permissions) {
        public Receipt {
            rewards = List.copyOf(rewards);
            permissions = List.copyOf(permissions);
        }
    }

    /** Fixed registry, sorted by project ID. The returned list is immutable. */
    List<Project> projects();
    Optional<Project> project(String id);
    /** Unknown or temporarily absent addon projects are never erased. */
    Optional<State> state(ServerPlayer player, String project);
    /** Credit one real occurrence once. Returns the actual increase, zero for inactive or locked tasks.
     * Automatic crafting tasks cannot also be incremented manually.
     */
    int advance(ServerPlayer player, String project, String task, int amount);
    /** Resolves the live holder's current online owner without borrowing their equipment. */
    boolean permitted(LivingEntity holder, String permission);
    /** Post-commit notifications only. No initial callback. Use state() to read an existing save. */
    Runnable observe(Consumer<Change> listener);
    /** Delivered once per successful bundle, after the durable receipt and inventory mutation. */
    Runnable onClaim(Consumer<Receipt> listener);

    private static void qualified(String id) {
        if (id == null || id.length() > MAX_KEY || !Pattern.matches("[a-z0-9_.-]+:[a-z0-9_./-]+", id)
                || id.startsWith("minecraft:") || id.startsWith("astral_dice:") || id.startsWith("starengine:"))
            throw new IllegalArgumentException("Expected an addon namespace: " + id);
    }

    private static void localId(String id) {
        if (id == null || !Pattern.matches("[a-z0-9_./-]{1,80}", id))
            throw new IllegalArgumentException("Invalid task or reward ID: " + id);
    }

    private static void key(String key) {
        if (key == null || key.length() > MAX_KEY || !Pattern.matches("[A-Za-z0-9_.:/-]+", key))
            throw new IllegalArgumentException("Expected a translation key: " + key);
    }
}
