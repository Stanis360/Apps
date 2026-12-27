package io.github.stanis360.sternweber.client;

import io.github.stanis360.sternweber.logic.Sky;
import io.github.stanis360.sternweber.logic.Star;
import java.util.Arrays;

/** Das Stück Nachthimmel hinter den Sternen. Es wächst mit den Sternen und nimmt ihre Farben an. Welt und Menü zeigen dasselbe Bild. */
final class Cloth {
    /** Bildpunkte je Zelle der Himmelskarte und Rand um das Raster in Zellen. */
    static final int DETAIL = 4;
    static final int MARGIN = 2;
    static final int WIDTH = (Sky.WIDTH - 1 + 2 * MARGIN) * DETAIL;
    static final int HEIGHT = (Sky.HEIGHT - 1 + 2 * MARGIN) * DETAIL;
    private static final int NIGHT = 0x0B0F2A;
    private static final int NIGHT_LIGHT = 0x18204F;
    private static final int[] NEBULA = {0x2F6F8F, 0x7A3F86, 0x9A5B3C, 0x3F7F5F};

    final int[] pixels = new int[WIDTH * HEIGHT];
    /** Farben an den Ecken der Bildpunkte, damit das Tuch in der Welt weich verläuft. */
    final int[] corners = new int[(WIDTH + 1) * (HEIGHT + 1)];
    private int[] stars = {};
    private int[] links = {};
    private int origin = -1;

    /** Rechnet nur neu, wenn sich der Himmel geändert hat. */
    void update(Sky sky, int newOrigin) {
        int[] newStars = sky.starsToInts();
        int[] newLinks = sky.linksToInts();
        if (newOrigin == origin && Arrays.equals(newStars, stars) && Arrays.equals(newLinks, links)) {
            return;
        }
        stars = newStars;
        links = newLinks;
        origin = newOrigin;
        double full = Math.min(1, sky.stars().size() / 14.0 + newOrigin * 0.1);
        for (int py = 0; py < HEIGHT; py++) {
            for (int px = 0; px < WIDTH; px++) {
                pixels[py * WIDTH + px] = pixel(sky, px, py, full);
            }
        }
        for (int i = 0; i < corners.length; i++) {
            corners[i] = corner(i % (WIDTH + 1), i / (WIDTH + 1));
        }
    }

    /** Mittel der bis zu vier Bildpunkte um eine Ecke. Durchsichtige zählen bei der Farbe entsprechend weniger. */
    private int corner(int x, int y) {
        int alpha = 0;
        int red = 0;
        int green = 0;
        int blue = 0;
        for (int py = Math.max(0, y - 1); py <= Math.min(HEIGHT - 1, y); py++) {
            for (int px = Math.max(0, x - 1); px <= Math.min(WIDTH - 1, x); px++) {
                int pixel = pixels[py * WIDTH + px];
                int a = pixel >>> 24;
                alpha += a;
                red += (pixel >> 16 & 255) * a;
                green += (pixel >> 8 & 255) * a;
                blue += (pixel & 255) * a;
            }
        }
        return alpha == 0 ? 0 : alpha / 4 << 24 | red / alpha << 16 | green / alpha << 8 | blue / alpha;
    }

    static double gridX(double px) {
        return px / DETAIL - MARGIN;
    }

    private int pixel(Sky sky, int px, int py, double full) {
        double x = gridX(px + 0.5);
        double y = gridX(py + 0.5);
        double dx = (x - (Sky.WIDTH - 1) / 2.0) / (Sky.WIDTH / 2.0 + 0.9);
        double dy = (y - (Sky.HEIGHT - 1) / 2.0) / (Sky.HEIGHT / 2.0 + 0.9);
        double rough = noise(px * 0.16, py * 0.16) * 0.5 + noise(px * 0.45 + 9, py * 0.45) * 0.25;
        double cover = full - Math.pow(dx * dx + dy * dy, 0.9) - 0.12 + rough * 0.5 * full;
        double red = 0;
        double green = 0;
        double blue = 0;
        for (Star star : sky.stars()) {
            double d = Math.hypot(star.x() - x, star.y() - y);
            cover = Math.max(cover, 0.62 - d * 0.36 + rough * 0.3);
            double tint = Math.max(0, 1 - d / 2.6);
            tint *= tint * (0.42 + 0.02 * star.size()) * (0.75 + 0.5 * rough);
            red += (star.color().rgb >> 16 & 255) * tint;
            green += (star.color().rgb >> 8 & 255) * tint;
            blue += (star.color().rgb & 255) * tint;
        }
        for (int[] link : sky.links()) {
            double d = distance(x, y, link[0] % Sky.WIDTH, link[0] / Sky.WIDTH, link[1] % Sky.WIDTH, link[1] / Sky.WIDTH);
            cover = Math.max(cover, 0.45 - d * 0.42 + rough * 0.3);
        }
        if (cover <= 0) {
            return 0;
        }
        int base = Draw.mix(NIGHT, NIGHT_LIGHT, (float) Math.clamp(0.5 + rough * 0.8, 0, 1));
        if (origin > 0) {
            double band = Math.abs(dx * 0.55 + dy * 0.85 + noise(px * 0.09 + 30, py * 0.09) * 0.4);
            float strength = (float) (Math.max(0, 0.5 - band) * Math.min(1.1, 0.5 + 0.12 * origin));
            int hue = NEBULA[Math.floorMod((int) Math.floor(noise(px * 0.05 + 70, py * 0.05) * 2 + 2), NEBULA.length)];
            base = Draw.mix(base, hue, Math.min(0.75f, strength * (1.3f + (float) rough)));
        }
        int r = (int) Math.min(255, (base >> 16 & 255) + red);
        int g = (int) Math.min(255, (base >> 8 & 255) + green);
        int b = (int) Math.min(255, (base & 255) + blue);
        double soft = Math.min(1, cover / 0.3);
        int alpha = (int) (240 * soft * soft * (3 - 2 * soft));
        return alpha << 24 | r << 16 | g << 8 | b;
    }

    /** Helligkeit eines kleinen Hintergrundsterns in diesem Bildpunkt, meistens 0. */
    static int glint(int index) {
        int hash = hash(index % WIDTH, index / WIDTH);
        return hash % 29 == 0 ? 90 + hash / 29 % 160 : 0;
    }

    private static double distance(double x, double y, double ax, double ay, double bx, double by) {
        double lx = bx - ax;
        double ly = by - ay;
        double t = Math.clamp(((x - ax) * lx + (y - ay) * ly) / (lx * lx + ly * ly), 0, 1);
        return Math.hypot(ax + lx * t - x, ay + ly * t - y);
    }

    private static int hash(int x, int y) {
        int h = x * 374761393 + y * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return (h ^ h >>> 16) & 0x7FFFFFFF;
    }

    /** Weiches Rauschen von -1 bis 1. */
    private static double noise(double x, double y) {
        int ix = (int) Math.floor(x);
        int iy = (int) Math.floor(y);
        double fx = x - ix;
        double fy = y - iy;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        double top = value(ix, iy) * (1 - fx) + value(ix + 1, iy) * fx;
        double bottom = value(ix, iy + 1) * (1 - fx) + value(ix + 1, iy + 1) * fx;
        return top * (1 - fy) + bottom * fy;
    }

    private static double value(int x, int y) {
        return hash(x, y) / (double) 0x7FFFFFFF * 2 - 1;
    }
}
