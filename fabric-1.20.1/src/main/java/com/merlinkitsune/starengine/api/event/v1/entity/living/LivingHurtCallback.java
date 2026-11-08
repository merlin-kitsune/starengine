package com.merlinkitsune.starengine.api.event.v1.entity.living;

import com.merlinkitsune.starengine.api.event.core.EventInvoker;
import com.merlinkitsune.starengine.api.event.core.EventResult;
import com.merlinkitsune.starengine.api.event.core.MutableFloat;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * 实体即将真正受到伤害（{@code LivingEntity#actuallyHurt} 入参）时触发。
 *
 * <p>语义对齐 Forge {@code LivingDamageEvent}：{@code amount} 是**入参**伤害值，
 * 监听器可以改写它；返回 {@link EventResult#INTERRUPT} 表示取消这次伤害（等价于 Forge 的 cancel）。
 */
@FunctionalInterface
public interface LivingHurtCallback {
    /** 全局唯一实例，监听器在这里注册。 */
    EventInvoker<LivingHurtCallback> EVENT = new EventInvoker<>();

    EventResult onLivingHurt(LivingEntity entity, DamageSource damageSource, MutableFloat amount);

    /**
     * 按注册顺序派发，**第一个**中断事件链的结果即最终结果。
     *
     * <p>与 Puzzles 的 {@code EventInvoker}（Fabric {@code Event}）一致：非 {@link EventResult#PASS}
     * 的返回值会短路，后续监听器不再收到本次事件。
     */
    static EventResult fire(LivingEntity entity, DamageSource damageSource, MutableFloat amount) {
        EventResult[] result = {EventResult.PASS};
        EVENT.post(listener -> {
            if (result[0].isPass()) {
                result[0] = listener.onLivingHurt(entity, damageSource, amount);
            }
        });
        return result[0];
    }
}
