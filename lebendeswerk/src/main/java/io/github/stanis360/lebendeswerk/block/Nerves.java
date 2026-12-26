package io.github.stanis360.lebendeswerk.block;

import java.util.function.Function;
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

    /** Ob ein ME-Netz mit Strom angeschlossen ist. */
    boolean linked();
}
