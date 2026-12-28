package io.github.stanis360.leerenwerk.versand;

import com.google.gson.Gson;
import io.github.stanis360.leerenwerk.Leerenwerk;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

/** Die Großaufträge. Die Liste steht in tools/inhalt.py, die Mengen gelten für Rang 1 und wachsen mit dem Rang. */
public final class Auftragsliste {
    public record Posten(String id, int menge) {
        public Item item() {
            return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        }
    }

    public record Auftrag(String id, int rang, int siegel, List<Posten> posten) {}

    private record Datei(List<Auftrag> auftraege) {}

    public static final int RAENGE = 10;
    /** So viele Aufträge braucht jeder Rang. */
    public static final int JE_RANG = 3;
    public static final List<Auftrag> ALLE = laden();

    private Auftragsliste() {}

    private static List<Auftrag> laden() {
        try (Reader r = new InputStreamReader(Auftragsliste.class.getResourceAsStream("/leerenwerk/inhalt.json"), StandardCharsets.UTF_8)) {
            return new Gson().fromJson(r, Datei.class).auftraege();
        } catch (Exception e) {
            Leerenwerk.LOG.error("Die Großaufträge fehlen", e);
            return List.of();
        }
    }

    @Nullable
    public static Auftrag von(String id) {
        return ALLE.stream().filter(a -> a.id().equals(id)).findFirst().orElse(null);
    }

    public static int rang(int erledigt) {
        return Math.min(RAENGE, 1 + erledigt / JE_RANG);
    }

    /** Jeder Rang verlangt die Hälfte mehr. Gerundet auf glatte Zahlen. */
    public static int menge(Posten p, int rang) {
        double n = p.menge() * Math.pow(1.5, rang - 1);
        double stufe = Math.pow(10, Math.max(0, Math.floor(Math.log10(n)) - 1));
        return (int) (Math.round(n / stufe) * stufe);
    }

    public static int siegel(Auftrag a, int rang) {
        return a.siegel() + rang / 2;
    }
}
