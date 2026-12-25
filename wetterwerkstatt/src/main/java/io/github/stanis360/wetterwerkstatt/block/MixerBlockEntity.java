package io.github.stanis360.wetterwerkstatt.block;

import io.github.stanis360.wetterwerkstatt.ModContent;
import io.github.stanis360.wetterwerkstatt.item.BottleItem;
import io.github.stanis360.wetterwerkstatt.logic.Weather;
import io.github.stanis360.wetterwerkstatt.logic.WeatherMath;
import io.github.stanis360.wetterwerkstatt.menu.MixerMenu;
import io.github.stanis360.wetterwerkstatt.world.Milestones;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

/** Mischt zwei Wetter zu einem neuen oder macht aus zwei gleichen eines, das stärker ist. */
public final class MixerBlockEntity extends SyncedBlockEntity implements MenuProvider {
    public static final int FIRST = 0;
    public static final int SECOND = 1;
    public static final int STIR = 2;
    public static final int RESULT = 3;
    public static final int GLASS = 4;
    public static final int SLOTS = 5;

    /** Was mit dem aktuellen Inhalt möglich ist, auch wenn die Rührzutat noch fehlt. */
    public record Plan(Weather weather, int grade, int fromFirst, int fromSecond, TagKey<Item> stir, int ticks) {
        public ItemStack result() {
            return BottleItem.stack(weather, grade);
        }
    }

    public enum Status { EMPTY, CLASH, STRONGEST, NEEDS_STIR, FULL, WORKING }

    private final Store items = new Store(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case FIRST, SECOND -> stack.getItem() instanceof BottleItem;
                case STIR -> isStir(stack);
                default -> false;
            };
        }
    };
    private int progress;
    private boolean working;
    private float spin;
    private float oldSpin;

    private final IItemHandler automation = new IItemHandler() {
        @Override
        public int getSlots() {
            return SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        /** Rohre legen in den zweiten Platz nur, was zum ersten passt. Sonst verstopft der Kessel. */
        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot >= RESULT || (slot == FIRST || slot == SECOND) && !fits(slot, stack)) {
                return stack;
            }
            return items.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot >= RESULT ? items.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return items.isItemValid(slot, stack);
        }
    };

    public MixerBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.MIXER_ENTITY.get(), pos, state);
    }

    public IItemHandler automation() {
        return automation;
    }

    public IItemHandlerModifiable items() {
        return items;
    }

    private static boolean isStir(ItemStack stack) {
        return stack.is(ModContent.STIR_MIX) || stack.is(ModContent.STIR_MASTER) || stack.is(ModContent.STIR_GRADE_2) || stack.is(ModContent.STIR_GRADE_3);
    }

    private boolean fits(int slot, ItemStack stack) {
        Weather weather = BottleItem.weather(stack);
        ItemStack here = items.getStackInSlot(slot);
        ItemStack other = items.getStackInSlot(slot == FIRST ? SECOND : FIRST);
        if (weather == null || !here.isEmpty()) {
            return weather != null;
        }
        return other.isEmpty() || Weather.mix(weather, BottleItem.weather(other)) != null;
    }

    @Nullable
    public Plan plan() {
        ItemStack first = items.getStackInSlot(FIRST);
        ItemStack second = items.getStackInSlot(SECOND);
        Weather a = BottleItem.weather(first);
        Weather b = BottleItem.weather(second);
        if (a != null && b != null && a != b) {
            Weather mixed = Weather.mix(a, b);
            return mixed == null ? null : new Plan(mixed, Math.min(BottleItem.grade(first), BottleItem.grade(second)), 1, 1,
                    mixed.tier() == 2 ? ModContent.STIR_MIX : ModContent.STIR_MASTER, WeatherMath.mixTicks(mixed.tier()));
        }
        // Zwei gleiche dürfen auch im selben Platz liegen.
        if (a != null && b != null && BottleItem.grade(first) == BottleItem.grade(second)) {
            return stronger(first, 1, 1);
        }
        if (b == null && first.getCount() >= 2) {
            return stronger(first, 2, 0);
        }
        return a == null && second.getCount() >= 2 ? stronger(second, 0, 2) : null;
    }

    @Nullable
    private static Plan stronger(ItemStack bottle, int fromFirst, int fromSecond) {
        int grade = BottleItem.grade(bottle) + 1;
        return grade > WeatherMath.MAX_GRADE ? null : new Plan(BottleItem.weather(bottle), grade, fromFirst, fromSecond,
                grade == 2 ? ModContent.STIR_GRADE_2 : ModContent.STIR_GRADE_3, WeatherMath.mixTicks(grade));
    }

    public Status status() {
        Plan plan = plan();
        ItemStack first = items.getStackInSlot(FIRST);
        ItemStack second = items.getStackInSlot(SECOND);
        if (plan == null) {
            Weather a = BottleItem.weather(first);
            Weather b = BottleItem.weather(second);
            if (a != null && b != null) {
                return a == b && BottleItem.grade(first) == BottleItem.grade(second) ? Status.STRONGEST : Status.CLASH;
            }
            return first.getCount() + second.getCount() >= 2 ? Status.STRONGEST : Status.EMPTY;
        }
        if (!items.getStackInSlot(STIR).is(plan.stir())) {
            return Status.NEEDS_STIR;
        }
        return hasRoom(plan) ? Status.WORKING : Status.FULL;
    }

    private boolean hasRoom(Plan plan) {
        ItemStack result = items.getStackInSlot(RESULT);
        ItemStack glass = items.getStackInSlot(GLASS);
        return (result.isEmpty() || ItemStack.isSameItemSameComponents(result, plan.result()) && result.getCount() < result.getMaxStackSize())
                && glass.getCount() < Items.GLASS_BOTTLE.getDefaultMaxStackSize();
    }

    void serverTick() {
        if (!firstThisTick() || !(level instanceof ServerLevel server)) {
            return;
        }
        boolean now = status() == Status.WORKING;
        if (now) {
            Plan plan = plan();
            progress++;
            setChanged();
            if (progress % 40 == 1) {
                server.playSound(null, worldPosition, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.4f, 0.8f);
            }
            if (progress >= plan.ticks()) {
                progress = 0;
                finish(server, plan);
            }
        } else if (progress > 0) {
            progress = 0;
            changed();
        }
        if (now != working) {
            working = now;
            changed();
        }
        if (lastTick % 5 == 0) {
            syncIfNeeded();
        }
    }

    private void finish(ServerLevel server, Plan plan) {
        items.extractItem(FIRST, plan.fromFirst(), false);
        items.extractItem(SECOND, plan.fromSecond(), false);
        items.extractItem(STIR, 1, false);
        ItemStack result = plan.result();
        result.grow(items.getStackInSlot(RESULT).getCount());
        items.setStackInSlot(RESULT, result);
        items.setStackInSlot(GLASS, new ItemStack(Items.GLASS_BOTTLE, items.getStackInSlot(GLASS).getCount() + 1));
        server.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.2f, 0.7f + 0.2f * plan.grade());
        Milestones.reach(server, worldPosition, plan.stir() == ModContent.STIR_GRADE_2 || plan.stir() == ModContent.STIR_GRADE_3 ? "stronger" : "mixed_bottle");
    }

    // ---------------------------------------------------------------- Fürs Zeichnen

    void clientTick() {
        oldSpin = spin;
        spin += working ? 14 : 1.2f;
        if (working) {
            progress++;
        }
        if (spin > 360) {
            spin -= 360;
            oldSpin -= 360;
        }
    }

    public float spin(float partialTick) {
        return oldSpin + (spin - oldSpin) * partialTick;
    }

    public boolean working() {
        return working;
    }

    /** Fortschritt von 0 bis 1. */
    public float progress() {
        Plan plan = plan();
        return plan == null || !working ? 0 : Math.min(1, progress / (float) plan.ticks());
    }

    // ---------------------------------------------------------------- Menü und Speichern

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MixerMenu(id, inventory, this);
    }

    @Override
    void dropContents() {
        drop(items);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("items", items.serializeNBT(registries));
        tag.putInt("progress", progress);
        tag.putBoolean("working", working);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.load(registries, tag.getCompound("items"));
        progress = tag.getInt("progress");
        working = tag.getBoolean("working");
    }
}
