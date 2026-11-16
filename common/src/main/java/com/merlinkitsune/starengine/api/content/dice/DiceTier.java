package com.merlinkitsune.starengine.api.content.dice;

import com.merlinkitsune.starengine.api.content.ContentDescriptor;

import java.util.Objects;
import java.util.function.IntUnaryOperator;

/**
 * 骰子品阶描述符：只描述“第几阶、给多少筹码格、在星级上如何加成”，不持有物品实例。
 *
 * <p>消费方负责把物品绑定到本描述符；{@link #targetChipSlots(int)} 传入实际星级，
 * 返回该星级下的**绝对筹码格数**（不是相对加成）。{@code cardSlots} 是独立的卡牌栏格数，
 * 不参与筹码栏计算。调用方仍应按自己的玩法上限钳制。
 */
public final class DiceTier implements ContentDescriptor {
    private final String id;
    private final int cardSlots;
    private final IntUnaryOperator chipSlots;

    public DiceTier(String id, int cardSlots, IntUnaryOperator chipSlots) {
        this.id = Objects.requireNonNull(id, "id");
        this.cardSlots = Math.max(0, cardSlots);
        this.chipSlots = Objects.requireNonNull(chipSlots, "chipSlots");
    }

    @Override
    public String id() {
        return id;
    }

    public int cardSlots() {
        return cardSlots;
    }

    /** 当前星级下的绝对筹码格数；调用方仍应按自己的玩法上限钳制。 */
    public int chipSlots(int starLevel) {
        return Math.max(0, chipSlots.applyAsInt(Math.max(0, starLevel)));
    }

    /** @deprecated 语义已改为绝对筹码格数，请改用 {@link #chipSlots(int)}。 */
    @Deprecated
    public int chipBonus(int starLevel) {
        return chipSlots(starLevel);
    }

    /** 当前星级下的绝对筹码格数（{@link #chipSlots(int)} 的同义入口）。 */
    public int targetChipSlots(int starLevel) {
        return chipSlots(starLevel);
    }
}
