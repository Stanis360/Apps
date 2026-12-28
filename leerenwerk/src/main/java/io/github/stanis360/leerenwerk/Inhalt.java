package io.github.stanis360.leerenwerk;

import com.google.gson.Gson;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/** Die Inhaltsliste, die tools/daten.py aus tools/inhalt.py schreibt. */
public record Inhalt(List<String> items, Map<String, String> gruppen, List<Block> bloecke, List<Fluid> fluessig, List<Maschine> maschinen) {
    public record Block(String id, String art, int licht) {}

    public record Fluid(String id, int farbe, boolean gas, int brennwert) {}

    /** ein, proben, aus und so weiter: wie viele Fächer und Tanks die Rezepte dieser Maschine höchstens brauchen. */
    public record Maschine(String id, String familie, int fe, int ein, int proben, int aus, int fluessig_ein, int fluessig_aus) {
        /** Mit einer oder zwei Zutaten hängt die Maschine oft direkt am Bohrer, dann kommen viele Sorten auf einmal. */
        public int faecherEin() {
            return ein == 0 ? 0 : ein == 1 ? 6 : Math.min(6, Math.max(4, ein + 1));
        }

        public int faecherProben() {
            return proben == 0 ? 0 : 4;
        }

        public int faecherAus() {
            return aus == 0 ? 0 : Math.min(6, Math.max(2, aus + 1));
        }

        /** Nur wo Rohstoffe gewonnen werden, darf ein Ertragsmodul mehr herausholen. */
        public boolean ertrag() {
            return familie.equals("zerlegen") || familie.equals("leben");
        }
    }

    public static final Inhalt ALLES = laden();

    private static Inhalt laden() {
        try (Reader r = new InputStreamReader(Inhalt.class.getResourceAsStream("/leerenwerk/inhalt.json"), StandardCharsets.UTF_8)) {
            return new Gson().fromJson(r, Inhalt.class);
        } catch (Exception e) {
            throw new IllegalStateException("inhalt.json fehlt, bitte tools/daten.py ausführen", e);
        }
    }
}
