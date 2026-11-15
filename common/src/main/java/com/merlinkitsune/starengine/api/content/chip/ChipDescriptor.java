package com.merlinkitsune.starengine.api.content.chip;

import com.merlinkitsune.starengine.api.content.ContentDescriptor;

import java.util.Objects;

/**
 * 筹码描述符：注册 id、流派、类别、价格与权重；具体物品与效果仍在消费方。
 */
public final class ChipDescriptor implements ContentDescriptor {
    private final String id;
    private final ChipSchool school;
    private final ChipCategory category;
    private final int price;
    private final int weight;

    public ChipDescriptor(String id, ChipSchool school, ChipCategory category, int price, int weight) {
        this.id = Objects.requireNonNull(id, "id");
        this.school = Objects.requireNonNull(school, "school");
        this.category = Objects.requireNonNull(category, "category");
        this.price = Math.max(0, price);
        this.weight = Math.max(0, weight);
    }

    @Override
    public String id() {
        return id;
    }

    public ChipSchool school() {
        return school;
    }

    public ChipCategory category() {
        return category;
    }

    public int price() {
        return price;
    }

    public int weight() {
        return weight;
    }
}
