package io.github.stanis360.schleichrohre.pipe;

import io.github.stanis360.schleichrohre.part.PumpItem;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** Einstellungen eines Rohrendes an einem Gerät. */
public final class EndConfig {
    public static final int MAX_KEEP = 1_000_000;
    public static final int MAX_PRIORITY = 9;

    /** {@code TAKE} holt aus dem Gerät heraus, {@code PUT} legt hinein. */
    public enum Mode { PUT, TAKE, OFF }

    public enum Order { TURNS, NEAREST, RANDOM }

    public enum Redstone { IGNORE, WITH, WITHOUT }

    public Mode mode = Mode.PUT;
    public boolean items = true;
    public boolean fluids = true;
    /** Anfangs aus: Strom läuft in Himmelszucht über Flux Networks. */
    public boolean energy;
    public final PipeFilter filter = new PipeFilter();
    /** Beim Hineinlegen: so viel hält das Rohr im Gerät bereit. Beim Herausholen: so viel lässt es liegen. 0 heißt ohne Grenze. */
    public int keep;
    public Order order = Order.TURNS;
    public int priority;
    public Redstone redstone = Redstone.IGNORE;
    public ItemStack pump = ItemStack.EMPTY;

    public int level() {
        return pump.getItem() instanceof PumpItem item ? item.level : 0;
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putByte("mode", (byte) mode.ordinal());
        tag.putBoolean("items", items);
        tag.putBoolean("fluids", fluids);
        tag.putBoolean("energy", energy);
        tag.put("filter", filter.save(registries));
        tag.putInt("keep", keep);
        tag.putByte("order", (byte) order.ordinal());
        tag.putByte("priority", (byte) priority);
        tag.putByte("redstone", (byte) redstone.ordinal());
        if (!pump.isEmpty()) {
            tag.put("pump", pump.save(registries));
        }
        return tag;
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        paste(tag, registries);
        pump = ItemStack.parseOptional(registries, tag.getCompound("pump"));
    }

    /** Übernimmt alles außer der Pumpe, die gibt es nur einmal. */
    public void paste(CompoundTag tag, HolderLookup.Provider registries) {
        mode = Mode.values()[Math.clamp(tag.getByte("mode"), 0, 2)];
        items = tag.getBoolean("items");
        fluids = tag.getBoolean("fluids");
        energy = tag.getBoolean("energy");
        filter.load(tag.getCompound("filter"), registries);
        keep = Mth.clamp(tag.getInt("keep"), 0, MAX_KEEP);
        order = Order.values()[Math.clamp(tag.getByte("order"), 0, 2)];
        priority = Mth.clamp(tag.getByte("priority"), -MAX_PRIORITY, MAX_PRIORITY);
        redstone = Redstone.values()[Math.clamp(tag.getByte("redstone"), 0, 2)];
    }
}
