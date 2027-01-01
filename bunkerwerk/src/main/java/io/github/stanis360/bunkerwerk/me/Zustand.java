package io.github.stanis360.bunkerwerk.me;

import net.minecraft.network.chat.Component;

/** Was ein Gerät gerade tut. Texte: {@code zustand.bunkerwerk.<name>}. */
public enum Zustand {
    LAEUFT(0x4FE04A), BEREIT(0x8FA3B5), KEIN_STROM(0xE2382C), VOLL(0xF0B818), FEHLT(0xF0B818), AUS(0x5A6068);

    public final int farbe;

    Zustand(int farbe) {
        this.farbe = farbe;
    }

    public Component text() {
        return Component.translatable("zustand.bunkerwerk." + name().toLowerCase(java.util.Locale.ROOT));
    }

    /** Damit sollte sich der Spieler befassen. */
    public boolean stoerung() {
        return this == KEIN_STROM || this == VOLL || this == FEHLT;
    }
}
