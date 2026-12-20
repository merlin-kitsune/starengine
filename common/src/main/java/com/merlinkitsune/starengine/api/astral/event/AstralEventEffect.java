package com.merlinkitsune.starengine.api.astral.event;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

/**
 * 事件效果。事件分发器选出受影响玩家后，为每个玩家分别调用一次。
 */
@FunctionalInterface
public interface AstralEventEffect {

    /** 空效果，可用于只发布事件通知的事件。 */
    AstralEventEffect NOOP = (level, triggerer, target, event, source, tier) -> {
    };

    /**
     * 把事件效果施加到一个目标上。
     *
     * @param level     服务端世界
     * @param triggerer 触发者
     * @param target    受影响目标(作用域内某一名玩家)
     * @param event     事件注册项
     * @param source    触发来源
     * @param tier      当前阶级(0 = 无阶级概念的事件)
     */
    void apply(ServerLevel level, Player triggerer, Player target, AstralEvent event,
               AstralEventTrigger source, int tier);
}
