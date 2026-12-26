package io.github.stanis360.flickwerk.compat;

import io.github.stanis360.flickwerk.Content;
import io.github.stanis360.flickwerk.Flickwerk;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

@JeiPlugin
public final class JeiCompat implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return Flickwerk.id("jei");
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addIngredientInfo(Content.TALISMANS.stream().map(item -> item.toStack()).toList(), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.flickwerk.talisman"));
    }
}
