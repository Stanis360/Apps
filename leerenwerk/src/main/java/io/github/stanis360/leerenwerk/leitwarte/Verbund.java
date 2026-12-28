package io.github.stanis360.leerenwerk.leitwarte;

import io.github.stanis360.leerenwerk.leitwarte.Kacheln.Platz;
import io.github.stanis360.leerenwerk.leitwarte.Kacheln.Rechteck;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Setzt Bildschirme, die in einer Ebene nebeneinander hängen, zu großen zusammen. */
final class Verbund {
    private static final int HOECHSTENS = 400;

    private Verbund() {}

    /** Rechts, so wie man vor dem Bildschirm steht. */
    static Direction rechts(Direction vorne) {
        return vorne.getCounterClockWise();
    }

    private static BlockPos ort(BlockPos anfang, Direction rechts, Platz p) {
        return anfang.relative(rechts, p.x()).below(p.y());
    }

    private static boolean teil(Level level, BlockPos pos, Direction vorne) {
        if (!level.isLoaded(pos)) {
            return false;
        }
        BlockState s = level.getBlockState(pos);
        return s.getBlock() instanceof LeitwarteBlock && s.getValue(LeitwarteBlock.FACING) == vorne;
    }

    static void ohne(Level level, BlockPos weg, Direction vorne) {
        for (BlockPos p : new BlockPos[] {weg.above(), weg.below(), weg.relative(rechts(vorne)), weg.relative(rechts(vorne).getOpposite())}) {
            if (teil(level, p, vorne)) {
                bilden(level, p);
            }
        }
    }

    static void bilden(Level level, BlockPos anfang) {
        Direction vorne = level.getBlockState(anfang).getValue(LeitwarteBlock.FACING);
        Direction rechts = rechts(vorne);
        Set<Platz> alle = new HashSet<>();
        ArrayDeque<Platz> offen = new ArrayDeque<>();
        offen.add(new Platz(0, 0));
        alle.add(offen.peek());
        while (!offen.isEmpty() && alle.size() < HOECHSTENS) {
            Platz p = offen.poll();
            for (Platz n : new Platz[] {new Platz(p.x() + 1, p.y()), new Platz(p.x() - 1, p.y()), new Platz(p.x(), p.y() + 1), new Platz(p.x(), p.y() - 1)}) {
                if (!alle.contains(n) && teil(level, ort(anfang, rechts, n), vorne)) {
                    alle.add(n);
                    offen.add(n);
                }
            }
        }
        for (Rechteck r : Kacheln.teilen(alle)) {
            // Die Einstellung des bisher größten Teils gilt für den neuen Bildschirm.
            int signal = LeitwarteBE.SIGNAL_ALLES;
            int groesste = 0;
            for (int i = 0; i < r.flaeche(); i++) {
                if (level.getBlockEntity(ort(anfang, rechts, new Platz(r.x() + i % r.breite(), r.y() + i / r.breite()))) instanceof LeitwarteBE be && be.breite() * be.hoehe() > groesste) {
                    groesste = be.breite() * be.hoehe();
                    signal = be.signalart();
                }
            }
            for (int y = 0; y < r.hoehe(); y++) {
                for (int x = 0; x < r.breite(); x++) {
                    BlockPos pos = ort(anfang, rechts, new Platz(r.x() + x, r.y() + y));
                    BlockState s = level.getBlockState(pos);
                    BlockState neu = s.setValue(LeitwarteBlock.OBEN, y == 0).setValue(LeitwarteBlock.UNTEN, y == r.hoehe() - 1).setValue(LeitwarteBlock.LINKS, x == 0)
                            .setValue(LeitwarteBlock.RECHTS, x == r.breite() - 1);
                    if (neu != s) {
                        level.setBlock(pos, neu, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    }
                    if (level.getBlockEntity(pos) instanceof LeitwarteBE be) {
                        be.lage(r.breite(), r.hoehe(), x, y, signal);
                    }
                }
            }
        }
    }
}
