package io.github.stanis360.klangkraftwerk.client;

import io.github.stanis360.klangkraftwerk.block.HeartBlockEntity;
import io.github.stanis360.klangkraftwerk.logic.Harmony;
import java.util.Arrays;
import java.util.List;

/**
 * Übersetzt das Lied in Anschläge. Alles hängt nur an der Spielzeit, darum hören und sehen
 * alle Spieler dasselbe, ohne dass der Server Töne verschicken muss.
 */
record Score(int[] tones, int barStart) {
    static final int STEPS = 8;
    static final int STEP_TICKS = HeartBlockEntity.BAR_TICKS / STEPS;
    /** Kleine Klänge lassen Lücken, sonst wirken zwei Töne im Wechsel wie eine Sirene. */
    private static final boolean[] SPARSE = {true, false, true, true, true, false, true, false};

    static Score at(HeartBlockEntity heart, long time) {
        List<Integer> song = heart.stage() == 0 ? List.of() : heart.song();
        if (song.isEmpty()) {
            return null;
        }
        long bar = time / HeartBlockEntity.BAR_TICKS;
        return new Score(fromRoot(song.get((int) (bar % song.size()))), (int) (time % HeartBlockEntity.BAR_TICKS));
    }

    /** Beginnt beim Grundton, damit Bass und betonte Schläge den Klang tragen. */
    private static int[] fromRoot(int mask) {
        Harmony.Match match = Harmony.recognize(mask);
        int root = match == null ? 0 : match.root();
        return Arrays.stream(tones(Harmony.transpose(mask, -root))).map(tone -> (tone + root) % Harmony.TONES).toArray();
    }

    static int[] tones(int mask) {
        int[] tones = new int[Integer.bitCount(mask)];
        for (int tone = 0, i = 0; i < tones.length; tone++) {
            if ((mask >> tone & 1) != 0) {
                tones[i++] = tone;
            }
        }
        return tones;
    }

    /** Welcher Ton des Klangs in diesem Schritt dran ist, auf und ab wie eine Harfe. -1 ist eine Pause. */
    int voice(int step) {
        if (tones.length < 4 && !SPARSE[step]) {
            return -1;
        }
        if (tones.length == 1) {
            return 0;
        }
        int period = 2 * tones.length - 2;
        int place = step % period;
        return place < tones.length ? place : period - place;
    }

    int tone(int voice) {
        return tones[Math.floorMod(voice, tones.length)];
    }
}
