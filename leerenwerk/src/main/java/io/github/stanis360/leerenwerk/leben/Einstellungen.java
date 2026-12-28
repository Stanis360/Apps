package io.github.stanis360.leerenwerk.leben;

import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Eigene Einstellungen im Client, Datei config/leerenwerk-client.toml. */
public final class Einstellungen {
    public enum Partikel {
        AUS(0), WENIG(0.4f), VIEL(1);

        public final float anteil;

        Partikel(float anteil) {
            this.anteil = anteil;
        }

        public Component text() {
            return Component.translatable("leerenwerk.partikel." + name().toLowerCase(java.util.Locale.ROOT));
        }
    }

    public static final ModConfigSpec PLAN;
    public static final ModConfigSpec.DoubleValue LAUTSTAERKE;
    public static final ModConfigSpec.BooleanValue FERTIGTON;
    public static final ModConfigSpec.EnumValue<Partikel> PARTIKEL;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        LAUTSTAERKE = b.comment("Lautstärke der Maschinen, 0 ist stumm", "Volume of the machines, 0 is silent").defineInRange("lautstaerke", 0.6, 0, 1);
        FERTIGTON = b.comment("Kurzer Ton, wenn eine Maschine nichts mehr zu tun hat", "Short sound when a machine has nothing left to do").define("fertigton", true);
        PARTIKEL = b.comment("Partikel an laufenden Maschinen", "Particles on running machines").defineEnum("partikel", Partikel.VIEL);
        PLAN = b.build();
    }

    private Einstellungen() {}

    public static float lautstaerke() {
        return PLAN.isLoaded() ? LAUTSTAERKE.get().floatValue() : 0;
    }

    public static float partikel() {
        return PLAN.isLoaded() ? PARTIKEL.get().anteil : 0;
    }
}
