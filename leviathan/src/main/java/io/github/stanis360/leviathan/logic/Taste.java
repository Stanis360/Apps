package io.github.stanis360.leviathan.logic;

import java.util.Locale;

/** Geschmack eines Leviathans. Zusammen mit der Tiefe entscheidet er, wer anbeißt. */
public enum Taste {
    PLANT(0xFF8FD66B), MEAT(0xFFF08A6E), STONE(0xFF9CC7E8);

    public final int color;

    Taste(int color) {
        this.color = color;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
