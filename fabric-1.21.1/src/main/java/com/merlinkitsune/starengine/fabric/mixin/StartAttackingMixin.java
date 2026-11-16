package com.merlinkitsune.starengine.fabric.mixin;

import com.merlinkitsune.starengine.api.event.core.DefaultedValue;
import com.merlinkitsune.starengine.api.event.core.EventResult;
import com.merlinkitsune.starengine.api.event.v1.entity.living.LivingChangeTargetCallback;
import com.merlinkitsune.starengine.event.EventPoster;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.StartAttacking;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * {@code StartAttacking} 的 lambda（named mapping {@code method_47123}）里也有一条目标写入路径，
 * 与 {@code Mob#setTarget} 不同，必须单独注入（镜像 Puzzles 21.1.66 {@code StartAttackingFabricMixin}）。
 *
 * <p>选择器刻意使用名称 {@code method_47123} 而不是 {@code lambda$create$1}：前者是 1.21.1 named 映射里的真实
 * lambda 名，不受 refmap 是否重映射 lambda 名的影响；后者在不同映射/重编译下会漂。
 */
@Mixin(StartAttacking.class)
abstract class StartAttackingMixin {

    @Unique
    private static boolean starengine$changeTargetInterrupted;

    @ModifyVariable(method = "method_47123", at = @At(value = "LOAD", ordinal = 1), ordinal = 0)
    private static LivingEntity starengine$onChangeTarget(LivingEntity entity, Predicate<?> canAttack,
            Function<?, ?> targetFinder, MemoryAccessor<?, ?> memoryAccessor, MemoryAccessor<?, ?> memoryAccessor2,
            ServerLevel level, Mob mob, long time) {
        DefaultedValue<LivingEntity> result = DefaultedValue.fromValue(entity);
        EventResult eventResult = EventPoster.post(LivingChangeTargetCallback.EVENT,
                listener -> listener.onLivingChangeTarget(mob, result), EventResult.PASS);
        starengine$changeTargetInterrupted = eventResult.isInterrupt();
        return result.getAsOptional().orElse(entity);
    }

    @Inject(method = "method_47123",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/ai/behavior/declarative/MemoryAccessor;set(Ljava/lang/Object;)V"),
            cancellable = true)
    private static void starengine$onSetTarget(Predicate<?> canAttack, Function<?, ?> targetFinder,
            MemoryAccessor<?, ?> memoryAccessor, MemoryAccessor<?, ?> memoryAccessor2, ServerLevel level, Mob mob,
            long time, CallbackInfoReturnable<Boolean> callback) {
        if (starengine$changeTargetInterrupted) {
            starengine$changeTargetInterrupted = false;
            callback.setReturnValue(false);
        }
    }
}
