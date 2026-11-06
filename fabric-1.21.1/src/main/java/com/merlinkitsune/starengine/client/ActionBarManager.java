package com.merlinkitsune.starengine.client;

import com.merlinkitsune.starengine.component.GameplayConstants;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * 客户端 actionbar 管理器:以指定时长显示消息,并在最后 1 秒(默认 20 tick)淡出。
 * 总时长上限取 GameplayConstants.ACTIONBAR_DURATION_TICKS(默认 3 秒/60 tick),超出部分被截断,避免长时间显示。
 *
 * <h2>1.21.1 平台差异</h2>
 * <p>{@code render} 的第二个参数由 1.20.1 的 {@code float partialTick} 改为 1.21.1 的
 * {@link DeltaTracker}(原版 1.21 把 partialTick 包装成 {@code DeltaTracker};Fabric 的
 * {@code HudRenderCallback#onHudRender(GuiGraphics, DeltaTracker)} 直接传它)。
 * <p>本类只用绝对值定位,不需要帧间插值 ⇒ {@code deltaTracker} 仅用于对齐签名,不参与计算。
 */
public final class ActionBarManager {
    private static Component message;
    private static long endTick;

    private ActionBarManager() {
    }

    // 显示消息:实际时长取 min(指定时长, 总时长上限),防止超时长时间显示
    public static void show(Component msg, int ticks) {
        message = msg;
        int capped = Math.max(1, Math.min(ticks, GameplayConstants.ACTIONBAR_DURATION_TICKS));
        endTick = currentTick() + capped;
    }

    public static void show(Component msg) {
        show(msg, GameplayConstants.ACTIONBAR_DURATION_TICKS);
    }

    public static void clear() {
        message = null;
    }

    // 当前是否正在显示指定消息
    public static boolean isShowing(Component msg) {
        return message != null && message.equals(msg);
    }

    private static long currentTick() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null ? mc.level.getGameTime() : 0;
    }

    public static void render(GuiGraphics guiGraphics, DeltaTracker deltaTracker) {
        if (message == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.font == null) {
            message = null;
            return;
        }
        long remaining = endTick - mc.level.getGameTime();
        if (remaining <= 0) {
            message = null;
            return;
        }
        int fadeTicks = GameplayConstants.ACTIONBAR_FADE_TICKS;
        int alpha = remaining > fadeTicks ? 255 : (int) (remaining * 255 / (double) fadeTicks);
        int x = guiGraphics.guiWidth() / 2 - mc.font.width(message) / 2;
        // y 用原版 1.21.1 的 actionbar 基线:screenHeight - 68(原版 Gui#renderOverlayMessage 的
        // translate 即在 height - 68;物品名在 height - 59 ⇒ 恒差 9px、不会重叠)。
        // 注:NeoForge 1.21+ 的 Gui 补丁引入 leftHeight/rightHeight 动态上抬,那是加载器补丁,
        // Fabric 侧的原版没有 ⇒ 本线**刻意**用固定 68,与 1.20.1 fabric 线保持一致。
        int y = guiGraphics.guiHeight() - 68;
        int color = (alpha << 24) | 0xFFFFFF;
        guiGraphics.drawString(mc.font, message, x, y, color, true);
    }
}
