package com.merlinkitsune.starengine.api.astral.event;

import net.minecraft.ChatFormatting;

/**
 * 事件类型(正面 / 中性 / 负面)。
 *
 * <p>仅用于界面文本染色。
 */
public enum AstralEventPolarity {
    POSITIVE(ChatFormatting.GREEN),
    NEUTRAL(ChatFormatting.YELLOW),
    NEGATIVE(ChatFormatting.RED);

    private final ChatFormatting color;

    AstralEventPolarity(ChatFormatting color) {
        this.color = color;
    }

    /** 该类型对应的文本颜色(仅界面染色用)。 */
    public ChatFormatting color() {
        return this.color;
    }
}
