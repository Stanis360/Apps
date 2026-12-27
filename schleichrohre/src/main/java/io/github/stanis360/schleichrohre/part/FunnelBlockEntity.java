package io.github.stanis360.schleichrohre.part;

import io.github.stanis360.schleichrohre.Content;
import io.github.stanis360.schleichrohre.PipeConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

public final class FunnelBlockEntity extends BlockEntity {
    private final ItemStackHandler items = new ItemStackHandler(18) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    public FunnelBlockEntity(BlockPos pos, BlockState state) {
        super(Content.FUNNEL_ENTITY.get(), pos, state);
    }

    public IItemHandler items() {
        return items;
    }

    static void tick(Level level, BlockPos pos, BlockState state, FunnelBlockEntity funnel) {
        // Nicht alle Trichter im selben Tick.
        if ((level.getGameTime() + pos.asLong()) % 10 == 0 && !level.hasNeighborSignal(pos)) {
            funnel.suck((ServerLevel) level);
        }
    }

    public void suck(ServerLevel level) {
        AABB area = new AABB(worldPosition).inflate(PipeConfig.FUNNEL_RANGE.get());
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, area, e -> e.isAlive() && !e.hasPickUpDelay() && !e.getPersistentData().getBoolean("PreventRemoteMovement"))) {
            ItemStack stack = entity.getItem();
            ItemStack rest = ItemHandlerHelper.insertItemStacked(items, stack.copy(), false);
            if (rest.getCount() == stack.getCount()) {
                continue;
            }
            level.sendParticles(ParticleTypes.POOF, entity.getX(), entity.getY() + 0.2, entity.getZ(), 1, 0, 0, 0, 0);
            if (rest.isEmpty()) {
                entity.discard();
            } else {
                entity.setItem(rest);
            }
        }
    }

    void spill() {
        for (int i = 0; i < items.getSlots(); i++) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), items.getStackInSlot(i));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("items", items.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("items"));
    }
}
