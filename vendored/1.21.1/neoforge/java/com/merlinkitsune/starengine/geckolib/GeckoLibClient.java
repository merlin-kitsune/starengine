package com.merlinkitsune.starengine.geckolib;

import com.merlinkitsune.starengine.geckolib.cache.GeckoLibCache;

/**
 * Main GeckoLib client entrypoint
 */
public final class GeckoLibClient {
    public static void init() {
        GeckoLibCache.registerReloadListener();
    }
}
