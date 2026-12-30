package io.github.stanis360.stadtimglas.craft;

import io.github.stanis360.stadtimglas.logic.CityMath;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.Nullable;

/**
 * Eine Arbeit, zu der ein Netz wie AE2 das Material schon mitgebracht hat. Es liegt nie im Lager der Stadt, darum
 * kommt nichts durcheinander. Das Ergebnis geht dorthin zurück, wo das Material herkam.
 */
public final class Job {
    public final List<ItemStack> outputs;
    public final BlockPos from;
    public final Direction side;
    public double craftLeft;
    public double smeltLeft;
    /** So viele Ticks wartet Fertiges schon auf ein unterbrochenes ME-Netz. */
    public int waited;

    public Job(List<ItemStack> outputs, double craftWork, double smeltWork, BlockPos from, Direction side) {
        this.outputs = new ArrayList<>(outputs);
        this.craftLeft = craftWork;
        this.smeltLeft = smeltWork;
        this.from = from.immutable();
        this.side = side;
    }

    /**
     * Sucht das Rezept der Stadt oder des Ofens, das aus genau diesem Material genau dieses Ergebnis macht, auch
     * mehrfach auf einmal. Werkbankrezepte gehören nicht hierher, denn die kennen Behälter und Werkzeuge.
     */
    @Nullable
    public static Job of(Level level, int tier, List<ItemStack> inputs, ItemStack output, BlockPos from, Direction side) {
        for (RecipeIndex.Source source : RecipeIndex.get(level).of(output.getItem())) {
            int each = source.result().getCount();
            if (source.crafting() || source.tier() > tier || output.getCount() % each != 0
                    || !ItemStack.isSameItemSameComponents(source.result(), output)) {
                continue;
            }
            int times = output.getCount() / each;
            if (!usesExactly(source, times, inputs)) {
                continue;
            }
            List<ItemStack> outputs = new ArrayList<>(List.of(output.copy()));
            if (source.smelting()) {
                int raw = inputs.stream().filter(in -> in.is(Tags.Items.RAW_MATERIALS) || in.is(Tags.Items.ORES)).mapToInt(ItemStack::getCount).sum();
                double extra = raw * each * CityMath.oreBonus(tier);
                int whole = (int) extra + (level.random.nextDouble() < extra - (int) extra ? 1 : 0);
                if (whole > 0) {
                    outputs.add(output.copyWithCount(whole));
                }
            }
            double work = (double) source.work() * times;
            return new Job(outputs, source.smelting() ? 0 : work, source.smelting() ? work : 0, from, side);
        }
        return null;
    }

    private static boolean usesExactly(RecipeIndex.Source source, int times, List<ItemStack> inputs) {
        Map<Ingredient, Long> needed = new LinkedHashMap<>();
        source.grid().stream().filter(ingredient -> !ingredient.isEmpty()).forEach(ingredient -> needed.merge(ingredient, (long) times, Long::sum));
        int[] left = inputs.stream().mapToInt(ItemStack::getCount).toArray();
        for (Map.Entry<Ingredient, Long> entry : needed.entrySet()) {
            long open = entry.getValue();
            for (int i = 0; i < left.length && open > 0; i++) {
                if (left[i] > 0 && entry.getKey().test(inputs.get(i))) {
                    int taken = (int) Math.min(open, left[i]);
                    left[i] -= taken;
                    open -= taken;
                }
            }
            if (open > 0) {
                return false;
            }
        }
        for (int count : left) {
            if (count > 0) {
                return false;
            }
        }
        return true;
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ListTag items = new ListTag();
        for (ItemStack stack : outputs) {
            // Mengen über 99 mag das normale Format nicht.
            CompoundTag entry = new CompoundTag();
            entry.put("item", stack.copyWithCount(1).save(registries));
            entry.putInt("count", stack.getCount());
            items.add(entry);
        }
        tag.put("outputs", items);
        tag.putDouble("craft", craftLeft);
        tag.putDouble("smelt", smeltLeft);
        tag.put("from", NbtUtils.writeBlockPos(from));
        tag.putByte("side", (byte) side.get3DDataValue());
        return tag;
    }

    public static Job load(CompoundTag tag, HolderLookup.Provider registries) {
        List<ItemStack> outputs = new ArrayList<>();
        for (Tag entry : tag.getList("outputs", Tag.TAG_COMPOUND)) {
            ItemStack stack = ItemStack.parseOptional(registries, ((CompoundTag) entry).getCompound("item"));
            if (!stack.isEmpty()) {
                outputs.add(stack.copyWithCount(((CompoundTag) entry).getInt("count")));
            }
        }
        return new Job(outputs, tag.getDouble("craft"), tag.getDouble("smelt"),
                NbtUtils.readBlockPos(tag, "from").orElse(BlockPos.ZERO), Direction.from3DDataValue(tag.getByte("side")));
    }
}
