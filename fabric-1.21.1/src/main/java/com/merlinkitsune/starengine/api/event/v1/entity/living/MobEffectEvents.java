package com.merlinkitsune.starengine.api.event.v1.entity.living;

import com.merlinkitsune.starengine.api.event.core.EventInvoker;
import com.merlinkitsune.starengine.api.event.core.EventResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * 状态效果事件（镜像 Puzzles 21.1.66 {@code MobEffectEvents}）。
 */
public final class MobEffectEvents {

    public static final EventInvoker<Apply> APPLY = new EventInvoker<>();

    public static final EventInvoker<Remove> REMOVE = new EventInvoker<>();

    public static final EventInvoker<Expire> EXPIRE = new EventInvoker<>();

    public static final EventInvoker<Affects> AFFECTS = new EventInvoker<>();

    private MobEffectEvents() {
    }

    /** 在 {@code LivingEntity#addEffect} 的 STORE 处派发（此时效果已写入/合并）。 */
    @FunctionalInterface
    public interface Apply {

        void onMobEffectApply(LivingEntity entity, @Nullable MobEffectInstance oldEffectInstance,
                MobEffectInstance newEffectInstance, @Nullable Entity source);
    }

    /** 在 {@code LivingEntity#removeEffect} 与 {@code removeAllEffects} 派发；{@code INTERRUPT} 阻止移除。 */
    @FunctionalInterface
    public interface Remove {

        EventResult onMobEffectRemove(LivingEntity entity, @Nullable MobEffectInstance effectInstance);
    }

    /** 在 {@code LivingEntity#tickEffects} 的 {@code Iterator#remove} 处派发（效果自然到期）。 */
    @FunctionalInterface
    public interface Expire {

        void onMobEffectExpire(LivingEntity entity, MobEffectInstance effectInstance);
    }

    /** 在 {@code LivingEntity#canBeAffected} 派发：{@code ALLOW} 强制生效、{@code DENY} 阻止生效。 */
    @FunctionalInterface
    public interface Affects {

        EventResult onMobEffectAffects(LivingEntity entity, MobEffectInstance effectInstance);
    }
}
