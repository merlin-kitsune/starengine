package com.merlinkitsune.starengine.api.party;

import com.merlinkitsune.starengine.party.PartyService;
import com.merlinkitsune.starengine.combat.PartyRelations;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Server-side party access for addons. Install no loader hooks to consume it.
 * Obtain the current save's service on the server thread. Only retain immutable
 * snapshots across ticks. Unbound hosts return Optional.empty().
 *
 * <pre>
 * PartyApi.find(server).ifPresent(parties -> {
 *     var party = parties.teamOf(player.getUUID());
 *     if (party.isPresent()) {
 *         var reply = parties.invite(player, party.get().id(), guest.getUUID());
 *     }
 * });
 * </pre>
 * A command is always authorized as a live server player. Use the UUID of the
 * party displayed to the actor. It prevents a stale action from affecting a new party.
 * There is deliberately no command to assign a member, set a title or forge combat.
 */
public interface PartyApi {
    /**
     * Register a companion species in common setup on both logical sides.
     * The function must read the current owner's persisted UUID from the entity,
     * or return null for an unowned creature. Never load the owner or a chunk.
     * This grants only party affiliation and declared relations. It creates no
     * member, combat capability, account, token budget or shared personal state.
     */
    static <T extends LivingEntity> void registerCompanion(EntityType<T> type, Function<? super T, UUID> owner) {
        PartyRelations.registerCompanion(type, owner);
    }

    /**
     * Opt in to the exact pair of owners' current personal encounter as well as declarations.
     * Register on both logical sides. It never grants rights to unrelated team members.
     */
    static <T extends LivingEntity> void registerCompanion(EntityType<T> type, Function<? super T, UUID> owner,
                                                           boolean includeEncounters) {
        PartyRelations.registerCompanion(type, owner, includeEncounters);
    }

    /** Current persisted owner for explicitly registered companion species only. No entity lookup. */
    static Optional<UUID> companionOwner(LivingEntity entity) {
        return Optional.ofNullable(PartyRelations.companionOwner(entity));
    }

    /** Also true for a solo owner and their companions, with no roster entry. */
    static boolean sameTeam(Entity first, Entity second) {
        return PartyRelations.isSameTeam(first, second);
    }

    static Optional<PartyApi> find(MinecraftServer server) {
        return PartyService.find(server);
    }

    enum Relation { SELF, ALLY, NEUTRAL, TEMPORARY, DECLARED }
    enum Action {
        READ, CREATE, COLOR, REROLL, INVITE, FTB, OPAC, VANILLA, ACCEPT, DECLINE,
        TRANSFER, KICK, LEAVE, DISBAND, MARK_PLAYER, UNMARK_PLAYER, MARK_TEAM, UNMARK_TEAM;

        public boolean importsRoster() { return this == FTB || this == OPAC || this == VANILLA; }
    }
    enum Result { OK, STALE, NOT_LEADER, ALREADY, INVALID, FULL, EXPIRED, DUPLICATE, MISSING, NO_CHANGE }

    /** Roster order is join order. Includes offline members. */
    record Team(UUID id, String title, int color, UUID leader, List<UUID> members) {
        public Team { members = List.copyOf(members); }
    }
    /** Expiry in overworld game ticks. */
    record Invitation(UUID party, UUID guest, long expires) {}
    /** The target UUID denotes a party if party is true and a person otherwise. */
    record Mark(UUID source, UUID target, boolean party) {}

    /** party is the actor's expected party, or null if ungrouped. target is the
     * inviting party for ACCEPT/DECLINE, the opposing party for *_TEAM and the
     * target player's UUID for all other targeted operations. */
    record Command(Action action, UUID party, UUID target, int color) {
        public Command { Objects.requireNonNull(action, "action"); }
        public Command(Action action, UUID party, UUID target) { this(action, party, target, 0); }
    }
    /** invited counts newly issued invitations, never automatic joins. */
    record Reply(Result result, int invited) {
        public boolean success() { return result == Result.OK; }
    }

    sealed interface Event permits Change, CombatChange {}
    /** The same affected party before and after a command. Either can be null for
     * creation or dissolution. Recipients are populated only for successful invitations. */
    record Change(Command command, UUID actor, Team before, Team after, Set<UUID> recipients) implements Event {
        public Change { recipients = Set.copyOf(recipients); }
    }
    /** Personal engagement, irrespective of any overlapping permanent declarations. */
    record CombatChange(UUID player, Set<UUID> opponents, boolean active) implements Event {
        public CombatChange { opponents = Set.copyOf(opponents); }
    }
    interface Subscription extends AutoCloseable { @Override void close(); }

    Optional<Team> team(UUID partyId);
    Optional<Team> teamOf(UUID playerId);
    /** Last known player name, falling back to the first eight UUID characters. */
    String memberName(UUID playerId);
    List<Team> teams();
    List<Invitation> invitations(UUID playerId);
    Set<Mark> declarations(UUID issuingParty);
    Set<UUID> encounters(UUID playerId);
    Relation relation(UUID a, UUID b);
    boolean canImport(ServerPlayer actor, Action source);
    Reply execute(ServerPlayer actor, Command command);

    /** Observers run on the server thread, after the change. Schedule further
     * mutations for another tick. Close to detach. Subscriptions are save-local. */
    Subscription listen(Consumer<Event> observer);

    default Reply create(ServerPlayer actor, int color) {
        return execute(actor, new Command(Action.CREATE, null, null, color));
    }
    default Reply invite(ServerPlayer actor, UUID party, UUID guest) {
        return execute(actor, new Command(Action.INVITE, party, guest));
    }
    default Reply respond(ServerPlayer actor, UUID invitingParty, boolean accept) {
        return execute(actor, new Command(accept ? Action.ACCEPT : Action.DECLINE, null, invitingParty));
    }
    default Reply reroll(ServerPlayer actor, UUID party) {
        return execute(actor, new Command(Action.REROLL, party, null));
    }
    default boolean friendly(UUID a, UUID b) {
        Relation relation = relation(a, b);
        return relation == Relation.SELF || relation == Relation.ALLY;
    }
    default boolean hostile(UUID a, UUID b) {
        Relation relation = relation(a, b);
        return relation == Relation.TEMPORARY || relation == Relation.DECLARED;
    }
}
