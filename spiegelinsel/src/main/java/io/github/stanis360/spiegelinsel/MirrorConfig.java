package io.github.stanis360.spiegelinsel;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class MirrorConfig {
    public static final ModConfigSpec.DoubleValue SPEED;
    public static final ModConfigSpec.DoubleValue ENERGY;
    public static final ModConfigSpec.DoubleValue SHIMMER;
    public static final ModConfigSpec.BooleanValue CATCH_PLAYERS;
    public static final ModConfigSpec.BooleanValue CATCH_ITEMS;
    public static final ModConfigSpec SERVER;

    public static final ModConfigSpec.BooleanValue SHOW_MIRROR;
    public static final ModConfigSpec.BooleanValue SHOW_REFLECTIONS;
    public static final ModConfigSpec.IntValue MAX_RADIUS;
    public static final ModConfigSpec CLIENT;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        SPEED = b.comment("Multiplikator auf das Tempo aller Umkehrungen (1 = normal)").defineInRange("speed", 1.0, 0, 1000);
        ENERGY = b.comment("Multiplikator auf den Stromverbrauch (0 = kostenlos)").defineInRange("energy", 1.0, 0, 100);
        SHIMMER = b.comment("Multiplikator auf den Schimmer, der entsteht (1 = normal)").defineInRange("shimmer", 1.0, 0, 1000);
        CATCH_PLAYERS = b.comment("Wirft der Spiegel Spieler zurück, die ins Nichts fallen?").define("catch_players", true);
        CATCH_ITEMS = b.comment("Fängt der Spiegel Gegenstände auf, die ins Nichts fallen?").define("catch_items", true);
        SERVER = b.build();

        ModConfigSpec.Builder c = new ModConfigSpec.Builder();
        SHOW_MIRROR = c.comment("Die gespiegelte Insel zeichnen. Ausschalten hilft auf schwachen Rechnern.").define("show_mirror", true);
        SHOW_REFLECTIONS = c.comment("Auch Spieler und Tiere spiegeln").define("show_reflections", true);
        MAX_RADIUS = c.comment("Höchstens so viele Blöcke um den Kern herum zeichnen").defineInRange("max_radius", 48, 8, 48);
        CLIENT = c.build();
    }

    private MirrorConfig() {}
}
