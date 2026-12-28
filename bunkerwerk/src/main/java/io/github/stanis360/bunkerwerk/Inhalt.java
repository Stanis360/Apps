package io.github.stanis360.bunkerwerk;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Liest einmal beim Start, was tools/daten.py nach bunkerwerk/inhalt.json geschrieben hat. */
public final class Inhalt {
    public record Ware(String item, int anzahl) {}

    public record Halle(String id, int farbe, List<Ware> preis) {}

    public record Maschine(String id, String halle, int fe) {}

    public record Gegenstand(String id, String art, int stufe) {}

    public record Fluid(String id, int farbe, boolean gas) {}

    public record Block(String id, String art, int licht, String von) {}

    public record Fund(String item, double gewicht) {}

    public record Schicht(int ab, List<Fund> funde) {}

    public record Quelle(int ab, String fluid, int menge) {}

    private static final class Datei {
        List<Halle> hallen;
        List<Maschine> maschinen;
        List<Gegenstand> gegenstaende;
        List<Fluid> fluide;
        List<Block> bloecke;
        List<Schicht> bohrer;
        List<Fund> schrott;
        List<Quelle> brunnen;
        @SerializedName("startkiste")
        List<Ware> startkiste;
        Map<String, Integer> brennwert;
    }

    private static final Datei D = lesen();
    public static final List<Halle> HALLEN = D.hallen;
    public static final List<Maschine> MASCHINEN = D.maschinen;
    public static final List<Gegenstand> GEGENSTAENDE = D.gegenstaende;
    public static final List<Fluid> FLUIDE = D.fluide;
    public static final List<Block> BLOECKE = D.bloecke;
    /** Die Schichten ersetzen einander: es gilt die letzte, deren {@code ab} erreicht ist. */
    public static final List<Schicht> BOHRER = D.bohrer;
    public static final List<Fund> SCHROTT = D.schrott;
    /** {@code ab} ist die Einstellung am Tiefbrunnen: 0 Wasser, 1 Öl, 2 Gas, 3 Metallsole. */
    public static final List<Quelle> BRUNNEN = D.brunnen;
    public static final List<Ware> STARTKISTE = D.startkiste;
    public static final Map<String, Integer> BRENNWERT = D.brennwert;
    private static final Map<String, Halle> NACH_ID = new LinkedHashMap<>();

    static {
        HALLEN.forEach(h -> NACH_ID.put(h.id, h));
    }

    private Inhalt() {}

    public static Halle halle(String id) {
        return NACH_ID.get(id);
    }

    private static Datei lesen() {
        try (var r = new InputStreamReader(Inhalt.class.getResourceAsStream("/bunkerwerk/inhalt.json"), StandardCharsets.UTF_8)) {
            return new Gson().fromJson(r, Datei.class);
        } catch (Exception e) {
            throw new IllegalStateException("bunkerwerk/inhalt.json fehlt oder ist kaputt", e);
        }
    }
}
