package io.github.stanis360.wurmloch.block;

/** Was die Maschine gerade tut oder was ihr fehlt. Steht groß im Menü. */
public enum Status {
    RUNNING, NEED, NO_POWER, FULL, NEED_TIER, PAUSED, DONE, NEED_FRAME;

    public String key() {
        return "status.wurmloch." + name().toLowerCase(java.util.Locale.ROOT);
    }
}
