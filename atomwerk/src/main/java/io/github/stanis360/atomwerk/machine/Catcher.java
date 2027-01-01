package io.github.stanis360.atomwerk.machine;

import io.github.stanis360.atomwerk.Content;
import io.github.stanis360.atomwerk.Element;
import io.github.stanis360.atomwerk.recipe.Book;
import io.github.stanis360.atomwerk.recipe.CatchRecipe;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Sitzt in der Leitung und holt genau ein Element heraus. Braucht keinen Strom. */
public final class Catcher extends Output {
    @Nullable
    private Element element;
    private int atoms;
    private int idle;

    public Catcher(BlockPos pos, BlockState state) {
        super(Content.CATCHER.get(), pos, state, 1);
    }

    @Nullable
    public Element element() {
        return element;
    }

    public void element(@Nullable Element element) {
        this.element = element;
        atoms = 0;
        setChanged();
        sync();
    }

    @Nullable
    public CatchRecipe recipe() {
        return element == null || level == null ? null : Book.catching(level).stream().filter(r -> r.element() == element).findFirst().orElse(null);
    }

    @Override
    public ItemStack product() {
        CatchRecipe recipe = recipe();
        return recipe == null ? ItemStack.EMPTY : recipe.result();
    }

    private int room;

    @Override
    public int use() {
        return 0;
    }

    @Override
    public int wants(Element e) {
        return e == element && !limited() ? Math.max(0, room - atoms) : 0;
    }

    @Override
    public void take(Element e, int amount) {
        atoms += amount;
        idle = 0;
        setChanged();
    }

    @Override
    protected Status work() {
        CatchRecipe recipe = recipe();
        room = recipe == null ? 0 : recipe.amount() * 4;
        if (recipe == null) {
            return Status.NO_CHOICE;
        }
        while (atoms >= recipe.amount() && fits()) {
            atoms -= recipe.amount();
            put(recipe.result());
        }
        if (!fits()) {
            return Status.FULL;
        }
        return ++idle > 200 ? Status.WAITS : Status.RUNS;
    }

    @Override
    protected void choose(int index) {
        List<CatchRecipe> all = Book.catching(level);
        if (index < all.size()) {
            element(all.get(index).element() == element ? null : all.get(index).element());
        }
    }

    @Override
    protected void own(CompoundTag tag) {
        tag.putByte("element", (byte) (element == null ? -1 : element.ordinal()));
        tag.putInt("held", atoms);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        int i = tag.contains("element") ? tag.getByte("element") : -1;
        element = i < 0 || i >= Element.COUNT ? null : Element.ALL[i];
        atoms = tag.getInt("held");
    }
}
