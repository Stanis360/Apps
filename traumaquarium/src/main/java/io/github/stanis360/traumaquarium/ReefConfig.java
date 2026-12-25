package io.github.stanis360.traumaquarium;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class ReefConfig {
    public static final ModConfigSpec SERVER;
    public static final ModConfigSpec CLIENT;
    public static final ModConfigSpec.DoubleValue MACHINES;
    public static final ModConfigSpec.DoubleValue PLAYERS;
    public static final ModConfigSpec.DoubleValue BREEDING;
    public static final ModConfigSpec.DoubleValue CORALS;
    public static final ModConfigSpec.DoubleValue PEARLS;
    public static final ModConfigSpec.DoubleValue REACH;
    public static final ModConfigSpec.BooleanValue SHOW_FISH;
    public static final ModConfigSpec.IntValue FISH_DISTANCE;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        MACHINES = b.comment("Multiplikator auf Boni für Anlagen: Rohstoffe, Strom, Mob-Beute, Weltenbaum, Stadt, Verbrauch (1 = normal)")
                .defineInRange("machines", 1.0, 0, 100);
        PLAYERS = b.comment("Multiplikator auf alle anderen Boni (1 = normal)").defineInRange("players", 1.0, 0, 100);
        BREEDING = b.comment("Wie schnell Fische brüten (1 = normal)").defineInRange("breeding", 1.0, 0.01, 1000);
        CORALS = b.comment("Wie schnell Korallen wachsen (1 = normal)").defineInRange("corals", 1.0, 0, 1000);
        PEARLS = b.comment("Multiplikator auf Traumperlen von Korallen").defineInRange("pearls", 1.0, 0, 100);
        REACH = b.comment("Multiplikator auf die Reichweite des Riffs").defineInRange("reach", 1.0, 0.1, 10);
        SERVER = b.build();
        ModConfigSpec.Builder c = new ModConfigSpec.Builder();
        SHOW_FISH = c.comment("Fische und Korallen zeichnen. Ausschalten hilft auf schwachen Rechnern.").define("show_fish", true);
        FISH_DISTANCE = c.comment("Bis zu dieser Entfernung in Blöcken sind Fische zu sehen").defineInRange("fish_distance", 64, 8, 256);
        CLIENT = c.build();
    }

    private ReefConfig() {}
}
