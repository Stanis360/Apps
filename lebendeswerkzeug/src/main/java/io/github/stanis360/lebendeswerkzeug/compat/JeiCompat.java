package io.github.stanis360.lebendeswerkzeug.compat;

import io.github.stanis360.lebendeswerkzeug.Content;
import io.github.stanis360.lebendeswerkzeug.LebendesWerkzeug;
import io.github.stanis360.lebendeswerkzeug.logic.LifeMath;
import io.github.stanis360.lebendeswerkzeug.tool.Growth;
import java.util.List;
import java.util.stream.Stream;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Erklärt in JEI, was kein Rezept hat: Schlüpfen, Wachsen und Ableger. */
@JeiPlugin
public final class JeiCompat implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return LebendesWerkzeug.id("jei");
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        info(registration, List.of(Content.EGG_ITEM.toStack()), Component.translatable("jei.lebendeswerkzeug.egg"));
        info(registration, List.of(Content.TOOL.toStack()), Component.translatable("jei.lebendeswerkzeug.tool"));
        info(registration, Content.OFFSHOOTS.values().stream().map(item -> item.toStack()).toList(), Component.translatable("jei.lebendeswerkzeug.offshoot"));
        for (int stage = 2; stage <= LifeMath.STAGES; stage++) {
            info(registration, Stream.of(Growth.metal(stage).getItems()).toList(), Component.translatable("jei.lebendeswerkzeug.growth", stage, LifeMath.metalNeeded(stage - 1)));
        }
    }

    private static void info(IRecipeRegistration registration, List<ItemStack> items, Component text) {
        if (!items.isEmpty()) {
            registration.addIngredientInfo(items, VanillaTypes.ITEM_STACK, text);
        }
    }
}
