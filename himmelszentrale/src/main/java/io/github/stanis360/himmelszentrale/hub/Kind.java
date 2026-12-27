package io.github.stanis360.himmelszentrale.hub;

import java.util.List;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Eine Sorte Anlage, die die Zentrale versteht.
 *
 * @param id Kennung der Blockinstanz, zum Beispiel {@code miniplanet:anchor}
 * @param swarm So weit gehören gleiche Anlagen zu einer einzigen Kachel zusammen, etwa die Gläser im Schleimlabor. 0 heißt nie.
 * @param title Textschlüssel für den Namen, leer heißt wie der Block
 */
public record Kind<T extends BlockEntity>(String id, Group group, Class<T> type, int swarm, String title, Reader<T> reader) {
    @FunctionalInterface
    public interface Reader<T extends BlockEntity> {
        /** @param helpers kleine Anlagen in der Nähe, die zu dieser gehören, etwa Bohrlaser am Planeten, und der Rest vom Schwarm */
        Report read(T machine, List<BlockEntity> helpers);
    }

    /** Kleine Anlagen, die nicht einzeln auftauchen, sondern bei der nächsten großen mitgezählt werden. */
    public record Helper(String id, String owner, int range) {}

    Report read(BlockEntity machine, List<BlockEntity> helpers) {
        return reader.read(type.cast(machine), helpers);
    }
}
