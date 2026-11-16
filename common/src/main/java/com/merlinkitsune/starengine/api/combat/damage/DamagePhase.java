package com.merlinkitsune.starengine.api.combat.damage;

/**
 * 伤害链阶段。平台桥按顺序派发，监听器只处理与自己阶段一致的上下文。
 */
public enum DamagePhase {
    /** 护甲/吸收之前，可取消或改写原始伤害。 */
    INCOMING,
    /** 护甲/吸收之后、实际扣血之前。 */
    AFTER_ARMOR,
    /** 实际扣血之后的通知阶段。 */
    POST,
    /** 死亡判定，可取消。 */
    DEATH
}
