package io.github.stanis360.lebendeswerk.work;

import io.github.stanis360.lebendeswerk.logic.Material;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;

/** Säfte gibt es nur im Körper. Der Schlüssel ist ein Name oder ein Name mit Stoff, etwa {@code pulp:iron}. */
public final class Juices {
    public static final String WATER = "water";
    public static final String BILE = "bile";
    /** Zersetztes Erz, noch schmutzig. */
    public static final String PULP = "pulp:";
    /** Von der Niere gereinigt. */
    public static final String ESSENCE = "essence:";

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
            return juice.equals(BILE) ? 0x9BE83C : 0x3F76E4;
        }
        int color = Material.color(juice.substring(at + 1));
        // Schmutziges ist dunkler.
        return juice.startsWith(PULP) ? (color >> 1 & 0x7F7F7F) + 0x181410 : color;
    }
}
