package io.github.stanis360.himmelsherz.logic;

/** Alle Zahlen der Mod an einer Stelle, ohne Minecraft, damit sie sich testen lassen. */
public final class HeartMath {
    public static final int PILLARS = 6;
    /** So weit darf eine Himmelssäule vom Sockel entfernt stehen. */
    public static final int PILLAR_RANGE = 10;
    public static final int ENDLESS_SLOTS = 9;
    /** So lange hat man Zeit, eine flackernde Säule zu berühren. */
    public static final int FLICKER_TICKS = 240;
    /** Anteil des Rituals, den eine verpasste Säule kostet. */
    public static final double STUMBLE = 0.08;
    /** Ohne genug Strom läuft das Ritual so viel schneller zurück, als es vorangeht. */
    public static final double FADE = 2;
    /** So viele Ticks des Rituals passen als Reserve in den Sockel. */
    public static final int BUFFER_TICKS = 600;
    private static final int LONGEST_CALM = 900;
    private static final int SHORTEST_CALM = 260;

    private HeartMath() {}

    /** Menge nach der Einstellung des Servers, aber nie null. */
    public static long scaled(long count, double factor) {
        return Math.max(1, Math.round(count * factor));
    }

    /** Pause bis zur nächsten flackernden Säule. {@code roll} liegt zwischen 0 und 1. Zum Ende hin wird es enger. */
    public static int calmTicks(double progress, double roll) {
        double base = LONGEST_CALM + (SHORTEST_CALM - LONGEST_CALM) * Math.clamp(progress, 0, 1);
        return (int) Math.round(base * (0.75 + 0.5 * roll));
    }

    /** In der zweiten Hälfte flackern zwei Säulen gleichzeitig. */
    public static int flickers(double progress) {
        return progress >= 0.5 ? 2 : 1;
    }

    /** Ticks zwischen zwei Herzschlägen, von ruhig bis rasend. */
    public static int beatTicks(double progress) {
        return (int) Math.round(44 - 28 * Math.clamp(progress, 0, 1));
    }

    /** Neuer Stand des Rituals nach einem Tick, von 0 bis 1. */
    public static double advance(double progress, boolean powered, int ritualTicks) {
        double step = 1.0 / ritualTicks;
        return Math.clamp(progress + (powered ? step : -FADE * step), 0, 1);
    }

    public static double stumble(double progress) {
        return Math.max(0, progress - STUMBLE);
    }

    public static long buffer(long perTick) {
        return perTick * BUFFER_TICKS;
    }

    /** Lange Zahlen kurz, mit deutschem Komma: 40 Bio, 1,5 Mio, 12.345. */
    public static String brief(long value) {
        String[] units = {" Mio", " Mrd", " Bio", " Brd"};
        double left = value / 1e6;
        if (left < 1) {
            return String.format(java.util.Locale.GERMANY, "%,d", value);
        }
        int unit = 0;
        while (left >= 1000 && unit < units.length - 1) {
            left /= 1000;
            unit++;
        }
        // Abgeschnitten statt gerundet, sonst stünde kurz vor dem Ziel schon die volle Zahl da.
        left = Math.floor(left * 10 + 1e-9) / 10;
        boolean whole = left >= 100 || left == Math.floor(left);
        return String.format(java.util.Locale.GERMANY, whole ? "%.0f" : "%.1f", whole ? Math.floor(left) : left) + units[unit];
    }
}
