package io.github.stanis360.vulkanzucht.block;

import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

/** Wo der Vulkan steht: auf einer Seite neben der Insel oder genau darunter. */
public enum Site {
    NORTH(Direction.NORTH), EAST(Direction.EAST), SOUTH(Direction.SOUTH), WEST(Direction.WEST), BELOW(null);

    /** Null heißt unter der Insel. */
    @Nullable
    public final Direction side;

    Site(@Nullable Direction side) {
        this.side = side;
    }

    public static Site of(Direction direction) {
        for (Site site : values()) {
            if (site.side == direction) {
                return site;
            }
        }
        return NORTH;
    }

    public Site next() {
        return values()[(ordinal() + 1) % values().length];
    }

    public static Site byIndex(int index) {
        return values()[Math.clamp(index, 0, values().length - 1)];
    }
}
