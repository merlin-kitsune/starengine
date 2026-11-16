package com.merlinkitsune.starengine.api.event.v1.entity.living;

import com.merlinkitsune.starengine.api.event.core.EventInvoker;
import com.merlinkitsune.starengine.api.event.core.EventResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * 状态效果的三类生命周期回调。
 *
 * <p>仅镜像消费方实际使用的三个：{@link #APPLY}、{@link #REMOVE}、{@link #EXPIRE}。
 * Puzzles 的 {@code AFFECTS}（{@code canBeAffected}）本库**不提供**（用户裁决），
 * 因此对应的 {@code canBeAffected} 注入点也不存在。
 */
public final class MobEffectEvents {
    /** 效果被施加（{@code LivingEntity#addEffect} 写入激活表之后）。 */
    public static final EventInvoker<Apply> APPLY = new EventInvoker<>();
    /** 效果被移除；{@code effectInstance} **可能为 null**（实体本就没有该效果时也会走到）。 */
    public static final EventInvoker<Remove> REMOVE = new EventInvoker<>();
    /** 效果自然到期（{@code tickEffects} 里的 {@code Iterator#remove}）。 */
    public static final EventInvoker<Expire> EXPIRE = new EventInvoker<>();

    private MobEffectEvents() {
    }

    /** 效果被施加。{@code oldEffectInstance} 为同类型效果的旧实例，可能为 null。 */
    @FunctionalInterface
    public interface Apply {
        void onMobEffectApply(LivingEntity entity, MobEffectInstance oldEffectInstance,
                             MobEffectInstance newEffectInstance, Entity source);
    }

    /** 效果被移除；返回 {@link EventResult#INTERRUPT} 表示阻止这次移除。 */
    @FunctionalInterface
    public interface Remove {
        EventResult onMobEffectRemove(LivingEntity entity, MobEffectInstance effectInstance);
    }

    /** 效果自然到期。 */
    @FunctionalInterface
    public interface Expire {
        void onMobEffectExpire(LivingEntity entity, MobEffectInstance effectInstance);
    }

    /** 派发 {@link #APPLY}（void，无短路语义）。 */
    public static void fireApply(LivingEntity entity, MobEffectInstance oldEffectInstance,
                                 MobEffectInstance newEffectInstance, Entity source) {
        APPLY.post(listener -> listener.onMobEffectApply(entity, oldEffectInstance, newEffectInstance, source));
    }

    /** 派发 {@link #REMOVE}，第一个中断事件链的结果即最终结果。 */
    public static EventResult fireRemove(LivingEntity entity, MobEffectInstance effectInstance) {
        EventResult[] result = {EventResult.PASS};
        REMOVE.post(listener -> {
            if (result[0].isPass()) {
                result[0] = listener.onMobEffectRemove(entity, effectInstance);
            }
        });
        return result[0];
    }

    /** 派发 {@link #EXPIRE}（void，无短路语义）。 */
    public static void fireExpire(LivingEntity entity, MobEffectInstance effectInstance) {
        EXPIRE.post(listener -> listener.onMobEffectExpire(entity, effectInstance));
    }
}
