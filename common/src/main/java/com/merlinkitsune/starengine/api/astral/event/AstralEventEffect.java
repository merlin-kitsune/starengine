package com.merlinkitsune.starengine.api.astral.event;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;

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

    /**
     * A real non-player source may trigger a public event. Legacy player callbacks see a null
     * triggerer in that case, as when a player logged out before settlement. They never see a fake player.
     */
    default void applyFrom(ServerLevel level, LivingEntity triggerer, Player target, AstralEvent event,
                           AstralEventTrigger source, int tier) {
        apply(level, triggerer instanceof Player player ? player : null, target, event, source, tier);
    }

    @FunctionalInterface
    interface FromEntity {
        void apply(ServerLevel level, LivingEntity triggerer, Player target, AstralEvent event,
                   AstralEventTrigger source, int tier);
    }

    /** Preserve attribution for a player-targeting effect that also understands non-player sources. */
    static AstralEventEffect fromEntity(FromEntity effect) {
        java.util.Objects.requireNonNull(effect);
        return new AstralEventEffect() {
            @Override public void apply(ServerLevel level, Player triggerer, Player target, AstralEvent event,
                                        AstralEventTrigger source, int tier) {
                effect.apply(level, triggerer, target, event, source, tier);
            }
            @Override public void applyFrom(ServerLevel level, LivingEntity triggerer, Player target, AstralEvent event,
                                            AstralEventTrigger source, int tier) {
                effect.apply(level, triggerer, target, event, source, tier);
            }
        };
    }
}
