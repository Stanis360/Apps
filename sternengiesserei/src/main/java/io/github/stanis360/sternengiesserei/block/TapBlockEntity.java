package io.github.stanis360.sternengiesserei.block;

import io.github.stanis360.sternengiesserei.Content;
import io.github.stanis360.sternengiesserei.cast.Melting;
import io.github.stanis360.sternengiesserei.logic.FoundryMath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

/** Lässt Metall aus dem Tiegel laufen, nach unten oder in eine Rinne. */
public final class TapBlockEntity extends BlockEntity {
    /** Nur alle zwei Ticks, dafür doppelt so viel: Die Wegsuche durch die Rinnen kostet sonst zu viel. */
    private static final int EVERY = 2;

    /** Nur dieses Metall, leer für die unterste Schicht. */
    private Fluid only = Fluids.EMPTY;
    private Fluid flowing = Fluids.EMPTY;
    private int drop;
    private long lastFlow;

    public TapBlockEntity(BlockPos pos, BlockState state) {
        super(Content.TAP_ENTITY.get(), pos, state);
    }

    public Fluid only() {
        return only;
    }

    public Fluid flowing() {
        return flowing;
    }

    public int drop() {
        return drop;
    }

    @Nullable
    private CrucibleBlockEntity crucible() {
        return Crucibles.at(level, worldPosition.relative(getBlockState().getValue(TapBlock.FACING).getOpposite()));
    }

    /** Ein Stück Metall in der Hand sagt dem Hahn, was er zapfen soll. */
    boolean choose(ItemStack stack, Player player) {
        Melting.Melt melt = Melting.of(level, stack);
        if (melt == null) {
            return false;
        }
        if (!level.isClientSide) {
            set(melt.fluid(), player);
        }
        return true;
    }

    void click(Player player) {
        if (level.isClientSide) {
            return;
        }
        if (player.isSecondaryUseActive()) {
            set(Fluids.EMPTY, player);
            return;
        }
        open(!getBlockState().getValue(TapBlock.OPEN));
        if (getBlockState().getValue(TapBlock.OPEN) && crucible() == null) {
            player.displayClientMessage(Component.translatable("message.sternengiesserei.tap.no_crucible"), true);
        }
    }

    public void open(boolean open) {
        level.setBlock(worldPosition, getBlockState().setValue(TapBlock.OPEN, open), 3);
        level.playSound(null, worldPosition, open ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.7f, 1.3f);
    }

    public void set(Fluid fluid, @Nullable Player player) {
        only = fluid;
        setChanged();
        sync();
        if (player != null) {
            player.displayClientMessage(fluid == Fluids.EMPTY ? Component.translatable("message.sternengiesserei.tap.any")
                    : Component.translatable("message.sternengiesserei.tap.only", new FluidStack(fluid, 1).getHoverName()), true);
        }
    }

    void clientTick() {
        if (flowing != Fluids.EMPTY && level.random.nextInt(40) == 0) {
            level.playLocalSound(worldPosition, SoundEvents.LAVA_AMBIENT, SoundSource.BLOCKS, 0.35f, 1.4f, false);
        }
    }

    void serverTick() {
        long time = level.getGameTime();
        if (time % EVERY == 0 && getBlockState().getValue(TapBlock.OPEN) && !level.hasNeighborSignal(worldPosition)) {
            pour(time);
        }
        if (flowing != Fluids.EMPTY && time - lastFlow > 8) {
            flowing = Fluids.EMPTY;
            sync();
        }
    }

    private void pour(long time) {
        CrucibleBlockEntity crucible = crucible();
        if (crucible == null || crucible.metals().isEmpty()) {
            return;
        }
        Fluid fluid = only == Fluids.EMPTY ? crucible.bottom() : only;
        int amount = fluid == null ? 0 : Math.min(crucible.amount(fluid), FoundryMath.tap(crucible.stage()) * EVERY);
        BlockPos target = amount == 0 ? null : Flow.below(level, worldPosition);
        if (target == null) {
            return;
        }
        int poured = Flow.pour(level, target, new FluidStack(fluid, amount), false);
        if (poured > 0) {
            crucible.take(fluid, poured);
            lastFlow = time;
            int depth = worldPosition.getY() - target.getY();
            if (flowing != fluid || drop != depth) {
                flowing = fluid;
                drop = depth;
                sync();
            }
        }
    }

    private void sync() {
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    private static Fluid read(CompoundTag tag, String key) {
        ResourceLocation id = ResourceLocation.tryParse(tag.getString(key));
        return id == null ? Fluids.EMPTY : BuiltInRegistries.FLUID.get(id);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("only", BuiltInRegistries.FLUID.getKey(only).toString());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        only = read(tag, "only");
        if (tag.contains("flowing")) {
            flowing = read(tag, "flowing");
            drop = tag.getInt("drop");
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveCustomOnly(registries);
        tag.putString("flowing", BuiltInRegistries.FLUID.getKey(flowing).toString());
        tag.putInt("drop", drop);
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
