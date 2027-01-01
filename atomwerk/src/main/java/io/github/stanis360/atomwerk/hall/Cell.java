package io.github.stanis360.atomwerk.hall;

import static io.github.stanis360.atomwerk.hall.Bonus.*;

import io.github.stanis360.atomwerk.Element;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jetbrains.annotations.Nullable;

/**
 * Die Felder des Periodensystems. Was im Ring fließt, zieht sich die Tafel selbst, den Rest macht die Kernschmiede.
 * Die Reihenfolge steht in den Spielständen: Neues nur hinten anfügen.
 */
public enum Cell {
    H(1, SPAREN), HE(2, FALL), LI(3, SPAREN), BE(4, ABBAU), B(5, ABBAU), C(6, ABBAU), N(7, AUSBEUTE), O(8, ATEM), F(9, TEMPO), NE(10, TEMPO), NA(11, LAUFEN), MG(12, LAUFEN),
    AL(13, FALL), SI(14, TEMPO), P(15, LEBEN), S(16, AUSBEUTE), CL(17, ATEM), AR(18, SPAREN), K(19, LEBEN), CA(20, LEBEN), TI(22, REICHWEITE), CR(24, ABBAU), MN(25, AUSBEUTE),
    FE(26, LEBEN), CO(27, TEMPO), NI(28, AUSBEUTE), CU(29, SPAREN), ZN(30, LEBEN), YL(39, SPAREN), MO(42, ABBAU), AG(47, TEMPO), SN(50, AUSBEUTE), ND(60, REICHWEITE), W(74, REICHWEITE),
    OS(76, AUSBEUTE), IR(77, TEMPO), PT(78, TEMPO), AU(79, AUSBEUTE), PB(82, FALL), U(92, SPAREN), PU(94, TEMPO);

    public static final Cell[] ALL = values();
    public static final int COLUMNS = 18;
    public static final int ROWS = 10;
    private static final Cell[] AT = new Cell[COLUMNS * ROWS];
    public static final long EVERY = (1L << ALL.length) - 1;
    public final int number;
    public final Bonus bonus;
    public final String symbol;
    /** Platz an der Wand, von links und von unten gezählt. */
    public final int x;
    public final int y;
    @Nullable
    public final Element ring;

    static {
        for (Cell cell : ALL) {
            AT[cell.y * COLUMNS + cell.x] = cell;
        }
    }

    Cell(int number, Bonus bonus) {
        this.number = number;
        this.bonus = bonus;
        symbol = name().charAt(0) + name().substring(1).toLowerCase(Locale.ROOT);
        ring = java.util.Arrays.stream(Element.ALL).filter(e -> e.name().equals(name())).findFirst().orElse(null);
        int period = number <= 2 ? 1 : number <= 10 ? 2 : number <= 18 ? 3 : number <= 36 ? 4 : number <= 54 ? 5 : number <= 86 ? 6 : 7;
        int[] ends = {0, 2, 10, 18, 36, 54, 86, 118};
        int left = number - ends[period - 1];
        if (number >= 57 && number <= 71) {
            x = 2 + number - 57;
            y = 2;
        } else if (number >= 89 && number <= 103) {
            x = 2 + number - 89;
            y = 1;
        } else {
            x = left <= (period == 1 ? 1 : 2) ? left - 1 : 17 - (ends[period] - number);
            y = 10 - period;
        }
    }

    @Nullable
    public static Cell at(int x, int y) {
        return x < 0 || y < 0 || x >= COLUMNS || y >= ROWS ? null : AT[y * COLUMNS + x];
    }

    /** Felder ohne Aufgabe sieht man trotzdem als leeren Rahmen. */
    public static boolean frame(int x, int y) {
        return switch (y) {
            case 9 -> x == 0 || x == 17;
            case 8, 7 -> x < 2 || x > 11;
            case 6, 5, 4 -> true;
            case 2, 1 -> x > 1 && x < 16;
            default -> false;
        };
    }

    public static int color(int x, int y) {
        return y < 3 ? 0xE0607A : x == 0 ? 0xE8962A : x == 1 ? 0xDDBB32 : x < 12 ? 0x4B90DA : x < 16 ? 0x2FAE97 : x == 16 ? 0x80B82A : 0xA24FD2;
    }

    public long bit() {
        return 1L << ordinal();
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent label() {
        return Component.translatable("element.atomwerk." + id());
    }
}
