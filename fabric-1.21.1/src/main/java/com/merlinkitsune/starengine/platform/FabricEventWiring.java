package com.merlinkitsune.starengine.platform;

import com.merlinkitsune.starengine.api.event.core.EventResult;
import com.merlinkitsune.starengine.api.event.v1.entity.player.PlayerCopyEvents;
import com.merlinkitsune.starengine.api.event.v1.level.BlockEvents;
import com.merlinkitsune.starengine.event.EventPoster;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;

/**
 * 需要 Fabric API 原生事件、无法用 mixin 覆盖的两处接线。
 *
 * <p>只注册平台回调桥，不注册任何注册表条目、不引入事件总线（库的约束）。
 */
public final class FabricEventWiring {

    private FabricEventWiring() {
    }

    public static void register() {
        // BlockEvents.BREAK：只有 PASS 才放行破坏
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
            EventResult result = EventPoster.post(BlockEvents.BREAK,
                    listener -> listener.onBlockBreak(level, pos, state, player, player.getMainHandItem()),
                    EventResult.PASS);
            return result.isPass();
        });
        // PlayerCopyEvents.COPY：Fabric 的 COPY_FROM 语义为 (oldPlayer, newPlayer, alive)
        ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) ->
                PlayerCopyEvents.COPY.post(listener -> listener.onPlayerCopy(newPlayer, oldPlayer, !alive)));
    }
}
