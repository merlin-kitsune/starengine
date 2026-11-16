package com.merlinkitsune.starengine.platform;

import com.merlinkitsune.starengine.api.event.core.EventResult;
import com.merlinkitsune.starengine.api.event.v1.entity.player.PlayerEvents;
import com.merlinkitsune.starengine.api.event.v1.level.BlockEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.server.level.ServerLevel;

/**
 * 没法用 Mixin 表达的那两个事件，用 Fabric API 的回调注册（平台侧一次性接线）。
 *
 * <ul>
 *   <li>{@code BlockEvents.BREAK} → {@link PlayerBlockBreakEvents#BEFORE}：<b>只有
 *       {@code EventResult.PASS} 才放行破坏</b>；ALLOW / DENY / INTERRUPT 一律返回 false（取消）。</li>
 *   <li>{@code PlayerEvents.COPY} → {@link ServerPlayerEvents#COPY_FROM}：死亡重生/维度切换时复制数据。</li>
 * </ul>
 *
 * <p>Fabric 的回调参数顺序与门面不同，这里做一次换位；{@code COPY_FROM} 的布尔量叫 {@code alive}
 * （是否存活），门面要的是 {@code wasDeath}，因此取反后传入。
 *
 * <p>只在 {@code onInitialize()} 调一次：Fabric API 的事件是全局 {@code Event}，重复注册会重复派发。
 */
public final class FabricEventBootstrap {
    private FabricEventBootstrap() {
    }

    public static void register() {
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
            // 该回调理论上只在服务端触发；保险起见非 ServerLevel 一律放行
            if (!(level instanceof ServerLevel serverLevel)) {
                return true;
            }
            EventResult result = BlockEvents.fireBreak(serverLevel, pos, state, player, player.getMainHandItem());
            return result.isPass();
        });

        ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) ->
                PlayerEvents.fireCopy(newPlayer, oldPlayer, !alive));
    }
}
