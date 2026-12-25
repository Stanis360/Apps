package io.github.stanis360.traumaquarium.logic;

import java.util.Locale;
import org.jetbrains.annotations.Nullable;

/** Alle Arten. Jede Art hat genau eine Wirkung, deshalb steht die Art auch für ihren Bonus. */
public enum Species {
    AEHRLING(1, Coral.YELLOW, 6, 0.20),
    KIESELBEISSER(1, Coral.BLUE, 6, 0.10),
    LATERNENFISCH(1, Coral.RED, 5, 0.10),
    FEDERFLOSSER(1, Coral.PINK, 5, 0.04),
    WUNSCHKARPFEN(1, Coral.PURPLE, 5, 0.10),

    LAPISBARSCH(2, Coral.BLUE, 4, 0.15, KIESELBEISSER, WUNSCHKARPFEN),
    GREIFKRAKE(2, Coral.PURPLE, 3, 0.40, KIESELBEISSER, FEDERFLOSSER),
    HERZQUALLE(2, Coral.PINK, 4, 1, FEDERFLOSSER, LATERNENFISCH),
    HONIGKARPFEN(2, Coral.YELLOW, 4, 1, AEHRLING, WUNSCHKARPFEN),

    ERZWELS(3, Coral.BLUE, 2, 0.03, GREIFKRAKE, KIESELBEISSER),
    ZITTERROCHEN(3, Coral.YELLOW, 2, 0.03, HERZQUALLE, LAPISBARSCH),
    SCHATTENAAL(3, Coral.PURPLE, 2, 0.04, HERZQUALLE, LATERNENFISCH),
    FRUCHTSEGLER(3, Coral.RED, 3, 0.04, HONIGKARPFEN, AEHRLING),

    UHRWERKSKRABBE(4, Coral.RED, 2, 0.05, ERZWELS, GREIFKRAKE),
    SPARSEEPFERD(4, Coral.PINK, 3, 0.05, FRUCHTSEGLER, HONIGKARPFEN),
    GLUECKSKROETE(4, Coral.YELLOW, 1, 0.05, SCHATTENAAL, LAPISBARSCH),

    HIMMELSMANTA(5, Coral.BLUE, 1, 0.10, ZITTERROCHEN, SPARSEEPFERD),
    STERNENWAL(5, Coral.PURPLE, 1, 0.03, UHRWERKSKRABBE, GLUECKSKROETE);

    /** So viel Platz braucht eine Art je Stufe. */
    private static final int[] SPACE = {1, 2, 3, 4, 6};

    public final int tier;
    public final Coral coral;
    /** So viele Tiere schwimmen für diese Art im Becken. */
    public final int school;
    /** Wirkung je Güte: ein Anteil, bei Greifkrake Blöcke, bei Herzqualle Lebenspunkte. */
    public final double perQuality;
    @Nullable
    public final Species mother;
    @Nullable
    public final Species father;

    Species(int tier, Coral coral, int school, double perQuality) {
        this(tier, coral, school, perQuality, null, null);
    }

    Species(int tier, Coral coral, int school, double perQuality, @Nullable Species mother, @Nullable Species father) {
        this.tier = tier;
        this.coral = coral;
        this.school = school;
        this.perQuality = perQuality;
        this.mother = mother;
        this.father = father;
    }

    public int space() {
        return SPACE[tier - 1];
    }

    public int bit() {
        return 1 << ordinal();
    }

    /** Wirkt auf Maschinen, nicht auf Spieler oder die Natur. */
    public boolean forMachines() {
        return switch (this) {
            case ERZWELS, ZITTERROCHEN, SCHATTENAAL, FRUCHTSEGLER, UHRWERKSKRABBE, SPARSEEPFERD -> true;
            default -> false;
        };
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Nullable
    public static Species child(Species a, Species b) {
        for (Species s : values()) {
            if (s.mother == a && s.father == b || s.mother == b && s.father == a) {
                return s;
            }
        }
        return null;
    }
}
