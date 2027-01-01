package io.github.stanis360.atomwerk.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.atomwerk.hall.Cell;
import io.github.stanis360.atomwerk.hall.TableEntity;
import io.github.stanis360.atomwerk.hall.WallBlock;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.util.FastColor;
import net.minecraft.world.phys.AABB;

/** Zeichnet die Felder auf die ganze Wand. */
final class TableRenderer implements BlockEntityRenderer<TableEntity> {
    private static final float FRONT = 0.5F;

    @Override
    public void render(TableEntity table, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float time = table.getLevel().getGameTime() % 72_000 + partial;
        pose.pushPose();
        Draw.face(pose, table.getBlockState().getValue(WallBlock.FACING));
        VertexConsumer out = buffers.getBuffer(Draw.WHITE);
        for (int y = 0; y < Cell.ROWS; y++) {
            for (int x = 0; x < Cell.COLUMNS; x++) {
                if (!Cell.frame(x, y)) {
                    continue;
                }
                float cx = x - Cell.COLUMNS / 2;
                Cell cell = Cell.at(x, y);
                boolean lit = cell != null && (table.lit() & cell.bit()) != 0;
                int color = Cell.color(x, y);
                if (!lit) {
                    plate(out, pose, cx, y, 0.46F, 0.004F, 0x3A4A58);
                    plate(out, pose, cx, y, 0.42F, 0.008F, 0x141D26);
                    continue;
                }
                float flash = (float) Math.clamp(1 - (table.getLevel().getGameTime() + partial - table.since[cell.ordinal()]) / 30, 0, 1);
                float wave = 0.06F + 0.06F * (float) Math.sin(time * 0.05 + x * 0.5 - y * 0.4);
                int body = FastColor.ARGB32.lerp(Math.max(flash, wave), color, 0xFFFFFF);
                plate(out, pose, cx, y, 0.47F, 0.06F, FastColor.ARGB32.lerp(0.72F, color, 0xFFFFFF));
                plate(out, pose, cx, y, 0.42F, 0.075F, body);
            }
        }
        for (Cell cell : Cell.ALL) {
            boolean lit = (table.lit() & cell.bit()) != 0;
            pose.pushPose();
            pose.translate(cell.x - Cell.COLUMNS / 2, cell.y, 0);
            float z = FRONT + (lit ? 0.08F : 0.012F);
            Draw.text(pose, buffers, cell.symbol, -0.03F, z, 0.42F, lit ? 0xFFFFFF : 0x6B7F8E);
            pose.translate(-0.24F, 0, 0);
            Draw.text(pose, buffers, Integer.toString(cell.number), 0.3F, z, 0.16F, lit ? 0xF2F7FA : 0x50616E);
            pose.popPose();
        }
        pose.popPose();
    }

    private static void plate(VertexConsumer out, PoseStack pose, float x, float y, float r, float high, int color) {
        Draw.box(out, pose.last(), x - r, y - r, FRONT - 0.01F, x + r, y + r, FRONT + high, color, LightTexture.FULL_BRIGHT);
    }

    @Override
    public AABB getRenderBoundingBox(TableEntity table) {
        WallBlock block = (WallBlock) table.getBlockState().getBlock();
        var front = table.getBlockState().getValue(WallBlock.FACING);
        return AABB.encapsulatingFullBlocks(block.cell(table.getBlockPos(), front, 0, 0), block.cell(table.getBlockPos(), front, block.width() - 1, block.height() - 1)).inflate(0.2);
    }

    @Override
    public boolean shouldRenderOffScreen(TableEntity table) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
