package io.github.stanis360.lebendeswerk.logic;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Wofür ein Raum da ist. Wohnräume geben absichtlich keine Boni. Jeder hat zwei Grundrisse: einen mit einer geschlossenen Wand am Kopfende und
 * einen für Räume, die nach allen Seiten offen sind. Die erste Zeile liegt am Kopfende, die Buchstaben sind das Möbel und wohin es schaut
 * (N zum Kopfende). Kennt nichts von Minecraft.
 */
public enum RoomKind {
    /** Platz für ein Organ. */
    ORGAN("", ""),
    /** Leer, zum selbst Einrichten. */
    EMPTY("", ""),
    BEDROOM("NtS BhN BhN NtS | . BfN BfN . | . . . . | LaE . . WaW", "NtS . . WaS | . BhN BhN . | . BfN BfN . | LaE . . PlN"),
    KITCHEN("FrS StS CoS SiS | . ChS ChS . | . TaW TaE . | PlE . . PlW", "FrS . . SiS | . ChS ChS . | . TaW TaE . | StN . . CoN"),
    LOUNGE("PlS FiS FiS LaS | . LtW LtE . | . SlN SrN . | ShN . . PlN", "PlS . . LaS | . LtW LtE . | . SlN SrN . | ShN . . ShN"),
    LIBRARY("ShS ShS ShS ShS | . ChS . . | . DeW DeE . | ShN . . LaN", "ShS . . ShS | . ChS . . | . DeW DeE . | ShN . . LaN"),
    BATH("ToS BaS BaS PlS | . . . . | . TuW TuE . | LaE . . PlW", "ToS . . BaS | . TuW TuE . | . . . . | LaE . . PlW"),
    WORKSHOP("CrS WbS SaS CrS | . . . . | . TaW TaE . | ShN . . CrN", "CrS . . ShS | . WbS SaS . | . . . . | CrN . . LaN"),
    GARDEN("PlS PnS PnS PlS | . TrN TrE . | . TrW TrS . | PnN . . PnN", "PlS . . PnS | . TrN TrE . | . TrW TrS . | PnN . . PlN"),
    /** Zeigt das Lager vom ME-Netz oder den eigenen Vorrat. */
    STORE("RkS RkS RkS RkS | . . . . | . . . . | RkN . . RkN", "RkS . . RkS | . RkN RkN . | . RkS RkS . | RkN . . RkN");

    /** {@code u} zählt von links nach rechts, wenn man zum Kopfende schaut, {@code v} vom Eingang zum Kopfende. {@code turn} sind Vierteldrehungen im Uhrzeigersinn. */
    record Item(Plan.Look look, Fitting fitting, int u, int v, int turn) {}

    final List<Item> wall;
    final List<Item> island;

    RoomKind(String wall, String island) {
        this.wall = parse(wall);
        this.island = parse(island);
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public boolean furnished() {
        return !wall.isEmpty();
    }

    private static List<Item> parse(String text) {
        List<Item> out = new ArrayList<>();
        String[] rows = text.split("\\|");
        for (int r = 0; r < rows.length && !text.isEmpty(); r++) {
            String[] cells = rows[r].trim().split(" +");
            for (int u = 0; u < 4; u++) {
                if (cells[u].length() == 3) {
                    String code = cells[u].substring(0, 2);
                    Plan.Look look = code.equals("Bh") ? Plan.Look.BED_HEAD : code.equals("Bf") ? Plan.Look.BED_FOOT : Plan.Look.FITTING;
                    Fitting fitting = null;
                    for (Fitting f : Fitting.values()) {
                        fitting = f.code.equals(code) ? f : fitting;
                    }
                    out.add(new Item(look, fitting, u, 3 - r, "NESW".indexOf(cells[u].charAt(2))));
                }
            }
        }
        return List.copyOf(out);
    }

    /** Ein eingerichteter Raum. {@code turn} dreht ihn weiter. */
    public record Use(RoomKind kind, int turn) {
        public static final Use DEFAULT = new Use(ORGAN, 0);

        @Override
        public String toString() {
            return kind.id() + "/" + turn;
        }

        public static Use of(String text) {
            String[] parts = text.split("/");
            for (RoomKind kind : values()) {
                if (kind.id().equals(parts[0])) {
                    return new Use(kind, parts.length > 1 && parts[1].matches("[0-3]") ? parts[1].charAt(0) - '0' : 0);
                }
            }
            return DEFAULT;
        }
    }
}
