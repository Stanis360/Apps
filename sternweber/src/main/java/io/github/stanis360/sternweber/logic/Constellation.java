package io.github.stanis360.sternweber.logic;

import java.util.List;
import org.jetbrains.annotations.Nullable;

/** Eine Gruppe verbundener Sterne. Ohne bekannte Form leuchtet sie nur. */
public record Constellation(List<Star> stars, List<int[]> links, @Nullable Shape shape, StarColor color, double starPower, boolean enabled) {
    public double power(int powerUpgrades, double bonus) {
        return StarMath.constellationPower(starPower, stars.size(), powerUpgrades, bonus);
    }
}
