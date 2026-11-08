package com.merlinkitsune.starengine.fabric.mixin;

import com.merlinkitsune.starengine.event.CapturedDropsEntity;
import java.util.Collection;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

/**
 * 死亡掉落的捕获表（镜像 Puzzles 21.1.66 {@code EntityFabricMixin}）。
 *
 * <p>在 {@code spawnAtLocation} 的 {@code Level#addFreshEntity} 注入点用标准 Mixin 的
 * {@code locals = LocalCapture.CAPTURE_FAILHARD} 捕获 {@code ItemEntity} 局部变量：有捕获表时把它塞进表里并
 * {@code setReturnValue(itemEntity)}（从而跳过真正入世界），与 Puzzles 的 {@code @Local} 形状语义一致，
 * 但不需要在编译期引入 MixinExtras。
 */
@Mixin(Entity.class)
abstract class EntityMixin implements CapturedDropsEntity {

    @Unique
    @Nullable
    private Collection<ItemEntity> starengine$capturedDrops;

    @Override
    @Unique
    @Nullable
    public Collection<ItemEntity> starengine$acceptCapturedDrops(@Nullable Collection<ItemEntity> capturedDrops) {
        Collection<ItemEntity> previous = this.starengine$capturedDrops;
        this.starengine$capturedDrops = capturedDrops;
        return previous;
    }

    @Override
    @Unique
    @Nullable
    public Collection<ItemEntity> starengine$getCapturedDrops() {
        return this.starengine$capturedDrops;
    }

    @Inject(method = "spawnAtLocation(Lnet/minecraft/world/item/ItemStack;F)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),
            cancellable = true, locals = LocalCapture.CAPTURE_FAILHARD)
    private void starengine$captureDrop(ItemStack stack, float offsetY, CallbackInfoReturnable<ItemEntity> callback,
            ItemEntity itemEntity) {
        Collection<ItemEntity> capturedDrops = this.starengine$capturedDrops;
        if (capturedDrops != null) {
            capturedDrops.add(itemEntity);
            callback.setReturnValue(itemEntity);
        }
    }
}
