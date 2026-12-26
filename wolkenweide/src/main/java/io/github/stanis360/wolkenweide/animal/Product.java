package io.github.stanis360.wolkenweide.animal;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.NeoForgeMod;

/** Was eine Art liefert. {@code perMinute} gilt für ein Tier, bei Flüssigkeiten in Millibucket. */
public record Product(double perMinute, Liquid liquid, List<Supplier<? extends ItemLike>> items) {
    public enum Liquid {
        NONE, MILK, LAVA;

        public Fluid fluid() {
            return this == MILK ? NeoForgeMod.MILK.get() : Fluids.LAVA;
        }
    }

    public boolean isLiquid() {
        return liquid != Liquid.NONE;
    }
}
