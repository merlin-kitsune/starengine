package com.merlinkitsune.starengine.api.economy;

import com.merlinkitsune.starengine.economy.StarEngineEconomy;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * 玩家钱包：直接委托 {@link StarEngineEconomy} 的账本。
 */
public final class PlayerWallet implements EntityWallet {
    public static final PlayerWallet INSTANCE = new PlayerWallet();

    private PlayerWallet() {
    }

    @Override
    public boolean isAvailable(LivingEntity holder) {
        return holder instanceof Player && StarEngineEconomy.isAvailable();
    }

    @Override
    public long balance(LivingEntity holder) {
        return holder instanceof Player ? StarEngineEconomy.getBalance((Player) holder) : 0L;
    }

    @Override
    public boolean withdraw(LivingEntity holder, long amount) {
        return holder instanceof Player && StarEngineEconomy.withdraw((Player) holder, amount);
    }

    @Override
    public boolean deposit(LivingEntity holder, long amount) {
        return holder instanceof Player && StarEngineEconomy.deposit((Player) holder, amount);
    }
}
