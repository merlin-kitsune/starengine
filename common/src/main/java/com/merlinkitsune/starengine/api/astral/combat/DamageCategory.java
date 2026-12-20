package com.merlinkitsune.starengine.api.astral.combat;

import java.util.Locale;

/** 伤害钩子的公开分类。由宿主解析具体伤害源，枚举顺序不代表结算优先级。 */
public enum DamageCategory {
    /** 符合骰战条件的近战命中。 */
    DICE_MELEE,
    /** 远程：箭矢、投掷物等非枪械弹射物。 */
    RANGED,
    /** 本模组效果牌与筹码的魔法伤害。 */
    MAGIC,
    /** 枪弹 / 火炮：第三方枪械与火炮伤害。 */
    GUN,
    /** 技能：本模组 {@code astral_dice:skill_damage} 固定点数伤害。 */
    SKILL,
    /** 无法归类。 */
    OTHER,
    /** 反击。独立于普通近战和骰战，不进入主动攻击流程。 */
    COUNTER,
    /** 未进入骰战的近战。 */
    MELEE,
    /** 爆炸。 */
    EXPLOSION,
    /** 原版或其他模组的魔法伤害。 */
    EXTERNAL_MAGIC;

    /** 小写 id，便于脚本与配置按字符串匹配。 */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** 按大小写不敏感的 id 查找；找不到返回 {@code null}。 */
    public static DamageCategory byId(String id) {
        if (id == null) {
            return null;
        }
        for (DamageCategory category : values()) {
            if (category.name().equalsIgnoreCase(id)) {
                return category;
            }
        }
        return null;
    }
}
