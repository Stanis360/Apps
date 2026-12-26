package io.github.stanis360.lagerkrake.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.lagerkrake.KrakenContent;
import io.github.stanis360.lagerkrake.Lagerkrake;
import io.github.stanis360.lagerkrake.block.KrakenBlockEntity;
import io.github.stanis360.lagerkrake.logic.KrakenMath;
import io.github.stanis360.lagerkrake.store.Chests;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Zeichnet die Krake, ihre Arme und was sie gerade trägt. Alle Punkte sind relativ zur Ecke des Fasses. */
final class KrakenRenderer implements BlockEntityRenderer<KrakenBlockEntity> {
    private static final RenderType SKIN = RenderType.entityCutoutNoCull(Lagerkrake.id("textures/entity/kraken.png"));
    private static final int TRAVEL = 16;
    private static final int ITEM_RANGE = 28;
    private static final int BODY_RANGE = 80;

    private static final class View {
        float yaw;
        float lastTime;
        final Map<Integer, Float> grown = new HashMap<>();
        final Map<BlockPos, Integer> light = new HashMap<>();
        long lightTime;
        List<BlockPos> outlined = List.of();
        long outlinedTime;
    }

    @Override
    public void render(KrakenBlockEntity kraken, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = kraken.getLevel();
        if (level == null) {
            return;
        }
        View view = kraken.view instanceof View known ? known : new View();
        kraken.view = view;
        long ticks = level.getGameTime();
        // Jede Krake bewegt sich ein wenig anders.
        float time = ticks % 100_000 + partialTick + Math.floorMod(kraken.getBlockPos().asLong() * 37, 200);
        float passed = Mth.clamp(time - view.lastTime, 0, 5);
        view.lastTime = time;
        if (ticks / 10 != view.lightTime) {
            view.lightTime = ticks / 10;
            view.light.clear();
        }
        BlockPos origin = kraken.getBlockPos();
        BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
        Tentacle.Light lights = (x, y, z) -> {
            cell.set(origin.getX() + Mth.floor(x), origin.getY() + Mth.floor(y + 0.1f), origin.getZ() + Mth.floor(z));
            Integer known = view.light.get(cell);
            if (known == null) {
                known = LevelRenderer.getLightColor(level, cell);
                // In einem vollen Block ist es stockdunkel, dann gilt das Licht darüber.
                if (known == 0 || level.getBlockState(cell).isSolidRender(level, cell)) {
                    known = Math.max(known, LevelRenderer.getLightColor(level, cell.above()));
                }
                view.light.put(cell.immutable(), known);
            }
            return known;
        };
        int stage = kraken.stage();
        float scale = 0.72f + 0.14f * stage;
        int color = 0xFF000000 | kraken.color();
        boolean crafting = kraken.table() != null && !kraken.shownResult().isEmpty();
        kraken.loads.removeIf(load -> ticks - load.start() > TRAVEL);

        List<BlockPos> targets = kraken.arms();
        view.grown.keySet().removeIf(arm -> arm >= targets.size());
        Tentacle[] arms = new Tentacle[targets.size()];
        VertexConsumer out = buffers.getBuffer(SKIN);
        for (int i = 0; i < arms.length; i++) {
            float grown = Math.min(1, view.grown.getOrDefault(i, 0f) + passed / 14);
            view.grown.put(i, grown);
            arms[i] = toChest(level, origin, targets.get(i), scale, time, i, grown);
            float bulge = -1;
            for (KrakenBlockEntity.Load load : kraken.loads) {
                if (load.arm() == i) {
                    bulge = along(load, ticks + partialTick);
                }
            }
            arms[i].draw(pose.last(), out, color, lights, 3.4f * scale, 1.5f, bulge);
        }
        int busy = arms.length + (crafting ? 2 : 0);
        idle(pose, out, color, lights, origin, targets, scale, time, Math.max(crafting ? 0 : 2, 8 - busy));
        Tentacle[] hands = null;
        if (crafting) {
            hands = hands(kraken, scale, time);
            for (Tentacle hand : hands) {
                hand.draw(pose.last(), out, color, lights, 3.0f * scale, 1.4f, -1);
            }
        }
        head(kraken, view, pose, out, color, lights.at(0.5f, 1.2f, 0.5f), scale, time, passed, partialTick, stage);

        double distance = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(Vec3.atCenterOf(origin));
        if (distance < ITEM_RANGE) {
            for (KrakenBlockEntity.Load load : kraken.loads) {
                if (load.arm() < arms.length) {
                    float t = along(load, ticks + partialTick);
                    Vector3f p = arms[load.arm()].at(t);
                    item(kraken, load.stack(), p.x, p.y + 0.2f, p.z, 0.42f, time * 4, lights.at(p.x, p.y + 0.3f, p.z), pose, buffers);
                }
            }
            if (crafting) {
                workbench(kraken, pose, buffers, lights, time);
            }
        }
        outline(kraken, view, level, ticks, pose, buffers);
    }

    /** Wo auf dem Arm die Ladung gerade ist: 0 am Fass, 1 an der Kiste. */
    private static float along(KrakenBlockEntity.Load load, float now) {
        float t = Mth.clamp((now - load.start()) / TRAVEL, 0, 1);
        t = t * t * (3 - 2 * t);
        return load.toChest() ? t : 1 - t;
    }

    private static Tentacle toChest(Level level, BlockPos origin, BlockPos target, float scale, float time, int index, float grown) {
        float dx = target.getX() - origin.getX();
        float dy = target.getY() - origin.getY();
        float dz = target.getZ() - origin.getZ();
        float flat = Mth.sqrt(dx * dx + dz * dz);
        float fx = flat < 0.1f ? 1 : dx / flat;
        float fz = flat < 0.1f ? 0 : dz / flat;
        Vector3f start = new Vector3f(0.5f + fx * 0.27f, 0.86f, 0.5f + fz * 0.27f);
        Vector3f end;
        Vector3f before;
        boolean open = !level.getBlockState(target.above()).isSolidRender(level, target.above());
        float lift = 0.35f + flat * 0.1f;
        if (open) {
            end = new Vector3f(dx + 0.5f - fx * 0.2f, dy + 0.9f, dz + 0.5f - fz * 0.2f);
            before = new Vector3f(end).add(-fx * 0.25f, 0.5f + lift, -fz * 0.25f);
        } else {
            // Steht etwas darauf, greift sie von vorn hinein.
            boolean alongX = Math.abs(dx) > Math.abs(dz);
            Direction face = alongX ? (dx > 0 ? Direction.WEST : Direction.EAST) : (dz > 0 ? Direction.NORTH : Direction.SOUTH);
            end = new Vector3f(dx + 0.5f + face.getStepX() * 0.47f, dy + 0.55f, dz + 0.5f + face.getStepZ() * 0.47f);
            before = new Vector3f(end).add(face.getStepX() * 0.8f, 0.25f + lift * 0.4f, face.getStepZ() * 0.8f);
        }
        Vector3f after = new Vector3f(start).add(fx * 0.35f, 0.75f * scale + lift + Math.max(0, dy * 0.5f), fz * 0.35f);
        if (grown < 1) {
            float g = grown * grown * (3 - 2 * grown);
            Vector3f curled = new Vector3f(start).add(fx * 0.3f, 0.2f, fz * 0.3f);
            end = curled.lerp(end, g);
            before = new Vector3f(after).lerp(before, g);
        }
        return new Tentacle(start, after, before, end).swaying(0.05f + Math.min(0.1f, flat * 0.012f), time * 0.05f + index * 1.7f);
    }

    /** Freie Arme hängen über den Rand und zucken ab und zu. */
    private static void idle(PoseStack pose, VertexConsumer out, int color, Tentacle.Light lights, BlockPos origin, List<BlockPos> targets, float scale, float time, int count) {
        for (int i = 0; i < Math.min(8, count); i++) {
            // Erst die vier Seiten, dann die Ecken.
            float angle = (i % 4) * Mth.HALF_PI + (i >= 4 ? Mth.HALF_PI / 2 : 0) + 0.3f;
            float c = Mth.cos(angle);
            float s = Mth.sin(angle);
            float curl = Mth.sin(time * 0.045f + i * 2.1f);
            float reach = 0.62f + 0.03f * curl;
            Vector3f start = new Vector3f(0.5f + c * 0.26f, 0.84f, 0.5f + s * 0.26f);
            Vector3f over = new Vector3f(0.5f + c * 0.5f, 1.16f, 0.5f + s * 0.5f);
            Vector3f down = new Vector3f(0.5f + c * reach, 0.62f, 0.5f + s * reach);
            Vector3f tip = new Vector3f(0.5f + c * (reach + 0.13f) - s * 0.1f * curl, 0.42f + 0.07f * curl, 0.5f + s * (reach + 0.13f) + c * 0.1f * curl);
            new Tentacle(start, over, down, tip).swaying(0.02f, time * 0.07f + i).draw(pose.last(), out, color, lights, 3.1f * scale, 1.3f, -1);
        }
    }

    private static Tentacle[] hands(KrakenBlockEntity kraken, float scale, float time) {
        BlockPos to = kraken.table().subtract(kraken.getBlockPos());
        float flat = Math.max(0.1f, Mth.sqrt(to.getX() * to.getX() + to.getZ() * to.getZ()));
        float fx = to.getX() / flat;
        float fz = to.getZ() / flat;
        Tentacle[] hands = new Tentacle[2];
        for (int i = 0; i < 2; i++) {
            float sign = i == 0 ? 1 : -1;
            float turn = time * 0.38f + i * Mth.PI;
            float x = 0.22f * sign + 0.09f * Mth.cos(turn);
            float z = 0.1f * Mth.sin(turn);
            Vector3f start = new Vector3f(0.5f + fx * 0.22f - fz * 0.16f * sign, 0.86f, 0.5f + fz * 0.22f + fx * 0.16f * sign);
            Vector3f end = new Vector3f(to.getX() + 0.5f - fz * x + fx * z, to.getY() + 1.1f + 0.07f * Math.max(0, Mth.sin(turn * 2)), to.getZ() + 0.5f + fx * x + fz * z);
            hands[i] = new Tentacle(start, new Vector3f(start).add(fx * 0.2f - fz * 0.25f * sign, 0.7f * scale, fz * 0.2f + fx * 0.25f * sign),
                    new Vector3f(end).add(-fz * 0.2f * sign, 0.6f, fx * 0.2f * sign), end);
        }
        return hands;
    }

    private static void workbench(KrakenBlockEntity kraken, PoseStack pose, MultiBufferSource buffers, Tentacle.Light lights, float time) {
        BlockPos to = kraken.table().subtract(kraken.getBlockPos());
        int light = lights.at(to.getX() + 0.5f, to.getY() + 1.1f, to.getZ() + 0.5f);
        ItemStack[] pattern = kraken.shownPattern();
        var items = Minecraft.getInstance().getItemRenderer();
        for (int i = 0; i < 9; i++) {
            if (!pattern[i].isEmpty()) {
                pose.pushPose();
                pose.translate(to.getX() + 0.5f + (i % 3 - 1) * 0.19f, to.getY() + 1.02f, to.getZ() + 0.5f + (i / 3 - 1) * 0.19f);
                pose.mulPose(Axis.XP.rotationDegrees(90));
                pose.scale(0.17f, 0.17f, 0.17f);
                items.renderStatic(pattern[i], ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, kraken.getLevel(), 0);
                pose.popPose();
            }
        }
        item(kraken, kraken.shownResult(), to.getX() + 0.5f, to.getY() + 1.42f + 0.03f * Mth.sin(time * 0.12f), to.getZ() + 0.5f, 0.42f, time * 3, light, pose, buffers);
    }

    private static void item(KrakenBlockEntity kraken, ItemStack stack, float x, float y, float z, float size, float angle, int light, PoseStack pose, MultiBufferSource buffers) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(Axis.YP.rotationDegrees(angle));
        pose.scale(size, size, size);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, kraken.getLevel(), 0);
        pose.popPose();
    }

    private static void head(KrakenBlockEntity kraken, View view, PoseStack pose, VertexConsumer out, int color, int light, float scale, float time, float passed,
            float partialTick, int stage) {
        BlockPos origin = kraken.getBlockPos();
        Player player = kraken.getLevel().getNearestPlayer(origin.getX() + 0.5, origin.getY() + 0.5, origin.getZ() + 0.5, 12, false);
        float want = Mth.sin(time * 0.012f) * 40;
        float tilt = 0;
        if (player != null) {
            Vec3 eye = player.getEyePosition(partialTick).subtract(origin.getX() + 0.5, origin.getY() + 1.4, origin.getZ() + 0.5);
            want = (float) Math.toDegrees(Math.atan2(eye.x, eye.z));
            tilt = Mth.clamp((float) Math.toDegrees(Math.atan2(eye.y, Math.hypot(eye.x, eye.z))), -25, 35);
        }
        view.yaw = Mth.rotLerp(Math.min(1, passed * 0.12f), view.yaw, want);
        float breath = Mth.sin(time * 0.06f);
        pose.pushPose();
        pose.translate(0.5f, 0.84f + 0.012f * breath, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(view.yaw));
        pose.scale(scale * (1 + 0.015f * breath), scale * (1 - 0.02f * breath), scale * (1 + 0.015f * breath));
        PoseStack.Pose p = pose.last();
        int dark = Boxes.shade(color, 0.82f);
        int bright = Boxes.mix(color, 0xFFFFFF, 0.14f);
        // Kopf unten schmal, dann breit, nach hinten geneigt und oben rund
        Boxes.box(p, out, Boxes.SKIN, dark, light, -4, -2, -3.5f, 4, 2, 3.5f);
        Boxes.box(p, out, Boxes.SKIN, color, light, -5, 1.5f, -4.5f, 5, 5.5f, 4);
        Boxes.box(p, out, Boxes.SKIN, color, light, -4.5f, 5.5f, -5.5f, 4.5f, 9.5f, 3);
        Boxes.box(p, out, Boxes.SKIN, bright, light, -3.5f, 9.5f, -5, 3.5f, 11.2f, 2);
        Boxes.box(p, out, Boxes.SKIN, bright, light, -2, 11.2f, -4, 2, 12, 0.8f);
        // Flecken
        Boxes.box(p, out, Boxes.PLAIN, bright, light, -4.7f, 7, -3, -4.4f, 8.6f, -1);
        Boxes.box(p, out, Boxes.PLAIN, bright, light, 4.4f, 6.3f, -4, 4.7f, 8, -2.2f);
        Boxes.box(p, out, Boxes.PLAIN, bright, light, 4.4f, 8.3f, -1.4f, 4.7f, 9.2f, -0.4f);
        // Augen mit querem Schlitz. Ab und zu blinzelt sie.
        boolean blink = time % 97 < 4 || time % 233 < 4;
        float look = Mth.clamp(tilt / 35, -0.7f, 1) * 0.5f;
        for (int side = -1; side <= 1; side += 2) {
            float x = side * 3.1f;
            Boxes.box(p, out, Boxes.SKIN, Boxes.shade(color, 0.92f), light, x - 1.9f, 2.6f, 3, x + 1.9f, 6.4f, 4.5f);
            if (blink) {
                Boxes.box(p, out, Boxes.PLAIN, dark, light, x - 1.5f, 4.2f, 4.5f, x + 1.5f, 4.7f, 4.8f);
            } else {
                Boxes.box(p, out, Boxes.PLAIN, 0xFFFFF6DC, light, x - 1.5f, 3, 4.5f, x + 1.5f, 6, 4.9f);
                Boxes.box(p, out, Boxes.PLAIN, 0xFF1B1420, light, x - 1.1f, 3.8f + look, 4.9f, x + 1.1f, 5.1f + look, 5.05f);
                Boxes.box(p, out, Boxes.PLAIN, 0xFFFFFFFF, light, x + 0.3f, 4.6f + look, 5.05f, x + 0.9f, 5.2f + look, 5.12f);
            }
            Boxes.box(p, out, Boxes.PLAIN, Boxes.mix(color, 0xFF8FA0, 0.6f), light, x - 0.9f + side * 0.7f, 1.8f, 4, x + 0.9f + side * 0.7f, 2.6f, 4.15f);
        }
        if (stage >= 3 && stage < KrakenMath.MAX_STAGE) {
            // Ein rotes Tuch für die Große
            Boxes.box(p, out, Boxes.PLAIN, 0xFFC23A3A, light, -4.8f, 8, -5.8f, 4.8f, 9.8f, 3.3f);
            Boxes.box(p, out, Boxes.PLAIN, 0xFFF2E6D0, light, -4.9f, 8.7f, -5.9f, 4.9f, 9.1f, 3.4f);
            Boxes.box(p, out, Boxes.PLAIN, 0xFFC23A3A, light, 4.6f, 6.6f, -5.6f, 5.4f, 8.6f, -4);
        } else if (stage == KrakenMath.MAX_STAGE) {
            // Die Ausgewachsene ist Kapitän
            Boxes.box(p, out, Boxes.PLAIN, 0xFF22304F, light, -4.9f, 9, -5.9f, 4.9f, 10.6f, 3.4f);
            Boxes.box(p, out, Boxes.PLAIN, 0xFFE9B949, light, -5, 9, -6, 5, 9.5f, 3.5f);
            Boxes.box(p, out, Boxes.PLAIN, 0xFF161E33, light, -4.2f, 8.8f, 3.2f, 4.2f, 9.2f, 5.4f);
            Boxes.box(p, out, Boxes.PLAIN, 0xFFF4EFE2, light, -5.6f, 10.6f, -6.4f, 5.6f, 12.8f, 3.6f);
            Boxes.box(p, out, Boxes.PLAIN, 0xFFE9B949, light, -0.9f, 9.7f, 3.4f, 0.9f, 11.6f, 3.9f);
        }
        pose.popPose();
    }

    /** Mit dem Zeigestock in der Hand sieht man, welche Kisten dazugehören. */
    private static void outline(KrakenBlockEntity kraken, View view, Level level, long ticks, PoseStack pose, MultiBufferSource buffers) {
        Player player = Minecraft.getInstance().player;
        if (player == null || !player.getMainHandItem().is(KrakenContent.POINTER) && !player.getOffhandItem().is(KrakenContent.POINTER)) {
            return;
        }
        if (ticks - view.outlinedTime > 10) {
            view.outlinedTime = ticks;
            Chests chests = new Chests(level, (arm, stack, toChest) -> {});
            chests.scan(kraken.arms(), KrakenMath.boxes(kraken.stage()));
            List<BlockPos> found = new ArrayList<>();
            chests.boxes().forEach(box -> found.add(box.pos()));
            view.outlined = found;
        }
        int c = kraken.color();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        for (BlockPos pos : view.outlined) {
            BlockPos at = pos.subtract(kraken.getBlockPos());
            var shape = level.getBlockState(pos).getShape(level, pos);
            AABB box = (shape.isEmpty() ? new AABB(0, 0, 0, 1, 1, 1) : shape.bounds()).inflate(0.01).move(at.getX(), at.getY(), at.getZ());
            LevelRenderer.renderLineBox(pose, lines, box, Math.min(1, (c >> 16 & 255) / 200f), Math.min(1, (c >> 8 & 255) / 200f), Math.min(1, (c & 255) / 200f), 1);
        }
    }

    @Override
    public AABB getRenderBoundingBox(KrakenBlockEntity kraken) {
        AABB box = new AABB(kraken.getBlockPos()).inflate(1.5);
        for (BlockPos arm : kraken.arms()) {
            box = box.minmax(new AABB(arm).inflate(1));
        }
        return box.expandTowards(0, 3, 0);
    }

    @Override
    public boolean shouldRenderOffScreen(KrakenBlockEntity kraken) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return BODY_RANGE;
    }
}
