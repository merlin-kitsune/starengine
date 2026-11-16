package com.merlinkitsune.starengine.fabric.mixin;

import com.merlinkitsune.starengine.api.event.core.DefaultedFloat;
import com.merlinkitsune.starengine.api.event.core.EventResult;
import com.merlinkitsune.starengine.api.event.v1.entity.living.LivingDeathCallback;
import com.merlinkitsune.starengine.api.event.v1.entity.living.LivingHurtCallback;
import com.merlinkitsune.starengine.api.event.v1.entity.living.MobEffectEvents;
import com.merlinkitsune.starengine.event.CapturedDropsEntity;
import com.merlinkitsune.starengine.event.DropsHelper;
import com.merlinkitsune.starengine.event.EventPoster;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 活体事件注入（镜像 Puzzles 21.1.66 {@code LivingEntityFabricMixin} 中的事件部分）。
 */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {

    @Shadow
    @Final
    private Map<MobEffect, MobEffectInstance> activeEffects;

    @Shadow
    private int lastHurtByPlayerTime;

    @Shadow
    public abstract boolean isInvulnerableTo(DamageSource damageSource);

    @Shadow
    public abstract MobEffectInstance getEffect(Holder<MobEffect> effect);

    @Shadow
    protected abstract void onEffectRemoved(MobEffectInstance effectInstance);

    @Unique
    private DefaultedFloat starengine$damageAmount;

    // ------------------------------------------------------------------ 受伤

    @Inject(method = "actuallyHurt", at = @At("HEAD"), cancellable = true)
    protected void starengine$onActuallyHurt(DamageSource damageSource, float damageAmount, CallbackInfo callback) {
        if (!this.isInvulnerableTo(damageSource)) {
            this.starengine$damageAmount = DefaultedFloat.fromValue(damageAmount);
            LivingEntity self = (LivingEntity) (Object) this;
            EventResult result = EventPoster.post(LivingHurtCallback.EVENT,
                    listener -> listener.onLivingHurt(self, damageSource, this.starengine$damageAmount),
                    EventResult.PASS);
            if (result.isInterrupt()) {
                callback.cancel();
            }
        }
    }

    @ModifyVariable(method = "actuallyHurt", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    protected float starengine$modifyDamageAmount(float damageAmount, DamageSource damageSource) {
        if (!this.isInvulnerableTo(damageSource)) {
            Objects.requireNonNull(this.starengine$damageAmount, "damage amount is null");
            damageAmount = this.starengine$damageAmount.getAsOptionalFloat().orElse(damageAmount);
            this.starengine$damageAmount = null;
        }
        return damageAmount;
    }

    // ------------------------------------------------------------------ 死亡

    @Inject(method = "die", at = @At("HEAD"), cancellable = true)
    public void starengine$onDie(DamageSource damageSource, CallbackInfo callback) {
        LivingEntity self = (LivingEntity) (Object) this;
        EventResult result = EventPoster.post(LivingDeathCallback.EVENT,
                listener -> listener.onLivingDeath(self, damageSource), EventResult.PASS);
        if (result.isInterrupt()) {
            callback.cancel();
        }
    }

    // ------------------------------------------------------------------ 掉落

    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"))
    protected void starengine$captureDrops(ServerLevel level, DamageSource damageSource, CallbackInfo callback) {
        ((CapturedDropsEntity) (Object) this).starengine$acceptCapturedDrops(new ArrayList<>());
    }

    @Inject(method = "dropAllDeathLoot", at = @At("TAIL"))
    protected void starengine$fireDrops(ServerLevel level, DamageSource damageSource, CallbackInfo callback) {
        DropsHelper.tryOnLivingDrops((LivingEntity) (Object) this, damageSource, this.lastHurtByPlayerTime);
    }

    @Inject(method = "die", at = @At("TAIL"))
    protected void starengine$fireDropsFallback(DamageSource damageSource, CallbackInfo callback) {
        DropsHelper.tryOnLivingDrops((LivingEntity) (Object) this, damageSource, this.lastHurtByPlayerTime);
    }

    // ------------------------------------------------------------------ 状态效果

    // handler 形参序 = (STORE 值, 目标方法第 1 个参数, 目标方法第 2 个参数)。
    // ordinal = 1 命中 slot 3 的 mobEffectInstance2（activeEffects.get(...)，即旧实例，首次施加为 null），
    // 目标方法第 1 个参数是本次传入的新实例。返回值必须原样返回捕获到的旧实例：
    // 若返回新实例，slot 3 将非空，vanilla 的 ifnonnull 分支会把首次施加误判成 update。
    @ModifyVariable(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
            at = @At("STORE"), ordinal = 1)
    public MobEffectInstance starengine$onAddEffect(MobEffectInstance oldEffectInstance, MobEffectInstance newEffectInstance,
            Entity source) {
        LivingEntity self = (LivingEntity) (Object) this;
        MobEffectEvents.APPLY.post(listener -> listener.onMobEffectApply(self, oldEffectInstance, newEffectInstance, source));
        return oldEffectInstance;
    }

    @Inject(method = "canBeAffected", at = @At("HEAD"), cancellable = true)
    public void starengine$onCanBeAffected(MobEffectInstance effectInstance,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> callback) {
        LivingEntity self = (LivingEntity) (Object) this;
        EventResult result = EventPoster.post(MobEffectEvents.AFFECTS,
                listener -> listener.onMobEffectAffects(self, effectInstance), EventResult.PASS);
        if (result.isInterrupt()) {
            callback.setReturnValue(result.getAsBoolean());
        }
    }

    @Inject(method = "removeEffect", at = @At("HEAD"), cancellable = true)
    public void starengine$onRemoveEffect(Holder<MobEffect> effect,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> callback) {
        LivingEntity self = (LivingEntity) (Object) this;
        // 守卫 1：目标身上没有该效果时（removeEffect 会被无条件调用）
        // getEffect(...) 返回 null，派发出去会让监听器收到 null（Rhino JavaAdapter 侧 NPE）。
        MobEffectInstance effectInstance = this.getEffect(effect);
        if (effectInstance == null) {
            return;
        }
        // 守卫 2：与 Puzzles 一致，避免对不可取消路径派发。
        if (!self.hasEffect(effect)) {
            return;
        }
        EventResult result = EventPoster.post(MobEffectEvents.REMOVE,
                listener -> listener.onMobEffectRemove(self, effectInstance), EventResult.PASS);
        if (result.isInterrupt()) {
            callback.setReturnValue(false);
        }
    }

    /**
     * 复刻 1.21.1 的 keep 缺陷：{@code activeEffectsToKeep} 只作为 isEmpty 门闩，一旦有任一效果被 INTERRUPT，
     * 第二轮循环会把全部效果都清掉（这是 Puzzles 21.1.66 的原样行为，按用户裁决保留）。
     */
    @Inject(method = "removeAllEffects", at = @At("HEAD"), cancellable = true)
    public void starengine$onRemoveAllEffects(
            org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> callback) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().isClientSide || this.activeEffects.isEmpty()) {
            return;
        }
        Set<MobEffectInstance> activeEffectsToKeep = com.google.common.collect.Sets.newIdentityHashSet();
        for (MobEffectInstance effectInstance : this.activeEffects.values()) {
            EventResult result = EventPoster.post(MobEffectEvents.REMOVE,
                    listener -> listener.onMobEffectRemove(self, effectInstance), EventResult.PASS);
            if (result.isInterrupt()) {
                activeEffectsToKeep.add(effectInstance);
            }
        }
        if (!activeEffectsToKeep.isEmpty()) {
            boolean flag = false;
            for (Iterator<MobEffectInstance> iterator = this.activeEffects.values().iterator(); iterator.hasNext(); ) {
                MobEffectInstance effectInstance = iterator.next();
                this.onEffectRemoved(effectInstance);
                iterator.remove();
                flag = true;
            }
            callback.setReturnValue(flag);
        }
    }

    @ModifyVariable(method = "tickEffects", at = @At(value = "INVOKE", target = "Ljava/util/Iterator;remove()V"), ordinal = 0)
    protected MobEffectInstance starengine$onTickEffects(MobEffectInstance effectInstance) {
        LivingEntity self = (LivingEntity) (Object) this;
        MobEffectEvents.EXPIRE.post(listener -> listener.onMobEffectExpire(self, effectInstance));
        return effectInstance;
    }
}
