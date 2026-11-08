package com.merlinkitsune.starengine.fabric.mixin.ducks;

import java.util.Collection;
import net.minecraft.world.entity.item.ItemEntity;

/**
 * {@code Entity#spawnAtLocation} 的掉落捕获窗口（duck 接口）。
 *
 * <p>实现由 {@code EntityFabricMixin} 注入；窗口期内 {@code spawnAtLocation} 只把生成的
 * {@link ItemEntity} 塞进这里、不直接放进世界，等死亡掉落收集结束再统一派发
 * {@code LivingDropsCallback}。
 */
public interface CapturedDrops {
    /** 开始/结束捕获窗口：传 {@code null} 表示关闭窗口。 */
    void starengine$acceptCapturedDrops(Collection<ItemEntity> drops);

    /** 当前捕获列表；不在窗口期时为 {@code null}。 */
    Collection<ItemEntity> starengine$getCapturedDrops();
}
