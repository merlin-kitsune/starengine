package com.merlinkitsune.starengine.api.astral.shop;

import java.util.List;

/**
 * Immutable settings for the Astral Dice Chip Shop.
 *
 * @param qualityByStar quality weights in order for dice with zero to three stars
 * @param schoolBonusPerChip weight added per equipped chip of the candidate's school
 * @param categoryMultiplier weight of the last purchased category in the first offer slot
 * @param laterSlotDecay retained fraction of the category adjustment in subsequent offer slots
 */
public record ChipShopRollSettings(List<QualityWeights> qualityByStar, double schoolBonusPerChip,
                                   double categoryMultiplier, double laterSlotDecay) {
    public static final ChipShopRollSettings DEFAULT = new ChipShopRollSettings(
            List.of(new QualityWeights(0.60, 0.37, 0.03),
                    new QualityWeights(0.60, 0.37, 0.03),
                    new QualityWeights(0.40, 0.45, 0.15),
                    new QualityWeights(0.25, 0.50, 0.25)),
            0.60, 2.0, 0.25);

    public ChipShopRollSettings {
        qualityByStar = List.copyOf(qualityByStar);
        if (qualityByStar.size() != 4) {
            throw new IllegalArgumentException("Chip Shop quality weights require one row for each of 0 to 3 stars");
        }
        if (!Double.isFinite(schoolBonusPerChip) || schoolBonusPerChip < 0
                || !Double.isFinite(categoryMultiplier) || categoryMultiplier <= 0
                || !Double.isFinite(laterSlotDecay) || laterSlotDecay < 0 || laterSlotDecay > 1) {
            throw new IllegalArgumentException("Invalid Chip Shop weight coefficients");
        }

        // A candidate and the total of a Java-sized pool must both have finite weights.
        double maxSchoolWeight = 1.0 + schoolBonusPerChip * Integer.MAX_VALUE;
        double maxCategoryWeight = Math.max(1.0, categoryMultiplier);
        if (!Double.isFinite(maxSchoolWeight * maxCategoryWeight * Integer.MAX_VALUE)) {
            throw new IllegalArgumentException("Chip Shop weight coefficients are too large");
        }
    }

    public double schoolWeight(int equippedSameSchool) {
        return 1.0 + schoolBonusPerChip * Math.max(0, equippedSameSchool);
    }

    public double categoryWeight(int slot, boolean matchesLastCategory) {
        if (!matchesLastCategory) {
            return 1.0;
        }
        if (slot <= 0) {
            return categoryMultiplier;
        }
        return (1.0 - laterSlotDecay) + categoryMultiplier * laterSlotDecay;
    }

    /** Relative weights. Zero disables the corresponding quality for this star level. */
    public record QualityWeights(double rare, double epic, double legendary) {
        public QualityWeights {
            double total = rare + epic + legendary;
            if (!Double.isFinite(total) || total <= 0 || rare < 0 || epic < 0 || legendary < 0) {
                throw new IllegalArgumentException("Chip Shop quality weights must be finite, nonnegative and not all zero");
            }
        }

        /** Returns the weight for quality 1 (rare), 2 (epic) or 3 (legendary). */
        public double weight(int quality) {
            return switch (quality) {
                case 1 -> rare;
                case 2 -> epic;
                case 3 -> legendary;
                default -> throw new IllegalArgumentException("Unsupported Chip Shop quality: " + quality);
            };
        }
    }
}
