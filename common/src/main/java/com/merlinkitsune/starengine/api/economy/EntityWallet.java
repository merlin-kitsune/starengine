package com.merlinkitsune.starengine.api.economy;

import net.minecraft.world.entity.LivingEntity;

/**
 * 单个实体（玩家或受支持的生物/假人）的钱包视图。
 *
 * <p>实现必须是短时操作：读余额不改变状态；扣款在余额不足时必须返回 {@code false} 且不改动状态。
 * 本接口不定义货币物品，也不负责客户端同步。
 */
public interface EntityWallet {
    boolean isAvailable(LivingEntity holder);

    long balance(LivingEntity holder);

    boolean withdraw(LivingEntity holder, long amount);

    boolean deposit(LivingEntity holder, long amount);
}
