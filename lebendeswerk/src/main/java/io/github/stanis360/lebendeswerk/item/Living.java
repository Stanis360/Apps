package io.github.stanis360.lebendeswerk.item;

import io.github.stanis360.lebendeswerk.Content;
import io.github.stanis360.lebendeswerk.logic.Graft;
import io.github.stanis360.lebendeswerk.logic.Growth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Was alle Anzugteile gemeinsam haben: Strom und Module. */
public interface Living {
    Graft.Part part();

    static boolean is(ItemStack stack) {
        return stack.getItem() instanceof Living;
    }

    static Graft.Part part(ItemStack stack) {
        return ((Living) stack.getItem()).part();
    }

    // ---------------------------------------------------------------- Module

    static int installed(ItemStack stack, Graft graft) {
        return stack.getOrDefault(Content.GRAFTS.get(), Map.<String, Integer>of()).getOrDefault(graft.id(), 0);
    }

    static boolean off(ItemStack stack, Graft graft) {
        return stack.getOrDefault(Content.TOGGLED.get(), List.<String>of()).contains(graft.id());
    }

    /** Stufe eines Moduls, 0 wenn es fehlt, ausgeschaltet ist oder der Strom alle ist. Der Speicher wirkt immer. */
    static int level(ItemStack stack, Graft graft) {
        if (!is(stack) || graft != Graft.STORE && (off(stack, graft) || energy(stack) <= 0)) {
            return 0;
        }
        return Math.min(graft.max, installed(stack, graft));
    }

    static boolean install(ItemStack stack, Graft graft, Player player) {
        int now = is(stack) && graft.fits(part(stack)) ? installed(stack, graft) : graft.max;
        if (now >= graft.max) {
            return false;
        }
        set(stack, graft, now + 1);
        player.playSound(SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 0.7f, 1.3f);
        return true;
    }

    /** Nimmt eine Stufe heraus und gibt das Modul zurück. */
    static ItemStack remove(ItemStack stack, Graft graft) {
        int now = is(stack) ? installed(stack, graft) : 0;
        if (now <= 0) {
            return ItemStack.EMPTY;
        }
        set(stack, graft, now - 1);
        stack.set(Content.CHARGE.get(), Math.min(energy(stack), capacity(stack)));
        return Content.GRAFT_ITEMS.get(graft).toStack();
    }

    private static void set(ItemStack stack, Graft graft, int level) {
        Map<String, Integer> map = new TreeMap<>(stack.getOrDefault(Content.GRAFTS.get(), Map.<String, Integer>of()));
        if (level > 0) {
            map.put(graft.id(), level);
        } else {
            map.remove(graft.id());
        }
        stack.set(Content.GRAFTS.get(), Map.copyOf(map));
    }

    // ---------------------------------------------------------------- Strom

    static int energy(ItemStack stack) {
        return stack.getOrDefault(Content.CHARGE.get(), 0);
    }

    static int capacity(ItemStack stack) {
        return (int) Math.min(Integer.MAX_VALUE, Graft.capacity(Math.min(Graft.STORE.max, installed(stack, Graft.STORE))) * Growth.room(bond(stack)));
    }

    /** Was der Überfluss im Haus dem Anzug gebracht hat. Er behält es überall. */
    static int bond(ItemStack stack) {
        return stack.getOrDefault(Content.BOND.get(), 0);
    }

    static void bond(ItemStack stack, int level) {
        if (is(stack) && bond(stack) != level) {
            stack.set(Content.BOND.get(), level);
            stack.set(Content.CHARGE.get(), Math.min(energy(stack), capacity(stack)));
        }
    }

    /** Verbraucht Strom. Reicht er nicht ganz, ist danach alles leer. Wer im Kreativmodus ist, zahlt nichts. */
    static void drain(ItemStack stack, long amount, Player player) {
        if (!player.hasInfiniteMaterials() && amount > 0) {
            stack.set(Content.CHARGE.get(), (int) Math.max(0, energy(stack) - Math.ceil(amount * Growth.thrift(bond(stack)))));
        }
    }

    static int bar(ItemStack stack) {
        return Math.round(13f * energy(stack) / capacity(stack));
    }

    // ---------------------------------------------------------------- Im Inventar

    /** Rechtsklick mit einem Modul am Mauszeiger setzt es ein. */
    static boolean click(ItemStack stack, ItemStack carried, Slot slot, ClickAction action, Player player) {
        if (action != ClickAction.SECONDARY || !(carried.getItem() instanceof GraftItem item) || !slot.allowModification(player)) {
            return false;
        }
        if (install(stack, item.graft, player)) {
            carried.shrink(1);
        }
        return true;
    }

    static void describe(ItemStack stack, List<Component> lines) {
        lines.add(Component.translatable("gui.lebendeswerk.energy", String.format("%,d", energy(stack)), String.format("%,d", capacity(stack))).withStyle(ChatFormatting.GOLD));
        if (bond(stack) > 0) {
            lines.add(Component.translatable("gui.lebendeswerk.bond", bond(stack), Math.round((Growth.room(bond(stack)) - 1) * 100), Math.round((1 - Growth.thrift(bond(stack))) * 100)).withStyle(ChatFormatting.GREEN));
        }
        List<Component> found = new ArrayList<>();
        for (Graft graft : Graft.values()) {
            int level = installed(stack, graft);
            if (level > 0) {
                found.add(name(graft, level).copy().withStyle(off(stack, graft) ? ChatFormatting.DARK_GRAY : ChatFormatting.GRAY));
            }
        }
        lines.addAll(found);
        lines.add((found.isEmpty() ? Component.translatable("gui.lebendeswerk.no_grafts") : Component.translatable("gui.lebendeswerk.graft_menu", Component.keybind("key.lebendeswerk.suit"))).withStyle(ChatFormatting.DARK_GRAY));
    }

    static Component name(Graft graft, int level) {
        Component name = Component.translatable("item.lebendeswerk.graft_" + graft.id());
        return graft.max == 1 ? name : Component.translatable("gui.lebendeswerk.graft_level", name, level, graft.max);
    }
}
