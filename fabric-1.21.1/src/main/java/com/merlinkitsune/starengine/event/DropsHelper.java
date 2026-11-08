package com.merlinkitsune.starengine.event;

import com.merlinkitsune.starengine.api.event.core.EventResult;
import com.merlinkitsune.starengine.api.event.v1.entity.living.LivingDropsCallback;
import java.util.Collection;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;

/**
 * 死亡掉落派发辅助（对应 Puzzles 的 {@code FabricEventImplHelper#tryOnLivingDrops}）。
 */
public final class DropsHelper {

    private DropsHelper() {
    }

    /**
     * 取出当前捕获表并派发 {@link LivingDropsCallback}；只有 {@code PASS} 才把整批掉落写回世界。
     *
     * @return 是否有捕获表（没有则不派发）
     */
    public static boolean tryOnLivingDrops(LivingEntity entity, DamageSource damageSource, int lastHurtByPlayerTime) {
        Collection<ItemEntity> drops = ((CapturedDropsEntity) entity).starengine$acceptCapturedDrops(null);
        if (drops == null) {
            return false;
        }
        EventResult result = EventPoster.post(LivingDropsCallback.EVENT,
                callback -> callback.onLivingDrops(entity, damageSource, drops, lastHurtByPlayerTime > 0),
                EventResult.PASS);
        if (result.isPass()) {
            for (ItemEntity drop : drops) {
                entity.level().addFreshEntity(drop);
            }
        }
        return true;
    }
}
