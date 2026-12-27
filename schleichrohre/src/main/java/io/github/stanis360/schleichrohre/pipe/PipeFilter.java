package io.github.stanis360.schleichrohre.pipe;

import java.util.stream.Stream;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.TagKey;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;

/** Neun Muster. Leer heißt: alles darf durch. */
public final class PipeFilter {
    public static final int SIZE = 9;

    /** Was als gleich gilt. {@code KIND}: alles mit einem gemeinsamen Schlagwort, etwa alle Barren oder alle Roherze. */
    public enum Match { ITEM, EXACT, KIND, MOD }

    public final NonNullList<ItemStack> patterns = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    public boolean deny;
    public Match match = Match.ITEM;

    public boolean isEmpty() {
        return patterns.stream().allMatch(ItemStack::isEmpty);
    }

    public boolean test(ItemStack stack) {
        boolean any = false;
        for (ItemStack pattern : patterns) {
            if (!pattern.isEmpty()) {
                any = true;
                if (same(pattern, stack)) {
                    return !deny;
                }
            }
        }
        return !any || deny;
    }

    /** Bei Flüssigkeiten zählen nur Muster, in denen eine steckt, zum Beispiel ein Lavaeimer. */
    public boolean test(FluidStack fluid) {
        boolean any = false;
        for (ItemStack pattern : patterns) {
            FluidStack inside = pattern.isEmpty() ? FluidStack.EMPTY : FluidUtil.getFluidContained(pattern).orElse(FluidStack.EMPTY);
            if (!inside.isEmpty()) {
                any = true;
                if (match == Match.EXACT ? FluidStack.isSameFluidSameComponents(inside, fluid) : FluidStack.isSameFluid(inside, fluid)) {
                    return !deny;
                }
            }
        }
        return !any || deny;
    }

    private boolean same(ItemStack pattern, ItemStack stack) {
        return switch (match) {
            case ITEM -> ItemStack.isSameItem(pattern, stack);
            case EXACT -> ItemStack.isSameItemSameComponents(pattern, stack);
            case KIND -> ItemStack.isSameItem(pattern, stack) || kinds(pattern).anyMatch(stack::is);
            case MOD -> mod(pattern).equals(mod(stack));
        };
    }

    private static Stream<TagKey<Item>> kinds(ItemStack stack) {
        // Sammelbegriffe wie "versteckt in JEI" sagen nichts über die Art.
        return stack.getTags().filter(tag -> tag.location().getNamespace().equals("c") && !tag.location().getPath().startsWith("hidden"));
    }

    private static String mod(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace();
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = ContainerHelper.saveAllItems(new CompoundTag(), patterns, false, registries);
        tag.putBoolean("deny", deny);
        tag.putByte("match", (byte) match.ordinal());
        return tag;
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        patterns.clear();
        ContainerHelper.loadAllItems(tag, patterns, registries);
        deny = tag.getBoolean("deny");
        match = Match.values()[Math.clamp(tag.getByte("match"), 0, Match.values().length - 1)];
    }
}
