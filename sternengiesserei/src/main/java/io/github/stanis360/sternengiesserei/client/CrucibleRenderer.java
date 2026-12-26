package io.github.stanis360.sternengiesserei.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.sternengiesserei.Content;
import io.github.stanis360.sternengiesserei.Sternengiesserei;
import io.github.stanis360.sternengiesserei.block.CrucibleBlockEntity;
import io.github.stanis360.sternengiesserei.block.Room;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import org.joml.Vector3f;

/** Das Metall im Tiegel, was darin schwimmt, fallende Sterne und vor dem Fertigbauen der Bauplan. */
final class CrucibleRenderer implements BlockEntityRenderer<CrucibleBlockEntity> {
    private static final float INSET = 0.004f;
    private static final int PLAN_RANGE = 24;

    /** Geglättete Füllstände, damit nichts springt. */
    private static final class View {
        final Map<Fluid, Float> amounts = new HashMap<>();
        float lastTime;
    }

    @Override
    public void render(CrucibleBlockEntity crucible, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Room room = crucible.room();
        if (crucible.getLevel() == null) {
            return;
        }
        if (room == null) {
            plan(crucible, pose, buffers);
            return;
        }
        BlockPos origin = crucible.getBlockPos();
        float time = crucible.getLevel().getGameTime() % 100000 + partialTick;
        pose.pushPose();
        pose.translate(room.min().getX() - origin.getX(), room.min().getY() - origin.getY(), room.min().getZ() - origin.getZ());
        float surface = metal(crucible, room, time, pose, buffers);
        floating(crucible, room, surface, time, pose, buffers);
        star(crucible, room, surface, partialTick, pose, buffers);
        pose.popPose();
    }

    private static float metal(CrucibleBlockEntity crucible, Room room, float time, PoseStack pose, MultiBufferSource buffers) {
        View view = crucible.view instanceof View known ? known : new View();
        crucible.view = view;
        float passed = Mth.clamp(time - view.lastTime, 0, 5);
        view.lastTime = time;
        float ease = 1 - (float) Math.pow(0.75, passed);
        view.amounts.keySet().removeIf(fluid -> crucible.amount(fluid) == 0);
        float height = (room.height() - 0.1f) / Math.max(1, crucible.capacity());
        float y = 0;
        int color = 0;
        float x1 = room.width() - INSET;
        float z1 = room.depth() - INSET;
        for (FluidStack metal : crucible.metals()) {
            float shown = view.amounts.getOrDefault(metal.getFluid(), 0f);
            shown += (metal.getAmount() - shown) * ease;
            view.amounts.put(metal.getFluid(), shown);
            color = Paint.color(metal.getFluid());
            float top = y + Math.max(0.03f, shown * height);
            Paint.sides(pose.last(), buffers, color, INSET, y + INSET, INSET, x1, top, z1, false);
            y = top;
        }
        if (color != 0) {
            Paint.surface(pose.last(), buffers, color, INSET, INSET, x1, z1, y);
        }
        return y;
    }

    /** Bis zu neun Stücke treiben auf dem Metall, das vorderste geht gerade unter. */
    private static void floating(CrucibleBlockEntity crucible, Room room, float surface, float time, PoseStack pose, MultiBufferSource buffers) {
        var items = Minecraft.getInstance().getItemRenderer();
        boolean first = true;
        int light = LevelRenderer.getLightColor(crucible.getLevel(), room.max().above());
        light = LightTexture.pack(Math.max(10, LightTexture.block(light)), LightTexture.sky(light));
        for (int i = 0; i < CrucibleBlockEntity.INPUTS; i++) {
            ItemStack stack = crucible.items().getStackInSlot(i);
            if (stack.isEmpty()) {
                continue;
            }
            float sink = first && crucible.working() && crucible.speed() < 8 ? (float) crucible.progress() * 0.35f : 0;
            first = false;
            float x = ((i * 0.38f + 0.21f) % 1) * (room.width() - 0.5f) + 0.25f;
            float z = ((i * 0.62f + 0.35f) % 1) * (room.depth() - 0.5f) + 0.25f;
            pose.pushPose();
            pose.translate(x + Mth.sin(time * 0.02f + i * 2) * 0.06f, surface + 0.08f - sink + Mth.sin(time * 0.07f + i) * 0.025f, z + Mth.cos(time * 0.023f + i) * 0.06f);
            pose.mulPose(Axis.YP.rotationDegrees(i * 67 + time * 0.4f));
            pose.mulPose(Axis.XP.rotationDegrees(80 + Mth.sin(time * 0.05f + i) * 8));
            pose.scale(0.42f, 0.42f, 0.42f);
            items.renderStatic(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, crucible.getLevel(), i);
            pose.popPose();
        }
    }

    private static void star(CrucibleBlockEntity crucible, Room room, float surface, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        if (crucible.clientStar < 0) {
            return;
        }
        float t = (crucible.getLevel().getGameTime() - crucible.clientStarTime + partialTick) / CrucibleBlockEntity.STAR_FLIGHT;
        if (t > 1.25f || t < 0) {
            crucible.clientStar = -1;
            return;
        }
        int column = Math.min(crucible.clientStar, room.columns() - 1);
        Vector3f end = new Vector3f(column % room.width() + 0.5f, surface, column / room.width() + 0.5f);
        Vector3f start = new Vector3f(end).add(16 * Mth.sin(crucible.clientStarTime * 1.7f), 44, 16 * Mth.cos(crucible.clientStarTime * 1.7f));
        BlockPos min = room.min();
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vector3f camera = new Vector3f((float) (eye.x - min.getX()), (float) (eye.y - min.getY()), (float) (eye.z - min.getZ()));
        Vector3f head = new Vector3f(start).lerp(end, Math.min(1, t));
        Vector3f tail = new Vector3f(start).lerp(end, Math.max(0, t - 0.3f));
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        ribbon(pose.last(), out, head, tail, camera, 0.42f, 0x60A9D8FF, 0);
        ribbon(pose.last(), out, head, tail, camera, 0.14f, 0xE0FFFFFF, 0x10A9E8FF);
        if (t < 1) {
            // Der Kopf als vierzackiger Stern, immer zur Kamera gedreht.
            Vector3f look = new Vector3f(camera).sub(head).normalize();
            Vector3f right = new Vector3f(look).cross(0, 1, 0).normalize();
            Vector3f up = new Vector3f(right).cross(look).normalize();
            spike(pose.last(), out, head, right, up, 0.9f);
            spike(pose.last(), out, head, up, right, 1.2f);
        }
    }

    private static void ribbon(PoseStack.Pose pose, VertexConsumer out, Vector3f a, Vector3f b, Vector3f camera, float width, int from, int to) {
        Vector3f side = new Vector3f(b).sub(a).cross(new Vector3f(camera).sub(a));
        if (side.lengthSquared() < 1e-6) {
            return;
        }
        side.normalize(width / 2);
        for (int flip = 1; flip >= -1; flip -= 2) {
            out.addVertex(pose, a.x + side.x * flip, a.y + side.y * flip, a.z + side.z * flip).setColor(from);
            out.addVertex(pose, a.x - side.x * flip, a.y - side.y * flip, a.z - side.z * flip).setColor(from);
            out.addVertex(pose, b.x, b.y, b.z).setColor(to);
            out.addVertex(pose, b.x, b.y, b.z).setColor(to);
        }
    }

    private static void spike(PoseStack.Pose pose, VertexConsumer out, Vector3f at, Vector3f along, Vector3f across, float length) {
        float w = 0.1f;
        float[][] p = {{length, 0}, {0, w}, {-length, 0}, {0, -w}};
        for (int i = 0; i < 8; i++) {
            float[] q = p[i < 4 ? i : 7 - i];
            out.addVertex(pose, at.x + along.x * q[0] + across.x * q[1], at.y + along.y * q[0] + across.y * q[1], at.z + along.z * q[0] + across.z * q[1])
                    .setColor(q[0] == 0 ? 0xF0FFFFFF : 0x30A9E8FF);
        }
    }

    /** Zeigt durchsichtig, wo noch Schmelzziegel fehlen, solange jemand welche in der Hand hält. */
    private static void plan(CrucibleBlockEntity crucible, PoseStack pose, MultiBufferSource buffers) {
        var player = Minecraft.getInstance().player;
        if (player == null || !player.blockPosition().closerThan(crucible.getBlockPos(), PLAN_RANGE)) {
            return;
        }
        boolean building = false;
        for (InteractionHand hand : InteractionHand.values()) {
            building |= player.getItemInHand(hand).getItem() instanceof BlockItem item
                    && (item.getBlock().defaultBlockState().is(Content.WALLS) || item.getBlock() == Content.CRUCIBLE.get());
        }
        if (!building) {
            return;
        }
        var sprite = Paint.sprite(Sternengiesserei.id("block/star_bricks"));
        VertexConsumer out = buffers.getBuffer(Paint.GLOW);
        float pulse = 0.4f + 0.12f * Mth.sin((crucible.getLevel().getGameTime() % 100000) * 0.12f);
        for (BlockPos pos : crucible.missing()) {
            pose.pushPose();
            BlockPos at = pos.subtract(crucible.getBlockPos());
            pose.translate(at.getX(), at.getY(), at.getZ());
            Paint.box(pose.last(), out, sprite, Paint.fade(0xFFCFE4FF, pulse), Paint.BRIGHT, 1.5f, 1.5f, 1.5f, 14.5f, 14.5f, 14.5f);
            pose.popPose();
        }
    }

    @Override
    public AABB getRenderBoundingBox(CrucibleBlockEntity crucible) {
        Room room = crucible.room();
        AABB box = room == null ? new AABB(crucible.getBlockPos()).inflate(6) : room.box().inflate(1);
        return crucible.clientStar >= 0 ? box.inflate(16, 0, 16).expandTowards(0, 46, 0) : box;
    }

    @Override
    public boolean shouldRenderOffScreen(CrucibleBlockEntity crucible) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
