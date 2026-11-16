package com.merlinkitsune.starengine.api.event.core;

/**
 * 可变的 {@code int} 持有器。
 *
 * <p>用途：事件以「持有器对象」而非裸值传递，监听器通过 {@link #accept(int)} 回写，
 * 调用方随后用 {@link #getAsInt()} 读到最终值（避免为每个可变参数单独定义结果类型）。
 *
 * <p>本类型不依赖 Minecraft，五个平台子项目共用。
 */
public class MutableInt {
    protected int value;

    public MutableInt(int value) {
        this.value = value;
    }

    /** 以给定初值创建；与 {@link #MutableInt(int)} 等价，便于静态导入。 */
    public static MutableInt fromValue(int value) {
        return new MutableInt(value);
    }

    /** 写入新值。 */
    public void accept(int value) {
        this.value = value;
    }

    /** 读取当前值。 */
    public int getAsInt() {
        return value;
    }
}
