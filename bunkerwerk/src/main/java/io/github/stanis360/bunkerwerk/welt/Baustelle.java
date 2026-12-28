package io.github.stanis360.bunkerwerk.welt;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Setzt Blöcke ab einem Ursprung, wahlweise gedreht: {@code t} geht vom Gang weg in den Raum hinein, {@code h} nach oben, {@code l} den Gang entlang.
 * Blöcke stehen als Text da wie im Befehl setblock. Darin meint {@code <aus} die Richtung vom Gang weg, {@code <ein} zum Gang hin.
 */
final class Baustelle {
    private static final Map<String, BlockState> TEXTE = new HashMap<>();
    final ServerLevel level;
    final BlockPos u;
    final Direction aus;
    final RandomSource zufall;
    private final List<BlockPos> verbinden;

    Baustelle(ServerLevel level, BlockPos u, Direction aus) {
        this(level, u, aus, RandomSource.create(u.asLong() * 31 + 7), new ArrayList<>());
    }

    private Baustelle(ServerLevel level, BlockPos u, Direction aus, RandomSource zufall, List<BlockPos> verbinden) {
        this.level = level;
        this.u = u;
        this.aus = aus;
        this.zufall = zufall;
        this.verbinden = verbinden;
    }

    Baustelle ab(int x, int y, int z, Direction nach) {
        return new Baustelle(level, u.offset(x, y, z), nach, zufall, verbinden);
    }

    BlockPos ort(int t, int h, int l) {
        return u.offset(aus == Direction.WEST ? -t : t, h, l);
    }

    BlockState text(String s) {
        String voll = s.replace("<aus", aus.getName()).replace("<ein", aus.getOpposite().getName());
        return TEXTE.computeIfAbsent(voll, k -> {
            try {
                String id = k.indexOf(':') < 0 ? (BuiltInRegistries.BLOCK.containsKey(io.github.stanis360.bunkerwerk.Bunkerwerk.id(k.split("\\[")[0])) ? "bunkerwerk:" : "minecraft:") + k : k;
                return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), id, false).blockState();
            } catch (CommandSyntaxException e) {
                throw new IllegalArgumentException("Unbekannter Block im Bunker: " + k, e);
            }
        });
    }

    void setz(int t, int h, int l, BlockState s) {
        BlockPos p = ort(t, h, l);
        level.setBlock(p, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        if (s.getBlock() instanceof net.minecraft.world.level.block.CrossCollisionBlock || s.getBlock() instanceof net.minecraft.world.level.block.WallBlock) {
            verbinden.add(p);
        }
    }

    void setz(int t, int h, int l, String s) {
        setz(t, h, l, text(s));
    }

    /** Eins davon nach Zufall, vorne in der Liste häufiger. */
    void misch(int t, int h, int l, String... s) {
        setz(t, h, l, s[Math.min((int) (Math.abs(zufall.nextGaussian()) * s.length / 2.2), s.length - 1)]);
    }

    void kasten(int t0, int h0, int l0, int t1, int h1, int l1, String... s) {
        for (int t = t0; t <= t1; t++) {
            for (int h = h0; h <= h1; h++) {
                for (int l = l0; l <= l1; l++) {
                    if (s.length == 1) {
                        setz(t, h, l, s[0]);
                    } else {
                        misch(t, h, l, s);
                    }
                }
            }
        }
    }

    boolean frei(int t, int h, int l) {
        return level.getBlockState(ort(t, h, l)).isAir();
    }

    /** Ein Haufen Schutt, in der Mitte am höchsten. Nur in freie Blöcke. */
    void haufen(int t, int h, int l, double r, double hoch, String... s) {
        for (int a = (int) -r; a <= r; a++) {
            for (int b = (int) -r; b <= r; b++) {
                double d = Math.sqrt(a * a + b * b) / r;
                int n = (int) Math.round(hoch * (1 - d) + zufall.nextDouble() * 0.9 - 0.3);
                for (int i = 0; i < n; i++) {
                    if (d <= 1 && frei(t + a, h + i, l + b)) {
                        misch(t + a, h + i, l + b, s);
                    }
                }
            }
        }
    }

    void fuellen(int t, int h, int l, ItemStack... dinge) {
        if (level.getBlockEntity(ort(t, h, l)) instanceof Container c) {
            int platz = 0;
            for (ItemStack s : dinge) {
                while (!s.isEmpty() && platz < c.getContainerSize()) {
                    c.setItem(platz++, s.split(s.getMaxStackSize()));
                }
            }
        }
    }

    /** Gitter und Mauern sehen erst am Ende, woran sie grenzen. */
    void fertig() {
        for (BlockPos p : verbinden) {
            BlockState s = level.getBlockState(p);
            level.setBlock(p, Block.updateFromNeighbourShapes(s, level, p), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        verbinden.clear();
    }

    static final String LUFT = "air";

    static BlockState luft() {
        return Blocks.AIR.defaultBlockState();
    }
}
