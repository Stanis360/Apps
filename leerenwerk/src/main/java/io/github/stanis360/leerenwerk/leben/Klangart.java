package io.github.stanis360.leerenwerk.leben;

import io.github.stanis360.leerenwerk.maschine.MaschinenBlock;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/** Welche Maschine wie klingt. Zu jeder Klangart gehört eine Schleife. */
public enum Klangart {
    MAHLEN("brecher", "muehle"),
    WALZEN("walzwerk", "drahtzieher", "magnetabscheider", "zentrifuge", "magnetkran"),
    LICHTBOGEN("lichtbogenofen"),
    GLUT("legierungsofen", "giesserei"),
    BLUBBERN("saeurebad", "mischreaktor", "trennsaeule", "elektrolysebad", "kristallzuechter"),
    KAELTE("gasverfluessiger", "kaeltekammer", "vakuumkammer", "nebelfaenger"),
    SURREN("waferschneider", "lithograf", "bestuecker", "chipfertigung", "pruefstand", "beutesimulator"),
    SINGEN("laserschneider", "teilchenring", "materiedrucker"),
    GLUCKERN("pflanzenkammer", "baumkammer", "naehrstoffmischer", "zelltank"),
    BOHREN("leerenbohrer"),
    SCHWUNGRAD("schwungrad"),
    TURBINE("gasturbine"),
    PLASMA("plasmakraftwerk"),
    WELT("weltmaschine"),
    ERDWAERME("erdwaerme"),
    LEERE("leerenkraftwerk");

    private static final Map<Block, Klangart> JE_BLOCK = new IdentityHashMap<>();
    private final String[] maschinen;

    Klangart(String... maschinen) {
        this.maschinen = maschinen;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Akku, Tank und Spiegelturm bleiben still. */
    @Nullable
    public static Klangart von(Block block) {
        if (JE_BLOCK.isEmpty()) {
            for (Klangart k : values()) {
                for (String m : k.maschinen) {
                    JE_BLOCK.put(BuiltInRegistries.BLOCK.get(io.github.stanis360.leerenwerk.Leerenwerk.id(m)), k);
                }
            }
            for (var m : io.github.stanis360.leerenwerk.Register.MASCHINE.values()) {
                // Eine neue Maschine ohne Eintrag oben klingt wenigstens nach ihrer Familie.
                JE_BLOCK.putIfAbsent(m.get(), switch (((MaschinenBlock) m.get()).art().familie()) {
                    case "zerlegen" -> MAHLEN;
                    case "schmelzen" -> GLUT;
                    case "chemie" -> BLUBBERN;
                    case "elektronik" -> SURREN;
                    case "leben" -> GLUCKERN;
                    default -> SINGEN;
                });
            }
        }
        return JE_BLOCK.get(block);
    }
}
