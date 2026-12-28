package io.github.stanis360.leerenwerk.ausruestung;

import java.util.EnumSet;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/** Was sich in Anzug und Bohrer einbauen lässt. Der Name der Konstante steckt in der Id des Gegenstands und in den Texten. */
public enum Modul {
    NACHTSICHT(Teil.HELM), ATMUNG(Teil.HELM), WERKSTATTBLICK(Teil.HELM), VERSORGER(Teil.HELM, Teil.JACKE),
    KRAFTSCHILD(Teil.JACKE, Teil.HOSE), RUECKENLADER(Teil.JACKE), REICHWEITE(Teil.JACKE), HITZESCHUTZ(Teil.JACKE, Teil.HOSE),
    TEMPO(Teil.HOSE), STUFENSTEIGER(Teil.STIEFEL), SPRUNG(Teil.STIEFEL), DAEMPFER(Teil.STIEFEL),
    GLUECK(Teil.BOHRER), BEHUTSAM(Teil.BOHRER), ME_SENDER(Teil.BOHRER),
    /** Vergrößert nur den Speicher und darf darum mehrfach hinein. */
    ZUSATZAKKU(Teil.HELM, Teil.JACKE, Teil.HOSE, Teil.STIEFEL, Teil.BOHRER),
    /** Belohnung der Großaufträge: Der Strom geht nie aus. */
    STERNAKKU(Teil.HELM, Teil.JACKE, Teil.HOSE, Teil.STIEFEL, Teil.BOHRER);

    public enum Teil {
        HELM, JACKE, HOSE, STIEFEL, BOHRER;

        public String text() {
            return "leerenwerk.ausruestung.teil." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private final Set<Teil> teile;

    Modul(Teil erstes, Teil... weitere) {
        teile = EnumSet.of(erstes, weitere);
    }

    public Set<Teil> teile() {
        return teile;
    }

    public boolean mehrfach() {
        return this == ZUSATZAKKU;
    }

    /** Akkus wirken immer, da gibt es nichts umzuschalten. */
    public boolean schaltbar() {
        return this != ZUSATZAKKU && this != STERNAKKU;
    }

    public String wort() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    public String id() {
        return !schaltbar() ? wort() : (teile.contains(Teil.BOHRER) ? "bohrermodul_" : "anzugmodul_") + wort();
    }

    @Nullable
    public static Modul von(String id) {
        for (Modul m : values()) {
            if (m.id().equals(id)) {
                return m;
            }
        }
        return null;
    }
}
