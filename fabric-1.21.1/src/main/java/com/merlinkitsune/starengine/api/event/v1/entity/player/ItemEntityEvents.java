package com.merlinkitsune.starengine.api.event.v1.entity.player;

import com.merlinkitsune.starengine.api.event.core.EventInvoker;
import com.merlinkitsune.starengine.api.event.core.EventResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;

/**
 * 掉落物事件（镜像 Puzzles 21.1.66 {@code ItemEntityEvents}）。
 */
public final class ItemEntityEvents {

    public static final EventInvoker<Touch> TOUCH = new EventInvoker<>();

    private ItemEntityEvents() {
    }

    /**
     * 玩家碰到掉落物时派发（{@code ItemEntity#playerTouch} 的 HEAD）。
     *
     * <p>{@code PASS} 交给原版拾取；{@code INTERRUPT} 接管拾取流程，{@code ALLOW} 才真正拾取、{@code DENY} 拒绝拾取。
     */
    @FunctionalInterface
    public interface Touch {

        EventResult onItemEntityTouch(Player player, ItemEntity itemEntity);
    }
}
