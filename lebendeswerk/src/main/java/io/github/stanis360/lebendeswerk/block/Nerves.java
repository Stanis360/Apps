package io.github.stanis360.lebendeswerk.block;

import io.github.stanis360.lebendeswerk.logic.Growth;
import java.util.List;
import java.util.function.Function;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Verbindet das Rechenzentrum mit dem ME-Netz. Ohne AE2 gibt es keine. */
public interface Nerves {
    /** Von {@code Lebendeswerk} gesetzt, wenn AE2 da ist. */
    final class Source {
        @Nullable
        public static Function<NestBlockEntity, Nerves> create;

        private Source() {}
    }

    void tick();

    /** Neben einer Wand hat sich etwas geändert. */
    void touch();

    void close();

    /** Öffnet das Lager des Netzes. */
    boolean open(Player player);

    /** Die {@code most} häufigsten Dinge im Lager, das Häufigste zuerst. */
    List<Good> goods(int most);

    /** Lässt das Haus einmal vom Überfluss abbeißen. Wahr, wenn es etwas gefressen hat. */
    boolean feast(Growth growth);

    /** Legt etwas ins Lager und gibt zurück, wie viel hineinging. */
    int put(ItemStack stack, Player player);

    /** Holt höchstens {@code count} Stück aus dem Lager. */
    int take(ItemStack item, int count, Player player);

    /** Ob ein ME-Netz mit Strom angeschlossen ist. */
    boolean linked();
}
