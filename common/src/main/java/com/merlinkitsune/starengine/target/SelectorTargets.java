package com.merlinkitsune.starengine.target;

import com.merlinkitsune.starengine.api.combat.HostileTargets;
import com.merlinkitsune.starengine.combat.PartyRelations;
import com.merlinkitsune.starengine.api.target.TargetType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** 客户端瞄准、高亮和服务端确认共用的选择规则。 */
public final class SelectorTargets {
    private SelectorTargets() {}

    public static boolean matches(TargetType type, Player selector, LivingEntity target) {
        if (type == null || target == null || target.isSpectator()
                || (selector != null && selector.isSpectator())) return false;
        // 伤害类选择器包含可激怒的生物，治疗等辅助选择器只排除原版敌对生物。
        if (type == TargetType.ENEMY) return HostileTargets.isHostile(target);
        if (type == TargetType.NON_HOSTILE && PartyRelations.principalId(target) == null) {
            return !HostileTargets.isHostileMob(target);
        }
        return type.matches(selector, target);
    }

    /**
     * As in player sessions, explicit self targeting is an alternative to the ordinary
     * target predicate. For example, a skill may accept a player or its own non-player caster.
     * Callers must still enforce the action’s damage, range and visibility checks.
     */
    public static boolean matchesEntity(TargetType type, LivingEntity selector, LivingEntity target, boolean allowSelf) {
        if (type == null || selector == null || target == null || selector.isSpectator() || target.isSpectator())
            return false;
        if (selector == target) return allowSelf;
        if (selector instanceof Player player) return matches(type, player, target);
        // Only these predicates depend on the selector's party. The rest inspect the target alone.
        return switch (type) {
            case NON_HOSTILE -> PartyRelations.principalId(target) == null
                    ? !HostileTargets.isHostileMob(target)
                    : !Boolean.TRUE.equals(PartyRelations.playerHostility(selector, target));
            case ENEMY_OR_RIVAL -> PartyRelations.isHostileTo(selector, target);
            case CREATURE_OR_RIVAL -> PartyRelations.principalId(target) != null
                    ? !PartyRelations.isSameTeam(selector, target)
                    : com.merlinkitsune.starengine.combat.CreatureTargets.isCreatureTarget(target);
            case ENEMY -> HostileTargets.isHostile(target);
            case PLAYER, LIVING, CREATURE, PLAYER_OR_REGISTERED -> type.matches(null, target);
        };
    }

    /** 服务端按会话创建时的设置决定是否允许选择自己。 */
    public static boolean matches(TargetType type, Player selector, LivingEntity target, boolean allowSelf) {
        if (allowSelf && target != null && target == selector) return !target.isSpectator();
        return matches(type, selector, target);
    }
}
