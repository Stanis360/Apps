package io.github.stanis360.himmelszentrale.hub;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Die Reiter der Zentrale. */
public enum Group {
    RESOURCES, POWER, NATURE, WORK;

    public Component title() {
        return Component.translatable("gui.himmelszentrale.group." + name().toLowerCase(Locale.ROOT));
    }

    public static Group byId(int id) {
        return values()[Math.clamp(id, 0, values().length - 1)];
    }
}
