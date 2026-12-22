package io.github.stanis360.spiegelinsel.reverse;

import java.util.List;
import net.minecraft.world.item.ItemStack;

/**
 * Was aus einem Gegenstand wird.
 *
 * @param consumed so viele Stück verschwinden auf einmal
 * @param kept     kommt immer vollständig heraus, zum Beispiel das entzauberte Schwert. Steht an erster Stelle.
 * @param parts    Zutaten, davon gibt es nur den eingestellten Anteil zurück
 * @param shimmer  so viel Schimmer entsteht (positiv) oder wird verbraucht (negativ), zusätzlich zu dem für verlorene Zutaten
 */
public record Reversal(int consumed, List<ItemStack> kept, List<Part> parts, double shimmer) {
    /** Zutat mit Bruchteilen, denn eine Tür besteht aus zwei Dritteln von drei Brettern. */
    public record Part(ItemStack item, double amount) {}

    public double units() {
        return parts.stream().mapToDouble(Part::amount).sum();
    }

    public double cost() {
        return Math.max(0, -shimmer);
    }
}
