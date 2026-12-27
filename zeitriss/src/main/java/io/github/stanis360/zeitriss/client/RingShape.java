package io.github.stanis360.zeitriss.client;

import io.github.stanis360.zeitriss.ModContent;
import io.github.stanis360.zeitriss.logic.RiftMath;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Der gezeichnete Rahmen je Stufe, aus kleinen Blöcken. Von losen Brocken bis zum doppelten Zahnkranz. */
final class RingShape {
    record Piece(BlockState state, float x, float y, float z, float size, boolean glows) {}

    private static final RingShape[] SHAPES = new RingShape[RiftMath.MAX_TIER + 1];
    private static final double[] SIZE = {0, 0.25, 0.5, 0.5, 0.5, 1};

    final List<Piece> pieces = new ArrayList<>();
    /** Dreht sich langsam um den Rahmen. Nur bei der höchsten Stufe. */
    final List<Piece> gear = new ArrayList<>();
    /** Abstand der zwölf Stundenlichter von der Mitte. */
    final float hours;
    final float front;

    static RingShape of(int tier) {
        int index = Math.clamp(tier, 1, RiftMath.MAX_TIER);
        if (SHAPES[index] == null) {
            SHAPES[index] = new RingShape(index);
        }
        return SHAPES[index];
    }

    private RingShape(int tier) {
        double size = SIZE[tier];
        double inner = RiftMath.radius(tier) * 1.01;
        double thick = tier == 1 ? size * 1.5 : size * 2.05;
        Random random = new Random(tier * 77L);
        int reach = (int) Math.ceil((inner + thick) / size) + 1;
        int layers = tier <= 1 ? 1 : 2;
        for (int i = -reach; i < reach; i++) {
            for (int j = -reach; j < reach; j++) {
                double x = (i + 0.5) * size;
                double y = (j + 0.5) * size;
                double q = Math.hypot(x, y);
                if (q < inner || q >= inner + thick) {
                    continue;
                }
                double angle = Math.toDegrees(Math.atan2(y, x)) + 360;
                double hour = Math.abs((angle + 15) % 30 - 15);
                boolean lip = q < inner + size;
                Block kind = kind(tier, hour, lip, angle, random);
                if (kind == null) {
                    continue;
                }
                boolean glows = kind == ModContent.RIFT_CRYSTAL.get();
                for (int layer = 0; layer < layers; layer++) {
                    double z = (layer - (layers - 1) / 2.0) * size;
                    // Kristalle sitzen etwas tiefer, Messing steht vor.
                    double push = glows ? 0.8 : kind == ModContent.RIFT_BRASS.get() ? 1.12 : 1;
                    pieces.add(new Piece(kind.defaultBlockState(), (float) x, (float) y, (float) (z * push), (float) (size * (kind == ModContent.RIFT_BRASS.get() ? 1.06 : 1)), glows));
                }
            }
        }
        if (tier == 5) {
            for (int k = 0; k < 8; k++) {
                double a = Math.toRadians(k * 45 + 22.5);
                for (int side = -1; side <= 1; side += 2) {
                    pieces.add(new Piece(ModContent.RIFT_CRYSTAL.get().defaultBlockState(), (float) (Math.cos(a) * (inner + 1)), (float) (Math.sin(a) * (inner + 1)), side * 1.25f, 0.6f, true));
                }
            }
            double radius = inner + 3.1;
            int count = 88;
            for (int k = 0; k < count; k++) {
                double a = Math.PI * 2 * k / count;
                Block kind = k % 11 == 0 ? ModContent.RIFT_CRYSTAL.get() : k % 11 == 1 || k % 11 == 10 ? ModContent.RIFT_BRASS.get() : ModContent.RIFT_BRICKS.get();
                gear.add(new Piece(kind.defaultBlockState(), (float) (Math.cos(a) * radius), (float) (Math.sin(a) * radius), 0, 0.5f, k % 11 == 0));
                if (k % 4 < 2) {
                    gear.add(new Piece(ModContent.RIFT_BRASS.get().defaultBlockState(), (float) (Math.cos(a) * (radius + 0.5)), (float) (Math.sin(a) * (radius + 0.5)), 0, 0.5f, false));
                }
            }
        }
        hours = (float) (inner + thick * 0.62);
        front = (float) (size * layers / 2 + size * 0.22);
    }

    @org.jetbrains.annotations.Nullable
    private static Block kind(int tier, double hour, boolean lip, double angle, Random random) {
        return switch (tier) {
            case 1 -> Math.sin(Math.toRadians(angle * 3 + 40)) + random.nextDouble() * 0.7 < -0.15 ? null
                    : random.nextInt(3) == 0 ? Blocks.MOSSY_COBBLESTONE : random.nextInt(4) == 0 ? Blocks.STONE : Blocks.COBBLESTONE;
            case 2 -> hour < 7 && Math.abs((angle + 45) % 90 - 45) < 10 ? ModContent.RIFT_BRASS.get() : random.nextInt(12) == 0 ? null
                    : random.nextInt(4) == 0 ? Blocks.MOSSY_STONE_BRICKS : random.nextInt(5) == 0 ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS;
            case 3 -> hour < 5 ? ModContent.RIFT_BRASS.get() : ModContent.RIFT_BRICKS.get();
            case 4 -> hour < 4.5 ? ModContent.RIFT_BRASS.get() : lip ? ModContent.RIFT_CRYSTAL.get() : ModContent.RIFT_BRICKS.get();
            default -> hour < 5.5 ? ModContent.RIFT_BRASS.get() : lip ? ModContent.RIFT_CRYSTAL.get() : ModContent.RIFT_BRICKS.get();
        };
    }
}
