package io.github.stanis360.himmelszentrale.hub;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;

/** Etwas ohne festen Platz in der Welt, zum Beispiel ein Flux-Netz. */
public record Extra(String id, Group group, Item icon, Component name, Report report) {
    @FunctionalInterface
    public interface Source {
        List<Extra> all();
    }
}
