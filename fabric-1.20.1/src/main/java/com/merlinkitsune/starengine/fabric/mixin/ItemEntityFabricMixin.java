package com.merlinkitsune.starengine.fabric.mixin;

import com.merlinkitsune.starengine.api.event.v1.entity.player.PlayerEvents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 物品拾取（{@code PlayerEvents.ITEM_PICKUP}）。
 *
 * <p>注入点与 Puzzles 1.20.1 一致，走 <b>原版 {@code ItemEntity#playerTouch}</b>
 * （不是 Fabric API）：HEAD 处先记下「拾取前的整堆数量」，到
 * {@code Player#take(Entity,int)} 调用点再派发。
 *
 * <p>为什么数量要相减：{@code playerTouch} 里 {@code player.getInventory().add(itemstack)}
 * 发生在 {@code take} <b>之前</b>，调用 add 时那摞物品已经被扣掉了；所以
 * 「拾取前数量 − 当前数量」才是本次真正拾取的数量。
 *
 * <p>注解 target 的 owner 必须是 {@code Player}：{@code take(Entity,int)} 在 1.20.1 声明在
 * {@code LivingEntity} 上，但 {@code playerTouch} 字节码里的 invokevirtual owner 是 {@code Player}。
 *
 * <p>（Puzzles 在 HEAD 处重写了整段 vanilla 逻辑以顺带派发它自己的 ITEM_TOUCH；本库不提供
 * ITEM_TOUCH，因此 HEAD 只做捕获、不重写 vanilla，行为等价而改动面更小。）
 */
@Mixin(ItemEntity.class)
public abstract class ItemEntityFabricMixin {
    /** 拾取前的堆叠快照；不在 {@code playerTouch} 内时是 {@link ItemStack#EMPTY}。 */
    @Unique
    private ItemStack starengine$pickedUpItem = ItemStack.EMPTY;

    @Shadow
    public abstract ItemStack getItem();

    @Inject(method = "playerTouch", at = @At("HEAD"))
    private void starengine$capturePickedUpItem(Player player, CallbackInfo callback) {
        this.starengine$pickedUpItem = this.getItem().copy();
    }

    @Inject(
            method = "playerTouch",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;take(Lnet/minecraft/world/entity/Entity;I)V"
            )
    )
    private void starengine$onItemPickup(Player player, CallbackInfo callback) {
        ItemStack pickedUp = this.starengine$pickedUpItem;
        this.starengine$pickedUpItem = ItemStack.EMPTY;
        if (pickedUp.isEmpty()) {
            return;
        }
        // 「拾取前数量 − 当前数量」= 本次真正被拾取的数量（Inventory#add 先于 take 生效）
        pickedUp.setCount(pickedUp.getCount() - this.getItem().getCount());
        PlayerEvents.fireItemPickup(player, (ItemEntity) (Object) this, pickedUp);
    }
}
