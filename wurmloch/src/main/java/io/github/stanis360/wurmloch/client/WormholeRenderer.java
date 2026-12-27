package io.github.stanis360.wurmloch.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.wurmloch.Kind;
import io.github.stanis360.wurmloch.ModContent;
import io.github.stanis360.wurmloch.Wurmloch;
import io.github.stanis360.wurmloch.block.EternalWormhole;
import io.github.stanis360.wurmloch.block.Machine;
import io.github.stanis360.wurmloch.block.Option;
import io.github.stanis360.wurmloch.block.Status;
import io.github.stanis360.wurmloch.item.LensItem;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Zeichnet die großen Wurmlöcher über den Sockeln. Der Rahmen besteht aus echten Blockmodellen, das Loch aus
 * mehreren sich drehenden Bildern hintereinander. Eigene Zeichenprogramme gibt es nicht, damit Shaderpakete funktionieren.
 */
public final class WormholeRenderer implements BlockEntityRenderer<Machine> {
    private static final ResourceLocation PURPLE = texture("hole_purple");
    private static final ResourceLocation MINT = texture("hole_mint");
    private static final ResourceLocation SUN = texture("hole_sun");
    private static final ResourceLocation RIM = texture("hole_rim");
    private static final ResourceLocation FLASH = texture("flash");
    private static final int GLOW = LightTexture.FULL_BRIGHT;

    private PoseStack pose;
    private MultiBufferSource buffers;
    private int light;
    private float time;
    private float turn;

    private static ResourceLocation texture(String name) {
        return Wurmloch.id("textures/entity/" + name + ".png");
    }

    @Override
    public void render(Machine machine, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        this.pose = pose;
        this.buffers = buffers;
        this.light = light;
        boolean running = machine.status() == Status.RUNNING;
        long ticks = machine.getLevel().getGameTime() % 720_000;
        time = (ticks + partial) * (running ? 1 : 0.15f);
        float r = Kind.radius(machine.tier());
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        turn = 180 - machine.facing().toYRot();
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        switch (machine.kind) {
            case EXCAVATOR -> excavator(machine, r, running);
            case ENDLESS_FALL -> fall(machine, r * 0.75f, running);
            case TRADE_GATE -> trade(machine, r, running);
            case GRADIENT_TURBINE -> turbine(r * 0.8f, running);
            case SUN_WINDOW -> {
                pose.translate(0, r + 1.05f, 0);
                hole(r, SUN, 1);
                ring(r, 1);
                halo(r * 1.6f, 0xFFFFC23A, running);
            }
            case COLLAPSE_GENERATOR -> collapse(r * 0.55f, running);
            case ETERNAL_WORMHOLE -> eternal((EternalWormhole) machine);
            default -> { }
        }
        pose.popPose();
    }

    // --- Bausteine ---

    private void block(Block block, float x, float y, float z, float w, float h, float d) {
        block(block.defaultBlockState(), x, y, z, w, h, d);
    }

    /** Ein Block um seinen Mittelpunkt, in jede Richtung gestreckt. */
    private void block(BlockState state, float x, float y, float z, float w, float h, float d) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.scale(w, h, d);
        pose.translate(-0.5, -0.5, -0.5);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    private void item(ItemStack stack, float x, float y, float z, float size, float spin) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(Axis.YP.rotationDegrees(spin));
        pose.scale(size, size, size);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, GLOW, OverlayTexture.NO_OVERLAY, pose, buffers,
                Minecraft.getInstance().level, 0);
        pose.popPose();
    }

    private void ring(float r, float thick) {
        int n = Math.max(12, Math.round(r * 6 / 4) * 4);
        float length = Mth.TWO_PI * (r + 0.15f) / n;
        for (int i = 0; i < n; i++) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotation(Mth.TWO_PI * i / n));
            boolean clamp = i % (n / 4) == 0;
            float size = (0.28f + r * 0.1f) * thick * (clamp ? 1.3f : 1);
            Block block = clamp ? ModContent.FRAME_BRASS.get() : i % 4 == 2 ? ModContent.FRAME_LAMP.get() : i % 2 == 0 ? ModContent.FRAME_DARK.get() : ModContent.FRAME_LIGHT.get();
            block(block, r + size * 0.35f, 0, 0, size, length * 1.05f, size);
            pose.popPose();
        }
    }

    /** Dunkler Grund, dann zwei gegenläufige Wirbel leicht davor und dahinter, das ergibt Tiefe. */
    private void hole(float r, ResourceLocation texture, float direction) {
        disc(texture, r, 0, direction * time * 1.2f, 0xFFFFFFFF, false);
        disc(RIM, r * 0.98f, 0.03f, -direction * time * 2.3f, 0xB0FFFFFF, true);
        disc(RIM, r * 0.62f, 0.06f, direction * time * 3.7f, 0x80FFFFFF, true);
    }

    private void halo(float r, int color, boolean strong) {
        float pulse = 0.75f + 0.25f * Mth.sin(time * 0.08f);
        int alpha = (int) ((strong ? 0x70 : 0x28) * pulse);
        disc(FLASH, r, -0.04f, 0, alpha << 24 | color & 0xFFFFFF, true);
    }

    private void disc(ResourceLocation texture, float r, float z, float degrees, int color, boolean translucent) {
        VertexConsumer buffer = buffers.getBuffer(translucent ? RenderType.entityTranslucentEmissive(texture) : RenderType.entityCutoutNoCull(texture));
        // Vorder- und Rückseite einzeln, damit die Ebenen von beiden Seiten vor dem Grund liegen.
        for (int side = 1; side >= -1; side -= 2) {
            pose.pushPose();
            pose.translate(0, 0, z * side);
            pose.mulPose(Axis.ZP.rotationDegrees(degrees));
            PoseStack.Pose last = pose.last();
            for (int i = 0; i < 4; i++) {
                int u = i == 1 || i == 2 ? 1 : 0;
                int v = i >= 2 ? 1 : 0;
                float x = (u * 2 - 1) * r * side;
                buffer.addVertex(last, x, (v * 2 - 1) * r, 0).setColor(color).setUv(u, 1 - v).setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(GLOW).setNormal(last, 0, 0, side);
            }
            pose.popPose();
            if (z == 0) {
                break;
            }
        }
    }

    private static ItemStack icon(Machine machine) {
        List<Option> options = machine.options();
        return machine.choice() < options.size() ? options.get(machine.choice()).icon() : ItemStack.EMPTY;
    }

    // --- Maschinen ---

    private void excavator(Machine machine, float r, boolean running) {
        ItemStack lens = machine.items().getStackInSlot(0);
        ResourceLocation view = lens.getItem() instanceof LensItem l ? texture("world_" + l.lens.name().toLowerCase(Locale.ROOT)) : PURPLE;
        pose.pushPose();
        pose.translate(0, r + 1.05f, 0);
        hole(r, PURPLE, 1);
        if (view != PURPLE) {
            disc(view, r * 0.72f, 0.02f, 0, 0xFFFFFFFF, false);
        }
        ring(r, 1);
        halo(r * 1.5f, 0xFFE04FD6, running);
        // Der Greifer fährt durch das Loch und zieht den Fund heraus.
        float reach = running ? Mth.sin(time * 0.12f) : 1;
        float thick = 0.14f + r * 0.06f;
        block(ModContent.FRAME_BRASS.get(), 0, r + thick, r * 0.35f, thick, thick, r * 0.9f);
        block(ModContent.FRAME_DARK.get(), 0, r + thick, r * 0.75f, thick * 1.6f, thick * 1.6f, thick * 1.6f);
        float z = r * 0.45f + reach * r * 0.3f;
        block(ModContent.FRAME_BRASS.get(), 0, r * 0.5f, z, thick * 0.7f, r, thick * 0.7f);
        block(Blocks.IRON_BLOCK, 0, -0.02f, z, thick * 1.5f, thick, thick * 1.5f);
        for (int side = -1; side <= 1; side += 2) {
            block(Blocks.IRON_BLOCK, side * thick * 0.7f, -thick, z, thick * 0.3f, thick * 1.4f, thick);
        }
        if (running && lens.getItem() instanceof LensItem l && Mth.cos(time * 0.12f) > 0) {
            var finds = l.lens.available();
            item(finds.get((int) (time / 52) % finds.size()).goods().stack(), 0, -thick * 1.6f, z, r * 0.5f, 0);
        }
        pose.popPose();
    }

    private void fall(Machine machine, float r, boolean running) {
        float height = r * 3.6f + 1;
        float post = 0.16f + r * 0.1f;
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) {
                float px = x * (r + post * 1.4f);
                float pz = z * (r + post * 1.4f);
                block(ModContent.FRAME_LIGHT.get(), px, 0.9f + height / 2, pz, post, height, post);
                block(ModContent.FRAME_BRASS.get(), px, 0.9f + height * 0.5f, pz, post * 1.35f, post, post * 1.35f);
                block(ModContent.FRAME_LAMP.get(), px, 0.9f + height, pz, post * 1.35f, post * 1.35f, post * 1.35f);
            }
        }
        for (int end = 0; end < 2; end++) {
            pose.pushPose();
            pose.translate(0, end == 0 ? 1 : 0.9f + height, 0);
            pose.mulPose(Axis.XP.rotationDegrees(90));
            hole(r, end == 0 ? MINT : PURPLE, end == 0 ? 1 : -1);
            ring(r, 0.8f);
            pose.popPose();
        }
        ItemStack goal = icon(machine);
        for (int i = 0; i < 4 && running; i++) {
            float way = (time / 30 + i / 4f) % 1;
            // Unten ist jede Runde ein Stück weiter: oben Bruchstein, unten schon das Ziel.
            item(way > 0.55f && !goal.isEmpty() ? goal : new ItemStack(Items.COBBLESTONE), 0, 0.9f + height * (1 - way * way), 0, r * 0.9f, time * 6 + i * 40);
        }
    }

    private void trade(Machine machine, float r, boolean running) {
        pose.pushPose();
        pose.translate(0, r + 1.05f, 0);
        pose.mulPose(Axis.YP.rotationDegrees(90));
        hole(r, PURPLE, 1);
        ring(r, 1);
        halo(r * 1.5f, 0xFFE04FD6, running);
        ItemStack in = ItemStack.EMPTY;
        for (int i = 0; i < machine.kind.inputs && in.isEmpty(); i++) {
            in = machine.items().getStackInSlot(i);
        }
        for (int i = 0; i < 3 && running; i++) {
            float way = (time / 60 + i / 3f) % 1;
            float z = (way * 2 - 1) * r * 1.5f;
            float bob = Mth.sin(time * 0.1f + i * 2) * r * 0.1f;
            item(z < 0 ? in.isEmpty() ? new ItemStack(Items.COBBLESTONE) : in : icon(machine), bob, bob, z, r * 0.6f * Math.min(1, (1 - Math.abs(way * 2 - 1)) * 4), time * 3);
        }
        pose.popPose();
    }

    private void turbine(float r, boolean running) {
        float gap = r * 1.7f;
        pose.pushPose();
        pose.translate(0, r + 1.05f, 0);
        pose.mulPose(Axis.YP.rotationDegrees(90));
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            pose.translate(0, 0, side * gap);
            hole(r, side < 0 ? SUN : MINT, side);
            ring(r, 0.9f);
            pose.popPose();
        }
        for (int wheel = -1; wheel <= 1; wheel++) {
            pose.pushPose();
            pose.translate(0, 0, wheel * gap * 0.5f);
            pose.mulPose(Axis.ZP.rotationDegrees(time * 9 + wheel * 24));
            block(ModContent.FRAME_DARK.get(), 0, 0, 0, r * 0.3f, r * 0.3f, r * 0.3f);
            for (int blade = 0; blade < 5; blade++) {
                pose.pushPose();
                pose.mulPose(Axis.ZP.rotationDegrees(blade * 72));
                pose.mulPose(Axis.YP.rotationDegrees(35));
                block(ModContent.FRAME_BRASS.get(), 0, r * 0.45f, 0, r * 0.3f, r * 0.6f, r * 0.06f);
                pose.popPose();
            }
            pose.popPose();
        }
        if (running) {
            VertexConsumer lines = buffers.getBuffer(RenderType.lightning());
            for (int i = 0; i < 24; i++) {
                float angle = i * 2.4f + time * 0.05f;
                float way = (time * 0.03f + i * 0.37f) % 1;
                float at = r * (0.25f + 0.6f * ((i * 7 % 10) / 10f));
                streak(lines, Mth.cos(angle) * at, Mth.sin(angle) * at, (way * 2 - 1) * gap, r * 0.35f);
            }
        }
        pose.popPose();
    }

    private void streak(VertexConsumer buffer, float x, float y, float z, float length) {
        PoseStack.Pose last = pose.last();
        float w = 0.025f;
        for (int flat = 0; flat < 2; flat++) {
            float dx = flat == 0 ? w : 0;
            float dy = flat == 0 ? 0 : w;
            buffer.addVertex(last, x - dx, y - dy, z).setColor(0x8DFFD8 | 0x90000000);
            buffer.addVertex(last, x + dx, y + dy, z).setColor(0x8DFFD8 | 0x90000000);
            buffer.addVertex(last, x + dx, y + dy, z + length).setColor(0xEAFFF8);
            buffer.addVertex(last, x - dx, y - dy, z + length).setColor(0xEAFFF8);
        }
    }

    private void collapse(float r, boolean running) {
        float step = r * 2.5f;
        for (int i = 0; i < 4; i++) {
            float age = running ? (time / 50 + i) % 4 / 4 : i / 4f;
            float x = (i - 1.5f) * step;
            float y = 1.4f + r;
            block(ModContent.FRAME_LIGHT.get(), x, 0.5f + r * 1.2f, -r * 1.2f, r * 0.35f, 1 + r * 2.4f, r * 0.35f);
            block(ModContent.FRAME_DARK.get(), x, y + r * 1.3f, -r * 0.6f, r * 0.4f, r * 0.3f, r * 1.5f);
            block(ModContent.FRAME_BRASS.get(), x, 0.9f, 0, r * 0.7f, r * 0.25f, r * 0.7f);
            pose.pushPose();
            pose.translate(x, y, 0);
            // Die Kugel schaut immer zum Spieler, ein flaches Bild reicht deshalb.
            pose.mulPose(Axis.YP.rotationDegrees(-turn));
            pose.mulPose(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
            if (age < 0.85f) {
                float size = r * (1 - age * 0.95f);
                disc(PURPLE, size, 0, time * 4, 0xFFFFFFFF, false);
                disc(RIM, size, 0.02f, -time * 6, 0xC0FFFFFF, true);
            } else if (running) {
                float burst = (age - 0.85f) / 0.15f;
                disc(FLASH, r * (0.6f + burst * 1.6f), 0, time * 3, (int) (255 * (1 - burst)) << 24 | 0xFFF0B0, true);
            }
            pose.popPose();
        }
    }

    private void eternal(EternalWormhole machine) {
        float r = 3.6f;
        boolean open = machine.isOpen();
        pose.pushPose();
        pose.translate(0, r + 1.6f, 0);
        Block[] looks = {Blocks.DIAMOND_BLOCK, Blocks.GOLD_BLOCK, Blocks.PURPUR_BLOCK, Blocks.IRON_BLOCK, Blocks.COPPER_BLOCK, Blocks.EMERALD_BLOCK, Blocks.PRISMARINE_BRICKS, Blocks.NETHERITE_BLOCK};
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            pose.translate(side * (r + 0.35f), 0, 0);
            if (open) {
                hole(r, side < 0 ? PURPLE : MINT, side);
                halo(r * 1.6f, side < 0 ? 0xFFE04FD6 : 0xFF4FE0B4, true);
            }
            int n = 24;
            for (int i = 0; i < n; i++) {
                int segment = i / 6 + (side > 0 ? 4 : 0);
                if (!machine.hasSegment(segment)) {
                    continue;
                }
                pose.pushPose();
                pose.mulPose(Axis.ZP.rotation(Mth.TWO_PI * i / n));
                Block block = i % 6 == 0 ? ModContent.FRAME_BRASS.get() : i % 6 == 3 ? ModContent.FRAME_LAMP.get() : looks[segment];
                block(block, r + 0.3f, 0, side * Mth.cos(Mth.TWO_PI * i / n) * 0.3f, 0.75f, 0.98f, 0.8f);
                pose.popPose();
            }
            pose.popPose();
        }
        if (open && !machine.wish().isEmpty()) {
            for (int i = 0; i < 6; i++) {
                float a = time * 0.03f + i * Mth.TWO_PI / 6;
                // Eine liegende Acht: durch das eine Loch hinein, durch das andere heraus.
                item(machine.wish(), Mth.sin(a) * r * 1.6f, Mth.sin(a * 2) * r * 0.5f, Mth.cos(a) * 1.6f, 0.9f, time * 3);
            }
        }
        pose.popPose();
    }

    // --- Sichtbarkeit ---

    @Override
    public boolean shouldRenderOffScreen(Machine machine) {
        return machine.tier() > 2 || machine.kind == Kind.ETERNAL_WORMHOLE;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public AABB getRenderBoundingBox(Machine machine) {
        float r = machine.kind == Kind.ETERNAL_WORMHOLE ? 9 : Kind.radius(machine.tier()) * 2.4f + 1;
        return new AABB(machine.getBlockPos()).inflate(r, 0, r).expandTowards(0, r * 1.7f + 1, 0);
    }
}
