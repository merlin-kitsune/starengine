package com.merlinkitsune.starengine.api.astral;

import com.merlinkitsune.starengine.api.astral.choice.CardChoiceType;
import com.merlinkitsune.starengine.api.target.TargetType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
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

    /** A first gate only. Reading it never loads chunks, cancels a gate or extends its lifetime. */
    record PendingGate(String dimension, BlockPos origin, long remainingTicks) {
        public PendingGate {
            Objects.requireNonNull(dimension);
            origin = origin.immutable();
            if (remainingTicks <= 0) throw new IllegalArgumentException("Expired gate");
        }
    }

    default Optional<PendingGate> pendingGate(LivingEntity actor) {
        return Optional.empty();
    }

    /** Tests one real inventory stack for this sign, independent of target, cooldown and group size.
     * The full preview and commit must still validate the whole selection. */
    default Result previewSignMaterial(LivingEntity actor, ItemStack equipped, ItemStack live) {
        return new Result(Reason.UNSUPPORTED, 0, 0);
    }

    /** Checks the current companion owner and the actor's sign. Does not roll or open a shop. */
    default Result previewOwnerShop(LivingEntity actor, ItemStack equipped, ServerPlayer owner) {
        return new Result(Reason.UNSUPPORTED, 0, 0);
    }

    /** Opens the owner's ordinary shop. Only the owner's own benefits apply. On success the
     * companion gets the sign cooldown and publishes one SIGN commit targeting the owner. */
    default Result openOwnerShop(LivingEntity actor, ItemStack equipped, ServerPlayer owner) {
        return new Result(Reason.UNSUPPORTED, 0, 0);
    }

    /** One live source, in consumption order. Index is zero based within that source. */
    enum MaterialSource { MAIN_HAND, OFF_HAND, INVENTORY }
    record MaterialLine(MaterialSource source, int index, String item, String label, int count, int unitCost) {}
    record Landing(java.util.UUID target, String label, double x, double y, double z) {}
    /** Token cost is optional. Only the owner's available balance and remaining companion budget count. */
    record DragonCost(int scales, int limit, int spent, int retained, int available, int frozen,
                      int budget, int enhancementCost, boolean enhanced) {
        public int debit() { return enhanced ? enhancementCost : 0; }
    }
    /** The host supplies exact material quantities and destinations, never live stacks or random rewards.
     * A positive token denotes a single prepared order. expiresAt is exclusive, in server game ticks.
     * Returned cards are random, so overflow indicates that ground drops are possible. */
    record SignPlan(Result check, long token, long expiresAt, List<MaterialLine> materials,
                    int returns, boolean overflow, int strikes, List<Landing> landings, Optional<DragonCost> dragon) {
        public SignPlan {
            Objects.requireNonNull(check);
            materials = List.copyOf(materials);
            landings = List.copyOf(landings);
            Objects.requireNonNull(dragon);
        }
        public static SignPlan rejected(Result check) {
            return new SignPlan(check, 0, 0, List.of(), 0, false, 0, List.of(), Optional.empty());
        }
    }

    /** Additional block targeting can coexist with the ordinary single-step aim. */
    default java.util.Set<Aim> signAims(LivingEntity actor, ItemStack equipped) {
        return describe(actor, equipped).map(a -> java.util.Set.of(a.aim())).orElseGet(java.util.Set::of);
    }

    /** Pure inspection. Does not create, replace or extend an order. */
    default SignPlan previewSignPlan(ServerPlayer owner, LivingEntity actor, ItemStack equipped, Target target) {
        return SignPlan.rejected(new Result(Reason.UNSUPPORTED, 0, 0));
    }

    /** Prepare only on explicit request. A new order replaces the actor's previous order. */
    default SignPlan prepareSignPlan(ServerPlayer owner, LivingEntity actor, ItemStack equipped, Target target) {
        return SignPlan.rejected(new Result(Reason.UNSUPPORTED, 0, 0));
    }

    /** Revalidates the original target, owner, resources and equipment. A changed plan fails without
     * payment or cooldown. A scheduled result does not promise a later hit. */
    default Result confirmSignPlan(ServerPlayer owner, LivingEntity actor, long token) {
        return new Result(Reason.UNSUPPORTED, 0, 0);
    }

    default boolean discardSignPlan(ServerPlayer owner, LivingEntity actor, long token) {
        return false;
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
    /** Callback shared by addon effect cards and addon signs for preview and execution. */
    @FunctionalInterface
    interface ActionCallback {
        Result apply(LivingEntity actor, ItemStack stack, Target target);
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

    /**
     * Requires a real inventory combat card and the actor's equipped die.
     * Owned, unexpired temporary combat cards are also supported.
     */
    Result previewEquip(LivingEntity actor, ItemStack card);
    /** Installs one combat card and deducts it from the live stack once. */
    Result equip(LivingEntity actor, ItemStack card);
    Result previewSign(LivingEntity actor, ItemStack equipped, Target target);
    Result activateSign(LivingEntity actor, ItemStack equipped, Target target);

    /**
     * Explicit live-card inputs required by a parameterized sign cast.
     * Callers supply one list entry per card unit to consume from the actor's live inventory.
     */
    record CardRequirement(int minCards, int maxCards, CardChoiceType type) {
        public CardRequirement {
            if (minCards < 1 || maxCards < minCards)
                throw new IllegalArgumentException("Expected 1 <= minCards <= maxCards");
            Objects.requireNonNull(type, "type");
        }
    }

    /** Non-empty for signs that require explicit inventory cards via previewSignWithCards / activateSignWithCards. */
    default Optional<CardRequirement> cardRequirement(ItemStack stack) {
        return Optional.empty();
    }

    /** Previews a sign cast that consumes explicit live inventory cards (one list entry per card unit). */
    default Result previewSignWithCards(LivingEntity actor, ItemStack equipped, Target target, List<ItemStack> cards) {
        return new Result(Reason.UNSUPPORTED, 0, 0);
    }

    /**
     * Executes a sign cast that consumes explicit live inventory cards (one list entry per card unit).
     * Repeating a live stack instance consumes multiple units from that stack if its count permits.
     * On commit the host shrinks the provided live stacks and notifies inventoryChanged.
     */
    default Result activateSignWithCards(LivingEntity actor, ItemStack equipped, Target target, List<ItemStack> cards) {
        return new Result(Reason.UNSUPPORTED, 0, 0);
    }

    /**
     * A server-owned temporary choice offered by a sign active skill (such as three shop cards).
     * Options are defensive copies; confirmation selects by token and index only.
     */
    record SignChoiceOffer(long token, long expiresAt, List<ItemStack> options) {
        public SignChoiceOffer {
            Objects.requireNonNull(options, "options");
            List<ItemStack> copies = new ArrayList<>(options.size());
            for (ItemStack option : options) {
                copies.add(Objects.requireNonNull(option, "option").copy());
            }
            options = List.copyOf(copies);
        }
    }

    /** True for signs that execute via offerSignChoice / chooseSignOption rather than single-step activateSign. */
    default boolean requiresSignChoice(ItemStack stack) {
        return false;
    }

    /** Read-only readiness check before opening a server-owned sign choice offer. */
    default Result previewSignChoice(LivingEntity actor, ItemStack equipped, Target target) {
        return new Result(Reason.UNSUPPORTED, 0, 0);
    }

    /**
     * Opens or re-reads a server-owned sign choice offer for the given equipped sign and target.
     * Repeating with the same equipped sign and target while unexpired returns the same offer without rerolling.
     */
    default Optional<SignChoiceOffer> offerSignChoice(LivingEntity actor, ItemStack equipped, Target target) {
        return Optional.empty();
    }

    /** Confirms an open sign choice offer by token and option index, re-checking equipment, target and cooldown. */
    default Result chooseSignOption(LivingEntity actor, long token, int index) {
        return new Result(Reason.UNSUPPORTED, 0, 0);
    }

    /** Cancels an open sign choice offer without triggering its effect or cooldown. */
    default boolean cancelSignChoice(LivingEntity actor, long token) {
        return false;
    }

    /** True when the actor currently has a multi-step sign awaiting its follow-up placement (e.g. InkShadow). */
    default boolean hasPendingSign(LivingEntity actor) {
        return false;
    }

    /** Cancels an active multi-step sign placement, voiding any pending marker and starting its cooldown. */
    default boolean cancelPendingSign(LivingEntity actor) {
        return false;
    }

    /** True when the actor is currently riding its own active sign mount (e.g. Luka's motorcycle). */
    default boolean isRidingSignMount(LivingEntity actor) {
        return false;
    }

    /**
     * Supplies server-side steering input for the actor's active sign mount.
     * Both forward throttle and lateral strafe turn are clamped to [-1, 1] and obey native vehicle physics.
     */
    default boolean steerSignMount(LivingEntity actor, float forward, float strafe) {
        return false;
    }

    /** Dismounts and ends the actor's active sign mount, settling cooldown reductions from hits. */
    default boolean dismountSignMount(LivingEntity actor) {
        return false;
    }
    /** A non-mutating view of this actor's current cycle. Remaining time is not itself a lock. */
    record CardCycle(int played, int maximum, long remainingTicks) {
        public boolean full() { return played >= maximum; }
    }
    Optional<CardCycle> cardCycle(LivingEntity actor);
    Result previewCard(LivingEntity actor, ItemStack stack, Target target);
    /** Use the live stack. On success the host shrinks it once. The caller must not shrink it again. */
    Result useCard(LivingEntity actor, ItemStack stack, Target target);

    /**
     * Transfers at most one nearby idle repulsion field owned by this companion into its inventory.
     * The host handles selection, state preservation and removal. A rejected transfer leaves the field
     * in place. A successful recovery reports APPLIED and zero consumed items. No eligible field or
     * insufficient inventory space returns REJECTED. The caller can retry later.
     */
    default Result recoverRepulsion(LivingEntity actor) {
        return new Result(Reason.UNSUPPORTED, 0, 0);
    }

    /**
     * Validates a recovered device and a block face. No inventory changes or reservations.
     * Hosts supporting this action expose Aim.BLOCK and placement reach via describe(actor, recovered).
     */
    default Result previewRepulsion(LivingEntity actor, ItemStack recovered, Target target) {
        return new Result(Reason.UNSUPPORTED, 0, 0);
    }

    /**
     * Rechecks the live stack and site. APPLIED consumes one device, with no card play or card event.
     * Fresh repulsion cards still use previewCard and useCard.
     */
    default Result redeployRepulsion(LivingEntity actor, ItemStack recovered, Target target) {
        return new Result(Reason.UNSUPPORTED, 0, 0);
    }

    enum Kind { SIGN, EFFECT_CARD, EQUIP_CARD }
    /** Target and actor are live references for the duration of the synchronous callback only. */
    record Commit(Kind kind, LivingEntity actor, String itemId, Target target, Result result) {}
    /** Once after a successful action through this service. A scheduled projectile has not necessarily hit. */
    Runnable observe(Consumer<Commit> listener);
}
