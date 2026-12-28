package io.github.stanis360.leerenwerk.leben;

import static io.github.stanis360.leerenwerk.leben.Leben.Art.ABGAS;
import static io.github.stanis360.leerenwerk.leben.Leben.Art.BLASE;
import static io.github.stanis360.leerenwerk.leben.Leben.Art.BLATT;
import static io.github.stanis360.leerenwerk.leben.Leben.Art.BLITZ;
import static io.github.stanis360.leerenwerk.leben.Leben.Art.DAMPF;
import static io.github.stanis360.leerenwerk.leben.Leben.Art.FUNKE;
import static io.github.stanis360.leerenwerk.leben.Leben.Art.NEBEL;
import static io.github.stanis360.leerenwerk.leben.Leben.Art.SCHIMMER;
import static io.github.stanis360.leerenwerk.leben.Leben.Art.SOG;
import static io.github.stanis360.leerenwerk.leben.Leben.Art.STAUB;

import io.github.stanis360.leerenwerk.maschine.MaschinenBE;
import io.github.stanis360.leerenwerk.maschine.MaschinenBlock;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Was aus laufenden Maschinen steigt, spritzt und tropft. Die Stellen gehören zu den Modellen in tools/bild_maschinen.py, 16 Einheiten sind ein Block, vorn ist +z. */
public final class Regung {
    @FunctionalInterface
    private interface Bild {
        void zeigen(Stelle s);
    }

    private static final int WEISS = 0xF4F9FC;
    private static final int GLUT = 0xFFB040;
    private static final int CYAN = 0x6FE6FF;
    private static final int VIOLETT = 0xA97BFF;
    private static final int GRUEN = 0x7CF08C;
    private static final Map<String, Bild> BILDER = new HashMap<>();
    private static final Map<Item, Integer> FARBEN = new IdentityHashMap<>();
    private static long letzterBlitz;

    static {
        // Zerlegen
        BILDER.put("brecher", s -> {
            s.viele(STAUB, s.stoff, 5, 3, 13.5, 3, 13, 15.5, 13, 0.02, 0.035);
            s.viele(STAUB, s.stoff, 3, 4, 5, 13.5, 12, 9, 15, 0.012, 0.01);
        });
        BILDER.put("muehle", s -> s.viele(STAUB, s.stoff, 7, 4, 5, 13, 12, 6, 15.5, 0.018, 0.02));
        BILDER.put("magnetabscheider", s -> {
            s.viele(STAUB, s.stoff, 3, 3, 6.4, 4, 13, 7.2, 12, 0.01, 0.012);
            s.viele(SCHIMMER, CYAN, 1, 2, 7, 6, 14, 7.6, 12, 0.004, 0);
        });
        BILDER.put("saeurebad", s -> {
            s.viele(BLASE, 0xE4F07A, 3, 3, 7.7, 3, 13, 7.9, 13, 0.002, 0.008);
            s.viele(DAMPF, 0xE6EDB4, 2, 3, 8.5, 3, 13, 9, 13, 0.004, 0.012);
        });
        BILDER.put("zentrifuge", s -> s.rund(STAUB, s.stoff, 5, 8, 8.8, 8, 6.8, 0.05));
        // Schmelzen
        BILDER.put("lichtbogenofen", s -> {
            for (int x : new int[] {5, 8, 11}) {
                s.viele(BLITZ, 0xDDF3FF, 1, x - 0.6, 6.8, 10.4, x + 0.6, 8.8, 11, 0, 0);
            }
            s.viele(FUNKE, GLUT, 4, 4.5, 6.4, 12, 11.5, 7, 14, 0.05, 0.11);
            s.viele(ABGAS, 0xB9B4AE, 2, 5, 18.4, 8, 11, 18.8, 10, 0.004, 0.015);
            if (s.zufall.nextInt(3) == 0) {
                blitzton(s);
            }
        });
        BILDER.put("legierungsofen", s -> {
            s.viele(ABGAS, 0xA9A6A2, 2, 3.8, 15.6, 1.8, 5.2, 16, 3.2, 0.003, 0.018);
            s.viele(ABGAS, 0xA9A6A2, 2, 10.8, 15.6, 1.8, 12.2, 16, 3.2, 0.003, 0.018);
            s.viele(FUNKE, GLUT, 2, 2.5, 15.8, 8, 5.5, 16, 11, 0.025, 0.1);
            s.viele(FUNKE, GLUT, 2, 10.5, 15.8, 8, 13.5, 16, 11, 0.025, 0.1);
        });
        BILDER.put("giesserei", s -> {
            s.viele(FUNKE, 0xFFD070, 5, 7.4, 5.8, 12.6, 8.6, 6.2, 13.6, 0.06, 0.1);
            s.viele(DAMPF, 0xF2E6DA, 2, 3, 6, 10.5, 13, 6.4, 15, 0.004, 0.014);
        });
        BILDER.put("walzwerk", s -> {
            s.viele(FUNKE, GLUT, 3, 4, 8.6, 4, 5, 9.6, 14, 0.05, 0.05);
            s.viele(DAMPF, WEISS, 1, 1, 9.6, 5, 4, 10, 11, 0.003, 0.014);
        });
        BILDER.put("drahtzieher", s -> s.viele(FUNKE, 0xFFC890, 3, 8, 10.6, 11.2, 8.6, 11.4, 11.6, 0.035, 0.03));
        // Chemie
        BILDER.put("mischreaktor", s -> {
            s.viele(DAMPF, WEISS, 3, 7, 16.2, 7, 9, 16.6, 9, 0.004, 0.018);
            s.viele(DAMPF, WEISS, 1, 1.2, 13.6, 1, 2.6, 14, 2.6, 0.006, 0.008);
        });
        BILDER.put("trennsaeule", s -> {
            s.viele(DAMPF, WEISS, 5, 4.2, 20.4, 6, 6.2, 20.8, 8, 0.005, 0.022);
            s.viele(DAMPF, WEISS, 1, 12, 17.4, 4, 13.2, 17.6, 5, 0.004, 0.01);
        });
        BILDER.put("elektrolysebad", s -> {
            s.viele(BLASE, 0xCFF4FF, 8, 2, 9.6, 2, 14, 10.4, 14, 0.002, 0.014);
            s.viele(DAMPF, WEISS, 1, 3, 12.5, 3, 13, 13, 13, 0.003, 0.01);
        });
        BILDER.put("kristallzuechter", s -> {
            s.viele(SCHIMMER, CYAN, 2, 4, 6, 4, 12, 12.4, 12, 0, 0.003);
            s.viele(SCHIMMER, 0xE9DCFF, 1, 4, 6, 4, 12, 10, 12, 0, 0.003);
        });
        BILDER.put("gasverfluessiger", s -> {
            s.viele(NEBEL, 0xE2F3FF, 6, 1, 8, 15.4, 15, 9.4, 16.6, 0.008, -0.004);
            s.viele(DAMPF, WEISS, 1, 14.4, 12.6, 12, 15.6, 13, 13, 0.003, 0.012);
        });
        // Elektronik
        BILDER.put("waferschneider", s -> s.viele(FUNKE, 0xE8F6FF, 4, 9, 6, 12, 9.6, 7, 14.6, 0.045, 0.05));
        BILDER.put("lithograf", s -> s.viele(SCHIMMER, 0xC79CFF, 2, 6, 6.6, 8, 10, 8, 13, 0, 0.002));
        BILDER.put("bestuecker", s -> {
            s.viele(DAMPF, 0xE4E8EC, 1, 5, 7, 7, 11, 7.4, 11, 0.002, 0.01);
            s.viele(SCHIMMER, CYAN, 1, 5, 7, 7, 11, 7.4, 11, 0, 0.004);
        });
        BILDER.put("chipfertigung", s -> {
            s.viele(FUNKE, GLUT, 2, 4, 7, 11, 12, 7.4, 12.4, 0.02, 0.04);
            s.viele(DAMPF, 0xE4E8EC, 1, 4, 7, 11, 12, 8, 13, 0.002, 0.008);
        });
        BILDER.put("pruefstand", s -> {
            s.viele(BLITZ, CYAN, 1, 7.4, 8, 11.4, 8.6, 8.6, 12.4, 0, 0);
            s.viele(SCHIMMER, GRUEN, 1, 5, 7.6, 9, 11, 8.4, 14, 0, 0.003);
        });
        // Hochtechnik
        BILDER.put("laserschneider", s -> {
            s.viele(FUNKE, 0xFFC27A, 6, 7.6, 7.5, 8.2, 8.4, 7.8, 9, 0.07, 0.09);
            s.viele(SCHIMMER, 0xFF8A80, 1, 7.6, 7.6, 8.4, 8.4, 8, 9.2, 0, 0);
            s.viele(ABGAS, 0xC9CDD1, 1, 7.4, 8, 8, 8.6, 8.4, 9, 0.003, 0.012);
        });
        BILDER.put("vakuumkammer", s -> {
            s.viele(SCHIMMER, VIOLETT, 1, 5.5, 7, 15.2, 10.5, 12, 15.6, 0, 0);
            s.viele(NEBEL, WEISS, 1, 12, 15.6, 3, 13.4, 16, 8, 0.006, 0.004);
        });
        BILDER.put("kaeltekammer", s -> {
            s.rund(NEBEL, 0xE2F3FF, 5, 8, 4, 8, 6.6, 0.012);
            s.viele(NEBEL, 0xE2F3FF, 2, 4, 12.4, 4, 12, 13.4, 12, 0.01, 0);
        });
        BILDER.put("teilchenring", s -> {
            for (int i = 0; i < 3; i++) {
                double w = s.zufall.nextDouble() * Math.PI * 2;
                s.an(SCHIMMER, i == 0 ? 0xFF7AF0 : CYAN, 8 + 5.6 * Math.cos(w), 9.2 + 5.6 * Math.sin(w), s.zufall.nextBoolean() ? 10.8 : 5.2, -Math.sin(w) * 0.03, Math.cos(w) * 0.03, 0);
            }
            s.viele(BLITZ, 0xE0B8FF, 1, 6.8, 8, 9, 9.2, 10.4, 10.2, 0, 0);
        });
        BILDER.put("materiedrucker", s -> {
            s.viele(SCHIMMER, VIOLETT, 3, 5, 7.8, 5, 11, 10.4, 11, 0, 0.004);
            s.viele(SCHIMMER, CYAN, 1, 5, 4.8, 11, 11, 10, 12, 0, 0.004);
        });
        // Leben
        BILDER.put("pflanzenkammer", s -> {
            s.viele(BLATT, 0x7CC95A, 2, 2, 9, 2, 14, 12.4, 14, 0.004, 0);
            s.viele(SCHIMMER, 0xD9F7A8, 1, 2, 6, 2, 14, 12, 14, 0, 0.003);
        });
        BILDER.put("baumkammer", s -> s.viele(BLATT, 0x5FAE45, 4, 2.6, 7, 2.6, 13.4, 12, 13.4, 0.004, 0));
        BILDER.put("naehrstoffmischer", s -> {
            s.viele(BLASE, 0x9CF0A4, 3, 2.4, 6, 9.6, 5.8, 9, 9.9, 0.001, 0.012);
            s.viele(BLASE, 0xD9B27A, 3, 10.2, 6, 9.6, 13.6, 9, 9.9, 0.001, 0.012);
        });
        BILDER.put("zelltank", s -> s.viele(BLASE, 0xA8F5B4, 6, 3.6, 5, 11, 12.4, 9.4, 13.2, 0.001, 0.015));
        BILDER.put("beutesimulator", s -> {
            s.viele(BLITZ, 0xFF9A90, 1, 2.4, 18.6, 1.8, 3.6, 19.4, 2.8, 0, 0);
            s.viele(BLITZ, 0xFF9A90, 1, 12.4, 18.6, 1.8, 13.6, 19.4, 2.8, 0, 0);
            s.viele(SCHIMMER, 0xFF7A70, 1, 4, 5, 14.8, 12, 12, 15.4, 0, 0.003);
        });
        // Anlagen
        BILDER.put("leerenbohrer", s -> {
            s.sog(VIOLETT, 5, 8, 3, 8, 14, -22);
            s.viele(FUNKE, GLUT, 2, 6, -1, 6, 10, 0, 10, 0.05, 0.02);
            s.viele(STAUB, 0x9A8F86, 3, 4.5, 4.4, 4.5, 11.5, 5, 11.5, 0.012, 0.02);
        });
        BILDER.put("magnetkran", s -> {
            s.sog(CYAN, 2, 8, 0, 8, 10, -18);
            s.viele(BLITZ, CYAN, 1, 6, -2, 6, 10, -0.5, 10, 0, 0);
        });
        BILDER.put("nebelfaenger", s -> {
            s.viele(NEBEL, 0xC9BCEB, 3, 2, 9, 2, 14, 15, 14, 0.006, -0.002);
            s.viele(BLASE, 0xA9E4FF, 1, 2, 4.4, 2, 14, 4.8, 14, 0, 0.002);
        });
        BILDER.put("schwungrad", s -> {
            s.viele(FUNKE, 0xFFD9A0, 2, 5, 14.6, 6, 11, 15.4, 10, 0.03, 0.05);
            s.viele(ABGAS, 0x8F8A85, 1, 1, 11, 1.6, 2, 11.4, 3.4, 0.002, 0.018);
            s.viele(ABGAS, 0x8F8A85, 1, 14, 11, 1.6, 15, 11.4, 3.4, 0.002, 0.018);
        });
        BILDER.put("spiegelturm", s -> s.viele(SCHIMMER, 0xFFE9A0, 4, 1, 4, 1, 15, 13, 15, 0.004, 0.012));
        BILDER.put("gasturbine", s -> {
            // Abgas tritt hinten aus
            for (int i = 0; i < s.zahl(9); i++) {
                s.an(ABGAS, 0xA7A9AC, s.zwischen(6, 10), s.zwischen(6, 10), -0.8, s.streu(0.008), 0.004, -0.09 - 0.05 * s.zufall.nextDouble());
            }
            s.viele(FUNKE, GLUT, 1, 6.5, 6.5, -1, 9.5, 9.5, -0.4, 0.02, 0.02);
        });
        BILDER.put("plasmakraftwerk", s -> {
            s.rund(SCHIMMER, 0xFF9AF2, 5, 8, 8, 8, 5.6, 0.02);
            s.viele(BLITZ, 0xFFC4FF, 1, 4, 6.6, 4, 12, 11, 12, 0, 0);
        });
        BILDER.put("weltmaschine", s -> {
            s.viele(SCHIMMER, VIOLETT, 4, -4, -2, -4, 20, 18, 20, 0.004, 0.01);
            s.sog(0xE7D8FF, 3, 8, 8, 8, 22, 6);
        });
        BILDER.put("erdwaerme", s -> {
            s.viele(DAMPF, WEISS, 6, 2.8, 18.2, 2.2, 4.2, 18.6, 3.6, 0.005, 0.03);
            s.viele(DAMPF, WEISS, 6, 11.8, 18.2, 2.2, 13.2, 18.6, 3.6, 0.005, 0.03);
            s.viele(FUNKE, 0xFF7A40, 1, 6, -1, 6, 10, 0, 10, 0.02, 0.03);
        });
        BILDER.put("leerenkraftwerk", s -> {
            s.sog(VIOLETT, 6, 8, 5, 8, 13, 16);
            s.sog(CYAN, 2, 8, 5, 8, 13, 14);
            s.viele(BLITZ, 0xC9A8FF, 1, 3, 11, 3, 13, 14, 13, 0, 0);
        });
    }

    private Regung() {}

    /** Aus animateTick, also nur im Client und nur für Blöcke in der Nähe. */
    public static void zeigen(BlockState state, Level level, BlockPos pos, RandomSource zufall) {
        float anteil = state.getValue(MaschinenBlock.AKTIV) ? Einstellungen.partikel() : 0;
        Bild b = anteil <= 0 ? null : BILDER.get(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath());
        if (b != null) {
            b.zeigen(new Stelle(level, pos, state.getValue(MaschinenBlock.FACING), zufall, anteil, stoff(level, pos)));
        }
    }

    private static void blitzton(Stelle s) {
        float laut = Einstellungen.lautstaerke();
        long jetzt = s.level.getGameTime();
        // Auch zwanzig Öfen knallen nicht öfter als einer.
        if (laut > 0 && Math.abs(jetzt - letzterBlitz) > 50) {
            letzterBlitz = jetzt;
            s.level.playLocalSound(s.pos, Leben.BLITZ.get(), SoundSource.BLOCKS, 0.7f, 0.9f + 0.25f * s.zufall.nextFloat(), false);
        }
    }

    private static int stoff(Level level, BlockPos pos) {
        Item i = level.getBlockEntity(pos) instanceof MaschinenBE be ? be.gezeigterStoff() : null;
        return i == null ? 0xA8A49E : FARBEN.computeIfAbsent(i, Regung::mittel);
    }

    /** Die mittlere Farbe des Bildes, je Gegenstand nur einmal berechnet. */
    private static int mittel(Item i) {
        TextureAtlasSprite b = Minecraft.getInstance().getItemRenderer().getItemModelShaper().getItemModel(new ItemStack(i)).getParticleIcon();
        long r = 0;
        long g = 0;
        long bl = 0;
        long n = 0;
        for (int x = 0; x < b.contents().width(); x++) {
            for (int y = 0; y < b.contents().height(); y++) {
                int c = b.getPixelRGBA(0, x, y);
                if ((c >>> 24) > 100) {
                    r += c & 255;
                    g += c >> 8 & 255;
                    bl += c >> 16 & 255;
                    n++;
                }
            }
        }
        return n == 0 ? 0xA8A49E : (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (bl / n);
    }

    /** Rechnet Stellen am Modell in die Welt um, gedreht nach der Vorderseite. */
    private record Stelle(Level level, BlockPos pos, Direction vorne, RandomSource zufall, float anteil, int stoff) {
        int zahl(double n) {
            double d = n * anteil;
            return (int) d + (zufall.nextDouble() < d - (int) d ? 1 : 0);
        }

        double zwischen(double a, double b) {
            return a + (b - a) * zufall.nextDouble();
        }

        double streu(double v) {
            return (zufall.nextDouble() * 2 - 1) * v;
        }

        void an(Leben.Art art, int farbe, double x, double y, double z, double dx, double dy, double dz) {
            Direction quer = vorne.getCounterClockWise();
            double a = (x - 8) / 16;
            double b = (z - 8) / 16;
            level.addParticle(Leben.partikel(art, farbe), pos.getX() + 0.5 + a * quer.getStepX() + b * vorne.getStepX(), pos.getY() + y / 16, pos.getZ() + 0.5 + a * quer.getStepZ() + b * vorne.getStepZ(),
                    dx * quer.getStepX() + dz * vorne.getStepX(), dy, dx * quer.getStepZ() + dz * vorne.getStepZ());
        }

        /** n Stück in einem Quader, seitlich bis zu weit schnell, nach oben mit hoch */
        void viele(Leben.Art art, int farbe, double n, double x0, double y0, double z0, double x1, double y1, double z1, double weit, double hoch) {
            for (int i = zahl(n); i > 0; i--) {
                an(art, farbe, zwischen(x0, x1), zwischen(y0, y1), zwischen(z0, z1), streu(weit), hoch * (0.6 + 0.8 * zufall.nextDouble()), streu(weit));
            }
        }

        /** Ringsum nach außen */
        void rund(Leben.Art art, int farbe, double n, double x, double y, double z, double r, double schnell) {
            for (int i = zahl(n); i > 0; i--) {
                double w = zufall.nextDouble() * Math.PI * 2;
                an(art, farbe, x + r * Math.cos(w), y + streu(0.6), z + r * Math.sin(w), Math.cos(w) * schnell, streu(schnell * 0.2), Math.sin(w) * schnell);
            }
        }

        /** Von weit draußen auf einer Spirale zur Stelle hin */
        void sog(int farbe, double n, double x, double y, double z, double weit, double hoch) {
            for (int i = zahl(n); i > 0; i--) {
                double w = zufall.nextDouble() * Math.PI * 2;
                double r = weit * (0.6 + 0.4 * zufall.nextDouble()) / 16;
                an(SOG, farbe, x, y, z, Math.cos(w) * r, hoch / 16 * (0.7 + 0.6 * zufall.nextDouble()), Math.sin(w) * r);
            }
        }
    }
}
