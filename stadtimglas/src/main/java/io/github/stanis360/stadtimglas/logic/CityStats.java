package io.github.stanis360.stadtimglas.logic;

/** Alles, was sich allein aus dem Stadtplan ergibt. Wird nur neu berechnet, wenn sich der Plan ändert. */
public final class CityStats {
    public final int tier;
    private final int[] counts = new int[BuildingType.values().length];
    /** Anteil der Wohnhäuser mit einem Park in der Nähe und mit Ruß vor der Tür, je 0 bis 1. */
    public final double green;
    public final double soot;

    public CityStats(int tier, byte[] plan) {
        this.tier = tier;
        int nearPark = 0;
        int nearSoot = 0;
        for (int lot : CityGrid.lots(tier)) {
            BuildingType type = BuildingType.of(plan[lot]);
            if (type == null) {
                continue;
            }
            counts[type.ordinal()]++;
            if (type == BuildingType.HOME) {
                nearPark += near(plan, lot, 2, false) ? 1 : 0;
                nearSoot += near(plan, lot, 1, true) ? 1 : 0;
            }
        }
        int homes = Math.max(1, count(BuildingType.HOME));
        green = nearPark / (double) homes;
        soot = nearSoot / (double) homes;
    }

    private static boolean near(byte[] plan, int lot, int range, boolean soot) {
        for (int dz = -range; dz <= range; dz++) {
            for (int dx = -range; dx <= range; dx++) {
                int column = CityGrid.column(lot) + dx;
                int row = CityGrid.row(lot) + dz;
                if (Math.abs(column) > CityGrid.HALF || Math.abs(row) > CityGrid.HALF) {
                    continue;
                }
                BuildingType type = BuildingType.of(plan[CityGrid.index(column, row)]);
                if (type != null && (soot ? type.makesSoot() : type == BuildingType.PARK)) {
                    return true;
                }
            }
        }
        return false;
    }

    public int count(BuildingType type) {
        return counts[type.ordinal()];
    }

    public int housing() {
        return CityMath.START_HOUSING + count(BuildingType.HOME) * CityMath.perBuilding(tier);
    }

    public int jobs(BuildingType type) {
        return count(type) * CityMath.perBuilding(tier);
    }

    /** So viele Einwohner machen die Bauernhöfe satt. */
    public int fed() {
        return count(BuildingType.FARM) * CityMath.perBuilding(tier) * 3;
    }

    public int powered() {
        return count(BuildingType.POWER) * CityMath.perBuilding(tier) * 8;
    }
}
