package io.github.stanis360.klangkraftwerk.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class KlangMathTest {
    private static int allUpTo(int tones) {
        return Harmony.bits(Arrays.stream(Chord.values()).filter(c -> c.size() <= tones).toList());
    }

    private static double power(int tier, int known, int powerUpgrades, int echoUpgrades) {
        int crystals = KlangMath.maxCrystals(tier);
        List<Integer> song = Conductor.compose(known, KlangMath.maxBars(tier), KlangMath.maxTones(tier), crystals);
        return crystals * KlangMath.crystalPower(tier, 1) * Harmony.meanChordPower(song, crystals) * Harmony.songPower(song)
                * KlangMath.bookPower(known) * KlangMath.upgradePower(powerUpgrades, echoUpgrades) * KlangMath.resonancePower(1);
    }

    @Test
    void everyChordIsRecognizedInEveryKey() {
        for (Chord chord : Chord.values()) {
            for (int root = 0; root < Harmony.TONES; root++) {
                Harmony.Match match = Harmony.recognize(Harmony.transpose(chord.mask, root));
                assertNotNull(match);
                assertEquals(chord, match.chord(), "Zwei Klänge haben dieselbe Form");
            }
        }
        assertNull(Harmony.recognize(0b111));
    }

    @Test
    void everyTierCanLearnNewChords() {
        for (int tier = 1; tier <= KlangMath.MAX_TIER; tier++) {
            int tones = KlangMath.maxTones(tier);
            assertTrue(Arrays.stream(Chord.values()).anyMatch(c -> c.size() == tones), "Stufe " + tier);
        }
    }

    @Test
    void hintsPointToMissingChords() {
        int cSharpInsteadOfC = 1 << 1 | 1 << 4 | 1 << 7;
        assertEquals(Chord.DIMINISHED, Harmony.recognize(cSharpInsteadOfC).chord());
        assertEquals(Harmony.Hint.MOVE_ONE, Harmony.hint(1 | 1 << 1 | 1 << 7, 0, 3));
        assertEquals(Harmony.Hint.NONE, Harmony.hint(1 | 1 << 7, allUpTo(7), 7));
    }

    @Test
    void flowingAndVariedSongsAreStronger() {
        int c = Chord.MAJOR.mask;
        int aMinor = Harmony.transpose(Chord.MINOR.mask, 9);
        int cSharp = Harmony.transpose(c, 1);
        assertEquals(1, Harmony.songPower(List.of(c)));
        assertEquals(1, Harmony.songPower(List.of(c, c)), 1e-9);
        assertTrue(Harmony.songPower(List.of(c, aMinor)) > Harmony.songPower(List.of(c, cSharp)));
    }

    @Test
    void outputFollowsTheSturmzucht() {
        int fifth = Chord.FIFTH.bit();
        double start = 3 * KlangMath.crystalPower(1, 1) * Chord.FIFTH.power * KlangMath.bookPower(fifth);
        assertEquals(60, start, 10);
        assertEquals(1_500, power(2, allUpTo(3), 1, 1), 400);
        assertEquals(25_000, power(3, allUpTo(4), 2, 2), 6_000);
        assertEquals(290_000, power(4, allUpTo(5), 4, 4), 60_000);
        assertEquals(20_000_000, power(5, allUpTo(7), 8, 8), 1_000_000);
    }

    @Test
    void conductorPlaysWithinTheLimits() {
        for (int tier = 1; tier <= KlangMath.MAX_TIER; tier++) {
            for (int crystals = 0; crystals <= KlangMath.maxCrystals(tier); crystals++) {
                List<Integer> song = Conductor.compose(allUpTo(7), KlangMath.maxBars(tier), KlangMath.maxTones(tier), crystals);
                assertTrue(song.size() <= KlangMath.maxBars(tier));
                for (int mask : song) {
                    assertTrue(Integer.bitCount(mask) <= Math.min(crystals, KlangMath.maxTones(tier)));
                }
            }
        }
        assertTrue(Conductor.compose(0, 8, 7, 16).isEmpty());
    }
}
