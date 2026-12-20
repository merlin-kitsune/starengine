package com.merlinkitsune.starengine.api.combat;

import com.merlinkitsune.starengine.combat.PartyRelations;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;

/**
 * 伤害和选敌须传入观察者，才能区分玩家和随从的友方、中立及敌对关系。
 * 只有目标时按生物自身判定，治疗等功能效果牌可单独使用 {@link #isHostileMob}。
 */
public final class HostileTargets {
    private HostileTargets() {
    }

    /** 额外敌对判定:消费方实现的「某实体应当视为敌对目标」判定体。 */
    @FunctionalInterface
    public interface ExtraHostileProbe {
        /**
         * @param target 待判定实体(可能为 {@code null};实现方应容忍并返回 {@code false})
         * @return 该实体是否应当被额外视为敌对目标
         */
        boolean isHostile(Entity target);
    }

    /** 未注入时的默认语义:不额外认定任何实体为敌对。 */
    private static volatile ExtraHostileProbe extraHostileProbe = target -> false;

    /**
     * 注入「额外敌对判定」(消费方启动时调用一次)。
     *
     * <p>传 {@code null} 等价于恢复默认(不额外认定任何实体)。重复调用以最后一次为准。
     */
    public static void installExtraHostileProbe(ExtraHostileProbe probe) {
        extraHostileProbe = (probe != null) ? probe : target -> false;
    }

    private static boolean isTamedPet(Entity entity) {
        return entity instanceof TamableAnimal tamable && tamable.isTame();
    }

    // 羊驼等可驯服生物不会实现 NeutralMob。按行为识别，避开不同 MC 版本的类路径差异。
    private static boolean isAngerableTamedMount(Entity entity) {
        if (!(entity instanceof Mob mob)) return false;
        if (!(entity instanceof OwnableEntity ownable) || ownable.getOwner() != null) return false;
        if (isTamedPet(entity)) return false;
        return mob.getTarget() != null || mob.getLastHurtByMob() != null;
    }

    public static boolean isHostile(Entity entity) {
        if (entity == null) return false;
        if (entity instanceof Enemy) return true;
        if (entity instanceof NeutralMob && !isTamedPet(entity)) return true;
        if (isAngerableTamedMount(entity)) return true;
        return extraHostileProbe.isHostile(entity);
    }

    /** 原版敌对生物标志，不包含仅可被激怒的中立生物。 */
    public static boolean isHostileMob(Entity entity) {
        return entity instanceof Enemy;
    }

    public static boolean isHostile(Entity viewer, Entity target) {
        Boolean resolved = PartyRelations.playerHostility(viewer, target);
        return resolved != null ? resolved : isHostile(target);
    }
}
