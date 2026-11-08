package com.merlinkitsune.starengine.api.event.core;

import java.util.Optional;

/**
 * 带默认值的可变 {@code float} 持有器。
 *
 * <p>语义 = {@link MutableFloat} + 一个「是否被显式设置过」的标记：
 * <ul>
 *   <li>{@link #getAsDefaultFloat()} —— 永远返回构造时给的默认值；</li>
 *   <li>{@link #getAsFloat()} —— 返回当前值（未设置过时就是默认值）；</li>
 *   <li>{@link #getAsOptionalFloat()} —— 只有 {@link #accept(float)} 调用过才返回非空。</li>
 * </ul>
 *
 * <p>本类型不依赖 Minecraft，五个平台子项目共用。
 */
public class DefaultedFloat extends MutableFloat {
    private final float defaultValue;
    private boolean dirty;

    public DefaultedFloat(float defaultValue) {
        super(defaultValue);
        this.defaultValue = defaultValue;
    }

    /** 以给定默认值创建；与 {@link #DefaultedFloat(float)} 等价，便于静态导入。 */
    public static DefaultedFloat fromValue(float defaultValue) {
        return new DefaultedFloat(defaultValue);
    }

    /** 构造时给出的默认值（不随 {@link #accept(float)} 改变）。 */
    public float getAsDefaultFloat() {
        return defaultValue;
    }

    /** 被显式设置过的当前值；从未调用 {@link #accept(float)} 时为空。 */
    public Optional<Float> getAsOptionalFloat() {
        return dirty ? Optional.of(value) : Optional.empty();
    }

    /** 写入新值并标记为「已设置」。 */
    @Override
    public void accept(float value) {
        super.accept(value);
        this.dirty = true;
    }
}
