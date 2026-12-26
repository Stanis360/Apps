package io.github.stanis360.lagerkrake.craft;

import io.github.stanis360.lagerkrake.store.ItemKey;
import io.github.stanis360.lagerkrake.store.Stock;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** Sucht für ein Feld im Rezept das passende Stück aus dem Lager. */
public final class Choice {
    private Choice() {}

    /** Am liebsten genau das gezeigte Stück, sonst etwas Gleichwertiges, etwa anderes Holz. Leer, wenn nichts passt. */
    public static ItemStack pick(Stock stock, ItemStack exact, Ingredient field) {
        if (stock.get(exact) > 0) {
            return exact;
        }
        ItemStack best = ItemStack.EMPTY;
        long most = 0;
        for (ItemStack option : field.getItems()) {
            long count = stock.get(option);
            // Benanntes, Verzaubertes und Volles wird nie ungefragt verbastelt.
            if (count > most && option.isComponentsPatchEmpty()) {
                best = option;
                most = count;
            }
        }
        return best.isEmpty() ? best : ItemKey.of(best).stack;
    }
}
