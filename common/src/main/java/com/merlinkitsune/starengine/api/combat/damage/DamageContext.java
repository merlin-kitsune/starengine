package com.merlinkitsune.starengine.api.combat.damage;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * 一次伤害链事件的上下文。金额可被监听器改写；{@link #cancel()} 表示取消本次伤害/死亡。
 *
 * <p>本类不包含任何加载器事件类型，便于五个平台共用。
 */
public final class DamageContext {
    private final LivingEntity entity;
    private final DamageSource source;
    private final DamagePhase phase;
    private final float originalAmount;
    private float amount;
    private boolean canceled;

    public DamageContext(LivingEntity entity, DamageSource source, DamagePhase phase, float amount) {
        this.entity = entity;
        this.source = source;
        this.phase = phase;
        this.amount = Math.max(0.0F, amount);
        this.originalAmount = this.amount;
    }

    public LivingEntity entity() {
        return entity;
    }

    public DamageSource source() {
        return source;
    }

    public DamagePhase phase() {
        return phase;
    }

    public float originalAmount() {
        return originalAmount;
    }

    public float amount() {
        return amount;
    }

    public void setAmount(float value) {
        this.amount = Math.max(0.0F, value);
    }

    public boolean isCanceled() {
        return canceled;
    }

    public void cancel() {
        this.canceled = true;
    }
}
