package io.github.stanis360.sternweber.client;

import net.minecraft.client.Minecraft;

/** Eigene Klasse, damit der Server beim Laden des Stabs keine Bildschirme anfasst. */
public final class WandScreens {
    private WandScreens() {}

    public static void open() {
        Minecraft.getInstance().setScreen(new WandScreen());
    }
}
