package com.merlinkitsune.starengine.api.combat.damage;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 已注册伤害钩子的句柄，用于运行期注销。
 */
public final class HookHandle {
    private final Runnable unregister;
    private final AtomicBoolean active = new AtomicBoolean(true);

    HookHandle(Runnable unregister) {
        this.unregister = unregister;
    }

    public void unregister() {
        if (active.compareAndSet(true, false)) {
            unregister.run();
        }
    }

    public boolean isActive() {
        return active.get();
    }
}
