package io.github.stanis360.wurmloch.data;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Was die Gefälle-Turbine an ihre heiße und ihre kalte Seite nimmt. */
public record Temperature(int strength, int ticks) {
    public static final Map<Item, Temperature> HOT = new LinkedHashMap<>();
    public static final Map<Item, Temperature> COLD = new LinkedHashMap<>();

    static {
        HOT.put(Items.MAGMA_BLOCK, new Temperature(2, 1600));
        HOT.put(Items.BLAZE_POWDER, new Temperature(3, 2400));
        HOT.put(Items.LAVA_BUCKET, new Temperature(3, 6000));
        HOT.put(Items.BLAZE_ROD, new Temperature(4, 4800));
        COLD.put(Items.WATER_BUCKET, new Temperature(1, 1200));
        COLD.put(Items.SNOW_BLOCK, new Temperature(2, 1600));
        COLD.put(Items.ICE, new Temperature(2, 2400));
        COLD.put(Items.PACKED_ICE, new Temperature(3, 4800));
        COLD.put(Items.BLUE_ICE, new Temperature(4, 9600));
    }

    /** Jeder andere Ofenbrennstoff heizt auch, nur schwach. */
    public static Temperature hot(ItemStack stack) {
        Temperature known = HOT.get(stack.getItem());
        int burn = known == null && !stack.isEmpty() ? stack.getBurnTime(null) : 0;
        return burn > 0 ? new Temperature(1, burn) : known;
    }

    public static Temperature cold(ItemStack stack) {
        return COLD.get(stack.getItem());
    }
}
