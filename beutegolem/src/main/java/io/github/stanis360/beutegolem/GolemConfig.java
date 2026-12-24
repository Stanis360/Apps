package io.github.stanis360.beutegolem;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class GolemConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue LOOT;
    public static final ModConfigSpec.DoubleValue FINDS;
    public static final ModConfigSpec.DoubleValue EXPERIENCE;
    public static final ModConfigSpec.DoubleValue DANGER;
    public static final ModConfigSpec.DoubleValue WEAR;
    public static final ModConfigSpec.DoubleValue FALL_LOSS;
    public static final ModConfigSpec.BooleanValue ANNOUNCE;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        LOOT = b.comment("Faktor auf die Beute der Mobs").defineInRange("loot", 1.0, 0, 1000);
        FINDS = b.comment("Faktor auf die Chance seltener Funde").defineInRange("finds", 1.0, 0, 1000);
        EXPERIENCE = b.comment("Faktor auf die Erfahrung des Golems").defineInRange("experience", 1.0, 0, 1000);
        DANGER = b.comment("Faktor auf den Schaden, den der Golem einsteckt").defineInRange("danger", 1.0, 0, 1000);
        WEAR = b.comment("Wie stark sich die Ausrüstung abnutzt. 1.0 ist wie beim Spieler, 0 schaltet Abnutzung aus.")
                .defineInRange("wear", 0.5, 0, 1);
        FALL_LOSS = b.comment("Anteil der Beute dieser Reise, der verloren geht, wenn der Golem fällt").defineInRange("fall_loss", 0.5, 0, 1);
        ANNOUNCE = b.comment("Seltene Funde im Chat melden").define("announce", true);
        SPEC = b.build();
    }

    private GolemConfig() {}
}
