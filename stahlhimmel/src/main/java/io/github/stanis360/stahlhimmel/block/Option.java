package io.github.stanis360.stahlhimmel.block;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Ein Knopf im Menü. id bleibt gleich, auch wenn neue Rezepte dazukommen. */
public record Option(String id, ItemStack icon, Component name, Component detail, int tier) {}
