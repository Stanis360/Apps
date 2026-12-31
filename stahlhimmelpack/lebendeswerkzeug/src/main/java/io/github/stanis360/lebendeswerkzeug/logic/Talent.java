package io.github.stanis360.lebendeswerkzeug.logic;

import java.util.Locale;

/** Lernt das Werkzeug von selbst, indem man es benutzt. Je Talent stehen hier die Übung für Stufe 1 bis 3 und was jede Stufe bringt. */
public enum Talent {
    /** Reichweite der Fläche: 3 x 3, 5 x 5, 7 x 7. */
    STONE(new int[] {150, 1500, 8000}, new int[] {1, 2, 3}),
    /** Blöcke je Erzader. */
    ORE(new int[] {30, 250, 1500}, new int[] {24, 96, 320}),
    /** Stämme je Baum. */
    WOOD(new int[] {60, 500, 3000}, new int[] {64, 256, 1024}),
    EARTH(new int[] {100, 1000, 5000}, new int[] {1, 2, 3}),
    FIGHT(new int[] {20, 150, 1000}, new int[] {1, 2, 3}),
    /** Reichweite beim Ernten: 3 x 3, 5 x 5, 9 x 9. */
    HARVEST(new int[] {40, 400, 2500}, new int[] {1, 2, 4});

    private final int[] practice;
    private final int[] reach;

    Talent(int[] practice, int[] reach) {
        this.practice = practice;
        this.reach = reach;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Übung, die für die Talentstufe 1 bis 3 nötig ist. */
    public int needed(int level) {
        return practice[Math.clamp(level, 1, 3) - 1];
    }

    /** Talentstufe ohne die Grenze der Wachstumsstufe. */
    public int learned(int count) {
        int level = 0;
        while (level < 3 && count >= practice[level]) {
            level++;
        }
        return level;
    }

    public int level(int count, int stage) {
        return Math.min(learned(count), LifeMath.talentCap(stage));
    }

    /** Was eine Talentstufe bringt, 0 heißt: noch nichts. */
    public int reach(int level) {
        return level <= 0 ? 0 : reach[Math.min(level, 3) - 1];
    }
}
