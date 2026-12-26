package io.github.stanis360.lebendeswerk.work;

import io.github.stanis360.lebendeswerk.logic.Organ;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Eine Sache, die ein Organ tun kann. {@code near} sind Organe, die dafür direkt daneben sitzen müssen.
 * Passen für dasselbe Ding mehrere Wege, nimmt das Organ den mit dem höchsten {@code rank}, den seine Nachbarn erlauben.
 * {@code program} ist der Schalter im Menü, zu dem der Weg gehört, {@code auto} ob er von allein an ist.
 */
public record Way(String id, Organ organ, String program, boolean auto, Set<Organ> near, int rank, List<Need> items, Map<String, Integer> drinks, List<ItemStack> makes,
        Map<String, Integer> juices, double work) {
    public record Need(Ingredient ingredient, int count) {}

    public boolean allowed(Set<Organ> neighbours) {
        return neighbours.containsAll(near);
    }

    /** Nur bei Wegen ohne Gegenstände: der Saft, an dem man sie erkennt. */
    public String mainJuice() {
        return drinks.keySet().iterator().next();
    }
}
