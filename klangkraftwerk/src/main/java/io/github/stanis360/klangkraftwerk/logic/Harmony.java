package io.github.stanis360.klangkraftwerk.logic;

import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/** Harmonielehre ohne Minecraft-Klassen. Ein Takt ist eine Zahl mit zwölf Bits, eines je Halbton. */
public final class Harmony {
    public static final int TONES = 12;
    public static final int ALL = (1 << TONES) - 1;
    /** Faktor für Töne, die zusammen keinen bekannten Klang ergeben. */
    public static final double NOISE_POWER = 0.6;
    private static final double FLOW_BONUS = 0.5;
    /** Ein Sprung ohne gemeinsamen Ton zählt weniger als ein fließender Übergang. */
    private static final double LEAP_SHARE = 0.4;
    private static final double VARIETY_BONUS = 0.2;

    public record Match(Chord chord, int root) {}

    /** Wie nah ein Takt an einem Klang ist, der noch im Klangbuch fehlt. */
    public enum Hint { NONE, MOVE_ONE, ADD_ONE }

    private Harmony() {}

    public static int transpose(int mask, int halftones) {
        int shift = Math.floorMod(halftones, TONES);
        return (mask << shift | mask >>> (TONES - shift)) & ALL;
    }

    @Nullable
    public static Match recognize(int mask) {
        for (Chord chord : Chord.values()) {
            for (int root = 0; root < TONES; root++) {
                if (transpose(chord.mask, root) == mask) {
                    return new Match(chord, root);
                }
            }
        }
        return null;
    }

    public static Hint hint(int mask, int known, int maxTones) {
        Hint best = Hint.NONE;
        for (Chord chord : Chord.values()) {
            if ((known & chord.bit()) != 0 || chord.size() > maxTones) {
                continue;
            }
            for (int root = 0; root < TONES; root++) {
                int difference = transpose(chord.mask, root) ^ mask;
                if (Integer.bitCount(difference) == 2 && chord.size() == Integer.bitCount(mask)) {
                    return Hint.MOVE_ONE;
                }
                if (Integer.bitCount(difference) == 1 && (difference & mask) == 0) {
                    best = Hint.ADD_ONE;
                }
            }
        }
        return best;
    }

    /** Faktor eines Takts. Fehlen Kristalle für alle Töne, klingt er nur zum Teil. */
    public static double chordPower(int mask, int crystals) {
        int size = Integer.bitCount(mask);
        if (size == 0) {
            return 0;
        }
        Match match = recognize(mask);
        return (match == null ? NOISE_POWER : match.chord().power) * Math.min(1, crystals / (double) size);
    }

    /** Durchschnitt aller Takte. Leere Takte werden übersprungen. */
    public static double meanChordPower(List<Integer> song, int crystals) {
        return song.stream().mapToDouble(mask -> chordPower(mask, crystals)).average().orElse(0);
    }

    /** Bonus für Abwechslung und für Übergänge, bei denen ein Ton liegen bleibt. */
    public static double songPower(List<Integer> song) {
        if (song.size() < 2) {
            return 1;
        }
        double flow = 0;
        Set<Chord> kinds = EnumSet.noneOf(Chord.class);
        for (int i = 0; i < song.size(); i++) {
            int mask = song.get(i);
            flow += transition(mask, song.get((i + 1) % song.size()));
            Match match = recognize(mask);
            if (match != null) {
                kinds.add(match.chord());
            }
        }
        return 1 + FLOW_BONUS * flow / song.size() + VARIETY_BONUS * Math.max(0, kinds.size() - 1);
    }

    /** 1 fließend, 0,4 Sprung, 0 derselbe Klang noch einmal. */
    public static double transition(int from, int to) {
        if (from == to) {
            return 0;
        }
        return (from & to) != 0 ? 1 : LEAP_SHARE;
    }

    public static int bits(Collection<Chord> chords) {
        return chords.stream().mapToInt(Chord::bit).reduce(0, (a, b) -> a | b);
    }
}
