package com.merlinkitsune.starengine.api.event.v1.entity.player;

import com.merlinkitsune.starengine.api.event.core.EventInvoker;
import com.merlinkitsune.starengine.api.event.core.MutableFloat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * 玩家从铁砧取走成品时触发（{@code AnvilMenu#onTake}，扣材料 / 清空输入槽之前）。
 *
 * <p>{@code breakChance} 是**铁砧损坏概率**的可变值，初值 {@code 0.12f}；写回后的终值会在
 * {@code onTake} 尾部用于判损坏。回调是 void（不可取消）。
 */
@FunctionalInterface
public interface AnvilRepairCallback {
    /** 全局唯一实例，监听器在这里注册。 */
    EventInvoker<AnvilRepairCallback> EVENT = new EventInvoker<>();

    void onAnvilRepair(Player player, ItemStack left, ItemStack right, ItemStack output, MutableFloat breakChance);

    /** 派发（void，无短路语义）。 */
    static void fire(Player player, ItemStack left, ItemStack right, ItemStack output, MutableFloat breakChance) {
        EVENT.post(listener -> listener.onAnvilRepair(player, left, right, output, breakChance));
    }
}
