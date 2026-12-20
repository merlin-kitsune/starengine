package com.merlinkitsune.starengine.event;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;

/** 消费方移除自身管理的效果时使用此通道，外部清除拦截器根据内部标志放行。 */
public final class ModEffectRemoval {
    private static final ThreadLocal<Boolean> INTERNAL = new ThreadLocal<>();

    private ModEffectRemoval() {
    }

    /** 是否为内部移除(供效果移除拦截器放行) */
    public static boolean isInternal() {
        return Boolean.TRUE.equals(INTERNAL.get());
    }

    public static void remove(LivingEntity entity, Holder<MobEffect> effect) {
        if (entity == null) return;
        boolean previous = isInternal();
        INTERNAL.set(true);
        try {
            entity.removeEffect(effect);
        } finally {
            if (!previous) INTERNAL.remove();
        }
    }
}
