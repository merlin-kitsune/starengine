package com.merlinkitsune.starengine.fabric.mixin;

import com.merlinkitsune.starengine.api.event.v1.entity.living.LivingDeathCallback;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 服务端玩家的死亡桥。
 *
 * <p><b>注入点不是 HEAD</b>：{@code ServerPlayer#die} 在 {@code gameEvent(GameEvent)}
 * 之后才真正开始处理死亡（广播、掉落、复活界面），Puzzles 1.20.1 选择
 * {@code INVOKE ServerPlayer;gameEvent(Lnet/minecraft/world/level/gameevent/GameEvent;)V}
 * 之后（{@code shift = AFTER}）可取消。照抄。
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerFabricMixin {
    @Inject(
            method = "die",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerPlayer;gameEvent(Lnet/minecraft/world/level/gameevent/GameEvent;)V",
                    shift = At.Shift.AFTER
            ),
            cancellable = true
    )
    private void starengine$onDeath(DamageSource damageSource, CallbackInfo callback) {
        if (LivingDeathCallback.fire((ServerPlayer) (Object) this, damageSource).isInterrupt()) {
            callback.cancel();
        }
    }
}
