package com.merlinkitsune.starengine.api.astral.shop;

import java.util.Objects;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import net.minecraft.world.item.Item;

/**
 * Registration specification for an addon card offered in the Astral Dice Card Shop.
 *
 * @param itemId       namespaced item ID ({@code "ns:path"})
 * @param item         lazy supplier for the registered card {@link Item}
 * @param weight       shop selection weight (>= 0; 0 disables rolling)
 * @param combat       {@code true} for combat cards, {@code false} for effect cards
 * @param minStarLevel minimum dice star level required for this offer to appear (>= 0)
 */
public record AddonCardShopSpec(
        String itemId,
        Supplier<Item> item,
        int weight,
        boolean combat,
        int minStarLevel
) {
    private static final Pattern NAMESPACED_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

    public AddonCardShopSpec {
        if (itemId == null || !NAMESPACED_ID.matcher(itemId).matches()) {
            throw new IllegalArgumentException("Expected namespaced itemId 'ns:path': " + itemId);
        }
        Objects.requireNonNull(item, "item");
        if (weight < 0) {
            throw new IllegalArgumentException("weight must be >= 0: " + weight);
        }
        if (minStarLevel < 0) {
            throw new IllegalArgumentException("minStarLevel must be >= 0: " + minStarLevel);
        }
    }
}
