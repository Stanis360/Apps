package io.github.stanis360.himmelszentrale.logic;

/**
 * Hält die Anzeige ruhig. Viele Anlagen wechseln mehrmals pro Sekunde zwischen „arbeitet“ und „kein Futter“, wenn das
 * Futter tröpfelt. Erst wenn ein Zustand ein paar Sekunden anhält, wird er gezeigt, und erst nach einer Weile gemeldet.
 */
public final class Calm {
    public static final int SHOW_AFTER = 4;
    /** Läuft es wieder, darf das schneller zu sehen sein. */
    public static final int CLEAR_AFTER = 2;
    public static final int REPORT_AFTER = 10;

    private State shown;
    private int different;
    private int alarmSeconds;
    private boolean workedBefore;
    private boolean reported;

    /** Einmal pro Sekunde aufrufen. @return ob der gemessene Zustand gezeigt werden darf */
    public boolean accept(State measured, boolean urgent) {
        boolean calm = shown == null || urgent || (shown == State.ALARM) == (measured == State.ALARM);
        different = calm ? 0 : different + 1;
        boolean show = calm || different >= (measured == State.ALARM ? SHOW_AFTER : CLEAR_AFTER);
        if (show) {
            shown = measured;
            different = 0;
        }
        if (shown == State.ALARM) {
            alarmSeconds = urgent ? REPORT_AFTER : alarmSeconds + 1;
        } else {
            alarmSeconds = 0;
            reported = false;
            workedBefore |= shown == State.GOOD || shown == State.WARN;
        }
        return show;
    }

    /** Einmal wahr, wenn eine Anlage stehen bleibt, die vorher lief. Frisch Aufgestelltes meldet sich nicht. */
    public boolean shouldReport() {
        if (reported || !workedBefore || alarmSeconds < REPORT_AFTER) {
            return false;
        }
        reported = true;
        return true;
    }
}
