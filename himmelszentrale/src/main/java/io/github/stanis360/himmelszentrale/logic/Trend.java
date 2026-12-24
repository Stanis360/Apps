package io.github.stanis360.himmelszentrale.logic;

import java.util.ArrayDeque;
import java.util.Deque;

/** Merkt sich, wie ein Vorrat in den letzten Minuten gefallen ist, und schätzt daraus, wie lange er noch reicht. */
public final class Trend {
    public static final int UNKNOWN = -1;
    private static final int WINDOW_SECONDS = 180;
    private static final int MIN_SECONDS = 30;

    private record Sample(long second, double value) {}

    private final Deque<Sample> samples = new ArrayDeque<>();

    /** @return Sekunden, bis der Vorrat leer ist, oder {@link #UNKNOWN} */
    public int add(long second, double value) {
        Sample last = samples.peekLast();
        // Nachgefüllt oder Zeitsprung: Was vorher war, sagt nichts mehr über die nächsten Minuten.
        if (last != null && (value > last.value || second < last.second || second - last.second > MIN_SECONDS)) {
            samples.clear();
        }
        samples.addLast(new Sample(second, value));
        while (second - samples.peekFirst().second > WINDOW_SECONDS) {
            samples.removeFirst();
        }
        Sample first = samples.peekFirst();
        double lost = first.value - value;
        long seconds = second - first.second;
        if (seconds < MIN_SECONDS || lost <= 0) {
            return UNKNOWN;
        }
        return (int) Math.min(Integer.MAX_VALUE, value * seconds / lost);
    }
}
