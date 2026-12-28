package io.github.stanis360.bunkerwerk.compat;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import io.github.stanis360.bunkerwerk.Bunkerwerk;
import io.github.stanis360.bunkerwerk.Inhalt;
import io.github.stanis360.bunkerwerk.Register;
import io.github.stanis360.bunkerwerk.client.MaschinenScreen;
import io.github.stanis360.bunkerwerk.client.PultScreen;
import io.github.stanis360.bunkerwerk.maschine.MaschinenBE;
import io.github.stanis360.bunkerwerk.maschine.Rezept;
import io.github.stanis360.bunkerwerk.maschine.Rezepte;
import io.github.stanis360.bunkerwerk.net.Netz;
import io.github.stanis360.bunkerwerk.net.WerksMenu;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.gui.handlers.IGuiClickableArea;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

/** Bindet JEI an. Diese Klasse lädt nur JEI selbst, ohne JEI rührt sie niemand an. */
@JeiPlugin
public final class JeiAnbindung implements IModPlugin {
    private static final Map<String, RecipeType<RecipeHolder<Rezept>>> ART = new LinkedHashMap<>();

    static {
        Inhalt.MASCHINEN.forEach(m -> ART.put(m.id(), RecipeType.createRecipeHolderType(Bunkerwerk.id(m.id()))));
    }

    @Override
    public ResourceLocation getPluginUid() {
        return Bunkerwerk.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration r) {
        ART.forEach((id, art) -> r.addRecipeCategories(new JeiKategorie(art, id, r.getJeiHelpers().getGuiHelper())));
    }

    @Override
    public void registerRecipes(IRecipeRegistration r) {
        ART.forEach((id, art) -> r.addRecipes(art, List.copyOf(Rezepte.von(Minecraft.getInstance().level, id))));
        for (Inhalt.Halle h : Inhalt.HALLEN) {
            var plan = Register.ITEM.get("bauplan_" + h.id());
            if (plan != null) {
                r.addIngredientInfo(plan.get(), Component.translatable("text.bunkerwerk.jei.bauplan", Component.translatable("halle.bunkerwerk." + h.id())),
                        Component.translatable("text.bunkerwerk.jei.bauplan_tor"));
            }
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration r) {
        ART.forEach((id, art) -> r.addRecipeCatalyst(Register.MASCHINEN.get(id).get(), art));
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration r) {
        ART.forEach((id, art) -> r.addRecipeTransferHandler(new Einlegen(id, art, r.getTransferHelper()), art));
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration r) {
        r.addGuiContainerHandler(MaschinenScreen.class, new IGuiContainerHandler<MaschinenScreen>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(MaschinenScreen s) {
                return s.extra();
            }

            @Override
            public Collection<IGuiClickableArea> getGuiClickableAreas(MaschinenScreen s, double x, double y) {
                // Der Fortschrittspfeil in der Mitte
                return List.of(IGuiClickableArea.createBasic(84, 51, 52, 11, ART.get(s.maschine())));
            }
        });
        r.addGhostIngredientHandler(PultScreen.class, new IGhostIngredientHandler<>() {
            @Override
            public <I> List<Target<I>> getTargetsTyped(PultScreen s, ITypedIngredient<I> was, boolean los) {
                if (!(was.getIngredient() instanceof ItemStack) && !(was.getIngredient() instanceof FluidStack)) {
                    return List.of();
                }
                List<Target<I>> l = new ArrayList<>();
                for (Rect2i ort : s.ziele()) {
                    l.add(new Target<>() {
                        @Override
                        public Rect2i getArea() {
                            return ort;
                        }

                        @Override
                        public void accept(I i) {
                            s.waehlen(i instanceof ItemStack x ? AEItemKey.of(x) : i instanceof FluidStack f ? AEFluidKey.of(f) : null);
                        }
                    });
                }
                return l;
            }

            @Override
            public void onComplete() {}
        });
    }

    /** „+“ legt die Zutaten aus dem Inventar in die offene Maschine, mit Umschalt so viele, wie sie zugleich verarbeitet. */
    private record Einlegen(String maschine, RecipeType<RecipeHolder<Rezept>> art, IRecipeTransferHandlerHelper hilfe) implements IRecipeTransferHandler<WerksMenu, RecipeHolder<Rezept>> {
        @Override
        public Class<? extends WerksMenu> getContainerClass() {
            return WerksMenu.class;
        }

        @Override
        public Optional<MenuType<WerksMenu>> getMenuType() {
            return Optional.of(Register.WERKS_MENU.get());
        }

        @Override
        public RecipeType<RecipeHolder<Rezept>> getRecipeType() {
            return art;
        }

        @Nullable
        @Override
        public IRecipeTransferError transferRecipe(WerksMenu m, RecipeHolder<Rezept> h, IRecipeSlotsView faecher, Player p, boolean alles, boolean los) {
            if (!(m.be instanceof MaschinenBE be) || !be.art().id().equals(maschine)) {
                return hilfe.createUserErrorWithTooltip(Component.translatable("text.bunkerwerk.jei.falsche_maschine"));
            }
            if (!los) {
                List<IRecipeSlotView> fehlt = new ArrayList<>();
                Map<Integer, Integer> vergeben = new HashMap<>();
                List<IRecipeSlotView> ein = faecher.getSlotViews(RecipeIngredientRole.INPUT);
                for (int i = 0; i < h.value().ein().size(); i++) {
                    Rezept.Zutat z = h.value().ein().get(i);
                    int noch = z.anzahl();
                    // Die Fächer der Maschine und das Inventar, aber nicht ihre Ausgänge
                    for (int k = 0; k < m.slots.size() && noch > 0; k++) {
                        ItemStack s = m.slots.get(k).getItem();
                        if ((k < MaschinenBE.EIN || k >= MaschinenBE.EIN + MaschinenBE.AUS) && z.zutat().test(s)) {
                            int n = Math.min(noch, s.getCount() - vergeben.getOrDefault(k, 0));
                            vergeben.merge(k, n, Integer::sum);
                            noch -= n;
                        }
                    }
                    if (noch > 0 && i < ein.size()) {
                        fehlt.add(ein.get(i));
                    }
                }
                return fehlt.isEmpty() ? null : hilfe.createUserErrorForMissingSlots(Component.translatable("text.bunkerwerk.jei.fehlt"), fehlt);
            }
            CompoundTag t = new CompoundTag();
            t.putString("rezept", h.id().toString());
            t.putBoolean("alles", alles);
            Netz.druecken(m, "fuellen", t);
            return null;
        }
    }
}
