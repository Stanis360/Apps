package io.github.stanis360.leerenwerk.kraftwerk;

import appeng.api.storage.StorageCells;
import io.github.stanis360.leerenwerk.Leerenwerk;
import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.Stufe;
import io.github.stanis360.leerenwerk.anlage.Bohrplan;
import io.github.stanis360.leerenwerk.maschine.Rezept;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import net.minecraft.Util;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * Was ein Gegenstand im Leerenkraftwerk wert ist: der Strom, der auf dem billigsten Weg zu ihm mindestens in ihm steckt.
 *
 * <p>Jedes Rezept verteilt den Wert seiner Zutaten und seinen eigenen Strom gleichmäßig auf alles, was herauskommt. Gerechnet wird mit der
 * sparsamsten Maschine, die es gibt. Kein Rezept macht darum aus Zutaten mehr Wert, als es an Strom kostet, egal wie man sie verkettet.
 * Weil das Kraftwerk immer nur einen Teil zurückgibt, bleibt jeder Kreislauf im Minus.
 */
public final class Leerenwert {
    /** FE für Bruchstein und alles, was weder Herkunft noch Nutzen in einem Rezept hat. */
    public static final double KLEINSTER = 10;
    /** Mehr bringt kein einzelnes Stück. */
    public static final double GROESSTER = 1_000_000;
    /** Grenze der Rechnung, damit auch die Weltmaschine noch in Long rechnen kann. */
    private static final double UNENDLICH = 1e15;
    /** Höchste Stufe mit vier Sparmodulen. */
    public static final double SPARSAM = Stufe.verbrauch(Stufe.HOECHSTE) * Math.pow(0.75, 4);
    /** Zwei Ertragsmodule. */
    public static final double ERTRAG = 1.3;
    /** Mehr kommt aus dem Leerenkraftwerk nie zurück: Stufe 5 mit Leerennebel. */
    public static final double HOECHSTENS_ZURUECK = 0.9;
    private static final Set<String> MIT_ERTRAG = new HashSet<>();
    private static final Map<String, Integer> BRENNWERT = new HashMap<>();
    public static final TagKey<Item> BILLIG = TagKey.create(Registries.ITEM, Leerenwerk.id("leeren_billig"));

    private static final int RUNDEN = 60;
    /** Was ein Gegenstand außer Verschleiß, Verzauberung und Namen noch trägt, könnte ein Inhalt sein. */
    private static final Set<DataComponentType<?>> HARMLOS = Set.of(DataComponents.DAMAGE, DataComponents.ENCHANTMENTS, DataComponents.STORED_ENCHANTMENTS, DataComponents.CUSTOM_NAME, DataComponents.REPAIR_COST, DataComponents.TRIM,
            DataComponents.POTION_CONTENTS, DataComponents.DYED_COLOR, DataComponents.LORE, DataComponents.UNBREAKABLE, DataComponents.SUSPICIOUS_STEW_EFFECTS);

    public record Stand(Object quelle, int anzahl, CompletableFuture<double[]> wert, long[] geprueft) {}

    private static final Map<RecipeManager, Stand> MERKER = new WeakHashMap<>();

    static {
        io.github.stanis360.leerenwerk.Inhalt.ALLES.fluessig().forEach(f -> BRENNWERT.put(f.id(), f.brennwert()));
        io.github.stanis360.leerenwerk.Inhalt.ALLES.maschinen().stream().filter(m -> m.ertrag()).forEach(m -> MIT_ERTRAG.add(m.id()));
    }

    private Leerenwert() {}

    /** Ein Rezept auf Zahlen gebracht: je Zutat die möglichen Gegenstände, was von ihnen übrig bleibt, und was herauskommt. */
    private record Weg(int[][] zutaten, int[][] reste, double[] mengen, int[] aus, double[] ausMengen, double stueck, double strom) {}

    /** FE, die ein Stück für das Leerenkraftwerk wert ist. */
    public static double steckt(Level level, Item item) {
        return Math.min(GROESSTER, aufwand(level, item));
    }

    /** Dasselbe ohne Grenze. Neunfach gepresste Blöcke kommen hier weit über die Million, und das müssen sie, denn man kann sie wieder zerlegen. */
    public static double aufwand(Level level, Item item) {
        double[] w = stand(level).wert.join();
        int i = BuiltInRegistries.ITEM.getId(item);
        return i < w.length ? w[i] : KLEINSTER;
    }

    public static boolean erlaubt(ItemStack s) {
        if (s.isEmpty() || !s.getItem().canFitInsideContainerItems() || StorageCells.isCellHandled(s)) {
            return false;
        }
        return s.getComponentsPatch().entrySet().stream().allMatch(e -> HARMLOS.contains(e.getKey()));
    }

    /** In einem großen Pack dauert die Rechnung eine Sekunde. Darum läuft sie nach dem Laden der Rezepte nebenher und nicht erst beim ersten Zugriff. */
    public static void anmelden() {
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> stand(e.getServer().overworld()));
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent e) -> {
            if (e.getPlayer() == null) {
                stand(e.getPlayerList().getServer().overworld());
            }
        });
    }

    /** Fängt mit der Rechnung an, wenn es neue Rezepte gibt. */
    public static synchronized Stand stand(Level level) {
        RecipeManager m = level.getRecipeManager();
        Stand s = MERKER.get(m);
        long jetzt = level.getGameTime() / 100;
        if (s != null && s.geprueft[0] == jetzt) {
            return s;
        }
        var unsere = m.getAllRecipesFor(Register.REZEPTTYP.get());
        Object quelle = unsere.isEmpty() ? null : unsere.getFirst();
        int anzahl = m.getRecipes().size();
        if (s == null || s.quelle != quelle || s.anzahl != anzahl) {
            s = new Stand(quelle, anzahl, CompletableFuture.supplyAsync(() -> {
                long start = System.nanoTime();
                double[] w = rechnen(level, m);
                Leerenwerk.LOG.info("Leerenwerte aus {} Rezepten in {} ms berechnet", anzahl, (System.nanoTime() - start) / 1_000_000);
                return w;
            }, Util.backgroundExecutor()), new long[1]);
            MERKER.put(m, s);
        }
        s.geprueft[0] = jetzt;
        return s;
    }

    private static double[] rechnen(Level level, RecipeManager m) {
        int n = BuiltInRegistries.ITEM.size();
        double[] w = new double[n];
        Arrays.fill(w, Double.POSITIVE_INFINITY);
        // Bruchstein gibt es umsonst und in jeder Menge. Er behält seinen Wert, auch wenn ein fremdes Rezept ihn noch billiger macht.
        boolean[] fest = new boolean[n];
        BuiltInRegistries.ITEM.getTagOrEmpty(BILLIG).forEach(h -> {
            w[nr(h.value())] = KLEINSTER;
            fest[nr(h.value())] = true;
        });
        funde((item, fe) -> w[nr(item)] = Math.min(w[nr(item)], fe));
        List<Weg> wege = new ArrayList<>();
        for (RecipeHolder<?> h : m.getRecipes()) {
            try {
                Weg weg = weg(level, h.value());
                if (weg != null) {
                    wege.add(weg);
                }
            } catch (RuntimeException e) {
                // Rezepte fremder Mods halten sich nicht immer an die Regeln. Dann fehlt eben dieser Weg.
                Leerenwerk.LOG.debug("Rezept {} übersprungen", h.id(), e);
            }
        }
        verteilen(wege, w, fest);
        // Was nun noch offen ist, entsteht aus nichts Bekanntem: Erze, Beute, Pflanzen. Das ist so viel wert wie das, was man daraus machen kann.
        boolean[] offen = new boolean[n];
        for (int i = 0; i < n; i++) {
            offen[i] = Double.isInfinite(w[i]);
            w[i] = offen[i] ? KLEINSTER : w[i];
        }
        heben(wege, w, offen);
        return w;
    }

    private static void heben(List<Weg> wege, double[] w, boolean[] offen) {
        boolean neu = true;
        for (int runde = 0; neu && runde < RUNDEN; runde++) {
            neu = false;
            for (Weg r : wege) {
                double fehlt = -r.strom;
                for (int i = 0; i < r.aus.length; i++) {
                    fehlt += r.ausMengen[i] * w[r.aus[i]];
                }
                for (int i = 0; i < r.zutaten.length; i++) {
                    fehlt -= r.mengen[i] * kleinster(r.zutaten[i], r.reste[i], w);
                }
                for (int i = 0; i < r.zutaten.length && fehlt > 0.001 * r.stueck; i++) {
                    double soll = kleinster(r.zutaten[i], r.reste[i], w) + fehlt / r.mengen[i];
                    if (Arrays.stream(r.zutaten[i]).allMatch(z -> offen[z] || w[z] * 1.001 >= soll)) {
                        for (int j = 0; j < r.zutaten[i].length; j++) {
                            int z = r.zutaten[i][j];
                            double mitRest = Math.min(UNENDLICH, soll + (r.reste[i][j] < 0 || r.reste[i][j] == z ? 0 : w[r.reste[i][j]]));
                            if (offen[z] && w[z] < mitRest) {
                                w[z] = mitRest;
                                neu = true;
                            }
                        }
                        fehlt = 0;
                    }
                }
            }
        }
    }

    /** Senkt die Werte so lange, bis kein Rezept mehr einen billigeren Weg zeigt. */
    private static void verteilen(List<Weg> wege, double[] w, boolean[] fest) {
        boolean neu = true;
        for (int runde = 0; neu && runde < RUNDEN; runde++) {
            neu = false;
            for (Weg r : wege) {
                double summe = r.strom;
                for (int i = 0; i < r.zutaten.length && summe < Double.POSITIVE_INFINITY; i++) {
                    summe += r.mengen[i] * kleinster(r.zutaten[i], r.reste[i], w);
                }
                double je = Math.clamp(summe / r.stueck, 1, UNENDLICH);
                if (summe < Double.POSITIVE_INFINITY) {
                    for (int a : r.aus) {
                        if (je < w[a] && !fest[a]) {
                            neu |= je < w[a] * 0.9999;
                            w[a] = je;
                        }
                    }
                }
            }
        }
    }

    private static double kleinster(int[] moeglich, int[] reste, double[] w) {
        double k = Double.POSITIVE_INFINITY;
        for (int i = 0; i < moeglich.length; i++) {
            k = Math.min(k, Math.max(0, w[moeglich[i]] - (reste[i] < 0 ? 0 : Math.min(w[reste[i]], w[moeglich[i]]))));
        }
        return k;
    }

    /** Bohrer und Kran holen Neues für Strom. Mit Suchmuster ist auch das Seltenste fast sicher, darum zählt jeder Fund gleich. */
    public static void funde(BiConsumer<Item, Double> ziel) {
        for (int i = 0; i < Bohrplan.schichten().size(); i++) {
            Bohrplan.chancen(i, null).keySet().forEach(x -> ziel.accept(x, 20 * 40 * SPARSAM / ERTRAG));
        }
        Bohrplan.kranChancen().keySet().forEach(x -> ziel.accept(x, 30 * 60 * SPARSAM / ERTRAG));
    }

    /** FE, die das beste Kraftwerk aus einem mB holt */
    public static double brennwert(Fluid f) {
        String id = BuiltInRegistries.FLUID.getKey(f).getPath();
        return id.equals("plasma") ? 4000 : BRENNWERT.getOrDefault(id, 0) * 1.5;
    }

    private static int nr(Item i) {
        return BuiltInRegistries.ITEM.getId(i);
    }

    private static Weg weg(Level level, Recipe<?> r) {
        if (r instanceof Rezept z) {
            double mehr = z.ertrag() && MIT_ERTRAG.contains(z.maschine()) ? ERTRAG : 1;
            // Was nebenbei als Gas in die Turbine kann, ist schon bezahlt und steckt nicht noch einmal im Gegenstand.
            double gas = z.fluessigAus().stream().mapToDouble(f -> f.menge() * brennwert(f.fluid())).sum() * mehr / HOECHSTENS_ZURUECK;
            double stueck = z.ausgaben().stream().mapToDouble(a -> a.anzahl() * (double) a.chance()).sum() * mehr;
            return stueck <= 0 ? null : weg(z.eingaben().stream().map(Rezept.Zutat::zutat).toList(), z.eingaben().stream().mapToDouble(Rezept.Zutat::anzahl).toArray(),
                    z.ausgaben().stream().mapToInt(a -> nr(a.item())).toArray(), z.ausgaben().stream().mapToDouble(a -> a.anzahl() * (double) a.chance() * mehr).toArray(), stueck, (double) z.ticks() * z.fe() * SPARSAM - gas);
        }
        // Werkbank, Ofen, Steinsäge und fremde Maschinen: Ihr Strom zählt nicht, das hält den Wert eher zu klein als zu groß.
        ItemStack aus = r.getResultItem(level.registryAccess());
        List<Ingredient> ein = r.getIngredients().stream().filter(i -> !i.isEmpty()).toList();
        // Manche Rezepte verraten ihre Zutaten nicht, etwa die Rüstungsmuster vom Schmiedetisch.
        if (aus == null || aus.isEmpty() || ein.isEmpty()) {
            return null;
        }
        double[] je = new double[ein.size()];
        Arrays.fill(je, 1);
        return weg(ein, je, new int[] {nr(aus.getItem())}, new double[] {aus.getCount()}, aus.getCount(), 0);
    }

    private static Weg weg(List<Ingredient> ein, double[] mengen, int[] aus, double[] ausMengen, double stueck, double strom) {
        int[][] zutaten = new int[ein.size()][];
        int[][] reste = new int[ein.size()][];
        for (int i = 0; i < zutaten.length; i++) {
            ItemStack[] s = ein.get(i).getItems();
            zutaten[i] = new int[s.length];
            reste[i] = new int[s.length];
            for (int j = 0; j < s.length; j++) {
                zutaten[i][j] = nr(s[j].getItem());
                ItemStack rest = s[j].hasCraftingRemainingItem() ? s[j].getCraftingRemainingItem() : ItemStack.EMPTY;
                reste[i][j] = rest.isEmpty() ? -1 : nr(rest.getItem());
            }
        }
        return new Weg(zutaten, reste, mengen, aus, ausMengen, stueck, strom);
    }
}
