package io.github.stanis360.lebendeswerkzeug.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.stanis360.lebendeswerkzeug.tool.Growth;
import io.github.stanis360.lebendeswerkzeug.tool.Life;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.Tags;

/** Erzblick: Erze in der Nähe leuchten eine Weile durch alles hindurch, jedes in seiner Farbe. */
final class OreSight extends RenderStateShard {
    private static final int DURATION = 300;
    private static final int LIMIT = 4000;
    private static final RenderType THROUGH_WALLS = RenderType.create("lebendeswerkzeug_ore_sight", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 65536, false, true,
            RenderType.CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setDepthTestState(NO_DEPTH_TEST).setCullState(CULL)
                    .setWriteMaskState(COLOR_WRITE).createCompositeState(false));

    private record Ore(BlockPos pos, Block block, int color) {}

    private static final Map<Block, Integer> COLORS = new HashMap<>();
    private static List<Ore> ores = List.of();
    private static ClientLevel where;
    private static int left;

    private OreSight() {
        super("", () -> {}, () -> {});
    }

    static void show(Life life) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }
        int radius = 10 + 3 * life.stage();
        List<Ore> found = new ArrayList<>();
        // Von innen nach außen, damit bei sehr viel Erz das nächste zuerst zählt.
        for (BlockPos pos : BlockPos.withinManhattan(minecraft.player.blockPosition(), radius, radius, radius)) {
            BlockState state = minecraft.level.getBlockState(pos);
            if (!state.isAir() && state.is(Tags.Blocks.ORES)) {
                found.add(new Ore(pos.immutable(), state.getBlock(), color(state)));
                if (found.size() >= LIMIT) {
                    break;
                }
            }
        }
        ores = found;
        where = minecraft.level;
        left = DURATION;
        minecraft.player.playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 1.4f);
        Growth.say(minecraft.player, Component.translatable("message.lebendeswerkzeug.ores", found.size()).withStyle(ChatFormatting.AQUA));
    }

    static void tick() {
        if (left > 0 && --left % 10 == 0) {
            ClientLevel level = Minecraft.getInstance().level;
            if (level != where) {
                left = 0;
                ores = List.of();
            } else {
                ores = ores.stream().filter(ore -> level.getBlockState(ore.pos).is(ore.block)).toList();
            }
        }
        if (left <= 0 && where != null) {
            where = null;
            ores = List.of();
        }
    }

    /** Die auffälligste Farbe der Textur: Das graue Gestein drumherum zählt nicht. */
    private static int color(BlockState state) {
        return COLORS.computeIfAbsent(state.getBlock(), block -> {
            var sprite = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getParticleIcon(state);
            int size = Math.min(sprite.contents().width(), sprite.contents().height());
            double weight = 0.001;
            double r = 0;
            double g = 0;
            double b = 0;
            for (int x = 0; x < size; x++) {
                for (int y = 0; y < size; y++) {
                    int pixel = sprite.getPixelRGBA(0, x, y);
                    int pr = pixel & 255;
                    int pg = pixel >> 8 & 255;
                    int pb = pixel >> 16 & 255;
                    double w = Math.pow(Math.max(pr, Math.max(pg, pb)) - Math.min(pr, Math.min(pg, pb)), 2);
                    weight += w;
                    r += pr * w;
                    g += pg * w;
                    b += pb * w;
                }
            }
            double max = Math.max(1, Math.max(r, Math.max(g, b)) / weight);
            double lift = weight < 5000 ? 1 : 245 / max;
            return weight < 5000 ? 0xE8E8F0 : (int) Math.min(255, r / weight * lift) << 16 | (int) Math.min(255, g / weight * lift) << 8 | (int) Math.min(255, b / weight * lift);
        });
    }

    static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || ores.isEmpty() || Minecraft.getInstance().level != where) {
            return;
        }
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer out = buffers.getBuffer(THROUGH_WALLS);
        PoseStack pose = new PoseStack();
        pose.mulPose(event.getModelViewMatrix());
        var camera = event.getCamera().getPosition();
        pose.translate(-camera.x, -camera.y, -camera.z);
        float fade = Math.min(1, left / 40f) * Math.min(1, (DURATION - left + 1) / 8f);
        float pulse = 0.85f + 0.15f * (float) Math.sin(left * 0.15);
        var stack = RenderSystem.getModelViewStack();
        stack.pushMatrix();
        stack.identity();
        RenderSystem.applyModelViewMatrix();
        for (Ore ore : ores) {
            int alpha = (int) (110 * fade * pulse);
            cube(pose.last(), out, ore.pos, 0.27f, ore.color | alpha << 24);
            cube(pose.last(), out, ore.pos, 0.4f, ore.color | (int) (170 * fade) << 24);
        }
        // NO_DEPTH_TEST schaltet die Tiefenprüfung nicht ab, und Sodium lässt sie an.
        RenderSystem.disableDepthTest();
        buffers.endBatch(THROUGH_WALLS);
        RenderSystem.enableDepthTest();
        stack.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    private static void cube(PoseStack.Pose pose, VertexConsumer out, BlockPos pos, float inset, int color) {
        float[] a = {pos.getX() + inset, pos.getY() + inset, pos.getZ() + inset};
        float[] b = {pos.getX() + 1 - inset, pos.getY() + 1 - inset, pos.getZ() + 1 - inset};
        float[][] faces = {
                {a[0], a[1], b[2], b[0], a[1], b[2], b[0], b[1], b[2], a[0], b[1], b[2]}, {b[0], a[1], a[2], a[0], a[1], a[2], a[0], b[1], a[2], b[0], b[1], a[2]},
                {b[0], a[1], b[2], b[0], a[1], a[2], b[0], b[1], a[2], b[0], b[1], b[2]}, {a[0], a[1], a[2], a[0], a[1], b[2], a[0], b[1], b[2], a[0], b[1], a[2]},
                {a[0], b[1], b[2], b[0], b[1], b[2], b[0], b[1], a[2], a[0], b[1], a[2]}, {a[0], a[1], a[2], b[0], a[1], a[2], b[0], a[1], b[2], a[0], a[1], b[2]}};
        for (float[] f : faces) {
            for (int i = 0; i < 12; i += 3) {
                out.addVertex(pose, f[i], f[i + 1], f[i + 2]).setColor(color);
            }
        }
    }
}
