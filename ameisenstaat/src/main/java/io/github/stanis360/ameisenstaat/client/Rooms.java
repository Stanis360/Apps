package io.github.stanis360.ameisenstaat.client;

import io.github.stanis360.ameisenstaat.logic.Chamber;
import java.util.Random;

/** Richtet die Kammern ein. Mit jeder Stufe steht mehr darin. */
final class Rooms {
    private static final int[] GOODS = {0xE0B23C, 0xD5553B, 0x5AA0D8, 0x7FBF4F, 0xC9CDD2, 0xB07BD6, 0xE88A3A};

    private Rooms() {}

    static void furnish(WallMesh mesh, Chamber chamber, int level, int x, int y, int seed) {
        Random random = new Random(seed * 31L + chamber.ordinal());
        Room room = new Room(mesh, x, y);
        switch (chamber) {
            case QUEEN -> queen(room, level, random);
            case BROOD -> brood(room, level, random);
            case FUNGUS -> fungus(room, level, random);
            case SMELT -> smelt(room, level, random);
            case SORT -> sort(room, level, random);
            case CRAFT -> craft(room, level);
            case HARVEST -> harvest(room, level, random);
            case GATHER -> gather(room, level, random);
            case TUNNEL -> { }
        }
    }

    private record Room(WallMesh mesh, int x, int y) {
        void box(int color, double x0, double y0, double z0, double w, double h, double d) {
            mesh.box(x, y, color, x0, y0, z0, x0 + w, y0 + h, z0 + d);
        }

        void lit(int color, double x0, double y0, double z0, double w, double h, double d) {
            mesh.glow(true);
            box(color, x0, y0, z0, w, h, d);
            mesh.glow(false);
        }
    }

    private static final double F = WallMesh.FLOOR;

    private static void queen(Room r, int level, Random random) {
        // Ein weiches Lager, darüber leuchtende Kristalle an der Decke.
        r.box(0xB98A3A, 3.2, F, 3.2, 9.6, 0.7, 6.5);
        r.box(0xE3BE6A, 3.8, F + 0.7, 3.6, 8.4, 0.6, 5.4);
        int[][] spots = {{4, 12}, {11, 12}, {8, 13}, {3, 10}, {13, 10}};
        for (int i = 0; i < level; i++) {
            double h = 1.4 + random.nextDouble();
            r.lit(0xFFD97A, spots[i][0] - 0.4, spots[i][1] - h, 3.4, 0.9, h, 0.9);
        }
        eggs(r, random, 3 + level * 2, 2.4, 11.2);
    }

    private static void eggs(Room r, Random random, int count, double from, double width) {
        for (int i = 0; i < count; i++) {
            double x = from + random.nextDouble() * width;
            double z = 5.5 + random.nextDouble() * 5;
            r.box(0xF3EAD6, x, F, z, 0.9, 1.0, 0.7);
            r.box(0xFFFFFF, x + 0.15, F + 0.35, z + 0.05, 0.4, 0.8, 0.7);
        }
    }

    private static void brood(Room r, int level, Random random) {
        eggs(r, random, 8 + level * 3, 2.6, 10);
        for (int i = 0; i < 1 + level; i++) {
            // Waben an der Rückwand
            double x = 3.5 + i % 3 * 3.2;
            double y = 9.2 - i / 3 * 2.6;
            r.box(0xD08A2A, x, y, 3, 2.6, 2.2, 0.9);
            r.lit(0xFFC24A, x + 0.5, y + 0.45, 3.2, 1.6, 1.3, 0.9);
        }
    }

    private static void fungus(Room r, int level, Random random) {
        r.box(0x5D4632, 2.6, F, 3.2, 10.8, 0.8, 7.5);
        int[] caps = {0xE25B4B, 0x7FD6C8, 0xE8A24A, 0xC58BE8};
        for (int i = 0; i < 5 + level * 2; i++) {
            double x = 2.9 + random.nextDouble() * 9.2;
            double z = 3.4 + random.nextDouble() * 6;
            double h = 1.2 + random.nextDouble() * (z < 6 ? 4.2 : 1.6);
            int color = caps[random.nextInt(caps.length)];
            r.box(0xEFE3CC, x + 0.5, F + 0.8, z + 0.5, 0.6, h, 0.6);
            if (color == 0x7FD6C8 || color == 0xC58BE8) {
                r.lit(color, x, F + 0.8 + h, z, 1.6, 0.9, 1.6);
            } else {
                r.box(color, x, F + 0.8 + h, z, 1.6, 0.9, 1.6);
                r.box(0xFFF3DF, x + 0.3, F + 1.45 + h, z + 0.6, 0.4, 0.3, 0.4);
            }
        }
    }

    private static void smelt(Room r, int level, Random random) {
        // Kleiner Ofen aus Stein mit Glut, davor glimmende Kohlen.
        r.box(0x74706E, 4.6, F, 3, 6.8, 5.6, 3.6);
        r.box(0x8E8985, 4.1, F + 5.6, 2.9, 7.8, 0.9, 4.2);
        r.box(0x5B5755, 7, F + 6.5, 3.4, 2, 2, 2);
        r.lit(0xFF7A1E, 6.2, F + 0.9, 6.4, 3.6, 2.7, 0.35);
        r.lit(0xFFD25A, 7, F + 0.9, 6.6, 2, 1.5, 0.35);
        for (int i = 0; i < 3 + level * 2; i++) {
            double x = 2.8 + random.nextDouble() * 9.6;
            double z = 7.2 + random.nextDouble() * 3.4;
            if (random.nextInt(3) == 0) {
                r.box(0x3A3432, x, F, z, 1.1, 0.7, 1);
            } else {
                r.lit(random.nextBoolean() ? 0xFF5A14 : 0xFFA02E, x, F, z, 0.9, 0.55, 0.8);
            }
        }
        for (int i = 1; i < level; i++) {
            r.box(0xD9A441, 11.6, F + (i - 1) * 0.75, 4, 1.7, 0.7, 2.6);
        }
    }

    private static void sort(Room r, int level, Random random) {
        // Ein Regal voller kleiner Waren
        r.box(0x8A5E34, 2.9, F, 3, 10.2, 0.5, 2.6);
        int shelves = level >= 4 ? 4 : level >= 2 ? 3 : 2;
        for (int s = 0; s < shelves; s++) {
            double y = F + 0.5 + s * 2.2;
            double inset = s == 3 ? 2 : s == 2 ? 0.6 : 0;
            r.box(0x8A5E34, 2.9 + inset, y + 1.8, 3, 10.2 - 2 * inset, 0.4, 2.6);
            r.box(0x6E4826, 2.9 + inset, y, 3, 0.5, 1.8, 2.6);
            r.box(0x6E4826, 12.6 - inset, y, 3, 0.5, 1.8, 2.6);
            int color = GOODS[random.nextInt(GOODS.length)];
            for (int i = 0; i < 5; i++) {
                double x = 3.7 + inset + i * (8.4 - 2 * inset) / 5;
                if (i % 2 == 0) {
                    color = GOODS[random.nextInt(GOODS.length)];
                }
                r.box(color, x, y, 3.5, 1.2, 1.1 + random.nextDouble() * 0.5, 1.6);
            }
        }
    }

    private static void craft(Room r, int level) {
        r.box(0x7A4F2A, 4.4, F, 3.6, 0.8, 2.6, 0.8);
        r.box(0x7A4F2A, 10.6, F, 3.6, 0.8, 2.6, 0.8);
        r.box(0x7A4F2A, 4.4, F, 7.2, 0.8, 2.6, 0.8);
        r.box(0x7A4F2A, 10.6, F, 7.2, 0.8, 2.6, 0.8);
        r.box(0xB57F45, 4, F + 2.6, 3.3, 7.8, 0.8, 5);
        // Werkstück, Hammer und Säge
        r.box(0xC9CDD2, 6.4, F + 3.4, 5, 2, 0.9, 1.6);
        r.box(0x8A5E34, 9.4, F + 3.4, 4.6, 0.5, 0.4, 2.6);
        r.box(0x9AA2AB, 8.9, F + 3.4, 6.8, 1.5, 0.8, 0.8);
        r.box(0x8A5E34, 4.6, F + 5.8, 3, 7, 0.4, 0.5);
        for (int i = 0; i < 1 + level; i++) {
            double x = 4.9 + i * 1.15;
            r.box(i % 2 == 0 ? 0xC9CDD2 : 0xE0B23C, x, F + 4.6 - 0.2 * (i % 3), 3.1, 0.6, 1.3 + 0.2 * (i % 3), 0.4);
        }
        r.lit(0xFFE3A0, 7.6, F + 8, 4.4, 0.8, 0.8, 0.8);
    }

    private static void harvest(Room r, int level, Random random) {
        // Garben und Körnerhaufen
        for (int i = 0; i < 2 + level; i++) {
            double x = 2.9 + i % 4 * 2.6;
            double z = 3.2 + i / 4 * 2.8;
            double h = 3.4 + random.nextDouble() * 1.4;
            r.box(0xD8B04A, x, F, z, 1.9, h, 1.9);
            r.box(0xF0D27A, x - 0.2, F + h, z - 0.2, 2.3, 1, 2.3);
            r.box(0x9C5A2C, x - 0.1, F + h * 0.45, z - 0.1, 2.1, 0.5, 2.1);
        }
        for (int i = 0; i < 6 + 2 * level; i++) {
            r.box(random.nextBoolean() ? 0xE9C75C : 0x8FBF5A, 3 + random.nextDouble() * 9, F, 8 + random.nextDouble() * 3, 0.6, 0.5, 0.6);
        }
    }

    private static void gather(Room r, int level, Random random) {
        r.box(0x9A6A34, 3.4, F, 3.4, 4.6, 2.6, 3.4);
        r.box(0xB57F45, 3.2, F + 2.6, 3.2, 5, 1.2, 3.8);
        r.box(0xD9DDE2, 5.4, F + 2.1, 6.7, 0.7, 1, 0.5);
        for (int i = 0; i < 5 + level * 3; i++) {
            double layer = i < 9 ? 0 : i < 15 ? 1.1 : 2.2;
            double spread = 5 - layer;
            r.box(GOODS[random.nextInt(GOODS.length)], 8.2 + layer / 2 + random.nextDouble() * (spread - 1.2), F + layer,
                    3.6 + layer / 2 + random.nextDouble() * (spread - 0.4), 1.1, 1.1, 1.1);
        }
    }
}
