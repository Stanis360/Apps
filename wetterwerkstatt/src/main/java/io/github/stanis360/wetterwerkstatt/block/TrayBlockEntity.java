package io.github.stanis360.wetterwerkstatt.block;

import io.github.stanis360.wetterwerkstatt.ModContent;
import io.github.stanis360.wetterwerkstatt.WeatherConfig;
import io.github.stanis360.wetterwerkstatt.logic.Weather;
import io.github.stanis360.wetterwerkstatt.logic.WeatherMath;
import io.github.stanis360.wetterwerkstatt.world.Milestones;
import io.github.stanis360.wetterwerkstatt.world.Sky;
import io.github.stanis360.wetterwerkstatt.world.WeatherCell;
import io.github.stanis360.wetterwerkstatt.world.Weathers;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Offene Schale: Das Wetter verwandelt, was darin liegt. Sternschnuppen fallen hier hinein. */
public final class TrayBlockEntity extends SyncedBlockEntity {
    public static final int INPUTS = 4;
    public static final int OUTPUTS = 9;
    private static final int LOOK_INTERVAL = 10;

    private final Store input = new Store(INPUTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return accepts(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            super.onContentsChanged(slot);
            nextLook = 0;
        }
    };
    private final Store output = new Store(OUTPUTS);
    private final int[] progress = new int[INPUTS];
    private final WeatheringRecipe[] active = new WeatheringRecipe[INPUTS];
    private int speed = 1;
    private long nextLook;

    private final IItemHandler automation = new IItemHandler() {
        @Override
        public int getSlots() {
            return INPUTS + OUTPUTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot < INPUTS ? input.getStackInSlot(slot) : output.getStackInSlot(slot - INPUTS);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot < INPUTS ? input.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot < INPUTS ? ItemStack.EMPTY : output.extractItem(slot - INPUTS, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot < INPUTS && accepts(stack);
        }
    };

    public TrayBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.TRAY_ENTITY.get(), pos, state);
    }

    public IItemHandler automation() {
        return automation;
    }

    public ItemStack input(int slot) {
        return input.getStackInSlot(slot);
    }

    public ItemStack output(int slot) {
        return output.getStackInSlot(slot);
    }

    /** Nimmt eine Beute auf und gibt zurück, was nicht mehr hineinpasst. */
    public ItemStack store(ItemStack stack) {
        return ItemHandlerHelper.insertItemStacked(output, stack, false);
    }

    private static List<RecipeHolder<WeatheringRecipe>> recipes(Level level, ItemStack stack) {
        return stack.isEmpty() ? List.of() : level.getRecipeManager().getRecipesFor(ModContent.WEATHERING.get(), new SingleRecipeInput(stack), level);
    }

    @Nullable
    private static IEnergyStorage battery(ItemStack stack) {
        IEnergyStorage energy = stack.getCount() == 1 ? stack.getCapability(Capabilities.EnergyStorage.ITEM) : null;
        return energy != null && energy.canReceive() ? energy : null;
    }

    boolean accepts(ItemStack stack) {
        return level != null && (battery(stack) != null || !recipes(level, stack).isEmpty());
    }

    void serverTick() {
        if (!firstThisTick() || !(level instanceof ServerLevel server)) {
            return;
        }
        if (lastTick >= nextLook) {
            nextLook = lastTick + LOOK_INTERVAL;
            look(server);
        }
        for (int slot = 0; slot < INPUTS; slot++) {
            WeatheringRecipe recipe = active[slot];
            if (recipe == null) {
                charge(slot);
                continue;
            }
            progress[slot] += speed;
            if (progress[slot] < recipe.ticks()) {
                continue;
            }
            progress[slot] = 0;
            ItemStack result = recipe.result().copy();
            if (ItemHandlerHelper.insertItemStacked(output, result, true).isEmpty()) {
                input.extractItem(slot, 1, false);
                store(result);
                server.sendParticles(ParticleTypes.POOF, worldPosition.getX() + 0.5, worldPosition.getY() + 0.6, worldPosition.getZ() + 0.5, 1, 0.15, 0, 0.15, 0.01);
                Milestones.reach(server, worldPosition, "weathering");
            }
        }
        syncIfNeeded();
    }

    private void look(ServerLevel server) {
        boolean open = server.canSeeSky(worldPosition.above());
        WeatherCell cell = Weathers.at(server, worldPosition);
        speed = cell == null ? 1 : WeatherMath.traySpeed(cell.weather().tier(), cell.grade());
        for (int slot = 0; slot < INPUTS; slot++) {
            WeatheringRecipe found = !open ? null : recipes(server, input.getStackInSlot(slot)).stream().map(RecipeHolder::value)
                    .filter(r -> Sky.touches(server, worldPosition, r.weather()))
                    // Passt mehreres, gewinnt das seltenere Wetter.
                    .max(Comparator.comparingInt(r -> r.weather().tier() * 100 - r.weather().ordinal())).orElse(null);
            if (found != active[slot]) {
                active[slot] = found;
                progress[slot] = 0;
            }
        }
    }

    /** Akkus laden sich im Gewitter auf und rutschen danach zu den fertigen Dingen. */
    private void charge(int slot) {
        ItemStack stack = input.getStackInSlot(slot);
        if (stack.isEmpty()) {
            return;
        }
        IEnergyStorage energy = battery(stack);
        if (energy == null) {
            return;
        }
        WeatherCell cell = Weathers.at(level, worldPosition);
        if (cell != null && cell.weather().contains(Weather.THUNDER) && level.canSeeSky(worldPosition.above())) {
            double wanted = WeatherMath.charge(cell.weather().contains(Weather.SOLAR), cell.grade()) * WeatherConfig.CHARGE.get();
            energy.receiveEnergy((int) Math.min(Integer.MAX_VALUE, wanted), false);
            setChanged();
            if (energy.receiveEnergy(1, true) == 0 && ItemHandlerHelper.insertItemStacked(output, stack.copy(), true).isEmpty()) {
                store(input.extractItem(slot, 1, false));
            }
        }
    }

    void give(Player player, ItemStack stack) {
        ItemStack rest = ItemHandlerHelper.insertItemStacked(input, stack.copy(), false);
        if (rest.getCount() < stack.getCount()) {
            level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.7f, 1);
        }
        if (!player.hasInfiniteMaterials()) {
            stack.setCount(rest.getCount());
        }
        tell(player);
    }

    /** Erst kommt Fertiges heraus, danach das, was noch liegt. */
    void takeOrTell(Player player) {
        if (take(player, output) || take(player, input)) {
            level.playSound(null, worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4f, 1.4f);
        } else {
            player.displayClientMessage(Component.translatable("message.wetterwerkstatt.tray_empty"), true);
        }
    }

    private static boolean take(Player player, Store store) {
        boolean took = false;
        for (int slot = 0; slot < store.getSlots(); slot++) {
            ItemStack stack = store.extractItem(slot, 64, false);
            took |= !stack.isEmpty();
            player.getInventory().placeItemBackInInventory(stack);
        }
        return took;
    }

    private void tell(Player player) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        look(server);
        if (!server.canSeeSky(worldPosition.above())) {
            player.displayClientMessage(Component.translatable("message.wetterwerkstatt.no_sky"), true);
            return;
        }
        for (int slot = 0; slot < INPUTS; slot++) {
            if (active[slot] != null) {
                player.displayClientMessage(Component.translatable("message.wetterwerkstatt.weathering", active[slot].result().getHoverName(),
                        WeatherMath.clock(active[slot].ticks() / speed)), true);
                return;
            }
        }
        for (int slot = INPUTS - 1; slot >= 0; slot--) {
            List<RecipeHolder<WeatheringRecipe>> waiting = recipes(server, input.getStackInSlot(slot));
            if (!waiting.isEmpty()) {
                player.displayClientMessage(Component.translatable("message.wetterwerkstatt.needs_weather",
                        Component.translatable("weather.wetterwerkstatt." + waiting.getFirst().value().weather().id())), true);
                return;
            }
        }
        player.displayClientMessage(Component.translatable("message.wetterwerkstatt.needs_weather",
                Component.translatable("weather.wetterwerkstatt.thunder")), true);
    }

    @Override
    void dropContents() {
        drop(input, output);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("input", input.serializeNBT(registries));
        tag.put("output", output.serializeNBT(registries));
        tag.putIntArray("progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        input.load(registries, tag.getCompound("input"));
        output.load(registries, tag.getCompound("output"));
        int[] saved = tag.getIntArray("progress");
        System.arraycopy(saved, 0, progress, 0, Math.min(saved.length, INPUTS));
    }
}
