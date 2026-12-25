package io.github.stanis360.wetterwerkstatt.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class WeatherTest {
    @Test
    void neighboursOnTheRingMixAndOthersDoNot() {
        for (int a = 0; a < 6; a++) {
            for (int b = 0; b < 6; b++) {
                Weather mixed = Weather.mix(Weather.BASICS.get(a), Weather.BASICS.get(b));
                boolean neighbours = Math.floorMod(a - b, 6) == 1 || Math.floorMod(b - a, 6) == 1;
                assertEquals(neighbours, mixed != null, Weather.BASICS.get(a) + " + " + Weather.BASICS.get(b));
            }
        }
    }

    @Test
    void mixingWorksInBothOrdersAndReachesEverything() {
        Set<Weather> reached = new HashSet<>(Weather.BASICS);
        for (Weather weather : Weather.ALL) {
            if (weather.first() != null) {
                assertTrue(reached.contains(weather.first()) && reached.contains(weather.second()));
                assertEquals(weather, Weather.mix(weather.second(), weather.first()));
                assertEquals(weather.first().tier() + 1, weather.tier());
                reached.add(weather);
            }
        }
        assertEquals(15, reached.size());
    }

    @Test
    void masterWeathersContainTheirPartsButNotThemselvesAsBasics() {
        assertTrue(Weather.GOLD.contains(Weather.RAINBOW) && Weather.GOLD.contains(Weather.WIND) && Weather.GOLD.contains(Weather.GOLD));
        assertEquals(java.util.List.of(Weather.SUN, Weather.RAIN, Weather.WIND), Weather.GOLD.basics());
        assertNull(Weather.mix(Weather.GOLD, Weather.METEOR));
        assertNull(Weather.mix(Weather.SUN, Weather.SUN));
        assertNull(Weather.byId("hail"));
    }

    @Test
    void strongerWeatherIsAlwaysBetter() {
        for (int grade = 2; grade <= WeatherMath.MAX_GRADE; grade++) {
            assertTrue(WeatherMath.boost(1, grade) > WeatherMath.boost(1, grade - 1));
            assertTrue(WeatherMath.growth(1, grade) > WeatherMath.growth(1, grade - 1));
            assertTrue(WeatherMath.charge(false, grade) > WeatherMath.charge(false, grade - 1));
            assertTrue(WeatherMath.meteorInterval(grade) < WeatherMath.meteorInterval(grade - 1));
            assertTrue(WeatherMath.luckyChance(grade) > WeatherMath.luckyChance(grade - 1));
        }
        assertEquals(1, WeatherMath.luckyChance(3));
        assertEquals(1.5, WeatherMath.boost(3, 3));
    }

    @Test
    void upgradesAndClock() {
        assertEquals(72, WeatherMath.cannonRadius(WeatherMath.MAX_UPGRADES));
        assertEquals(18 * WeatherMath.MINUTE, WeatherMath.cannonTicks(WeatherMath.MAX_UPGRADES));
        assertEquals(0.6, WeatherMath.saving(WeatherMath.MAX_UPGRADES), 1e-9);
        assertEquals("1:05", WeatherMath.clock(65 * WeatherMath.SECOND));
        assertEquals("0:00", WeatherMath.clock(-5));
    }
}
