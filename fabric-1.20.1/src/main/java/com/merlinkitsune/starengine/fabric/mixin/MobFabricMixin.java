package com.merlinkitsune.starengine.fabric.mixin;

import com.merlinkitsune.starengine.api.event.core.DefaultedValue;
import com.merlinkitsune.starengine.api.event.core.EventResult;
import com.merlinkitsune.starengine.api.event.v1.entity.living.LivingChangeTargetCallback;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * 生物改变攻击目标（{@code Mob#setTarget}）。
 *
 * <p>返回值是「最终要写进 {@code target} 字段的值」：监听器 {@code INTERRUPT} 时回退到旧目标
 * （{@code field_6199} = {@code Mob#target}），否则用监听器改写值、未改写则用原值。
 */
@Mixin(Mob.class)
public abstract class MobFabricMixin {
    @Shadow
    private LivingEntity target;

    @ModifyVariable(method = "setTarget", at = @At("HEAD"), ordinal = 0)
    private LivingEntity starengine$onChangeTarget(LivingEntity newTarget) {
        DefaultedValue<LivingEntity> target = DefaultedValue.fromValue(newTarget);
        EventResult result = LivingChangeTargetCallback.fire((Mob) (Object) this, target);
        return result.isInterrupt() ? this.target : target.getAsOptional().orElse(newTarget);
    }
}
