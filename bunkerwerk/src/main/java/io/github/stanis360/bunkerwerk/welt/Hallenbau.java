package io.github.stanis360.bunkerwerk.welt;

import io.github.stanis360.bunkerwerk.Inhalt;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Baut eine verschlossene Halle: Panzerbeton rundum (t, l 0 und 22, h -1 und 10), innen 19 mal 19 und 8 hoch. Die Mitte bleibt frei für die Fabrik,
 * Schmuck steht nur am Rand. Jede Halle hat Farbe, Boden, Wände und einen Blickfang für sich.
 */
final class Hallenbau {
    /** Blöcke, die der Farbe einer Halle am nächsten kommen: Farbton, Vollblock, Glas. */
    private record Ton(int rgb, String block, String glas) {}

    private static final Ton[] TOENE = {new Ton(0xE07A20, "orange_concrete", "orange"), new Ton(0xC83028, "red_concrete", "red"), new Ton(0x4470B8, "blue_concrete", "blue"),
            new Ton(0xE8C82C, "yellow_concrete", "yellow"), new Ton(0x5BB84A, "lime_concrete", "lime"), new Ton(0xC8A27C, "white_terracotta", "white"),
            new Ton(0x2A9C98, "cyan_concrete", "cyan"), new Ton(0x7450C8, "purple_concrete", "purple"), new Ton(0x4FC8F0, "light_blue_concrete", "light_blue"),
            new Ton(0x8A4A2C, "brown_concrete", "brown"), new Ton(0xC070E0, "magenta_concrete", "magenta")};

    /** Bodenplatte, Bodenfugen, Wand, Decke. */
    private record Kleid(String boden, String fuge, String[] wand, String decke) {}

    private final Baustelle b;
    private final String id;
    private final Ton ton;
    private final String leuchte;

    private Hallenbau(Baustelle b, Inhalt.Halle h) {
        this.b = b;
        id = h.id();
        ton = ton(h.farbe());
        leuchte = "leuchte_" + id;
    }

    static void bauen(Baustelle b, Inhalt.Halle h) {
        Hallenbau x = new Hallenbau(b, h);
        x.huelle();
        x.schmuck();
        x.pult();
        b.fertig();
        WeltRegister.HALLENTUER.get().setzen(b.level, b.ort(0, 5, 11), b.aus.getOpposite());
        ((HallentuerBE) b.level.getBlockEntity(b.ort(0, 5, 11))).halle(h.id());
    }

    static BlockState streifen(int farbe) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.withDefaultNamespace(ton(farbe).block)).defaultBlockState();
    }

    private static Ton ton(int farbe) {
        Ton best = TOENE[0];
        long nah = Long.MAX_VALUE;
        for (Ton t : TOENE) {
            long d = 0;
            for (int s = 0; s <= 16; s += 8) {
                long e = (t.rgb >> s & 255) - (farbe >> s & 255);
                d += e * e;
            }
            if (d < nah) {
                nah = d;
                best = t;
            }
        }
        return best;
    }

    private Kleid kleid() {
        return switch (id) {
            case "zerlegen" -> new Kleid("werkbeton", "stahlboden", new String[] {"werkbeton", "werkbeton", "rostblech", "werkbeton_ziegel"}, "werkbeton_dunkel");
            case "schmelzen" -> new Kleid("werkbeton_dunkel", "polished_blackstone", new String[] {"bricks", "bricks", "brown_terracotta", "granite"}, "werkbeton_dunkel");
            case "mechanik" -> new Kleid("stahlboden", "riffelblech", new String[] {"wellblech", "wellblech", "stahlwand"}, "stahlwand");
            case "chemie" -> new Kleid("fliese_weiss", "werkbeton_fliese", new String[] {"fliese_weiss"}, "werkbeton_glatt");
            case "leben" -> new Kleid("werkbeton_fliese", "moss_block", new String[] {"werkbeton_glatt", "werkbeton_glatt", "mossy_stone_bricks"}, "werkbeton_glatt");
            case "baustoffe" -> new Kleid("werkbeton_ziegel", "werkbeton_dunkel", new String[] {"werkbeton", "werkbeton_ziegel", "bricks"}, "werkbeton");
            case "recycling" -> new Kleid("gummiboden", "stahlboden", new String[] {"rostblech", "wellblech", "schrottwand", "wellblech"}, "werkbeton_dunkel");
            case "elektronik" -> new Kleid("reinraumwand", "fliese_schwarz", new String[] {"reinraumwand"}, "reinraumwand");
            default -> new Kleid("fliese_schwarz", "stahlwand", new String[] {"bleiwand", "bleiwand", "stahlwand"}, "werkbeton_dunkel");
        };
    }

    private void huelle() {
        Kleid k = kleid();
        b.kasten(0, -1, 0, 22, 10, 0, "panzerbeton");
        b.kasten(0, -1, 22, 22, 10, 22, "panzerbeton");
        b.kasten(0, -1, 1, 0, 10, 21, "panzerbeton");
        b.kasten(22, -1, 1, 22, 10, 21, "panzerbeton");
        b.kasten(1, -1, 1, 21, -1, 21, "panzerbeton");
        b.kasten(1, 10, 1, 21, 10, 21, "panzerbeton");
        b.kasten(1, 9, 1, 21, 9, 21, k.decke);
        // Wände: Sockel und Streifen in der Hallenfarbe
        for (int i = 1; i <= 21; i++) {
            for (int h = 1; h <= 8; h++) {
                for (int[] p : new int[][] {{1, i}, {21, i}, {i, 1}, {i, 21}}) {
                    if (h == 1) {
                        b.setz(p[0], h, p[1], "werkbeton_dunkel");
                    } else if (h == 2 || h == 7) {
                        b.setz(p[0], h, p[1], ton.block);
                    } else if (h == 8) {
                        b.setz(p[0], h, p[1], "werkbeton_dunkel");
                    } else {
                        b.misch(p[0], h, p[1], k.wand);
                    }
                }
            }
        }
        b.kasten(2, 1, 2, 20, 8, 20, Baustelle.LUFT);
        for (int i = 1; i <= 21; i += 5) {
            b.kasten(21, 1, i, 21, 8, i, "stahltraeger[axis=y]");
            b.kasten(i, 1, 1, i, 8, 1, "stahltraeger[axis=y]");
            b.kasten(i, 1, 21, i, 8, 21, "stahltraeger[axis=y]");
        }
        // Boden: Platten mit Fugen, eine Linie in der Hallenfarbe als Rand der Stellfläche
        for (int t = 1; t <= 21; t++) {
            for (int l = 1; l <= 21; l++) {
                boolean linie = t >= 4 && t <= 18 && l >= 4 && l <= 18 && (t == 4 || t == 18 || l == 4 || l == 18);
                b.setz(t, 0, l, linie ? ton.block : t % 4 == 3 || l % 4 == 3 ? k.fuge : k.boden);
            }
        }
        // Vorn: Tür in der Mitte, Fenster links und rechts
        b.kasten(1, 1, 8, 1, 5, 14, Baustelle.LUFT);
        b.kasten(1, 5, 9, 1, 5, 13, "stahltraeger[axis=z]");
        b.kasten(1, 1, 8, 1, 5, 8, "stahltraeger[axis=y]");
        b.kasten(1, 1, 14, 1, 5, 14, "stahltraeger[axis=y]");
        b.kasten(1, 0, 9, 4, 0, 13, "riffelblech");
        b.kasten(1, 0, 8, 4, 0, 8, "warnstreifen");
        b.kasten(1, 0, 14, 4, 0, 14, "warnstreifen");
        for (int l0 = 2; l0 <= 16; l0 += 14) {
            b.kasten(0, 2, l0, 0, 5, l0 + 4, "panzerglas");
            b.kasten(1, 2, l0, 1, 5, l0 + 4, Baustelle.LUFT);
            b.kasten(1, 1, l0, 1, 1, l0 + 4, "werkbeton_dunkel");
        }
        // Streifen in der Hallenfarbe außen am Gang
        int nr = Inhalt.HALLEN.indexOf(Inhalt.halle(id)) + 1;
        b.kasten(0, 1, 0, 0, 1, 22, "panzerbeton[streifen=" + nr + "]");
        b.kasten(0, 6, 0, 0, 6, 22, "panzerbeton[streifen=" + nr + "]");
        // Deckenlampen, aus, bis die Halle offen ist
        for (int t = 4; t <= 18; t += 2) {
            for (int l = t % 4 == 0 ? 3 : 7; l <= 19; l += 8) {
                b.setz(t, 9, l, "waxed_copper_bulb[lit=false]");
            }
        }
        for (int l = 5; l <= 17; l += 6) {
            b.kasten(2, 8, l, 20, 8, l, "stahltraeger[axis=x]");
        }
        // Schwaches Licht in der Hallenfarbe, damit man durchs Fenster etwas ahnt
        for (int l : new int[] {4, 18}) {
            b.setz(21, 5, l, leuchte);
            b.setz(1, 7, l, leuchte);
        }
        b.setz(11, 5, 1, leuchte);
        b.setz(11, 5, 21, leuchte);
        b.setz(21, 5, 11, leuchte);
        // Kabel und Rohre unter der Decke
        b.kasten(2, 8, 2, 20, 8, 2, "polished_basalt[axis=x]");
        b.kasten(2, 8, 20, 20, 8, 20, "polished_basalt[axis=x]");
        b.kasten(2, 7, 2, 20, 7, 2, "chain[axis=x]");
        b.kasten(2, 7, 20, 20, 7, 20, "chain[axis=x]");
    }

    private void pult() {
        int nr = Inhalt.HALLEN.indexOf(Inhalt.halle(id));
        b.setz(5, 1, 15, WeltRegister.PULT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, b.aus.getOpposite()).setValue(BauplanpultBlock.HALLE, nr));
        b.setz(5, 0, 15, "stahlboden");
    }

    /** Laufsteg an der Rückwand mit Geländer und Leiter. */
    private void laufsteg(int von, int bis) {
        b.kasten(19, 5, von, 20, 5, bis, "gitterrost");
        b.kasten(18, 5, von, 18, 5, bis, "stahltraeger[axis=z]");
        b.kasten(18, 6, von, 18, 6, bis, "iron_bars");
        for (int l = von; l <= bis; l += Math.max(1, bis - von)) {
            b.kasten(18, 1, l, 18, 4, l, "stahltraeger[axis=y]");
        }
        b.kasten(20, 1, von, 20, 5, von, Baustelle.LUFT);
        b.kasten(20, 1, von, 20, 5, von, "ladder[facing=<ein]");
    }

    private void kiste(int t, int h, int l, String seite, ItemStack... drin) {
        b.setz(t, h, l, "barrel[facing=" + seite + "]");
        b.fuellen(t, h, l, drin);
    }

    private void schmuck() {
        switch (id) {
            case "zerlegen" -> zerlegen();
            case "schmelzen" -> schmelzen();
            case "mechanik" -> mechanik();
            case "chemie" -> chemie();
            case "leben" -> leben();
            case "baustoffe" -> baustoffe();
            case "recycling" -> recycling();
            case "elektronik" -> elektronik();
            default -> hochtechnik();
        }
    }

    /** Schütten aus der Decke, darunter Haufen aus gebrochenem Stein. */
    private void zerlegen() {
        laufsteg(2, 20);
        for (int l : new int[] {6, 16}) {
            b.kasten(19, 7, l - 1, 20, 8, l + 1, "rostblech");
            b.setz(19, 6, l, "hopper[facing=down]");
            b.setz(19, 5, l, "stahlboden");
            b.setz(19, 4, l, "hopper[facing=down]");
            b.haufen(19, 1, l, 2.6, 3, "gravel", "cobblestone", "tuff", "andesite");
        }
        b.haufen(3, 1, 3, 2.4, 2, "cobblestone", "gravel", "andesite");
        b.haufen(10, 1, 20, 1.9, 1.7, "gravel", "tuff", "cobblestone");
        // Brecherwalzen als Wandschmuck
        for (int t = 7; t <= 15; t += 4) {
            b.kasten(t, 1, 2, t + 1, 2, 2, "stahlwand");
            b.setz(t, 3, 2, "grindstone[face=floor,facing=north]");
            b.setz(t + 1, 3, 2, "grindstone[face=floor,facing=north]");
        }
        kiste(20, 1, 11, "up", new ItemStack(Items.GRAVEL, 64), new ItemStack(Items.FLINT, 16));
        kiste(20, 1, 12, "<ein", new ItemStack(Items.IRON_PICKAXE), new ItemStack(Items.COAL, 32));
    }

    /** Eine Ofenwand mit drei Feuerlöchern und Schloten. */
    private void schmelzen() {
        b.kasten(19, 1, 3, 20, 5, 19, "polished_blackstone_bricks", "polished_blackstone_bricks", "cracked_polished_blackstone_bricks");
        for (int l = 5; l <= 17; l += 6) {
            b.kasten(19, 1, l - 1, 19, 3, l + 1, Baustelle.LUFT);
            b.kasten(20, 1, l - 1, 20, 1, l + 1, "magma_block");
            b.kasten(20, 2, l - 1, 20, 3, l + 1, leuchte);
            b.kasten(19, 1, l - 1, 19, 1, l + 1, "polished_blackstone_brick_slab[type=bottom]");
            b.kasten(19, 2, l - 1, 19, 3, l + 1, "iron_bars");
            b.setz(19, 4, l, "chiseled_polished_blackstone");
            b.kasten(19, 6, l, 20, 8, l, "bricks");
            b.setz(18, 5, l, "polished_blackstone_brick_stairs[facing=<aus,half=top]");
        }
        // Gießrinne im Boden, rotes Glas über Glut
        b.kasten(18, 0, 4, 18, 0, 18, "magma_block");
        b.kasten(18, 1, 4, 18, 1, 18, "iron_trapdoor[half=bottom,open=false]");
        for (int t = 6; t <= 14; t += 4) {
            b.setz(t, 1, 20, "cauldron");
            b.setz(t + 1, 1, 20, "blackstone");
            b.setz(t + 1, 2, 20, "polished_blackstone_brick_slab[type=bottom]");
            b.kasten(t, 4, 20, t, 6, 20, "chain[axis=y]");
        }
        b.kasten(6, 1, 2, 10, 1, 2, "blackstone");
        b.haufen(13, 1, 3, 2.2, 1.8, "gravel", "blackstone", "cobbled_deepslate");
        kiste(3, 1, 20, "up", new ItemStack(Items.COAL, 64), new ItemStack(Items.BRICK, 32));
        kiste(3, 1, 19, "<ein", new ItemStack(Items.CLAY_BALL, 48));
    }

    /** Laufkran an zwei Schienen quer durch die Halle. */
    private void mechanik() {
        laufsteg(2, 20);
        b.kasten(3, 7, 4, 17, 7, 4, "waxed_cut_copper");
        b.kasten(3, 7, 18, 17, 7, 18, "waxed_cut_copper");
        b.kasten(12, 7, 4, 13, 7, 18, "yellow_concrete");
        b.kasten(12, 7, 9, 13, 7, 10, "warnstreifen");
        b.kasten(12, 6, 9, 13, 6, 10, "stahlwand");
        b.kasten(12, 5, 9, 12, 5, 9, "chain[axis=y]");
        b.setz(12, 4, 9, "grindstone[face=ceiling,facing=north]");
        // Werkbänke an der Seite
        for (int t = 6; t <= 15; t++) {
            b.setz(t, 1, 20, t % 3 == 0 ? "stahlwand" : "stahlboden_treppe[facing=south,half=top]");
        }
        b.setz(7, 2, 20, "grindstone[face=floor,facing=west]");
        b.setz(10, 2, 20, "stonecutter[facing=north]");
        b.setz(13, 2, 20, "lantern");
        // Schienen im Boden
        b.kasten(5, 0, 2, 17, 0, 3, "riffelblech");
        b.kasten(5, 1, 2, 17, 1, 2, "rail[shape=east_west]");
        kiste(19, 1, 6, "<ein", new ItemStack(Items.IRON_INGOT, 16), new ItemStack(Items.CHAIN, 8));
        kiste(20, 1, 6, "up", new ItemStack(Items.RAIL, 32));
        kiste(19, 1, 16, "<ein", new ItemStack(Items.COPPER_INGOT, 32));
        kiste(20, 1, 17, "<ein");
        b.setz(19, 2, 16, "barrel[facing=up]");
        for (int l = 9; l <= 13; l++) {
            b.kasten(20, 1, l, 20, 3, l, l % 2 == 1 ? "stahlwand" : "kabelschacht");
        }
    }

    /** Vier hohe Glaskessel, die von innen leuchten, mit Rohren zur Decke. */
    private void chemie() {
        for (int l : new int[] {4, 9, 13, 18}) {
            boolean gruen = l == 9 || l == 18;
            String glas = (gruen ? "lime" : ton.glas) + "_stained_glass";
            for (int h = 1; h <= 6; h++) {
                boolean rand = h == 1 || h == 6;
                for (int a = -1; a <= 1; a++) {
                    for (int c = -1; c <= 1; c++) {
                        if (Math.abs(a) + Math.abs(c) == 1) {
                            b.setz(19 + a, h, l + c, rand ? "stahlwand" : glas);
                        }
                    }
                }
                b.setz(19, h, l, rand ? "stahlwand" : h % 2 == 0 ? gruen ? "leuchte_leben" : leuchte : glas);
            }
            b.kasten(19, 7, l, 19, 8, l, "lightning_rod[facing=up]");
        }
        b.kasten(20, 7, 4, 20, 7, 18, "chain[axis=z]");
        // Labortische
        for (int t = 6; t <= 15; t++) {
            b.setz(t, 1, 20, t % 3 == 0 ? "stahlwand" : "smooth_quartz_stairs[facing=south,half=top]");
        }
        b.setz(7, 2, 20, "brewing_stand");
        b.setz(9, 2, 20, "flower_pot");
        b.setz(11, 2, 20, "brewing_stand");
        b.setz(14, 2, 20, "end_rod[facing=up]");
        for (int t = 6; t <= 14; t += 2) {
            b.setz(t, 1, 2, t % 4 == 0 ? "water_cauldron[level=3]" : "cauldron");
            b.kasten(t, 4, 2, t, 6, 2, "lightning_rod[facing=down]");
        }
        kiste(3, 1, 20, "up", new ItemStack(Items.GLASS_BOTTLE, 16), new ItemStack(Items.GUNPOWDER, 16));
        kiste(3, 1, 3, "up", new ItemStack(Items.BUCKET, 2), new ItemStack(Items.SUGAR, 16));
    }

    /** Hochbeete unter Pflanzenlampen und eine verwilderte Rückwand. */
    private void leben() {
        b.kasten(18, 1, 3, 18, 1, 19, "werkbeton_dunkel");
        b.kasten(19, 1, 2, 20, 1, 20, "moss_block", "moss_block", "rooted_dirt", "grass_block");
        b.kasten(18, 1, 10, 20, 1, 12, "werkbeton_dunkel");
        b.kasten(19, 1, 11, 20, 1, 11, "water");
        b.setz(18, 1, 11, "werkbeton_dunkel_stufe[type=bottom]");
        for (int l = 2; l <= 20; l++) {
            for (int t = 19; t <= 20; t++) {
                if (l < 10 || l > 12) {
                    switch (b.zufall.nextInt(8)) {
                        case 0 -> b.setz(t, 2, l, "flowering_azalea");
                        case 1 -> b.setz(t, 2, l, "azalea");
                        case 2 -> b.setz(t, 2, l, "fern");
                        case 3, 4 -> b.setz(t, 2, l, "short_grass");
                        case 5 -> b.setz(t, 2, l, "moss_carpet");
                        default -> {}
                    }
                }
            }
            if (b.zufall.nextInt(3) > 0) {
                b.setz(20, 8, l, "azalea_leaves[persistent=true]");
                int n = b.zufall.nextInt(4);
                for (int i = 0; i < n; i++) {
                    boolean ende = i == n - 1;
                    b.setz(20, 7 - i, l, (ende ? "cave_vines[" : "cave_vines_plant[") + "berries=" + b.zufall.nextBoolean() + "]");
                }
            }
        }
        // Pflanztische links und rechts unter Röhren
        for (int l : new int[] {2, 20}) {
            for (int t = 6; t <= 15; t++) {
                boolean fuss = t % 3 == 0;
                b.setz(t, 1, l, fuss ? "werkbeton_dunkel" : "rooted_dirt");
                if (!fuss) {
                    b.misch(t, 2, l, "fern", "red_tulip", "allium", "azure_bluet", "oxeye_daisy");
                }
            }
            b.kasten(6, 4, l, 15, 4, l, "end_rod[facing=<aus]");
            for (int t = 5; t <= 16; t += 11) {
                b.kasten(t, 4, l, t, 6, l, "chain[axis=y]");
            }
        }
        for (int i = 0; i < 26; i++) {
            int t = 2 + b.zufall.nextInt(19);
            int l = 2 + b.zufall.nextInt(19);
            if (b.frei(t, 1, l) && (t > 16 || l < 4 || l > 18)) {
                b.setz(t, 1, l, "moss_carpet");
            }
        }
        kiste(3, 1, 20, "up", new ItemStack(Items.BONE_MEAL, 32), new ItemStack(Items.WHEAT_SEEDS, 16), new ItemStack(Items.MELON_SEEDS, 4), new ItemStack(Items.PUMPKIN_SEEDS, 4));
        kiste(3, 1, 3, "up", new ItemStack(Items.BIRCH_SAPLING, 4), new ItemStack(Items.SPRUCE_SAPLING, 4), new ItemStack(Items.SWEET_BERRIES, 8));
    }

    /** Paletten voller Steine, Sandhaufen, ein Gerüst und ein Ziegelofen. */
    private void baustoffe() {
        String[][] ladung = {{"bricks"}, {"white_concrete", "light_gray_concrete"}, {"terracotta"}, {"sandstone"}, {"stone_bricks"}};
        for (int i = 0; i < 5; i++) {
            int l = 3 + i * 4;
            b.kasten(19, 1, l - 1, 20, 1, l, "oak_slab[type=bottom]");
            b.kasten(19, 1, l - 1, 20, 1, l, "oak_slab[type=top]");
            int hoch = 2 + b.zufall.nextInt(3);
            b.kasten(19, 2, l - 1, 20, hoch, l, ladung[i]);
            if (hoch < 4) {
                b.setz(20, hoch + 1, l, ladung[i][0]);
            }
        }
        b.haufen(8, 1, 20, 2.6, 2.4, "sand", "sand", "red_sand");
        b.haufen(14, 1, 20, 2.6, 2.4, "gravel", "gravel", "clay");
        // Gerüst
        for (int h = 1; h <= 6; h++) {
            b.kasten(8, h, 2, 9, h, 3, "scaffolding[distance=0,bottom=false]");
        }
        // Ofen
        b.kasten(12, 1, 2, 16, 4, 3, "bricks", "bricks", "granite");
        b.kasten(13, 1, 3, 15, 2, 3, Baustelle.LUFT);
        b.kasten(13, 1, 2, 15, 2, 2, "magma_block");
        b.kasten(13, 1, 3, 15, 2, 3, "iron_bars");
        b.kasten(14, 5, 2, 14, 7, 2, "bricks");
        kiste(3, 1, 20, "up", new ItemStack(Items.BRICK, 48), new ItemStack(Items.WHITE_DYE, 16));
        kiste(3, 1, 3, "up", new ItemStack(Items.SAND, 64), new ItemStack(Items.GLASS, 16));
    }

    /** Berge aus Schrott und bunte Sammelbehälter. */
    private void recycling() {
        b.haufen(18, 1, 5, 3.6, 4, "schrottwand", "rostblech", "schrottwand", "wellblech");
        b.haufen(19, 1, 12, 2.6, 2.6, "rostblech", "schrottwand", "stahlwand");
        String[] farben = {"cyan", "lime", "orange", "yellow"};
        for (int i = 0; i < 4; i++) {
            int t = 6 + i * 3;
            b.kasten(t, 1, 19, t + 1, 2, 20, farben[i] + "_concrete");
            b.kasten(t, 3, 19, t + 1, 3, 20, "iron_trapdoor[half=bottom,open=false]");
        }
        // Presse mit Kette
        b.kasten(18, 1, 17, 20, 1, 19, "stahlwand");
        b.kasten(18, 2, 17, 20, 3, 19, "schrottwand");
        b.kasten(18, 5, 17, 20, 5, 19, "stahlwand");
        b.kasten(19, 6, 18, 19, 8, 18, "polished_basalt[axis=y]");
        for (int t = 6; t <= 14; t += 2) {
            b.setz(t, 1, 2, t % 4 == 2 ? "barrel[facing=up]" : "composter");
        }
        b.haufen(10, 1, 3, 1.6, 1.4, "rostblech", "schrottwand");
        kiste(3, 1, 20, "up", new ItemStack(Items.IRON_NUGGET, 64), new ItemStack(Items.GOLD_NUGGET, 32));
        kiste(3, 1, 3, "up", new ItemStack(Items.STRING, 16), new ItemStack(Items.LEATHER, 8), new ItemStack(Items.GLASS_BOTTLE, 8));
    }

    /** Reihen von Schaltschränken mit Lichtern, davor eine gläserne Trennwand. */
    private void elektronik() {
        for (int l = 3; l <= 19; l++) {
            if (l % 4 == 3) {
                b.kasten(20, 1, l, 20, 6, l, "stahlwand");
                continue;
            }
            for (int h = 1; h <= 5; h++) {
                b.setz(20, h, l, (h * 7 + l * 5) % 6 < 2 && h > 1 ? leuchte : (h + l) % 5 == 0 ? "leuchte_recycling" : "kabelschacht");
            }
            b.setz(20, 6, l, "lueftungsgitter");
        }
        b.kasten(18, 1, 3, 18, 3, 8, "reinraumglas");
        b.kasten(18, 1, 14, 18, 3, 19, "reinraumglas");
        b.kasten(18, 4, 3, 18, 4, 19, "stahlwand");
        b.kasten(19, 7, 3, 19, 7, 19, "end_rod[facing=south]");
        for (int l : new int[] {2, 20}) {
            for (int t = 6; t <= 15; t++) {
                b.setz(t, 1, l, t % 3 == 0 ? "stahlwand" : "smooth_quartz_stairs[facing=" + (l == 2 ? "north" : "south") + ",half=top]");
                if (t % 3 == 1) {
                    b.setz(t, 2, l, "daylight_detector[inverted=true]");
                }
            }
            b.kasten(6, 5, l, 15, 5, l, "end_rod[facing=<aus]");
        }
        kiste(3, 1, 20, "up", new ItemStack(Items.REDSTONE, 48), new ItemStack(Items.QUARTZ, 16));
        kiste(3, 1, 3, "up", new ItemStack(Items.GOLD_INGOT, 8), new ItemStack(Items.REPEATER, 4));
    }

    /** Ein großer Lichtring an der Rückwand, Glasröhren in den Ecken. */
    private void hochtechnik() {
        for (int l = -4; l <= 4; l++) {
            for (int h = -4; h <= 4; h++) {
                double d = Math.sqrt(l * l + h * h);
                if (h + 4 < 1 && d < 5 || h + 4 > 8) {
                    continue;
                }
                if (d < 4.6) {
                    b.setz(20, h + 4, 11 + l, d < 1.5 ? leuchte : d < 2.6 ? "stahlwand" : d < 3.6 ? leuchte : "bleiwand");
                }
            }
        }
        for (int l : new int[] {4, 18}) {
            b.kasten(18, 1, l - 1, 20, 1, l + 1, "stahlwand");
            b.kasten(18, 7, l - 1, 20, 7, l + 1, "stahlwand");
            b.kasten(18, 2, l - 1, 20, 6, l + 1, "light_blue_stained_glass");
            b.kasten(19, 2, l, 19, 6, l, "end_rod[facing=up]");
        }
        for (int l : new int[] {2, 20}) {
            for (int t = 5; t <= 15; t += 5) {
                b.setz(t, 1, l, "stahlwand");
                b.kasten(t, 2, l, t, 5, l, "end_rod[facing=up]");
                b.setz(t, 6, l, "stahlwand");
                b.setz(t + 1, 1, l, "bleiwand");
                b.setz(t + 1, 2, l, leuchte);
                b.setz(t + 1, 3, l, "bleiwand");
            }
        }
        for (int t = 6; t <= 16; t += 2) {
            b.setz(t, 0, 11, leuchte);
        }
        kiste(3, 1, 20, "up", new ItemStack(Items.DIAMOND, 4), new ItemStack(Items.GLOWSTONE_DUST, 32));
        kiste(3, 1, 3, "up", new ItemStack(Items.ENDER_PEARL, 4), new ItemStack(Items.OBSIDIAN, 8));
    }
}
