package io.github.stanis360.atomwerk.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.atomwerk.Element;
import io.github.stanis360.atomwerk.hall.Cell;
import io.github.stanis360.atomwerk.hall.Overview;
import io.github.stanis360.atomwerk.hall.Station;
import io.github.stanis360.atomwerk.hall.WallBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;

/** Die Anzeigewand: links der Ring als Balken, rechts die Maschinen. */
final class DisplayRenderer implements BlockEntityRenderer<Station> {
    private static final int SOFT = 0x9FB4C0;
    private static final int TEXT = 0xEAF3F6;

    @Override
    public void render(Station station, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Overview o = station.overview;
        pose.pushPose();
        Draw.face(pose, station.getBlockState().getValue(WallBlock.FACING));
        // Ab hier zählt x von links und y von unten, in Blöcken.
        pose.translate(-3.5, -0.5, 0.5);
        VertexConsumer out = buffers.getBuffer(Draw.WHITE);
        rect(out, pose, 0.08F, 0.08F, 6.92F, 3.92F, 0.01F, 0x26BEB4);
        rect(out, pose, 0.11F, 0.11F, 6.89F, 3.89F, 0.014F, 0x0E161D);
        rect(out, pose, 0.11F, 3.3F, 6.89F, 3.89F, 0.018F, 0x18262F);
        int sum = 0;
        int most = 1;
        for (int n : o.atoms()) {
            sum += n;
            most = Math.max(most, n);
        }
        for (Element e : Element.ALL) {
            float x = 0.28F + e.ordinal() * 0.141F;
            rect(out, pose, x, 0.62F, x + 0.115F, 2.7F, 0.018F, 0x1B2832);
            float high = 2.08F * o.atoms()[e.ordinal()] / most;
            if (high > 0) {
                rect(out, pose, x, 0.62F, x + 0.115F, 0.62F + Math.max(0.02F, high), 0.03F, e == Element.C ? 0x8C98A2 : e.color);
            }
        }
        rect(out, pose, 0.28F, 0.28F, 3.22F, 0.36F, 0.018F, 0x1B2832);
        if (o.capacity() > 0) {
            rect(out, pose, 0.28F, 0.28F, 0.28F + 2.94F * Math.min(1, sum / (float) o.capacity()), 0.36F, 0.03F, 0x26BEB4);
        }
        for (int i = 0; i < o.rows().size() && i < Station.WALL_ROWS; i++) {
            float y = 2.72F - i * 0.29F;
            rect(out, pose, 3.5F, y, 3.56F, y + 0.22F, 0.03F, o.rows().get(i).status().color);
        }
        line(pose, buffers, Component.translatable("gui.atomwerk.control"), 0.28F, 3.5F, 2.6F, 0.24F, TEXT, false);
        Component state = o.total() == 0 ? Component.translatable("gui.atomwerk.control.empty") : o.standing() == 0 ? Component.translatable("gui.atomwerk.control.fine", o.total())
                : Component.translatable("gui.atomwerk.control.stands", o.standing(), o.total());
        line(pose, buffers, state, 6.72F, 3.5F, 3.6F, 0.2F, o.standing() == 0 ? 0x4FD69A : 0xFFB05A, true);
        line(pose, buffers, Component.translatable("gui.atomwerk.ring").append(" " + Look.number(sum) + " / " + Look.number(o.capacity())), 0.28F, 2.92F, 2.9F, 0.17F, SOFT, false);
        for (Element e : Element.ALL) {
            line(pose, buffers, Component.literal(e.symbol), 0.2875F + e.ordinal() * 0.141F, 0.47F, 0.105F, 0.1F, SOFT, false);
        }
        line(pose, buffers, Component.translatable("gui.atomwerk.control.use", Look.number(o.use())), 3.5F, 3.0F, 1.6F, 0.15F, SOFT, false);
        line(pose, buffers, Component.translatable("gui.atomwerk.control.table", o.lit(), Cell.ALL.length), 6.72F, 3.0F, 1.5F, 0.15F, SOFT, true);
        for (int i = 0; i < o.rows().size() && i < Station.WALL_ROWS; i++) {
            Overview.Row row = o.rows().get(i);
            float y = 2.77F - i * 0.29F;
            line(pose, buffers, BoardScreen.name(row), 3.64F, y, 1.66F, 0.16F, TEXT, false);
            line(pose, buffers, row.status().text(), 6.72F, y, 1.34F, 0.16F, row.status().color, true);
        }
        pose.popPose();
    }

    private static void rect(VertexConsumer out, PoseStack pose, float x0, float y0, float x1, float y1, float z, int color) {
        Draw.box(out, pose.last(), x0, y0, 0, x1, y1, z, color, LightTexture.FULL_BRIGHT);
    }

    /** Text mit der Unterkante bei y. Ist er zu breit, wird er kleiner. */
    private static void line(PoseStack pose, MultiBufferSource buffers, Component text, float x, float y, float width, float size, int color, boolean right) {
        Font font = Minecraft.getInstance().font;
        float s = Math.min(size / 8, width / Math.max(1, font.width(text)));
        pose.pushPose();
        pose.translate(x - (right ? font.width(text) * s : 0), y + size, 0.036);
        pose.scale(s, -s, s);
        font.drawInBatch(text, 0, 0, 0xFF000000 | color, false, pose.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(Station station) {
        return new AABB(station.getBlockPos()).inflate(4);
    }

    @Override
    public boolean shouldRenderOffScreen(Station station) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 64;
    }
}
