package com.merlinkitsune.starengine.api.event.v1.entity.living;

import com.merlinkitsune.starengine.api.event.core.EventInvoker;
import com.merlinkitsune.starengine.api.event.core.EventResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * 活体死亡回调（镜像 Puzzles 21.1.66 {@code LivingDeathCallback}）。
 *
 * <p>在 {@code LivingEntity#die} 的 HEAD 派发；{@code INTERRUPT} 会取消本次 die（1.21.1 为 HEAD，不是 1.20.1 的
 * gameEvent AFTER）。
 */
@FunctionalInterface
public interface LivingDeathCallback {

    EventInvoker<LivingDeathCallback> EVENT = new EventInvoker<>();

    EventResult onLivingDeath(LivingEntity entity, DamageSource damageSource);
}
