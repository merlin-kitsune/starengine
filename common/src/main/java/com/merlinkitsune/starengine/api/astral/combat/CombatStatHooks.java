package com.merlinkitsune.starengine.api.astral.combat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 骰战属性钩子注册表：按「属性 × 阶段」分组，优先级从大到小执行。
 *
 * 注册与执行都可能跨线程发生，内部用注册表锁保护快照。
 */
public final class CombatStatHooks {

    private static final Logger LOGGER = LoggerFactory.getLogger(CombatStatHooks.class);
    private static final Map<CombatStat, Map<CombatStatStage, List<Entry>>> ENTRIES =
            new EnumMap<>(CombatStat.class);

    static {
        for (CombatStat stat : CombatStat.values()) {
            Map<CombatStatStage, List<Entry>> stages = new EnumMap<>(CombatStatStage.class);
            for (CombatStatStage stage : CombatStatStage.values()) {
                stages.put(stage, new ArrayList<>());
            }
            ENTRIES.put(stat, stages);
        }
    }

    private CombatStatHooks() {
    }

    public static CombatStatHandle register(CombatStat stat, CombatStatStage stage, int priority,
                                            CombatStatHook hook) {
        Objects.requireNonNull(stat, "stat");
        Objects.requireNonNull(stage, "stage");
        Objects.requireNonNull(hook, "hook");
        Entry entry = new Entry(priority, hook);
        synchronized (ENTRIES) {
            List<Entry> list = ENTRIES.get(stat).get(stage);
            list.add(entry);
            list.sort(Comparator.comparingInt((Entry value) -> value.priority).reversed());
        }
        return new CombatStatHandle(() -> {
            entry.active = false;
            synchronized (ENTRIES) {
                ENTRIES.get(stat).get(stage).remove(entry);
            }
        });
    }

    /** 按阶段链式执行钩子；显示用途时原样返回。 */
    public static double apply(CombatStatContext context, CombatStat stat, CombatStatStage stage, double value) {
        if (context == null || context.display()) {
            return value;
        }
        List<Entry> snapshot;
        synchronized (ENTRIES) {
            snapshot = List.copyOf(ENTRIES.get(stat).get(stage));
        }
        double result = value;
        for (Entry entry : snapshot) {
            if (!entry.active) {
                continue;
            }
            try {
                result = entry.hook.apply(context, result);
            } catch (Throwable throwable) {
                LOGGER.error("Combat stat hook failed during {} {}: {}", stat, stage, throwable.toString());
            }
        }
        return result;
    }

    /** 清空全部钩子；用于测试或显式重置。 */
    public static void clear() {
        synchronized (ENTRIES) {
            for (Map<CombatStatStage, List<Entry>> stages : ENTRIES.values()) {
                for (List<Entry> list : stages.values()) {
                    list.clear();
                }
            }
        }
    }

    private static final class Entry {
        private final int priority;
        private final CombatStatHook hook;
        private volatile boolean active = true;

        private Entry(int priority, CombatStatHook hook) {
            this.priority = priority;
            this.hook = hook;
        }
    }
}
