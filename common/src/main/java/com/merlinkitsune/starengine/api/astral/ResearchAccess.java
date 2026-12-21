package com.merlinkitsune.starengine.api.astral;

import com.merlinkitsune.starengine.api.astral.research.ResearchProjects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * The community terminal's normal, server-authoritative workflow. Topic IDs and task keys
 * are stable. Observations and snapshots contain no mutable inventory or journal references.
 * Administrative overrides remain separate in {@link PackAccess}.
 */
public interface ResearchAccess {
    record Ingredient(Item item, int count) {
        public Ingredient {
            Objects.requireNonNull(item);
            if (count < 1) throw new IllegalArgumentException("Empty cost");
        }
    }

    /** prerequisite is a zero-based task index or -1. Task zero needs a craft count AND a bill. */
    record Task(String key, String titleKey, int goal, int prerequisite, Map<String, Integer> requirements) {
        public Task {
            if (titleKey == null || !titleKey.endsWith(".name") || titleKey.length() <= ".name".length())
                throw new IllegalArgumentException("Expected a built-in task translation key ending in .name");
            requirements = Map.copyOf(requirements);
        }
        private String sibling(String suffix) {
            return titleKey.substring(0, titleKey.length() - ".name".length()) + suffix;
        }
        public String kindKey() { return sibling(".kind"); }
        public String replyKey() { return sibling(".reply"); }
    }

    record Topic(String id, Item flash, String nameKey, List<Task> tasks, List<Ingredient> bill) {
        public Topic {
            tasks = List.copyOf(tasks);
            bill = List.copyOf(bill);
        }
        public String titleKey() { return "terminal.astral_dice." + id + ".title"; }
        public String schoolKey() { return "terminal.astral_dice." + id + ".school"; }
    }

    /** order contains zero-based task indices in completion order. recording is -1 when inactive. */
    record State(PackAccess.Progress progress, boolean terminalAllowed, boolean seen,
                 int readMask, List<Integer> order, int recording, boolean deferred,
                 Map<String, Integer> details, List<Integer> inventory) {
        public State {
            order = List.copyOf(order);
            details = Map.copyOf(details);
            inventory = List.copyOf(inventory);
        }
    }

    enum Permission { EMPTY, UNRESTRICTED, ALLOWED, LOCKED, OWNER_UNAVAILABLE }
    record Eligibility(String required, Permission permission) {
        public boolean allowed() {
            return permission == Permission.UNRESTRICTED || permission == Permission.ALLOWED;
        }
    }

    /** Addon-defined projects, independent of the five built-in licence bits. */
    ResearchProjects projects();
    List<Topic> topics();
    Optional<Topic> topic(String id);
    State state(ServerPlayer player, String topic);
    /** Uses the holder's current registered owner, even with no dice. Never grants a licence. */
    Eligibility eligibility(LivingEntity holder, ItemStack stack);

    enum Action { INSTALL, EJECT, SEEN, ACCEPT, READ, SUBMIT, REQUEST, CONFIRM, RECORD, RECEIVE, SKIP, LOCK_TARGET }
    /**
     * The expected topic is mandatory, including the installed topic for EJECT.
     * The index is the inventory slot for INSTALL, job for READ
     * or current recording line for RECORD. For addon projects, SUBMIT takes a zero-based task
     * index. Use ACCEPT, SUBMIT, REQUEST then CONFIRM without a built-in flash. Other actions use -1.
     */
    record Request(Action action, String topic, int index) {
        public Request {
            Objects.requireNonNull(action);
            Objects.requireNonNull(topic);
        }
        public Request(Action action, String topic) { this(action, topic, -1); }
    }

    enum Result {
        OK, INVALID, STALE, PAUSED, UNAVAILABLE, NOT_ACCEPTED, ALREADY_DONE, PREREQUISITE,
        INCOMPLETE, MISSING_ITEMS, INVENTORY_FULL, CONFIRMATION_REQUIRED, NO_TARGET, LOCKED_REWARD;
        public boolean success() { return this == OK; }
    }

    /** Short-lived, server-thread only. Tied to this player, hand, held stack and menu lifetime. */
    interface Session extends AutoCloseable {
        Optional<String> installed();
        /** A synchronous notification cannot re-enter the session. Revalidate on the next tick. */
        Result perform(Request request);
        /** Releases the confirmation and invalidates the handle, leaving inventory and progress intact. */
        @Override void close();
    }
    Optional<Session> open(ServerPlayer player, InteractionHand hand);

    /** Report actual addon gameplay once. Do not repeat vanilla events already observed by the host. */
    void crafted(ServerPlayer player, ItemStack result);
    void signUsed(ServerPlayer player, ItemStack sign);
    void effectCardUsed(ServerPlayer player);
    void killed(ServerPlayer player, LivingEntity victim, net.minecraft.world.damagesource.DamageSource damage);
    void absorbed(ServerPlayer player, net.minecraft.world.entity.Mob target);
    void traded(ServerPlayer player, LivingEntity merchant, net.minecraft.world.item.trading.MerchantOffer offer);

    /** Report a real crop or ore interaction with the server state immediately before removal or after placement. */
    enum BlockAction { PLANTED, HARVESTED, ORE_PLACED, ORE_MINED }
    void block(ServerPlayer player, BlockAction action, BlockPos pos, BlockState state);
    void newborn(ServerPlayer player, Mob first, Mob second, AgeableMob child);
    /**
     * Report one persistent container belonging to the currently open menu. Report separate
     * inventories individually. For a double chest, pass the block container that generated
     * the loot, not the combined view. Collection is checked when the menu closes.
     */
    void openedLoot(ServerPlayer player, Container container, boolean generated);

    /** Compact journal observations exclude inventory churn and clocks. The first sample has no before value. */
    record Journal(PackAccess.Progress progress, boolean seen, int readMask, int recording, boolean deferred,
                   Map<String, Integer> details) {
        public Journal { details = Map.copyOf(details); }
    }
    record Change(ServerPlayer player, String topic, Journal before, Journal after) {}
    /** Idempotent unsubscribe. No grant, revoke or other side effects are implied by an observation. */
    Runnable observe(Consumer<Change> listener);
}
