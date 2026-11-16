package com.merlinkitsune.starengine.api.event.v1.entity.player;

import com.merlinkitsune.starengine.api.event.core.EventInvoker;
import net.minecraft.server.level.ServerPlayer;

/**
 * 玩家克隆/重生数据复制事件（镜像 Puzzles 21.1.66 {@code PlayerCopyEvents}）。
 */
public final class PlayerCopyEvents {

    public static final EventInvoker<Copy> COPY = new EventInvoker<>();

    private PlayerCopyEvents() {
    }

    /** 由 Fabric API {@code ServerPlayerEvents.COPY_FROM} 派发；{@code wasDeath} 即 {@code !alive}。 */
    @FunctionalInterface
    public interface Copy {

        void onPlayerCopy(ServerPlayer newPlayer, ServerPlayer oldPlayer, boolean wasDeath);
    }
}
