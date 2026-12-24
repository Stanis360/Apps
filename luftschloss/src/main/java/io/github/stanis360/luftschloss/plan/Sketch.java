package io.github.stanis360.luftschloss.plan;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import io.netty.buffer.ByteBuf;
import java.nio.ByteBuffer;
import java.util.Arrays;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Gezeichneter Grundriss. Unveränderlich, jedes Feld ist ein Block. */
public final class Sketch {
    public static final int SIZE = 48;
    public static final int MAX_FLOORS = 8;
    public static final byte GARDEN = 20;
    public static final byte POND = 21;
    public static final byte PATH = 22;
    /** Zusätzlich gesetzt, wenn an dieser Wand eine Tür sein soll. */
    public static final int DOOR = 0x40;
    public static final Sketch EMPTY = new Sketch(new byte[0]);

    public static final Codec<Sketch> CODEC = Codec.BYTE_BUFFER.comapFlatMap(buffer -> {
        byte[] cells = new byte[buffer.remaining()];
        buffer.get(cells);
        return valid(cells) ? DataResult.success(new Sketch(cells)) : DataResult.error(() -> "Ungültige Zeichnung");
    }, sketch -> ByteBuffer.wrap(sketch.cells.clone()));
    public static final StreamCodec<ByteBuf, Sketch> STREAM_CODEC = ByteBufCodecs.byteArray(SIZE * SIZE).map(
            cells -> valid(cells) ? new Sketch(cells) : EMPTY, sketch -> sketch.cells);

    private final byte[] cells;
    private final int hash;

    private Sketch(byte[] cells) {
        this.cells = cells;
        this.hash = Arrays.hashCode(cells);
    }

    public static Sketch of(byte[] cells) {
        for (byte cell : cells) {
            if (cell != 0) {
                return new Sketch(cells.clone());
            }
        }
        return EMPTY;
    }

    private static boolean valid(byte[] cells) {
        if (cells.length != 0 && cells.length != SIZE * SIZE) {
            return false;
        }
        for (byte cell : cells) {
            int type = cell & ~DOOR;
            if (type < 0 || type > MAX_FLOORS && (type < GARDEN || type > PATH)) {
                return false;
            }
        }
        return true;
    }

    public boolean isEmpty() {
        return cells.length == 0;
    }

    public byte get(int x, int z) {
        return isEmpty() ? 0 : cells[z * SIZE + x];
    }

    public byte[] copy() {
        return isEmpty() ? new byte[SIZE * SIZE] : cells.clone();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Sketch sketch && hash == sketch.hash && Arrays.equals(cells, sketch.cells);
    }

    @Override
    public int hashCode() {
        return hash;
    }
}
