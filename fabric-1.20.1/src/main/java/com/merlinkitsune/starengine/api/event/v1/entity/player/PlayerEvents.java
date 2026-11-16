package com.merlinkitsune.starengine.api.event.v1.entity.player;

import com.merlinkitsune.starengine.api.event.core.EventInvoker;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * 玩家生命周期的两类回调（消费方只用到这两条）。
 *
 * <p>与 Puzzles 一致：两者都是 **void**（只通知，不可取消）。
 */
public final class PlayerEvents {
    /** 玩家克隆（死亡重生 / 换维度）时，把旧玩家的数据复制到新玩家。 */
    public static final EventInvoker<Copy> COPY = new EventInvoker<>();
    /** 玩家拾取物品实体时（{@code Player#take} 之前）。 */
    public static final EventInvoker<ItemPickup> ITEM_PICKUP = new EventInvoker<>();

    private PlayerEvents() {
    }

    /**
     * 玩家克隆回调。
     *
     * <p>参数顺序按 Puzzles：{@code newPlayer} 在前、{@code oldPlayer} 在后；
     * {@code wasDeath} 表示这次克隆是不是死亡重生。
     */
    @FunctionalInterface
    public interface Copy {
        void onCopy(ServerPlayer newPlayer, ServerPlayer oldPlayer, boolean wasDeath);
    }

    /** 拾取回调；{@code stack} 是本次真正被拾取的数量。 */
    @FunctionalInterface
    public interface ItemPickup {
        void onItemPickup(Player player, ItemEntity itemEntity, ItemStack stack);
    }

    /** 派发 {@link #COPY}。 */
    public static void fireCopy(ServerPlayer newPlayer, ServerPlayer oldPlayer, boolean wasDeath) {
        COPY.post(listener -> listener.onCopy(newPlayer, oldPlayer, wasDeath));
    }

    /** 派发 {@link #ITEM_PICKUP}。 */
    public static void fireItemPickup(Player player, ItemEntity itemEntity, ItemStack stack) {
        ITEM_PICKUP.post(listener -> listener.onItemPickup(player, itemEntity, stack));
    }
}
