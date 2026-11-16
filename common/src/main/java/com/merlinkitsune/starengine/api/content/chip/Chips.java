package com.merlinkitsune.starengine.api.content.chip;

import com.merlinkitsune.starengine.api.content.ContentRegistry;

import java.util.List;

/**
 * 全局筹码描述符注册表。
 */
public final class Chips {
    private static final ContentRegistry<ChipDescriptor> REGISTRY = new ContentRegistry<>("chip");

    private Chips() {
    }

    public static ChipDescriptor register(ChipDescriptor chip) {
        return REGISTRY.register(chip);
    }

    public static ChipDescriptor get(String id) {
        return REGISTRY.get(id);
    }

    public static List<ChipDescriptor> all() {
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
