package com.merlinkitsune.starengine.api.event.v1.entity.living;

import com.merlinkitsune.starengine.api.event.core.DefaultedValue;
import com.merlinkitsune.starengine.api.event.core.EventInvoker;
import com.merlinkitsune.starengine.api.event.core.EventResult;
import net.minecraft.world.entity.LivingEntity;

/**
 * 活体切换攻击目标回调（镜像 Puzzles 21.1.66 {@code LivingChangeTargetCallback}）。
 *
 * <p>在 {@code Mob#setTarget} 与 {@code StartAttacking} 的 lambda 两处派发；{@code INTERRUPT} 表示保持旧目标。
 */
@FunctionalInterface
public interface LivingChangeTargetCallback {

    EventInvoker<LivingChangeTargetCallback> EVENT = new EventInvoker<>();

    EventResult onLivingChangeTarget(LivingEntity entity, DefaultedValue<LivingEntity> newTarget);
}
