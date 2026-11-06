package com.merlinkitsune.starengine.geckolib;

import net.minecraft.core.registries.Registries;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.registries.DeferredRegister;
import com.merlinkitsune.starengine.geckolib.network.GeckoLibNetworkingNeoForge;

public final class GeckoLib {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS_REGISTER = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, GeckoLibConstants.MODID);

    public static void init(IEventBus modBus) {
        GeckoLibNetworkingNeoForge.init(modBus);
        DATA_COMPONENTS_REGISTER.register(modBus);
        GeckoLibConstants.init();

        if (FMLEnvironment.dist == Dist.CLIENT)
            GeckoLibClient.init();
    }
}
