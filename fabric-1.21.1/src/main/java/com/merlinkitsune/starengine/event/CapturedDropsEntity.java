package com.merlinkitsune.starengine.event;

import java.util.Collection;
import net.minecraft.world.entity.item.ItemEntity;
import org.jetbrains.annotations.Nullable;

/**
 * 由 {@code EntityMixin} 挂到 {@code net.minecraft.world.entity.Entity} 上的 duck 接口：捕获死亡掉落。
 *
 * <p>{@link #starengine$acceptCapturedDrops} 是"换入并返回旧值"的语义：传 {@code null} 即取出并清空当前捕获表。
 */
public interface CapturedDropsEntity {

    @Nullable
    Collection<ItemEntity> starengine$acceptCapturedDrops(@Nullable Collection<ItemEntity> capturedDrops);

    @Nullable
    Collection<ItemEntity> starengine$getCapturedDrops();
}
