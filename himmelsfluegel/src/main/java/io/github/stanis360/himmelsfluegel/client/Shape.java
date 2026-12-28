package io.github.stanis360.himmelsfluegel.client;

import io.github.stanis360.himmelsfluegel.logic.Look;
import io.github.stanis360.himmelsfluegel.logic.WingMath;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Der Bauplan eines Flügels: lauter Stäbe in einer Ebene, x zeigt nach außen, y nach oben, z vom Rücken weg. Maße in Pixeln.
 * Gebogen und bewegt wird er erst beim Zeichnen.
 *
 * @param span    Breite eines Flügels in Pixeln
 * @param jets    Düsen der Technik-Flügel: x, y, z und Breite. Das Schubfeuer dazu malt WingPainter
 * @param membrane Breite und Höhe der Flughaut in Pixeln und wie weit sie nach unten reicht, oder null
 */
record Shape(List<Bar> bars, List<Bar> middle, List<float[]> jets, float span, float[] membrane) {
    /** Ein Stab von (x0, y0) nach (x1, y1). {@code glow} leuchtet von selbst. */
    record Bar(float x0, float y0, float x1, float y1, float width, float depth, float z0, float z1, int color, boolean glow) {}

    private static final Shape[][] ALL = new Shape[Look.values().length][WingMath.STAGES];

    static Shape of(Look look, int stage) {
        int index = Math.clamp(stage, 1, WingMath.STAGES) - 1;
        Shape shape = ALL[look.ordinal()][index];
        if (shape == null) {
            shape = ALL[look.ordinal()][index] = new Builder(index + 1).build(look);
        }
        return shape;
    }

    static int mix(int a, int b, float t) {
        t = Math.clamp(t, 0, 1);
        int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t);
        int g = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
        int l = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | l;
    }

    private static final class Builder {
        private final int stage;
        private final Random random = new Random(11);
        private final List<Bar> bars = new ArrayList<>();
        private final List<Bar> middle = new ArrayList<>();
        private final List<float[]> jets = new ArrayList<>();
        private float[] membrane;

        Builder(int stage) {
            this.stage = stage;
        }

        Shape build(Look look) {
            switch (look) {
                case FEATHER -> feather();
                case STAR -> star();
                case LIVING -> living();
                case TECH -> tech();
            }
            float span = 0;
            for (Bar bar : bars) {
                span = Math.max(span, Math.max(bar.x0, bar.x1));
            }
            return new Shape(List.copyOf(bars), List.copyOf(middle), List.copyOf(jets), span, membrane);
        }

        private void bar(double x0, double y0, double x1, double y1, double w, double d, double z0, double z1, int color, boolean glow) {
            bars.add(new Bar((float) x0, (float) y0, (float) x1, (float) y1, (float) w, (float) d, (float) z0, (float) z1, color, glow));
        }

        private void bar(double x0, double y0, double x1, double y1, double w, double d, double z, int color, boolean glow) {
            bar(x0, y0, x1, y1, w, d, z, z, color, glow);
        }

        private void center(double x0, double y0, double x1, double y1, double w, double d, double z, int color, boolean glow) {
            middle.add(new Bar((float) x0, (float) y0, (float) x1, (float) y1, (float) w, (float) d, (float) z, (float) z, color, glow));
        }

        private static double lerp(double a, double b, double t) {
            return a + (b - a) * t;
        }

        // ------------------------------------------------------------ Federn

        private static final double[][] ARM = {{4, 3, 3, 0}, {7, 6, 6, 1}, {11, 9, 10, 2}, {15, 12, 14, 3}, {19, 15, 18, 5}};
        private static final int[] PRIMARIES = {4, 6, 8, 9, 10};
        private static final int[] SECONDARIES = {3, 5, 7, 9, 11};
        private static final double[] LENGTH = {6, 13, 21, 30, 40};
        private static final double[] WIDTH = {2.6, 2.8, 3.2, 3.8, 4.3};
        private static final int[][] PLUMAGE = {{0xFFF8EA, 0xF7E6C8, 0xECD2A4}, {0xFFFAF0, 0xF6E3BF, 0xD9A765}, {0xFFFFFF, 0xF3DCAE, 0xD08A3C},
                {0xFFFFFF, 0xFFD98A, 0xE8862E}, {0xFFFFFF, 0xFFD878, 0xFF8A2A}};

        private void feather() {
            int i0 = stage - 1;
            double[] arm = ARM[i0];
            double sx = 2;
            double ex = 2 + arm[0];
            double ey = arm[1];
            double wx = ex + arm[2];
            double wy = ey + arm[3];
            int[] c = PLUMAGE[i0];
            double length = LENGTH[i0];
            double width = WIDTH[i0];
            for (int i = 0; i < PRIMARIES[i0]; i++) {
                double t = i / (double) (PRIMARIES[i0] - 1);
                plume(wx - t * 1.5, wy - t * 0.8, lerp(24, -74, Math.pow(t, 0.9)), length * lerp(1, 0.72, t) * (i == 0 ? 0.93 : 1), width, 0.2 + t * 1.2, c);
            }
            for (int i = 0; i < SECONDARIES[i0]; i++) {
                double t = (i + 0.6) / SECONDARIES[i0];
                double x = lerp(wx, sx, t);
                double y = t < 0.5 ? lerp(wy, ey, t * 2) : lerp(ey, 0, (t - 0.5) * 2);
                plume(x, y, lerp(-76, -98, t), length * lerp(0.7, 0.4, t), width * 1.05, 1.5 + t * 0.6, c);
            }
            int n = PRIMARIES[i0] + SECONDARIES[i0];
            for (int row = 0; row < 2; row++) {
                double part = row == 0 ? 0.42 : 0.24;
                double z = row == 0 ? 2.3 : 3;
                for (int i = 0; i < n; i++) {
                    double t = i / (double) (n - 1);
                    double x;
                    double y;
                    double angle;
                    if (t < 0.35) {
                        double q = t / 0.35;
                        x = wx - q;
                        y = wy;
                        angle = lerp(18, -70, q);
                    } else {
                        double q = (t - 0.35) / 0.65;
                        x = lerp(wx, sx + 1, q);
                        y = q < 0.5 ? lerp(wy, ey, q * 2) : lerp(ey, 0, (q - 0.5) * 2);
                        angle = lerp(-74, -96, q);
                    }
                    double l = length * part * (t < 0.35 ? 1 : 0.85);
                    double dx = Math.cos(Math.toRadians(angle)) * l;
                    double dy = Math.sin(Math.toRadians(angle)) * l;
                    bar(x, y, x + dx * 0.7, y + dy * 0.7, width, 0.6, z, mix(c[0], c[1], 0.12f + random.nextFloat() * 0.12f), false);
                    bar(x + dx * 0.7, y + dy * 0.7, x + dx, y + dy, width * 0.75, 0.6, z, mix(c[1], c[2], row == 1 ? 0.12f : 0.3f), false);
                }
            }
            double thick = 1.4 + stage * 0.35;
            bar(0, -1, ex, ey, thick, thick * 1.1, 2.6, 0xFFFDF6, false);
            bar(ex, ey, wx, wy, thick, thick * 1.1, 2.6, 0xFFFDF6, false);
            if (stage >= 3) {
                for (double[] p : new double[][] {{ex, ey}, {wx, wy}}) {
                    bar(p[0] - thick * 0.6, p[1], p[0] + thick * 0.6, p[1], thick * 1.2, thick * 1.6, 2.6, stage > 3 ? 0xFFC04A : 0xD9A03C, stage > 3);
                }
                center(0, -2.5, 0, 2.5, 5, 1.2, 0.6, 0xD9A03C, false);
                center(0, -1.4, 0, 1.4, 2.6, 1.8, 0.8, stage > 3 ? 0xFFA24A : 0xFFF0C0, stage > 3);
            }
            if (stage >= 4) {
                bar(ex, ey + thick * 0.55, wx, wy + thick * 0.55, 0.5, 1, 3.2, 0xFFC65A, true);
                bar(0, -1 + thick * 0.55, ex, ey + thick * 0.55, 0.5, 1, 3.2, 0xFFC65A, true);
            }
        }

        private void plume(double x, double y, double degrees, double length, double width, double z, int[] c) {
            double dx = Math.cos(Math.toRadians(degrees)) * length;
            double dy = Math.sin(Math.toRadians(degrees)) * length;
            int n = Math.max(3, (int) Math.round(length / 4));
            double glowFrom = stage == 5 ? 0.68 : stage == 4 ? 0.82 : 2;
            for (int i = 0; i < n; i++) {
                double u = i / (double) n;
                double v = (i + 1) / (double) n;
                double w = width * (u < 0.15 ? 0.75 : v > 0.99 ? 0.55 : v > 0.8 ? 0.85 : 1);
                float tip = (float) ((u - 0.45) * 1.9);
                float jitter = (random.nextFloat() - 0.5f) * 0.06f;
                boolean glow = u > glowFrom;
                int color = glow ? mix(0xFFB42E, 0xFF7A14, (float) ((u - 0.6) * 2)) : tip > 0 ? mix(c[1], c[2], tip + jitter) : mix(c[0], c[1], (float) u * 1.4f + jitter);
                bar(x + dx * u, y + dy * u, x + dx * v, y + dy * v, w, 0.55, z - u * 0.6, color, glow);
            }
            bar(x, y, x + dx * 0.8, y + dy * 0.8, 0.45, 0.8, z, mix(c[1], c[2], 0.5f), false);
        }

        // ------------------------------------------------------------ Sterne

        private static final int[] RAINBOW = {0x7AF7FF, 0x6CC3FF, 0x8F8BFF, 0xC57BFF, 0xFF8BDC};
        private static final int[] SHARDS = {3, 5, 7, 8, 10};
        private static final double[] RADIUS = {5, 9, 13, 17, 21};
        private static final double[] SHARD_LENGTH = {5, 10, 16, 23, 30};
        private static final double[] SHARD_WIDTH = {1.7, 2.3, 3, 3.6, 4.2};
        private static final int[] INNER = {0, 0, 0, 5, 8};
        private static final double[][] CUT = {{0, 0.1, 0.4}, {0.1, 0.24, 0.75}, {0.24, 0.62, 1}, {0.62, 0.82, 0.7}, {0.82, 1, 0.36}};

        private static int rainbow(double t) {
            double q = Math.clamp(t, 0, 0.999) * 4;
            return mix(RAINBOW[(int) q], RAINBOW[(int) q + 1], (float) (q - (int) q));
        }

        private void star() {
            int i0 = stage - 1;
            int n = SHARDS[i0];
            double r = RADIUS[i0];
            double[][] points = new double[n][];
            for (int i = 0; i < n; i++) {
                double t = i / (double) (n - 1);
                double degrees = lerp(38, -68, t);
                double angle = Math.toRadians(degrees);
                double out = r * lerp(1, 0.62, t);
                double x = 3 + Math.cos(angle) * out * 0.95;
                double y = 1 + Math.sin(angle) * out * 0.75 + r * 0.18;
                points[i] = new double[] {x, y};
                shard(x, y, degrees - 4, SHARD_LENGTH[i0] * lerp(1, 0.62, Math.abs(t - 0.12) * 1.1), SHARD_WIDTH[i0], 0.5 + t, rainbow(t));
            }
            for (int i = 0; i < INNER[i0]; i++) {
                double t = (i + 0.5) / INNER[i0];
                double degrees = lerp(36, -64, t);
                double angle = Math.toRadians(degrees);
                shard(3 + Math.cos(angle) * r * 0.52, 1 + Math.sin(angle) * r * 0.52 * 0.8 + r * 0.12, degrees, SHARD_LENGTH[i0] * 0.32, SHARD_WIDTH[i0] * 0.62, 2.6, rainbow(1 - t * 0.8));
            }
            for (int i = 0; i + 1 < n && stage > 1; i++) {
                bar(points[i][0], points[i][1], points[i + 1][0], points[i + 1][1], 0.4, 0.4, 1, 0xBFEFFF, true);
            }
            for (double[] p : points) {
                bar(p[0] - 0.6, p[1], p[0] + 0.6, p[1], 1.2, 1.2, 1, 0xFFFFFF, true);
            }
            if (stage > 2) {
                double ring = stage * 1.35;
                int pieces = 24;
                for (int i = 0; i < pieces; i++) {
                    double a = Math.PI * 2 * i / pieces;
                    double b = Math.PI * 2 * (i + 1) / pieces;
                    center(Math.cos(a) * ring, 1 + Math.sin(a) * ring, Math.cos(b) * ring, 1 + Math.sin(b) * ring, 0.6, 0.6, 1.6, 0xAEF0FF, true);
                }
                for (int i = 0; i < 4; i++) {
                    double a = Math.PI / 2 * i;
                    center(Math.cos(a) * (ring - 1.6), 1 + Math.sin(a) * (ring - 1.6), Math.cos(a) * (ring + 1.6), 1 + Math.sin(a) * (ring + 1.6), 1, 1, 1.6, 0xFFFFFF, true);
                }
            }
        }

        private void shard(double x, double y, double degrees, double length, double width, double z, int color) {
            double dx = Math.cos(Math.toRadians(degrees)) * length;
            double dy = Math.sin(Math.toRadians(degrees)) * length;
            for (double[] cut : CUT) {
                int c = mix(mix(color, 0x16205A, 0.45f), color, (float) (0.35 + cut[0]));
                bar(x + dx * cut[0], y + dy * cut[0], x + dx * cut[1], y + dy * cut[1], width * cut[2], width * cut[2] * 0.6, z, c, true);
            }
            bar(x + dx * 0.2, y + dy * 0.2, x + dx * 0.8, y + dy * 0.8, width * 0.3, width * 0.72, z, 0xE6FDFF, true);
        }

        // ------------------------------------------------------------ Technik: weiße Platten, Lichtkanten, Hartlicht

        private static final int WHITE = 0xF7FAFC;
        private static final int PALE = 0xDCE4EA;
        private static final int STEEL = 0x8796A3;
        private static final int SHADE = 0x3B4752;
        private static final int CYAN = 0x2FD8F5;
        private static final int LIGHT = 0xC8F7FF;
        private static final double[][] BOOM = {{3, 2, 2, 1}, {5, 4, 5, 2}, {8, 6, 8, 3}, {10, 8, 12, 3}, {12, 10, 16, 4}};
        private static final int[] BLADES = {2, 3, 4, 5, 6};
        private static final double[] BLADE_LENGTH = {7, 13, 20, 28, 37};
        private static final double[] BLADE_WIDTH = {2.6, 3.3, 4.2, 5, 5.8};

        private void tech() {
            int i0 = stage - 1;
            double[] boom = BOOM[i0];
            double ex = 2 + boom[0];
            double ey = boom[1];
            double wx = ex + boom[2];
            double wy = ey + boom[3];
            int n = BLADES[i0];
            for (int i = 0; i < n; i++) {
                double t = i / (double) (n - 1);
                double x = lerp(wx, 3.5, t);
                double y = x > ex ? lerp(ey, wy, (x - ex) / (wx - ex)) : lerp(0, ey, (x - 2) / (ex - 2));
                blade(x, y, lerp(20, -84, Math.pow(t, 0.85)), BLADE_LENGTH[i0] * lerp(1, 0.48, t), BLADE_WIDTH[i0] * lerp(1, 0.85, t), 0.4 + t * 1.4);
            }
            double thick = 1.3 + stage * 0.35;
            strut(1, -0.5, ex, ey, thick);
            strut(ex, ey, wx, wy, thick);
            for (double[] joint : new double[][] {{ex, ey}, {wx, wy}}) {
                double w = thick * 1.35;
                bar(joint[0] - w / 2, joint[1], joint[0] + w / 2, joint[1], w, w * 1.15, 2.4, STEEL, false);
                bar(joint[0] - w / 4, joint[1], joint[0] + w / 4, joint[1], w * 0.5, w * 1.35, 2.4, CYAN, true);
            }
            jet(ex, ey - thick * 0.8, 3.2, thick * 0.8);
            if (stage > 2) {
                jet((ex + wx) / 2, (ey + wy) / 2 - thick * 0.8, 3.2, thick * 0.75);
            }
            // Rückenplatte
            double w = 3.6 + stage * 0.35;
            center(0, -3.6, 0, 3.6, w, 1.4, 0.7, WHITE, false);
            center(0, 2.2, 0, 4.3, w * 0.66, 1.2, 0.7, PALE, false);
            center(0, -3.2, 0, -1.8, w * 1.12, 1.1, 0.7, STEEL, false);
            center(-w / 2, -2.9, -w / 2, 2.9, 0.35, 1, 1, CYAN, true);
            center(w / 2, -2.9, w / 2, 2.9, 0.35, 1, 1, CYAN, true);
            center(0, -0.9, 0, 0.9, 1.8, 2, 0.9, SHADE, false);
            center(0, -0.6, 0, 0.6, 1.2, 2.3, 0.95, stage > 3 ? LIGHT : CYAN, true);
        }

        private void strut(double x0, double y0, double x1, double y1, double thick) {
            bar(x0, y0, x1, y1, thick, thick, 2.4, WHITE, false);
            bar(x0, y0, x1, y1, thick * 0.45, thick * 1.12, 2.4, PALE, false);
            bar(lerp(x0, x1, 0.15), lerp(y0, y1, 0.15) + thick * 0.55, lerp(x0, x1, 0.85), lerp(y0, y1, 0.85) + thick * 0.55, 0.4, 0.7, 2.4, CYAN, true);
        }

        /** Eine kantige Platte mit Lichtkante. Hinter einer Fuge folgt eine zweite, davor schwebt ein Stück Hartlicht. */
        private void blade(double x, double y, double degrees, double length, double width, double z) {
            double ux = Math.cos(Math.toRadians(degrees));
            double uy = Math.sin(Math.toRadians(degrees));
            // Die Kante, die im Wind liegt
            double ex = -uy * width * 0.5;
            double ey = ux * width * 0.5;
            piece(x, y, ux, uy, length, 0, 0.1, 0, 0, width * 0.55, 0.9, z, STEEL, false);
            piece(x, y, ux, uy, length, 0.08, 0.5, 0, 0, width, 0.7, z, WHITE, false);
            piece(x, y, ux, uy, length, 0.14, 0.42, -ex * 0.25, -ey * 0.25, width * 0.4, 1, z, PALE, false);
            piece(x, y, ux, uy, length, 0.53, 0.72, 0, 0, width * 0.86, 0.6, z, WHITE, false);
            piece(x, y, ux, uy, length, 0.72, 0.8, ex * 0.2, ey * 0.2, width * 0.62, 0.55, z, PALE, false);
            piece(x, y, ux, uy, length, 0.5, 0.53, 0, 0, width * 0.7, 0.45, z, CYAN, true);
            piece(x, y, ux, uy, length, 0.08, 0.5, ex, ey, 0.45, 0.8, z, CYAN, true);
            piece(x, y, ux, uy, length, 0.53, 0.76, ex * 0.86, ey * 0.86, 0.4, 0.7, z, CYAN, true);
            if (stage > 1) {
                piece(x, y, ux, uy, length, 0.83, 0.94, ex * 0.15, ey * 0.15, width * 0.5, 0.35, z, CYAN, true);
                piece(x, y, ux, uy, length, 0.94, 1, ex * 0.3, ey * 0.3, width * 0.24, 0.35, z, LIGHT, true);
            }
            if (stage > 3) {
                // Schmale Splitter aus Hartlicht zwischen den Platten
                piece(x, y, ux, uy, length, 0.4, 0.62, -ex * 1.5, -ey * 1.5, width * 0.16, 0.3, z - 0.4, CYAN, true);
                piece(x, y, ux, uy, length, 0.66, 0.78, -ex * 1.4, -ey * 1.4, width * 0.12, 0.3, z - 0.4, LIGHT, true);
            }
        }

        private void piece(double x, double y, double ux, double uy, double length, double from, double to, double sx, double sy, double width, double depth, double z, int color, boolean glow) {
            bar(x + ux * length * from + sx, y + uy * length * from + sy, x + ux * length * to + sx, y + uy * length * to + sy, width, depth, z, color, glow);
        }

        private void jet(double x, double y, double z, double width) {
            bar(x, y + width * 0.6, x, y - width * 0.35, width * 1.25, width * 1.25, z, SHADE, false);
            bar(x, y - width * 0.3, x, y - width * 0.45, width * 0.9, width * 0.9, z, CYAN, true);
            jets.add(new float[] {(float) x, (float) (y - width * 0.45), (float) z, (float) width});
        }

        // ------------------------------------------------------------ Lebend. Die Haut dazu malt tools/assets.py mit denselben Maßen.

        private static final double[] SCALE = {0.17, 0.34, 0.56, 0.8, 1.05};
        private static final double[][] TIPS = {{62, 20}, {60, -4}, {48, -24}, {31, -33}, {15, -32}};
        private static final int[][] FINGERS = {{0, 2, 4}, {0, 1, 3, 4}, {0, 1, 2, 3, 4}, {0, 1, 2, 3, 4}, {0, 1, 2, 3, 4}};

        private void living() {
            double s = SCALE[stage - 1];
            double[] elbow = {15, 13};
            double[] wrist = {30, 17};
            double thick = 0.9 + stage * 0.42;
            int[] fingers = FINGERS[stage - 1];
            for (int i = 0; i < fingers.length; i++) {
                bone(i < fingers.length - 1 ? wrist : elbow, TIPS[fingers[i]], thick * 0.62, 0.9, s);
            }
            bone(new double[] {0, 0}, elbow, thick * 1.25, 1.1, s);
            bone(elbow, wrist, thick * 1.1, 1.1, s);
            for (double[] joint : new double[][] {elbow, wrist}) {
                double w = thick * (joint == elbow ? 1.35 : 1.45);
                double x = 2 + joint[0] * s;
                double y = joint[1] * s;
                bar(x - w / 2, y, x + w / 2, y, w, w * 1.25, 1.1, stage > 2 ? 0xFF6A12 : 0x1B1C21, stage > 2);
            }
            if (stage > 2) {
                double x = 2 + wrist[0] * s;
                double y = wrist[1] * s;
                bar(x, y, x + s * 1.5, y + s * 7, thick * 0.6, thick * 0.6, 1.2, 0xF4F4F6, false);
                bar(x + s * 1.5, y + s * 7, x + s * 4, y + s * 10, thick * 0.38, thick * 0.38, 1.2, 0xFF7414, true);
            }
            double w = stage > 1 ? 7 : 4;
            center(0, -3.5, 0, 3.5, w, 1.2, 0.5, 0x24252B, false);
            center(-w / 2 + 0.1, -3.6, -w / 2 + 0.1, 3.6, 1, 1.6, 0.6, 0xF3F3F6, false);
            center(w / 2 - 0.1, -3.6, w / 2 - 0.1, 3.6, 1, 1.6, 0.6, 0xF3F3F6, false);
            membrane = new float[] {(float) (64 * s), (float) (60 * s), (float) (36 * s)};
        }

        private void bone(double[] from, double[] to, double width, double z, double s) {
            double x0 = 2 + from[0] * s;
            double y0 = from[1] * s;
            double x1 = 2 + to[0] * s;
            double y1 = to[1] * s;
            int n = Math.max(1, (int) Math.round(Math.hypot(x1 - x0, y1 - y0) / (3.5 + stage)));
            for (int i = 0; i < n; i++) {
                double u = i / (double) n;
                double v = (i + 0.8) / n;
                double e = (i + 1) / (double) n;
                double f = 1 - 0.45 * u;
                bar(lerp(x0, x1, u), lerp(y0, y1, u), lerp(x0, x1, v), lerp(y0, y1, v), width * f, width * f * 1.2, z, i % 2 == 0 ? 0xF8F8FA : 0xE9EAEE, false);
                bar(lerp(x0, x1, v - 0.03), lerp(y0, y1, v - 0.03), lerp(x0, x1, e), lerp(y0, y1, e), width * f * 0.7, width * f, z, 0x23242A, false);
            }
        }
    }
}
