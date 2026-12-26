package io.github.stanis360.sternengiesserei.logic;

import java.util.Locale;
import org.jetbrains.annotations.Nullable;

/** Jedes Metal, das flüssig werden kann. Ob es im Spiel vorkommt, entscheiden die Tags {@code c:ingots/<name>}. */
public enum Metal {
    IRON(1, 0xFF7A3C, 0xD8D8D8),
    COPPER(1, 0xFF8A3A, 0xE77C56),
    GOLD(1, 0xFFC92E, 0xFDE255),
    TIN(1, 0xB9D3E0, 0xC5D8E0),
    LEAD(1, 0x6F78A8, 0x6B7296),
    SILVER(1, 0xCFE6FF, 0xD6E4F0),
    NICKEL(1, 0xD9CE8C, 0xD6CD9A),
    ZINC(1, 0xBFD8B8, 0xC2D3BE),
    ALUMINUM(1, 0xE8D8E6, 0xDADFE6),
    OSMIUM(2, 0x7FB6E8, 0x9FC1DA),
    URANIUM(2, 0x6CE04A, 0x86B05E),
    PLATINUM(2, 0x8FE3F0, 0xA9DDE6),
    IRIDIUM(3, 0xD7C8FF, 0xDCD8EC),
    STEEL(2, 0x9A8C96, 0x7E8088),
    BRONZE(1, 0xE8923C, 0xCB8A45),
    BRASS(1, 0xF2C24A, 0xD9B252),
    ELECTRUM(1, 0xFFE27A, 0xEBD96C),
    INVAR(1, 0xB8BBA0, 0xB7BDB0),
    CONSTANTAN(1, 0xE89A6A, 0xCF9470),
    LUMIUM(3, 0xFFF09A, 0xF5E9A0),
    SIGNALUM(3, 0xFF5A2A, 0xE2603C),
    ENDERIUM(3, 0x1FA89A, 0x2C8278),
    NETHERITE_SCRAP(3, 0x9A5A48, 0x7A5A50),
    NETHERITE(3, 0x6B4A55, 0x4F4850),
    ALLTHEMODIUM(3, 0xFFD23A, 0xF7CE4A),
    VIBRANIUM(4, 0x35E0C0, 0x4CC9B4),
    UNOBTAINIUM(5, 0xC45CF0, 0xB45FDB),
    EMBER_COPPER(1, 0xFF5B1E, 0xE8633A, true),
    STAR_STEEL(2, 0x5C8CFF, 0x7F9BE0, true),
    COMET_GOLD(3, 0xFFF3A8, 0xFFE58A, true),
    NOVA(4, 0xFF6AD5, 0xE77FD0, true),
    MOON_SILVER(4, 0x9FD8FF, 0xCFE4F8, true),
    LIGHTNING_GOLD(5, 0xFFE23C, 0xFFD028, true),
    VOID_STEEL(5, 0x7A3CFF, 0x3A2A66, true),
    /** Kein Metall, aber genauso flüssig: was Sternschnuppen mitbringen. */
    STARLIGHT(1, 0xA9E8FF, 0xA9E8FF);

    /** Ab dieser Tiegelstufe schmilzt es. */
    public final int level;
    /** Farbe, solange es flüssig ist. */
    public final int molten;
    /** Farbe als festes Metall. */
    public final int solid;
    /** Eine Legierung dieser Mod. */
    public final boolean own;

    Metal(int level, int molten, int solid) {
        this(level, molten, solid, false);
    }

    Metal(int level, int molten, int solid, boolean own) {
        this.level = level;
        this.molten = molten;
        this.solid = solid;
        this.own = own;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Nullable
    public static Metal byId(String id) {
        for (Metal metal : values()) {
            if (metal.id().equals(id)) {
                return metal;
            }
        }
        return null;
    }

    /** Eines der drei Sternenmetalle, die nach dem Novametall kommen. */
    public boolean stellar() {
        return this == MOON_SILVER || this == LIGHTNING_GOLD || this == VOID_STEEL;
    }

    /** In welches Sternenmetall sich ein Metall aus Allthemodium verwandelt, wenn die Mod nicht mehr da ist. */
    @Nullable
    public Metal heir() {
        return switch (this) {
            case ALLTHEMODIUM -> MOON_SILVER;
            case VIBRANIUM -> LIGHTNING_GOLD;
            case UNOBTAINIUM -> VOID_STEEL;
            default -> null;
        };
    }

    /** Das Metall, das der Ausbau auf die nächste Stufe kostet. */
    public static Metal forUpgrade(int level) {
        return switch (level) {
            case 1 -> EMBER_COPPER;
            case 2 -> STAR_STEEL;
            case 3 -> COMET_GOLD;
            default -> NOVA;
        };
    }
}
