package io.github.stanis360.himmelszentrale.hub;

import java.util.List;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Eine Sorte Anlage, die die Zentrale versteht.
 *
 * @param id Kennung der Blockinstanz, zum Beispiel {@code miniplanet:anchor}
 */
public record Kind<T extends BlockEntity>(String id, Group group, Class<T> type, Reader<T> reader) {
    @FunctionalInterface
    public interface Reader<T extends BlockEntity> {
        /** @param helpers kleine Anlagen in der Nähe, die zu dieser gehören, etwa Bohrlaser am Planeten */
        Report read(T machine, List<BlockEntity> helpers);
    }

    /** Kleine Anlagen, die nicht einzeln auftauchen, sondern bei der nächsten großen mitgezählt werden. */
    public record Helper(String id, String owner, int range) {}

    Report read(BlockEntity machine, List<BlockEntity> helpers) {
        return reader.read(type.cast(machine), helpers);
    }
}
