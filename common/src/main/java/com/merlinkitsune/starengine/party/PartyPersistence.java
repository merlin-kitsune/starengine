package com.merlinkitsune.starengine.party;

import static com.merlinkitsune.starengine.api.party.PartyApi.*;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.UUID;

public final class PartyPersistence {
    private PartyPersistence() {}

    private static final Codec<UUID> ID = Codec.STRING.comapFlatMap(raw -> {
        try {
            UUID id = UUID.fromString(raw);
            if (id.toString().equalsIgnoreCase(raw)) return DataResult.success(id);
            return DataResult.error(() -> "Non-canonical party UUID: " + raw);
        } catch (IllegalArgumentException malformed) {
            return DataResult.error(() -> "Invalid party UUID: " + raw);
        }
    }, UUID::toString);
    private static final Codec<Team> TEAM = RecordCodecBuilder.create(instance -> instance.group(
            ID.fieldOf("id").forGetter(Team::id),
            Codec.STRING.fieldOf("name").forGetter(Team::title),
            Codec.INT.fieldOf("color").forGetter(Team::color),
            ID.fieldOf("leader").forGetter(Team::leader),
            ID.listOf().fieldOf("members").forGetter(Team::members)
    ).apply(instance, Team::new));
    private static final Codec<Invitation> INVITE = RecordCodecBuilder.create(instance -> instance.group(
            ID.fieldOf("party").forGetter(Invitation::party),
            ID.fieldOf("guest").forGetter(Invitation::guest),
            Codec.LONG.fieldOf("expires").forGetter(Invitation::expires)
    ).apply(instance, Invitation::new));
    private static final Codec<Mark> MARK = RecordCodecBuilder.create(instance -> instance.group(
            ID.fieldOf("from").forGetter(Mark::source),
            ID.fieldOf("target").forGetter(Mark::target),
            Codec.BOOL.fieldOf("party").forGetter(Mark::party)
    ).apply(instance, Mark::new));
    private static final Codec<PartyBook.State> STATE = RecordCodecBuilder.create(instance -> instance.group(
            TEAM.listOf().fieldOf("teams").forGetter(PartyBook.State::teams),
            Codec.unboundedMap(ID, Codec.STRING).fieldOf("names").forGetter(PartyBook.State::names),
            INVITE.listOf().fieldOf("invites").forGetter(PartyBook.State::invites),
            MARK.listOf().fieldOf("marks").forGetter(PartyBook.State::marks)
    ).apply(instance, PartyBook.State::new));

    public static final Codec<PartyBook> CODEC = STATE.comapFlatMap(state -> {
        try {
            return DataResult.success(PartyBook.load(state));
        } catch (IllegalArgumentException malformed) {
            return DataResult.error(malformed::getMessage);
        }
    }, PartyBook::snapshot);
}
