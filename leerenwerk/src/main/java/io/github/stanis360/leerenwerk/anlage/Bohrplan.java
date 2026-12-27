package io.github.stanis360.leerenwerk.anlage;

import com.google.gson.Gson;
import io.github.stanis360.leerenwerk.Leerenwerk;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/** Was Leerenbohrer und Magnetkran finden. Die Listen stehen in tools/inhalt.py. */
public final class Bohrplan {
    public record Fund(String id, double gewicht) {}

    public record Schicht(int tiefe, List<Fund> funde) {}

    private record Datei(List<Schicht> bohrer, List<Fund> kran) {}

    private static final Datei PLAN = laden();
    /** So viel fördert eine tiefe Schicht aus der Schicht darüber. */
    private static final double DARUEBER = 0.25;
    public static final double FILTER = 5;

    private Bohrplan() {}

    private static Datei laden() {
        try (Reader r = new InputStreamReader(Bohrplan.class.getResourceAsStream("/leerenwerk/inhalt.json"), StandardCharsets.UTF_8)) {
            return new Gson().fromJson(r, Datei.class);
        } catch (Exception e) {
            throw new IllegalStateException("inhalt.json fehlt, bitte tools/daten.py ausführen", e);
        }
    }

    public static List<Schicht> schichten() {
        return PLAN.bohrer();
    }

    public static List<Fund> kran() {
        return PLAN.kran();
    }

    /** Welche Schicht in dieser Tiefe liegt, gezählt ab 0. */
    public static int schicht(double tiefe) {
        int n = 0;
        while (n + 1 < PLAN.bohrer().size() && PLAN.bohrer().get(n + 1).tiefe() <= tiefe + 0.01) {
            n++;
        }
        return n;
    }

    private static void dazu(Map<Item, Double> ziel, List<Fund> funde, double anteil) {
        double summe = funde.stream().mapToDouble(Fund::gewicht).sum();
        for (Fund f : funde) {
            BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(f.id())).ifPresentOrElse(i -> ziel.merge(i, f.gewicht() / summe * anteil, Double::sum),
                    () -> Leerenwerk.LOG.error("Unbekannter Fund: {}", f.id()));
        }
    }

    /** Anteile, die zusammen 1 ergeben. */
    public static Map<Item, Double> chancen(int schicht, Item filter) {
        Map<Item, Double> aus = new LinkedHashMap<>();
        dazu(aus, PLAN.bohrer().get(schicht).funde(), schicht == 0 ? 1 : 1 - DARUEBER);
        if (schicht > 0) {
            dazu(aus, PLAN.bohrer().get(schicht - 1).funde(), DARUEBER);
        }
        aus.computeIfPresent(filter, (i, w) -> w * FILTER);
        return normiert(aus);
    }

    public static Map<Item, Double> kranChancen() {
        Map<Item, Double> aus = new LinkedHashMap<>();
        dazu(aus, PLAN.kran(), 1);
        return normiert(aus);
    }

    private static Map<Item, Double> normiert(Map<Item, Double> m) {
        double summe = m.values().stream().mapToDouble(d -> d).sum();
        m.replaceAll((i, w) -> w / summe);
        return m;
    }
}
