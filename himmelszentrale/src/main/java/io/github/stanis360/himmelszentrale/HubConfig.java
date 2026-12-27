package io.github.stanis360.himmelszentrale;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class HubConfig {
    public static final ModConfigSpec SERVER;
    public static final ModConfigSpec CLIENT;
    public static final ModConfigSpec.IntValue LOW_MINUTES;
    public static final ModConfigSpec.BooleanValue ALERTS;
    public static final ModConfigSpec.DoubleValue ALERT_VOLUME;
    public static final ModConfigSpec.IntValue PAGE_SECONDS;
    public static final ModConfigSpec.IntValue VIEW_DISTANCE;
    public static final ModConfigSpec.BooleanValue ISLAND_MAP;

    static {
        ModConfigSpec.Builder server = new ModConfigSpec.Builder();
        LOW_MINUTES = server.comment("Ab wie vielen Minuten Restzeit ein Vorrat als knapp gilt")
                .defineInRange("low_minutes", 5, 0, 600);
        SERVER = server.build();

        ModConfigSpec.Builder client = new ModConfigSpec.Builder();
        ALERTS = client.comment("Meldung oben rechts, wenn eine Anlage stehen bleibt. Dafür muss ein Tablet im Inventar sein.")
                .define("alerts", true);
        ALERT_VOLUME = client.comment("Lautstärke der Meldung, 0 ist stumm").defineInRange("alert_volume", 0.6, 0, 1);
        PAGE_SECONDS = client.comment("So lange zeigt ein Bildschirm eine Seite, wenn nicht alles auf einmal passt")
                .defineInRange("page_seconds", 8, 2, 120);
        VIEW_DISTANCE = client.comment("Bis zu dieser Entfernung in Blöcken zeigen Bildschirme etwas an")
                .defineInRange("view_distance", 64, 8, 128);
        ISLAND_MAP = client.comment("Große Bildschirme zeigen die Insel von oben. Ausgeschaltet zeigen sie nur Kacheln.").define("island_map", true);
        CLIENT = client.build();
    }

    private HubConfig() {}
}
