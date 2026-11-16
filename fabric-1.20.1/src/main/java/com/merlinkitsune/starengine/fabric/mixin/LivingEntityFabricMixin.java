package com.merlinkitsune.starengine.fabric.mixin;

import com.merlinkitsune.starengine.api.event.core.DefaultedFloat;
import com.merlinkitsune.starengine.api.event.core.EventResult;
import com.merlinkitsune.starengine.api.event.core.MutableInt;
import com.merlinkitsune.starengine.api.event.v1.entity.living.LivingDeathCallback;
import com.merlinkitsune.starengine.api.event.v1.entity.living.LivingDropsCallback;
import com.merlinkitsune.starengine.api.event.v1.entity.living.LivingHurtCallback;
import com.merlinkitsune.starengine.api.event.v1.entity.living.MobEffectEvents;
import com.merlinkitsune.starengine.fabric.impl.CapturedDrops;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Objects;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 活体实体的五个事件桥：受伤 / 死亡 / 掉落 / 状态效果施加·移除·到期。
 *
 * <p>注入点逐条复刻 Puzzles 1.20.1（{@code puzzles-lib-QSW0oJPl} = 8.1.36）：
 * <ul>
 *   <li>受伤：{@code actuallyHurt} HEAD(可取消) + {@code @ModifyVariable}(HEAD, ordinal=0, argsOnly)；</li>
 *   <li>死亡：{@code die} HEAD(可取消)，另有 {@code die} TAIL 兜底派发掉落；</li>
 *   <li>掉落：{@code dropAllDeathLoot} 的 STORE(ordinal=0) 取抢夺等级、
 *       {@code lastHurtByPlayerTime} 字段读取前开窗口、TAIL 派发；</li>
 *   <li>效果：{@code addEffect} 的 STORE(ordinal=1)、{@code removeEffect} HEAD(可取消)、
 *       {@code tickEffects} 的 {@code Iterator#remove} 处 {@code @ModifyVariable}。</li>
 * </ul>
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityFabricMixin {
    /** 掉落收集窗口用的抢夺等级（{@code dropAllDeathLoot} 的 STORE(ordinal=0)）。 */
    @Unique
    private MutableInt starengine$lootingLevel;
    /** HEAD 与 {@code @ModifyVariable} 之间传递的伤害入参。 */
    @Unique
    private DefaultedFloat starengine$damageAmount;

    @Shadow
    protected int lastHurtByPlayerTime;

    // ------------------------------------------------------------------ 受伤

    @Inject(method = "actuallyHurt", at = @At("HEAD"), cancellable = true)
    private void starengine$onActuallyHurt(DamageSource damageSource, float damageAmount, CallbackInfo callback) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!self.isInvulnerableTo(damageSource)) {
            this.starengine$damageAmount = DefaultedFloat.fromValue(damageAmount);
            if (LivingHurtCallback.fire(self, damageSource, this.starengine$damageAmount).isInterrupt()) {
                callback.cancel();
            }
        }
    }

    @ModifyVariable(method = "actuallyHurt", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private float starengine$modifyDamageAmount(float damageAmount, DamageSource damageSource) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!self.isInvulnerableTo(damageSource)) {
            DefaultedFloat amount = Objects.requireNonNull(this.starengine$damageAmount, "damage amount is null");
            damageAmount = amount.getAsOptionalFloat().orElse(damageAmount);
            this.starengine$damageAmount = null;
        }
        return damageAmount;
    }

    // ------------------------------------------------------------------ 死亡

    @Inject(method = "die", at = @At("HEAD"), cancellable = true)
    private void starengine$onDeath(DamageSource damageSource, CallbackInfo callback) {
        if (LivingDeathCallback.fire((LivingEntity) (Object) this, damageSource).isInterrupt()) {
            callback.cancel();
        }
    }

    @Inject(method = "die", at = @At("TAIL"))
    private void starengine$flushDropsOnDeath(DamageSource damageSource, CallbackInfo callback) {
        this.starengine$flushCapturedDrops(damageSource);
    }

    // ------------------------------------------------------------------ 掉落

    @ModifyVariable(method = "dropAllDeathLoot", at = @At("STORE"), ordinal = 0)
    private int starengine$captureLootingLevel(int lootingLevel, DamageSource damageSource) {
        this.starengine$lootingLevel = MutableInt.fromValue(lootingLevel);
        return this.starengine$lootingLevel.getAsInt();
    }

    @Inject(
            method = "dropAllDeathLoot",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/world/entity/LivingEntity;lastHurtByPlayerTime:I",
                    shift = At.Shift.BEFORE
            )
    )
    private void starengine$openDropsWindow(DamageSource damageSource, CallbackInfo callback) {
        ((CapturedDrops) (Object) this).starengine$acceptCapturedDrops(new ArrayList<>());
    }

    @Inject(method = "dropAllDeathLoot", at = @At("TAIL"))
    private void starengine$finishDrops(DamageSource damageSource, CallbackInfo callback) {
        this.starengine$flushCapturedDrops(damageSource);
        this.starengine$lootingLevel = null;
    }

    /**
     * 关闭捕获窗口并派发 {@code LivingDropsCallback}；**只有 PASS 才**把整批掉落放进世界。
     *
     * <p>{@code ALLOW} / {@code DENY} / {@code INTERRUPT} 都丢弃整批（与 Forge 的
     * {@code LivingDropsEvent} cancel 语义对齐）。
     */
    @Unique
    private void starengine$flushCapturedDrops(DamageSource damageSource) {
        LivingEntity self = (LivingEntity) (Object) this;
        CapturedDrops duck = (CapturedDrops) (Object) this;
        Collection<ItemEntity> drops = duck.starengine$getCapturedDrops();
        if (drops == null) {
            return;
        }
        duck.starengine$acceptCapturedDrops(null);
        int lootingLevel = this.starengine$lootingLevel == null ? 0 : this.starengine$lootingLevel.getAsInt();
        EventResult result = LivingDropsCallback.fire(self, damageSource, drops, lootingLevel,
                this.lastHurtByPlayerTime > 0);
        if (result.isPass()) {
            Level level = self.level();
            for (ItemEntity drop : drops) {
                level.addFreshEntity(drop);
            }
        }
    }

    // ------------------------------------------------------------------ 状态效果

    // ⚠️ 返回值必须是被捕获的 STORE 值。
    //    slot3 = activeEffects.get(effect) 的**旧实例**(首次为 null)，ordinal=1 命中就是它；
    //    若返回新实例，slot3 会由 null 变非 null、翻转 vanilla 的 ifnonnull 分支并跳过
    //    activeEffects.put，效果就加不上(1.21.1 task-4 同型缺陷)。
    @ModifyVariable(
            method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
            at = @At("STORE"),
            ordinal = 1
    )
    private MobEffectInstance starengine$onEffectAdded(MobEffectInstance oldEffectInstance,
                                                      MobEffectInstance effectInstance, Entity source) {
        MobEffectEvents.fireApply((LivingEntity) (Object) this, oldEffectInstance, effectInstance, source);
        return oldEffectInstance;
    }

    @Inject(method = "removeEffect", at = @At("HEAD"), cancellable = true)
    private void starengine$onEffectRemoved(MobEffect effect, CallbackInfoReturnable<Boolean> callback) {
        LivingEntity self = (LivingEntity) (Object) this;
        MobEffectInstance effectInstance = self.getEffect(effect);
        // 空实例守卫：没有该效果时 removeEffect 也会被调用，
        // 照 Puzzles 语义«不派发 Remove»：直接返回。
        if (effectInstance == null) {
            return;
        }
        // 第二道守卫：实例表与 hasEffect 不一致时同样不派发。
        if (!self.hasEffect(effect)) {
            return;
        }
        if (MobEffectEvents.fireRemove(self, effectInstance).isInterrupt()) {
            callback.setReturnValue(false);
        }
    }

    @ModifyVariable(method = "tickEffects", at = @At(value = "INVOKE", target = "Ljava/util/Iterator;remove()V"), ordinal = 0)
    private MobEffectInstance starengine$onEffectExpired(MobEffectInstance effectInstance) {
        MobEffectEvents.fireExpire((LivingEntity) (Object) this, effectInstance);
        return effectInstance;
    }
}
