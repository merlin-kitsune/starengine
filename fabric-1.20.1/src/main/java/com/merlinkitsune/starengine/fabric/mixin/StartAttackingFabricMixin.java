package com.merlinkitsune.starengine.fabric.mixin;

import com.merlinkitsune.starengine.api.event.core.DefaultedValue;
import com.merlinkitsune.starengine.api.event.core.EventResult;
import com.merlinkitsune.starengine.api.event.v1.entity.living.LivingChangeTargetCallback;
import java.util.Optional;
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
 * 大脑行为 {@code StartAttacking} 改变攻击目标的路径（不经过 {@code Mob#setTarget}）。
 *
 * <p>目标方法用本机 named jar 里的真实名 {@code method_47123}：
 * {@code private static boolean method_47123(Predicate, Function, MemoryAccessor, MemoryAccessor, ServerLevel, Mob, long)}
 * —— 该名字在 dev（Mojmap）与生产（intermediary）里都稳定，不必依赖 {@code lambda$create$1} 与 refmap。
 *
 * <p><b>与 Puzzles 的差异（已验证并有意偏离）</b>：Puzzles 用
 * {@code @ModifyVariable(at=@At(value="LOAD", ordinal=1), ordinal=0)}。按 {@code method_47123}
 * 的实际字节码，slot 1 是 {@code Function targetFinder}（{@code aload 1} 之后接
 * {@code Function.apply}），类型与 handler 的 {@code LivingEntity} 参数不符；而候选目标来自
 * {@code Optional.get()} 之后的 {@code astore 9}。这里改成按类型过滤的 STORE 形态
 * （{@code at=@At("STORE"), ordinal=0}），命中的正是那个 {@code LivingEntity} 局部变量。
 */
@Mixin(StartAttacking.class)
public abstract class StartAttackingFabricMixin {
    /** {@code INTERRUPT} 信号：等到写入记忆之前再把整段行为取消。 */
    @Unique
    private static boolean starengine$cancelChangeTarget;

    @ModifyVariable(method = "method_47123", at = @At("STORE"), ordinal = 0)
    private static <E extends Mob> LivingEntity starengine$onChangeTarget(
            LivingEntity entity, Predicate<E> canAttack, Function<E, Optional<? extends LivingEntity>> targetFinder,
            MemoryAccessor<?, ?> attackTarget, MemoryAccessor<?, ?> attackTargetExpireTime,
            ServerLevel level, Mob mob, long gameTime) {
        DefaultedValue<LivingEntity> target = DefaultedValue.fromValue(entity);
        EventResult result = LivingChangeTargetCallback.fire(mob, target);
        starengine$cancelChangeTarget = result.isInterrupt();
        return target.getAsOptional().orElse(entity);
    }

    @Inject(
            method = "method_47123",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/ai/behavior/declarative/MemoryAccessor;set(Ljava/lang/Object;)V"
            ),
            cancellable = true
    )
    private static <E extends Mob> void starengine$cancelIfInterrupted(
            Predicate<E> canAttack, Function<E, Optional<? extends LivingEntity>> targetFinder,
            MemoryAccessor<?, ?> attackTarget, MemoryAccessor<?, ?> attackTargetExpireTime,
            ServerLevel level, Mob mob, long gameTime, CallbackInfoReturnable<Boolean> callback) {
        if (starengine$cancelChangeTarget) {
            starengine$cancelChangeTarget = false;
            callback.setReturnValue(false);
        }
    }
}
