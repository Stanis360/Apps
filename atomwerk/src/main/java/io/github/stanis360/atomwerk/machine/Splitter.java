package io.github.stanis360.atomwerk.machine;

import io.github.stanis360.atomwerk.Content;
import io.github.stanis360.atomwerk.Element;
import io.github.stanis360.atomwerk.hall.Bonus;
import io.github.stanis360.atomwerk.hall.Overview;
import io.github.stanis360.atomwerk.hall.Progress;
import io.github.stanis360.atomwerk.hall.Remote;
import io.github.stanis360.atomwerk.recipe.Book;
import io.github.stanis360.atomwerk.recipe.SplitRecipe;
import io.github.stanis360.atomwerk.ring.Ring;
import io.github.stanis360.atomwerk.ring.Rings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Zerlegt Gestein und drückt die Atome rechts in den Ring. Links kommt zurück, was niemand braucht.
 * Ist der Ring voll, teilt der Spalter diesen Überschuss neu auf, statt neues Gestein zu nehmen.
 */
public final class Splitter extends BlockEntity implements Panel, Ticks, Remote {
    private static final int USE = 30;
    private final ItemStackHandler slots = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 1 ? stack.is(Content.BESCHLEUNIGER.get()) : level != null && Book.split(level, stack) != null;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == 1 ? Content.MAX_SPEED : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    public final Power power = new Power(Power.SMALL, this::off);
    private Status status = Status.NO_RING;
    /** In Hundertsteln eines Ticks, wegen der Boni vom Periodensystem. */
    private int progress;
    private int use;
    private boolean off;
    private int time = 40;
    private boolean recycles;
    @Nullable
    private ResourceLocation last;
    /** Nur auf dem Client: Inhalt des Rings fürs Menü. */
    public int[] shownAmounts = new int[Element.COUNT];
    public int shownWanted;
    public int shownCapacity;
    private int age;

    public Splitter(BlockPos pos, BlockState state) {
        super(Content.SPLITTER.get(), pos, state);
    }

    public Direction out() {
        return getBlockState().getValue(MachineBlock.FACING).getCounterClockWise();
    }

    public Direction in() {
        return out().getOpposite();
    }

    @Override
    public ItemStackHandler slots() {
        return slots;
    }

    @Override
    public Status status() {
        return status;
    }

    @Override
    public boolean off() {
        return off;
    }

    @Override
    public void off(boolean off) {
        this.off = off;
        setChanged();
    }

    @Override
    public ItemStack making() {
        return slots.getStackInSlot(0);
    }

    /** Strom je Tick mit Beschleunigern und Boni. */
    @Override
    public int use() {
        return level == null || level.isClientSide ? use : USE * speed() * (100 - Bonus.SPAREN.shown * Progress.count(level, Bonus.SPAREN)) / 100;
    }

    public boolean recycles() {
        return recycles;
    }

    public float progress() {
        return Math.min(1, progress / (100F * time));
    }

    public int speed() {
        return 1 + slots.getStackInSlot(1).getCount();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        Overview.add(this);
        if (level instanceof ServerLevel server) {
            Rings.touch(server, worldPosition);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        Overview.remove(this);
        if (level instanceof ServerLevel server) {
            Rings.touch(server, worldPosition);
        }
    }

    @Nullable
    private SplitRecipe recipe() {
        RecipeHolder<SplitRecipe> now = Book.split(level, slots.getStackInSlot(0));
        if (now != null) {
            last = now.id();
            return now.value();
        }
        return last == null ? null : level.getRecipeManager().byKey(last).map(RecipeHolder::value).map(r -> r instanceof SplitRecipe split ? split : null).orElse(null);
    }

    @Override
    public void tick() {
        Status before = status;
        status = off ? Status.OFF : work((ServerLevel) level);
        if (status != Status.RUNS) {
            progress = 0;
        }
        if (before != status || ++age % 200 == 0) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    private Status work(ServerLevel level) {
        Ring ring = Rings.beside(level, worldPosition, out());
        if (ring == null) {
            return Status.NO_RING;
        }
        SplitRecipe recipe = recipe();
        if (recipe == null) {
            return Status.NO_INPUT;
        }
        int batch = recipe.atoms().total;
        if (ring.capacity() < batch) {
            return Status.RING_SMALL;
        }
        boolean closed = Rings.beside(level, worldPosition, in()) == ring;
        boolean input = !slots.getStackInSlot(0).isEmpty();
        boolean feed = input && ring.room() >= batch;
        boolean again = !feed && closed && ring.anyWanted() && ring.excess() >= batch;
        if (!feed && !again) {
            if (!ring.anyWanted() && ring.room() < batch) {
                return Status.NOBODY;
            }
            if (!closed && ring.room() < batch) {
                return Status.OPEN_RING;
            }
            return input ? Status.WAITS : Status.NO_INPUT;
        }
        time = recipe.time();
        if (!power.use(use())) {
            return Status.NO_POWER;
        }
        recycles = again;
        progress += speed() * (100 + Bonus.TEMPO.shown * Progress.count(level, Bonus.TEMPO));
        if (progress >= time * 100) {
            progress -= time * 100;
            if (feed) {
                slots.extractItem(0, 1, false);
            } else {
                ring.takeExcess(batch);
            }
            // Den Bonus gibt es nur auf frisches Gestein, der Rücklauf bleibt, was er ist.
            ring.add(feed ? recipe.atoms().plus(Bonus.AUSBEUTE.shown * Progress.count(level, Bonus.AUSBEUTE)) : recipe.atoms(), level.getGameTime());
            setChanged();
        }
        return Status.RUNS;
    }

    @Override
    public void press(int button) {}

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("slots", slots.serializeNBT(registries));
        tag.putInt("power", power.getEnergyStored());
        tag.putInt("progress", progress);
        tag.putBoolean("off", off);
        if (last != null) {
            tag.putString("last", last.toString());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        slots.deserializeNBT(registries, tag.getCompound("slots"));
        power.set(tag.getInt("power"));
        progress = tag.getInt("progress");
        off = tag.getBoolean("off");
        use = tag.getInt("use");
        last = ResourceLocation.tryParse(tag.getString("last").isEmpty() ? "-" : tag.getString("last"));
        if (tag.contains("status")) {
            status = Status.ALL[tag.getByte("status")];
            time = Math.max(1, tag.getInt("time"));
            recycles = tag.getBoolean("recycles");
            if (tag.getIntArray("ring").length == Element.COUNT) {
                shownAmounts = tag.getIntArray("ring");
            }
            shownWanted = tag.getInt("wanted");
            shownCapacity = tag.getInt("capacity");
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveCustomOnly(registries);
        tag.putByte("status", (byte) status.ordinal());
        tag.putInt("time", time);
        tag.putInt("use", use());
        tag.putBoolean("recycles", recycles);
        Ring ring = level instanceof ServerLevel server ? Rings.beside(server, worldPosition, out()) : null;
        if (ring != null) {
            tag.putIntArray("ring", ring.amounts().clone());
            int wanted = 0;
            for (Element e : Element.ALL) {
                wanted |= ring.wanted(e) ? 1 << e.ordinal() : 0;
            }
            tag.putInt("wanted", wanted);
            tag.putInt("capacity", ring.capacity());
        } else {
            tag.putIntArray("ring", new int[Element.COUNT]);
        }
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
