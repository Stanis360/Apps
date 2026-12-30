package io.github.stanis360.stadtimglas.craft;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Ein Auftrag: von diesem Gegenstand soll immer so viel im Lager liegen. */
public final class Order {
    public enum State { WAITING, WORKING, DONE, MISSING, NO_RECIPE, NO_SMELTER, NO_WORKSHOP, FULL, LOCKED }

    public final ItemStack target;
    public int amount;
    /** Null heißt, die Stadt sucht selbst aus. */
    @Nullable
    public ResourceLocation recipe;
    public State state = State.WAITING;
    public ItemStack missing = ItemStack.EMPTY;
    /** Schon geleistete Arbeit an einem Großprojekt und die nötige. Bei kleinen Sachen bleibt beides null. */
    public double progress;
    public int effort;

    /** So viel davon liegt im angeschlossenen ME-Netz. Zählt mit, denn beide teilen sich das Lager. */
    public int network;

    /** Nur auf dem Server. */
    @Nullable
    public Planner.Plan plan;
    public int plannedVersion = -1;
    public long nextTry;
    public int pause = 20;
    /** Vorher wird nicht noch einmal mit dem ganzen ME-Lager gerechnet. */
    public long nextSupply;

    public Order(ItemStack target, int amount) {
        this.target = target.copyWithCount(1);
        this.amount = amount;
    }

    public void replan() {
        plan = null;
        plannedVersion = -1;
        nextTry = 0;
        nextSupply = 0;
        pause = 20;
        state = State.WAITING;
        missing = ItemStack.EMPTY;
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.put("item", target.save(registries));
        tag.putInt("amount", amount);
        if (recipe != null) {
            tag.putString("recipe", recipe.toString());
        }
        if (effort > 0) {
            tag.putDouble("progress", progress);
            tag.putInt("effort", effort);
        }
        if (network > 0) {
            tag.putInt("network", network);
        }
        tag.putByte("state", (byte) state.ordinal());
        if (!missing.isEmpty()) {
            tag.put("missing", missing.save(registries));
        }
        return tag;
    }

    @Nullable
    public static Order load(CompoundTag tag, HolderLookup.Provider registries) {
        ItemStack target = ItemStack.parseOptional(registries, tag.getCompound("item"));
        if (target.isEmpty()) {
            return null;
        }
        Order order = new Order(target, Math.max(1, tag.getInt("amount")));
        if (tag.contains("recipe")) {
            order.recipe = ResourceLocation.tryParse(tag.getString("recipe"));
        }
        order.state = State.values()[Math.clamp(tag.getByte("state"), 0, State.values().length - 1)];
        order.progress = tag.getDouble("progress");
        order.network = tag.getInt("network");
        order.effort = tag.getInt("effort");
        order.missing = ItemStack.parseOptional(registries, tag.getCompound("missing"));
        return order;
    }
}
