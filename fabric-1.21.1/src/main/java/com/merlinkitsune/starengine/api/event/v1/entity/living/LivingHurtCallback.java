package com.merlinkitsune.starengine.api.event.v1.entity.living;

import com.merlinkitsune.starengine.api.event.core.EventInvoker;
import com.merlinkitsune.starengine.api.event.core.EventResult;
import com.merlinkitsune.starengine.api.event.core.MutableFloat;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * 活体受伤回调（镜像 Puzzles 21.1.66 {@code fuzs.puzzleslib.api.event.v1.entity.living.LivingHurtCallback}）。
 *
 * <p>在 {@code LivingEntity#actuallyHurt} 的 HEAD、{@code isInvulnerableTo} 早退之后、吸收/护甲结算之前派发。
 * {@code INTERRUPT} 会取消本次伤害；对 {@code amount} 的修改写回原方法的形参。
 */
@FunctionalInterface
public interface LivingHurtCallback {

    EventInvoker<LivingHurtCallback> EVENT = new EventInvoker<>();

    EventResult onLivingHurt(LivingEntity entity, DamageSource damageSource, MutableFloat amount);
}
