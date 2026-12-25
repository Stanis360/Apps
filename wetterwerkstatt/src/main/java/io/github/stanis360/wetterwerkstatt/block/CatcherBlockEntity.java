package io.github.stanis360.wetterwerkstatt.block;

import io.github.stanis360.wetterwerkstatt.ModContent;
import io.github.stanis360.wetterwerkstatt.WeatherConfig;
import io.github.stanis360.wetterwerkstatt.item.BottleItem;
import io.github.stanis360.wetterwerkstatt.logic.Weather;
import io.github.stanis360.wetterwerkstatt.logic.WeatherMath;
import io.github.stanis360.wetterwerkstatt.world.Milestones;
import io.github.stanis360.wetterwerkstatt.world.Sky;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Füllt leere Glasflaschen mit dem Wetter, das gerade über ihm liegt. */
public final class CatcherBlockEntity extends SyncedBlockEntity {
    public static final int CAUGHT = 4;
    private static final int LOOK_INTERVAL = 20;

    public enum Status { NO_SKY, NO_BOTTLES, FULL, CATCHING }

    private final Store glass = new Store(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(Items.GLASS_BOTTLE);
        }
    };
    private final Store caught = new Store(CAUGHT);
    private int vane;
    private double progress;
    private int turn;
    private Status status = Status.NO_BOTTLES;
    private Weather weather = Weather.SUN;
    private boolean live;
    /** Nur auf der Spielerseite: Drehung der Windräder. */
    private float spin;
    private float oldSpin;

    private final IItemHandler automation = new IItemHandler() {
        @Override
        public int getSlots() {
            return 1 + CAUGHT;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == 0 ? glass.getStackInSlot(0) : caught.getStackInSlot(slot - 1);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot == 0 ? glass.insertItem(0, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == 0 ? ItemStack.EMPTY : caught.extractItem(slot - 1, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == 0 ? glass.getSlotLimit(0) : caught.getSlotLimit(slot - 1);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && glass.isItemValid(0, stack);
        }
    };

    public CatcherBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.CATCHER_ENTITY.get(), pos, state);
    }

    public IItemHandler automation() {
        return automation;
    }

    void serverTick() {
        if (!firstThisTick() || !(level instanceof ServerLevel server)) {
            return;
        }
        if ((lastTick + worldPosition.asLong()) % LOOK_INTERVAL == 0) {
            look();
        }
        if (status == Status.CATCHING) {
            progress += WeatherMath.catchSpeed(vane, live) * WeatherConfig.CATCHING.get();
            setChanged();
            if (progress >= WeatherMath.CATCH_TICKS) {
                progress = 0;
                turn++;
                glass.extractItem(0, 1, false);
                ItemHandlerHelper.insertItemStacked(caught, BottleItem.stack(weather, 1), false);
                server.playSound(null, worldPosition, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.6f, 1.1f);
                Milestones.reach(server, worldPosition, "first_bottle");
                look();
            }
        }
        syncIfNeeded();
    }

    private void look() {
        Sky.Catch found = Sky.catchable(level, worldPosition, turn);
        Status before = status;
        Weather old = weather;
        boolean oldLive = live;
        if (found == null) {
            status = Status.NO_SKY;
            live = false;
        } else {
            weather = found.weather();
            live = found.live();
            if (glass.getStackInSlot(0).isEmpty()) {
                status = Status.NO_BOTTLES;
            } else if (!ItemHandlerHelper.insertItemStacked(caught, BottleItem.stack(weather, 1), true).isEmpty()) {
                status = Status.FULL;
            } else {
                status = Status.CATCHING;
            }
        }
        if (before != status || old != weather || oldLive != live) {
            changed();
        }
    }

    // ---------------------------------------------------------------- Von Hand

    private static int vaneTier(ItemStack stack) {
        for (int i = 0; i < ModContent.VANES.size(); i++) {
            if (stack.is(ModContent.VANES.get(i))) {
                return i + 1;
            }
        }
        return 0;
    }

    boolean accepts(ItemStack stack) {
        return stack.is(Items.GLASS_BOTTLE) || vaneTier(stack) > 0 && vaneTier(stack) != vane;
    }

    void give(Player player, ItemStack stack) {
        int tier = vaneTier(stack);
        if (tier > 0) {
            ItemStack old = vane == 0 ? ItemStack.EMPTY : ModContent.VANES.get(vane - 1).toStack();
            vane = tier;
            stack.consume(1, player);
            player.getInventory().placeItemBackInInventory(old);
            level.playSound(null, worldPosition, SoundEvents.COPPER_PLACE, SoundSource.BLOCKS, 1, 1.2f);
            changed();
        } else {
            ItemStack rest = glass.insertItem(0, stack.copy(), false);
            if (!player.hasInfiniteMaterials()) {
                stack.setCount(rest.getCount());
            }
            level.playSound(null, worldPosition, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 0.6f, 1.3f);
            look();
        }
        tell(player);
    }

    /** Gibt volle Flaschen heraus. Gibt es keine, sagt der Fänger, was er gerade tut. */
    void takeOrTell(Player player) {
        boolean took = false;
        for (int slot = 0; slot < CAUGHT; slot++) {
            ItemStack stack = caught.extractItem(slot, 64, false);
            took |= !stack.isEmpty();
            player.getInventory().placeItemBackInInventory(stack);
        }
        look();
        if (took) {
            level.playSound(null, worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4f, 1.4f);
        }
        tell(player);
    }

    private void tell(Player player) {
        Component name = BottleItem.title(weather, 1);
        player.displayClientMessage(switch (status) {
            case NO_SKY -> Component.translatable("message.wetterwerkstatt.no_sky");
            case NO_BOTTLES -> Component.translatable("message.wetterwerkstatt.no_bottles", name);
            case FULL -> Component.translatable("message.wetterwerkstatt.full");
            case CATCHING -> Component.translatable("message.wetterwerkstatt.catching", name, WeatherMath.clock(ticksLeft()), glass.getStackInSlot(0).getCount());
        }, true);
    }

    private int ticksLeft() {
        double speed = WeatherMath.catchSpeed(vane, live) * WeatherConfig.CATCHING.get();
        return speed <= 0 ? 0 : (int) Math.ceil((WeatherMath.CATCH_TICKS - progress) / speed);
    }

    // ---------------------------------------------------------------- Fürs Zeichnen

    void clientTick() {
        oldSpin = spin;
        spin += status == Status.CATCHING ? (live ? 22 : 9) : 1.5f;
        if (spin > 360) {
            spin -= 360;
            oldSpin -= 360;
        }
    }

    public float spin(float partialTick) {
        return oldSpin + (spin - oldSpin) * partialTick;
    }

    public int vane() {
        return vane;
    }

    public Status status() {
        return status;
    }

    public Weather weather() {
        return weather;
    }

    public boolean live() {
        return live;
    }

    public ItemStack caught(int slot) {
        return caught.getStackInSlot(slot);
    }

    public ItemStack glass() {
        return glass.getStackInSlot(0);
    }

    // ---------------------------------------------------------------- Speichern

    @Override
    void dropContents() {
        drop(glass, caught);
        if (vane > 0) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), ModContent.VANES.get(vane - 1).toStack());
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("glass", glass.serializeNBT(registries));
        tag.put("caught", caught.serializeNBT(registries));
        tag.putInt("vane", vane);
        tag.putDouble("progress", progress);
        tag.putInt("turn", turn);
        tag.putInt("status", status.ordinal());
        tag.putInt("weather", weather.ordinal());
        tag.putBoolean("live", live);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        glass.load(registries, tag.getCompound("glass"));
        caught.load(registries, tag.getCompound("caught"));
        vane = Math.clamp(tag.getInt("vane"), 0, WeatherMath.MAX_VANE);
        progress = tag.getDouble("progress");
        turn = tag.getInt("turn");
        status = Status.values()[Math.floorMod(tag.getInt("status"), Status.values().length)];
        weather = Weather.ALL.get(Math.floorMod(tag.getInt("weather"), Weather.ALL.size()));
        live = tag.getBoolean("live");
    }
}
