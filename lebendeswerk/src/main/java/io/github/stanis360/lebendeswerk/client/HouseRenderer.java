package io.github.stanis360.lebendeswerk.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.lebendeswerk.block.Good;
import io.github.stanis360.lebendeswerk.block.NestBlockEntity;
import io.github.stanis360.lebendeswerk.item.OrganItem;
import io.github.stanis360.lebendeswerk.logic.Body;
import io.github.stanis360.lebendeswerk.logic.Organ;
import io.github.stanis360.lebendeswerk.logic.Plan;
import io.github.stanis360.lebendeswerk.logic.Style;
import io.github.stanis360.lebendeswerk.logic.WorkMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Zeichnet alles Lebendige am Haus: Augen, Zähne, Zunge, Adern und Organe. Die Wände selbst sind echte Blöcke.
 * Gerechnet wird wie im {@link Plan}, nur zeigt z nach vorn zur Straße: Die Vorderwand endet bei z = 1.
 */
final class HouseRenderer implements BlockEntityRenderer<NestBlockEntity> {
    private static final int DIM = 0x4A1E18;
    private static final int INK = 0x17181B;
    private static final int GLOW = LightTexture.FULL_BRIGHT;
    /** Weiter weg sieht man durch die Fenster nichts mehr. */
    private static final double INSIDE = 40;
    private static final double SHELF_VIEW = 24;
    private static final double LABEL_VIEW = 12;

    /** Weiche Bewegungen, je Haus. */
    private static final class View {
        float lookX;
        float lookY;
        float sleep;
        float last;
    }

    /** Was beim Zeichnen eines Hauses überall gebraucht wird. */
    private record Pen(PoseStack pose, MultiBufferSource buffers, float time, boolean awake, Style style) {
        void cube(double x, double y, double z, double w, double h, double d, int color, int light) {
            pose.pushPose();
            pose.translate(x, y, z);
            pose.scale((float) w, (float) h, (float) d);
            Parts.tinted(Parts.UNIT, pose, buffers, light, color);
            pose.popPose();
        }

        int blood(double way) {
            float wave = 0.5f + 0.5f * Mth.sin(time * 0.2f - (float) way * 0.9f);
            return awake ? Parts.mix(style.vein, style.blood, wave * wave) : DIM;
        }

        /** Eine Ader entlang einer Achse, in Stücken, durch die das Blut läuft. */
        void vein(double x, double y, double z, int dx, int dy, int dz, double length, double thick) {
            double w = thick * (awake ? 1 + 0.12 * Mth.sin(time * 0.2f - (float) (x + y + z))  : 1);
            for (double t = 0; t < length - 0.01; t++) {
                double e = Math.min(1, length - t);
                double px = x + dx * t;
                double py = y + dy * t;
                double pz = z + dz * t;
                cube(dx == 0 ? px - w / 2 : px, dy == 0 ? py - w / 2 : py, dz == 0 ? pz - w / 2 : pz, dx == 0 ? w : e, dy == 0 ? w : e, dz == 0 ? w : e, blood(px + py + pz), GLOW);
            }
        }

        /** Eine Ellipse aus Pixeln, von {@code from} bis {@code to} der halben Höhe. */
        void disc(double cx, double cy, double z, double rx, double ry, int color, int light, double from) {
            double pixel = 0.125;
            for (double y = -ry; y < ry - 0.001; y += pixel) {
                double m = (y + pixel / 2) / ry;
                double w = m < from ? 0 : Math.floor(rx * Math.sqrt(Math.max(0, 1 - m * m)) / pixel + 0.5) * pixel;
                if (w > 0) {
                    cube(cx - w, cy + y, z, 2 * w, pixel, 0.1, color, light);
                }
            }
        }
    }

    @Override
    public void render(NestBlockEntity nest, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = nest.getLevel();
        if (level == null) {
            return;
        }
        Body body = nest.body();
        float time = (level.getGameTime() + (nest.getBlockPos().hashCode() & 1023)) % 72000 + partialTick;
        View view = nest.view instanceof View known ? known : new View();
        nest.view = view;
        Pen pen = new Pen(pose, buffers, time, nest.anyWorking(), nest.style());

        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(180 - body.facing().toYRot()));
        pose.translate(-0.5 - Plan.STONE.x(), 0, -0.5);
        face(nest, view, body, pen);
        roof(nest, body, pen);
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        if (body.bounds().distanceToSqr(camera) < INSIDE * INSIDE) {
            for (int c = 0; c < WorkMath.CHAMBERS; c++) {
                if (WorkMath.open(nest.stage(), c)) {
                    room(nest, body, c, pen);
                }
            }
            if (body.plan().wing) {
                wing(body.plan(), pen);
            }
            body.plan().racks.forEach((spot, rack) -> rack(nest, body, spot, nest.good(rack), pen, camera));
        }
        pose.popPose();
    }

    // ---------------------------------------------------------------- Dach und Halle

    /** Was der Stil dem Dach aufsetzt. Nur Zierde, ohne Kollision. */
    private static void roof(NestBlockEntity nest, Body body, Pen pen) {
        Plan plan = body.plan();
        double y = plan.max.y() + 1;
        int right = 3 * Plan.PITCH;
        int depth = nest.stage() == 2 || nest.stage() == 3 ? 2 * Plan.PITCH : plan.back;
        if (pen.style == Style.CRYSTAL) {
            int light = LevelRenderer.getLightColor(nest.getLevel(), body.at(8, plan.max.y() + 1, depth - 1));
            // Zackige Gruppen vorn an den Ecken und eine große hinten
            crystals(pen, 1.6, y, nest.stage() == 4 ? -5 : 0, 1, 1, light);
            crystals(pen, right - 0.6, y, nest.stage() == 4 ? -5 : 0, 0.8, 2, light);
            crystals(pen, right * 0.68, y, 2 - depth, 1.5, 3, light);
            crystals(pen, 2, y, 1 - depth, 0.7, 4, light);
        }
    }

    private static void crystals(Pen pen, double x, double y, double z, double size, int seed, int light) {
        for (int i = 0; i < 6; i++) {
            double turn = i * 1.05 + seed;
            double lean = i == 0 ? 0 : 16 + 9 * ((i * 7 + seed) % 3);
            double h = size * (i == 0 ? 4.2 : 1.5 + 0.6 * ((i * 5 + seed) % 3));
            double w = size * (i == 0 ? 0.95 : 0.6);
            float beat = 0.5f + 0.5f * Mth.sin(pen.time * 0.08f - i - seed);
            PoseStack pose = pen.pose;
            pose.pushPose();
            pose.translate(x + (i == 0 ? 0 : Math.cos(turn) * size * 0.7), y - 0.3, z + (i == 0 ? 0 : Math.sin(turn) * size * 0.7));
            pose.mulPose(Axis.YP.rotation((float) -turn));
            pose.mulPose(Axis.ZP.rotationDegrees((float) -lean));
            pose.mulPose(Axis.YP.rotationDegrees(45));
            int base = Parts.mix(0x8E6AD8, 0xD8C4FF, i % 3 / 2f);
            pen.cube(-w / 2, 0, -w / 2, w, h, w, base, light);
            pen.cube(-w * 0.36, h, -w * 0.36, w * 0.72, h * 0.14, w * 0.72, Parts.mix(base, 0xFFFFFF, 0.25f), light);
            pen.cube(-w * 0.2, h * 1.14, -w * 0.2, w * 0.4, h * 0.12, w * 0.4, Parts.mix(base, 0xFFFFFF, 0.5f), light);
            // Innen läuft das Blut des Hauses als heller Streifen nach oben.
            pen.cube(-w * 0.12, h * 0.08, -w / 2 - 0.02, w * 0.24, h * 0.8, w + 0.04, Parts.mix(pen.style.vein, pen.style.blood, pen.awake ? beat : 0.1f), GLOW);
            pose.popPose();
        }
    }

    /** Im AE2-Raum laufen die Adern an den Pfosten der Regale hinauf, um die Nischen und unter der Decke zusammen. */
    private static void wing(Plan plan, Pen pen) {
        double ceiling = Plan.WING_HEIGHT + 0.88;
        boolean niches = plan.wingBack > Plan.NICHE_FRONT;
        int deep = niches ? Plan.NICHE_FRONT : plan.wingBack;
        for (int x : Plan.AISLE_RACKS) {
            if (x >= plan.wingRight) {
                break;
            }
            boolean both = x + 2 < plan.wingRight;
            for (int d = 4; d <= 12; d += 4) {
                pen.vein(x - 0.02, 1, 0.5 - d, 0, 1, 0, 5.9, 0.12);
                if (both) {
                    pen.vein(x + 3.02, 1, 0.5 - d, 0, 1, 0, 5.9, 0.12);
                }
            }
            pen.vein(both ? x + 1.5 : x - 0.2, ceiling, 1 - deep, 0, 0, 1, deep - 1, 0.2);
        }
        for (int d = 1; d <= 13; d += 4) {
            pen.vein(Plan.WING_LEFT + 2.02, 1, 0.5 - d, 0, 1, 0, 5.9, 0.12);
            if (plan.wingRight == Plan.WING_RIGHT) {
                pen.vein(Plan.WING_RIGHT - 1.02, 1, 0.5 - d, 0, 1, 0, 5.9, 0.12);
            }
        }
        double front = 1.02 - deep;
        pen.vein(Plan.WING_LEFT + 1, ceiling, front + 0.1, 1, 0, 0, plan.hallRight - Plan.WING_LEFT - 1, 0.24);
        for (int x : Plan.NICHES) {
            if (!niches || x + Plan.NICHE > plan.hallRight) {
                break;
            }
            pen.vein(x - 0.3, 1, front, 0, 1, 0, Plan.NICHE + 0.3, 0.14);
            pen.vein(x + Plan.NICHE + 0.3, 1, front, 0, 1, 0, Plan.NICHE + 0.3, 0.14);
            pen.vein(x - 0.3, Plan.NICHE + 1.3, front, 1, 0, 0, Plan.NICHE + 0.6, 0.14);
        }
        if (plan.annex) {
            // Innen um den Durchgang zur dritten Nische
            double x = Plan.WING_RIGHT + 0.2;
            pen.vein(x, 1, -Plan.HALL_FRONT - 0.02, 0, 1, 0, Plan.NICHE, 0.14);
            pen.vein(x, 1, 1.02 - Plan.NICHE_FRONT, 0, 1, 0, Plan.NICHE, 0.14);
            pen.vein(x, Plan.NICHE + 0.98, 1 - Plan.NICHE_FRONT, 0, 0, 1, Plan.NICHE_FRONT - Plan.HALL_FRONT - 1, 0.14);
        }
    }

    /** Ein Regal vom Lagerraum mit dem, was darin steht, und der Menge darunter. */
    private static void rack(NestBlockEntity nest, Body body, Plan.Spot spot, Good good, Pen pen, Vec3 camera) {
        if (good.item().isEmpty()) {
            return;
        }
        BlockPos pos = body.at(spot);
        double far = pos.getCenter().distanceToSqr(camera);
        if (far > SHELF_VIEW * SHELF_VIEW) {
            return;
        }
        float turn = switch (body.plan().pieces.get(spot).side()) {
            case FRONT -> 0;
            case RIGHT -> 90;
            case BACK -> 180;
            case LEFT -> -90;
        };
        int light = LevelRenderer.getLightColor(nest.getLevel(), pos);
        PoseStack pose = pen.pose;
        pose.pushPose();
        pose.translate(spot.x() + 0.5, spot.y(), 0.5 - spot.d());
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        pose.pushPose();
        pose.translate(0, 0.6, 0.02);
        pose.scale(0.56f, 0.56f, 0.12f);
        Minecraft.getInstance().getItemRenderer().renderStatic(good.item(), ItemDisplayContext.GUI, light, OverlayTexture.NO_OVERLAY, pose, pen.buffers, nest.getLevel(), 0);
        pose.popPose();
        if (far < LABEL_VIEW * LABEL_VIEW) {
            Font font = Minecraft.getInstance().font;
            String label = good.label();
            pose.translate(0, 0.21, 0.26);
            pose.scale(0.018f, -0.018f, 0.018f);
            font.drawInBatch(label, -font.width(label) / 2f, 0, 0xFFFFFFFF, false, pose.last().pose(), pen.buffers, Font.DisplayMode.POLYGON_OFFSET, 0, GLOW);
        }
        pose.popPose();
    }

    // ---------------------------------------------------------------- Räume

    private static void room(NestBlockEntity nest, Body body, int chamber, Pen pen) {
        int stage = nest.stage();
        double x = WorkMath.column(chamber) * Plan.PITCH + 3;
        double y = WorkMath.floor(chamber) * Plan.PITCH + 1;
        double z = -WorkMath.row(chamber) * Plan.PITCH - 2;
        int[] next = WorkMath.neighbours(stage, chamber);
        // Adern unter der Decke zu den Nachbarn, mit kleinen Seitenästen
        if (next[1] >= 0) {
            pen.vein(x, y + 3.88, z, 1, 0, 0, Plan.PITCH, 0.24);
            pen.vein(x + 1.6, y + 3.93, z, 0, 0, 1, 1.1, 0.12);
            pen.vein(x + 3.4, y + 3.93, z - 1.4, 0, 0, 1, 1.4, 0.12);
        }
        if (next[3] >= 0) {
            pen.vein(x, y + 3.88, z - Plan.PITCH, 0, 0, 1, Plan.PITCH, 0.24);
            pen.vein(x - 1.2, y + 3.93, z - 1.9, 1, 0, 0, 1.2, 0.12);
            pen.vein(x, y + 3.93, z - 3.3, 1, 0, 0, 1.3, 0.12);
        }
        if (!nest.hosts(chamber)) {
            return;
        }
        // Nach unten geht die Ader durch den Sockel weiter, nach oben durch die Decke.
        int light = LevelRenderer.getLightColor(nest.getLevel(), body.at((int) x, (int) y + 1, (int) -z));
        light = LightTexture.pack(Math.max(11, LightTexture.block(light)), LightTexture.sky(light));
        pen.cube(x - 1, y, z - 1, 2, 0.12, 2, 0x26282C, light);
        pen.cube(x - 0.85, y + 0.12, z - 0.85, 1.7, 0.1, 1.7, 0x3A3D42, light);
        Organ organ = OrganItem.organ(nest.organs.getStackInSlot(chamber));
        if (organ == null) {
            float wait = 0.3f + 0.3f * Mth.sin(pen.time * 0.05f + chamber);
            pen.cube(x - 0.9, y + 0.1, z - 0.9, 1.8, 0.05, 1.8, Parts.mix(DIM, pen.style.blood, wait), GLOW);
            return;
        }
        pen.cube(x - 0.9, y + 0.1, z - 0.9, 1.8, 0.05, 1.8, Parts.mix(0x20140F, organ.glow, 0.9f), GLOW);
        pen.vein(x, y + 2.35, z, 0, 1, 0, 1.6, 0.2);
        organ(nest, chamber, organ, x, y, z, light, pen);
    }

    private static void organ(NestBlockEntity nest, int chamber, Organ organ, double cx, double cy, double cz, int light, Pen pen) {
        int level = OrganItem.level(nest.organs.getStackInSlot(chamber));
        boolean working = nest.working(chamber) || organ == Organ.HEART && pen.awake;
        float phase = pen.time + chamber * 7;
        float x = 1;
        float y = 1;
        float turn = 0;
        float bright = working ? 0.75f + 0.25f * Mth.sin(phase * 0.25f) : 0.5f;
        switch (organ) {
            case HEART -> {
                float beat = (pen.time % (working ? 32 : 60)) / 32;
                float thump = bump(beat, 0.08f) + 0.7f * bump(beat, 0.3f);
                x = y = 1.1f + 0.11f * thump;
                bright = 0.6f + 0.4f * thump;
            }
            case STOMACH -> {
                y = 1 + (working ? 0.08f : 0.02f) * Mth.sin(phase * 0.3f);
                x = 2 - y;
                turn = working ? 5 * Mth.sin(phase * 0.21f) : 0;
            }
            case EMBER -> bright = working ? 0.7f + 0.3f * Mth.sin(phase * 0.9f) * Mth.sin(phase * 0.37f) : 0.25f;
            case GALL, FAT -> {
                y = 1 + 0.04f * Mth.sin(phase * 0.12f);
                x = 1 - 0.03f * Mth.sin(phase * 0.12f);
            }
            case LIVER -> x = 1 + (working ? 0.05f : 0.015f) * Mth.sin(phase * 0.18f);
            case KIDNEY -> turn = working ? 4 * Mth.sin(phase * 0.4f) : 0;
            case MARROW -> turn = working ? phase * 3 % 360 : 0;
            case LUNG -> {
                // Ein tiefer Atemzug: breit und wieder schmal.
                float air = Mth.sin(phase * (working ? 0.14f : 0.05f));
                x = 1 + (working ? 0.12f : 0.05f) * air;
                y = 1 + 0.04f * air;
                bright = 0.55f + 0.35f * air;
            }
            case ACID -> {
                y = 1 + 0.03f * Mth.sin(phase * 0.2f);
                bright = working ? 0.75f + 0.25f * Mth.sin(phase * 0.45f) * Mth.sin(phase * 0.17f) : 0.4f;
            }
            case ARMS -> {
                // Greifen: hin und her drehen und dabei kurz zupacken
                turn = (working ? 40 : 6) * Mth.sin(phase * (working ? 0.16f : 0.03f));
                y = 1 + (working ? 0.07f : 0.01f) * Mth.sin(phase * 0.5f);
                bright = working ? 0.75f + 0.25f * Mth.sin(phase * 0.5f) : 0.4f;
            }
            case NERVE -> bright = working ? (Mth.sin(phase * 0.7f) + Mth.sin(phase * 1.13f) > 0.6f ? 1 : 0.45f) : 0.2f;
        }
        float size = 1.85f + 0.07f * level;
        PoseStack pose = pen.pose;
        pose.pushPose();
        pose.translate(cx, cy + 1.42, cz);
        pose.mulPose(organ == Organ.MARROW || organ == Organ.ARMS ? Axis.YP.rotationDegrees(turn) : Axis.ZP.rotationDegrees(turn));
        pose.scale(x * size, y * size, x * size);
        pose.translate(-0.5, -0.5, -0.5);
        Parts.draw(Parts.ORGAN[organ.ordinal()], pose, pen.buffers, light);
        int glow = level == 1 ? organ.glow : Parts.mix(organ.glow, 0xFFFFFF, 0.12f * level);
        Parts.glow(Parts.ORGAN_GLOW[organ.ordinal()], pose, pen.buffers, Parts.mix(0x20140F, glow, bright));
        pose.popPose();
    }

    private static float bump(float t, float at) {
        return (float) Math.exp(-Math.pow((t - at) / 0.055, 2));
    }

    // ---------------------------------------------------------------- Gesicht

    private static void face(NestBlockEntity nest, View view, Body body, Pen pen) {
        Level level = nest.getLevel();
        boolean hut = nest.stage() == 1;
        int floor = hut ? 0 : Plan.PITCH;
        float passed = Mth.clamp(pen.time - view.last, 0, 5);
        view.last = pen.time;
        float ease = 1 - (float) Math.pow(0.86, passed);
        // Die Augen folgen dem Spieler, solange er vor dem Haus steht.
        float lookX = 0.5f * Mth.sin(pen.time * 0.013f);
        float lookY = 0.3f * Mth.sin(pen.time * 0.021f);
        var player = Minecraft.getInstance().player;
        boolean near = false;
        if (player != null) {
            Vec3 to = player.getEyePosition().subtract(Vec3.atCenterOf(body.at(8, floor + 3, 0)));
            double out = -(to.x * body.facing().getStepX() + to.z * body.facing().getStepZ());
            var right = body.facing().getClockWise();
            near = out > 0 && to.lengthSqr() < 32 * 32;
            if (near) {
                double reach = Math.max(3, out);
                lookX = (float) Mth.clamp((to.x * right.getStepX() + to.z * right.getStepZ()) / reach, -1, 1);
                lookY = (float) Mth.clamp(to.y / reach, -1, 1);
            }
        }
        view.lookX += (lookX - view.lookX) * ease;
        view.lookY += (lookY - view.lookY) * ease;
        view.sleep += ((pen.awake || near ? 0 : 1) - view.sleep) * ease * 0.3f;

        // Die Wangen heben und senken sich beim Atmen.
        double breath = 0.09 + 0.06 * Mth.sin(pen.time * (pen.awake ? 0.07f : 0.035f));
        for (int side = 0; side < 2; side++) {
            double x = side * 10;
            int light = LevelRenderer.getLightColor(level, body.at(side * 10 + 3, floor + 2, -1));
            int skin = hut ? pen.style.ground : pen.style.upper;
            pen.cube(x + 0.75, floor + 1.2, 1, 4.5, 3.6, breath, skin, light);
            eye(x + 3, floor + 3, 1 + breath, hut ? 0.95 : 1.2, view, light, pen, hut);
        }
        mouth(nest, body, pen);
        veins(nest.stage(), floor, pen);
    }

    private static void eye(double x, double y, double z, double s, View view, int light, Pen pen, boolean hut) {
        boolean blink = pen.time % 97 < 4 || pen.time % 233 < 4;
        double open = blink ? 0 : 1 - view.sleep;
        pen.disc(x, y, z, 1.72 * s, 1.42 * s, hut ? 0x9A9DA3 : INK, light, -1);
        pen.disc(x, y, z + 0.05, 1.5 * s, 1.2 * s, 0xE9EAEC, light, -1);
        double px = x + view.lookX * 0.55 * s;
        double py = y - 0.08 * s + view.lookY * 0.24 * s;
        if (open > 0.1) {
            pen.disc(px, py, z + 0.09, 0.86 * s, 0.86 * s, pen.awake ? 0xF0A030 : 0xB87C30, GLOW, -1);
            pen.disc(px, py, z + 0.11, 0.62 * s, 0.62 * s, pen.awake ? 0xFFC860 : 0xD09A48, GLOW, -1);
            pen.disc(px, py, z + 0.13, 0.4 * s, 0.46 * s, 0x0C0C0E, light, -1);
            pen.cube(px + 0.14 * s, py + 0.14 * s, z + 0.15, 0.25 * s, 0.25 * s, 0.1, 0xFFFFFF, GLOW);
        }
        // Das Lid hängt immer ein wenig und fällt beim Blinzeln und Schlafen ganz herunter.
        double edge = Mth.lerp(open, -1, 0.62);
        pen.disc(x, y, z + 0.15, 1.56 * s, 1.26 * s, INK, light, edge);
        pen.disc(x, y + 0.13, z + 0.17, 1.5 * s, 1.2 * s, Parts.mix(hut ? pen.style.ground : pen.style.upper, hut ? 0xFFFFFF : 0x202228, 0.22f), light, Math.max(-0.9, edge));
    }

    private static void mouth(NestBlockEntity nest, Body body, Pen pen) {
        Level level = nest.getLevel();
        int light = LevelRenderer.getLightColor(level, body.at(8, 2, -1));
        int under = LevelRenderer.getLightColor(level, body.at(8, 1, 0));
        pen.cube(5.7, 1, 1, 0.3, 3.3, 0.35, INK, light);
        pen.cube(10, 1, 1, 0.3, 3.3, 0.35, INK, light);
        pen.cube(5.7, 4, 1, 4.6, 0.35, 0.5, INK, light);
        float bite = (level.getGameTime() - nest.bitAt) / 14f;
        double chew = bite >= 0 && bite < 1 ? 0.7 * Math.abs(Mth.sin(bite * Mth.TWO_PI)) : 0.03 * Mth.sin(pen.time * 0.05f);
        double[] teeth = {0.6, 0.38, 0.32, 0.32, 0.38, 0.6};
        for (int i = 0; i < teeth.length; i++) {
            pen.cube(6.32 + i * 0.57, 4 - teeth[i] - chew, 1.05, 0.46, teeth[i] + chew, 0.28, 0xF4F1E8, light);
        }
        // Die Zunge liegt im Flur und hängt über die Stufen.
        pen.cube(6.6, 1.01, -0.45, 2.8, 0.07, 1.47, 0xB23A44, under);
        pen.cube(6.6, 1.01, 1, 2.8, 0.07, 0.52, 0xB23A44, light);
        pen.cube(6.6, 0.5, 1.5, 2.8, 0.55, 0.07, 0xB23A44, light);
        pen.cube(6.6, 0.51, 1.5, 2.8, 0.07, 0.56, 0xB23A44, light);
        pen.cube(6.8, 0.12, 2, 2.4, 0.45, 0.07, 0xA8323C, light);
    }

    private static void veins(int stage, int floor, Pen pen) {
        double z = 1.03;
        pen.vein(-0.9, Plan.PITCH + 0.5, 3.02, 1, 0, 0, 17.8, 0.12);
        for (int side = -1; side <= 1; side += 2) {
            double m = 8;
            pen.vein(m + side * 2.65, 1, z, 0, 1, 0, 4, 0.16);
            pen.vein(side > 0 ? m + 2.65 : m - 3.55, 2.6, z, 1, 0, 0, 0.9, 0.1);
            pen.vein(m + side * 7.6, floor + 1, z, 0, 1, 0, 4, 0.14);
            if (stage > 1) {
                pen.vein(m + side * 2.45, 6, z, 0, 1, 0, 4, 0.16);
                double a = side > 0 ? m + 2.45 : m - 3.65;
                pen.vein(a, 6.3, z, 1, 0, 0, 1.2, 0.12);
                pen.vein(a, 9.75, z, 1, 0, 0, 1.2, 0.12);
            }
        }
    }

    @Override
    public boolean shouldRenderOffScreen(NestBlockEntity nest) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public AABB getRenderBoundingBox(NestBlockEntity nest) {
        return nest.body().bounds();
    }

    /** Der Umriss des Platzes in der Mitte eines Raums. */
    static AABB chamberBox(Body body, int chamber) {
        int x = WorkMath.column(chamber) * Plan.PITCH + 2;
        int y = WorkMath.floor(chamber) * Plan.PITCH + 1;
        int d = WorkMath.row(chamber) * Plan.PITCH + 2;
        BlockPos a = body.at(x, y, d);
        return AABB.encapsulatingFullBlocks(a, body.at(x + 1, y + 1, d + 1));
    }
}
