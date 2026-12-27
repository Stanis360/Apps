package io.github.stanis360.leviathan.body;

import io.github.stanis360.leviathan.logic.Taste;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Alle Leviathane. Zone und Geschmack ergeben zusammen genau eine Art. Die Farben sind Namen der eigenen Hautblöcke.
 * {@code length} und {@code radius} zählen in Würfeln, {@code scale} ist die Kantenlänge eines Würfels in Blöcken.
 */
public enum Species {
    MOSSBACK(1, Taste.PLANT, Form.TURTLE, 16, 6.5, 0.20, "moss", "forest", "sand", "green", "amber", Ground.MOSS, 0x8FCB62),
    FROSTRAY(1, Taste.MEAT, Form.RAY, 28, 5.5, 0.20, "ice", "azure", "pearl", "cyan", "cyan", Ground.ICE, 0x8FD8F5),
    PEBBLEFIN(1, Taste.STONE, Form.FISH, 24, 5.0, 0.20, "slate", "ash", "bone", "cyan", "amber", Ground.STONE, 0xA9B8C4),

    COPPERHUMP(2, Taste.PLANT, Form.WHALE, 36, 6.0, 0.23, "copper", "verdigris", "sand", "cyan", "amber", Ground.STONE, 0xE0905A),
    EMBEREEL(2, Taste.MEAT, Form.SERPENT, 58, 3.2, 0.21, "ember", "coal", "sand", "amber", "amber", Ground.NETHER, 0xFF8A3C),
    REDBELL(2, Taste.STONE, Form.JELLY, 16, 7.5, 0.24, "crimson", "wine", "rose", "red", "red", Ground.STONE, 0xF05A5A),

    CRYSTALWHALE(3, Taste.PLANT, Form.WHALE, 48, 8.0, 0.30, "azure", "navy", "pearl", "cyan", "amber", Ground.CRYSTAL, 0x5AA8F0),
    OBSIDIBACK(3, Taste.MEAT, Form.TURTLE, 26, 10.5, 0.30, "coal", "wine", "ash", "violet", "red", Ground.DEEP, 0x9A6BD0),
    SKYBELL(3, Taste.STONE, Form.JELLY, 20, 9.5, 0.33, "sky", "azure", "pearl", "white", "cyan", Ground.SKY, 0xA8E4F0),

    ENDNAUTILUS(4, Taste.PLANT, Form.NAUTILUS, 26, 11.5, 0.38, "endshell", "violet", "pearl", "violet", "violet", Ground.END, 0xE8E2A0),
    LANTERNMAW(4, Taste.MEAT, Form.ANGLER, 36, 10.5, 0.34, "teal", "navy", "ash", "green", "white", Ground.DEEP, 0x4FC9B0),
    SILVERMANTA(4, Taste.STONE, Form.RAY, 40, 7.5, 0.36, "pearl", "slate", "bone", "cyan", "cyan", Ground.DEEP, 0xD5DEEA),

    WRECKWHALE(5, Taste.PLANT, Form.WHALE, 58, 10.0, 0.42, "wine", "coal", "ash", "amber", "red", Ground.NETHER, 0xC06A5A),
    SCULKDRAKE(5, Taste.MEAT, Form.SERPENT, 98, 5.0, 0.36, "sculk", "coal", "teal", "cyan", "cyan", Ground.SCULK, 0x2FB8C0),
    ABYSSBELL(5, Taste.STONE, Form.JELLY, 26, 12.5, 0.44, "navy", "coal", "violet", "violet", "violet", Ground.DEEP, 0x6A7BE0),

    STARWHALE(6, Taste.PLANT, Form.WHALE, 68, 11.5, 0.50, "midnight", "violet", "pearl", "white", "white", Ground.GARDEN, 0x9C8CF5),
    GOLDMAW(6, Taste.MEAT, Form.ANGLER, 46, 13.5, 0.44, "gold", "copper", "bone", "amber", "red", Ground.STONE, 0xFFCF52),
    SUNMANTA(6, Taste.STONE, Form.RAY, 54, 9.5, 0.50, "gold", "ember", "bone", "amber", "white", Ground.CRYSTAL, 0xFFB84A),

    WORLDTURTLE(7, Taste.PLANT, Form.TURTLE, 48, 20.0, 0.60, "forest", "verdigris", "sand", "green", "amber", Ground.GARDEN, 0x63D08C),
    ELDERDRAKE(7, Taste.MEAT, Form.SERPENT, 116, 6.2, 0.52, "midnight", "gold", "gold", "white", "amber", Ground.CRYSTAL, 0xC9A7FF),
    ELDERNAUTILUS(7, Taste.STONE, Form.NAUTILUS, 40, 17.0, 0.58, "pearl", "midnight", "rose", "white", "white", Ground.CRYSTAL, 0xF5C8E8);

    /** Was auf dem Rücken liegt, wo gerade kein Erz sitzt. */
    public enum Ground { STONE, MOSS, ICE, NETHER, CRYSTAL, DEEP, SKY, END, SCULK, GARDEN }

    public static final int ZONES = 7;

    public final int zone;
    public final Taste taste;
    public final Form form;
    public final int length;
    public final double radius;
    public final double scale;
    public final String skin;
    public final String dark;
    public final String belly;
    public final String glow;
    public final String eye;
    public final Ground ground;
    public final int color;
    private volatile Body body;

    Species(int zone, Taste taste, Form form, int length, double radius, double scale, String skin, String dark, String belly,
            String glow, String eye, Ground ground, int color) {
        this.zone = zone;
        this.taste = taste;
        this.form = form;
        this.length = length;
        this.radius = radius;
        this.scale = scale;
        this.skin = skin;
        this.dark = dark;
        this.belly = belly;
        this.glow = glow;
        this.eye = eye;
        this.ground = ground;
        this.color = color;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Body body() {
        Body built = body;
        if (built == null) {
            built = new BodyBuilder(this).build();
            body = built;
        }
        return built;
    }

    public static Species byId(int ordinal) {
        return values()[Math.clamp(ordinal, 0, values().length - 1)];
    }

    public static Species of(int zone, Taste taste) {
        for (Species species : values()) {
            if (species.zone == zone && species.taste == taste) {
                return species;
            }
        }
        throw new IllegalArgumentException("Keine Art in Zone " + zone);
    }

    public static List<Species> inMask(int mask) {
        List<Species> found = new ArrayList<>();
        for (Species species : values()) {
            if ((mask >> species.ordinal() & 1) != 0) {
                found.add(species);
            }
        }
        return found;
    }

    public int bit() {
        return 1 << ordinal();
    }
}
