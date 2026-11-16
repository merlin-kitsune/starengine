package com.merlinkitsune.starengine.api.event.v1.entity.living;

import com.merlinkitsune.starengine.api.event.core.EventInvoker;
import com.merlinkitsune.starengine.api.event.core.EventResult;
import java.util.Collection;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;

/**
 * 实体死亡掉落收集完成、尚未真正放进世界时触发。
 *
 * <p>{@code drops} 是可修改的捕获列表（{@code Entity#spawnAtLocation} 在掉落收集窗口内不会直接
 * 调 {@code Level#addFreshEntity}）；返回 {@link EventResult#PASS} 才由库统一放行到世界，
 * 其余结果（{@code ALLOW / DENY / INTERRUPT}）一律丢弃整批掉落。
 */
@FunctionalInterface
public interface LivingDropsCallback {
    /** 全局唯一实例，监听器在这里注册。 */
    EventInvoker<LivingDropsCallback> EVENT = new EventInvoker<>();

    EventResult onLivingDrops(LivingEntity entity, DamageSource damageSource, Collection<ItemEntity> drops,
                              int lootingLevel, boolean recentlyHit);

    /** 按注册顺序派发，第一个中断事件链的结果即最终结果。 */
    static EventResult fire(LivingEntity entity, DamageSource damageSource, Collection<ItemEntity> drops,
                            int lootingLevel, boolean recentlyHit) {
        EventResult[] result = {EventResult.PASS};
        EVENT.post(listener -> {
            if (result[0].isPass()) {
                result[0] = listener.onLivingDrops(entity, damageSource, drops, lootingLevel, recentlyHit);
            }
        });
        return result[0];
    }
}
