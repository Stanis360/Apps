package io.github.stanis360.beutegolem.compat;

import io.github.stanis360.beutegolem.Beutegolem;
import io.github.stanis360.beutegolem.ModContent;
import io.github.stanis360.beutegolem.data.Area;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/** Zeigt in JEI, wo der Golem welche seltenen Dinge findet. */
@JeiPlugin
public final class JeiCompat implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return Beutegolem.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new AreaCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (Minecraft.getInstance().level != null) {
            registration.addRecipes(AreaCategory.TYPE, Area.active(Minecraft.getInstance().level.registryAccess()));
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(ModContent.GATE.toStack(), AreaCategory.TYPE);
    }
}
