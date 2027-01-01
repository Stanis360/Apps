package io.github.stanis360.atomwerk.hall;

import io.github.stanis360.atomwerk.machine.Output;
import io.github.stanis360.atomwerk.machine.Ticks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Leitstand und Anzeigewand. Die Wand frischt sich auf, solange jemand in der Nähe ist, das Menü des Leitstands nur, wenn es offen ist. */
public final class Station extends BlockEntity implements Board, Ticks {
    public static final int WALL_ROWS = 9;
    private static final int MENU_ROWS = 400;
    /** Die Knöpfe je Maschine. */
    public static final int TOGGLE = 0;
    public static final int LESS = 1;
    public static final int MORE = 2;
    public static final int ALL_ON = -1;
    public static final int ALL_OFF = -2;
    private CompoundTag sent = new CompoundTag();
    public Overview overview = Overview.EMPTY;
    private int age;

    public Station(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void tick() {
        if (age++ % 20 == 0 && getBlockState().getBlock() instanceof WallBlock
                && level.hasNearbyAlivePlayer(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), 48)) {
            CompoundTag now = Overview.of(level.getServer(), WALL_ROWS).save(level.registryAccess());
            if (!now.equals(sent)) {
                sent = now;
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
            }
        }
    }

    @Override
    public CompoundTag look(HolderLookup.Provider registries) {
        return Overview.of(level.getServer(), MENU_ROWS).save(registries);
    }

    @Override
    public void press(ServerPlayer player, int button) {
        if (button < 0) {
            Overview.of(player.server, Integer.MAX_VALUE).rows().forEach(row -> {
                Remote each = Overview.find(player.server, row.id());
                if (each != null) {
                    each.off(button == ALL_OFF);
                }
            });
            return;
        }
        Remote machine = Overview.find(player.server, button / 4);
        if (machine == null) {
            return;
        }
        if (button % 4 == TOGGLE) {
            machine.off(!machine.off());
        } else if (machine instanceof Output output) {
            output.press(button % 4 == LESS ? 0 : 1);
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("gui.atomwerk.control");
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("rows")) {
            overview = Overview.load(tag, registries);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return sent.copy();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
