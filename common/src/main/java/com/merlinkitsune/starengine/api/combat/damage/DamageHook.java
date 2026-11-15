package com.merlinkitsune.starengine.api.combat.damage;

import com.merlinkitsune.starengine.api.event.core.EventResult;

/**
 * 伤害链钩子。返回值语义与 {@link EventResult} 一致：
 * {@code PASS} 继续，{@code INTERRUPT} / {@code DENY} 取消，{@code ALLOW} 明确放行。
 */
@FunctionalInterface
public interface DamageHook {
    EventResult onDamage(DamageContext context);
}
