package com.merlinkitsune.starengine.fabric.mixin;

import com.merlinkitsune.starengine.api.event.core.EventResult;
import com.merlinkitsune.starengine.api.event.v1.entity.living.LivingDeathCallback;
import com.merlinkitsune.starengine.event.EventPoster;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@code ServerPlayer#die} 覆盖了 {@code Player#die} 且不调 super，所以必须单独注入
 * （镜像 Puzzles 21.1.66 {@code ServerPlayerFabricMixin}）。
 */
@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {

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
