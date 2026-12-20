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

    /** 服务端按会话创建时的设置决定是否允许选择自己。 */
    public static boolean matches(TargetType type, Player selector, LivingEntity target, boolean allowSelf) {
        if (allowSelf && target != null && target == selector) return !target.isSpectator();
        return matches(type, selector, target);
    }
}
