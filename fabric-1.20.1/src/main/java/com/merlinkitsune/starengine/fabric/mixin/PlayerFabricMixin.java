package com.merlinkitsune.starengine.fabric.mixin;

import com.merlinkitsune.starengine.api.event.core.DefaultedFloat;
import com.merlinkitsune.starengine.api.event.v1.entity.living.LivingDeathCallback;
import com.merlinkitsune.starengine.api.event.v1.entity.living.LivingHurtCallback;
import java.util.Objects;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 玩家侧的受伤 / 死亡桥（{@code Player} 自己覆写了 {@code die} 与 {@code actuallyHurt}，
 * 因此必须再注入一份，否则玩家收不到事件）。
 *
 * <p>注入点与 Puzzles 1.20.1 一致。注意 {@code Player#die} 内部还会
 * {@code invokespecial LivingEntity#die} ⇒ 玩家死亡事件会**触发两次**
 * （{@code Player.die} 一次、{@code LivingEntity.die} 一次），这是 Puzzles 的既有行为，照抄保真。
 */
@Mixin(Player.class)
public abstract class PlayerFabricMixin {
    @Unique
    private DefaultedFloat starengine$damageAmount;

    @Inject(method = "die", at = @At("HEAD"), cancellable = true)
    private void starengine$onDeath(DamageSource damageSource, CallbackInfo callback) {
        if (LivingDeathCallback.fire((Player) (Object) this, damageSource).isInterrupt()) {
            callback.cancel();
        }
    }

    @Inject(method = "actuallyHurt", at = @At("HEAD"), cancellable = true)
    private void starengine$onActuallyHurt(DamageSource damageSource, float damageAmount, CallbackInfo callback) {
        Player self = (Player) (Object) this;
        if (!self.isInvulnerableTo(damageSource)) {
            this.starengine$damageAmount = DefaultedFloat.fromValue(damageAmount);
            if (LivingHurtCallback.fire(self, damageSource, this.starengine$damageAmount).isInterrupt()) {
                callback.cancel();
            }
        }
    }

    @ModifyVariable(method = "actuallyHurt", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private float starengine$modifyDamageAmount(float damageAmount, DamageSource damageSource) {
        Player self = (Player) (Object) this;
        if (!self.isInvulnerableTo(damageSource)) {
            DefaultedFloat amount = Objects.requireNonNull(this.starengine$damageAmount, "damage amount is null");
            damageAmount = amount.getAsOptionalFloat().orElse(damageAmount);
            this.starengine$damageAmount = null;
        }
        return damageAmount;
    }
}
