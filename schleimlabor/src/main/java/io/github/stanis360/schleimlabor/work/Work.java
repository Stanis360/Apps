package io.github.stanis360.schleimlabor.work;

import io.github.stanis360.schleimlabor.logic.Species;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/**
 * Eine Arbeit, die eine Schleimart beherrscht.
 *
 * @param keepFluids die Flüssigkeiten müssen da sein, werden aber nicht verbraucht
 * @param time       Dauer in Ticks für einen kleinen Schleim ohne gute Anlagen
 * @param bonus      ob die Anlage „Ertrag“ hier etwas obendrauf gibt
 * @param manual     macht der Schleim nur, wenn man es ihm aufträgt
 * @param listed     ob JEI die Arbeit zeigt
 */
public record Work(ResourceLocation id, Species species, List<SizedIngredient> items, List<SizedFluidIngredient> fluids, boolean keepFluids,
        ItemStack result, FluidStack resultFluid, int time, boolean bonus, boolean manual, boolean listed) {
    /** Der Gärtnerschleim stellt nichts her, er verteilt nur. */
    public boolean spreads() {
        return result.isEmpty() && resultFluid.isEmpty();
    }
}
