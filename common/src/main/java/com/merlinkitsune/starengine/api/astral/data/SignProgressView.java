package com.merlinkitsune.starengine.api.astral.data;

/** Stored sign level and the next Astral Anvil upgrade, if one is available. */
public record SignProgressView(int level, int maxLevel, UpgradeCost nextUpgrade) {
    /** Reaching the required level grants eligibility for a separate awakening. */
    public boolean potentialEligible() {
        return this.level >= this.maxLevel;
    }

    /** Fixed payment for the next level. The additional material is a namespaced item ID. */
    public record UpgradeCost(int experienceLevels, int starCoins, String catalystItemId, int catalystCount) {
    }
}
