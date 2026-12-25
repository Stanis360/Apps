package io.github.stanis360.wetterwerkstatt;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class WeatherConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue DURATION;
    public static final ModConfigSpec.DoubleValue CATCHING;
    public static final ModConfigSpec.DoubleValue MACHINES;
    public static final ModConfigSpec.DoubleValue POWER_PLANTS;
    public static final ModConfigSpec.IntValue MACHINE_LIMIT;
    public static final ModConfigSpec.DoubleValue GROWTH;
    public static final ModConfigSpec.DoubleValue METEORS;
    public static final ModConfigSpec.DoubleValue CHARGE;
    public static final ModConfigSpec.DoubleValue EXPERIENCE;
    public static final ModConfigSpec.BooleanValue LIGHTNING;

    public static final ModConfigSpec CLIENT_SPEC;
    public static final ModConfigSpec.BooleanValue HUD;
    public static final ModConfigSpec.IntValue HUD_X;
    public static final ModConfigSpec.IntValue HUD_Y;
    public static final ModConfigSpec.BooleanValue FOG;
    public static final ModConfigSpec.IntValue CLOUD_HEIGHT;
    public static final ModConfigSpec.DoubleValue PRECIPITATION;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        DURATION = b.comment("Faktor auf die Dauer jedes Wetters").defineInRange("duration", 1.0, 0.05, 100);
        CATCHING = b.comment("Faktor auf das Tempo der Wetterfänger").defineInRange("catching", 1.0, 0, 1000);
        MACHINES = b.comment("Faktor auf den Schub für Anlagen, die ein Wetter mögen (Tags wetterwerkstatt:likes/<wetter>)")
                .defineInRange("machines", 1.0, 0, 20);
        POWER_PLANTS = b.comment("Zusätzlicher Faktor für Kraftwerke (Tag wetterwerkstatt:power_plants)").defineInRange("power_plants", 0.5, 0, 20);
        MACHINE_LIMIT = b.comment("So viele Anlagen kann ein Wetter höchstens gleichzeitig antreiben").defineInRange("machine_limit", 256, 0, 10000);
        GROWTH = b.comment("Faktor auf den Wuchs im Regen").defineInRange("growth", 1.0, 0, 100);
        METEORS = b.comment("Faktor auf die Zahl der Sternschnuppen").defineInRange("meteors", 1.0, 0.01, 100);
        CHARGE = b.comment("Faktor auf den Strom, den Gewitter in Akkus laden").defineInRange("charge", 1.0, 0, 1000);
        EXPERIENCE = b.comment("Faktor auf die Erfahrung unter dem Polarlicht").defineInRange("experience", 1.0, 0, 100);
        LIGHTNING = b.comment("Sichtbare Blitze mit Donner. Sie zünden nie etwas an.").define("lightning", true);
        SPEC = b.build();

        b = new ModConfigSpec.Builder();
        HUD = b.comment("Kleine Anzeige, welches Wetter gerade über dir ist und wie lange noch").define("hud", true);
        HUD_X = b.comment("Abstand der Anzeige vom linken Rand").defineInRange("hud_x", 6, 0, 2000);
        HUD_Y = b.comment("Abstand der Anzeige vom oberen Rand").defineInRange("hud_y", 6, 0, 2000);
        FOG = b.comment("Farbige Luft und Nebel unter freigelassenem Wetter").define("fog", true);
        CLOUD_HEIGHT = b.comment("So viele Blöcke über der Mitte hängen die Wolken").defineInRange("cloud_height", 26, 8, 120);
        PRECIPITATION = b.comment("Dichte von Regen, Schnee und Funken").defineInRange("precipitation", 1.0, 0, 2);
        CLIENT_SPEC = b.build();
    }

    private WeatherConfig() {}
}
