package com.merlinkitsune.starengine.api.event.v1.entity.player;

import com.merlinkitsune.starengine.api.event.core.EventInvoker;
import com.merlinkitsune.starengine.api.event.core.EventResult;
import com.merlinkitsune.starengine.api.event.core.MutableFloat;
import com.merlinkitsune.starengine.api.event.core.MutableInt;
import com.merlinkitsune.starengine.api.event.core.MutableValue;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * 铁砧事件（镜像 Puzzles 21.1.66 {@code AnvilEvents}）。
 */
public final class AnvilEvents {

    public static final EventInvoker<Update> UPDATE = new EventInvoker<>();

    public static final EventInvoker<Use> USE = new EventInvoker<>();

    private AnvilEvents() {
    }

    /**
     * 在 {@code AnvilMenu#createResult} 的 HEAD 派发。
     *
     * <p>{@code PASS} 走原版逻辑；{@code ALLOW} 采用回调写回的 output/消耗；{@code INTERRUPT}/{@code DENY} 留空结果。
     */
    @FunctionalInterface
    public interface Update {

        EventResult onAnvilUpdate(ItemStack leftInput, ItemStack rightInput, MutableValue<ItemStack> output, String itemName,
                MutableInt enchantmentCost, MutableInt materialCost, Player player);
    }

    /** 在 {@code AnvilMenu#onTake} 派发；回调可写回 {@code breakChance}（默认 0.12）。 */
    @FunctionalInterface
    public interface Use {

        void onAnvilUse(Player player, ItemStack leftInput, ItemStack rightInput, ItemStack output, MutableFloat breakChance);
    }
}
