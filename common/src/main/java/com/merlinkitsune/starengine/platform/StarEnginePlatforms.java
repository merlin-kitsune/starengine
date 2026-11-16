package com.merlinkitsune.starengine.platform;

/**
 * 平台工厂的静态入口。
 *
 * <p>平台入口在 mod 初始化时调用 {@link #install(StarEnginePlatform)}；common 侧只读
 * {@link #get()}，不直接引用任何加载器类。
 */
public final class StarEnginePlatforms {
    private static volatile StarEnginePlatform platform;

    private StarEnginePlatforms() {
    }

    public static void install(StarEnginePlatform impl) {
        if (impl == null) {
            throw new IllegalArgumentException("platform must not be null");
        }
        platform = impl;
        impl.install();
    }

    public static StarEnginePlatform get() {
        return platform;
    }

    public static String id() {
        StarEnginePlatform current = platform;
        return current == null ? "uninstalled" : current.id();
    }
}
