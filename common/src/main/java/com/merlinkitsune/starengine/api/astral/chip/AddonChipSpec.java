package com.merlinkitsune.starengine.api.astral.chip;

import com.merlinkitsune.starengine.api.content.chip.ChipCategory;
import com.merlinkitsune.starengine.api.content.chip.ChipSchool;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

/**
 * Full registration specification for an addon chip item.
 *
 * <p>Uses a namespaced string ID ({@code "namespace:path"}) instead of {@code ResourceLocation}
 * or {@code Identifier} so shared sources compile across Forge 1.20.1, NeoForge 1.21.1 and NeoForge 26.1.2.
 *
 * @param itemId          namespaced item ID ({@code "ns:path"})
 * @param item            lazy supplier for the registered chip {@link Item}
 * @param tier            chip rarity tier ({@code 1}=rare, {@code 2}=epic, {@code 3}=legendary)
 * @param school          chip school
 * @param category        chip category
 * @param advanced        whether this chip belongs to the advanced pool
 * @param shopIconTexture optional icon texture path; null or blank defaults to
 *                        {@code "<ns>:textures/gui/chip_shop/chips/<path>.png"}
 * @param equipScope      who may equip this chip (owner, maid/companion, or both)
 * @param equipPredicate  optional extra runtime equip check evaluated after {@code equipScope} (nullable)
 * @param price           shop price (>= 0)
 * @param weight          shop roll weight (>= 0; 0 disables rolling)
 */
public record AddonChipSpec(
        String itemId,
        Supplier<Item> item,
        int tier,
        ChipSchool school,
        ChipCategory category,
        boolean advanced,
        String shopIconTexture,
        ChipEquipScope equipScope,
        Predicate<LivingEntity> equipPredicate,
        int price,
        int weight
) {
    private static final Pattern NAMESPACED_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

    public AddonChipSpec {
        if (itemId == null || !NAMESPACED_ID.matcher(itemId).matches()) {
            throw new IllegalArgumentException("Expected namespaced itemId 'ns:path': " + itemId);
        }
        Objects.requireNonNull(item, "item");
        if (tier < 1 || tier > 3) {
            throw new IllegalArgumentException("tier must be in 1..3: " + tier);
        }
        Objects.requireNonNull(school, "school");
        Objects.requireNonNull(category, "category");
        if (shopIconTexture == null || shopIconTexture.isBlank()) {
            int colon = itemId.indexOf(':');
            String ns = itemId.substring(0, colon);
            String path = itemId.substring(colon + 1);
            shopIconTexture = ns + ":textures/gui/chip_shop/chips/" + path + ".png";
        }
        Objects.requireNonNull(equipScope, "equipScope");
        if (price < 0) {
            throw new IllegalArgumentException("price must be >= 0: " + price);
        }
        if (weight < 0) {
            throw new IllegalArgumentException("weight must be >= 0: " + weight);
        }
    }

    /**
     * Checks whether {@code holder} satisfies both {@link #equipScope()} and the optional
     * {@link #equipPredicate()}. Returns {@code false} for {@code null}.
     */
    public boolean canEquip(LivingEntity holder) {
        if (holder == null) {
            return false;
        }
        boolean allowedByScope = holder instanceof Player ? equipScope.allowsOwner() : equipScope.allowsMaid();
        if (!allowedByScope) {
            return false;
        }
        return equipPredicate == null || equipPredicate.test(holder);
    }
}
