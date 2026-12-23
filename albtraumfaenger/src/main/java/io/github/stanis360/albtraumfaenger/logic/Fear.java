package io.github.stanis360.albtraumfaenger.logic;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** Die sechs Ängste. Jede hat ein eigenes Wesen, einen eigenen Angriff, eine Gabe und eine Arbeit für gezähmte Albträume. */
public enum Fear implements StringRepresentable {
    /** Schatten kreisen dich ein. Gabe: Nachtsicht. Arbeit: hält Monster fern. */
    DARK(0x8A4BFF, 0xFF5C8A),
    /** Wellen, über die man springt. Gabe: Atmen unter Wasser. Arbeit: sammelt Gegenstände ein. */
    DEEP(0x1FA8B8, 0x7BFFF0),
    /** Glut fällt vom Himmel. Gabe: Feuerfest. Arbeit: heizt Öfen. */
    FIRE(0xE2541B, 0xFFC247),
    /** Der Boden trägt nur noch an einer Stelle. Gabe: kein Fallschaden. Arbeit: trägt Gegenstände. */
    HEIGHT(0x8FB7E8, 0xFFFFFF),
    /** Wer sich bewegt, wird gehört. Gabe: Monster bemerken dich nicht. Arbeit: hütet Tiere. */
    SILENCE(0x1E7A6E, 0x4DF0C8),
    /** Ein Maul saugt dich an. Gabe: nie wieder hungrig. Arbeit: erntet Felder. */
    HUNGER(0xB8324A, 0xFFB08A);

    public static final Codec<Fear> CODEC = StringRepresentable.fromEnum(Fear::values);
    private static final int BITS = 3;

    /** Grundfarbe und Leuchtfarbe. */
    public final int color;
    public final int glow;

    Fear(int color, int glow) {
        this.color = color;
        this.glow = glow;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String getSerializedName() {
        return key();
    }

    /** Verpackt bis zu drei Ängste in eine Zahl, damit sie mit dem Wesen zum Spieler reist. */
    public static int pack(List<Fear> fears) {
        int packed = 0;
        for (int i = fears.size() - 1; i >= 0; i--) {
            packed = packed << BITS | fears.get(i).ordinal() + 1;
        }
        return packed;
    }

    public static List<Fear> unpack(int packed) {
        List<Fear> fears = new ArrayList<>();
        for (int rest = packed; rest != 0; rest >>= BITS) {
            fears.add(values()[(rest & (1 << BITS) - 1) - 1]);
        }
        return fears;
    }
}
