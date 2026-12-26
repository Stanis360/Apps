package io.github.stanis360.lebendeswerk.block;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.world.item.ItemStack;

/** Was in einem Regal vom Lagerraum steht: ein Gegenstand und wie viel es davon im Lager gibt. */
public record Good(ItemStack item, long count) {
    public static final Good NONE = new Good(ItemStack.EMPTY, 0);
    static final Codec<List<Good>> CODEC = RecordCodecBuilder.<Good>create(i -> i.group(
            ItemStack.OPTIONAL_CODEC.fieldOf("item").forGetter(Good::item),
            Codec.LONG.fieldOf("count").forGetter(Good::count)).apply(i, Good::new)).listOf();

    /** Kurz geschrieben: 950, 12k, 3.4M. */
    public String label() {
        if (count < 1000) {
            return Long.toString(count);
        }
        double n = count;
        int unit = -1;
        while (n >= 1000 && unit < 5) {
            n /= 1000;
            unit++;
        }
        // Abrunden, damit nie mehr dasteht, als da ist.
        String number = n < 10 ? Double.toString(Math.floor(n * 10) / 10) : Long.toString((long) n);
        return (number.endsWith(".0") ? number.substring(0, number.length() - 2) : number) + "kMGTPE".charAt(unit);
    }

    boolean looksLike(Good other) {
        return ItemStack.isSameItemSameComponents(item, other.item) && label().equals(other.label());
    }
}
