package io.github.stanis360.atomwerk.recipe;

import com.mojang.serialization.Codec;
import io.github.stanis360.atomwerk.Element;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;

/** Eine feste Menge Atome je Element. */
public final class Atoms {
    public static final Codec<Atoms> CODEC = Codec.unboundedMap(Element.CODEC, ExtraCodecs.POSITIVE_INT).xmap(Atoms::of, Atoms::map);
    public static final StreamCodec<FriendlyByteBuf, Atoms> STREAM = StreamCodec.of((buf, atoms) -> buf.writeVarIntArray(atoms.amounts), buf -> new Atoms(buf.readVarIntArray()));

    private final int[] amounts;
    public final int total;

    private Atoms(int[] amounts) {
        this.amounts = amounts;
        int sum = 0;
        for (int n : amounts) {
            sum += n;
        }
        total = sum;
    }

    public static Atoms of(Map<Element, Integer> map) {
        int[] n = new int[Element.COUNT];
        map.forEach((e, amount) -> n[e.ordinal()] = amount);
        return new Atoms(n);
    }

    /** Prozente mehr von allem, abgerundet. */
    public Atoms plus(int percent) {
        return percent == 0 ? this : new Atoms(java.util.Arrays.stream(amounts).map(n -> n + n * percent / 100).toArray());
    }

    public Map<Element, Integer> map() {
        Map<Element, Integer> map = new EnumMap<>(Element.class);
        for (Element e : Element.ALL) {
            if (amounts[e.ordinal()] > 0) {
                map.put(e, amounts[e.ordinal()]);
            }
        }
        return map;
    }

    public int get(Element e) {
        return amounts[e.ordinal()];
    }
}
