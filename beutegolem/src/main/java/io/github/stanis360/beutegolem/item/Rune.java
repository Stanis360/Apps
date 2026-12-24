package io.github.stanis360.beutegolem.item;

import java.util.Locale;

public enum Rune {
    HASTE, HOARD, LUCK, WRATH, BULWARK, LEECH, WARD;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
