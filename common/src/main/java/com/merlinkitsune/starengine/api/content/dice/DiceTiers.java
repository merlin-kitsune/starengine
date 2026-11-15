package com.merlinkitsune.starengine.api.content.dice;

import com.merlinkitsune.starengine.api.content.ContentRegistry;

import java.util.List;
import java.util.function.IntUnaryOperator;

/**
 * 全局骰子品阶注册表。消费方在 common setup 阶段登记，运行期只读。
 */
public final class DiceTiers {
    private static final ContentRegistry<DiceTier> REGISTRY = new ContentRegistry<>("dice_tier");

    private DiceTiers() {
    }

    public static DiceTier register(String id, int cardSlots, IntUnaryOperator chipBonus) {
        return REGISTRY.register(new DiceTier(id, cardSlots, chipBonus));
    }

    public static DiceTier register(DiceTier tier) {
        return REGISTRY.register(tier);
    }

    public static DiceTier get(String id) {
        return REGISTRY.get(id);
    }

    public static List<DiceTier> all() {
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
