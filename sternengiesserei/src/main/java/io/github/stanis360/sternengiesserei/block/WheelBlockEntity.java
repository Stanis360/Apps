package io.github.stanis360.sternengiesserei.block;

import io.github.stanis360.sternengiesserei.Content;
import io.github.stanis360.sternengiesserei.cast.Casts;
import io.github.stanis360.sternengiesserei.cast.Refining;
import io.github.stanis360.sternengiesserei.item.MoldItem;
import io.github.stanis360.sternengiesserei.logic.FoundryMath;
import io.github.stanis360.sternengiesserei.logic.Metal;
import io.github.stanis360.sternengiesserei.logic.Shape;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/** Acht Formen auf einem Rad. Vorne läuft Metall hinein, hinten fällt das fertige Teil heraus. */
public final class WheelBlockEntity extends BlockEntity implements FlowTarget {
    private static final int OUTPUTS = 9;

    private final ItemStackHandler items = new ItemStackHandler(OUTPUTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private ItemStack mold = ItemStack.EMPTY;
    private FluidStack fluid = FluidStack.EMPTY;
    private int stage = 1;
    private double work;
    private boolean turning;
    /** Mondsilber ist da, aber der Blitzspule fehlt Strom. */
    private boolean waiting;
    private long lastCast;
    private boolean dirty;

    /** Nur für die Anzeige. */
    public float angle;
    public float angleBefore;
    private float spin;

    public WheelBlockEntity(BlockPos pos, BlockState state) {
        super(Content.WHEEL_ENTITY.get(), pos, state);
    }

    public int stage() {
        return stage;
    }

    public void setStage(int stage) {
        this.stage = Math.clamp(stage, 1, FoundryMath.WHEEL_LEVELS);
        touch();
    }

    public ItemStack mold() {
        return mold;
    }

    public FluidStack fluid() {
        return fluid;
    }

    public boolean turning() {
        return turning;
    }

    @Nullable
    public Shape shape() {
        return mold.getItem() instanceof MoldItem item ? item.shape : null;
    }

    public ItemStack result() {
        Shape shape = shape();
        Metal metal = Content.metal(fluid.getFluid());
        return shape == null || metal == null ? ItemStack.EMPTY : Casts.result(metal, shape);
    }

    private int capacity() {
        Shape shape = shape();
        // Genug für vier Ticks, damit ein Hahn, der nur jeden zweiten Tick gießt, das Rad nie warten lässt.
        return shape == null ? 0 : shape.cost * Math.max(4, FoundryMath.wheel(stage) / 5);
    }

    void clientTick() {
        angleBefore = angle;
        spin += ((turning ? 2.5f + stage * 2.5f : 0) - spin) * 0.1f;
        angle += spin;
        if (angle > 360) {
            angle -= 360;
            angleBefore -= 360;
        }
    }

    void serverTick() {
        long time = level.getGameTime();
        Shape shape = shape();
        Metal metal = Content.metal(fluid.getFluid());
        Metal target = shape == null || metal == null ? metal : Refining.target(level, worldPosition, metal, shape);
        ItemStack result = shape == null || target == null ? ItemStack.EMPTY : Casts.result(target, shape);
        if (shape != null && !result.isEmpty() && fluid.getAmount() >= shape.cost) {
            work = Math.min(work + FoundryMath.wheel(stage) / 20.0, Math.max(1, FoundryMath.wheel(stage) / 5.0));
            int count = Math.min((int) work, fluid.getAmount() / shape.cost);
            count = Refining.affordable(level, worldPosition, target, shape, count);
            waiting = count == 0 && work >= 1;
            while (count > 0) {
                int batch = Math.min(count, result.getMaxStackSize());
                ItemStack rest = ItemHandlerHelper.insertItemStacked(items, result.copyWithCount(batch), false);
                int done = batch - rest.getCount();
                fluid.shrink(done * shape.cost);
                Refining.pay(level, worldPosition, target, shape, done);
                work -= done;
                count -= done;
                if (done > 0) {
                    lastCast = time;
                    setChanged();
                }
                if (done < batch) {
                    break;
                }
            }
            if (fluid.isEmpty()) {
                fluid = FluidStack.EMPTY;
            }
        }
        push();
        boolean turns = time - lastCast < 20 && lastCast > 0;
        if (turns != turning) {
            turning = turns;
            dirty = true;
        }
        if (dirty && time % 4 == 0) {
            dirty = false;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    private void touch() {
        dirty = true;
        setChanged();
    }

    /** Legt Fertiges in die Kiste darunter. */
    private void push() {
        IItemHandler below = null;
        for (int slot = 0; slot < OUTPUTS; slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            below = below != null ? below : level.getCapability(Capabilities.ItemHandler.BLOCK, worldPosition.below(), Direction.UP);
            if (below == null) {
                return;
            }
            ItemStack rest = ItemHandlerHelper.insertItemStacked(below, stack.copy(), false);
            if (rest.getCount() == stack.getCount()) {
                return;
            }
            items.setStackInSlot(slot, rest);
        }
    }

    // ---------------------------------------------------------------- Bedienung

    boolean useByHand(ItemStack stack, Player player) {
        if (stack.getItem() instanceof MoldItem) {
            if (!level.isClientSide) {
                ItemStack old = mold;
                mold = stack.consumeAndReturn(1, player);
                CasterBlockEntity.give(player, old);
                // Ein Rest in den alten Formen passt in die neue vielleicht nicht, darum läuft er ab.
                fluid = FluidStack.EMPTY;
                work = 0;
                level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1, 0.8f);
                touch();
            }
            return true;
        }
        if (stage >= FoundryMath.WHEEL_LEVELS || !stack.is(upgradeItem())) {
            return false;
        }
        if (!level.isClientSide) {
            int cost = FoundryMath.wheelUpgrade(stage);
            if (stack.getCount() < cost && !player.hasInfiniteMaterials()) {
                player.displayClientMessage(Component.translatable("message.sternengiesserei.wheel.upgrade", cost, stack.getHoverName()), true);
            } else {
                stack.consume(cost, player);
                setStage(stage + 1);
                level.playSound(null, worldPosition, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1, 0.8f);
                info(player);
            }
        }
        return true;
    }

    /** Der Barren, mit dem es auf die nächste Stufe geht. */
    public Item upgradeItem() {
        return Content.INGOTS.get(switch (stage) {
            case 1 -> Metal.STAR_STEEL;
            case 2 -> Metal.COMET_GOLD;
            case 3 -> Metal.NOVA;
            default -> Metal.MOON_SILVER;
        }).get();
    }

    void click(Player player) {
        if (player.isSecondaryUseActive() && !mold.isEmpty()) {
            CasterBlockEntity.give(player, mold);
            mold = ItemStack.EMPTY;
            fluid = FluidStack.EMPTY;
            touch();
            return;
        }
        info(player);
    }

    private void info(Player player) {
        player.displayClientMessage(waiting ? Component.translatable("message.sternengiesserei.coil.waits") : mold.isEmpty() ? Component.translatable("message.sternengiesserei.wheel.needs_mold")
                : Component.translatable("message.sternengiesserei.wheel.info", stage, FoundryMath.wheel(stage)), true);
    }

    List<ItemStack> contents() {
        List<ItemStack> out = new ArrayList<>(List.of(mold));
        for (int i = 0; i < OUTPUTS; i++) {
            out.add(items.getStackInSlot(i));
        }
        return out;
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
            return capacity();
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            Shape shape = shape();
            Metal metal = Content.metal(stack.getFluid());
            return shape != null && metal != null && !Casts.result(metal, shape).isEmpty();
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (!isFluidValid(0, resource)) {
                return 0;
            }
            boolean same = fluid.isEmpty() || fluid.is(resource.getFluid());
            // Ein Rest, der für kein ganzes Teil mehr reicht, macht dem nächsten Metall Platz.
            boolean leftover = !same && fluid.getAmount() < shape().cost && level.getGameTime() - lastCast > 40;
            if (!same && !leftover) {
                return 0;
            }
            int have = same ? fluid.getAmount() : 0;
            int amount = Math.clamp(capacity() - have, 0, resource.getAmount());
            if (action.execute() && amount > 0) {
                if (fluid.isEmpty() || leftover) {
                    dirty = true;
                }
                fluid = resource.copyWithAmount(have + amount);
                setChanged();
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

    public IFluidHandler fluids() {
        return fluids;
    }

    private final IItemHandler automation = new IItemHandler() {
        @Override
        public int getSlots() {
            return OUTPUTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return items.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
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
        tag.put("items", items.serializeNBT(registries));
        tag.put("mold", mold.saveOptional(registries));
        tag.put("fluid", fluid.saveOptional(registries));
        tag.putInt("stage", stage);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("items"));
        mold = ItemStack.parseOptional(registries, tag.getCompound("mold"));
        fluid = FluidStack.parseOptional(registries, tag.getCompound("fluid"));
        stage = Math.clamp(tag.getInt("stage"), 1, FoundryMath.WHEEL_LEVELS);
        turning = tag.getBoolean("turning");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveCustomOnly(registries);
        tag.putBoolean("turning", turning);
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
