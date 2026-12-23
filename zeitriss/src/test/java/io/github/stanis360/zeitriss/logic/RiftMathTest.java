package io.github.stanis360.zeitriss.logic;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

/** Spielt viele Fahrten durch und prüft, ob Risiko und Ausbeute zusammenpassen. */
class RiftMathTest {
    record Setup(int tier, int epochTier, double danger, int marks, int mark, int pulls, int depthUpgrades, double opening, double catchRate) {}

    record Result(double depth, double blocks, double ores, double seconds) {}

    /** Läuft bis zum Zusammenbruch oder bis {@code stopAt} erreicht ist. */
    private static Result run(Setup s, double stopAt, Random random) {
        double stability = RiftMath.stability(s.marks * (s.mark == 0 ? 0 : RiftMath.stabilizer(s.mark, true)), s.tier, s.epochTier);
        double depth = 0;
        double instability = 0;
        double blocks = 0;
        double ores = 0;
        int seconds = 0;
        int nextKnot = 8;
        while (instability < stopAt && seconds < 3600) {
            seconds++;
            depth += RiftMath.depthPerSecond(s.opening, s.depthUpgrades);
            instability += RiftMath.instabilityPerSecond(s.danger, s.opening, depth, stability);
            if (seconds == nextKnot) {
                nextKnot += 7 + random.nextInt(5);
                instability += random.nextDouble() < s.catchRate ? -RiftMath.knotRelief(s.tier)
                        : RiftMath.quake(s.danger, stability, random.nextDouble());
                instability = Math.max(0, instability);
            }
            double made = RiftMath.blocksPerSecond(s.tier, s.opening, depth, instability, s.pulls, 0);
            blocks += made;
            ores += made * RiftMath.oreShare(s.tier, depth);
        }
        return new Result(depth, blocks, ores, seconds);
    }

    private static Result average(Setup s, double stopAt) {
        Random random = new Random(5);
        double d = 0;
        double b = 0;
        double o = 0;
        double t = 0;
        for (int i = 0; i < 400; i++) {
            Result r = run(s, stopAt, random);
            d += r.depth;
            b += r.blocks;
            o += r.ores;
            t += r.seconds;
        }
        return new Result(d / 400, b / 400, o / 400, t / 400);
    }

    private static double oresPerHour(Setup s) {
        Result r = average(s, 85);
        return r.ores / (r.seconds + 8) * 3600;
    }

    @Test
    void firstRelicNeedsKnotsOrStabilizers() {
        assertTrue(average(new Setup(1, 1, 1, 0, 0, 0, 0, 25, 0), 100).depth < 97, "Ohne Hilfe darf Tiefe 100 nicht geschenkt sein");
        assertTrue(average(new Setup(1, 1, 1, 0, 0, 0, 0, 50, 0.7), 100).depth > 110, "Mit Zeitknoten muss Tiefe 100 am Anfang klappen");
        assertTrue(average(new Setup(1, 1, 1.45, 2, 1, 0, 0, 50, 0.5), 100).depth > 105, "Glutzeit muss mit zwei Stabilisatoren gehen");
    }

    @Test
    void everyEpochIsReachableOnItsTier() {
        assertTrue(average(new Setup(2, 2, 2.1, 4, 1, 2, 1, 60, 0.5), 100).depth > 105);
        assertTrue(average(new Setup(3, 3, 3.2, 4, 2, 4, 2, 60, 0.5), 100).depth > 105);
        assertTrue(average(new Setup(4, 4, 4.8, 4, 2, 6, 3, 60, 0.6), 100).depth > 105);
        assertTrue(average(new Setup(5, 4, 4.8, 4, 3, 8, 5, 60, 0.6), 100).depth > RiftMath.TURNING_DEPTH + 5);
    }

    @Test
    void yieldGrowsLikeThePlanet() {
        double first = oresPerHour(new Setup(1, 1, 1, 0, 0, 0, 0, 25, 0.5));
        double third = oresPerHour(new Setup(3, 1, 1.45, 4, 2, 4, 2, 60, 0.6));
        double last = oresPerHour(new Setup(5, 4, 4.8, 4, 3, 8, 5, 100, 0.99));
        System.out.printf("Erze pro Stunde: Stufe 1 %.0f, Stufe 3 %.0f, Stufe 5 %.0f%n", first, third, last);
        assertTrue(first > 350 && first < 1200, "Stufe 1: " + first);
        assertTrue(third > 7_000 && third < 25_000, "Stufe 3: " + third);
        assertTrue(last > 60_000 && last < 250_000, "Stufe 5: " + last);
    }

    @Test
    void openingWiderPaysMoreButIsRiskier() {
        Setup careful = new Setup(2, 1, 1, 0, 0, 0, 0, 25, 0.4);
        Setup greedy = new Setup(2, 1, 1, 0, 0, 0, 0, 100, 0.4);
        assertTrue(average(greedy, 100).depth < average(careful, 100).depth);
        assertTrue(oresPerHour(greedy) > 1.4 * oresPerHour(careful));
    }
}
