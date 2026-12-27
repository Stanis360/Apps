package io.github.stanis360.klangkraftwerk.logic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** Schreibt aus den bekannten Klängen das ergiebigste Lied. */
public final class Conductor {
    /** C-Dur. Klänge aus diesem Vorrat passen gut zueinander. */
    private static final int HOME = Chord.MAJOR_SCALE.mask;

    private Conductor() {}

    public static List<Integer> compose(int known, int bars, int maxTones, int crystals) {
        List<Chord> chords = Arrays.stream(Chord.values())
                .filter(chord -> (known & chord.bit()) != 0 && chord.size() <= Math.min(maxTones, crystals))
                .sorted(Comparator.comparingDouble((Chord chord) -> chord.power).reversed())
                .toList();
        List<Integer> best = List.of();
        double bestPower = 0;
        for (int length = 1; length <= Math.min(bars, chords.size()); length++) {
            List<Integer> song = arrange(chords.subList(0, length));
            double power = Harmony.meanChordPower(song, crystals) * Harmony.songPower(song);
            if (power > bestPower) {
                best = song;
                bestPower = power;
            }
        }
        return best;
    }

    private static List<Integer> arrange(List<Chord> chords) {
        List<Integer> song = new ArrayList<>();
        for (Chord chord : chords) {
            song.add(place(chord, song.isEmpty() ? 0 : song.getLast()));
        }
        return song;
    }

    /** Legt einen Klang so, dass er an den Takt davor anschließt und in der Tonart bleibt. */
    public static int place(Chord chord, int previous) {
        int best = chord.mask;
        double bestScore = Double.NEGATIVE_INFINITY;
        Harmony.Match before = Harmony.recognize(previous);
        for (int root = 0; root < Harmony.TONES; root++) {
            int mask = Harmony.transpose(chord.mask, root);
            double score = Integer.bitCount(mask & HOME) * 10 + Math.min(2, Integer.bitCount(mask & previous));
            if (previous != 0) {
                score += Harmony.transition(previous, mask) * 100;
            }
            // Bleibt der Grundton liegen, klingt das Lied nach Stillstand.
            if (before != null && before.root() == root) {
                score -= 5;
            }
            if (score > bestScore) {
                best = mask;
                bestScore = score;
            }
        }
        return best;
    }
}
