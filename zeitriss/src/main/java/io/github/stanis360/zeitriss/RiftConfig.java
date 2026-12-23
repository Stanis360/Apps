package io.github.stanis360.zeitriss;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class RiftConfig {
    public static final ModConfigSpec.DoubleValue YIELD;
    public static final ModConfigSpec.DoubleValue DANGER;
    public static final ModConfigSpec.DoubleValue ENERGY;
    public static final ModConfigSpec.DoubleValue LOOP_YIELD;
    public static final ModConfigSpec.DoubleValue COLLAPSE_KEEP;
    public static final ModConfigSpec.IntValue REST_SECONDS;
    public static final ModConfigSpec.BooleanValue ECHOES;
    public static final ModConfigSpec SERVER;

    public static final ModConfigSpec.BooleanValue SHOW_PAST;
    public static final ModConfigSpec.BooleanValue SHOW_HUD;
    public static final ModConfigSpec.DoubleValue VOLUME;
    public static final ModConfigSpec CLIENT;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        YIELD = b.comment("Multiplikator auf die Ausbeute (1 = normal)").defineInRange("yield", 1.0, 0, 1000);
        DANGER = b.comment("Wie schnell Risse instabil werden (1 = normal, 0 = nie)").defineInRange("danger", 1.0, 0, 100);
        ENERGY = b.comment("Multiplikator auf den Stromverbrauch (0 = kostenlos)").defineInRange("energy", 1.0, 0, 100);
        LOOP_YIELD = b.comment("Multiplikator auf die Ausbeute von Zeitschleifen").defineInRange("loop_yield", 1.0, 0, 100);
        COLLAPSE_KEEP = b.comment("Zusätzlicher Anteil der Ernte, der einen Zusammenbruch übersteht (1 = nichts geht verloren)")
                .defineInRange("collapse_keep", 0.0, 0, 1);
        REST_SECONDS = b.comment("So lange ruht ein Riss nach einem Zusammenbruch").defineInRange("rest_seconds", 45, 0, 3600);
        ECHOES = b.comment("Kommen bei hoher Instabilität Echos (schwache Monster) aus dem Riss?").define("echoes", true);
        SERVER = b.build();

        ModConfigSpec.Builder c = new ModConfigSpec.Builder();
        SHOW_PAST = c.comment("Die Landschaft im Riss zeichnen. Ausschalten hilft auf schwachen Rechnern.").define("show_past", true);
        SHOW_HUD = c.comment("Tiefe und Instabilität anzeigen, wenn du vor einem offenen Riss stehst").define("show_hud", true);
        VOLUME = c.comment("Lautstärke von Rauschen und Ticken (0 = aus)").defineInRange("volume", 0.6, 0, 1);
        CLIENT = c.build();
    }

    private RiftConfig() {}
}
