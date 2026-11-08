package com.merlinkitsune.starengine.fabric.mixin;

import com.merlinkitsune.starengine.api.event.core.DefaultedFloat;
import com.merlinkitsune.starengine.api.event.core.EventResult;
import com.merlinkitsune.starengine.api.event.v1.entity.living.LivingDeathCallback;
import com.merlinkitsune.starengine.api.event.v1.entity.living.LivingHurtCallback;
import com.merlinkitsune.starengine.event.EventPoster;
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
 * {@code Player} 自己覆盖了 {@code actuallyHurt}/{@code die}，因此需要单独的注入点
 * （镜像 Puzzles 21.1.66 {@code PlayerFabricMixin}）。
 */
@Mixin(Player.class)
abstract class PlayerMixin {

    @Unique
    private DefaultedFloat starengine$playerDamageAmount;

    @Inject(method = "actuallyHurt", at = @At("HEAD"), cancellable = true)
    protected void starengine$onActuallyHurt(DamageSource damageSource, float damageAmount, CallbackInfo callback) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!self.isInvulnerableTo(damageSource)) {
            this.starengine$playerDamageAmount = DefaultedFloat.fromValue(damageAmount);
            EventResult result = EventPoster.post(LivingHurtCallback.EVENT,
                    listener -> listener.onLivingHurt(self, damageSource, this.starengine$playerDamageAmount),
                    EventResult.PASS);
            if (result.isInterrupt()) {
                callback.cancel();
            }
        }
    }

    @ModifyVariable(method = "actuallyHurt", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    protected float starengine$modifyDamageAmount(float damageAmount, DamageSource damageSource) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!self.isInvulnerableTo(damageSource)) {
            Objects.requireNonNull(this.starengine$playerDamageAmount, "damage amount is null");
            damageAmount = this.starengine$playerDamageAmount.getAsOptionalFloat().orElse(damageAmount);
            this.starengine$playerDamageAmount = null;
        }
        return damageAmount;
    }

    @Inject(method = "die", at = @At("HEAD"), cancellable = true)
    public void starengine$onDie(DamageSource damageSource, CallbackInfo callback) {
        LivingEntity self = (LivingEntity) (Object) this;
        EventResult result = EventPoster.post(LivingDeathCallback.EVENT,
                listener -> listener.onLivingDeath(self, damageSource), EventResult.PASS);
        if (result.isInterrupt()) {
            callback.cancel();
        }
    }
}
