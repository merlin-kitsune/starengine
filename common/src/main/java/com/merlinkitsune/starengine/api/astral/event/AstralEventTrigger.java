package com.merlinkitsune.starengine.api.astral.event;

/**
 * 事件触发方式(触发器)。事件注册时必须声明自己允许哪些来源。
 */
public enum AstralEventTrigger {
    /** 立牌主动技能，例如确认大侦探事件选择器中的选项。 */
    ACTIVE_SKILL,
    /** 击杀「隐匿调查」目标 —— <b>唯一</b>允许提升「调查阶段」事件阶级的来源。 */
    INVESTIGATION_KILL,
    /** 玩家使用「抽事件」物品。 */
    ITEM_USE,
    /** 玩家使用「抽事件」方块。 */
    BLOCK_USE,
    /** 自定义/其它来源(命令、脚本、后续事件系统扩展)。 */
    CUSTOM
}
