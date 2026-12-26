package io.github.stanis360.waldriese.compat;

import io.github.stanis360.waldriese.WaldContent;
import io.github.stanis360.waldriese.Waldriese;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Erklärt in JEI, wie Boden, Nest und Setzling zusammengehören. */
@JeiPlugin
public final class JeiCompat implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return Waldriese.id("jei");
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addItemStackInfo(WaldContent.SOIL_ITEM.toStack(), Component.translatable("jei.waldriese.forest_soil"));
        registration.addItemStackInfo(WaldContent.NEST_ITEM.toStack(), Component.translatable("jei.waldriese.nest"));
        registration.addItemStackInfo(WaldContent.SPROUT.toStack(), Component.translatable("jei.waldriese.giant_sprout"));
    }
}
