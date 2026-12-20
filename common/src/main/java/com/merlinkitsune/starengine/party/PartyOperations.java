package com.merlinkitsune.starengine.party;

import java.util.*;

import static com.merlinkitsune.starengine.api.party.PartyApi.*;

/** One command path for UI and addon callers. The host supplies identity and trusted rosters. */
public final class PartyOperations {
    public interface Directory {
        boolean online(UUID player);
        boolean enabled(Action source);
        Set<UUID> members(Action source);
    }
    public record Outcome(Reply reply, Change change) {}

    private final PartyBook book;
    private final Map<UUID, Long> importUntil = new HashMap<>();

    public PartyOperations(PartyBook book) { this.book = Objects.requireNonNull(book); }
    public void disconnected(UUID actor) { importUntil.remove(actor); }

    private static Outcome rejected(Result result) { return new Outcome(new Reply(result, 0), null); }

    public Outcome apply(UUID actor, Command request, long now, Directory directory) {
        Action action = request.action();
        UUID party = request.party(), target = request.target();
        if (!directory.online(actor)) return rejected(Result.STALE);
        if (action == Action.READ) return new Outcome(new Reply(Result.OK, 0), null);
        if (!Objects.equals(party, book.id(actor))) return rejected(Result.STALE);
        boolean reply = action == Action.ACCEPT || action == Action.DECLINE;
        if (target == null && switch (action) {
            case INVITE, ACCEPT, DECLINE, KICK, TRANSFER, MARK_PLAYER, MARK_TEAM, UNMARK_PLAYER, UNMARK_TEAM -> true;
            default -> false;
        }) return rejected(Result.INVALID);
        UUID affectedParty = reply ? target : party;
        Team before = book.team(affectedParty);
        Set<UUID> recipients = Set.of();
        if (action.importsRoster()) {
            // Check authority before enumerating another mod's party, even with a forged packet.
            if (!book.leads(actor, party)) return rejected(Result.NOT_LEADER);
            if (!directory.enabled(action)) return rejected(Result.MISSING);
            if (now < importUntil.getOrDefault(actor, 0L)) return rejected(Result.NO_CHANGE);
            importUntil.put(actor, now + 20);
            Set<UUID> roster = directory.members(action);
            var invited = new LinkedHashSet<UUID>();
            for (UUID guest : roster) {
                if (guest != null && !actor.equals(guest) && book.invite(actor, party, guest, now) == Result.OK)
                    invited.add(guest);
            }
            if (invited.isEmpty()) return rejected(Result.MISSING);
            recipients = Set.copyOf(invited);
        } else {
            Result result = switch (action) {
                case CREATE -> book.create(actor, request.color());
                case COLOR -> book.color(actor, party, request.color());
                case REROLL -> book.reroll(actor, party);
                case LEAVE -> book.leave(actor, party, actor);
                case DISBAND -> book.disband(actor, party);
                case KICK -> actor.equals(target) ? Result.INVALID : book.leave(actor, party, target);
                case TRANSFER -> book.transfer(actor, party, target);
                case INVITE -> directory.online(target) ? book.invite(actor, party, target, now) : Result.MISSING;
                case ACCEPT, DECLINE -> book.respond(actor, target, action == Action.ACCEPT, now);
                case MARK_PLAYER -> directory.online(target) ? book.mark(actor, party, target, false, true) : Result.MISSING;
                case MARK_TEAM -> book.mark(actor, party, target, true, true);
                case UNMARK_PLAYER, UNMARK_TEAM -> book.mark(actor, party, target, action == Action.UNMARK_TEAM, false);
                default -> Result.INVALID;
            };
            if (result != Result.OK) return rejected(result);
            if (action == Action.INVITE) recipients = Set.of(target);
        }
        Team after = action == Action.CREATE ? book.of(actor) : book.team(affectedParty);
        return new Outcome(new Reply(Result.OK, recipients.size()), new Change(request, actor, before, after, recipients));
    }
}
