package com.merlinkitsune.starengine.api.astral;

import com.merlinkitsune.starengine.api.astral.event.AstralEventPolarity;
import com.merlinkitsune.starengine.api.astral.event.AstralEventTrigger;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

/** Global public events only. Private investigations and their tier state never enter this pool. */
public interface GlobalEventAccess {
    /** Provide already loaded companions. The host checks ownership, liveness and identity, and deduplicates UUIDs. */
    Runnable audience(Function<MinecraftServer, ? extends Collection<? extends LivingEntity>> provider);
    record Dispatch(long instance, String eventId, AstralEventTrigger source, LivingEntity triggerer,
                    List<LivingEntity> targets) {
        public Dispatch { targets = List.copyOf(targets); }
    }
    /** Once per settled event. The triggerer can be null if it left before resolution. */
    Runnable observe(Consumer<Dispatch> listener);
    /** Remaining global interval for event items. Active skill choices have their own cooldown. */
    long remainingTicks(MinecraftServer server);
    /** A read-only check. Does not draw, reveal a result, reserve a stack, or advance the RNG. */
    boolean canDraw(LivingEntity actor, ItemStack stack);
    /** Use one real event item with the host's draw and global interval. No caller-selected outcome. */
    boolean draw(LivingEntity actor, ItemStack stack);

    record Option(String eventId, String nameKey, AstralEventPolarity polarity, int durationTicks) {}
    record Offer(long token, long expiresAt, List<Option> options) {
        public Offer { options = List.copyOf(options); }
    }
    /** Readiness query only. The host never supplies secret investigations here. */
    boolean canOffer(LivingEntity actor);
    /**
     * Activates the detective sign, starts its own cooldown and reveals two server-rolled candidates.
     * Repeating this during the same offer returns the same options. At expiry the first legal option
     * is selected automatically if the original actor and equipment are still eligible.
     */
    Optional<Offer> offer(LivingEntity actor);
    /** Confirm this offer once. No event can be selected by arbitrary ID. */
    boolean choose(LivingEntity actor, long token, int index);
}
