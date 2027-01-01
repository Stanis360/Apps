package io.github.stanis360.luftschloss.plan;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Random;
import net.minecraft.network.codec.StreamCodec;

/** Welche Lichtblöcke und welche Betonmuster ein Gebäude bekommt. */
public record Finish(Lamp lamp, Carving wall, Carving frame, Carving floor) {
    public static final Finish AUTO = new Finish(Lamp.AUTO, Carving.AUTO, Carving.AUTO, Carving.AUTO);
    /** Genau wie vor Version 0.3. Alte Baustellen brauchen das, damit sie sich noch zurückbauen lassen. */
    public static final Finish CLASSIC = new Finish(Lamp.CLASSIC, Carving.PLAIN, Carving.PLAIN, Carving.PLAIN);

    public static final Codec<Finish> CODEC = RecordCodecBuilder.create(i -> i.group(
            Plan.byName(Lamp.class).optionalFieldOf("lamp", Lamp.AUTO).forGetter(Finish::lamp),
            Plan.byName(Carving.class).optionalFieldOf("wall", Carving.AUTO).forGetter(Finish::wall),
            Plan.byName(Carving.class).optionalFieldOf("frame", Carving.AUTO).forGetter(Finish::frame),
            Plan.byName(Carving.class).optionalFieldOf("floor", Carving.AUTO).forGetter(Finish::floor)).apply(i, Finish::new));

    public static final StreamCodec<ByteBuf, Finish> STREAM_CODEC = StreamCodec.of((buf, finish) -> {
        buf.writeByte(finish.lamp.ordinal());
        buf.writeByte(finish.wall.ordinal());
        buf.writeByte(finish.frame.ordinal());
        buf.writeByte(finish.floor.ordinal());
    }, buf -> new Finish(Plan.pick(Lamp.values(), buf.readByte()), Plan.pick(Carving.values(), buf.readByte()), Plan.pick(Carving.values(), buf.readByte()),
            Plan.pick(Carving.values(), buf.readByte())));

    /** Teile eines Gebäudes, die ein eigenes Muster haben. */
    public enum Part { WALL, FRAME, FLOOR }

    /** Ruhige Muster für das automatische Aussehen. */
    private static final List<List<Carving>> CALM = List.of(
            List.of(Carving.LARGE_TILE, Carving.CHIPPED_SMOOTH, Carving.PANEL, Carving.TRIPLE_BRICKS, Carving.CHIPPED_STACKED, Carving.CHIPPED_PANEL),
            List.of(Carving.LAYER, Carving.PANEL, Carving.CHIPPED_PEGGED, Carving.WEAVER, Carving.CHIPPED_BOLTED),
            List.of(Carving.TILES_MEDIUM, Carving.LARGE_TILE, Carving.FRENCH, Carving.ROAD, Carving.CHIPPED_TILES));

    public Carving pattern(Part part) {
        return switch (part) {
            case WALL -> wall;
            case FRAME -> frame;
            case FLOOR -> floor;
        };
    }

    public Finish with(Part part, Carving pattern) {
        return new Finish(lamp, part == Part.WALL ? pattern : wall, part == Part.FRAME ? pattern : frame, part == Part.FLOOR ? pattern : floor);
    }

    public Finish withLamp(Lamp lamp) {
        return new Finish(lamp, wall, frame, floor);
    }

    /** Das Muster, das wirklich gebaut wird. Andere Stile haben von sich aus nur glatten Beton. */
    public Carving resolve(Part part, Style style, int seed) {
        Carving chosen = pattern(part);
        if (chosen != Carving.AUTO) {
            return chosen;
        }
        List<Carving> calm = CALM.get(part.ordinal()).stream().filter(Carving::exists).toList();
        if (!style.modern() || calm.isEmpty()) {
            return Carving.PLAIN;
        }
        // Eigene Schrittweite je Teil, damit benachbarte Würfel verschieden aussehen
        return calm.get(Math.floorMod(seed * (part.ordinal() * 2 + 1) + seed / 10 + style.ordinal() * 2, calm.size()));
    }

    /** Würfelt aus allen vorhandenen Mustern, die Lampen bleiben. */
    public Finish roll(Random random) {
        List<Carving> all = Carving.choices().stream().filter(p -> p != Carving.AUTO).toList();
        return new Finish(lamp, all.get(random.nextInt(all.size())), all.get(random.nextInt(all.size())), all.get(random.nextInt(all.size())));
    }
}
