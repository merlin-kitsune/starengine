package com.merlinkitsune.starengine.api.astral;

import com.merlinkitsune.starengine.api.target.TargetType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Server-side ability requests for registered non-player actors. A preview never reserves a target,
 * resource or cooldown. Execution repeats all checks using current equipment and live inventory.
 */
public interface EntityActions {
    enum Aim { SELF, ENTITY, BLOCK }
    enum Reason {
        READY, APPLIED, SCHEDULED, INVALID_ACTOR, NOT_REGISTERED, MISSING_DICE, WRONG_EQUIPMENT,
        NOT_OWNED, UNSUPPORTED, COOLDOWN, LIMIT, TARGET_REQUIRED, INVALID_TARGET, OUT_OF_RANGE,
        OBSTRUCTED, REJECTED, BUSY
    }

    /** Supply a real target, or a block and its clicked face. Never rewrites mob AI memory. */
    record Target(LivingEntity entity, BlockPos block, Direction face) {
        public Target {
            if ((block == null) != (face == null) || block != null && entity != null)
                throw new IllegalArgumentException("Expected one target");
            if (block != null) block = block.immutable();
        }
        public static final Target NONE = new Target(null, null, null);
        public static Target at(LivingEntity entity) { return new Target(Objects.requireNonNull(entity), null, null); }
        public static Target at(BlockPos pos, Direction face) {
            return new Target(null, Objects.requireNonNull(pos), Objects.requireNonNull(face));
        }
    }

    /** selector is empty for self-only and block actions. range is in blocks. */
    record Ability(Aim aim, Optional<TargetType> selector, boolean allowSelf, double range) {}
    record Result(Reason reason, long remainingTicks, int consumed) {
        public boolean ready() { return reason == Reason.READY; }
        public boolean committed() { return reason == Reason.APPLIED || reason == Reason.SCHEDULED; }
    }
    /** Empty means this item has no entity execution path. Never infer availability from an item tag. */
    Optional<Ability> describe(ItemStack stack);
    /** Includes the current actor's equipment and range modifiers. */
    Optional<Ability> describe(LivingEntity actor, ItemStack stack);
    /**
     * Pass the self flag from describe. As in player sessions it can add the caster as an
     * explicit alternative to the target type. Damage permissions still exclude self.
     * This does not check the range, line of sight or individual skill requirements.
     */
    boolean matches(TargetType type, LivingEntity actor, LivingEntity target, boolean allowSelf);
    /** Live input checks, not a promise about a future hit. Damage routing still uses the actual source. */
    record Combat(boolean participant, boolean diceEquipped, boolean meleeWeapon, boolean blessing,
                  boolean blessingTarget, boolean mayDamage) {}
    Optional<Combat> combat(LivingEntity actor, LivingEntity target);

    /** Requires a real inventory card and the actor's equipped die. Temporary combat cards are unsupported. */
    Result previewEquip(LivingEntity actor, ItemStack card);
    /** Installs one combat card and deducts it from the live stack once. */
    Result equip(LivingEntity actor, ItemStack card);
    Result previewSign(LivingEntity actor, ItemStack equipped, Target target);
    Result activateSign(LivingEntity actor, ItemStack equipped, Target target);
    /** A non-mutating view of this actor's current cycle. Remaining time is not itself a lock. */
    record CardCycle(int played, int maximum, long remainingTicks) {
        public boolean full() { return played >= maximum; }
    }
    Optional<CardCycle> cardCycle(LivingEntity actor);
    Result previewCard(LivingEntity actor, ItemStack stack, Target target);
    /** Use the live stack. On success the host shrinks it once. The caller must not shrink it again. */
    Result useCard(LivingEntity actor, ItemStack stack, Target target);

    enum Kind { SIGN, EFFECT_CARD, EQUIP_CARD }
    /** Target and actor are live references for the duration of the synchronous callback only. */
    record Commit(Kind kind, LivingEntity actor, String itemId, Target target, Result result) {}
    /** Once after a successful action through this service. A scheduled projectile has not necessarily hit. */
    Runnable observe(Consumer<Commit> listener);
}
