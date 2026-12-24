package io.github.stanis360.himmelszentrale.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.stanis360.himmelszentrale.logic.Tiling.Cell;
import io.github.stanis360.himmelszentrale.logic.Tiling.Rect;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LogicTest {
    private static Set<Cell> wall(int width, int height) {
        Set<Cell> cells = new HashSet<>();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                cells.add(new Cell(x, y));
            }
        }
        return cells;
    }

    // ---------------------------------------------------------------- Tafeln

    @Test
    void fullWallBecomesOneScreen() {
        assertEquals(List.of(new Rect(0, 0, 7, 4)), Tiling.tile(wall(7, 4)));
    }

    @Test
    void missingCornerStillGivesALargeScreen() {
        Set<Cell> cells = wall(4, 3);
        cells.remove(new Cell(3, 0));
        List<Rect> rects = Tiling.tile(cells);
        assertEquals(9, rects.getFirst().area());
        assertEquals(11, rects.stream().mapToInt(Rect::area).sum());
    }

    @Test
    void screensNeverGrowTooLargeOrOverlap() {
        Random random = new Random(3);
        for (int run = 0; run < 50; run++) {
            Set<Cell> cells = wall(20, 12);
            cells.removeIf(cell -> random.nextInt(6) == 0);
            Set<Cell> covered = new HashSet<>();
            for (Rect rect : Tiling.tile(cells)) {
                assertTrue(rect.width() <= Tiling.MAX_WIDTH && rect.height() <= Tiling.MAX_HEIGHT);
                for (int y = 0; y < rect.height(); y++) {
                    for (int x = 0; x < rect.width(); x++) {
                        assertTrue(covered.add(new Cell(rect.x() + x, rect.y() + y)), "doppelt belegt");
                    }
                }
            }
            assertEquals(cells, covered);
        }
    }

    // ---------------------------------------------------------------- Kacheln

    @Test
    void cardsStayInsideTheScreen() {
        for (int width = 1; width <= Tiling.MAX_WIDTH; width++) {
            for (int height = 1; height <= Tiling.MAX_HEIGHT; height++) {
                for (int cards : new int[] {0, 1, 2, 5, 9, 17, 60}) {
                    CardGrid grid = CardGrid.fit(width, height, cards);
                    // Eine Tafel breit reicht nie für eine Kachel, dann zeichnet der Bildschirm nur die Zusammenfassung.
                    assertEquals(width >= 2, grid != null, width + "x" + height);
                    if (grid == null) {
                        continue;
                    }
                    int last = Math.min(cards, grid.perPage()) - 1;
                    for (int i = 0; i <= last; i++) {
                        assertTrue(grid.x(i) + grid.cardWidth() <= grid.width(), "zu breit");
                        assertTrue(grid.y(i) + grid.cardHeight() <= grid.height(), "zu hoch");
                    }
                    assertTrue(grid.cardWidth() >= CardGrid.MIN_WIDTH - 0.01 && grid.cardHeight() >= CardGrid.MIN_HEIGHT - 0.01);
                    assertTrue(grid.pages(cards) * grid.perPage() >= cards);
                }
            }
        }
    }

    @Test
    void fewCardsGetLargerWriting() {
        assertTrue(CardGrid.fit(6, 4, 4).units() < CardGrid.fit(6, 4, 30).units());
        assertEquals(1, CardGrid.fit(7, 4, 15).pages(15));
    }

    // ---------------------------------------------------------------- Vorräte

    @Test
    void trendNeedsTimeThenEstimates() {
        Trend trend = new Trend();
        for (int second = 0; second < 30; second++) {
            assertEquals(Trend.UNKNOWN, trend.add(second, 1000 - 2 * second));
        }
        assertEquals(470, trend.add(30, 940));
    }

    @Test
    void refillStartsOver() {
        Trend trend = new Trend();
        for (int second = 0; second <= 60; second++) {
            trend.add(second, 100 - second);
        }
        assertEquals(Trend.UNKNOWN, trend.add(61, 500));
    }

    @Test
    void steadySupplyNeverRunsOut() {
        Trend trend = new Trend();
        int seconds = 0;
        for (int second = 0; second < 300; second++) {
            seconds = trend.add(second, 64);
        }
        assertEquals(Trend.UNKNOWN, seconds);
    }

    // ---------------------------------------------------------------- Ruhe

    @Test
    void shortStopsAreNotShown() {
        Calm calm = new Calm();
        for (int second = 0; second < 60; second++) {
            State measured = second % 5 > 2 ? State.ALARM : State.GOOD;
            assertEquals(measured == State.GOOD, calm.accept(measured, false));
            assertFalse(calm.shouldReport());
        }
    }

    @Test
    void lastingStopIsReportedOnce() {
        Calm calm = new Calm();
        calm.accept(State.GOOD, false);
        int reports = 0;
        for (int second = 0; second < 100; second++) {
            calm.accept(State.ALARM, false);
            reports += calm.shouldReport() ? 1 : 0;
        }
        assertEquals(1, reports);
        calm.accept(State.GOOD, false);
        for (int second = 0; second < 100; second++) {
            calm.accept(State.GOOD, false);
        }
        for (int second = 0; second < 100; second++) {
            calm.accept(State.ALARM, false);
            reports += calm.shouldReport() ? 1 : 0;
        }
        assertEquals(2, reports);
    }

    @Test
    void newMachineStaysQuietAndUrgentIsImmediate() {
        Calm fresh = new Calm();
        for (int second = 0; second < 100; second++) {
            fresh.accept(State.ALARM, false);
            assertFalse(fresh.shouldReport());
        }
        Calm running = new Calm();
        running.accept(State.GOOD, false);
        assertTrue(running.accept(State.ALARM, true));
        assertTrue(running.shouldReport());
    }

    // ---------------------------------------------------------------- Zahlen

    @Test
    void numbersAreShort() {
        assertEquals("9.999", Numbers.shorten(9999, true));
        assertEquals("12,3 Tsd", Numbers.shorten(12_345, true));
        assertEquals("290 Tsd", Numbers.shorten(290_000, true));
        assertEquals("1,5 Mio", Numbers.shorten(1_500_000, true));
        assertEquals("1 Mio", Numbers.shorten(999_999, true));
        assertEquals("1.5M", Numbers.shorten(1_500_000, false));
        assertEquals("-12,3 Tsd", Numbers.shorten(-12_345, true));
        assertEquals("9,2 Trill", Numbers.shorten(Long.MAX_VALUE, true));
    }
}
