package io.github.stanis360.sternengiesserei.block;

import io.github.stanis360.sternengiesserei.Content;
import io.github.stanis360.sternengiesserei.cast.Casts;
import io.github.stanis360.sternengiesserei.cast.Refining;
import io.github.stanis360.sternengiesserei.item.MoldItem;
import io.github.stanis360.sternengiesserei.logic.FoundryMath;
import io.github.stanis360.sternengiesserei.logic.Metal;
import io.github.stanis360.sternengiesserei.logic.Shape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

/** Nimmt Metall auf, lässt es abkühlen und hält das fertige Teil bereit. */
public final class CasterBlockEntity extends BlockEntity implements FlowTarget {
    /** Kommt so lange nichts nach, wird aus einem halben Guss Kleinkram, damit der Platz wieder frei ist. */
    private static final int GIVE_UP = 200;

    private ItemStack mold = ItemStack.EMPTY;
    private ItemStack output = ItemStack.EMPTY;
    private FluidStack fluid = FluidStack.EMPTY;
    private int cooled;
    private int coolTime;
    private long lastFill;
    private boolean dirty;

    /** Nur für die Anzeige: geglätteter Füllstand. */
    public float shown;
    public float shownBefore;

    public CasterBlockEntity(BlockPos pos, BlockState state) {
        super(Content.CASTER_ENTITY.get(), pos, state);
    }

    public boolean basin() {
        return getBlockState().is(Content.BASIN);
    }

    public ItemStack mold() {
        return mold;
    }

    public ItemStack output() {
        return output;
    }

    public FluidStack fluid() {
        return fluid;
    }

    public boolean cooling() {
        return coolTime > 0;
    }

    /** Wie weit der Guss erkaltet ist, von 0 bis 1. */
    public float cooled() {
        return coolTime == 0 ? 0 : Math.min(1, cooled / (float) coolTime);
    }

    @Nullable
    public Shape shape() {
        return basin() ? Shape.BLOCK : mold.getItem() instanceof MoldItem item ? item.shape : null;
    }

    /** Was gerade entsteht. */
    public ItemStack result() {
        Shape shape = shape();
        Metal metal = Content.metal(fluid.getFluid());
        return shape == null || metal == null ? ItemStack.EMPTY : Casts.result(metal, shape);
    }

    // ---------------------------------------------------------------- Takt

    void clientTick() {
        shownBefore = shown;
        Shape shape = shape();
        float target = fluid.isEmpty() || shape == null ? 0 : fluid.getAmount() / (float) shape.cost;
        shown = target == 0 ? 0 : shown + (target - shown) * 0.35f;
        if (coolTime > 0) {
            cooled++;
        }
    }

    void serverTick() {
        long time = level.getGameTime();
        if (coolTime > 0 && ++cooled >= coolTime) {
            finish();
        } else if (coolTime == 0 && !fluid.isEmpty() && time - lastFill > GIVE_UP) {
            crumble();
        }
        if (!output.isEmpty() && time % 4 == 0) {
            push();
        }
        if (dirty && time % 2 == 0) {
            dirty = false;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    private void touch() {
        dirty = true;
        setChanged();
    }

    private void finish() {
        Shape shape = shape();
        Metal metal = Content.metal(fluid.getFluid());
        if (shape != null && metal != null) {
            Metal target = Refining.target(level, worldPosition, metal, shape);
            if (Refining.affordable(level, worldPosition, target, shape, 1) < 1) {
                // Das Mondsilber bleibt heiß, bis die Blitzspule genug Strom für ihren Schlag hat.
                return;
            }
            Refining.pay(level, worldPosition, target, shape, 1);
            output = Casts.result(target, shape).copy();
        } else {
            output = ItemStack.EMPTY;
        }
        fluid = FluidStack.EMPTY;
        cooled = 0;
        coolTime = 0;
        touch();
        ((ServerLevel) level).sendParticles(ParticleTypes.CLOUD, worldPosition.getX() + 0.5, worldPosition.getY() + 0.8, worldPosition.getZ() + 0.5, 4, 0.2, 0.05, 0.2, 0.01);
        level.playSound(null, worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.25f, 1.7f);
    }

    private void crumble() {
        Metal metal = Content.metal(fluid.getFluid());
        int amount = fluid.getAmount();
        ItemStack ingot = metal == null ? ItemStack.EMPTY : Casts.result(metal, Shape.INGOT);
        ItemStack nugget = metal == null ? ItemStack.EMPTY : Casts.result(metal, Shape.NUGGET);
        fluid = FluidStack.EMPTY;
        if (amount >= FoundryMath.INGOT && !ingot.isEmpty()) {
            output = ingot.copyWithCount(amount / FoundryMath.INGOT);
        } else if (amount >= Shape.NUGGET.cost && !nugget.isEmpty()) {
            output = nugget.copyWithCount(amount / Shape.NUGGET.cost);
        }
        touch();
    }

    /** Legt Fertiges in die Kiste darunter. */
    private void push() {
        IItemHandler below = level.getCapability(Capabilities.ItemHandler.BLOCK, worldPosition.below(), Direction.UP);
        if (below != null) {
            ItemStack rest = ItemHandlerHelper.insertItemStacked(below, output.copy(), false);
            if (rest.getCount() != output.getCount()) {
                output = rest;
                touch();
            }
        }
    }

    // ---------------------------------------------------------------- Bedienung

    boolean useByHand(ItemStack stack, Player player) {
        if (basin() || !(stack.getItem() instanceof MoldItem item) || !output.isEmpty()) {
            return false;
        }
        if (level.isClientSide) {
            return true;
        }
        if (item.shape == Shape.BLOCK) {
            player.displayClientMessage(Component.translatable("message.sternengiesserei.table.block_mold"), true);
            return true;
        }
        if (!fluid.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.sternengiesserei.table.busy"), true);
            return true;
        }
        ItemStack old = mold;
        mold = stack.consumeAndReturn(1, player);
        give(player, old);
        level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1, 0.8f);
        touch();
        return true;
    }

    void click(Player player) {
        if (!output.isEmpty()) {
            give(player, output);
            output = ItemStack.EMPTY;
            level.playSound(null, worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4f, 1.2f);
            touch();
        } else if (!fluid.isEmpty()) {
            if (player.isSecondaryUseActive() && coolTime == 0) {
                crumble();
            } else {
                // Wer fertig abgekühlt ist und trotzdem noch hier liegt, wartet auf Strom.
                player.displayClientMessage(Component.translatable("message.sternengiesserei." + (coolTime > 0 && cooled >= coolTime ? "coil.waits" : "table.busy")), true);
            }
        } else if (!mold.isEmpty()) {
            give(player, mold);
            mold = ItemStack.EMPTY;
            touch();
        } else if (!basin()) {
            player.displayClientMessage(Component.translatable("message.sternengiesserei.table.needs_mold"), true);
        }
    }

    static void give(Player player, ItemStack stack) {
        if (!stack.isEmpty() && !player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    // ---------------------------------------------------------------- Anschlüsse

    private final IFluidHandler fluids = new IFluidHandler() {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return fluid.copy();
        }

        @Override
        public int getTankCapacity(int tank) {
            Shape shape = shape();
            return shape == null ? 0 : shape.cost;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            Shape shape = shape();
            Metal metal = Content.metal(stack.getFluid());
            return shape != null && metal != null && !Casts.result(metal, shape).isEmpty();
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (coolTime > 0 || !output.isEmpty() || !isFluidValid(0, resource) || !fluid.isEmpty() && !fluid.is(resource.getFluid())) {
                return 0;
            }
            int cost = shape().cost;
            // Nicht alles auf einmal, man soll es ja fließen sehen.
            int amount = Math.min(Math.min(resource.getAmount(), cost - fluid.getAmount()), Math.max(10, cost / 10));
            if (action.execute() && amount > 0) {
                fluid = resource.copyWithAmount(fluid.getAmount() + amount);
                lastFill = level.getGameTime();
                if (fluid.getAmount() >= cost) {
                    cooled = 0;
                    coolTime = FoundryMath.cooling(cost, isCooled(level, worldPosition));
                }
                touch();
            }
            return amount;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    };

    /** Wasser oder Eis daneben kühlt. */
    static boolean isCooled(Level level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            BlockState state = level.getBlockState(pos.relative(side));
            if (state.is(Content.COOLS) || state.getFluidState().is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }

    public IFluidHandler fluids() {
        return fluids;
    }

    private final IItemHandler automation = new IItemHandler() {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return output;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (amount <= 0 || output.isEmpty()) {
                return ItemStack.EMPTY;
            }
            ItemStack taken = output.copyWithCount(Math.min(amount, output.getCount()));
            if (!simulate) {
                output = output.copyWithCount(output.getCount() - taken.getCount());
                touch();
            }
            return taken;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    };

    public IItemHandler automation() {
        return automation;
    }

    // ---------------------------------------------------------------- Speichern

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("mold", mold.saveOptional(registries));
        tag.put("output", output.saveOptional(registries));
        tag.put("fluid", fluid.saveOptional(registries));
        tag.putInt("cooled", cooled);
        tag.putInt("cool_time", coolTime);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        mold = ItemStack.parseOptional(registries, tag.getCompound("mold"));
        output = ItemStack.parseOptional(registries, tag.getCompound("output"));
        fluid = FluidStack.parseOptional(registries, tag.getCompound("fluid"));
        cooled = tag.getInt("cooled");
        coolTime = tag.getInt("cool_time");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
