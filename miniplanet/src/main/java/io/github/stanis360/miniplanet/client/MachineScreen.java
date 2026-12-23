package io.github.stanis360.miniplanet.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.miniplanet.block.AnchorBlockEntity;
import io.github.stanis360.miniplanet.block.MachineBlockEntity;
import io.github.stanis360.miniplanet.block.OrbitBlockEntity;
import io.github.stanis360.miniplanet.block.ShellBlockEntity;
import io.github.stanis360.miniplanet.block.StarBlockEntity;
import io.github.stanis360.miniplanet.item.MoonData;
import io.github.stanis360.miniplanet.item.MoonItem;
import io.github.stanis360.miniplanet.item.PlanetData;
import io.github.stanis360.miniplanet.logic.OrbitMath;
import io.github.stanis360.miniplanet.menu.MachineMenu;
import java.util.List;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Anzeige für Orbitstation, Schalensteuerung und Sonnenwiege. */
public final class MachineScreen extends PanelScreen<MachineMenu> {
    private static final int VIEW_X = 9;
    private static final int VIEW_Y = 20;
    private static final int VIEW_SIZE = 60;
    private static final int[] MOON_COLORS = {0xFF9CCBFF, 0xFFFF7A3C, 0xFF7DC45A, 0xFFB98CFF};

    private final MachineBlockEntity machine;

    public MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, MachineMenu.WIDTH, MachineMenu.HEIGHT);
        machine = menu.machine;
    }

    @Override
    protected void init() {
        super.init();
        if (machine instanceof ShellBlockEntity shell) {
            addRenderableWidget(new SettingSlider(leftPos + 9, topPos + 83, 194, "gui.miniplanet.shell.closed", shell.closed(), v -> v));
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        renderPanel(g);
        int x = leftPos + VIEW_X;
        int y = topPos + VIEW_Y;
        sky(g, x, y, VIEW_SIZE);
        switch (machine) {
            case OrbitBlockEntity orbit -> renderOrbit(g, orbit, x, y);
            case ShellBlockEntity shell -> renderShell(g, shell, x, y);
            case StarBlockEntity star -> renderStar(g, star, x, y);
            default -> { }
        }
    }

    private static double angle(double periodSeconds, double offset) {
        return Util.getMillis() / 1000.0 / periodSeconds * Math.PI * 2 + offset;
    }

    /** Zeichnet einen Himmelskörper auf einer waagerechten Bahn, er verschwindet hinter der Mitte. */
    private static void circling(PoseStack pose, MultiBufferSource buffers, VoxelBall.Mesh mesh, double angle, float distance, float size) {
        pose.pushPose();
        pose.translate(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
        spinning(pose, buffers, mesh, size);
        pose.popPose();
    }

    private static void spinning(PoseStack pose, MultiBufferSource buffers, VoxelBall.Mesh mesh, float size) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotation((float) angle(24, 0)));
        VoxelBall.draw(pose, buffers, mesh, size, STAGE_LIGHT, 0.35f, 0xFFFFFF, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    private static VoxelBall.Mesh planetOf(MachineBlockEntity machine, @Nullable BlockPos anchorPos) {
        boolean known = machine.getLevel() != null && anchorPos != null;
        return known && machine.getLevel().getBlockEntity(anchorPos) instanceof AnchorBlockEntity anchor
                ? Landscapes.planet(Landscapes.climate(anchor.grownHeat(), anchor.grownPressure()))
                : Landscapes.planet(Landscapes.Climate.EARTH);
    }

    private void status(GuiGraphics g, int y, String key, boolean good) {
        g.drawString(font, Component.translatable("gui.miniplanet." + key.toLowerCase(Locale.ROOT)), leftPos + BAR_X, topPos + y, good ? GOOD : WARN, false);
    }

    private void line(GuiGraphics g, int y, Component text, int color) {
        g.drawString(font, text, leftPos + BAR_X, topPos + y, color, false);
    }

    // ---------------------------------------------------------------- Orbitstation

    private void renderOrbit(GuiGraphics g, OrbitBlockEntity orbit, int x, int y) {
        int segments = orbit.items().getStackInSlot(OrbitBlockEntity.RING_SLOT).getCount();
        stage(g, x, y, VIEW_SIZE, 1.3f, (pose, buffers) -> {
            spinning(pose, buffers, planetOf(orbit, orbit.anchorPos()), 7.5f);
            for (int i = 0; i < OrbitBlockEntity.MOONS; i++) {
                ItemStack stack = orbit.moon(i);
                if (!stack.isEmpty()) {
                    circling(pose, buffers, Landscapes.moon(OrbitBlockEntity.type(stack)), angle(9 + 3 * i, i * Math.PI / 2), 16 + i * 2, 1.9f + 0.3f * MoonItem.data(stack).level());
                }
            }
            float full = segments / (float) OrbitMath.MAX_RING_SEGMENTS;
            pose.mulPose(Axis.ZP.rotationDegrees(-16));
            for (int i = 0; i + 1 < OrbitRenderer.DUST.length; i++) {
                Glow.band(pose, buffers, GlowTypes.HAZE, OrbitRenderer.DUST[i][0], OrbitRenderer.DUST[i + 1][0],
                        Glow.argb(OrbitRenderer.DUST[i][1] * full * 1.6f, OrbitRenderer.DUST_COLORS[i]),
                        Glow.argb(OrbitRenderer.DUST[i + 1][1] * full * 1.6f, OrbitRenderer.DUST_COLORS[i + 1]), false);
            }
        });
        for (int i = 0; i < OrbitBlockEntity.MOONS; i++) {
            ItemStack stack = orbit.moon(i);
            if (stack.isEmpty()) {
                line(g, 20 + i * 11, Component.translatable("gui.miniplanet.orbit.empty"), SLOT_EDGE);
                continue;
            }
            MoonData data = MoonItem.data(stack);
            int color = MOON_COLORS[OrbitBlockEntity.type(stack).ordinal()];
            Component progress = data.level() >= OrbitMath.MAX_MOON_LEVEL
                    ? Component.translatable("gui.miniplanet.orbit.max", stack.getHoverName())
                    : Component.translatable("gui.miniplanet.orbit.moon", stack.getHoverName(), data.level(),
                            100L * data.fed() / OrbitMath.moonGrowthCost(data.level()));
            line(g, 20 + i * 11, progress, color);
        }
        line(g, 65, Component.translatable("gui.miniplanet.orbit.ring", segments, OrbitMath.MAX_RING_SEGMENTS), TEXT);
        line(g, 76, Component.translatable("gui.miniplanet.stored", number(orbit.storedCount())), TEXT);
        status(g, 88, "orbit.status." + orbit.status(), orbit.status() == OrbitBlockEntity.Status.ORBITING);
    }

    // ---------------------------------------------------------------- Planetenschale

    private void renderShell(GuiGraphics g, ShellBlockEntity shell, int x, int y) {
        boolean hot = shell.status() == ShellBlockEntity.Status.OVERHEATED;
        stage(g, x, y, VIEW_SIZE, 2, (pose, buffers) -> {
            spinning(pose, buffers, planetOf(shell, shell.anchorPos()), 7.5f);
            pose.mulPose(Axis.YP.rotation((float) angle(40, 0)));
            ShellRenderer.drawPlates(pose, buffers, shell, 7.5f + ShellRenderer.GAP, STAGE_LIGHT);
        });
        bar(g, 20, Component.translatable("gui.miniplanet.shell.power", number(shell.perTick())),
                shell.energy() / (double) ShellBlockEntity.CAPACITY, 0xFFFFD65C);
        double heat = shell.temperature();
        bar(g, 34, Component.translatable("gui.miniplanet.shell.heat", (int) heat), heat / 110, hot ? 0xFFE0303A : heat > 50 ? 0xFFFF9A3C : 0xFF4B9CE0);
        double open = 1 - OrbitMath.shellCover(shell.plates(), shell.closed());
        bar(g, 48, Component.translatable("gui.miniplanet.shell.open", (int) Math.round(open * 100)), open, 0xFFFF5A3C);
        if (shell.getLevel() != null && shell.anchorPos() != null
                && shell.getLevel().getBlockEntity(shell.anchorPos()) instanceof AnchorBlockEntity anchor) {
            line(g, 63, Component.translatable("gui.miniplanet.shell.planet_heat", Math.round(anchor.grownHeat())), MUTED);
        }
        status(g, 73, "shell.status." + shell.status(), shell.status() == ShellBlockEntity.Status.RUNNING);
    }

    // ---------------------------------------------------------------- Sonnenwiege

    private void renderStar(GuiGraphics g, StarBlockEntity star, int x, int y) {
        double lit = star.ignition();
        List<PlanetData> planets = star.planets();
        stage(g, x, y, VIEW_SIZE, 1.1f, (pose, buffers) -> {
            VoxelBall.draw(pose, buffers, Landscapes.sun(), 2 + 4 * (float) lit, null, 1, StarRenderer.fire((float) lit), LightTexture.FULL_BRIGHT);
            for (int i = 0; i < planets.size(); i++) {
                float distance = 9.5f + i * 3.1f;
                Glow.band(pose, buffers, GlowTypes.HAZE, distance - 0.2f, distance + 0.2f, 0x60FFE2B0, 0x60FFE2B0, false);
                circling(pose, buffers, Landscapes.planet(Landscapes.climate(planets.get(i))), angle(7 + 4 * i, i * 1.7), distance, 1.9f);
            }
        });
        bar(g, 20, Component.translatable("gui.miniplanet.mass", number(star.mass()), number(StarBlockEntity.MASS_CAPACITY)),
                star.mass() / (double) StarBlockEntity.MASS_CAPACITY, 0xFFB98A5A);
        if (lit < 1) {
            bar(g, 37, Component.translatable("gui.miniplanet.star.ignition", (int) (lit * 100)), lit, 0xFFFFB13B);
        } else {
            double perSecond = planets.stream()
                    .mapToDouble(p -> OrbitMath.starBlocksPerSecond(p.nova(), p.richness(), p.tier(), star.speedUpgrades())).sum();
            line(g, 37, Component.translatable("gui.miniplanet.star.rate", number(Math.round(perSecond))), TEXT);
        }
        line(g, 54, Component.translatable("gui.miniplanet.star.planets", planets.size(), OrbitMath.STAR_PLANETS), TEXT);
        line(g, 66, Component.translatable("gui.miniplanet.stored", number(star.storedCount())), TEXT);
        status(g, 84, "star.status." + star.status(), star.status() == StarBlockEntity.Status.SHINING);
    }

    @Override
    protected String slotHint(int slot) {
        return switch (machine) {
            case OrbitBlockEntity o -> slot == OrbitBlockEntity.RING_SLOT ? "gui.miniplanet.slot.ring" : "gui.miniplanet.slot.moon";
            case ShellBlockEntity s -> slot == ShellBlockEntity.COOLER_SLOT ? "gui.miniplanet.slot.cooler" : "gui.miniplanet.slot.plate" + slot;
            case StarBlockEntity s -> slot < StarBlockEntity.FEED_SLOTS ? "gui.miniplanet.slot.feed"
                    : slot == StarBlockEntity.SPEED_SLOT ? "gui.miniplanet.slot.star_speed" : "gui.miniplanet.slot.planet";
            default -> null;
        };
    }
}
