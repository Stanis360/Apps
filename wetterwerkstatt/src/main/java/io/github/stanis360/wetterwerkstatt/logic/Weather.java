package io.github.stanis360.wetterwerkstatt.logic;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Alle Wettersorten. Sechs Grundsorten liegen im Kreis, je zwei Nachbarn ergeben eine Mischung, je zwei Mischungen ein
 * Meisterwetter. Eine Mischung kann alles, was ihre Teile können, und dazu etwas Eigenes.
 */
public enum Weather {
    SUN(0xFFD45A, 0x6FB7F2),
    RAIN(0x5AA0F0, 0x35507E),
    WIND(0xC9F2E6, 0x5FA8A8),
    SNOW(0xF2FAFF, 0x8FB4DC),
    FOG(0xC4C9D6, 0x7C8397),
    THUNDER(0xFFE868, 0x3B3760),

    RAINBOW(SUN, RAIN, 0xFF8FC0, 0x7CC7FF),
    MONSOON(RAIN, WIND, 0x4FD6B0, 0x1F5E70),
    BLIZZARD(WIND, SNOW, 0xBFE6FF, 0x4A78B8),
    AURORA(SNOW, FOG, 0x6CFFB4, 0x2A2C6E),
    GHOST(FOG, THUNDER, 0xB48CFF, 0x2C2147),
    EMBER(THUNDER, SUN, 0xFF8A3C, 0x7A2A22),

    GOLD(RAINBOW, MONSOON, 0xFFE27A, 0xB07A22),
    METEOR(BLIZZARD, AURORA, 0xFFB38A, 0x1C2350),
    SOLAR(GHOST, EMBER, 0xFF6A8E, 0x4A1440);

    public static final List<Weather> ALL = List.of(values());
    public static final List<Weather> BASICS = ALL.subList(0, 6);

    private final Weather first;
    private final Weather second;
    private final int color;
    private final int dark;
    /** Ein Bit für jede enthaltene Sorte. */
    private final int contents;

    Weather(int color, int dark) {
        this(null, null, color, dark);
    }

    Weather(Weather first, Weather second, int color, int dark) {
        this.first = first;
        this.second = second;
        this.color = color;
        this.dark = dark;
        contents = 1 << ordinal() | (first == null ? 0 : first.contents | second.contents);
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** 1 Grundsorte, 2 Mischung, 3 Meisterwetter. */
    public int tier() {
        return first == null ? 1 : first.first == null ? 2 : 3;
    }

    /** Die beiden Zutaten, bei Grundsorten {@code null}. */
    public Weather first() {
        return first;
    }

    public Weather second() {
        return second;
    }

    public int color() {
        return color;
    }

    public int dark() {
        return dark;
    }

    /** Steckt die Sorte in diesem Wetter? Gilt auch für das Wetter selbst. */
    public boolean contains(Weather other) {
        return (contents & 1 << other.ordinal()) != 0;
    }

    public List<Weather> basics() {
        return BASICS.stream().filter(this::contains).toList();
    }

    /** Was aus zwei Sorten wird, oder {@code null}, wenn sie sich nicht vertragen. */
    public static Weather mix(Weather a, Weather b) {
        return Arrays.stream(values()).filter(w -> w.first == a && w.second == b || w.first == b && w.second == a).findFirst().orElse(null);
    }

    public static Weather byId(String id) {
        return ALL.stream().filter(w -> w.id().equals(id)).findFirst().orElse(null);
    }
}
