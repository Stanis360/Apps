package io.github.stanis360.lebendeswerk.work;

import io.github.stanis360.lebendeswerk.logic.Material;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;

/** Säfte und Gase gibt es nur im Haus. Der Schlüssel ist ein Name oder ein Name mit Stoff, etwa {@code pulp:iron}. */
public final class Juices {
    public static final String WATER = "water";
    public static final String BILE = "bile";
    /** Zersetztes Erz, noch schmutzig. */
    public static final String PULP = "pulp:";
    /** Von der Niere gereinigt. */
    public static final String ESSENCE = "essence:";

    public static final String OXYGEN = "oxygen";
    public static final String HYDROGEN = "hydrogen";
    public static final String CHLORINE = "chlorine";
    public static final String BRINE = "brine";
    public static final String ACID = "acid";

    private Juices() {}

    public static Component name(String juice) {
        int at = juice.indexOf(':');
        return at < 0 ? Component.translatable("juice.lebendeswerk." + juice)
                : Component.translatable("juice.lebendeswerk." + juice.substring(0, at), material(juice.substring(at + 1)));
    }

    public static Component material(String material) {
        String key = "material.lebendeswerk." + material;
        if (Language.getInstance().has(key)) {
            return Component.translatable(key);
        }
        StringBuilder out = new StringBuilder();
        for (String word : material.split("[_/]")) {
            if (!word.isEmpty()) {
                out.append(out.isEmpty() ? "" : " ").append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            }
        }
        // Der Server kennt nur Englisch, deshalb trotzdem den Schlüssel mitschicken.
        return Component.translatableWithFallback(key, out.toString());
    }

    public static int color(String juice) {
        int at = juice.indexOf(':');
        if (at < 0) {
            return switch (juice) {
                case BILE -> 0x7FC832;
                case OXYGEN -> 0xA6E4FF;
                case HYDROGEN -> 0xFFC2DC;
                case CHLORINE -> 0xDDF5A0;
                case BRINE -> 0xB9C9C4;
                case ACID -> 0xE8D820;
                default -> 0x3F76E4;
            };
        }
        int color = Material.color(juice.substring(at + 1));
        // Schmutziges ist dunkler.
        return juice.startsWith(PULP) ? (color >> 1 & 0x7F7F7F) + 0x181410 : color;
    }
}
