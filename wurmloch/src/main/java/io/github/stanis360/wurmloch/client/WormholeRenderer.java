package io.github.stanis360.wurmloch.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.wurmloch.Kind;
import io.github.stanis360.wurmloch.ModContent;
import io.github.stanis360.wurmloch.Wurmloch;
import io.github.stanis360.wurmloch.block.ControlRoom;
import io.github.stanis360.wurmloch.block.EternalWormhole;
import io.github.stanis360.wurmloch.block.Factory;
import io.github.stanis360.wurmloch.block.Machine;
import io.github.stanis360.wurmloch.block.Option;
import io.github.stanis360.wurmloch.block.Status;
import io.github.stanis360.wurmloch.data.PressRecipe;
import io.github.stanis360.wurmloch.data.Smelting;
import io.github.stanis360.wurmloch.item.LensItem;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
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
    private static final ResourceLocation WHITE = texture("white");
    /** Dieselben Farben wie die Segmente im Inventar. */
    private static final int[] SEGMENT_COLORS = {0xFF5FE6DD, 0xFFFFD84A, 0xFFB08AFF, 0xFFDFE6EA, 0xFFE2895A, 0xFF6AD86A, 0xFF6AC8C0, 0xFFFF6A7A};
    private static final int GLOW = LightTexture.FULL_BRIGHT;

    /** Oberfläche einer Kugel aus neun Würfeln Durchmesser. */
    private static final List<int[]> STAR = BlockPos.betweenClosedStream(-4, -4, -4, 4, 4, 4).map(p -> new int[] {p.getX(), p.getY(), p.getZ()})
            .filter(p -> Math.abs(Math.sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]) - 4) < 0.5).toList();

    /** Plätze der Blasen in den Tanks der Chemiefabrik, gemischt, sonst steigen sie in einer Reihe auf. */
    private static final int[] BUBBLES = {0, 3, 6, 2, 7, 1, 5, 4};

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
            case GIANT_SMELTER -> smelter((Factory) machine, running);
            case PROCESSOR_FACTORY -> processors((Factory) machine, running);
            case CHEMISTRY_FACTORY -> chemistry((Factory) machine, running);
            case CONTROL_ROOM -> controlRoom((ControlRoom) machine);
            case WORLD_EXCAVATOR -> worldExcavator(machine, running);
            case STAR_HEART -> starHeart(running);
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

    // --- Fabriken aus mehreren Blöcken ---

    /** Fehlende Rahmenblöcke schweben blass an ihrem Platz. Gibt die Stufe zurück, deren Rahmen steht. */
    private int frame(Factory machine) {
        int tier = machine.built();
        pose.pushPose();
        // Der Rahmen steht im Raster der Welt, nicht in Blickrichtung der Maschine.
        pose.mulPose(Axis.YP.rotationDegrees(-turn));
        float pulse = 0.32f + 0.06f * Mth.sin((machine.getLevel().getGameTime() % 1000) * 0.15f);
        for (BlockPos pos : machine.missing()) {
            BlockPos d = pos.subtract(machine.getBlockPos());
            BlockState there = machine.getLevel().getBlockState(pos);
            // Steht etwas Falsches im Weg, leuchtet es rot.
            boolean wrong = !there.canBeReplaced();
            float size = wrong ? 1.04f : pulse;
            block(wrong ? Blocks.RED_STAINED_GLASS : ModContent.FRAME_LAMP.get(), d.getX(), d.getY() + 0.5f, d.getZ(), size, size, size);
        }
        if (tier > 0) {
            float half = tier - 1;
            float top = Factory.height(tier) + 1.3f;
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
        pose.popPose();
        return tier;
    }

    private void smelter(Factory machine, boolean running) {
        int tier = frame(machine);
        if (tier == 0) {
            return;
        }
        float half = tier - 1.55f;
        float r = half - 0.35f;
        float height = Factory.height(tier);
        // Becken: Rand aus Rahmenblöcken, darin die Glut.
        for (int side = 0; side < 4; side++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(side * 90));
            block(ModContent.FRAME_LIGHT.get(), 0, 1.05f, half - 0.15f, half * 2, 0.3f, 0.3f);
            pose.popPose();
        }
        float glow = running ? 1 : 0.6f;
        quad(0, 1.08f, 0, half - 0.3f, half - 0.3f, 0xFF000000 | shade(0xFF9A2A, glow));
        for (int i = 0; i < tier * tier * 4; i++) {
            float x = ((i * 0.7549f) % 1 * 2 - 1) * (half - 0.6f);
            float z = ((i * 0.5698f + 0.3f) % 1 * 2 - 1) * (half - 0.6f);
            float flicker = 0.5f + 0.5f * Mth.sin(time * 0.1f + i);
            quad(x, 1.09f + i * 0.0004f, z, 0.22f, 0.16f, (int) (90 + 165 * flicker) << 24 | shade(i % 3 == 0 ? 0xFFFBE0 : i % 3 == 1 ? 0xFFE17A : 0xFFC23A, glow));
        }
        float up = 1 + height * 0.68f;
        pose.pushPose();
        pose.translate(0, up, 0);
        pose.mulPose(Axis.XP.rotationDegrees(90));
        hole(r, SUN, 1);
        ring(r, 0.8f);
        pose.popPose();
        if (!running) {
            return;
        }
        List<ItemStack> ores = new ArrayList<>();
        for (int slot = 0; slot < machine.kind.inputs; slot++) {
            if (!machine.items().getStackInSlot(slot).isEmpty()) {
                ores.add(machine.items().getStackInSlot(slot));
            }
        }
        int n = tier * 3;
        for (int i = 0; i < n && !ores.isEmpty(); i++) {
            float way = (time / 45 + i * 0.618f) % 1;
            float angle = i * 2.4f;
            float at = r * (0.25f + 0.5f * ((i * 7 % 10) / 10f));
            ItemStack ore = ores.get(i % ores.size());
            boolean above = way < 0.5f;
            float y = above ? up + (1 - way * 2) * height * 0.4f : Mth.lerp(way * 2 - 1, up, 1.2f);
            ItemStack shown = above ? ore : Smelting.result(machine.getLevel(), ore);
            item(shown.isEmpty() ? ore : shown, Mth.cos(angle) * at, y, Mth.sin(angle) * at, 0.45f + tier * 0.07f, time * 4 + i * 50);
        }
    }

    private void processors(Factory machine, boolean running) {
        int tier = frame(machine);
        if (tier == 0) {
            return;
        }
        float half = tier - 1.55f;
        float height = Factory.height(tier);
        float r = Math.min(half * 0.42f, height * 0.36f);
        float y = 1.35f + r * 1.25f;
        block(ModContent.FRAME_DARK.get(), 0, 1.1f, 0, half * 2, 0.4f, r * 0.9f);
        for (int i = 0; i < tier * 2; i++) {
            float x = ((i + (running ? time / 40 : 0)) / (tier * 2) % 1 * 2 - 1) * (half - 0.2f);
            quad(x, 1.31f, 0, 0.16f, r * 0.4f, 0xFF4FE0B4);
        }
        pose.pushPose();
        pose.translate(0, y, 0);
        pose.mulPose(Axis.YP.rotationDegrees(90));
        for (int i = -1; i <= 1; i++) {
            pose.pushPose();
            pose.translate(0, 0, i * half * 0.6f);
            hole(r, i == 0 ? PURPLE : MINT, i == 0 ? -1 : 1);
            ring(r, 0.75f);
            pose.popPose();
        }
        pose.popPose();
        float stamp = running ? Math.abs(Mth.sin(time * 0.12f)) : 0;
        for (int i = 0; i < 4; i++) {
            float x = (i - 1.5f) * half * 0.6f;
            float top = height + 0.6f;
            float low = y + 0.3f + stamp * r * 0.6f;
            block(ModContent.FRAME_BRASS.get(), x, top, 0, 0.5f, 0.5f, 0.5f);
            block(Blocks.IRON_BLOCK, x, (top + low) / 2, 0, 0.16f, Math.max(0.1f, top - low), 0.16f);
            block(ModContent.FRAME_DARK.get(), x, low, 0, 0.45f, 0.2f, 0.45f);
        }
        List<PressRecipe> recipes = PressRecipe.of(machine.getLevel(), machine.kind).filter(p -> p.tier() <= tier).toList();
        if (!running || recipes.isEmpty()) {
            return;
        }
        int n = 5;
        for (int i = 0; i < n; i++) {
            float flight = time / 100 + i / (float) n;
            float way = flight % 1;
            PressRecipe recipe = recipes.get((int) flight % recipes.size());
            ItemStack[] raw = recipe.ingredients().getFirst().getItems();
            item(way < 0.5f && raw.length > 0 ? raw[0] : recipe.result(), (way * 2 - 1) * half * 0.95f, y - 0.1f, 0, 0.4f + tier * 0.09f, time * 3);
        }
    }

    /** Drei Glastanks: Erz fällt oben durch das Loch hinein, es blubbert, und Staub springt über den Rand heraus. */
    private void chemistry(Factory machine, boolean running) {
        int tier = frame(machine);
        if (tier == 0) {
            return;
        }
        float half = tier - 1.55f;
        float height = Factory.height(tier);
        float w = half * 0.29f;
        float tall = height * 0.58f;
        float low = 1.25f;
        block(ModContent.FRAME_DARK.get(), 0, 1.1f, 0, half * 2, 0.3f, w * 2.6f);
        int[] colors = {0xFFE1D02E, 0xFF4FE0B4, 0xFFE04FD6};
        for (int i = 0; i < 3; i++) {
            float x = (i - 1) * half * 0.68f;
            float level = tall * (running ? 0.72f + 0.08f * Mth.sin(time * 0.05f + i * 2) : 0.45f);
            liquid(x, low + 0.05f, w * 0.84f, level, colors[i]);
            block(Blocks.GLASS, x, low + tall / 2, 0, w * 1.9f, tall, w * 1.9f);
            for (int bubble = 0; bubble < 8 && running; bubble++) {
                float way = (time / 40 + bubble * 0.37f + i * 0.3f) % 1;
                float side = w * 0.86f;
                float at = (BUBBLES[bubble] / 7f - 0.5f) * w * 1.4f;
                float size = 0.04f + tier * 0.012f * (1 + bubble % 3);
                // Blasen vorn und hinten an der Scheibe, im Inneren sähe man sie durch die Farbe nicht.
                for (int face = -1; face <= 1; face += 2) {
                    VertexConsumer white = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
                    float y = low + 0.05f + way * (level - size * 2);
                    corners(white, new float[][] {{x + at - size, y, face * side}, {x + at + size, y, face * side}, {x + at + size, y + size * 2, face * side}, {x + at - size, y + size * 2, face * side}}, 0xC0FFFFFF, 0, face);
                }
            }
            for (int corner = 0; corner < 4; corner++) {
                block(ModContent.FRAME_BRASS.get(), x + (corner < 2 ? -w : w), low + tall / 2, corner % 2 == 0 ? -w : w, 0.12f, tall, 0.12f);
            }
            // Offener Deckel, damit man das Erz hineinfallen sieht.
            for (int edge = -1; edge <= 1; edge += 2) {
                block(ModContent.FRAME_BRASS.get(), x, low + tall, edge * w, w * 2.2f, 0.2f, 0.2f);
                block(ModContent.FRAME_BRASS.get(), x + edge * w, low + tall, 0, 0.2f, 0.2f, w * 2.2f);
            }
            if (i > 0) {
                // Zwei Rohre zum Tank daneben.
                for (int pipe = 1; pipe <= 2; pipe++) {
                    block(Blocks.COPPER_BLOCK, x - half * 0.34f, low + tall * pipe / 3, 0, half * 0.2f, 0.25f, 0.25f);
                }
            }
        }
        float r = half * 0.62f;
        float up = height + 0.35f;
        pose.pushPose();
        pose.translate(0, up, 0);
        pose.mulPose(Axis.XP.rotationDegrees(90));
        hole(r, MINT, 1);
        ring(r, 0.7f);
        pose.popPose();
        List<ItemStack> stacks = java.util.stream.IntStream.range(0, machine.kind.inputs).mapToObj(machine.items()::getStackInSlot).toList();
        List<PressRecipe> recipes = running ? PressRecipe.of(machine.getLevel(), machine.kind).filter(p -> p.tier() <= tier && p.slots(stacks) != 0).toList() : List.of();
        for (int i = 0; i < tier && !recipes.isEmpty(); i++) {
            float way = (time / 60 + i * 0.618f) % 1;
            PressRecipe recipe = recipes.get(i % recipes.size());
            ItemStack[] raw = recipe.ingredients().getFirst().getItems();
            float size = 0.35f + tier * 0.05f;
            float x = (i % 3 - 1) * half * 0.68f;
            float sway = Mth.sin(i * 2.4f) * w * 0.4f;
            if (way < 0.5f && raw.length > 0) {
                item(raw[0], Mth.lerp(way * 2, x * 0.6f, x) + sway, Mth.lerp(way * 2, up, low + tall * 0.8f), 0, size, time * 4 + i * 50);
            } else {
                // Vorn und hinten abwechselnd über den Rand.
                float out = way * 2 - 1;
                item(recipe.result(), x + sway, low + tall * (0.9f - out * out * 0.6f) + Mth.sin(out * Mth.PI) * 1.2f, (i % 2 == 0 ? 1 : -1) * out * half * 0.85f, size, time * 4 + i * 50);
            }
        }
    }

    /** Leuchtende Flüssigkeit als Quader ohne Boden, unten dunkler als oben. */
    private void liquid(float x, float y, float w, float h, int color) {
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
        for (int side = 0; side < 4; side++) {
            pose.pushPose();
            pose.translate(x, 0, 0);
            pose.mulPose(Axis.YP.rotationDegrees(side * 90));
            PoseStack.Pose last = pose.last();
            float bright = side % 2 == 0 ? 1 : 0.85f;
            for (int i = 0; i < 4; i++) {
                boolean top = i >= 2;
                buffer.addVertex(last, i == 0 || i == 3 ? -w : w, top ? y + h : y, w).setColor(0xFF000000 | shade(color, bright * (top ? 1 : 0.4f)))
                        .setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(GLOW).setNormal(last, 0, 0, 1);
            }
            pose.popPose();
        }
        quad(x, y + h, 0, w, w, 0xFF000000 | shade(color, 1) | 0x303030);
    }

    // --- Leitzentrale ---

    private void controlRoom(ControlRoom machine) {
        ControlRoom.Summary summary = machine.summary();
        float w = 2.4f;
        float h = 1.35f;
        pose.pushPose();
        pose.translate(0, h + 1.25f, 0);
        block(Blocks.BLACK_CONCRETE, 0, 0, -0.03f, w * 2, h * 2, 0.06f);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 9; i++) {
                float x = (i - 4) * w * 2 / 8;
                block(i % 4 == 0 ? ModContent.FRAME_BRASS.get() : i % 2 == 0 ? ModContent.FRAME_DARK.get() : ModContent.FRAME_LIGHT.get(), x, side * (h + 0.1f), 0, w / 4, 0.28f, 0.28f);
            }
            for (int i = 0; i < 4; i++) {
                block(i % 2 == 0 ? ModContent.FRAME_LIGHT.get() : ModContent.FRAME_DARK.get(), side * (w + 0.1f), (i - 1.5f) * h / 2, 0, 0.28f, h / 2, 0.28f);
            }
        }
        // Von vorn und von hinten lesbar.
        for (int side = 0; side < 2; side++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(side * 180));
            pose.translate(-w + 0.12f, h - 0.12f, side == 0 ? 0.02f : 0.08f);
            float scale = 1 / 40f;
            pose.scale(scale, -scale, scale);
            int width = (int) ((w * 2 - 0.24f) / scale);
            text(ModContent.MACHINES.get(Kind.CONTROL_ROOM).get().getName(), 0, 0, 90, Look.BRASS);
            Component power = Component.translatable("gui.wurmloch.power", Numbers.format(summary.made()), Numbers.format(summary.used()));
            int free = width - 96;
            text(power, width - Math.min(free, Minecraft.getInstance().font.width(power)), 0, free, Look.GOOD);
            text(summary.standing() == 0 ? Component.translatable("gui.wurmloch.all_running", summary.running())
                    : Component.translatable("gui.wurmloch.standing", summary.standing(), summary.standing() + summary.running()), 0, 14, width, summary.standing() == 0 ? Look.GOOD : Look.BAD);
            for (int i = 0; i < summary.kinds().length; i++) {
                Kind kind = Kind.values()[summary.kinds()[i]];
                Status status = Status.values()[summary.states()[i]];
                int color = status == Status.RUNNING || status == Status.DONE ? Look.GOOD : Look.BAD;
                int y = 29 + i * 12;
                text(ModContent.MACHINES.get(kind).get().getName(), 4, y, 74, Look.TEXT);
                text(Component.translatable("short.wurmloch." + status.name().toLowerCase(Locale.ROOT)), 82, y, 50, color);
                VertexConsumer bar = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
                flat(bar, 0, y - 1, 2, 10, color);
            }
            pose.translate(width - 27, 60, 0);
            VertexConsumer arcs = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
            int have = 0;
            for (int i = 0; i < 8; i++) {
                boolean there = (summary.segments() >> i & 1) == 1;
                have += there ? 1 : 0;
                pose.pushPose();
                pose.mulPose(Axis.ZP.rotationDegrees(i * 45 + 22.5f));
                flat(arcs, -8, -26, 16, 6, there ? SEGMENT_COLORS[i] : 0xFF3A2F66);
                pose.popPose();
            }
            Component count = Component.literal(have + "/8");
            text(count, -Minecraft.getInstance().font.width(count) / 2, -4, 40, Look.TEXT);
            pose.popPose();
        }
        pose.popPose();
    }

    private void text(Component text, float x, float y, int width, int color) {
        Font font = Minecraft.getInstance().font;
        float scale = Math.min(1, (float) width / Math.max(1, font.width(text)));
        pose.pushPose();
        pose.translate(x, y + (1 - scale) * 4, 0.1f);
        pose.scale(scale, scale, 1);
        font.drawInBatch(text, 0, 0, color, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, GLOW);
        pose.popPose();
    }

    private void flat(VertexConsumer buffer, float x, float y, float w, float h, int color) {
        corners(buffer, new float[][] {{x, y, 0}, {x, y + h, 0}, {x + w, y + h, 0}, {x + w, y, 0}}, color, 0, 1);
    }

    /** Leuchtende Fläche, die nach oben schaut. */
    private void quad(float x, float y, float z, float w, float d, int color) {
        corners(buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE)), new float[][] {{x - w, y, z - d}, {x - w, y, z + d}, {x + w, y, z + d}, {x + w, y, z - d}}, color, 1, 0);
    }

    private void corners(VertexConsumer buffer, float[][] points, int color, float ny, float nz) {
        PoseStack.Pose last = pose.last();
        for (float[] p : points) {
            buffer.addVertex(last, p[0], p[1], p[2]).setColor(color).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(GLOW).setNormal(last, 0, ny, nz);
        }
    }

    private static int shade(int color, float by) {
        return (int) ((color >> 16 & 255) * by) << 16 | (int) ((color >> 8 & 255) * by) << 8 | (int) ((color & 255) * by);
    }

    // --- Riesen nach dem Ende ---

    private void worldExcavator(Machine machine, boolean running) {
        float r = 6;
        pose.pushPose();
        pose.translate(0, r + 1.8f, 0);
        List<ItemStack> finds = new ArrayList<>();
        ResourceLocation first = null;
        for (int i = 0; i < machine.kind.inputs; i++) {
            pose.pushPose();
            float angle = Mth.HALF_PI + (2 - i) * 0.62f;
            pose.translate(Mth.cos(angle) * r * 1.62f, Mth.sin(angle) * r * 1.62f, 0);
            if (machine.items().getStackInSlot(i).getItem() instanceof LensItem lens) {
                ResourceLocation world = texture("world_" + lens.lens.name().toLowerCase(Locale.ROOT));
                first = first == null || (int) (time / 100) % 5 == i ? world : first;
                disc(world, 1.5f, 0, 0, 0xFFFFFFFF, false);
                disc(RIM, 1.5f, 0.05f, time * 2, 0xC0FFFFFF, true);
                halo(2.6f, 0xFFE04FD6, running);
                lens.lens.available().forEach(f -> finds.add(f.goods().stack()));
            }
            ring(1.5f, 0.9f);
            pose.popPose();
        }
        if (first == null) {
            hole(r, PURPLE, 1);
        } else {
            disc(first, r * 0.74f, 0.08f, 0, 0xFFFFFFFF, false);
            hole(r, PURPLE, 1);
        }
        ring(r, 1);
        halo(r * 1.5f, 0xFFE04FD6, running);
        for (int i = 0; i < 18 && running && !finds.isEmpty(); i++) {
            float way = (time / 60 + i * 0.618f) % 1;
            float angle = i * 2.4f;
            float at = r * 0.55f * ((i * 7 % 10) / 10f);
            // Erst aus dem Loch heraus, dann im Bogen nach unten.
            item(finds.get(i * 13 % finds.size()), Mth.cos(angle) * at, Mth.sin(angle) * at - way * way * r * 0.9f, way * 4, 0.9f * Math.min(1, way * 5), time * 4 + i * 30);
        }
        pose.popPose();
        for (int side = -1; side <= 1; side += 2) {
            block(ModContent.FRAME_BRASS.get(), side * r * 0.75f, 1.3f, 0, 1.6f, 2.6f, 1.6f);
            block(ModContent.FRAME_LAMP.get(), side * r * 0.75f, 1.6f, 0.45f, 0.8f, 1.2f, 0.8f);
        }
        block(ModContent.FRAME_DARK.get(), 0, 1.15f, 0, r * 1.5f, 0.6f, 1.1f);
    }

    private void starHeart(boolean running) {
        float r = 3.6f;
        float y = 5.6f;
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            pose.translate(side * 7, y, 0);
            pose.mulPose(Axis.YP.rotationDegrees(side * -62));
            hole(r, side < 0 ? MINT : PURPLE, side);
            ring(r, 1.1f);
            halo(r * 1.6f, side < 0 ? 0xFF4FE0B4 : 0xFFE04FD6, running);
            pose.popPose();
        }
        for (int corner = 0; corner < 4; corner++) {
            float x = corner < 2 ? -2.6f : 2.6f;
            float z = corner % 2 == 0 ? -2.6f : 2.6f;
            block(ModContent.FRAME_LIGHT.get(), x, 1, z, 0.9f, 2, 0.9f);
            block(ModContent.FRAME_BRASS.get(), x, 2.15f, z, 1.15f, 0.3f, 1.15f);
            block(ModContent.FRAME_LAMP.get(), x, 2.6f, z, 0.5f, 0.6f, 0.5f);
        }
        float size = running ? 2.2f + 0.06f * Mth.sin(time * 0.15f) : 0.7f;
        pose.pushPose();
        pose.translate(0, y, 0);
        pose.pushPose();
        // Der Stern ist eine Kugel aus Würfeln, die sich langsam dreht.
        pose.mulPose(Axis.ZP.rotationDegrees(12));
        pose.mulPose(Axis.YP.rotationDegrees(time * 0.8f));
        float cube = size / 4;
        for (int[] p : STAR) {
            boolean spot = Mth.sin(p[1] * 1.3f + p[0] * 0.7f) + Mth.sin(p[2] * 1.1f - p[1] * 0.4f + time * 0.02f) > 0.7f;
            block(!running ? Blocks.BLACKSTONE : spot ? Blocks.MAGMA_BLOCK : Blocks.SHROOMLIGHT, p[0] * cube, p[1] * cube, p[2] * cube, cube, cube, cube);
        }
        pose.popPose();
        if (running) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-turn));
            pose.mulPose(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
            disc(FLASH, size * 2.6f, 0, 0, 0x90FFB43A, true);
            pose.popPose();
            for (int i = 0; i < 28; i++) {
                int side = i % 2 == 0 ? -1 : 1;
                float way = (time / 50 + i * 0.618f) % 1;
                float swirl = time * 0.1f + i * 2.1f;
                float wide = 0.25f + way * 1.3f;
                float s = 0.28f * (1 - way * 0.5f);
                block(way < 0.4f ? Blocks.SHROOMLIGHT : side < 0 ? Blocks.SEA_LANTERN : ModContent.FRAME_LAMP.get(), side * (size + way * (6 - size)), Mth.sin(swirl) * wide, Mth.cos(swirl) * wide, s, s, s);
            }
        }
        pose.popPose();
    }

    // --- Sichtbarkeit ---

    @Override
    public boolean shouldRenderOffScreen(Machine machine) {
        return machine.tier() > 2 || machine.kind.maxTier == 1;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public AABB getRenderBoundingBox(Machine machine) {
        float r = switch (machine.kind) {
            case ETERNAL_WORMHOLE -> 9;
            case WORLD_EXCAVATOR, STAR_HEART -> 13;
            case CONTROL_ROOM -> 3;
            case GIANT_SMELTER, PROCESSOR_FACTORY, CHEMISTRY_FACTORY -> machine.kind.maxTier;
            default -> Kind.radius(machine.tier()) * 2.4f + 1;
        };
        return new AABB(machine.getBlockPos()).inflate(r, 0, r).expandTowards(0, r * 1.7f + 1, 0);
    }
}
