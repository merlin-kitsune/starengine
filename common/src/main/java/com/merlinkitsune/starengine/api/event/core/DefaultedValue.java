package com.merlinkitsune.starengine.api.event.core;

import java.util.Optional;

/**
 * 带默认值的可变引用持有器。
 *
 * <p>语义 = {@link MutableValue} + 一个「是否被显式设置过」的标记：
 * <ul>
 *   <li>{@link #getAsDefault()} —— 永远返回构造时给的默认值；</li>
 *   <li>{@link #get()} —— 返回当前值（未设置过时就是默认值）；</li>
 *   <li>{@link #getAsOptional()} —— 只有 {@link #accept(Object)} 调用过、且值非 null 才返回非空；
 *       显式 {@code accept(null)} 仍然是空 Optional。</li>
 *   <li>{@link #isSet()} —— 是否调用过 {@link #accept(Object)}（包括 {@code accept(null)}），
 *       用来把「显式设成 null」与「没人动过」区分开。</li>
 * </ul>
 *
 * <p>本类型不依赖 Minecraft，五个平台子项目共用。
 *
 * @param <T> 值类型
 */
public class DefaultedValue<T> extends MutableValue<T> {
    private final T defaultValue;
    private boolean dirty;

    public DefaultedValue(T defaultValue) {
        super(defaultValue);
        this.defaultValue = defaultValue;
    }

    /** 以给定默认值创建；与 {@link #DefaultedValue(Object)} 等价，便于静态导入。 */
    public static <T> DefaultedValue<T> fromValue(T defaultValue) {
        return new DefaultedValue<>(defaultValue);
    }

    /** 构造时给出的默认值（不随 {@link #accept(Object)} 改变）。 */
    public T getAsDefault() {
        return defaultValue;
    }

    /**
     * 被显式设置过的当前值；从未调用 {@link #accept(Object)} 时为空。
     *
     * <p>注意：显式 {@code accept(null)} 也返回空；要区分「显式 null」与「没人动过」请用
     * {@link #isSet()}（配合 {@link #get()}）。
     */
    public Optional<T> getAsOptional() {
        return dirty ? Optional.ofNullable(value) : Optional.empty();
    }

    /** 是否调用过 {@link #accept(Object)}（包括 {@code accept(null)}）。 */
    public boolean isSet() {
        return dirty;
    }

    /** 写入新值并标记为「已设置」。 */
    @Override
    public void accept(T value) {
        super.accept(value);
        this.dirty = true;
    }
}
