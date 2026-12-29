package com.merlinkitsune.starengine.api.astral.card;

import com.merlinkitsune.starengine.api.astral.EntityActions;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import net.minecraft.world.item.Item;

/**
 * Registration specification for an addon effect card.
 *
 * <p>On a committed execution ({@link EntityActions.Result#committed()}), the host consumes one unit
 * from the live stack; {@code execute} must not shrink the stack itself.
 *
 * @param itemId            namespaced item ID ({@code "ns:path"})
 * @param item              lazy supplier for the registered card {@link Item}
 * @param aim               targeting mode required to cast the card
 * @param cooldownTicks     cooldown applied after execution (>= 0)
 * @param consumesRoundPlay whether using this card consumes a slot in the actor's card cycle
 * @param preview           non-mutating readiness check
 * @param execute           execution callback invoked after host revalidation
 */
public record AddonEffectCardSpec(
        String itemId,
        Supplier<Item> item,
        EntityActions.Aim aim,
        int cooldownTicks,
        boolean consumesRoundPlay,
        EntityActions.ActionCallback preview,
        EntityActions.ActionCallback execute
) {
    private static final Pattern NAMESPACED_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

    public AddonEffectCardSpec {
        if (itemId == null || !NAMESPACED_ID.matcher(itemId).matches()) {
            throw new IllegalArgumentException("Expected namespaced itemId 'ns:path': " + itemId);
        }
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(aim, "aim");
        if (cooldownTicks < 0) {
            throw new IllegalArgumentException("cooldownTicks must be >= 0: " + cooldownTicks);
        }
        Objects.requireNonNull(preview, "preview");
        Objects.requireNonNull(execute, "execute");
    }
}
