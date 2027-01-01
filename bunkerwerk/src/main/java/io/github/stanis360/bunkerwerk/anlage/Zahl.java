package io.github.stanis360.bunkerwerk.anlage;

/** Große Zahlen kurz: 1234567 wird zu 1,2 M. */
public final class Zahl {
    private static final String[] EINHEIT = {"", " k", " M", " G", " T", " P", " E"};

    private Zahl() {}

    public static String kurz(double n) {
        int i = 0;
        double x = n;
        while (Math.abs(x) >= 999.5 && i < EINHEIT.length - 1) {
            x /= 1000;
            i++;
        }
        return (i == 0 || Math.abs(x) >= 100 ? String.valueOf(Math.round(x)) : String.valueOf(Math.round(x * 10) / 10.0).replace(".0", "").replace('.', ',')) + EINHEIT[i];
    }

    /** mB als Eimer. */
    public static String eimer(long mb) {
        return kurz(mb / 1000.0);
    }
}
