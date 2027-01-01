package io.github.stanis360.lebendeswerkzeug.tool;

import io.github.stanis360.lebendeswerkzeug.Content;
import io.github.stanis360.lebendeswerkzeug.logic.LifeMath;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** Der Futterbeutel am Griff: ein kleines Lager nur für Metall. Daraus frisst das Werkzeug von selbst. */
public final class Pouch {
    public static final int SLOTS = 6;

    private Pouch() {}

    public static NonNullList<ItemStack> of(ItemStack tool) {
        NonNullList<ItemStack> list = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        tool.getOrDefault(Content.POUCH.get(), ItemContainerContents.EMPTY).copyInto(list);
        return list;
    }

    private static void save(ItemStack tool, NonNullList<ItemStack> list) {
        tool.set(Content.POUCH.get(), ItemContainerContents.fromItems(list));
    }

    /** Legt so viel wie möglich hinein. Der Rest bleibt im Stapel. */
    public static boolean put(ItemStack tool, ItemStack metal) {
        if (Food.of(metal) == null) {
            return false;
        }
        NonNullList<ItemStack> list = of(tool);
        int before = metal.getCount();
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < SLOTS && !metal.isEmpty(); i++) {
                ItemStack there = list.get(i);
                if (pass == 0 && !there.isEmpty() && ItemStack.isSameItemSameComponents(there, metal)) {
                    int moved = Math.min(metal.getCount(), there.getMaxStackSize() - there.getCount());
                    there.grow(moved);
                    metal.shrink(moved);
                } else if (pass == 1 && there.isEmpty()) {
                    list.set(i, metal.copyAndClear());
                }
            }
        }
        if (metal.getCount() == before) {
            return false;
        }
        save(tool, list);
        return true;
    }

    public static ItemStack take(ItemStack tool, int slot) {
        if (slot < 0 || slot >= SLOTS) {
            return ItemStack.EMPTY;
        }
        NonNullList<ItemStack> list = of(tool);
        ItemStack out = list.set(slot, ItemStack.EMPTY);
        save(tool, list);
        return out;
    }

    /** Frisst das Billigste zuerst, und nur so viel, dass nichts verloren geht. Kurz vor dem Verhungern ist das egal. */
    static boolean eat(ItemStack tool, ServerPlayer player) {
        if (!tool.has(Content.POUCH.get())) {
            return false;
        }
        Life life = Life.of(tool);
        NonNullList<ItemStack> list = of(tool);
        ItemStack best = ItemStack.EMPTY;
        int value = Integer.MAX_VALUE;
        for (ItemStack stack : list) {
            Food food = Food.of(stack);
            if (food != null && food.food() < value) {
                value = food.food();
                best = stack;
            }
        }
        int room = life.maxFood() - life.food();
        int bites = best.isEmpty() ? 0 : Math.min(best.getCount(), room / value);
        if (bites == 0 && !best.isEmpty() && life.food() < life.maxFood() / 10) {
            bites = 1;
        }
        // Nicht nach jedem Block einen Happen, sondern erst, wenn es sich lohnt.
        if (bites == 0 || life.food() > life.maxFood() * 3 / 4) {
            return false;
        }
        Life.Edit edit = life.edit();
        edit.food = (int) Math.min(life.maxFood(), life.food() + (long) bites * value);
        edit.boost = (int) Math.min(1_000_000, life.boost() + (long) bites * Food.of(best).boost());
        edit.save(tool);
        best.shrink(bites);
        save(tool, list);
        Growth.sound(player, SoundEvents.GENERIC_EAT, 1.1f);
        Goals.give(player, "fed");
        return true;
    }
}
