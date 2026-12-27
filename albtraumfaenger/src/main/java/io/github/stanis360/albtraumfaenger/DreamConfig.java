package io.github.stanis360.albtraumfaenger;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class DreamConfig {
    public static final ModConfigSpec.BooleanValue FIGHTS;
    public static final ModConfigSpec.BooleanValue NAPS;
    public static final ModConfigSpec.DoubleValue SHARDS;
    public static final ModConfigSpec.DoubleValue WATCH_SPEED;
    public static final ModConfigSpec.IntValue ANIMAL_LIMIT;
    public static final ModConfigSpec.BooleanValue VOID_RESCUE;
    public static final ModConfigSpec SERVER;

    public static final ModConfigSpec.BooleanValue DREAM_SKY;
    public static final ModConfigSpec CLIENT;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        FIGHTS = b.comment("Muss man Albträume besiegen? Aus: Sie sind beim Wecken sofort erschöpft.").define("fights", true);
        NAPS = b.comment("Darf man neben einem Traumfänger mit einer Angst im Netz auch tagsüber schlafen?").define("naps", true);
        SHARDS = b.comment("Multiplikator auf Traumsplitter (1 = normal)").defineInRange("shards", 1.0, 0, 100);
        WATCH_SPEED = b.comment("Wie schnell die Nachtwache träumt (1 = alle zwei Minuten)").defineInRange("watch_speed", 1.0, 0, 100);
        ANIMAL_LIMIT = b.comment("Der Hirte vermehrt Tiere nur, solange weniger als so viele derselben Art in der Nähe sind").defineInRange("animal_limit", 24, 2, 500);
        VOID_RESCUE = b.comment("Holt die Gabe Schwindelfrei Spieler aus dem Nichts zurück?").define("void_rescue", true);
        SERVER = b.build();

        ModConfigSpec.Builder c = new ModConfigSpec.Builder();
        DREAM_SKY = c.comment("Den Himmel während eines Kampfes in Traumfarben tauchen").define("dream_sky", true);
        CLIENT = c.build();
    }

    private DreamConfig() {}
}
