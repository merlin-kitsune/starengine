package com.merlinkitsune.starengine.api.astral;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/** All methods run on the server thread. No account, extra capacity or team seat is created for a companion. */
public interface CompanionResources {
    enum Layer { HEALING, STARLIGHT, CHARGE }
    record Layers(int healing, long healingEndsAt, int starlight, int charge) {}
    Layers layers(LivingEntity actor);
    /** Returns the actual increase after caps. */
    int add(LivingEntity actor, Layer layer, int amount);
    /** Returns the amount consumed. */
    int spend(LivingEntity actor, Layer layer, int amount);

    /** Spending authorization is distinct from the owner's player settings. Zero disables all payments. */
    void setTokenBudget(ServerPlayer owner, int remaining);
    int tokenBudget(ServerPlayer owner);
    /** canEarn includes room for a deferred reward during a synchronous enhancement. */
    record Tokens(UUID owner, int availableOwn, int frozenOwn, int capacity, int budget, boolean canEarn) {}
    Optional<Tokens> tokens(LivingEntity actor);
    /**
     * Credits an eligible AI sign wearer's owner, without adding capacity. Returns the immediate
     * credit. During a synchronous enhancement, earnings blocked by its reservation may settle
     * when that payment commits. Report income once, never resubmit a deferred reward.
     */
    int earnTokens(LivingEntity actor, int amount);
    enum Enhancement { ACTIVE, PASSIVE }
    boolean canEnhance(LivingEntity actor, Enhancement kind);
    /**
     * Runs one synchronous action after reserving only the owner's budget and free contribution.
     * A false result or exception refunds the reservation. Do not defer, change parties or change
     * equipment inside the callback. The callback must return false without applying effects on failure.
     */
    boolean enhance(LivingEntity actor, Enhancement kind, BooleanSupplier action);

    record Source(UUID holder, int balance, int debit) {}
    record Quote(List<Source> sources, int coins, long cycle) {
        public Quote { sources = List.copyOf(sources); }
    }
    /** Requires the owner’s open card shop. Owner first, then the selected live companions in order. */
    Optional<Quote> quote(ServerPlayer owner, List<? extends LivingEntity> selected);
    /** Requires a live card shop. Rechecks the quote before entering the shop's existing settlement path. */
    boolean exchange(ServerPlayer owner, List<? extends LivingEntity> selected, Quote quote);
}
