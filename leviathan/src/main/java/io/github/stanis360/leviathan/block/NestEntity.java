package io.github.stanis360.leviathan.block;

import io.github.stanis360.leviathan.LevConfig;
import io.github.stanis360.leviathan.ModContent;
import io.github.stanis360.leviathan.data.Bait;
import io.github.stanis360.leviathan.data.Creature;
import io.github.stanis360.leviathan.item.PearlItem;
import io.github.stanis360.leviathan.logic.LevMath;
import io.github.stanis360.leviathan.menu.NestMenu;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Brutnest: Zwei zahme Leviathane bekommen ein Jungtier. Die Eltern bleiben, das Ei will nur Futter und Zeit. */
public final class NestEntity extends MachineEntity {
    public static final int FIRST_SLOT = 0;
    public static final int SECOND_SLOT = 1;
    public static final int FOOD_SLOT = 2;
    public static final int FOOD_SLOTS = 2;
    public static final int CHILD_SLOT = 4;
    public static final int SLOTS = 5;

    /** Fortschritt des Eis, 0 bis 1. */
    private double progress;
    private double belly;
    private boolean hungry;

    public NestEntity(BlockPos pos, BlockState state) {
        super(ModContent.NEST_ENTITY.get(), pos, state, SLOTS);
    }

    @Override
    public boolean fits(int slot, ItemStack stack) {
        return switch (slot) {
            case FIRST_SLOT, SECOND_SLOT -> PearlItem.creature(stack) != null;
            case CHILD_SLOT -> false;
            default -> Bait.taste(stack) != null;
        };
    }

    @Override
    protected boolean acceptsFromPipe(int slot, ItemStack stack) {
        return slot >= FOOD_SLOT && slot < FOOD_SLOT + FOOD_SLOTS && fits(slot, stack);
    }

    @Override
    public int slotLimit(int slot) {
        return slot >= FOOD_SLOT && slot < FOOD_SLOT + FOOD_SLOTS ? 64 : 1;
    }

    @Override
    protected void slotChanged(int slot) {
        if (slot == FIRST_SLOT || slot == SECOND_SLOT) {
            if (parent(slot) == null) {
                progress = 0;
            }
            sync();
        }
    }

    @Nullable
    public Creature parent(int slot) {
        return PearlItem.creature(items.getStackInSlot(slot));
    }

    @Nullable
    public Creature child() {
        return PearlItem.creature(items.getStackInSlot(CHILD_SLOT));
    }

    @Override
    protected void tick(ServerLevel server, long time) {
        Creature a = parent(FIRST_SLOT);
        Creature b = parent(SECOND_SLOT);
        if (time % 10 != 0 || a == null || b == null || !items.getStackInSlot(CHILD_SLOT).isEmpty()) {
            return;
        }
        int zone = Math.max(a.species().zone, b.species().zone);
        double step = 10 * LevConfig.SPEED.get() / LevMath.breedTicks(zone);
        double meal = LevMath.breedFood(zone) * step * LevConfig.FOOD.get();
        for (int slot = FOOD_SLOT; slot < FOOD_SLOT + FOOD_SLOTS && belly < meal; slot++) {
            ItemStack food = items.getStackInSlot(slot);
            if (!food.isEmpty()) {
                int pieces = Math.min(food.getCount(), (int) Math.ceil((meal - belly) / Bait.value(food)));
                belly += pieces * Bait.value(food);
                items.extractItem(slot, pieces, false);
            }
        }
        hungry = belly < meal;
        if (hungry) {
            return;
        }
        belly -= meal;
        progress += step;
        server.sendParticles(ParticleTypes.HEART, worldPosition.getX() + 0.5, worldPosition.getY() + 1.6, worldPosition.getZ() + 0.5, 1, 0.5, 0.2, 0.5, 0);
        if (progress >= 1) {
            progress = 0;
            Creature child = Creature.child(a, b, server.random);
            items.setStackInSlot(CHILD_SLOT, PearlItem.of(child));
            sound(server, worldPosition, SoundEvents.TURTLE_EGG_HATCH, 1.5f, 0.6f);
            server.playSound(null, worldPosition, ModContent.SONG.get(), SoundSource.BLOCKS, 1, 1.8f);
            server.sendParticles(ParticleTypes.END_ROD, worldPosition.getX() + 0.5, worldPosition.getY() + 1.2, worldPosition.getZ() + 0.5, 40, 0.3, 0.4, 0.3, 0.1);
            award(server, "hatched");
            if (child.hybrid()) {
                award(server, "hybrid");
            }
            sync();
        }
        setChanged();
    }

    public double progress() {
        return progress;
    }

    public boolean hungry() {
        return hungry;
    }

    /** Für Tests und den Befehl. */
    public void hurry() {
        progress = 1;
    }

    @Override
    public long energyCapacity() {
        return 0;
    }

    @Override
    public long storeLimit() {
        return 64;
    }

    @Override
    public int signal() {
        return child() != null ? 15 : (int) (progress * 14);
    }

    @Override
    protected int look() {
        return Objects.hash((int) (progress * 50), hungry, child() != null);
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new NestMenu(id, inventory, this);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries) {
        super.write(tag, registries);
        tag.putDouble("progress", progress);
        tag.putDouble("belly", belly);
        tag.putBoolean("hungry", hungry);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries) {
        super.read(tag, registries);
        progress = tag.getDouble("progress");
        belly = tag.getDouble("belly");
        hungry = tag.getBoolean("hungry");
    }
}
