package com.merlinkitsune.starengine.api.event.core;

/**
 * 可变的任意引用持有器。
 *
 * <p>用途：事件以「持有器对象」而非裸值传递，监听器通过 {@link #accept(Object)} 回写，
 * 调用方随后用 {@link #get()} 读到最终值。
 *
 * <p>本类型不依赖 Minecraft，五个平台子项目共用。
 *
 * @param <T> 值类型
 */
public class MutableValue<T> {
    protected T value;

    public MutableValue(T value) {
        this.value = value;
    }

    /** 以给定初值创建；与 {@link #MutableValue(Object)} 等价，便于静态导入。 */
    public static <T> MutableValue<T> fromValue(T value) {
        return new MutableValue<>(value);
    }

    /** 写入新值。 */
    public void accept(T value) {
        this.value = value;
    }

    /** 读取当前值。 */
    public T get() {
        return value;
    }
}
