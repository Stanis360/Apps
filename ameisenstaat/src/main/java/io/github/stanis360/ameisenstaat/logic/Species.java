package io.github.stanis360.ameisenstaat.logic;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** Ameisenarten. Jede arbeitet in bestimmten Kammern besser, Mischlinge erben beide Gaben. */
public enum Species implements StringRepresentable {
    MEADOW(0x6B3F24, 0x9A6238),
    FIRE(0x9E2A14, 0xE8632A, Chamber.SMELT),
    LEAFCUTTER(0x7A4A1E, 0xB98238, Chamber.HARVEST, Chamber.FUNGUS),
    WEAVER(0x2F6B3A, 0x6FBF5E, Chamber.CRAFT),
    WANDERER(0x1F2230, 0x4A5270, Chamber.SORT, Chamber.GATHER),
    HONEYPOT(0xA8690F, 0xFFC23C, Chamber.BROOD);

    public static final Codec<Species> CODEC = StringRepresentable.fromEnum(Species::values);

    /** Farbe von Kopf und Brust, Farbe des Hinterleibs. */
    public final int body;
    public final int belly;
    private final Chamber[] gifts;

    Species(int body, int belly, Chamber... gifts) {
        this.body = body;
        this.belly = belly;
        this.gifts = gifts;
    }

    public boolean likes(Chamber chamber) {
        for (Chamber gift : gifts) {
            if (gift == chamber) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
