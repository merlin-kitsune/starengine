package com.merlinkitsune.starengine.api.event.core;

import java.util.NoSuchElementException;

/**
 * 事件监听器的统一返回值。
 *
 * <p>四个常量都携带两个状态位：
 * <ul>
 *   <li>{@code interrupt} —— 是否中断事件链（{@code true} 表示后续监听器不再收到该事件）；</li>
 *   <li>{@code value} —— 中断时给出的布尔裁决（仅 {@code interrupt == true} 时有意义）。</li>
 * </ul>
 *
 * <p>{@link #PASS} 是「没有参与裁决」的唯一形态：不中断、也没有布尔值
 * ⇒ {@link #getAsBoolean()} 对它抛 {@link NoSuchElementException}（与 {@link java.util.Optional#get()} 同构）。
 * 其余三个常量都会中断事件链，其中 {@link #ALLOW} / {@link #DENY} 分别携带 {@code true} / {@code false}。
 *
 * <p>本类型不依赖 Minecraft，五个平台子项目共用。
 */
public enum EventResult {
    /** 未参与裁决：不中断事件链，也没有布尔值。 */
    PASS(false, false),
    /** 中断事件链，但不给出布尔裁决（由调用方按自身语义处理）。 */
    INTERRUPT(true, false),
    /** 中断事件链并放行（{@link #getAsBoolean()} 为 {@code true}）。 */
    ALLOW(true, true),
    /** 中断事件链并拒绝（{@link #getAsBoolean()} 为 {@code false}）。 */
    DENY(true, false);

    private final boolean interrupt;
    private final boolean value;

    EventResult(boolean interrupt, boolean value) {
        this.interrupt = interrupt;
        this.value = value;
    }

    /** 是否中断事件链。 */
    public boolean isInterrupt() {
        return interrupt;
    }

    /** 是否「没有参与裁决」，等价于 {@code !}{@link #isInterrupt()}。 */
    public boolean isPass() {
        return !interrupt;
    }

    /**
     * 取布尔裁决。
     *
     * @return {@link #ALLOW} 为 {@code true}，{@link #DENY} / {@link #INTERRUPT} 为 {@code false}
     * @throws NoSuchElementException {@link #PASS} 不携带布尔值
     */
    public boolean getAsBoolean() {
        if (!interrupt) {
            throw new NoSuchElementException("EventResult.PASS has no boolean value");
        }
        return value;
    }
}
