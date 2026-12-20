package com.merlinkitsune.starengine.component;

/** Cross-loader defaults. The host updates the mutable values when its configuration loads. */
public final class GameplayConstants {
    public static boolean GIVE_GUIDE_BOOK_ON_FIRST_JOIN = true;
    public static int ACTIONBAR_DURATION_TICKS = 60;
    public static int ACTIONBAR_FADE_TICKS = 10;
    public static final int TARGET_SELECT_RADIUS = 16;

    private GameplayConstants() {}

    public static void applyConfig(GameplayConfigValues config) {
        GIVE_GUIDE_BOOK_ON_FIRST_JOIN = config.giveGuideBookOnFirstJoin();
        ACTIONBAR_DURATION_TICKS = config.actionbarDurationTicks();
        ACTIONBAR_FADE_TICKS = config.actionbarFadeTicks();
    }
}
