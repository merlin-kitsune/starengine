package com.merlinkitsune.starengine.api.astral.anvil;

import java.util.List;
import java.util.Optional;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Custom upgrade handler for the Astral Anvil.
 *
 * <p>Register during common setup via {@code AstralDiceApi.registerAnvilUpgrade(id, handler)}.
 */
public interface AnvilUpgradeHandler {

    /** Returns {@code true} when this handler handles upgrades for the given input stack. */
    boolean matchesInput(ItemStack input);

    /**
     * Computes a non-mutating upgrade preview for the given input and material slots.
     * Return {@link Optional#empty()} if this handler produces neither output nor hint.
     */
    Optional<AnvilUpgradePreview> preview(
            Player player, ItemStack input, ItemStack firstMaterial, ItemStack secondMaterial);

    /**
     * Invoked on the server after costs are validated and the upgrade result is committed.
     * Handlers must not duplicate input or material deductions already described by the preview.
     */
    default void commit(
            Player player, ItemStack input, ItemStack firstMaterial, ItemStack secondMaterial, ItemStack output) {
    }

    /** Returns immutable JEI / recipe viewer entries describing this handler's upgrade paths. */
    default List<AnvilJeiEntry> jeiEntries() {
        return List.of();
    }
}
