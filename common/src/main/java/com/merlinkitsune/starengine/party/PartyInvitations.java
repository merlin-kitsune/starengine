package com.merlinkitsune.starengine.party;

import com.merlinkitsune.starengine.api.party.PartyApi.Action;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/** Server-only roster readers. PartyOperations checks the leader and invitation policy before reading. */
final class PartyInvitations {
    private static final Logger LOGGER = LoggerFactory.getLogger("starengine.party");

    private PartyInvitations() {}

    @FunctionalInterface
    private interface Roster {
        void collect(ServerPlayer actor, Set<UUID> ids) throws ReflectiveOperationException;
    }

    static boolean available(ServerPlayer actor, Action source) {
        return switch (source) {
            case VANILLA -> actor.getTeam() != null;
            case FTB -> Ftb.ROSTER != null;
            case OPAC -> Opac.ROSTER != null;
            default -> false;
        };
    }

    static Set<UUID> members(ServerPlayer actor, Action source) {
        Roster roster = switch (source) {
            case VANILLA -> PartyInvitations::vanilla;
            case FTB -> Ftb.ROSTER;
            case OPAC -> Opac.ROSTER;
            default -> null;
        };
        if (roster == null) return Set.of();
        Set<UUID> ids = new LinkedHashSet<>();
        try {
            roster.collect(actor, ids);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            LOGGER.warn("Could not read {} invitation roster for {}", source, actor.getUUID(), failure);
            return Set.of();
        }
        ids.remove(actor.getUUID());
        return ids;
    }

    private static void vanilla(ServerPlayer actor, Set<UUID> ids) {
        var team = actor.getTeam();
        if (team == null) return;
        for (ServerPlayer member : actor.level().getServer().getPlayerList().getPlayers()) {
            if (member.getTeam() == team) ids.add(member.getUUID());
        }
    }

    @FunctionalInterface
    private interface ReaderFactory {
        Roster resolve() throws ReflectiveOperationException;
    }

    private static Roster load(String name, ReaderFactory factory) {
        try {
            return factory.resolve();
        } catch (ClassNotFoundException absent) {
            LOGGER.debug("{} invitation API not present: {}", name, absent.getMessage());
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            LOGGER.warn("Cannot load {} invitation API", name, failure);
        }
        return null;
    }

    // Resolve optional APIs lazily. Cache methods only, never a manager, roster or player.
    private static final class Ftb {
        private static final String API_CLASS = "dev.ftb.mods.ftbteams.api.FTBTeamsAPI";
        private static final String API_IFACE_CLASS = "dev.ftb.mods.ftbteams.api.FTBTeamsAPI$API";
        private static final String MANAGER_CLASS = "dev.ftb.mods.ftbteams.api.TeamManager";
        private static final String TEAM_CLASS = "dev.ftb.mods.ftbteams.api.Team";
        private static final Roster ROSTER = load("FTB Teams", Ftb::resolve);

        private static Roster resolve() throws ReflectiveOperationException {
            Class<?> apiCls = Class.forName(API_CLASS);
            Class<?> managerCls = Class.forName(MANAGER_CLASS);
            Class<?> teamCls = Class.forName(TEAM_CLASS);
            Method api = apiCls.getMethod("api");
            Class<?> accessorCls;
            try {
                accessorCls = Class.forName(API_IFACE_CLASS);
            } catch (ClassNotFoundException olderApi) {
                accessorCls = apiCls;
            }
            Method loaded = accessorCls.getMethod("isManagerLoaded");
            Method manager = accessorCls.getMethod("getManager");
            Method team = managerCls.getMethod("getTeamForPlayerID", UUID.class);
            Method members;
            try {
                members = teamCls.getMethod("getMembers");
            } catch (NoSuchMethodException onlineOnly) {
                members = teamCls.getMethod("getOnlineMembers");
            }
            Method roster = members;
            return (actor, ids) -> {
                Object access = api.invoke(null);
                if (access == null || !Boolean.TRUE.equals(loaded.invoke(access))) return;
                Object party = team.invoke(manager.invoke(access), actor.getUUID());
                if (party instanceof Optional<?> optional) party = optional.orElse(null);
                if (party == null) return;
                for (Object member : (Iterable<?>) roster.invoke(party)) {
                    if (member instanceof UUID id) ids.add(id);
                    else if (member instanceof ServerPlayer player) ids.add(player.getUUID());
                }
            };
        }
    }

    private static final class Opac {
        private static final String API_CLASS = "xaero.pac.common.server.api.OpenPACServerAPI";
        private static final String MANAGER_CLASS = "xaero.pac.common.server.parties.party.api.IPartyManagerAPI";
        private static final String PARTY_CLASS = "xaero.pac.common.server.parties.party.api.IServerPartyAPI";
        private static final String MEMBER_CLASS = "xaero.pac.common.parties.party.member.api.IPartyMemberAPI";
        private static final Roster ROSTER = load("OPAC", Opac::resolve);

        private static Roster resolve() throws ReflectiveOperationException {
            Class<?> apiCls = Class.forName(API_CLASS);
            Class<?> managerCls = Class.forName(MANAGER_CLASS);
            Class<?> partyCls = Class.forName(PARTY_CLASS);
            Method api = apiCls.getMethod("get", MinecraftServer.class);
            Method manager = apiCls.getMethod("getPartyManager");
            Method party = managerCls.getMethod("getPartyByMember", UUID.class);
            Method members;
            Method uuid;
            try {
                Class<?> memberCls = Class.forName(MEMBER_CLASS);
                members = partyCls.getMethod("getMemberInfoStream");
                uuid = memberCls.getMethod("getUUID");
            } catch (ClassNotFoundException | NoSuchMethodException onlineOnly) {
                members = partyCls.getMethod("getOnlineMemberStream");
                uuid = null;
            }
            Method roster = members;
            Method memberId = uuid;
            return (actor, ids) -> {
                Object access = api.invoke(null, actor.level().getServer());
                if (access == null) return;
                Object group = party.invoke(manager.invoke(access), actor.getUUID());
                if (group == null) return;
                try (Stream<?> stream = (Stream<?>) roster.invoke(group)) {
                    var iterator = stream.iterator();
                    while (iterator.hasNext()) {
                        Object member = iterator.next();
                        if (memberId != null) ids.add((UUID) memberId.invoke(member));
                        else if (member instanceof ServerPlayer player) ids.add(player.getUUID());
                    }
                }
            };
        }
    }
}
