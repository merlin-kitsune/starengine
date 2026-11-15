package com.merlinkitsune.starengine.api.combat.damage;

import com.merlinkitsune.starengine.api.event.core.EventResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 按阶段与优先级派发的伤害链注册表。
 *
 * <p>优先级数值越大越先执行；同一优先级按注册顺序执行。异常会被记录并跳过，避免一个附属
 * 的钩子中断整条伤害链。返回第一个非 {@code PASS} 的结果并立即短路。
 */
public final class DamageHooks {
    private static final Logger LOGGER = Logger.getLogger("starengine.damage");

    private static final Map<DamagePhase, List<Entry>> ENTRIES = new EnumMap<>(DamagePhase.class);

    static {
        for (DamagePhase phase : DamagePhase.values()) {
            ENTRIES.put(phase, new ArrayList<>());
        }
    }

    private DamageHooks() {
    }

    private static final class Entry {
        private final int priority;
        private final DamageHook hook;
        private volatile boolean active = true;

        private Entry(int priority, DamageHook hook) {
            this.priority = priority;
            this.hook = hook;
        }
    }

    public static HookHandle register(DamagePhase phase, int priority, DamageHook hook) {
        Objects.requireNonNull(phase, "phase");
        Objects.requireNonNull(hook, "hook");
        Entry entry = new Entry(priority, hook);
        synchronized (ENTRIES) {
            List<Entry> list = ENTRIES.get(phase);
            list.add(entry);
            list.sort(Comparator.comparingInt((Entry e) -> e.priority).reversed());
        }
        return new HookHandle(() -> {
            entry.active = false;
            synchronized (ENTRIES) {
                ENTRIES.get(phase).remove(entry);
            }
        });
    }

    public static EventResult fire(DamagePhase phase, DamageContext context) {
        Objects.requireNonNull(phase, "phase");
        Objects.requireNonNull(context, "context");
        List<Entry> snapshot;
        synchronized (ENTRIES) {
            snapshot = new ArrayList<>(ENTRIES.get(phase));
        }
        for (Entry entry : snapshot) {
            if (!entry.active) {
                continue;
            }
            EventResult result;
            try {
                result = entry.hook.onDamage(context);
            } catch (Throwable throwable) {
                LOGGER.log(Level.WARNING, "damage hook failed during " + phase, throwable);
                continue;
            }
            if (result == null) {
                continue;
            }
            if (result != EventResult.PASS) {
                if (result == EventResult.DENY || result == EventResult.INTERRUPT) {
                    context.cancel();
                }
                return result;
            }
        }
        return EventResult.PASS;
    }

    public static void clear() {
        synchronized (ENTRIES) {
            for (List<Entry> list : ENTRIES.values()) {
                list.clear();
            }
        }
    }
}
