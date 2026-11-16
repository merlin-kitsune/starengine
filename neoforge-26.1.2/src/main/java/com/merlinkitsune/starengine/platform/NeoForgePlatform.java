package com.merlinkitsune.starengine.platform;

import com.merlinkitsune.starengine.economy.EconomyStorage;
import com.merlinkitsune.starengine.economy.NeoForgeEconomyStorage;

/**
 * NeoForge 平台工厂实现。
 */
public final class NeoForgePlatform implements StarEnginePlatform {
    @Override
    public String id() {
        return "neoforge";
    }

    @Override
    public EconomyStorage economyStorage() {
        return new NeoForgeEconomyStorage();
    }
}
