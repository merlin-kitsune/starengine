package com.merlinkitsune.starengine.party;

import static com.merlinkitsune.starengine.api.party.PartyApi.*;

import java.util.*;

/**
 * One server-owned index per save. Only the server thread mutates it. Team UUIDs survive
 * renames, leadership changes, offline members and dimension changes. No external team is
 * consulted during a relationship query.
 */
public final class PartyBook {
    public static final int NAME_LENGTH = 20;
    public static final int INVITE_TICKS = 20 * 60 * 5;
    public static final int PALETTE_SIZE = 8;
    private static final int MAX_INVITES = 32;

    public record State(List<Team> teams, Map<UUID, String> names, List<Invitation> invites,
                        List<Mark> marks) {}

    private final Map<UUID, Team> teams = new LinkedHashMap<>();
    private final Map<UUID, UUID> membership = new HashMap<>();
    private final Map<UUID, String> names = new HashMap<>();
    private final Map<UUID, Map<UUID, Long>> invitations = new LinkedHashMap<>();
    private final Set<Mark> marks = new LinkedHashSet<>();
    // A declaration belongs to its issuing party. Player targets follow their current party.
    // Rebuild only on a roster/declaration change. A hit only needs two map lookups.
    private final Map<UUID, Set<UUID>> rivals = new HashMap<>();
    // Symmetric and transient. Never serialized, so a restart is also a disconnect.
    private final Map<UUID, Set<UUID>> encounters = new HashMap<>();
    private long nextExpiry = Long.MAX_VALUE;

    public Team team(UUID party) { return teams.get(party); }
    public Team of(UUID player) { return team(id(player)); }
    public UUID id(UUID player) { return membership.get(player); }
    public Collection<Team> teams() { return Collections.unmodifiableCollection(teams.values()); }
    public String name(UUID id) { return names.getOrDefault(id, id.toString().substring(0, 8)); }

    public void forgetNameIfUnused(UUID id) {
        if (!savesName(id)) names.remove(id);
    }

    public boolean remember(UUID id, String name) {
        return !name.equals(names.put(id, name));
    }

    public boolean savesName(UUID player) {
        return membership.containsKey(player) || marks.stream().anyMatch(m -> !m.party() && player.equals(m.target()));
    }

    public boolean same(UUID a, UUID b) {
        UUID team = id(a);
        return a.equals(b) || (team != null && team.equals(id(b)));
    }

    public static boolean validName(String name) {
        return name != null && !name.isBlank() && name.length() <= NAME_LENGTH
                && name.codePoints().allMatch(c -> Character.isLetterOrDigit(c)
                        || c == ' ' || c == '_' || c == '-' || c == '·');
    }

    private Result checkTitle(String title, int color, UUID except) {
        if (!validName(title) || color < 0 || color >= PALETTE_SIZE) return Result.INVALID;
        for (Team t : teams.values()) {
            if (!t.id().equals(except) && t.title().equalsIgnoreCase(title)) return Result.DUPLICATE;
        }
        return Result.OK;
    }

    /** Creation and rerolls never accept a proposed title from a client or addon. */
    public Result create(UUID actor, int color) {
        if (id(actor) != null) return Result.ALREADY;
        if (color < 0 || color >= PALETTE_SIZE) return Result.INVALID;
        String title = PartyNames.draw(teams.values());
        UUID party = UUID.randomUUID();
        teams.put(party, new Team(party, title, color, actor, List.of(actor)));
        membership.put(actor, party);
        invitations.remove(actor);
        rebuildRivals();
        return Result.OK;
    }

    public boolean leads(UUID actor, UUID expected) {
        Team team = team(expected);
        return team != null && team.leader().equals(actor);
    }

    public Result color(UUID actor, UUID expected, int color) {
        if (!leads(actor, expected)) return Result.NOT_LEADER;
        if (color < 0 || color >= PALETTE_SIZE) return Result.INVALID;
        Team t = team(expected);
        if (t.color() == color) return Result.NO_CHANGE;
        teams.put(expected, new Team(expected, t.title(), color, actor, t.members()));
        return Result.OK;
    }

    public Result reroll(UUID actor, UUID expected) {
        if (!leads(actor, expected)) return Result.NOT_LEADER;
        Team t = team(expected);
        String title = PartyNames.draw(teams.values());
        teams.put(expected, new Team(expected, title, t.color(), actor, t.members()));
        return Result.OK;
    }

    public Result invite(UUID actor, UUID expected, UUID guest, long now) {
        if (!leads(actor, expected)) return Result.NOT_LEADER;
        if (id(guest) != null) return Result.ALREADY;
        Map<UUID, Long> mailbox = invitations.computeIfAbsent(guest, unused -> new LinkedHashMap<>());
        mailbox.values().removeIf(expiry -> expiry <= now);
        if (mailbox.containsKey(expected)) return Result.DUPLICATE;
        if (mailbox.size() >= MAX_INVITES) return Result.FULL;
        mailbox.put(expected, now + INVITE_TICKS);
        nextExpiry = Math.min(nextExpiry, now + INVITE_TICKS);
        return Result.OK;
    }

    public List<Invitation> invites(UUID guest, long now) {
        var result = new ArrayList<Invitation>();
        var mailbox = invitations.get(guest);
        if (mailbox != null) mailbox.forEach((party, expiry) -> {
            if (expiry > now) result.add(new Invitation(party, guest, expiry));
        });
        return result;
    }

    public boolean invited(UUID party, UUID guest, long now) {
        Map<UUID, Long> mailbox = invitations.get(guest);
        return mailbox != null && mailbox.getOrDefault(party, 0L) > now;
    }

    public Result respond(UUID actor, UUID party, boolean accept, long now) {
        if (id(actor) != null) return Result.ALREADY;
        if (team(party) == null || !invited(party, actor, now)) return Result.EXPIRED;
        if (!accept) {
            invitations.get(actor).remove(party);
            if (invitations.get(actor).isEmpty()) invitations.remove(actor);
            return Result.OK;
        }
        Team t = team(party);
        var members = new ArrayList<>(t.members());
        members.add(actor);
        membershipsJoined(actor, t);
        teams.put(party, new Team(party, t.title(), t.color(), t.leader(), members));
        return Result.OK;
    }

    private void membershipsJoined(UUID actor, Team t) {
        membership.put(actor, t.id());
        invitations.remove(actor);
        // Joining suppresses both kinds of hostility. Only death/logout ends combat.
        rebuildRivals();
    }

    public Result transfer(UUID actor, UUID expected, UUID next) {
        if (!leads(actor, expected)) return Result.NOT_LEADER;
        if (!expected.equals(id(next)) || actor.equals(next)) return Result.INVALID;
        Team t = team(expected);
        teams.put(expected, new Team(expected, t.title(), t.color(), next, t.members()));
        return Result.OK;
    }

    public Result leave(UUID actor, UUID expected, UUID player) {
        if (expected == null || !expected.equals(id(player))) return Result.STALE;
        if (!actor.equals(player) && !leads(actor, expected)) return Result.NOT_LEADER;
        Team t = team(expected);
        if (t.members().size() == 1) return disband(actor, expected);
        var members = new ArrayList<>(t.members());
        members.remove(player);
        UUID owner = player.equals(t.leader()) ? members.get(0) : t.leader();
        membership.remove(player);
        rebuildRivals();
        teams.put(expected, new Team(expected, t.title(), t.color(), owner, members));
        return Result.OK;
    }

    public Result disband(UUID actor, UUID expected) {
        if (!leads(actor, expected)) return Result.NOT_LEADER;
        Team gone = teams.remove(expected);
        gone.members().forEach(membership::remove);
        invitations.values().removeIf(mailbox -> {
            mailbox.remove(expected);
            return mailbox.isEmpty();
        });
        marks.removeIf(m -> m.source().equals(expected) || m.party() && m.target().equals(expected));
        rebuildRivals();
        return Result.OK;
    }

    public Set<Mark> marks() { return Collections.unmodifiableSet(marks); }
    public Result mark(UUID actor, UUID expected, UUID target, boolean party, boolean enable) {
        if (!leads(actor, expected)) return Result.NOT_LEADER;
        Mark mark = new Mark(expected, target, party);
        if (target == null || enable && (party ? !teams.containsKey(target) || target.equals(expected) : same(actor, target)))
            return Result.INVALID;
        if (!(enable ? marks.add(mark) : marks.remove(mark))) return Result.NO_CHANGE;
        rebuildRivals();
        return Result.OK;
    }

    private UUID side(UUID player) {
        return membership.getOrDefault(player, player);
    }

    private void rebuildRivals() {
        rivals.clear();
        for (Mark mark : marks) {
            UUID from = mark.source(), to = mark.party() ? mark.target() : side(mark.target());
            if (from.equals(to)) continue;
            rivals.computeIfAbsent(from, k -> new HashSet<>()).add(to);
            rivals.computeIfAbsent(to, k -> new HashSet<>()).add(from);
        }
    }

    public boolean fixed(UUID a, UUID b) {
        return rivals.getOrDefault(side(a), Set.of()).contains(side(b));
    }

    public Relation relation(UUID a, UUID b) {
        if (a.equals(b)) return Relation.SELF;
        if (same(a, b)) return Relation.ALLY;
        if (fixed(a, b)) return Relation.DECLARED;
        return encounters.getOrDefault(a, Set.of()).contains(b) ? Relation.TEMPORARY : Relation.NEUTRAL;
    }

    public boolean hostile(UUID a, UUID b) {
        return fixed(a, b) || (encounters.getOrDefault(a, Set.of()).contains(b) && !same(a, b));
    }

    public Set<UUID> fighting(UUID player) {
        Set<UUID> contacts = encounters.get(player);
        return contacts == null ? Set.of() : Collections.unmodifiableSet(contacts);
    }

    public boolean attacked(UUID a, UUID b) {
        if (same(a, b)) return false;
        if (!encounters.computeIfAbsent(a, k -> new HashSet<>()).add(b)) return false;
        encounters.computeIfAbsent(b, k -> new HashSet<>()).add(a);
        return true;
    }

    private void removeContact(UUID actor, UUID target) {
        Set<UUID> contacts = encounters.get(actor);
        if (contacts != null && contacts.remove(target) && contacts.isEmpty()) encounters.remove(actor);
    }

    /** Returns just the other endpoints to invalidate on actual death or logout. */
    public Set<UUID> endCombat(UUID player) {
        Set<UUID> contacts = encounters.remove(player);
        if (contacts == null) return Set.of();
        for (UUID other : contacts) removeContact(other, player);
        return Collections.unmodifiableSet(contacts);
    }

    /** Per-flush cache. Offline owners can still have a companion in a loaded chunk. */
    public final class Audience {
        private final java.util.function.Predicate<UUID> online;
        private final Map<UUID, Set<UUID>> members = new HashMap<>();
        private final Map<UUID, Integer> onlineCounts = new HashMap<>();
        private final Map<UUID, Set<UUID>> fixed = new HashMap<>();

        public Audience(java.util.function.Predicate<UUID> online) { this.online = online; }

        private Set<UUID> identities(UUID group) {
            return members.computeIfAbsent(group, key -> {
                Team team = teams.get(key);
                return team == null ? Set.of(key) : Set.copyOf(team.members());
            });
        }

        public int onlineCount(UUID viewer) {
            UUID party = id(viewer);
            return party == null ? 0 : onlineCounts.computeIfAbsent(party,
                    key -> (int) identities(key).stream().filter(online).count());
        }

        public Set<UUID> allies(UUID viewer) {
            UUID team = id(viewer);
            return team == null ? Set.of() : identities(team);
        }

        public Set<UUID> declared(UUID viewer) {
            return fixed.computeIfAbsent(side(viewer), key -> {
                Set<UUID> result = new HashSet<>();
                for (UUID enemy : rivals.getOrDefault(key, Set.of())) result.addAll(identities(enemy));
                return Set.copyOf(result);
            });
        }

        public Set<UUID> temporary(UUID viewer) {
            if (!encounters.containsKey(viewer)) return Set.of();
            Set<UUID> result = new HashSet<>();
            for (UUID opponent : encounters.get(viewer)) {
                if (online.test(opponent) && !same(viewer, opponent) && !fixed(viewer, opponent)) result.add(opponent);
            }
            return Set.copyOf(result);
        }
    }

    public boolean expire(long now) {
        if (now < nextExpiry) return false;
        nextExpiry = Long.MAX_VALUE;
        boolean changed = false;
        for (var mailbox : invitations.values()) {
            changed |= mailbox.values().removeIf(expiry -> expired(expiry, now));
        }
        invitations.values().removeIf(Map::isEmpty);
        return changed;
    }

    private boolean expired(long expiry, long now) {
        if (expiry <= now) return true;
        nextExpiry = Math.min(nextExpiry, expiry);
        return false;
    }

    public State snapshot() {
        var savedNames = new HashMap<UUID, String>();
        var invites = new ArrayList<Invitation>();
        membership.keySet().forEach(id -> savedNames.put(id, name(id)));
        for (Mark m : marks) if (!m.party()) savedNames.put(m.target(), name(m.target()));
        invitations.forEach((guest, mailbox) -> mailbox.forEach((party, expiry) ->
                invites.add(new Invitation(party, guest, expiry))));
        return new State(List.copyOf(teams.values()), savedNames, invites, List.copyOf(marks));
    }

    public static PartyBook load(State state) {
        PartyBook book = new PartyBook();
        book.names.putAll(state.names());
        for (Team t : state.teams()) {
            if (book.teams.containsKey(t.id()) || !t.members().contains(t.leader())
                    || book.checkTitle(t.title(), t.color(), t.id()) != Result.OK) {
                throw new IllegalArgumentException("Malformed party " + t.id());
            }
            for (UUID uuid : t.members()) {
                if (book.membership.putIfAbsent(uuid, t.id()) != null)
                    throw new IllegalArgumentException("Duplicate party membership " + uuid);
            }
            book.teams.put(t.id(), t);
        }
        for (Invitation invite : state.invites()) {
            if (book.team(invite.party()) == null || book.id(invite.guest()) != null) continue;
            book.invitations.computeIfAbsent(invite.guest(), unused -> new LinkedHashMap<>())
                    .put(invite.party(), invite.expires());
            book.nextExpiry = Math.min(book.nextExpiry, invite.expires());
        }
        for (Mark mark : state.marks()) {
            if (book.team(mark.source()) == null || (mark.party() && book.team(mark.target()) == null)) continue;
            if (!mark.party() || !mark.source().equals(mark.target())) book.marks.add(mark);
        }
        book.rebuildRivals();
        return book;
    }
}
