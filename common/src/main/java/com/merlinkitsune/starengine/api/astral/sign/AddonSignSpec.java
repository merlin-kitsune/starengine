package com.merlinkitsune.starengine.api.astral.sign;

import com.merlinkitsune.starengine.api.astral.EntityActions;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Full registration specification for an addon sign item.
 *
 * <p>Optional callbacks ({@code levelReward}, {@code potentialDescriptions}, {@code onUnequip})
 * may be {@code null} and are normalized to safe empty / no-op callbacks.
 *
 * @param itemId                namespaced item ID ({@code "ns:path"})
 * @param item                  lazy supplier for the registered sign {@link Item}
 * @param school                sign school name (non-blank)
 * @param activeCooldownTicks   base active skill cooldown in ticks (>= 0)
 * @param ability               targeting and range descriptor for the active skill
 * @param preview               non-mutating active skill readiness check
 * @param activate              active skill execution callback
 * @param levelReward           optional LV1..LV6 reward lookup (stack, level) -&gt; optional reward
 * @param awakenable            whether this sign supports potential awakening at max level
 * @param potentialDescriptions optional tooltip lines describing potential awakening effects
 * @param onUnequip             optional cleanup callback invoked when the sign is unequipped
 */
public record AddonSignSpec(
        String itemId,
        Supplier<Item> item,
        String school,
        int activeCooldownTicks,
        EntityActions.Ability ability,
        EntityActions.ActionCallback preview,
        EntityActions.ActionCallback activate,
        BiFunction<ItemStack, Integer, Optional<AddonSignReward>> levelReward,
        boolean awakenable,
        Function<ItemStack, List<Component>> potentialDescriptions,
        BiConsumer<LivingEntity, ItemStack> onUnequip
) {
    private static final Pattern NAMESPACED_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private static final BiFunction<ItemStack, Integer, Optional<AddonSignReward>> NO_REWARD =
            (stack, level) -> Optional.empty();
    private static final Function<ItemStack, List<Component>> NO_DESCRIPTIONS =
            stack -> List.of();
    private static final BiConsumer<LivingEntity, ItemStack> NO_UNEQUIP =
            (holder, stack) -> {};

    public AddonSignSpec {
        if (itemId == null || !NAMESPACED_ID.matcher(itemId).matches()) {
            throw new IllegalArgumentException("Expected namespaced itemId 'ns:path': " + itemId);
        }
        Objects.requireNonNull(item, "item");
        if (school == null || school.isBlank()) {
            throw new IllegalArgumentException("school must not be blank");
        }
        if (activeCooldownTicks < 0) {
            throw new IllegalArgumentException("activeCooldownTicks must be >= 0: " + activeCooldownTicks);
        }
        Objects.requireNonNull(ability, "ability");
        Objects.requireNonNull(preview, "preview");
        Objects.requireNonNull(activate, "activate");
        levelReward = levelReward == null ? NO_REWARD : levelReward;
        potentialDescriptions = potentialDescriptions == null ? NO_DESCRIPTIONS : potentialDescriptions;
        onUnequip = onUnequip == null ? NO_UNEQUIP : onUnequip;
    }
}
