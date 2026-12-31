package io.github.stanis360.stahlhimmel.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.stahlhimmel.Kind;
import io.github.stanis360.stahlhimmel.ModContent;
import io.github.stanis360.stahlhimmel.block.Machine;
import io.github.stanis360.stahlhimmel.block.Plant;
import io.github.stanis360.stahlhimmel.block.Status;
import io.github.stanis360.stahlhimmel.block.WorldMachine;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Zeichnet, was sich an den Maschinen bewegt, und die großen Geräte über ihren Sockeln. Alle Formen kommen aus shapes.json.
 * Eigene Zeichenprogramme gibt es nicht, damit Shaderpakete funktionieren.
 */
final class MachineRenderer implements BlockEntityRenderer<Machine> {
    /** Über dem flachen Fuß des Sockels. */
    private static final float FOOT = 5 / 16f;
    private PoseStack pose;
    private MultiBufferSource buffers;
    private int light;
    private int overlay;
    private float time;

    @Override
    public void render(Machine machine, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Kind kind = machine.kind;
        Shapes3D.Shape shape = Shapes3D.INSTANCE.of(kind);
        if (shape == null || machine.getLevel() == null) {
            return;
        }
        this.pose = pose;
        this.buffers = buffers;
        this.overlay = overlay;
        boolean small = kind.form == Kind.Form.SMALL;
        // Große Geräte stehen im Freien über dem Sockel, dort ist es heller als im Sockel selbst.
        this.light = small ? light : LevelRenderer.getLightColor(machine.getLevel(), machine.getBlockPos().above(kind.isPlant() ? 1 : 2));
        boolean running = machine.status() == Status.RUNNING || machine.status() == Status.CHARGING;
        long seed = Math.floorMod(machine.getBlockPos().hashCode(), 97);
        time = running ? (machine.getLevel().getGameTime() + seed) % 720_000 + partial : seed;
        pose.pushPose();
        pose.translate(0.5f, 0, 0.5f);
        float width = kind.width(machine.tier());
        if (machine instanceof Plant plant) {
            int size = plant.built();
            frame(plant, size);
            width = size == 0 ? 2.6f : Plant.size(size) - 2.3f;
        }
        pose.mulPose(Axis.YP.rotationDegrees(180 - machine.facing().toYRot()));
        if (small) {
            pose.translate(-0.5f, 0, -0.5f);
        } else {
            pose.translate(0, kind.isPlant() ? FOOT : kind.form == Kind.Form.GIANT ? 0.02f : 1, 0);
            pose.scale(width, width, width);
        }
        for (Shapes3D.Part part : shape.parts()) {
            part(machine, part, running);
        }
        goods(machine, shape, running);
        pose.popPose();
    }

    private void part(Machine machine, Shapes3D.Part part, boolean running) {
        float bright = 1;
        pose.pushPose();
        switch (part.mode()) {
            case "spin" -> turn(part, time * part.speed());
            case "star" -> {
                if (!(machine instanceof WorldMachine world) || !world.isOpen()) {
                    pose.popPose();
                    return;
                }
                turn(part, time * part.speed());
            }
            case "swing" -> {
                float way = part.amount() * (0.5f - 0.5f * Mth.cos(time * part.speed() + part.phase()));
                pose.translate(part.axis().x * way, part.axis().y * way, part.axis().z * way);
            }
            case "drill" -> {
                pose.translate(0, part.amount() * (0.5f - 0.5f * Mth.cos(time * 0.05f)) - part.amount() / 2, 0);
                turn(part, time * part.speed());
            }
            case "lit" -> {
                if (!running) {
                    pose.popPose();
                    return;
                }
                bright = 0.85f + 0.15f * Mth.sin(time * 0.35f);
            }
            case "flash" -> {
                if (!running || Mth.frac(Mth.sin(Mth.floor(time / 2) * 12.9898f) * 43758.547f) < 0.45f) {
                    pose.popPose();
                    return;
                }
            }
            case "slot" -> {
                if (machine.items().getStackInSlot(part.slot()).isEmpty()) {
                    pose.popPose();
                    return;
                }
            }
            default -> {}
        }
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutout(TextureAtlas.LOCATION_BLOCKS));
        PoseStack.Pose at = pose.last();
        for (Shapes3D.Group group : part.groups()) {
            quads(out, at, group, bright);
        }
        pose.popPose();
    }

    private void turn(Shapes3D.Part part, float degrees) {
        pose.translate(part.pivot().x, part.pivot().y, part.pivot().z);
        if (part.tilt() != 0) {
            pose.mulPose(Axis.XP.rotationDegrees(part.tilt()));
        }
        pose.mulPose(Axis.of(part.axis()).rotationDegrees(degrees % 360));
        pose.translate(-part.pivot().x, -part.pivot().y, -part.pivot().z);
    }

    private void quads(VertexConsumer out, PoseStack.Pose at, Shapes3D.Group group, float bright) {
        TextureAtlasSprite sprite = group.sprite();
        int packed = group.glows ? LightTexture.FULL_BRIGHT : light;
        int color = group.glows && bright < 1 ? dim(group.color, bright) : group.color;
        for (Shapes3D.Quad quad : group.quads) {
            float[] v = quad.at();
            // Leuchtendes zeigt immer nach oben, sonst dunkelt Minecraft die Seiten ab.
            float nx = group.glows ? 0 : quad.nx();
            float ny = group.glows ? 1 : quad.ny();
            float nz = group.glows ? 0 : quad.nz();
            vertex(out, at, v, 0, sprite.getU0(), sprite.getV1(), color, packed, nx, ny, nz);
            vertex(out, at, v, 3, sprite.getU1(), sprite.getV1(), color, packed, nx, ny, nz);
            vertex(out, at, v, 6, sprite.getU1(), sprite.getV0(), color, packed, nx, ny, nz);
            vertex(out, at, v, 9, sprite.getU0(), sprite.getV0(), color, packed, nx, ny, nz);
        }
    }

    private void vertex(VertexConsumer out, PoseStack.Pose at, float[] v, int i, float u, float w, int color, int packed, float nx, float ny, float nz) {
        out.addVertex(at, v[i], v[i + 1], v[i + 2]).setColor(color).setUv(u, w).setOverlay(overlay).setLight(packed).setNormal(at, nx, ny, nz);
    }

    private static int dim(int color, float by) {
        return 0xFF000000 | (int) ((color >> 16 & 255) * by) << 16 | (int) ((color >> 8 & 255) * by) << 8 | (int) ((color & 255) * by);
    }

    // --- Was gerade verarbeitet wird ---

    private void goods(Machine machine, Shapes3D.Shape shape, boolean running) {
        ItemStack in = first(machine, machine.kind == Kind.DRILL ? 1 : 0, machine.kind.inputs);
        ItemStack out = first(machine, machine.kind.inputs, machine.items().getSlots());
        if (shape.belt() != null) {
            belt(machine, shape.belt());
            return;
        }
        if (shape.in() != null && !in.isEmpty()) {
            item(in, shape.in(), running);
        }
        if (shape.out() != null && !out.isEmpty()) {
            item(out, shape.out(), false);
        }
    }

    /** Auf dem Band laufen links die Zutaten hinein und rechts die fertigen Sachen heraus. */
    private void belt(Machine machine, float[] belt) {
        List<ItemStack> in = filled(machine, 0, machine.kind.inputs);
        List<ItemStack> out = filled(machine, machine.kind.inputs, machine.items().getSlots());
        int n = 6;
        for (int i = 0; i < n; i++) {
            float way = (time / 120 + (float) i / n) % 1;
            List<ItemStack> side = way < 0.5f ? in : out;
            if (!side.isEmpty()) {
                item(side.get(i % side.size()), new float[] {belt[0] - way * belt[0] * 2, belt[1], 0, belt[2]}, false);
            }
        }
    }

    private static List<ItemStack> filled(Machine machine, int from, int to) {
        return java.util.stream.IntStream.range(from, to).mapToObj(machine.items()::getStackInSlot).filter(s -> !s.isEmpty()).toList();
    }

    private static ItemStack first(Machine machine, int from, int to) {
        for (int i = from; i < to; i++) {
            if (!machine.items().getStackInSlot(i).isEmpty()) {
                return machine.items().getStackInSlot(i);
            }
        }
        return ItemStack.EMPTY;
    }

    private void item(ItemStack stack, float[] at, boolean moving) {
        pose.pushPose();
        pose.translate(at[0], at[1] + (moving ? Mth.sin(time * 0.3f) * at[3] * 0.15f : 0), at[2]);
        float size = at[3] * 2;
        pose.scale(size, size, size);
        if (moving) {
            pose.mulPose(Axis.YP.rotationDegrees(time * 6 % 360));
        }
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, null, 0);
        pose.popPose();
    }

    // --- Rahmen der Anlagen ---

    /** Solange kein Rahmen steht, schweben die fehlenden Blöcke blass an ihrem Platz. */
    private void frame(Plant plant, int size) {
        if (size == 0) {
            float pulse = 0.32f + 0.06f * Mth.sin(plant.getLevel().getGameTime() % 1000 * 0.15f);
            for (BlockPos pos : plant.missing()) {
                BlockPos d = pos.subtract(plant.getBlockPos());
                BlockState there = plant.getLevel().getBlockState(pos);
                // Steht etwas Falsches im Weg, leuchtet es rot.
                boolean wrong = !there.canBeReplaced();
                float scale = wrong ? 1.04f : pulse;
                block(wrong ? Blocks.RED_STAINED_GLASS : ModContent.FRAME_LAMP.get(), d.getX(), d.getY() + 0.5f, d.getZ(), scale, scale, scale);
            }
            return;
        }
        float half = size + 1;
        float top = Plant.height(size) + 1.3f;
        for (int side = 0; side < 4; side++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(side * 90));
            for (float x = 1 - half; x < half; x++) {
                block(Math.abs(x) < 0.1f ? ModContent.FRAME_BRASS.get() : ModContent.FRAME_DARK.get(), x, top - 0.6f, half, 1, 0.5f, 0.5f);
            }
            block(ModContent.FRAME_BRASS.get(), half, top, half, 1.25f, 0.5f, 1.25f);
            pose.popPose();
        }
    }

    private void block(Block block, float x, float y, float z, float sx, float sy, float sz) {
        pose.pushPose();
        pose.translate(x - sx / 2, y - sy / 2, z - sz / 2);
        pose.scale(sx, sy, sz);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(block.defaultBlockState(), pose, buffers, light, OverlayTexture.NO_OVERLAY,
                net.neoforged.neoforge.client.model.data.ModelData.EMPTY, null);
        pose.popPose();
    }

    // --- Sichtbarkeit ---

    @Override
    public boolean shouldRenderOffScreen(Machine machine) {
        return machine.kind.form != Kind.Form.SMALL;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    @Override
    public AABB getRenderBoundingBox(Machine machine) {
        if (machine.kind.form == Kind.Form.SMALL) {
            return new AABB(machine.getBlockPos()).inflate(0.3);
        }
        float width = machine.kind.isPlant() ? 9 : machine.kind.width(machine.tier());
        return new AABB(machine.getBlockPos()).inflate(width / 2, 0, width / 2).expandTowards(0, width * 1.6 + 2, 0);
    }
}
