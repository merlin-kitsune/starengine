package com.merlinkitsune.starengine.fabric.mixin;

import com.merlinkitsune.starengine.fabric.mixin.ducks.CapturedDrops;
import java.util.Collection;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

/**
 * 掉落捕获：死亡掉落窗口内拦下 {@code spawnAtLocation} 生成的物品实体。
 *
 * <p>注入点与 Puzzles 1.20.1 一致：{@code spawnAtLocation(ItemStack,float)} 里
 * {@code Level#addFreshEntity} 调用处（cancellable + {@code locals = CAPTURE_FAILHARD}），
 * 把局部变量里的 {@link ItemEntity} 收进捕获表并直接返回它。
 */
@Mixin(Entity.class)
public abstract class EntityFabricMixin implements CapturedDrops {
    @Unique
    private Collection<ItemEntity> starengine$capturedDrops;

    @Override
    public void starengine$acceptCapturedDrops(Collection<ItemEntity> drops) {
        this.starengine$capturedDrops = drops;
    }

    @Override
    public Collection<ItemEntity> starengine$getCapturedDrops() {
        return this.starengine$capturedDrops;
    }

    @Inject(
            method = "spawnAtLocation(Lnet/minecraft/world/item/ItemStack;F)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"
            ),
            locals = LocalCapture.CAPTURE_FAILHARD,
            cancellable = true
    )
    private void starengine$captureSpawnedItem(ItemStack stack, float offsetY,
                                               CallbackInfoReturnable<ItemEntity> callback, ItemEntity itemEntity) {
        Collection<ItemEntity> drops = this.starengine$capturedDrops;
        if (drops != null) {
            drops.add(itemEntity);
            callback.setReturnValue(itemEntity);
        }
    }
}
