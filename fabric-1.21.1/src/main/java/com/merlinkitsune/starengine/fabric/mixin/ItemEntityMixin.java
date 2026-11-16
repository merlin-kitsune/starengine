package com.merlinkitsune.starengine.fabric.mixin;

import com.merlinkitsune.starengine.api.event.core.EventResult;
import com.merlinkitsune.starengine.api.event.v1.entity.player.ItemEntityEvents;
import com.merlinkitsune.starengine.event.EventPoster;
import java.util.UUID;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 玩家拾取掉落物事件（镜像 Puzzles 21.1.66 {@code ItemEntityFabricMixin} 的 TOUCH 部分）。
 *
 * <p>Puzzles 用 {@code @Share LocalRef<ItemStack>} 在两个注入点之间共享原始堆叠，用来给第二个注入点派发
 * Pickup 事件；本库 API 没有 Pickup 事件，因此不注入 {@code Player#take} 那一处、也不需要 {@code @Share}。
 */
@Mixin(ItemEntity.class)
abstract class ItemEntityMixin {

    @Shadow
    public abstract ItemStack getItem();

    @Shadow
    public int pickupDelay;

    @Shadow
    @Nullable
    private UUID target;

    @Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
    private void starengine$onPlayerTouch(Player player, CallbackInfo callback) {
        ItemEntity self = (ItemEntity) (Object) this;
        if (self.level().isClientSide) {
            return;
        }
        if (this.pickupDelay > 0) {
            return;
        }
        ItemStack itemStack = this.getItem();
        Item item = itemStack.getItem();
        int count = itemStack.getCount();
        EventResult result = EventPoster.post(ItemEntityEvents.TOUCH,
                listener -> listener.onItemEntityTouch(player, self), EventResult.PASS);
        if (!result.isInterrupt()) {
            return;
        }
        callback.cancel();
        if (!result.getAsBoolean()) {
            return;
        }
        if (this.pickupDelay != 0) {
            return;
        }
        if (this.target != null && !this.target.equals(player.getUUID())) {
            return;
        }
        if (!player.getInventory().add(itemStack)) {
            return;
        }
        player.take(self, count);
        if (itemStack.isEmpty()) {
            self.discard();
            itemStack.setCount(count);
        }
        player.awardStat(Stats.ITEM_PICKED_UP.get(item), count);
        player.onItemPickup(self);
    }
}
