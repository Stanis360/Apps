package io.github.stanis360.leerenwerk.ausruestung;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Die Module in einem Teil, in der Reihenfolge des Einbaus. Unveränderlich, wie es Datenkomponenten verlangen. */
public record Einbau(List<Platz> plaetze) {
    public record Platz(String modul, boolean an) {
        static final Codec<Platz> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("modul").forGetter(Platz::modul), Codec.BOOL.optionalFieldOf("an", true).forGetter(Platz::an)).apply(i, Platz::new));
        static final StreamCodec<ByteBuf, Platz> NETZ = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Platz::modul, ByteBufCodecs.BOOL, Platz::an, Platz::new);
    }

    public static final Einbau LEER = new Einbau(List.of());
    static final Codec<Einbau> CODEC = Platz.CODEC.listOf().xmap(Einbau::new, Einbau::plaetze);
    static final StreamCodec<ByteBuf, Einbau> NETZ = Platz.NETZ.apply(ByteBufCodecs.list()).map(Einbau::new, Einbau::plaetze);

    public Einbau {
        plaetze = List.copyOf(plaetze);
    }

    public int zahl(Modul m) {
        return (int) plaetze.stream().filter(p -> p.modul().equals(m.id())).count();
    }

    public boolean an(Modul m) {
        return plaetze.stream().anyMatch(p -> p.an() && p.modul().equals(m.id()));
    }

    Einbau mit(Modul m) {
        List<Platz> l = new ArrayList<>(plaetze);
        l.add(new Platz(m.id(), true));
        return new Einbau(l);
    }

    Einbau ohneLetztes() {
        return new Einbau(plaetze.subList(0, plaetze.size() - 1));
    }

    Einbau umgeschaltet(int i) {
        List<Platz> l = new ArrayList<>(plaetze);
        l.set(i, new Platz(l.get(i).modul(), !l.get(i).an()));
        return new Einbau(l);
    }
}
