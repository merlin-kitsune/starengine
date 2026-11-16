package com.merlinkitsune.starengine.api.event.v1.level;

import com.merlinkitsune.starengine.api.event.core.EventInvoker;
import com.merlinkitsune.starengine.api.event.core.EventResult;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 方块事件（镜像 Puzzles 21.1.66 {@code BlockEvents}）。
 */
public final class BlockEvents {

    public static final EventInvoker<Break> BREAK = new EventInvoker<>();

    private BlockEvents() {
    }

    /** 由 Fabric API {@code PlayerBlockBreakEvents.BEFORE} 派发；只有 {@code PASS} 放行破坏。 */
    @FunctionalInterface
    public interface Break {

        EventResult onBlockBreak(Level level, BlockPos pos, BlockState state, Player player, ItemStack tool);
    }
}
