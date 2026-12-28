package io.github.stanis360.bunkerwerk.welt;

import com.mojang.logging.LogUtils;
import io.github.stanis360.bunkerwerk.Inhalt;
import io.github.stanis360.bunkerwerk.Register;
import io.github.stanis360.bunkerwerk.anlage.Anlagen;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Baut den ganzen Bunker an seinen Ort. Bei gleichem Ort kommt immer dasselbe heraus. */
final class Bunkerbau {
    /** Einstieg der Spieler im Startraum und Blick dabei. */
    static final Vec3i EINSTIEG = new Vec3i(-22, 1, -8);
    static final float BLICK = -140;
    private static final String[] WAND = {"werkbeton", "werkbeton", "werkbeton_ziegel", "werkbeton"};
    private static final String[] ALTE_WAND = {"werkbeton", "werkbeton", "werkbeton_ziegel", "werkbeton_ziegel", "cracked_stone_bricks", "stone_bricks"};

    private Bunkerbau() {}

    static void bauen(ServerLevel l, BlockPos u) {
        long t = System.nanoTime();
        Baustelle b = new Baustelle(l, u, Direction.EAST);
        startraum(b);
        zentrum(b);
        gang(b);
        werkstatt(b.ab(5, 0, 0, Direction.EAST));
        for (Inhalt.Halle h : Inhalt.HALLEN) {
            Bunker.Lage ort = Bunker.LAGE.get(h.id());
            Hallenbau.bauen(b.ab(ort.ost() ? 5 : -5, 0, ort.platz() * Bunker.HALLE, ort.ost() ? Direction.EAST : Direction.WEST), h);
        }
        vorplatz(b);
        torraum(b);
        b.fertig();
        LogUtils.getLogger().info("Bunker gebaut in {} ms", (System.nanoTime() - t) / 1_000_000);
    }

    // ------------------------------------------------------------ Startraum: x -30..-12, z -19..-3

    private static void startraum(Baustelle b) {
        b.kasten(-31, 1, -20, -11, 7, -2, ALTE_WAND);
        b.kasten(-31, 1, -20, -11, 1, -2, "werkbeton_dunkel");
        b.kasten(-31, 0, -20, -11, 0, -2, "werkbeton_fliese", "werkbeton_fliese", "werkbeton_glatt", "werkbeton", "cobblestone");
        b.kasten(-31, 8, -20, -11, 8, -2, "werkbeton_dunkel");
        b.kasten(-30, 1, -19, -12, 7, -3, Baustelle.LUFT);
        // Fels bricht im Westen durch, dort bohrt der Tunnelbohrer
        for (int z = -16; z <= -6; z++) {
            int hoch = 7 - Math.abs(z + 11) + b.zufall.nextInt(2);
            for (int y = 1; y <= Math.min(7, Math.max(4, hoch)); y++) {
                b.misch(-31, y, z, "stone", "stone", "cobblestone", "andesite");
            }
        }
        b.haufen(-29, 1, -5, 2.4, 2, "cobblestone", "gravel", "stone", "werkbeton");
        b.haufen(-29, 1, -18, 1.8, 1.6, "cobblestone", "gravel", "stone");
        // Stellplatz Tunnelbohrer
        rahmen(b, -30, -14, -26, -8, "warnstreifen");
        b.kasten(-30, 0, -12, -28, 0, -10, "stahlboden");
        // Pfeiler und Träger
        for (int x : new int[] {-24, -18}) {
            b.kasten(x, 7, -19, x, 7, -3, "stahltraeger[axis=z]");
            b.kasten(x, 1, -20, x, 7, -20, "stahltraeger[axis=y]");
            b.kasten(x, 1, -2, x, 7, -2, "stahltraeger[axis=y]");
        }
        // Lampen: zwei Reihen, einige tot
        for (int[] p : new int[][] {{-27, -11}, {-21, -16}, {-21, -11}, {-15, -16}, {-15, -11}, {-15, -5}}) {
            b.setz(p[0], 8, p[1], "waxed_copper_bulb[lit=true]");
        }
        for (int[] p : new int[][] {{-27, -16}, {-27, -5}}) {
            b.setz(p[0], 8, p[1], "waxed_weathered_copper_bulb[lit=false]");
        }
        // Maschinen an der Nordwand
        rahmen(b, -26, -19, -20, -17, "warnstreifen");
        b.kasten(-25, 0, -19, -21, 0, -18, "stahlboden");
        maschine(b, -24, 1, -18, "brecher", Direction.SOUTH);
        maschine(b, -22, 1, -18, "lichtbogenofen", Direction.SOUTH);
        b.kasten(-23, 6, -19, -23, 6, -3, "chain[axis=z]");
        b.setz(-22, 3, -19, "lightning_rod[facing=down]");
        b.kasten(-22, 4, -19, -22, 7, -19, "lightning_rod[facing=up]");
        // Stellplatz Schwungrad, frei
        rahmen(b, -18, -19, -14, -15, "warnstreifen");
        b.kasten(-17, 0, -18, -15, 0, -16, "stahlboden");
        // Kiste und Werkzeugecke
        b.setz(-19, 1, -4, "chest[facing=north,type=right]");
        b.setz(-18, 1, -4, "chest[facing=north,type=left]");
        List<ItemStack> kiste = new ArrayList<>();
        for (Inhalt.Ware w : Inhalt.STARTKISTE) {
            kiste.add(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(w.item())), w.anzahl()));
        }
        b.fuellen(-19, 1, -4, kiste.toArray(ItemStack[]::new));
        b.setz(-17, 1, -4, "barrel[facing=up]");
        b.setz(-17, 2, -4, "lantern");
        // Bett in der Südostecke
        b.setz(-13, 1, -4, "gray_bed[part=head,facing=south]");
        b.setz(-13, 1, -5, "gray_bed[part=foot,facing=south]");
        b.setz(-14, 1, -4, "barrel[facing=up]");
        b.setz(-14, 2, -4, "candle[candles=2,lit=true]");
        // Beet mit Wasser, daneben der Baum unter einem Lichtschacht
        beet(b);
        // Durchgang zum Kontrollzentrum
        b.kasten(-11, 1, -14, -11, 5, -8, Baustelle.LUFT);
        b.kasten(-11, 0, -14, -11, 0, -8, "warnstreifen");
        b.kasten(-11, 1, -15, -11, 6, -15, "stahltraeger[axis=y]");
        b.kasten(-11, 1, -7, -11, 6, -7, "stahltraeger[axis=y]");
        b.kasten(-11, 6, -14, -11, 6, -8, "stahltraeger[axis=z]");
        // Verlassen
        for (int[] p : new int[][] {{-30, 7, -19}, {-12, 7, -3}, {-30, 7, -3}, {-12, 7, -19}, {-25, 7, -19}}) {
            b.setz(p[0], p[1], p[2], "cobweb");
        }
        b.setz(-12, 1, -6, "decorated_pot");
    }

    private static void beet(Baustelle b) {
        b.kasten(-27, 1, -7, -20, 1, -3, "werkbeton_dunkel_stufe[type=bottom]");
        b.kasten(-26, 0, -6, -21, 0, -4, "farmland[moisture=7]");
        b.kasten(-26, 1, -6, -21, 1, -4, Baustelle.LUFT);
        b.kasten(-26, 0, -5, -21, 0, -5, "water");
        b.kasten(-26, -1, -6, -21, -1, -4, "werkbeton_dunkel");
        int[] alter = {7, 5, 7, 3, 2, 0};
        for (int i = 0; i < 6; i++) {
            if (alter[i] > 0) {
                b.setz(-26 + i, 1, -6, "wheat[age=" + alter[i] + "]");
            }
            if (i < 3) {
                b.setz(-26 + i, 1, -4, "potatoes[age=" + (7 - i * 2) + "]");
            }
        }
        b.kasten(-26, 4, -5, -21, 4, -5, "end_rod[facing=east]");
        b.setz(-27, 4, -5, "chain[axis=y]");
        b.setz(-20, 4, -5, "chain[axis=y]");
        b.kasten(-27, 5, -5, -27, 7, -5, "chain[axis=y]");
        b.kasten(-20, 5, -5, -20, 7, -5, "chain[axis=y]");
        // Setzling mit Schacht nach oben
        b.kasten(-15, 8, -13, -13, 11, -11, "werkbeton_dunkel");
        b.kasten(-16, 8, -14, -12, 12, -10, "werkbeton_dunkel");
        b.kasten(-15, 8, -13, -13, 11, -11, Baustelle.LUFT);
        b.kasten(-15, 0, -13, -13, 0, -11, "dirt");
        rahmen(b, -16, -14, -12, -10, "werkbeton_dunkel");
        b.setz(-14, 0, -12, "grass_block");
        b.setz(-14, 1, -12, "oak_sapling");
        b.setz(-15, 1, -11, "short_grass");
        b.setz(-15, 0, -11, "grass_block");
        for (int[] p : new int[][] {{-16, -12}, {-12, -12}, {-14, -14}, {-14, -10}}) {
            b.setz(p[0], 10, p[1], "waxed_copper_bulb[lit=true]");
            // Ein Setzling braucht über sich mindestens Licht 9
            b.setz(p[0], 0, p[1], "waxed_copper_bulb[lit=true]");
        }
    }

    /** Nur der Rand, auf Bodenhöhe. */
    private static void rahmen(Baustelle b, int x0, int z0, int x1, int z1, String s) {
        b.kasten(x0, 0, z0, x1, 0, z0, s);
        b.kasten(x0, 0, z1, x1, 0, z1, s);
        b.kasten(x0, 0, z0, x0, 0, z1, s);
        b.kasten(x1, 0, z0, x1, 0, z1, s);
    }

    private static void maschine(Baustelle b, int x, int y, int z, String id, Direction vorn) {
        var m = Register.MASCHINEN.get(id);
        if (m != null) {
            b.setz(x, y, z, m.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, vorn));
        }
    }

    // ------------------------------------------------------------ Kontrollzentrum: x -10..10, z -20..-2

    private static void zentrum(Baustelle b) {
        b.kasten(-10, 1, -21, 11, 10, -1, WAND);
        b.kasten(-10, 1, -21, 11, 1, -1, "werkbeton_dunkel");
        b.kasten(-10, 8, -21, 11, 8, -1, "werkbeton_dunkel");
        b.kasten(-10, 0, -21, 11, 0, -1, "fliese_schwarz");
        b.kasten(-11, 11, -21, 11, 11, -1, "werkbeton_dunkel");
        b.kasten(-11, 9, -21, -11, 10, -1, WAND);
        b.kasten(-10, 1, -20, 10, 10, -2, Baustelle.LUFT);
        // Boden: Kreis um das Pult
        for (int x = -10; x <= 10; x++) {
            for (int z = -20; z <= -2; z++) {
                double d = Math.sqrt(x * x + (z + 11) * (z + 11));
                b.setz(x, 0, z, d < 2.6 ? "stahlboden" : d < 3.6 ? "leuchte_hochtechnik" : d < 6.6 ? "werkbeton_fliese" : d < 7.5 ? "stahlboden" : "fliese_schwarz");
            }
        }
        b.kasten(-10, 0, -11, -7, 0, -11, "leuchte_hochtechnik");
        b.kasten(0, 0, -5, 0, 0, -2, "leuchte_hochtechnik");
        // Bildwand im Norden, davor ein Podest
        b.kasten(-4, 1, -21, 4, 8, -21, "kabelschacht");
        b.kasten(-4, 1, -20, 4, 1, -20, "werkbeton_dunkel");
        b.kasten(-4, 2, -20, 4, 6, -20, "stahlwand");
        for (int y = 1; y <= 6; y++) {
            b.setz(-5, y, -20, "stahltraeger[axis=y]");
            b.setz(5, y, -20, "stahltraeger[axis=y]");
        }
        b.kasten(-5, 7, -20, 5, 7, -20, "stahltraeger[axis=x]");
        for (int x = -1; x <= 1; x++) {
            geraet(b, x, 1, -11, "kommandopult");
        }
        for (int y = 6; y >= 2; y--) {
            for (int x = -4; x <= 4; x++) {
                b.setz(x, y, -20, "stahlwand");
                geraet(b, x, y, -19, "grossbildschirm");
            }
        }
        // Rechnerschränke links und rechts
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < 3; i++) {
                int x = s * (6 + i);
                b.kasten(x, 1, -20, x, 3, -20, "kabelschacht");
                b.setz(x, 2, -20, i == 1 ? "leuchte_leben" : "leuchte_elektronik");
                b.setz(x, 4, -20, "lueftungsgitter");
            }
            // Arbeitsplätze an den Seiten
            if (s > 0) {
                b.kasten(10, 1, -15, 10, 1, -7, "stahlboden_treppe[facing=east,half=top]");
                for (int z = -15; z <= -7; z += 2) {
                    b.setz(10, 2, z, "daylight_detector[inverted=true]");
                    b.setz(11, 3, z, "leuchte_elektronik");
                    b.setz(10, 3, z, "iron_bars");
                }
                for (int z = -14; z <= -8; z += 3) {
                    b.setz(8, 1, z, "stahlboden_treppe[facing=west]");
                }
            }
        }
        // Licht: Ring aus Röhren über dem Pult, Kabel zur Decke
        b.kasten(-3, 8, -14, 3, 8, -14, "end_rod[facing=east]");
        b.kasten(-3, 8, -8, 3, 8, -8, "end_rod[facing=east]");
        b.kasten(-4, 8, -13, -4, 8, -9, "end_rod[facing=south]");
        b.kasten(4, 8, -13, 4, 8, -9, "end_rod[facing=south]");
        for (int x = -4; x <= 4; x += 8) {
            for (int z = -14; z <= -8; z += 6) {
                b.setz(x, 8, z, "stahlwand");
                b.kasten(x, 9, z, x, 10, z, "chain[axis=y]");
            }
        }
        for (int x = -8; x <= 8; x += 8) {
            for (int z = -17; z <= -5; z += 6) {
                if (x != 0 || z != -11) {
                    b.setz(x, 11, z, "waxed_copper_bulb[lit=true]");
                }
            }
        }
        b.kasten(-10, 10, -17, 10, 10, -17, "stahltraeger[axis=x]");
        b.kasten(-10, 10, -5, 10, 10, -5, "stahltraeger[axis=x]");
        // Ecken
        for (int x : new int[] {-10, 10}) {
            for (int z : new int[] {-20, -2}) {
                b.kasten(x, 1, z, x, 10, z, "stahltraeger[axis=y]");
            }
        }
        // Zum Gang hin offen
        b.kasten(-4, 1, -1, 4, 7, -1, Baustelle.LUFT);
        b.kasten(-4, 0, -1, 4, 0, -1, "warnstreifen");
        b.kasten(-5, 1, -1, -5, 8, -1, "stahltraeger[axis=y]");
        b.kasten(5, 1, -1, 5, 8, -1, "stahltraeger[axis=y]");
        b.kasten(-4, 8, -1, 4, 8, -1, "stahltraeger[axis=x]");
    }

    /** Ein Gerät aus dem Kontrollzentrum, schaut nach Süden. */
    private static void geraet(Baustelle b, int x, int y, int z, String id) {
        var g = Register.BLOCK.get(id);
        if (g != null) {
            BlockState s = g.get().defaultBlockState();
            if (s.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
                s = s.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
            }
            b.level.setBlock(b.ort(x, y, z), s, Block.UPDATE_ALL);
        }
    }

    // ------------------------------------------------------------ Gang: x -4..4, z 0..114

    private static void gang(Baustelle b) {
        int ende = Bunker.GANG - 1;
        b.kasten(-4, 1, 0, 4, 7, ende, Baustelle.LUFT);
        b.kasten(-4, 8, 0, 4, 8, ende, "werkbeton_dunkel");
        for (int z = 0; z <= ende; z++) {
            for (int x = -4; x <= 4; x++) {
                int a = Math.abs(x);
                b.setz(x, 0, z, a == 4 ? "gitterrost" : a == 3 ? "stahlboden" : a == 2 && z % 6 < 3 ? "yellow_concrete" : a == 2 ? "werkbeton_dunkel" : "werkbeton_fliese");
            }
            // Unter dem Rost: Rohre und schwaches Licht
            for (int x = -4; x <= 4; x += 8) {
                b.setz(x, -1, z, z % 12 == 5 ? "leuchte_mechanik" : "rohrwand");
                b.setz(x, -2, z, "werkbeton_dunkel");
            }
            // Leitungen unter der Decke
            // vor den Türen frei, dort hängt die Tafel mit der fehlenden Ware
            int k = z % Bunker.HALLE;
            if (k < 7 || k > 15) {
                b.setz(-4, 7, z, "polished_basalt[axis=z]");
                b.setz(4, 7, z, "polished_basalt[axis=z]");
                b.setz(-3, 7, z, "chain[axis=z]");
                b.setz(3, 7, z, "chain[axis=z]");
            } else if (k == 7 || k == 15) {
                b.setz(-4, 7, z, "stahlwand");
                b.setz(4, 7, z, "stahlwand");
            }
        }
        for (int z = 0; z <= ende; z += Bunker.HALLE) {
            for (int k = z == 0 ? 0 : -1; k <= 0; k++) {
                b.kasten(-4, 1, z + k, -4, 7, z + k, "stahltraeger[axis=y]");
                b.kasten(4, 1, z + k, 4, 7, z + k, "stahltraeger[axis=y]");
                b.kasten(-4, 7, z + k, 4, 7, z + k, "stahltraeger[axis=x]");
            }
        }
        // Röhren längs in der Mitte, dazu Deckenlampen vor den Türen
        for (int z = 4; z <= ende; z++) {
            int k = z % Bunker.HALLE;
            if (k >= 3 && k <= 7 || k >= 15 && k <= 19) {
                b.setz(0, 7, z, "end_rod[facing=south]");
            } else if (k == 9 || k == 13) {
                b.setz(-2, 8, z, "waxed_copper_bulb[lit=true]");
                b.setz(2, 8, z, "waxed_copper_bulb[lit=true]");
            }
        }
        for (int z = 21; z < ende; z += Bunker.HALLE) {
            b.setz(b.zufall.nextBoolean() ? -4 : 4, 6, z, "cobweb");
        }
        // Lampen an den Türen
        for (Bunker.Lage o : Bunker.LAGE.values()) {
            String s = "hallenlampe[facing=" + (o.ost() ? "west" : "east") + ",offen=false]";
            for (int k = 7; k <= 15; k += 8) {
                b.setz(o.ost() ? 4 : -4, 5, o.platz() * Bunker.HALLE + k, s);
            }
        }
    }

    // ------------------------------------------------------------ Werkstatt: der zehnte Platz, von Anfang an offen

    private static void werkstatt(Baustelle b) {
        b.kasten(0, 0, 0, 22, 9, 22, WAND);
        b.kasten(1, 1, 1, 21, 1, 21, "werkbeton_dunkel");
        b.kasten(2, 1, 2, 20, 8, 20, Baustelle.LUFT);
        b.kasten(0, 9, 0, 22, 9, 22, "werkbeton_dunkel");
        for (int t = 1; t <= 21; t++) {
            for (int l = 1; l <= 21; l++) {
                b.setz(t, 0, l, t % 5 == 1 || l % 5 == 1 ? "stahlboden" : "werkbeton_fliese");
            }
        }
        // Breites Tor ohne Tür
        b.kasten(0, 1, 7, 1, 5, 15, Baustelle.LUFT);
        b.kasten(0, 0, 7, 1, 0, 15, "warnstreifen");
        for (int l = 6; l <= 16; l += 10) {
            b.kasten(0, 1, l, 1, 6, l, "stahltraeger[axis=y]");
        }
        b.kasten(0, 6, 7, 1, 6, 15, "stahltraeger[axis=z]");
        for (int i = 1; i <= 21; i += 5) {
            b.kasten(21, 1, i, 21, 8, i, "stahltraeger[axis=y]");
            b.kasten(i, 1, 1, i, 8, 1, "stahltraeger[axis=y]");
            b.kasten(i, 1, 21, i, 8, 21, "stahltraeger[axis=y]");
        }
        for (int l = 6; l <= 16; l += 5) {
            b.kasten(2, 8, l, 20, 8, l, "stahltraeger[axis=x]");
        }
        for (int t = 4; t <= 19; t += 5) {
            for (int l = 4; l <= 19; l += 5) {
                b.setz(t, 9, l, "waxed_copper_bulb[lit=true]");
            }
        }
        // Regale an der Rückwand
        for (int l = 3; l <= 19; l++) {
            if (l % 4 == 3) {
                b.kasten(20, 1, l, 20, 4, l, "stahltraeger[axis=y]");
            } else {
                b.setz(20, 2, l, "stahlboden_stufe[type=top]");
                b.setz(20, 4, l, "stahlboden_stufe[type=top]");
                if (b.zufall.nextInt(3) == 0) {
                    b.setz(20, 1, l, "barrel[facing=west]");
                }
                if (b.zufall.nextInt(3) == 0) {
                    b.setz(20, 3, l, "barrel[facing=west]");
                }
            }
        }
        b.haufen(18, 1, 3, 2.2, 1.6, "gravel", "cobblestone", "werkbeton");
    }

    // ------------------------------------------------------------ Vorplatz: x -9..9, z 115..128, Tor bei z 129

    private static void vorplatz(Baustelle b) {
        int z0 = Bunker.GANG;
        int z1 = Bunker.TOR_Z - 1;
        b.kasten(-10, 0, z0, 10, 14, z1, WAND);
        b.kasten(-10, 14, z0, 10, 14, z1, "werkbeton_dunkel");
        b.kasten(-10, 1, z0, 10, 2, z1, "werkbeton_dunkel");
        b.kasten(-9, 1, z0 + 1, 9, 13, z1, Baustelle.LUFT);
        b.kasten(-4, 1, z0, 4, 7, z0, Baustelle.LUFT);
        b.kasten(-4, 8, z0, 4, 8, z0, "stahltraeger[axis=x]");
        b.kasten(-5, 1, z0, -5, 8, z0, "stahltraeger[axis=y]");
        b.kasten(5, 1, z0, 5, 8, z0, "stahltraeger[axis=y]");
        for (int x = -9; x <= 9; x++) {
            for (int z = z0; z <= z1; z++) {
                int a = Math.abs(x);
                b.setz(x, 0, z, z == z1 ? "warnstreifen" : a == 3 ? "leuchte_hochtechnik" : a < 3 ? "stahlboden" : a == 4 ? "stahlboden" : "werkbeton_fliese");
            }
        }
        for (int z = z0 + 2; z <= z1; z += 5) {
            for (int s = -1; s <= 1; s += 2) {
                b.kasten(9 * s, 1, z, 9 * s, 13, z, "stahltraeger[axis=y]");
                b.setz(9 * s, 5, z, "leuchte_hochtechnik");
                b.setz(9 * s, 10, z, "leuchte_hochtechnik");
            }
            b.kasten(-8, 13, z, 8, 13, z, "stahltraeger[axis=x]");
        }
        for (int s = -1; s <= 1; s += 2) {
            b.kasten(6 * s, 13, z0 + 3, 6 * s, 13, z0 + 6, "end_rod[facing=south]");
            b.kasten(6 * s, 13, z0 + 8, 6 * s, 13, z0 + 11, "end_rod[facing=south]");
            b.kasten(8 * s, 1, z0 + 3, 8 * s, 1, z0 + 4, "barrel[facing=up]");
            b.haufen(8 * s, 1, z0 + 9, 1.6, 1.4, "gravel", "cobblestone", "werkbeton");
        }
        for (int x = -7; x <= 7; x += 14) {
            b.setz(x, 0, z1 - 1, "waxed_copper_bulb[lit=true]");
            b.kasten(x, 13, z1, x, 13, z1, "waxed_copper_bulb[lit=true]");
        }
        for (int x = -6; x <= 6; x += 4) {
            b.setz(x, 14, z0 + 5, "waxed_copper_bulb[lit=true]");
            b.setz(x, 14, z0 + 10, "waxed_copper_bulb[lit=true]");
            // Strahler vor dem Tor
            b.setz(x, 14, z1 - 1, "waxed_copper_bulb[lit=true]");
        }
    }

    // ------------------------------------------------------------ Torraum: Kasten x -17..17, y -1..15, z 129..153

    private static void torraum(Baustelle b) {
        int z = Bunker.TOR_Z;
        int hinten = z + 24;
        b.kasten(-17, -1, z, 17, 15, hinten, "werkbeton_dunkel");
        b.kasten(-17, -1, z, 17, 15, z, "panzerbeton");
        b.kasten(-17, -1, hinten, 17, 15, hinten, "panzerbeton");
        b.kasten(-17, -1, z, -17, 15, hinten, "panzerbeton");
        b.kasten(17, -1, z, 17, 15, hinten, "panzerbeton");
        b.kasten(-17, -1, z, 17, -1, hinten, "panzerbeton");
        b.kasten(-17, 15, z, 17, 15, hinten, "panzerbeton");
        // Schlitz, in den die Scheibe rollt, und der runde Durchgang nach hinten
        b.kasten(-4, 1, z + 1, 15, 9, z + 2, Baustelle.LUFT);
        b.kasten(-4, 0, z + 1, 15, 0, z + 2, "stahlboden");
        b.kasten(5, 9, z + 1, 14, 9, z + 1, "end_rod[facing=east]");
        for (int x = -4; x <= 4; x++) {
            for (int y = -4; y <= 4; y++) {
                if (TorBlock.imKreis(x, y)) {
                    b.setz(x, y + 5, z + 3, Baustelle.LUFT);
                }
            }
        }
        // Der Raum der Weltmaschine
        b.kasten(-9, 1, z + 4, 9, 12, hinten - 2, Baustelle.LUFT);
        int mz = z + 13;
        for (int x = -10; x <= 10; x++) {
            for (int k = z + 3; k <= hinten - 1; k++) {
                double d = Math.sqrt(x * x + (k - mz) * (k - mz));
                b.setz(x, 0, k, d < 2.7 ? "stahlboden" : d < 3.6 ? "leuchte_hochtechnik" : d < 5.6 ? "fliese_schwarz" : d < 6.5 ? "leuchte_hochtechnik" : (x + k) % 2 == 0 ? "fliese_schwarz" : "werkbeton_dunkel");
                b.setz(x, 13, k, d < 2.5 ? "leuchte_hochtechnik" : d < 6 ? "stahlwand" : "werkbeton_dunkel");
            }
        }
        // Neun Säulen in den Farben der Hallen
        for (int i = 0; i < Inhalt.HALLEN.size(); i++) {
            double w = Math.toRadians(-90 + 40 * i + 20);
            int x = (int) Math.round(Math.cos(w) * 8);
            int k = mz + (int) Math.round(Math.sin(w) * 8);
            b.kasten(x, 1, k, x, 12, k, "stahltraeger[axis=y]");
            for (int y = 3; y <= 9; y += 3) {
                b.setz(x, y, k, "leuchte_" + Inhalt.HALLEN.get(i).id());
            }
        }
        b.fertig();
        WeltRegister.TOR.get().setzen(b.level, b.ort(0, 10, z), Direction.NORTH);
        Anlagen.aufstellen(b.level, "weltmaschine", b.ort(0, 2, mz), Direction.NORTH);
    }
}
