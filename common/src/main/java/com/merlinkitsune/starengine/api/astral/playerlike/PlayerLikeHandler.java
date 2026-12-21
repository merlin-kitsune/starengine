package com.merlinkitsune.starengine.api.astral.playerlike;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * 类玩家生物处理器（门面层类型，替代直接实现内部的 {@code PlayerLikeTargets.Handler}）。
 *
 * <p>通过 {@code AstralDiceApi.registerPlayerLike(String, PlayerLikeHandler)} 注册。
 * 注册只影响"哪些生物被当成类玩家"，不会给它们发账户：钱包见
 * {@link PlayerLikeWallet} 与 {@code AstralDiceApi.registerPlayerLikeWallet}。
 */
public interface PlayerLikeHandler {

    /** 该实体是否由本处理器接管。 */
    boolean matches(LivingEntity entity);

    /** 把一张卡牌发给该实体；返回是否成功（失败不得留下半份物品）。非玩家或系统发牌时 giver 为空。 */
    boolean giveCard(ServerPlayer giver, LivingEntity receiver, ItemStack card);

    /** 发一件普通物品；默认不支持（调用方自行掉落）。 */
    default boolean giveItem(LivingEntity receiver, ItemStack stack) {
        return false;
    }

    /**
     * Checks a live, mutable stack by identity. Expose additional slots by overriding inventory.
     * If overriding this check, accept only nonempty references also returned by inventory.
     * Never match copies or compare only item IDs. A committed use calls inventoryChanged.
     */
    default boolean ownsStack(LivingEntity actor, ItemStack stack) {
        if (actor == null || stack == null || stack.isEmpty()) return false;
        for (ItemStack candidate : inventory(actor)) if (candidate == stack) return true;
        return false;
    }

    /** Override to expose additional slots. Include each accessible slot exactly once for use and hand erasure. */
    default Iterable<ItemStack> inventory(LivingEntity actor) {
        return java.util.List.of(actor.getMainHandItem(), actor.getOffhandItem());
    }

    /** Persist/sync a committed mutation, including one that emptied the stack. Do not debit it again. */
    default void inventoryChanged(LivingEntity actor) {}

    /**
     * Number of currently empty inventory slots available to receive new items without dropping.
     * Default returns 0 so abilities requiring guaranteed empty slots conservatively decline until overridden.
     */
    default int freeSlots(LivingEntity actor) {
        return 0;
    }

    /** Dynamic per-entity capability. Previous implementations keep their family-wide default. */
    default boolean supports(LivingEntity actor, PlayerLikeCapability capability) {
        return supports(capability);
    }

    /** 能力位；默认支持立牌与筹码，钱包由钱包注册表单独判定。 */
    default boolean supports(PlayerLikeCapability capability) {
        return capability == PlayerLikeCapability.SIGNS || capability == PlayerLikeCapability.CHIPS;
    }
}
