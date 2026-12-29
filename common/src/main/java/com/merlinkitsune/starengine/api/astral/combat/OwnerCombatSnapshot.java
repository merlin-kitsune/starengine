package com.merlinkitsune.starengine.api.astral.combat;

/**
 * Snapshot of an owner's non-base combat bonuses for single-direction companion mirroring.
 *
 * @param attackBonus       extra attack power excluding base hand/weapon and dice rolls
 * @param defenseBonus      extra defense power excluding equipped armor/toughness base
 * @param damageMultiplier  multiplicative outgoing damage factor (&gt;= 1.0)
 * @param extraDamage       flat extra damage points
 * @param moveSpeedAddTotal non-base movement speed multiplier increment (&gt;= 0.0, e.g. 0.2 = +20%)
 */
public record OwnerCombatSnapshot(
        int attackBonus,
        int defenseBonus,
        double damageMultiplier,
        int extraDamage,
        double moveSpeedAddTotal
) {
    public static final OwnerCombatSnapshot EMPTY = new OwnerCombatSnapshot(0, 0, 1.0D, 0, 0.0D);

    public OwnerCombatSnapshot {
        if (attackBonus < 0) attackBonus = 0;
        if (defenseBonus < 0) defenseBonus = 0;
        if (!Double.isFinite(damageMultiplier) || damageMultiplier < 1.0D) damageMultiplier = 1.0D;
        if (extraDamage < 0) extraDamage = 0;
        if (!Double.isFinite(moveSpeedAddTotal) || moveSpeedAddTotal < 0.0D) moveSpeedAddTotal = 0.0D;
    }
}
