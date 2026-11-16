package com.merlinkitsune.starengine.api.content.sign;

import com.merlinkitsune.starengine.api.content.ContentDescriptor;

import java.util.Objects;

/**
 * 立牌描述符：只描述注册 id、流派与主动冷却，不持有物品或 GUI 状态。
 *
 * <p>立牌的实际物品仍由消费方注册；本描述符用于让附属模组把“已有立牌”纳入统一的数据/商店/兼容视图。
 */
public final class SignDescriptor implements ContentDescriptor {
    private final String id;
    private final String school;
    private final int activeCooldownTicks;

    public SignDescriptor(String id, String school, int activeCooldownTicks) {
        this.id = Objects.requireNonNull(id, "id");
        this.school = Objects.requireNonNull(school, "school");
        this.activeCooldownTicks = Math.max(0, activeCooldownTicks);
    }

    @Override
    public String id() {
        return id;
    }

    public String school() {
        return school;
    }

    public int activeCooldownTicks() {
        return activeCooldownTicks;
    }
}
