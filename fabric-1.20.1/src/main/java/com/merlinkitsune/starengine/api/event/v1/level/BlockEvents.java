package com.merlinkitsune.starengine.api.event.v1.level;

import com.merlinkitsune.starengine.api.event.core.EventInvoker;
import com.merlinkitsune.starengine.api.event.core.EventResult;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 世界（方块）相关回调。本库只镜像消费方用到的 {@link #BREAK}。
 *
 * <p>它走 Fabric API 的 {@code PlayerBlockBreakEvents.BEFORE}（不是 mixin）：
 * 只有返回 {@link EventResult#PASS} 才放行（{@code true}），其余结果一律拦下（{@code false}）。
 */
public final class BlockEvents {
    /** 玩家破坏方块之前。 */
    public static final EventInvoker<Break> BREAK = new EventInvoker<>();

    private BlockEvents() {
    }

    /** 方块破坏回调；返回 {@link EventResult#PASS} 表示允许破坏。 */
    @FunctionalInterface
    public interface Break {
        EventResult onBreakBlock(ServerLevel level, BlockPos pos, BlockState state, Player player, ItemStack tool);
    }

    /** 按注册顺序派发，第一个中断事件链的结果即最终结果。 */
    public static EventResult fireBreak(ServerLevel level, BlockPos pos, BlockState state, Player player, ItemStack tool) {
        EventResult[] result = {EventResult.PASS};
        BREAK.post(listener -> {
            if (result[0].isPass()) {
                result[0] = listener.onBreakBlock(level, pos, state, player, tool);
            }
        });
        return result[0];
    }
}
