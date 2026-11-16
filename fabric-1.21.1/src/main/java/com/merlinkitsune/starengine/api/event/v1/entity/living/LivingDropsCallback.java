package com.merlinkitsune.starengine.api.event.v1.entity.living;

import com.merlinkitsune.starengine.api.event.core.EventInvoker;
import com.merlinkitsune.starengine.api.event.core.EventResult;
import java.util.Collection;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;

/**
 * 活体死亡掉落回调（镜像 Puzzles 21.1.66 {@code LivingDropsCallback}）。
 *
 * <p>1.21.1 已删除 {@code lootingLevel} 形参，改为 {@code boolean recentlyHit}（由 {@code lastHurtByPlayerTime > 0}
 * 推导）。只有返回 {@code PASS} 时捕获整批掉落才会写回世界，其余结果丢弃整批。
 */
@FunctionalInterface
public interface LivingDropsCallback {

    EventInvoker<LivingDropsCallback> EVENT = new EventInvoker<>();

    EventResult onLivingDrops(LivingEntity entity, DamageSource damageSource, Collection<ItemEntity> drops, boolean recentlyHit);
}
