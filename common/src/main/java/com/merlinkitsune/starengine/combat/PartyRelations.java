package com.merlinkitsune.starengine.combat;

import com.merlinkitsune.starengine.api.combat.HostileTargets;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/** The host resolves each save on the server and the synchronized party view on the client. */
public final class PartyRelations {
    public interface Resolver {
        /** A stable party key, or null when unaffiliated. */
        UUID partyId(Entity context, UUID player);
        /** A null roster requests a scan of online players using this resolver's party IDs. */
        default List<UUID> members(Player player) { return null; }
        /** includeCombat is opt-in for companions and applies to this exact pair only. */
        boolean hostile(Entity context, UUID viewer, UUID target, boolean includeCombat);
        /** Owner of an unregistered companion type, even outside client tracking range. */
        default UUID ownerId(Entity entity) { return null; }
    }

    private static volatile Resolver resolver;
    private record Companion(Function<Entity, UUID> owner, boolean encounters) {}
    private static final Map<EntityType<?>, Companion> COMPANIONS = new ConcurrentHashMap<>();

    private PartyRelations() {}

    /** Only the type and its reader are retained. Never cache an entity, owner or party. */
    public static <T extends LivingEntity> void registerCompanion(EntityType<T> type, Function<? super T, UUID> owner) {
        registerCompanion(type, owner, false);
    }

    @SuppressWarnings("unchecked")
    public static <T extends LivingEntity> void registerCompanion(EntityType<T> type, Function<? super T, UUID> owner,
                                                                 boolean encounters) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(owner, "owner");
        // The exact EntityType<T> is checked before invoking the owner reader.
        COMPANIONS.put(type, new Companion(entity -> owner.apply((T) entity), encounters));
    }

    public static UUID companionOwner(LivingEntity entity) {
        if (entity == null || entity instanceof Player) return null;
        Companion companion = COMPANIONS.get(entity.getType());
        return companion == null ? null : companion.owner.apply(entity);
    }

    private static boolean includesEncounters(Entity entity) {
        if (entity instanceof Player) return true;
        Companion companion = COMPANIONS.get(entity.getType());
        return companion != null && companion.encounters;
    }

    /** The host installs its authority once, alongside PartyService. */
    public static synchronized void installResolver(Resolver value) {
        if (resolver != null) throw new IllegalStateException("A party resolver has already been installed");
        resolver = Objects.requireNonNull(value, "resolver");
    }

    public static boolean hasResolver() { return resolver != null; }

    /** Identity for party relations only. Use the entity's own UUID for personal data. */
    public static UUID principalId(Entity entity) {
        if (entity instanceof Player player) return player.getUUID();
        if (entity == null) return null;
        if (entity instanceof LivingEntity && !COMPANIONS.isEmpty()) {
            Companion companion = COMPANIONS.get(entity.getType());
            if (companion != null) return companion.owner.apply(entity);
        }
        Resolver service = resolver;
        return service == null ? null : service.ownerId(entity);
    }

    public static UUID partyId(Entity entity) {
        Resolver service = resolver;
        UUID player = principalId(entity);
        return service == null || player == null ? null : service.partyId(entity, player);
    }

    /** Null delegates to creature rules. Without a host, distinct players are neutral. */
    public static Boolean playerHostility(Entity viewer, Entity target) {
        UUID other = principalId(target);
        if (other == null) return null;
        UUID self = principalId(viewer);
        if (self == null) return null;
        Resolver service = resolver;
        if (service == null || viewer.isSpectator() || target.isSpectator() || self.equals(other)) return false;
        return service.hostile(viewer, self, other, includesEncounters(viewer) && includesEncounters(target));
    }

    /** Self, an owned companion or two members of the same internal party. */
    public static boolean isSameTeam(Entity a, Entity b) {
        if (a == null || b == null) return false;
        if (a == b) return true;
        UUID left = principalId(a);
        UUID right = principalId(b);
        if (left == null || right == null) return false;
        if (left.equals(right)) return true;
        Resolver service = resolver;
        if (service == null) return false;
        UUID team = service.partyId(a, left);
        return team != null && team.equals(service.partyId(b, right));
    }

    public static boolean hasTeam(Entity entity) {
        return partyId(entity) != null;
    }

    public static boolean isHostileTo(Entity viewer, Entity target) {
        return target != null && !isSameTeam(viewer, target) && HostileTargets.isHostile(viewer, target);
    }

    /** Other online, non-spectating members across dimensions. */
    public static List<Player> collectTeamPlayers(Player triggerer) {
        List<Player> party = new ArrayList<>();
        Resolver service = resolver;
        if (service == null || triggerer == null || !(triggerer.level() instanceof ServerLevel level)) return party;
        var players = level.getServer().getPlayerList();
        List<UUID> roster = service.members(triggerer);
        if (roster != null) {
            for (UUID id : roster) {
                if (id.equals(triggerer.getUUID())) continue;
                ServerPlayer teammate = players.getPlayer(id);
                if (teammate != null && !teammate.isSpectator()) party.add(teammate);
            }
        } else if (hasTeam(triggerer)) {
            for (ServerPlayer p : players.getPlayers()) {
                if (p != triggerer && !p.isSpectator() && isSameTeam(triggerer, p)) party.add(p);
            }
        }
        return party;
    }

    /** Radius effects also reach online teammates across dimensions. Global events have their own audience. */
    public static List<Player> collectEventTargets(Player triggerer, double radius) {
        List<Player> audience = new ArrayList<>();
        if (triggerer == null || !(triggerer.level() instanceof ServerLevel level)) return audience;
        audience.add(triggerer);
        double squared = radius * radius;
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            if (p != triggerer && !p.isSpectator()
                    && ((p.level() == level && triggerer.distanceToSqr(p) <= squared) || isSameTeam(triggerer, p))) {
                audience.add(p);
            }
        }
        return audience;
    }
}
