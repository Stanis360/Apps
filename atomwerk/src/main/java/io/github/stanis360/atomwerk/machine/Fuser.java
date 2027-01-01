package io.github.stanis360.atomwerk.machine;

import io.github.stanis360.atomwerk.Content;
import io.github.stanis360.atomwerk.Element;
import io.github.stanis360.atomwerk.recipe.Book;
import io.github.stanis360.atomwerk.recipe.FuseRecipe;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Nimmt mehrere Elemente direkt aus dem Ring und setzt sie nach Formel zusammen. */
public final class Fuser extends Output {
    public static final int USE = 40;
    public final Power power = new Power();
    @Nullable
    private ResourceLocation choice;
    private int[] held = new int[Element.COUNT];
    private int progress;

    public Fuser(BlockPos pos, BlockState state) {
        super(Content.FUSER.get(), pos, state, 2);
    }

    @Nullable
    public ResourceLocation choice() {
        return choice;
    }

    public void choice(@Nullable ResourceLocation id) {
        choice = id;
        progress = 0;
        for (Element e : Element.ALL) {
            if (held[e.ordinal()] > 0 && ring() != null) {
                ring().put(e, held[e.ordinal()]);
            }
        }
        held = new int[Element.COUNT];
        setChanged();
        sync();
    }

    @Nullable
    public FuseRecipe recipe() {
        return choice == null || level == null ? null
                : level.getRecipeManager().byKey(choice).map(RecipeHolder::value).map(r -> r instanceof FuseRecipe fuse ? fuse : null).orElse(null);
    }

    public int held(Element e) {
        return held[e.ordinal()];
    }

    public int speed() {
        return 1 + slots.getStackInSlot(1).getCount();
    }

    public float progress() {
        FuseRecipe recipe = recipe();
        return recipe == null ? 0 : Math.min(1, progress / (float) recipe.time());
    }

    @Override
    public ItemStack product() {
        FuseRecipe recipe = recipe();
        return recipe == null ? ItemStack.EMPTY : recipe.result();
    }

    @Override
    public int wants(Element e) {
        FuseRecipe recipe = status == Status.LIMIT || status == Status.FULL || status == Status.NO_POWER ? null : recipe();
        return recipe == null ? 0 : Math.max(0, recipe.atoms().get(e) * (1 + speed()) - held[e.ordinal()]);
    }

    @Override
    public void take(Element e, int amount) {
        held[e.ordinal()] += amount;
        setChanged();
    }

    @Override
    protected Status work() {
        FuseRecipe recipe = recipe();
        if (recipe == null) {
            return Status.NO_CHOICE;
        }
        if (!fits()) {
            return Status.FULL;
        }
        if (power.getEnergyStored() < USE * speed()) {
            return Status.NO_POWER;
        }
        for (Element e : Element.ALL) {
            if (held[e.ordinal()] < recipe.atoms().get(e)) {
                return Status.WAITS;
            }
        }
        power.use(USE * speed());
        progress += speed();
        if (progress >= recipe.time()) {
            progress = 0;
            for (Element e : Element.ALL) {
                held[e.ordinal()] -= recipe.atoms().get(e);
            }
            put(recipe.result());
        }
        return Status.RUNS;
    }

    @Override
    protected void choose(int index) {
        List<RecipeHolder<FuseRecipe>> all = Book.fusing(level);
        if (index < all.size()) {
            choice(all.get(index).id().equals(choice) ? null : all.get(index).id());
        }
    }

    @Override
    protected void own(CompoundTag tag) {
        if (choice != null) {
            tag.putString("choice", choice.toString());
        }
        tag.putIntArray("held", held.clone());
        tag.putInt("progress", progress);
        tag.putInt("power", power.getEnergyStored());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        choice = tag.contains("choice") ? ResourceLocation.tryParse(tag.getString("choice")) : null;
        int[] saved = tag.getIntArray("held");
        held = saved.length == Element.COUNT ? saved : new int[Element.COUNT];
        progress = tag.getInt("progress");
        power.set(tag.getInt("power"));
    }
}
