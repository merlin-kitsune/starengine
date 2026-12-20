package com.merlinkitsune.starengine.party;

import com.merlinkitsune.starengine.api.party.PartyApi;
import static com.merlinkitsune.starengine.api.party.PartyApi.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Server-thread implementation. A host owns one instance per save and supplies persistence
 * and notification hooks. There are no loader event registrations or static server references.
 */
public final class PartyService {
    private static final Logger LOG = LoggerFactory.getLogger("starengine.party");
    private static volatile Function<MinecraftServer, PartyService> lookup;
    private final MinecraftServer server;
    private final PartyBook book;
    private final PartyOperations operations;
    private final Predicate<Action> enabled;
    private final Consumer<Change> sync;
    private final List<Consumer<Event>> listeners = new CopyOnWriteArrayList<>();
    private final PartyApi access = new Access();
    private boolean notifying;

    /** Never expose the host object (and thus attack/death hooks) to consumers. */
    public PartyApi api() { return access; }

    public PartyService(MinecraftServer server, PartyBook book, Predicate<Action> enabled, Consumer<Change> sync) {
        this.server = Objects.requireNonNull(server);
        this.book = Objects.requireNonNull(book);
        this.operations = new PartyOperations(book);
        this.enabled = Objects.requireNonNull(enabled);
        this.sync = Objects.requireNonNull(sync);
    }

    /** For the save-owning host only. Addons consume PartyApi.find. */
    public static synchronized void install(Function<MinecraftServer, PartyService> provider) {
        if (lookup != null) throw new IllegalStateException("A party host has already been installed");
        lookup = Objects.requireNonNull(provider);
    }

    public static Optional<PartyApi> find(MinecraftServer server) {
        var provider = lookup;
        if (server == null || provider == null) return Optional.empty();
        checkThread(server);
        return server.overworld() == null ? Optional.empty() : Optional.ofNullable(provider.apply(server)).map(PartyService::api);
    }

    private static void checkThread(MinecraftServer server) {
        if (!server.isSameThread()) throw new IllegalStateException("Party operations require the server thread");
    }

    private boolean current(ServerPlayer actor) {
        return actor != null && server.getPlayerList().getPlayer(actor.getUUID()) == actor;
    }

    private final class Access implements PartyApi {
        @Override public Optional<Team> team(UUID id) {
            checkThread(server);
            return Optional.ofNullable(book.team(Objects.requireNonNull(id)));
        }
        @Override public Optional<Team> teamOf(UUID id) {
            checkThread(server);
            return Optional.ofNullable(book.of(Objects.requireNonNull(id)));
        }
        @Override public String memberName(UUID id) {
            checkThread(server);
            return book.name(Objects.requireNonNull(id));
        }
        @Override public List<Team> teams() {
            checkThread(server);
            return List.copyOf(book.teams());
        }
        @Override public List<Invitation> invitations(UUID id) {
            checkThread(server);
            return List.copyOf(book.invites(Objects.requireNonNull(id), server.overworld().getGameTime()));
        }
        @Override public Set<Mark> declarations(UUID partyId) {
            checkThread(server);
            var result = new LinkedHashSet<Mark>();
            for (Mark mark : book.marks()) if (mark.source().equals(partyId)) result.add(mark);
            return Set.copyOf(result);
        }
        @Override public Set<UUID> encounters(UUID player) {
            checkThread(server);
            return Set.copyOf(book.fighting(player));
        }
        @Override public Relation relation(UUID a, UUID b) {
            checkThread(server);
            return book.relation(Objects.requireNonNull(a), Objects.requireNonNull(b));
        }

        @Override public boolean canImport(ServerPlayer actor, Action source) {
            checkThread(server);
            return current(actor) && source != null && source.importsRoster()
                    && book.leads(actor.getUUID(), book.id(actor.getUUID())) && enabled.test(source)
                    && PartyInvitations.available(actor, source);
        }

        @Override public Reply execute(ServerPlayer actor, Command command) {
            checkThread(server);
            if (!current(actor)) return new Reply(Result.STALE, 0);
            if (command == null || notifying) return new Reply(Result.INVALID, 0);
            PartyOperations.Outcome outcome = operations.apply(actor.getUUID(), command, server.overworld().getGameTime(),
                    new PartyOperations.Directory() {
                        @Override public boolean online(UUID player) {
                            return server.getPlayerList().getPlayer(player) != null;
                        }
                        @Override public boolean enabled(Action source) {
                            return canImport(actor, source);
                        }
                        @Override public Set<UUID> members(Action source) {
                            return PartyInvitations.members(actor, source);
                        }
                    });
            if (outcome.change() != null) {
                sync.accept(outcome.change());
                emit(outcome.change());
            }
            return outcome.reply();
        }

        @Override public Subscription listen(Consumer<Event> observer) {
            checkThread(server);
            var handle = new Registration(listeners, Objects.requireNonNull(observer));
            listeners.add(handle);
            return handle;
        }
    }

    /** Host-only transition, after a confirmed direct attack. */
    public boolean onAttack(UUID actor, UUID target) {
        checkThread(server);
        if (!book.attacked(actor, target)) return false;
        if (!listeners.isEmpty()) emit(new CombatChange(actor, Set.of(target), true));
        return true;
    }
    public Set<UUID> endCombat(UUID player) {
        checkThread(server);
        Set<UUID> ended = book.endCombat(player);
        if (!ended.isEmpty() && !listeners.isEmpty()) emit(new CombatChange(player, ended, false));
        return ended;
    }
    public void disconnected(UUID player) {
        checkThread(server);
        operations.disconnected(player);
    }

    /** A retained, closed handle must not keep a previous world or addon alive. */
    private static final class Registration implements Subscription, Consumer<Event> {
        private List<Consumer<Event>> listeners;
        private volatile Consumer<Event> observer;

        Registration(List<Consumer<Event>> listeners, Consumer<Event> observer) {
            this.listeners = listeners;
            this.observer = observer;
        }

        @Override public void accept(Event event) {
            var active = observer;
            if (active != null) active.accept(event);
        }

        @Override public synchronized void close() {
            if (listeners == null) return;
            listeners.remove(this);
            listeners = null;
            observer = null;
        }
    }

    private void emit(Event event) {
        boolean wasNotifying = notifying;
        notifying = true;
        try {
            for (var observer : listeners) {
                try { observer.accept(event); }
                catch (RuntimeException | LinkageError error) {
                    LOG.warn("Party observer failed after a committed change", error);
                }
            }
        } finally {
            notifying = wasNotifying;
        }
    }
}
