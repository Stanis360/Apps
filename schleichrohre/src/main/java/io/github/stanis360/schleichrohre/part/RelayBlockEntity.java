package io.github.stanis360.schleichrohre.part;

import io.github.stanis360.schleichrohre.Content;
import io.github.stanis360.schleichrohre.line.Lines;
import io.github.stanis360.schleichrohre.line.Node;
import io.github.stanis360.schleichrohre.pipe.Lane;
import io.github.stanis360.schleichrohre.pipe.PipeBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public final class RelayBlockEntity extends BlockEntity {
    @Nullable
    private GlobalPos partner;

    public RelayBlockEntity(BlockPos pos, BlockState state) {
        super(Content.RELAY_ENTITY.get(), pos, state);
    }

    private GlobalPos here() {
        return GlobalPos.of(level.dimension(), worldPosition);
    }

    @Nullable
    private RelayBlockEntity find(@Nullable GlobalPos at) {
        ServerLevel there = at == null || level == null || level.getServer() == null ? null : level.getServer().getLevel(at.dimension());
        return there != null && there.isLoaded(at.pos()) && there.getBlockEntity(at.pos()) instanceof RelayBlockEntity relay ? relay : null;
    }

    /** Das Gegenstück, wenn es geladen ist und noch zu diesem hier gehört. */
    @Nullable
    public RelayBlockEntity partner() {
        RelayBlockEntity other = find(partner);
        return other != null && here().equals(other.partner) ? other : null;
    }

    /** Rohre dieser Farbe rundherum. */
    public List<BlockPos> around(int lane) {
        List<BlockPos> out = new ArrayList<>();
        for (Direction d : Direction.values()) {
            BlockPos pos = worldPosition.relative(d);
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof PipeBlockEntity pipe && pipe.has(lane)) {
                out.add(pos);
            }
        }
        return out;
    }

    /** Verbindet mit dem Funkstück an {@code to}. Frühere Verbindungen der beiden enden. */
    public boolean link(GlobalPos to) {
        // Das erste darf inzwischen weit weg sein, darum wird sein Chunk kurz geladen.
        ServerLevel there = level.getServer().getLevel(to.dimension());
        if (there == null || !(there.getBlockEntity(to.pos()) instanceof RelayBlockEntity other) || other == this) {
            return false;
        }
        unlink();
        other.unlink();
        partner = to;
        other.partner = here();
        changed();
        other.changed();
        return true;
    }

    public void unlink() {
        RelayBlockEntity other = partner();
        partner = null;
        changed();
        if (other != null) {
            other.partner = null;
            other.changed();
        }
    }

    private void changed() {
        setChanged();
        if (level == null || level.isClientSide) {
            return;
        }
        if (level.getBlockState(worldPosition).is(Content.RELAY.get())) {
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(RelayBlock.LINKED, partner != null));
        }
        relink();
    }

    private void relink() {
        for (Lane lane : Lane.ALL) {
            Lines lines = Lines.of(level);
            lines.changed(new Node(level.dimension(), worldPosition, lane.ordinal()));
            for (BlockPos pos : around(lane.ordinal())) {
                lines.changed(new Node(level.dimension(), pos, lane.ordinal()));
            }
        }
    }

    public Component describe() {
        if (partner == null) {
            return Component.translatable("message.schleichrohre.relay.alone");
        }
        BlockPos p = partner.pos();
        return Component.translatable(partner() == null ? "message.schleichrohre.relay.asleep" : "message.schleichrohre.relay.to", p.getX(), p.getY(), p.getZ(),
                partner.dimension().location().getPath());
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (!level.isClientSide) {
            relink();
            PipeBlockEntity.around(level, worldPosition);
            RelayBlockEntity other = partner();
            if (other != null) {
                other.relink();
            }
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide) {
            for (Lane lane : Lane.ALL) {
                Lines.of(level).changed(new Node(level.dimension(), worldPosition, lane.ordinal()));
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (partner != null) {
            GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, partner).ifSuccess(t -> tag.put("partner", t));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        partner = GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get("partner")).result().orElse(null);
    }
}
