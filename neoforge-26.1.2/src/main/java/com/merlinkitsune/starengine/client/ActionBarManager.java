package com.merlinkitsune.starengine.client;

import com.merlinkitsune.starengine.component.GameplayConstants;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/**
 * 客户端 actionbar 管理器(NeoForge 26.1.2 版):以指定时长显示消息,并在最后 1 秒(默认 20 tick)淡出。
 * 总时长上限取 {@link GameplayConstants#ACTIONBAR_DURATION_TICKS}(可由消费方配置推送),超出部分被截断,
 * 避免长时间显示。
 *
 * <p>与 1.21.1 侧的差异:26.1.2 的渲染回调提供的是
 * {@link GuiGraphicsExtractor}(1.21.1 为 {@code GuiGraphics}),
 * 且 {@code text(...)} 的签名不同 —— 这正是「同名类各平台一份」的既有约定。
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

    private static long currentTick() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null ? mc.level.getGameTime() : 0;
    }

    public static void render(GuiGraphicsExtractor guiGraphics, DeltaTracker deltaTracker) {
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
        // 跟随两侧状态条的最大高度，额外血量行出现时也与物品名保持 9 px 间距。
        int yShift = Math.max(mc.gui.leftHeight, mc.gui.rightHeight) + (68 - 59);
        int y = guiGraphics.guiHeight() - Math.max(yShift, 68);
        int color = (alpha << 24) | 0xFFFFFF;
        guiGraphics.text(mc.font, message, x, y, color, true);
    }
}
