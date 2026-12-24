package io.github.stanis360.luftschloss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.luftschloss.Luftschloss;
import io.github.stanis360.luftschloss.build.Model;
import io.github.stanis360.luftschloss.item.BlueprintItem;
import io.github.stanis360.luftschloss.net.BuildPayload;
import io.github.stanis360.luftschloss.net.LinkPayload;
import io.github.stanis360.luftschloss.plan.Plan;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

/** Durchsichtige Vorschau in der Welt: folgt dem Blick, lässt sich festhalten, drehen und schieben. */
final class Ghost {
    private enum State { HIDDEN, FOLLOW, PINNED }

    private static final double REACH = 96;
    private static State state = State.HIDDEN;
    private static BlockPos pos = BlockPos.ZERO;
    private static int turns;
    /** Vom Spieler gewählte Höhe über dem Boden. */
    private static int lift;

    private Ghost() {}

    static void hide() {
        state = State.HIDDEN;
    }

    /** Nach "Platzieren" im Menü: Die Vorderseite zeigt zum Spieler. */
    static void show() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            state = State.FOLLOW;
            lift = 0;
            turns = switch (player.getDirection()) {
                case EAST -> 1;
                case SOUTH -> 2;
                case WEST -> 3;
                default -> 0;
            };
            tick();
        }
    }

    @Nullable
    private static Plan plan() {
        LocalPlayer player = Minecraft.getInstance().player;
        InteractionHand hand = player == null ? null : BlueprintItem.hand(player);
        return hand == null ? null : player.getItemInHand(hand).get(Luftschloss.PLAN.get());
    }

    private static boolean visible() {
        return state != State.HIDDEN && plan() != null;
    }

    static void tick() {
        LocalPlayer player = Minecraft.getInstance().player;
        Plan plan = plan();
        if (state != State.FOLLOW || player == null || plan == null) {
            return;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1);
        BlockHitResult hit = player.level().clip(new ClipContext(eye, eye.add(look.scale(REACH)), ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, player));
        Model model = Model.of(plan);
        if (hit.getType() == HitResult.Type.BLOCK) {
            // Die Vorderkante steht dort, wo man hinschaut. So steht das Haus nie auf dem Spieler.
            Direction back = rotation().rotate(Direction.NORTH);
            pos = hit.getBlockPos().relative(hit.getDirection()).above(lift).relative(back, model.max.getZ());
        } else {
            // In der Leere: so weit vor dem Spieler, dass das ganze Gebäude zu sehen ist
            double far = 8 + Math.max(model.max.getX() - model.min.getX(), model.max.getZ() - model.min.getZ()) * 0.8;
            Vec3 flat = new Vec3(look.x, 0, look.z).normalize().scale(far);
            pos = BlockPos.containing(eye.x + flat.x, player.getY() + lift, eye.z + flat.z);
        }
    }

    // ---------------------------------------------------------------- Eingaben

    static void click(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        InteractionHand hand = player == null ? null : BlueprintItem.hand(player);
        if (hand == null || player.isSpectator()) {
            return;
        }
        if (event.isAttack() && visible()) {
            event.setCanceled(true);
            event.setSwingHand(false);
            state = state == State.PINNED ? State.FOLLOW : State.HIDDEN;
            return;
        }
        if (!event.isUseItem() || hand == InteractionHand.OFF_HAND && !player.getMainHandItem().isEmpty()) {
            return;
        }
        event.setCanceled(true);
        event.setSwingHand(false);
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        Plan plan = plan();
        if (player.isShiftKeyDown()) {
            if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK && player.level().getBlockEntity(hit.getBlockPos()) != null) {
                PacketDistributor.sendToServer(new LinkPayload(hit.getBlockPos()));
            } else {
                mc.setScreen(new BlueprintScreen(plan));
            }
            return;
        }
        if (plan == null || plan.isEmpty()) {
            mc.setScreen(new BlueprintScreen(plan));
            return;
        }
        switch (state) {
            case HIDDEN -> show();
            case FOLLOW -> {
                state = State.PINNED;
                player.playSound(SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 0.6f, 1.2f);
            }
            case PINNED -> {
                PacketDistributor.sendToServer(new BuildPayload(pos, turns));
                state = State.HIDDEN;
            }
        }
    }

    static void scroll(InputEvent.MouseScrollingEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!visible() || player == null || event.getScrollDeltaY() == 0) {
            return;
        }
        int step = event.getScrollDeltaY() > 0 ? 1 : -1;
        if (GLFW.glfwGetKey(Minecraft.getInstance().getWindow().getWindow(), GLFW.GLFW_KEY_LEFT_ALT) == GLFW.GLFW_PRESS) {
            raise(step);
        } else if (player.isShiftKeyDown()) {
            turns = turns + step & 3;
        } else {
            return;
        }
        event.setCanceled(true);
    }

    private static void raise(int step) {
        lift += step;
        pos = pos.above(step);
    }

    static void key(InputEvent.Key event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (event.getAction() == GLFW.GLFW_RELEASE || !visible() || player == null || Minecraft.getInstance().screen != null) {
            return;
        }
        Direction ahead = player.getDirection();
        Direction way = switch (event.getKey()) {
            case GLFW.GLFW_KEY_UP -> ahead;
            case GLFW.GLFW_KEY_DOWN -> ahead.getOpposite();
            case GLFW.GLFW_KEY_LEFT -> ahead.getCounterClockWise();
            case GLFW.GLFW_KEY_RIGHT -> ahead.getClockWise();
            default -> null;
        };
        if (way != null) {
            // Schieben heißt genau hinstellen wollen, also festhalten
            state = State.PINNED;
            pos = pos.relative(way);
        } else if (event.getKey() == GLFW.GLFW_KEY_PAGE_UP) {
            raise(1);
        } else if (event.getKey() == GLFW.GLFW_KEY_PAGE_DOWN) {
            raise(-1);
        }
    }

    // ---------------------------------------------------------------- Zeichnen

    static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || !visible()) {
            return;
        }
        Plan plan = plan();
        ModelMesh mesh = plan == null ? null : ModelMesh.get(plan);
        if (mesh == null) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        Matrix4f matrix = new Matrix4f(event.getModelViewMatrix())
                .translate((float) (pos.getX() + 0.5 - camera.x), (float) (pos.getY() - camera.y), (float) (pos.getZ() + 0.5 - camera.z))
                .rotateY((float) (-turns * Math.PI / 2)).translate(-0.5f, 0, -0.5f);
        boolean pinned = state == State.PINNED;
        float pulse = pinned ? 0.86f : 0.62f + 0.06f * (float) Math.sin(System.currentTimeMillis() / 350.0);
        mesh.drawGhost(matrix, pinned ? 0.92f : 0.75f, pinned ? 1 : 0.88f, pinned ? 0.92f : 1, pulse);

        PoseStack pose = new PoseStack();
        pose.mulPose(event.getModelViewMatrix());
        pose.translate(-camera.x, -camera.y, -camera.z);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        BlockPos a = mesh.model.min.rotate(rotation());
        BlockPos b = mesh.model.max.rotate(rotation());
        AABB box = AABB.encapsulatingFullBlocks(pos.offset(a), pos.offset(b));
        LevelRenderer.renderLineBox(pose, lines, box, pinned ? 0.4f : 0.5f, pinned ? 1 : 0.8f, pinned ? 0.5f : 1, 0.9f);
        // Strich vor der Vorderseite, damit man den Eingang erkennt
        BlockPos front = pos.offset(new BlockPos(0, 0, mesh.model.max.getZ() + 2).rotate(rotation()));
        LevelRenderer.renderLineBox(pose, lines, new AABB(front).deflate(0.25, 0.45, 0.25), 1, 0.85f, 0.3f, 1);
        buffers.endBatch(RenderType.lines());
    }

    private static Rotation rotation() {
        return Rotation.values()[turns];
    }

    static void renderHud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Plan plan = plan();
        if (!visible() || plan == null || mc.options.hideGui || mc.screen != null) {
            return;
        }
        Model model = Model.of(plan);
        List<Component> lines = List.of(
                BlueprintItem.describe(plan).copy().append("  " + (model.max.getX() - model.min.getX() + 1) + "×" + (model.max.getZ() - model.min.getZ() + 1)
                        + "×" + (model.max.getY() - model.min.getY() + 1)),
                Component.translatable(state == State.PINNED ? "luftschloss.hud.pinned" : "luftschloss.hud.follow"),
                Component.translatable("luftschloss.hud.turn"),
                Component.translatable("luftschloss.hud.move"));
        int width = lines.stream().mapToInt(mc.font::width).max().orElse(0) + 12;
        int x = 6;
        int y = g.guiHeight() / 2 - 24;
        g.fill(x, y, x + width, y + 50, 0xC00E2438);
        g.fill(x, y, x + 2, y + 50, state == State.PINNED ? 0xFF7CE08A : 0xFF8FC7FF);
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(mc.font, lines.get(i), x + 7, y + 5 + i * 11, i == 0 ? 0xFFFFFFFF : 0xFFB9D6F0, false);
        }
    }
}
