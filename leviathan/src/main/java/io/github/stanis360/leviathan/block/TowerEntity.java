package io.github.stanis360.leviathan.block;

import io.github.stanis360.leviathan.LevConfig;
import io.github.stanis360.leviathan.ModContent;
import io.github.stanis360.leviathan.logic.LevMath;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Harpunenturm: schießt wilden Leviathanen Erzbrocken vom Rücken und liefert sie an den Kran in der Nähe. */
public final class TowerEntity extends MachineEntity {
    public static final int RANGE = 16;
    /** Hin und zurück, damit Bild und Beute zusammenpassen. */
    public static final int SHOT_TICKS = 30;
    private static final int SHOT_EVENT = 1;

    public enum State { NO_CRANE, CROWDED, NO_POWER, HUNTING }

    private State state = State.NO_CRANE;
    @Nullable
    private BlockPos crane;
    private int reload;
    private int flying;

    /** Nur auf der Spielerseite. */
    private long shotTime = Long.MIN_VALUE / 2;
    private int shotTarget;

    public TowerEntity(BlockPos pos, BlockState state) {
        super(ModContent.TOWER_ENTITY.get(), pos, state, 0);
    }

    public int mark() {
        return getBlockState().getBlock() instanceof TowerBlock tower ? tower.mark : 1;
    }

    @Override
    public boolean fits(int slot, ItemStack stack) {
        return false;
    }

    @Override
    protected void tick(ServerLevel server, long time) {
        if (flying > 0 && --flying == 0) {
            CraneEntity home = crane(server);
            if (home != null) {
                home.spear(server, LevMath.towerOres(mark()));
            }
        }
        if (++reload < LevMath.towerTicks(mark()) / LevConfig.SPEED.get()) {
            return;
        }
        reload = 0;
        CraneEntity home = MachineIndex.nearest(server, worldPosition, RANGE, CraneEntity.class);
        crane = home == null ? null : home.getBlockPos();
        if (home == null) {
            state = State.NO_CRANE;
        } else if (!home.join(worldPosition, server.getGameTime())) {
            state = State.CROWDED;
        } else if (!pay(Math.round(LevMath.towerEnergy(mark()) * LevConfig.ENERGY.get()))) {
            state = State.NO_POWER;
        } else {
            state = State.HUNTING;
            flying = SHOT_TICKS;
            server.blockEvent(worldPosition, getBlockState().getBlock(), SHOT_EVENT, server.random.nextInt(64));
            sound(server, worldPosition, SoundEvents.CROSSBOW_SHOOT, 0.7f, 0.6f);
            setChanged();
        }
    }

    @Nullable
    private CraneEntity crane(ServerLevel server) {
        return crane != null && server.isLoaded(crane) && server.getBlockEntity(crane) instanceof CraneEntity home ? home : null;
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (id != SHOT_EVENT) {
            return super.triggerEvent(id, param);
        }
        if (level != null && level.isClientSide) {
            shotTime = level.getGameTime();
            shotTarget = param;
        }
        return true;
    }

    public long shotTime() {
        return shotTime;
    }

    public int shotTarget() {
        return shotTarget;
    }

    @Nullable
    public BlockPos cranePos() {
        return crane;
    }

    /** Kurze Auskunft statt eines Menüs. */
    public Component status() {
        return Component.translatable("message.leviathan.tower." + state.name().toLowerCase(java.util.Locale.ROOT), energy, energyCapacity());
    }

    public State hunting() {
        return state;
    }

    @Override
    public long energyCapacity() {
        return LevMath.towerEnergy(mark()) * 8L;
    }

    @Override
    public long storeLimit() {
        return 0;
    }

    @Override
    protected int look() {
        return Objects.hash(state, crane);
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return null;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries) {
        super.write(tag, registries);
        tag.putInt("state", state.ordinal());
        if (crane != null) {
            tag.putLong("crane", crane.asLong());
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries) {
        super.read(tag, registries);
        state = State.values()[Math.clamp(tag.getInt("state"), 0, State.values().length - 1)];
        crane = tag.contains("crane") ? BlockPos.of(tag.getLong("crane")) : null;
    }
}
