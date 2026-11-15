package com.merlinkitsune.starengine.api.content.sign;

import com.merlinkitsune.starengine.api.content.ContentRegistry;

import java.util.List;

/**
 * 全局立牌描述符注册表。
 */
public final class Signs {
    private static final ContentRegistry<SignDescriptor> REGISTRY = new ContentRegistry<>("sign");

    private Signs() {
    }

    public static SignDescriptor register(SignDescriptor sign) {
        return REGISTRY.register(sign);
    }

    public static SignDescriptor get(String id) {
        return REGISTRY.get(id);
    }

    public static List<SignDescriptor> all() {
        return REGISTRY.all();
    }

    public static int size() {
        return REGISTRY.size();
    }

    public static void freeze() {
        REGISTRY.freeze();
    }

    public static boolean isFrozen() {
        return REGISTRY.isFrozen();
    }
}
