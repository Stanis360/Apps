package io.github.stanis360.miniplanet.client;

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
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Anzeige für Orbitstation, Schalensteuerung und Sonnenwiege. */
public final class MachineScreen extends PanelScreen<MachineMenu> {
    private static final int VIEW_X = 9;
    private static final int VIEW_Y = 20;
    private static final int VIEW_SIZE = 60;
    private static final int[] MOON_COLORS = {0xFF9CCBFF, 0xFFFF7A3C, 0xFF7DC45A, 0xFFB98CFF};
    private static final int[] PLATE_COLORS = {0xFFD9774A, 0xFFF2C84B, 0xFF6BE6E0, 0xFFFFF1B8};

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

    private static void ball(GuiGraphics g, double cx, double cy, double radius, int color) {
        for (int py = (int) Math.floor(-radius); py <= radius; py++) {
            for (int px = (int) Math.floor(-radius); px <= radius; px++) {
                if (px * px + py * py <= radius * radius + 0.5) {
                    float shade = 1 - (px + py + (float) radius) / (float) (radius * 6);
                    int x = (int) cx + px;
                    int y = (int) cy + py;
                    g.fill(x, y, x + 1, y + 1, 0xFF000000 | mix(color, color, 0, shade));
                }
            }
        }
    }

    private void status(GuiGraphics g, int y, String key, boolean good) {
        g.drawString(font, Component.translatable("gui.miniplanet." + key.toLowerCase(Locale.ROOT)), leftPos + BAR_X, topPos + y, good ? GOOD : WARN, false);
    }

    private void line(GuiGraphics g, int y, Component text, int color) {
        g.drawString(font, text, leftPos + BAR_X, topPos + y, color, false);
    }

    // ---------------------------------------------------------------- Orbitstation

    private void renderOrbit(GuiGraphics g, OrbitBlockEntity orbit, int x, int y) {
        double cx = x + VIEW_SIZE / 2.0;
        double cy = y + VIEW_SIZE / 2.0;
        int segments = orbit.items().getStackInSlot(OrbitBlockEntity.RING_SLOT).getCount();
        for (int i = 0; i < segments * 4; i++) {
            double a = angle(30, i * Math.PI * 2 / (segments * 4));
            int px = (int) (cx + Math.cos(a) * 16);
            int py = (int) (cy + Math.sin(a) * 6);
            g.fill(px, py, px + 1, py + 1, 0xFFBFB6A0);
        }
        ball(g, cx, cy, 9, 0xFF6E8B4E);
        for (int i = 0; i < OrbitBlockEntity.MOONS; i++) {
            ItemStack stack = orbit.moon(i);
            if (stack.isEmpty()) {
                line(g, 20 + i * 11, Component.translatable("gui.miniplanet.orbit.empty"), SLOT_EDGE);
                continue;
            }
            MoonData data = MoonItem.data(stack);
            int color = MOON_COLORS[OrbitBlockEntity.type(stack).ordinal()];
            double a = angle(6 + 2 * i, i * Math.PI / 2);
            ball(g, cx + Math.cos(a) * 23, cy + Math.sin(a) * 23, 1 + data.level() * 0.6, color);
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
        double cx = x + VIEW_SIZE / 2.0;
        double cy = y + VIEW_SIZE / 2.0;
        ball(g, cx, cy, 12, 0xFF6E8B4E);
        int[] counts = shell.plateCounts();
        int index = 0;
        boolean hot = shell.status() == ShellBlockEntity.Status.OVERHEATED;
        for (int sort = 0; sort < counts.length; sort++) {
            for (int i = 0; i < counts[sort] && index < OrbitMath.SHELL_PLATES; i++, index++) {
                double a = Math.PI / 2 + (index % 2 == 0 ? 1 : -1) * (index / 2 + 0.5) * Math.PI * 2 / OrbitMath.SHELL_PLATES;
                double r = 18 + (100 - shell.closed()) * 0.07;
                int px = (int) (cx + Math.cos(a) * r);
                int py = (int) (cy + Math.sin(a) * r);
                g.fill(px, py, px + 2, py + 2, hot ? 0xFFFF5A3C : PLATE_COLORS[sort]);
            }
        }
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
        double cx = x + VIEW_SIZE / 2.0;
        double cy = y + VIEW_SIZE / 2.0;
        double lit = star.ignition();
        ball(g, cx, cy, 2 + 6 * lit, 0xFF000000 | mix(0x6B3A2A, 0xFFD54A, (float) lit, 1));
        List<PlanetData> planets = star.planets();
        for (int i = 0; i < planets.size(); i++) {
            double a = angle(4 + 3 * i, i * 1.7);
            double r = 11 + i * 3.2;
            ball(g, cx + Math.cos(a) * r, cy + Math.sin(a) * r, 1.6, 0xFF000000 | mix(0x5FA8E0, 0xD9502B, planets.get(i).heat() / 100f, 1));
        }
        bar(g, 20, Component.translatable("gui.miniplanet.mass", number(star.mass()), number(StarBlockEntity.MASS_CAPACITY)),
                star.mass() / (double) StarBlockEntity.MASS_CAPACITY, 0xFFB98A5A);
        if (lit < 1) {
            bar(g, 37, Component.translatable("gui.miniplanet.star.ignition", (int) (lit * 100)), lit, 0xFFFFB13B);
        } else {
            double perSecond = planets.stream()
                    .mapToDouble(p -> OrbitMath.starBlocksPerSecond(p.nova(), p.richness(), star.speedUpgrades())).sum();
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
