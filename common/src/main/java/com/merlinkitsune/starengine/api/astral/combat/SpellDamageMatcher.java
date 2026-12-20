package com.merlinkitsune.starengine.api.astral.combat;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;

/** 匹配外部法术伤害。命中时归入 {@link DamageCategory#EXTERNAL_MAGIC}，不参与本模组魔法加成。 */
@FunctionalInterface
public interface SpellDamageMatcher {

    /**
     * @param source      伤害来源
     * @param directEntity 直接伤害实体
     * @return 是否匹配该外部法术
     */
    boolean matches(DamageSource source, Entity directEntity);
}
