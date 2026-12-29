package com.merlinkitsune.starengine.api.astral.card;

import com.merlinkitsune.starengine.api.astral.combat.DiceBattleView;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import java.util.regex.Pattern;
import net.minecraft.world.item.Item;

/**
 * Registration specification for an addon combat card.
 *
 * @param typeId      stable card type identifier stored in equipped dice data
 * @param itemId      namespaced item ID ({@code "ns:path"})
 * @param item        lazy supplier for the registered card {@link Item}
 * @param defense     {@code true} for defense cards, {@code false} for attack cards
 * @param defaultUses default durability uses when installed (> 0)
 * @param cost        card slot cost when installed (>= 0)
 * @param roller      computes the card's bonus/roll value from a read-only {@link DiceBattleView}
 */
public record AddonCombatCardSpec(
        String typeId,
        String itemId,
        Supplier<Item> item,
        boolean defense,
        int defaultUses,
        int cost,
        ToIntFunction<DiceBattleView> roller
) {
    private static final Pattern NAMESPACED_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

    public AddonCombatCardSpec {
        if (typeId == null || typeId.isBlank()) {
            throw new IllegalArgumentException("typeId must not be blank");
        }
        if (itemId == null || !NAMESPACED_ID.matcher(itemId).matches()) {
            throw new IllegalArgumentException("Expected namespaced itemId 'ns:path': " + itemId);
        }
        Objects.requireNonNull(item, "item");
        if (defaultUses <= 0) {
            throw new IllegalArgumentException("defaultUses must be > 0: " + defaultUses);
        }
        if (cost < 0) {
            throw new IllegalArgumentException("cost must be >= 0: " + cost);
        }
        Objects.requireNonNull(roller, "roller");
    }
}
