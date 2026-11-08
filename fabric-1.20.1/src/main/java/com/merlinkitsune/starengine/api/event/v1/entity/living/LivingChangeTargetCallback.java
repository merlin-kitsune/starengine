package com.merlinkitsune.starengine.api.event.v1.entity.living;

import com.merlinkitsune.starengine.api.event.core.DefaultedValue;
import com.merlinkitsune.starengine.api.event.core.EventInvoker;
import com.merlinkitsune.starengine.api.event.core.EventResult;
import net.minecraft.world.entity.LivingEntity;

/**
 * 生物将要改变攻击目标时触发。
 *
 * <p>{@code newTarget} 的**默认值**就是原版打算设置的目标；监听器可以 {@code accept} 改写它。
 * 返回 {@link EventResult#INTERRUPT} 表示不改变目标（保持 {@code Mob#getTarget()} 的旧值）。
 */
@FunctionalInterface
public interface LivingChangeTargetCallback {
    /** 全局唯一实例，监听器在这里注册。 */
    EventInvoker<LivingChangeTargetCallback> EVENT = new EventInvoker<>();

    EventResult onLivingChangeTarget(LivingEntity entity, DefaultedValue<LivingEntity> newTarget);

    /** 按注册顺序派发，第一个中断事件链的结果即最终结果。 */
    static EventResult fire(LivingEntity entity, DefaultedValue<LivingEntity> newTarget) {
        EventResult[] result = {EventResult.PASS};
        EVENT.post(listener -> {
            if (result[0].isPass()) {
                result[0] = listener.onLivingChangeTarget(entity, newTarget);
            }
        });
        return result[0];
    }
}
