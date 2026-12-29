package com.merlinkitsune.starengine.api.astral.anvil;

import java.util.Objects;
import net.minecraft.world.item.ItemStack;

/**
 * Display entry for JEI / recipe viewers describing an addon Astral Anvil upgrade path.
 *
 * <p>All {@link ItemStack} fields are defensively copied on construction and access.
 */
public record AnvilJeiEntry(
        ItemStack input,
        ItemStack firstMaterial,
        ItemStack secondMaterial,
        ItemStack output,
        int xpCost,
        int starCoinCost,
        String descriptionKey
) {
    public AnvilJeiEntry {
        input = copyOrEmpty(Objects.requireNonNull(input, "input"));
        firstMaterial = copyOrEmpty(Objects.requireNonNull(firstMaterial, "firstMaterial"));
        secondMaterial = copyOrEmpty(Objects.requireNonNull(secondMaterial, "secondMaterial"));
        output = copyOrEmpty(Objects.requireNonNull(output, "output"));
        if (xpCost < 0) {
            throw new IllegalArgumentException("xpCost must be >= 0: " + xpCost);
        }
        if (starCoinCost < 0) {
            throw new IllegalArgumentException("starCoinCost must be >= 0: " + starCoinCost);
        }
        if (descriptionKey != null && descriptionKey.isBlank()) {
            descriptionKey = null;
        }
    }

    @Override
    public ItemStack input() {
        return copyOrEmpty(input);
    }

    @Override
    public ItemStack firstMaterial() {
        return copyOrEmpty(firstMaterial);
    }

    @Override
    public ItemStack secondMaterial() {
        return copyOrEmpty(secondMaterial);
    }

    @Override
    public ItemStack output() {
        return copyOrEmpty(output);
    }

    private static ItemStack copyOrEmpty(ItemStack stack) {
        return stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
    }
}
