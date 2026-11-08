package com.merlinkitsune.starengine.api.event.core;

/**
 * 可变的 {@code float} 持有器。
 *
 * <p>用途：事件以「持有器对象」而非裸值传递，监听器通过 {@link #accept(float)} 回写，
 * 调用方随后用 {@link #getAsFloat()} 读到最终值（避免为每个可变参数单独定义结果类型）。
 *
 * <p>本类型不依赖 Minecraft，五个平台子项目共用。
 */
public class MutableFloat {
    protected float value;

    public MutableFloat(float value) {
        this.value = value;
    }

    /** 以给定初值创建；与 {@link #MutableFloat(float)} 等价，便于静态导入。 */
    public static MutableFloat fromValue(float value) {
        return new MutableFloat(value);
    }

    /** 写入新值。 */
    public void accept(float value) {
        this.value = value;
    }

    /** 读取当前值。 */
    public float getAsFloat() {
        return value;
    }
}
