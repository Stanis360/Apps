package io.github.stanis360.bunkerwerk.leitung;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Wie ein Ende der Leitung arbeitet. Hinein und heraus sind vom angeschlossenen Block aus gesehen. */
public enum Modus {
    AUTO(0xD5DCE4), HINEIN(0x3FA4FF), HERAUS(0xFF9A2E), ZU(0xE2382C);

    public final int farbe;

    Modus(int farbe) {
        this.farbe = farbe;
    }

    Modus weiter() {
        return values()[(ordinal() + 1) % values().length];
    }

    Component text() {
        return Component.translatable("text.bunkerwerk.leitung." + name().toLowerCase(Locale.ROOT)).withColor(farbe);
    }
}
