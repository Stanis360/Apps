package io.github.stanis360.lebendeswerkzeug;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class ToolConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue HATCH_SECONDS;
    public static final ModConfigSpec.DoubleValue LEARNING;
    public static final ModConfigSpec.DoubleValue HUNGER;
    public static final ModConfigSpec.DoubleValue OFFSHOOTS;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        HATCH_SECONDS = b.comment("So viele Sekunden muss das Ei warm liegen").defineInRange("hatch_seconds", 90, 1, 100000);
        LEARNING = b.comment("Faktor auf alles, was das Werkzeug beim Benutzen lernt").defineInRange("learning", 1.0, 0, 1000);
        HUNGER = b.comment("Faktor auf den Hunger, 0 schaltet ihn aus").defineInRange("hunger", 1.0, 0, 1000);
        OFFSHOOTS = b.comment("Faktor darauf, wie schnell neue Ableger wachsen").defineInRange("offshoots", 1.0, 0, 1000);
        SPEC = b.build();
    }

    private ToolConfig() {}

    /** Rundet zufällig, damit auch Faktoren wie 0,3 im Schnitt stimmen. */
    public static int scaled(double amount) {
        int whole = (int) amount;
        return whole + (Math.random() < amount - whole ? 1 : 0);
    }
}
