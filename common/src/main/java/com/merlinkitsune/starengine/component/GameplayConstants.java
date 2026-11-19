package com.merlinkitsune.starengine.component;


/**
 * 库级通用玩法常量。
 *
 * <p>本类只保留跨消费方通用的 seam：actionbar 显示时长、事件作用队伍、目标选择半径、
 * 枪械伤害开关，以及首次加入赠送规则书的配置位。星骰内容数值（星光上限、立牌冷却、
 * 卡牌槽位、效果牌冷却等）已搬到消费方 mod 的
 * {@code com.merlinkitsune.astral_dice.component.AstralGameplayConstants}
 * （1.2.0-pre.4 的归属调整）。
 *
 * <p>「仍从配置文件读取」的少量字段必须保持**非 final**：
 * 它们由消费方在配置加载完成后推入的值快照写入({@link #applyConfig(GameplayConfigValues)}),
 * 改成 final 会让编译期内联导致配置不生效。
 */
public final class GameplayConstants {
    // 是否在玩家第一次加入世界时给予《恋的规则书》(默认 true)
    public static boolean GIVE_GUIDE_BOOK_ON_FIRST_JOIN = true;

    // 事件是否作用于 Minecraft 同队玩家
    public static boolean EVENT_APPLY_MC_TEAM = true;
    // 事件是否作用于 FTB Teams 队友(需安装 FTB Teams,API 不符时自动跳过)
    public static boolean EVENT_APPLY_FTB_TEAM = true;
    // 事件是否作用于 OPAC 队伍(需安装 Open Parties and Claims,API 不符时自动跳过)
    public static boolean EVENT_APPLY_OPAC = true;
    /** 是否允许「枪弹/炮弹类」伤害计入法伤（默认 false = 默认屏蔽枪弹伤害，与既有行为一致）。由消费方公共配置 allow_firearm_damage 驱动。 */
    public static boolean ALLOW_FIREARM_DAMAGE = false;

    // actionbar 消息显示总时长上限(单位: tick,固定 3 秒 = 60 tick;2026-10-03 起不再来自配置文件)
    public static int ACTIONBAR_DURATION_TICKS = 60;
    // actionbar 消息最后淡出时长(单位: tick,默认 0.5 秒 = 10 tick)
    // 2026-10-03 起为固定常量:消费方已把 actionbar 两项移出配置文件(不再开放玩家调整),值由消费方常量直接注入
    public static int ACTIONBAR_FADE_TICKS = 10;

    // 目标选择器:可指定目标的最大距离(格)。固定常量 16,不写入配置文件
    public static final int TARGET_SELECT_RADIUS = 16;

    private GameplayConstants() {
    }

    // 应用配置值快照:仅写入「仍可配置」的字段;其余玩法数值由消费方常量类持有。
    public static void applyConfig(GameplayConfigValues config) {
        GIVE_GUIDE_BOOK_ON_FIRST_JOIN = config.giveGuideBookOnFirstJoin();

        EVENT_APPLY_MC_TEAM = config.eventApplyMcTeam();
        EVENT_APPLY_FTB_TEAM = config.eventApplyFtbTeam();
        EVENT_APPLY_OPAC = config.eventApplyOpac();

        ALLOW_FIREARM_DAMAGE = config.allowFirearmDamage();

        ACTIONBAR_DURATION_TICKS = config.actionbarDurationTicks();
        ACTIONBAR_FADE_TICKS = config.actionbarFadeTicks();
    }
}
