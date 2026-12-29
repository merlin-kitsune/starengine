package com.merlinkitsune.starengine.api.astral.anvil;

import java.util.Objects;
import net.minecraft.world.item.ItemStack;

/**
 * Result of previewing an addon Astral Anvil upgrade.
 *
 * @param output              output stack (defensively copied; EMPTY when materials are insufficient)
 * @param xpCost              experience level cost (>= 0)
 * @param starCoinCost        star coin value deducted from wallet/coins (>= 0)
 * @param firstMaterialCount  units consumed from the first material slot (>= 0)
 * @param secondMaterialCount units consumed from the second material slot (>= 0)
 * @param hintKey             optional translation key shown as a status hint (nullable; blank normalized to null)
 */
public record AnvilUpgradePreview(
        ItemStack output,
        int xpCost,
        int starCoinCost,
        int firstMaterialCount,
        int secondMaterialCount,
        String hintKey
) {
    public AnvilUpgradePreview {
        output = copyOrEmpty(Objects.requireNonNull(output, "output"));
        if (xpCost < 0) {
            throw new IllegalArgumentException("xpCost must be >= 0: " + xpCost);
        }
        if (starCoinCost < 0) {
            throw new IllegalArgumentException("starCoinCost must be >= 0: " + starCoinCost);
        }
        if (firstMaterialCount < 0) {
            throw new IllegalArgumentException("firstMaterialCount must be >= 0: " + firstMaterialCount);
        }
        if (secondMaterialCount < 0) {
            throw new IllegalArgumentException("secondMaterialCount must be >= 0: " + secondMaterialCount);
        }
        if (hintKey != null && hintKey.isBlank()) {
            hintKey = null;
        }
    }

    @Override
    public ItemStack output() {
        return copyOrEmpty(output);
    }

    public boolean hasOutput() {
        return !output.isEmpty();
    }

    /** Convenience factory for a hint-only preview with no craftable output. */
    public static AnvilUpgradePreview hint(String hintKey) {
        return new AnvilUpgradePreview(ItemStack.EMPTY, 0, 0, 0, 0, hintKey);
    }

    private static ItemStack copyOrEmpty(ItemStack stack) {
        return stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
    }
}
