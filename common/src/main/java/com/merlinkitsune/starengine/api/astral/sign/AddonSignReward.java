package com.merlinkitsune.starengine.api.astral.sign;

import java.util.Objects;

/**
 * Reward descriptor for an addon sign upgrade level (typically LV1..LV6).
 *
 * @param level          sign level this reward applies to (>= 1)
 * @param descriptionKey optional translation key describing this level's reward (nullable; blank normalized to null)
 * @param attackBonus    flat attack power bonus contributed at this level (must be finite)
 * @param defenseBonus   flat defense power bonus contributed at this level (must be finite)
 * @param extraChipSlots additional chip slots granted at this level (>= 0)
 * @param extraRefreshes extra chip shop refreshes granted on dice upgrade (>= 0)
 */
public record AddonSignReward(
        int level,
        String descriptionKey,
        double attackBonus,
        double defenseBonus,
        int extraChipSlots,
        int extraRefreshes
) {
    public AddonSignReward {
        if (level < 1) {
            throw new IllegalArgumentException("level must be >= 1: " + level);
        }
        if (descriptionKey != null && descriptionKey.isBlank()) {
            descriptionKey = null;
        }
        if (!Double.isFinite(attackBonus) || !Double.isFinite(defenseBonus)) {
            throw new IllegalArgumentException("stat bonuses must be finite");
        }
        if (extraChipSlots < 0) {
            throw new IllegalArgumentException("extraChipSlots must be >= 0: " + extraChipSlots);
        }
        if (extraRefreshes < 0) {
            throw new IllegalArgumentException("extraRefreshes must be >= 0: " + extraRefreshes);
        }
    }

    /** Convenience factory for a sign level reward represented solely by a translation key. */
    public static AddonSignReward described(int level, String descriptionKey) {
        return new AddonSignReward(level, Objects.requireNonNull(descriptionKey, "descriptionKey"), 0.0, 0.0, 0, 0);
    }
}
