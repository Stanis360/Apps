package io.github.stanis360.sternweber.beast;

import io.github.stanis360.sternweber.logic.BeastRole;
import io.github.stanis360.sternweber.magic.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Ein Platz, den man einem Sternentier gezeigt hat.
 *
 * @param side angeklickte Seite, bei Öfen entscheidet sie zwischen Zutat, Brennstoff und Fertigem
 */
public record Place(GlobalPos at, Direction side, BeastRole role) {
    public BlockPos pos() {
        return at.pos();
    }

    /** Die Welt des Platzes, null solange er nicht geladen ist. */
    @Nullable
    ServerLevel level(MinecraftServer server) {
        ServerLevel level = server.getLevel(at.dimension());
        return level != null && level.isLoaded(pos()) ? level : null;
    }

    @Nullable
    IItemHandler items(MinecraftServer server) {
        ServerLevel level = level(server);
        return level == null ? null : Storage.at(level, pos(), side);
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, at).ifSuccess(value -> tag.put("at", value));
        tag.putByte("side", (byte) side.get3DDataValue());
        tag.putByte("role", (byte) role.ordinal());
        return tag;
    }

    @Nullable
    static Place load(CompoundTag tag) {
        return GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get("at")).result()
                .map(at -> new Place(at, Direction.from3DDataValue(tag.getByte("side")), BeastRole.byIndex(tag.getByte("role")))).orElse(null);
    }
}
