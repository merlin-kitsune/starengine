package com.merlinkitsune.starengine.api.content.dice;

import com.merlinkitsune.starengine.api.content.ContentDescriptor;

import java.util.Objects;
import java.util.function.IntUnaryOperator;

/**
 * 骰子品阶描述符：只描述“第几阶、给多少筹码格、在星级上如何加成”，不持有物品实例。
 *
 * <p>消费方负责把物品绑定到本描述符；{@link #targetChipSlots(int)} 传入实际星级，
 * 返回该星级下的筹码格上限。默认实现 {@code cardSlots + chipBonus(star)}，并由调用方钳到合法范围。
 */
public final class DiceTier implements ContentDescriptor {
    private final String id;
    private final int cardSlots;
    private final IntUnaryOperator chipBonus;

    public DiceTier(String id, int cardSlots, IntUnaryOperator chipBonus) {
        this.id = Objects.requireNonNull(id, "id");
        this.cardSlots = Math.max(0, cardSlots);
        this.chipBonus = Objects.requireNonNull(chipBonus, "chipBonus");
    }

    @Override
    public String id() {
        return id;
    }

    public int cardSlots() {
        return cardSlots;
    }

    public int chipBonus(int starLevel) {
        return chipBonus.applyAsInt(Math.max(0, starLevel));
    }

    /** 当前星级下的筹码格上限；调用方仍应按自己的玩法上限钳制。 */
    public int targetChipSlots(int starLevel) {
        return Math.max(0, cardSlots + chipBonus(starLevel));
    }
}
