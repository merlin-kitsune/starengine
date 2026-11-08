package com.merlinkitsune.starengine.fabric.mixin;

import com.merlinkitsune.starengine.api.event.core.DefaultedValue;
import com.merlinkitsune.starengine.api.event.core.EventResult;
import com.merlinkitsune.starengine.api.event.v1.entity.living.LivingChangeTargetCallback;
import com.merlinkitsune.starengine.event.EventPoster;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * {@code Mob#setTarget} 的目标切换事件（镜像 Puzzles 21.1.66 {@code MobFabricMixin}）。
 */
@Mixin(Mob.class)
abstract class MobMixin {

    @Shadow
    @Nullable
    private LivingEntity target;

    @ModifyVariable(method = "setTarget", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private LivingEntity starengine$onChangeTarget(LivingEntity newTarget) {
        LivingEntity self = (LivingEntity) (Object) this;
        DefaultedValue<LivingEntity> result = DefaultedValue.fromValue(newTarget);
        EventResult eventResult = EventPoster.post(LivingChangeTargetCallback.EVENT,
                listener -> listener.onLivingChangeTarget(self, result), EventResult.PASS);
        if (eventResult.isInterrupt()) {
            return this.target;
        }
        return result.getAsOptional().orElse(newTarget);
    }
}
