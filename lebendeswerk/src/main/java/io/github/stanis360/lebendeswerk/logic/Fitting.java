package io.github.stanis360.lebendeswerk.logic;

import java.util.Locale;

/** Ein Möbelstück, immer einen Block groß. Höhen in Pixeln, {@code seat} ist 0, wo man nicht sitzen kann. Kennt nichts von Minecraft. */
public enum Fitting {
    NIGHTSTAND("Nt", 10, 0, 9), WARDROBE("Wa", 16, 0, 0), LAMP("La", 16, 0, 14), PLANT("Pl", 14, 0, 0),
    FRIDGE("Fr", 16, 0, 0), STOVE("St", 16, 0, 4), COUNTER("Co", 16, 0, 0), SINK("Si", 16, 0, 0),
    CHAIR("Ch", 8, 8, 0), TABLE("Ta", 14, 0, 0), LOW_TABLE("Lt", 7, 0, 0), SOFA_LEFT("Sl", 8, 8, 0), SOFA_RIGHT("Sr", 8, 8, 0),
    SHELF("Sh", 16, 0, 0), FIREPLACE("Fi", 16, 0, 14), DESK("De", 14, 0, 8),
    TOILET("To", 8, 8, 0), BASIN("Ba", 14, 0, 0), TUB("Tu", 9, 4, 0),
    WORKBENCH("Wb", 16, 0, 0), SAW("Sa", 14, 0, 0), CRATE("Cr", 14, 0, 0), PLANTER("Pn", 12, 0, 0), TREE("Tr", 8, 0, 0),
    /** Ein Regal, das zeigt, was im Lager ist. Steht immer zu dritt übereinander. */
    RACK("Rk", 16, 0, 0);

    final String code;
    public final int height;
    public final int seat;
    public final int light;

    Fitting(String code, int height, int seat, int light) {
        this.code = code;
        this.height = height;
        this.seat = seat;
        this.light = light;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
