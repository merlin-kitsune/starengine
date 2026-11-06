package com.merlinkitsune.starengine.geckolib;

import com.merlinkitsune.starengine.geckolib.service.GeckoLibNetworking;

/**
 * Main GeckoLib entrypoint
 */
public final class GeckoLib {
    public static void init() {
        GeckoLibConstants.init();
        GeckoLibNetworking.init();
    }
}
