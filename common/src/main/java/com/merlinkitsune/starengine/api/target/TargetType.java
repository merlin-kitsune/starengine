package com.merlinkitsune.starengine.api.target;

import com.merlinkitsune.starengine.api.astral.AstralDiceApi;
import com.merlinkitsune.starengine.combat.CreatureTargets;
import com.merlinkitsune.starengine.combat.PartyRelations;
import com.merlinkitsune.starengine.target.TargetSelectionAction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/**
 * 目标选择器的可指定目标类型。
 * 每次选择会话由 {@link TargetSelectionAction#targetType()} 决定允许的目标种类，
 * 客户端用于过滤准星目标（避免错选），服务端用于确认时二次校验（权威判定）。
 */
public enum TargetType {
    /** 仅玩家（排除选择者自身） */
    PLAYER {
        @Override
        public boolean matches(Player selector, LivingEntity target) {
            return target instanceof Player && target != selector;
        }
    },
    /** 仅敌对生物（vanilla {@link Enemy} 标记接口：僵尸/骷髅/掠夺者等） */
    ENEMY {
        @Override
        public boolean matches(Player selector, LivingEntity target) {
            return target instanceof Enemy;
        }
    },
    /** 任意活体目标（玩家/敌对/中立/被动，排除选择者自身） */
    LIVING {
        @Override
        public boolean matches(Player selector, LivingEntity target) {
            return target != selector;
        }
    },
    /** 敌对生物，或具有内置敌对关系的玩家和随从。 */
    ENEMY_OR_RIVAL {
        @Override
        public boolean matches(Player selector, LivingEntity target) {
            return PartyRelations.isHostileTo(selector, target);
        }
    },
    /** 效果牌可选的生物，包括未驯服的动物，不含已驯服宠物。 */
    CREATURE {
        @Override
        public boolean matches(Player selector, LivingEntity target) {
            return CreatureTargets.isCreatureTarget(target);
        }
    },
    /** {@link #CREATURE} plus unaffiliated or hostile players, for actions accepting either. */
    CREATURE_OR_RIVAL {
        @Override
        public boolean matches(Player selector, LivingEntity target) {
            if (PartyRelations.principalId(target) != null) {
                return !PartyRelations.isSameTeam(selector, target);
            }
            return CreatureTargets.isCreatureTarget(target);
        }
    },
    /** Non-hostile support targets. The selector applies mob filters and explicit self targeting. */
    NON_HOSTILE {
        @Override
        public boolean matches(Player selector, LivingEntity target) {
            return target != selector && !Boolean.TRUE.equals(PartyRelations.playerHostility(selector, target));
        }
    },
    /** 玩家及已向 Astral Dice 注册的类玩家或骰战参与者，排除选择者本人。 */
    PLAYER_OR_REGISTERED {
        @Override
        public boolean matches(Player selector, LivingEntity target) {
            return target != selector && (target instanceof Player
                    || (target != null && AstralDiceApi.isInstalled()
                        && (AstralDiceApi.isPlayerLike(target) || AstralDiceApi.isDiceCombatParticipant(target))));
        }
    };

    public abstract boolean matches(Player selector, LivingEntity target);
}
