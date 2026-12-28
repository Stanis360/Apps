package io.github.stanis360.wurmloch.block;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Ein Knopf im Menü. */
public record Option(ItemStack icon, Component name, Component detail, int tier) {}
