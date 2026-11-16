package com.merlinkitsune.starengine.platform;

import com.merlinkitsune.starengine.economy.EconomyStorage;
import com.merlinkitsune.starengine.economy.FabricEconomyStorage;

/**
 * Fabric 平台工厂实现。
 */
public final class FabricPlatform implements StarEnginePlatform {
    @Override
    public String id() {
        return "fabric";
    }

    @Override
    public EconomyStorage economyStorage() {
        return new FabricEconomyStorage();
    }
}
