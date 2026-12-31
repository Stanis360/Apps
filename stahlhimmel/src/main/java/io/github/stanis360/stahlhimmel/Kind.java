package io.github.stanis360.stahlhimmel;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** Alle Maschinen: Fächer, Tanks, Strom und Stufen. Was sie herstellen, steht in den Rezepten. */
public enum Kind implements StringRepresentable {
    // Klein, ein Block
    CRUSHER(4, 4, 0, 0, Power.USES, Form.SMALL, 1),
    WASHER(4, 4, 1, 0, Power.USES, Form.SMALL, 1),
    FURNACE(4, 4, 0, 1, Power.USES, Form.SMALL, 1),
    CENTRIFUGE(4, 4, 0, 1, Power.USES, Form.SMALL, 2),
    MAGNET(4, 4, 0, 0, Power.USES, Form.SMALL, 2),
    ROLLER(4, 4, 0, 0, Power.USES, Form.SMALL, 2),
    WIRE_DRAWER(3, 1, 0, 0, Power.USES, Form.SMALL, 2),
    ASSEMBLER(6, 1, 1, 0, Power.USES, Form.SMALL, 2),
    ACID_BATH(4, 4, 1, 1, Power.USES, Form.SMALL, 3),
    ELECTROLYZER(4, 4, 1, 2, Power.USES, Form.SMALL, 3),
    // Anlagen in einem Rahmen, der wachsen kann
    GRAND_CRUSHER(6, 6, 0, 0, Power.USES, Form.PLANT, 3),
    ACID_PLANT(6, 6, 2, 2, Power.USES, Form.PLANT, 3),
    ELECTROLYSIS_HALL(6, 6, 2, 2, Power.USES, Form.PLANT, 3),
    ARC_FURNACE(6, 6, 0, 1, Power.USES, Form.PLANT, 4),
    PROCESSOR_FACTORY(9, 6, 0, 0, Power.USES, Form.PLANT, 4),
    CIRCUIT_FACTORY(9, 6, 2, 0, Power.USES, Form.PLANT, 4),
    PLATE_WORKS(6, 6, 0, 0, Power.USES, Form.PLANT, 4),
    WASHING_PLANT(6, 6, 1, 0, Power.USES, Form.PLANT, 3),
    SEPARATION_HALL(6, 6, 0, 0, Power.USES, Form.PLANT, 3),
    WIRE_WORKS(6, 6, 0, 0, Power.USES, Form.PLANT, 4),
    ASSEMBLY_HALL(9, 6, 1, 0, Power.USES, Form.PLANT, 4),
    // Rohstoffe
    DRILL(2, 4, 0, 0, Power.USES, Form.TALL, 1),
    SCRAPYARD(4, 4, 0, 0, Power.USES, Form.TALL, 1),
    BRINE_BASIN(1, 4, 1, 0, Power.USES, Form.TALL, 1),
    // Strom
    STEAM_TURBINE(1, 0, 1, 0, Power.MAKES, Form.TALL, 1),
    GAS_ENGINE(1, 0, 1, 0, Power.MAKES, Form.TALL, 1),
    HEAT_RECOVERY(0, 0, 0, 0, Power.MAKES, Form.TALL, 1),
    WELL(0, 0, 0, 1, Power.NONE, Form.SMALL, 1),
    CONTROL_ROOM(0, 0, 0, 0, Power.NONE, Form.SMALL, 1),
    /** Nach dem Ende: Strom ohne Brennstoff. */
    STAR_CORE(0, 0, 0, 0, Power.MAKES, Form.TALL, 5),
    WORLD_MACHINE(8, 9, 0, 0, Power.USES, Form.GIANT, 5);

    public enum Power { NONE, USES, MAKES }

    /** SMALL: ein Block. TALL: Sockel, das Gerät darüber wächst mit der Stufe. PLANT: steht in einem Rahmen. */
    public enum Form { SMALL, TALL, PLANT, GIANT }

    public static final int MAX_TIER = 5;
    /** Bis zu dieser Stufe läuft alles doppelt so schnell, damit der Anfang nicht zäh ist. */
    public static final int FAST_TIERS = 2;
    public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

    private static final int[] USES = {16, 64, 256, 1024, 4096};
    private static final int[] MAKES = {64, 320, 1600, 8000, 40_000};
    /** Wie viele Arbeitsgänge eine Anlage je Größe des Rahmens gleichzeitig macht. */
    private static final int[] PARALLEL = {8, 32, 128};
    /** Breite der Geräte auf einem Sockel, in Blöcken. */
    private static final float[] WIDTH = {1, 1.6f, 2.2f, 3, 4};

    public final int inputs;
    public final int outputs;
    public final int tanksIn;
    public final int tanksOut;
    public final Power power;
    public final Form form;
    public final int minTier;
    public final int maxTier;

    Kind(int inputs, int outputs, int tanksIn, int tanksOut, Power power, Form form, int minTier) {
        this.inputs = inputs;
        this.outputs = outputs;
        this.tanksIn = tanksIn;
        this.tanksOut = tanksOut;
        this.power = power;
        this.form = form;
        this.minTier = minTier;
        maxTier = power == Power.NONE ? minTier : MAX_TIER;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String getSerializedName() {
        return id();
    }

    public boolean isPlant() {
        return form == Form.PLANT;
    }

    /** Holt etwas aus Stein, Schrott oder Sole. Hier sucht man im Menü aus, was. */
    public boolean isSource() {
        return this == DRILL || this == SCRAPYARD || this == BRINE_BASIN;
    }

    /** Ob diese Maschine auch die Rezepte einer kleineren kann. */
    public boolean handles(Kind other) {
        return this == other || switch (this) {
            case GRAND_CRUSHER -> other == CRUSHER;
            case ACID_PLANT -> other == ACID_BATH;
            case ELECTROLYSIS_HALL -> other == ELECTROLYZER;
            case ARC_FURNACE -> other == FURNACE;
            case WASHING_PLANT -> other == WASHER;
            case SEPARATION_HALL -> other == CENTRIFUGE || other == MAGNET;
            case PLATE_WORKS -> other == ROLLER;
            case WIRE_WORKS -> other == WIRE_DRAWER;
            case ASSEMBLY_HALL -> other == ASSEMBLER;
            default -> false;
        };
    }

    /** So viele Eingabefächer hatte diese Maschine bis 0.2.2. Danach richtet sich, wo in alten Welten die Ausgabe anfängt. */
    public int oldInputs() {
        return switch (this) {
            case CRUSHER, WASHER, CENTRIFUGE, MAGNET, ROLLER, ACID_BATH, ELECTROLYZER -> 1;
            case FURNACE -> 3;
            default -> inputs;
        };
    }

    /** Erzverarbeitung in einer Reihe. Was hier nichts zu tun hat, darf ein Kabel daran vorbeischicken. */
    public boolean inOreLine() {
        return switch (this) {
            case CRUSHER, WASHER, FURNACE, CENTRIFUGE, MAGNET, ACID_BATH, ELECTROLYZER -> true;
            default -> false;
        };
    }

    /** Dauer eines Arbeitsgangs. Jede Stufe über der nötigen halbiert sie, und auf den ersten beiden Stufen geht alles doppelt so schnell. */
    public static double time(double base, int recipeTier, int tier) {
        return base / (1 << Math.max(0, tier - recipeTier)) / (tier <= FAST_TIERS ? 2 : 1);
    }

    public static int parallel(int ring) {
        return PARALLEL[Math.clamp(ring, 1, PARALLEL.length) - 1];
    }

    /** FE pro Tick. ring ist bei Anlagen die Größe des Rahmens, sonst 1. */
    public int perTick(int tier, int ring) {
        double base = (power == Power.MAKES ? MAKES : USES)[Math.clamp(tier, 1, MAX_TIER) - 1];
        if (isPlant()) {
            base *= parallel(ring) / 4.0;
        }
        if (this == STAR_CORE) {
            base *= 25;
        }
        return Math.max(1, (int) Math.round(base * Config.get(power == Power.MAKES ? Config.POWER : Config.USAGE)));
    }

    public int capacity(int tier) {
        return power == Power.NONE ? 0 : (int) Math.min(Integer.MAX_VALUE, (long) perTick(tier, 3) * 400);
    }

    public int tankSize() {
        return isPlant() ? 256_000 : 16_000;
    }

    public float width(int tier) {
        return form == Form.GIANT ? 22 : WIDTH[Math.clamp(tier, 1, MAX_TIER) - 1];
    }
}
