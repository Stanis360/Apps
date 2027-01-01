package io.github.stanis360.luftschloss.plan;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;

/** Alles, was ein Gebäude ausmacht. Gleicher Plan ergibt auf Server und Client genau die gleichen Blöcke. */
public record Plan(BuildKind kind, Style style, int accent, int width, int depth, int floors, RoofKind roof, int seed, int options, Sketch sketch, Finish finish) {
    public static final int NO_ACCENT = -1;

    public static final Codec<Plan> CODEC = RecordCodecBuilder.create(i -> i.group(
            byName(BuildKind.class).fieldOf("kind").forGetter(Plan::kind),
            byName(Style.class).fieldOf("style").forGetter(Plan::style),
            Codec.INT.optionalFieldOf("accent", NO_ACCENT).forGetter(Plan::accent),
            Codec.INT.fieldOf("width").forGetter(Plan::width),
            Codec.INT.fieldOf("depth").forGetter(Plan::depth),
            Codec.INT.fieldOf("floors").forGetter(Plan::floors),
            byName(RoofKind.class).optionalFieldOf("roof", RoofKind.AUTO).forGetter(Plan::roof),
            Codec.INT.optionalFieldOf("seed", 0).forGetter(Plan::seed),
            Codec.INT.optionalFieldOf("options", 0).forGetter(Plan::options),
            Sketch.CODEC.optionalFieldOf("sketch", Sketch.EMPTY).forGetter(Plan::sketch),
            Finish.CODEC.optionalFieldOf("finish", Finish.AUTO).forGetter(Plan::finish)).apply(i, Plan::new));

    public static final StreamCodec<ByteBuf, Plan> STREAM_CODEC = StreamCodec.of((buf, plan) -> {
        buf.writeByte(plan.kind.ordinal());
        buf.writeByte(plan.style.ordinal());
        buf.writeByte(plan.accent);
        buf.writeByte(plan.width);
        buf.writeByte(plan.depth);
        buf.writeByte(plan.floors);
        buf.writeByte(plan.roof.ordinal());
        buf.writeInt(plan.seed);
        ByteBufCodecs.VAR_INT.encode(buf, plan.options);
        Sketch.STREAM_CODEC.encode(buf, plan.sketch);
        Finish.STREAM_CODEC.encode(buf, plan.finish);
    }, buf -> new Plan(pick(BuildKind.values(), buf.readByte()), pick(Style.values(), buf.readByte()), buf.readByte(), buf.readByte(), buf.readByte(), buf.readByte(),
            pick(RoofKind.values(), buf.readByte()), buf.readInt(), ByteBufCodecs.VAR_INT.decode(buf), Sketch.STREAM_CODEC.decode(buf),
            Finish.STREAM_CODEC.decode(buf)));

    /** Maße werden immer in den erlaubten Bereich gebracht, egal woher der Plan kommt. */
    public Plan {
        accent = Mth.clamp(accent, NO_ACCENT, DyeColor.values().length - 1);
        width = Mth.clamp(width, kind.minWidth, kind.maxWidth);
        depth = kind.round() ? Mth.clamp(width, kind.minDepth, kind.maxDepth) : Mth.clamp(depth, kind.minDepth, kind.maxDepth);
        if (kind.round()) {
            width |= 1;
            depth = width;
        }
        floors = Mth.clamp(floors, kind.minFloors, kind.maxFloors);
        options &= kind.options();
        if (!roof.fits(kind)) {
            roof = RoofKind.AUTO;
        }
        if (kind != BuildKind.SKETCH) {
            sketch = Sketch.EMPTY;
        }
    }

    public static Plan standard(BuildKind kind, Style style, int seed) {
        int options = Option.FURNITURE.bit() | Option.CHIMNEY.bit();
        return new Plan(kind, style, NO_ACCENT, kind.width, kind.depth, kind.floors, RoofKind.AUTO, seed, options, Sketch.EMPTY, Finish.AUTO);
    }

    public boolean has(Option option) {
        return (options & option.bit()) != 0;
    }

    public boolean isEmpty() {
        return kind == BuildKind.SKETCH && sketch.isEmpty();
    }

    public Plan withKind(BuildKind kind) {
        return new Plan(kind, style, accent, kind.width, kind.depth, kind.floors, roof, seed, options, sketch, finish);
    }

    public Plan withStyle(Style style) {
        return new Plan(kind, style, accent, width, depth, floors, roof, seed, options, sketch, finish);
    }

    public Plan withAccent(int accent) {
        return new Plan(kind, style, accent, width, depth, floors, roof, seed, options, sketch, finish);
    }

    public Plan withSize(int width, int depth, int floors) {
        return new Plan(kind, style, accent, width, depth, floors, roof, seed, options, sketch, finish);
    }

    public Plan withRoof(RoofKind roof) {
        return new Plan(kind, style, accent, width, depth, floors, roof, seed, options, sketch, finish);
    }

    public Plan withSeed(int seed) {
        return new Plan(kind, style, accent, width, depth, floors, roof, seed, options, sketch, finish);
    }

    public Plan withOptions(int options) {
        return new Plan(kind, style, accent, width, depth, floors, roof, seed, options, sketch, finish);
    }

    public Plan withSketch(Sketch sketch) {
        return new Plan(kind, style, accent, width, depth, floors, roof, seed, options, sketch, finish);
    }

    public Plan withFinish(Finish finish) {
        return new Plan(kind, style, accent, width, depth, floors, roof, seed, options, sketch, finish);
    }

    static <E> E pick(E[] values, int index) {
        return values[Mth.clamp(index, 0, values.length - 1)];
    }

    static <E extends Enum<E>> Codec<E> byName(Class<E> type) {
        return Codec.STRING.comapFlatMap(name -> {
            for (E value : type.getEnumConstants()) {
                if (value.name().equalsIgnoreCase(name)) {
                    return com.mojang.serialization.DataResult.success(value);
                }
            }
            return com.mojang.serialization.DataResult.error(() -> "Unbekannt: " + name);
        }, value -> value.name().toLowerCase(Locale.ROOT));
    }
}
