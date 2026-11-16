package com.merlinkitsune.starengine.platform;

import com.merlinkitsune.starengine.economy.EconomyStorage;
import com.merlinkitsune.starengine.economy.ForgeEconomyStorage;

/**
 * Forge 平台工厂实现。
 */
public final class ForgePlatform implements StarEnginePlatform {
    @Override
    public String id() {
        return "forge";
    }

    @Override
    public EconomyStorage economyStorage() {
        return new ForgeEconomyStorage();
    }
}
