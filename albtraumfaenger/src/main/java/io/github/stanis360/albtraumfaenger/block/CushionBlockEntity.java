package io.github.stanis360.albtraumfaenger.block;

import io.github.stanis360.albtraumfaenger.ModContent;
import io.github.stanis360.albtraumfaenger.logic.DreamMath;
import io.github.stanis360.albtraumfaenger.logic.Fear;
import io.github.stanis360.albtraumfaenger.logic.Nightmare;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** Wohnt ein gezähmter Albtraum auf dem Kissen, erledigt er hier seine Arbeit. */
public final class CushionBlockEntity extends BlockEntity {
    public static final Loaded<CushionBlockEntity> ALL = new Loaded<>();

    private ItemStack item = ItemStack.EMPTY;
    @Nullable
    private BlockPos target;
    private final Jobs jobs = new Jobs(this);

    public CushionBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.CUSHION_ENTITY.get(), pos, state);
    }

    public ItemStack item() {
        return item;
    }

    public void setItem(ItemStack stack) {
        item = stack;
        changed();
    }

    @Nullable
    public Nightmare nightmare() {
        return item.get(ModContent.NIGHTMARE.get());
    }

    @Nullable
    public BlockPos target() {
        return target;
    }

    public void setTarget(@Nullable BlockPos pos) {
        target = pos;
        changed();
    }

    void serverTick() {
        Nightmare nightmare = nightmare();
        if (nightmare != null && level instanceof ServerLevel server) {
            jobs.work(server, nightmare);
        }
    }

    /** Die Kiste unter dem Kissen, sonst eine daneben. */
    @Nullable
    IItemHandler container() {
        if (level == null) {
            return null;
        }
        IItemHandler below = level.getCapability(Capabilities.ItemHandler.BLOCK, worldPosition.below(), Direction.UP);
        if (below != null) {
            return below;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            IItemHandler beside = level.getCapability(Capabilities.ItemHandler.BLOCK, worldPosition.relative(side), side.getOpposite());
            if (beside != null) {
                return beside;
            }
        }
        return null;
    }

    /** Sagt dem Spieler, was der Albtraum tut und was ihm fehlt. */
    void greet(Player player) {
        Nightmare nightmare = nightmare();
        if (nightmare == null) {
            player.displayClientMessage(Component.translatable("message.albtraumfaenger.cushion_empty"), true);
            return;
        }
        MutableComponent text = Component.translatable("job.albtraumfaenger." + nightmare.main().key());
        boolean needsChest = nightmare.has(Fear.DEEP) || nightmare.has(Fear.HEIGHT) || nightmare.has(Fear.HUNGER) || nightmare.has(Fear.SILENCE);
        if (needsChest && container() == null) {
            text = Component.translatable("message.albtraumfaenger.needs_chest");
        } else if (nightmare.has(Fear.HEIGHT) && target == null) {
            text = Component.translatable("message.albtraumfaenger.needs_target");
        } else if (nightmare.has(Fear.HEIGHT) && !worldPosition.closerThan(target, DreamMath.carryRange(nightmare.depth()))) {
            text = Component.translatable("message.albtraumfaenger.too_far", DreamMath.carryRange(nightmare.depth()));
        }
        player.displayClientMessage(text, true);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.HEART, worldPosition.getX() + 0.5, worldPosition.getY() + 1.4, worldPosition.getZ() + 0.5, 3, 0.3, 0.2, 0.3, 0);
        }
    }

    /** Hält ein Wächter in der Nähe Monster fern? */
    public static boolean guarded(Level level, BlockPos pos) {
        for (CushionBlockEntity cushion : ALL.in(level)) {
            Nightmare nightmare = cushion.nightmare();
            if (nightmare != null && nightmare.has(Fear.DARK) && cushion.worldPosition.closerThan(pos, DreamMath.guardRadius(nightmare.depth()))) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        ALL.add(this);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        ALL.remove(this);
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        ALL.remove(this);
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("item", item.saveOptional(registries));
        if (target != null) {
            tag.put("target", NbtUtils.writeBlockPos(target));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        item = ItemStack.parseOptional(registries, tag.getCompound("item"));
        target = NbtUtils.readBlockPos(tag, "target").orElse(null);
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
