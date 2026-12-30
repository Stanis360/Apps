package io.github.stanis360.stadtimglas.block;

import java.util.Map;
import java.util.function.Function;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Das ME-Netz, an dem eine Stadt per Kabel hängt. Hier steht nichts von AE2, damit die Mod auch ohne läuft. */
public interface CityNetwork {
    enum Status { NONE, NO_POWER, NO_CPU, READY }

    /** Bleibt leer, wenn AE2 nicht da ist. */
    final class Source {
        @Nullable
        public static Function<CityBlockEntity, CityNetwork> create;

        private Source() {}
    }

    void tick();

    /** An der Kuppel hat sich etwas geändert, also bald nach Kabeln sehen. */
    void touch();

    void close();

    Status status();

    default boolean linked() {
        return status().ordinal() >= Status.NO_CPU.ordinal();
    }

    /** Gewöhnliche Ware ohne Besonderheiten, die in den anderen Lagern liegt. Was Städte dem Netz anbieten, zählt nicht. */
    Map<Item, Long> goods();

    /** Wie viel davon im Netz liegt, ohne den Teil aus dem eigenen Lager. */
    long count(ItemStack kind);

    /** Holt etwas aus den anderen Lagern. Gibt zurück, wie viel es wurde. */
    int fetch(ItemStack kind, int amount);

    /** Legt etwas ins Netz. Gibt zurück, wie viel hineinging. */
    int put(ItemStack stack);
}
