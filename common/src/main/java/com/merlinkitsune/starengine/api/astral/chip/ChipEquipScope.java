package com.merlinkitsune.starengine.api.astral.chip;

/**
 * Equip scope for a registered addon chip: player owner, non-player companion (e.g. maid), or both.
 */
public enum ChipEquipScope {
    OWNER_ONLY,
    MAID_ONLY,
    BOTH;

    /** Whether a player owner is permitted to equip a chip with this scope. */
    public boolean allowsOwner() {
        return this == OWNER_ONLY || this == BOTH;
    }

    /** Whether a non-player companion (e.g. maid) is permitted to equip a chip with this scope. */
    public boolean allowsMaid() {
        return this == MAID_ONLY || this == BOTH;
    }
}
