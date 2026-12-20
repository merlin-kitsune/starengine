package com.merlinkitsune.starengine.api.astral;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Consumer;

/** Server-authoritative integration for modpacks. Register no new content through this service. */
public interface PackAccess {
    enum Mode { DEFAULT, SCRIPT, MIXED, UNLOCKED, DISABLED }
    enum Action { GRANT, REVOKE, COMPLETE, RESET }
    enum Resource { HEALING, STARLIGHT, CHARGE, MARK, COUNTER, REFRESH, VOUCHER, TOKEN }

    record Progress(Mode mode, boolean granted, boolean unlocked, boolean accepted, boolean completed,
                    boolean pending, int doneMask, List<Integer> progress, List<Integer> goals) {
        public Progress {
            progress = List.copyOf(progress);
            goals = List.copyOf(goals);
        }
    }

    /** Clear only pack overrides, never player state or content registrations. */
    void clearOverrides();
    void researchMode(String topic, Mode mode);
    Progress research(ServerPlayer player, String topic);
    boolean changeResearch(ServerPlayer player, String topic, Action action);
    /** Empty for unrestricted items. */
    String required(ItemStack stack);
    boolean canUse(ServerPlayer player, ItemStack stack);

    /** Only supported fields of registered entries can be set. Values use the field's native units. */
    void setParameter(String group, String id, String field, int value);
    int parameter(String group, String id, String field);

    int resource(ServerPlayer player, Resource resource);
    /** Natural award through the owning subsystem. Returns the new balance. */
    int award(ServerPlayer player, Resource resource, int amount);
    record Tokens(int available, int capacity, int frozen, int own, int takeHome, int pooled) {}
    Tokens tokens(ServerPlayer player);

    enum Kind { RESEARCH_UNLOCKED, RESEARCH_COMPLETED, COIN_TRANSFERRED, SIGN_ACTIVATED, GLOBAL_EVENT_TRIGGERED }
    /** Observations are synchronous. Target may be null. The returned runnable detaches the observer. */
    record Observation(Kind kind, ServerPlayer player, LivingEntity target, String id, long amount) {}
    Runnable observe(Kind kind, Consumer<Observation> listener);
}
