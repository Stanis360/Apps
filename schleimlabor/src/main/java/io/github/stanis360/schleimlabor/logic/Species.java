package io.github.stanis360.schleimlabor.logic;

import java.util.Locale;
import org.jetbrains.annotations.Nullable;

/** Alle Schleimarten. Die ersten fünf gibt es als Probe, den Rest nur durch Kreuzen. */
public enum Species {
    WATER(0x3F8FE8, 0x1C4FA8, null, null),
    TREE(0xB98A4A, 0x6B4420, null, null),
    STONE(0x9AA0A6, 0x565C63, null, null),
    MEADOW(0x7CCB4B, 0x3B7A22, null, null),
    EMBER(0xFF8A2B, 0xB52A0E, null, null),
    PRESS(0x7E8FB8, 0x3C476B, STONE, TREE),
    MIXER(0xC77DF0, 0x6E2FA3, WATER, TREE),
    FROST(0xA8E6FF, 0x4FA3D1, WATER, STONE),
    GARDENER(0x39B86B, 0x14663A, WATER, MEADOW),
    SAW(0xE8B65A, 0x96602A, PRESS, TREE),
    DYE(0xFF7DB6, 0xB02A74, MIXER, MEADOW),
    BREW(0x5B4BD6, 0x2B1E80, MIXER, EMBER),
    MOUNTAIN(0x5E6F6A, 0x2E3A37, FROST, EMBER),
    KING(0xFFD84A, 0xC98A12, BREW, MOUNTAIN);

    public final int body;
    public final int core;
    @Nullable
    public final Species mother;
    @Nullable
    public final Species father;

    Species(int body, int core, @Nullable Species mother, @Nullable Species father) {
        this.body = body;
        this.core = core;
        this.mother = mother;
        this.father = father;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Ob man sie mit der Petrischale aus der Welt holen kann. */
    public boolean wild() {
        return mother == null;
    }

    /** Die neue Art, die aus zwei Eltern entstehen kann. */
    @Nullable
    public static Species cross(Species a, Species b) {
        for (Species species : values()) {
            if (species.mother == a && species.father == b || species.mother == b && species.father == a) {
                return species;
            }
        }
        return null;
    }
}
