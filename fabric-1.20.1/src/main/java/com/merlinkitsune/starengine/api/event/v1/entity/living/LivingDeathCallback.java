package com.merlinkitsune.starengine.api.event.v1.entity.living;

import com.merlinkitsune.starengine.api.event.core.EventInvoker;
import com.merlinkitsune.starengine.api.event.core.EventResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * 实体死亡时触发（{@code LivingEntity#die} / {@code Player#die} / {@code ServerPlayer#die} 三处注入）。
 *
 * <p>返回 {@link EventResult#INTERRUPT} 表示取消这次死亡（等价于 Forge {@code LivingDeathEvent} 的 cancel）。
 */
@FunctionalInterface
public interface LivingDeathCallback {
    /** 全局唯一实例，监听器在这里注册。 */
    EventInvoker<LivingDeathCallback> EVENT = new EventInvoker<>();

    EventResult onLivingDeath(LivingEntity entity, DamageSource damageSource);

    /** 按注册顺序派发，第一个中断事件链的结果即最终结果。 */
    static EventResult fire(LivingEntity entity, DamageSource damageSource) {
        EventResult[] result = {EventResult.PASS};
        EVENT.post(listener -> {
            if (result[0].isPass()) {
                result[0] = listener.onLivingDeath(entity, damageSource);
            }
        });
        return result[0];
    }
}
