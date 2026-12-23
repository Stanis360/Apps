package io.github.stanis360.inselfang.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import io.github.stanis360.inselfang.Inselfang;
import io.github.stanis360.inselfang.ModContent;
import io.github.stanis360.inselfang.block.Candidate;
import io.github.stanis360.inselfang.block.Docked;
import io.github.stanis360.inselfang.block.Haul;
import io.github.stanis360.inselfang.block.WinchBlockEntity;
import io.github.stanis360.inselfang.block.WinchIndex;
import io.github.stanis360.inselfang.data.IslandYields;
import io.github.stanis360.inselfang.data.Logbook;
import io.github.stanis360.inselfang.island.Island;
import io.github.stanis360.inselfang.island.IslandKind;
import io.github.stanis360.inselfang.item.UpgradeType;
import io.github.stanis360.inselfang.logic.FangMath;
import io.github.stanis360.inselfang.logic.Rarity;
import io.github.stanis360.inselfang.menu.WinchMenu;
import io.github.stanis360.inselfang.net.HookPayload;
import io.github.stanis360.inselfang.net.LogbookPayload;
import io.github.stanis360.inselfang.net.StoreClickPayload;
import io.github.stanis360.inselfang.net.StorePayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

public final class WinchScreen extends AbstractContainerScreen<WinchMenu> {
    private static final ResourceLocation SKY = Inselfang.id("textures/gui/sky.png");
    private static final int BACKGROUND = 0xFF22303F;
    private static final int PANEL = 0xFF162230;
    private static final int BORDER = 0xFFD9A45B;
    private static final int SLOT = 0xFF0F1924;
    private static final int EDGE = 0xFF45596E;
    private static final int TEXT = 0xFFF3EBDD;
    private static final int MUTED = 0xFFA4B7C9;
    private static final int BRASS = 0xFFFFD28A;
    private static final int GOOD = 0xFF9BE58A;
    private static final int WARN = 0xFFFF9A7A;
    private static final int ENERGY = 0xFFFFC53D;

    private static final int AREA_X = 8;
    private static final int AREA_Y = 35;
    private static final int AREA_WIDTH = 304;
    private static final int AREA_HEIGHT = 110;
    private static final int TAB_Y = 19;
    private static final int COLUMNS = 16;
    private static final int ROWS = 6;
    private static final int RIGHT_X = 246;
    private static final int RIGHT_WIDTH = 66;
    private static final String[] TABS = {"sky", "island", "store", "berth", "book"};
    private static final int TAB_WIDTH = AREA_WIDTH / TABS.length;
    private static final long PREVIEW_SEED = 11;

    /** Zuletzt offener Reiter, damit man nicht jedes Mal neu suchen muss. */
    private static int tab;

    private record Button(int id, int x, int y, int width, String key, Component text, boolean active) {}

    private final WinchBlockEntity winch;
    private final ItemStack[] ghosts;
    private final List<Button> buttons = new ArrayList<>();
    private List<Component> tooltip = List.of();
    private int scroll;
    /** Zeitpunkt des ersten Klicks auf „Zerlegen“, erst der zweite zählt. */
    private long releaseAsked;

    public WinchScreen(WinchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        winch = menu.winch;
        imageWidth = WinchMenu.WIDTH;
        imageHeight = WinchMenu.HEIGHT;
        ghosts = new ItemStack[] {ModContent.DRUMS.getFirst().toStack(), ModContent.MOTOR.toStack(), ModContent.LENS.toStack(), ModContent.HARVEST.toStack(),
                ModContent.HOOKS.toStack(), ModContent.AUTOPILOT.toStack(), new ItemStack(Items.WHEAT)};
    }

    static void showTab(int index) {
        tab = index;
    }

    // ---------------------------------------------------------------- Rahmen

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        buttons.clear();
        tooltip = List.of();
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, BORDER);
        g.fill(leftPos + 1, topPos + 1, leftPos + imageWidth - 1, topPos + imageHeight - 1, BACKGROUND);
        for (int i = 0; i < TABS.length; i++) {
            int x = leftPos + AREA_X + i * TAB_WIDTH;
            boolean hover = inside(mouseX, mouseY, x, topPos + TAB_Y, TAB_WIDTH - 2, 14);
            g.fill(x, topPos + TAB_Y, x + TAB_WIDTH - 2, topPos + TAB_Y + 14, tab == i ? BORDER : hover ? 0xFF5B7188 : 0xFF33475B);
            Component text = Component.translatable("gui.inselfang.tab." + TABS[i]);
            g.drawString(font, text, x + (TAB_WIDTH - 2 - font.width(text)) / 2, topPos + TAB_Y + 3, tab == i ? 0xFF22170A : TEXT, false);
        }
        g.fill(leftPos + AREA_X - 1, topPos + AREA_Y - 1, leftPos + AREA_X + AREA_WIDTH + 1, topPos + AREA_Y + AREA_HEIGHT + 1, EDGE);
        g.fill(leftPos + AREA_X, topPos + AREA_Y, leftPos + AREA_X + AREA_WIDTH, topPos + AREA_Y + AREA_HEIGHT, PANEL);
        for (Slot slot : menu.slots) {
            slot(g, slot);
        }
        rightColumn(g, mouseX, mouseY);
        float time = (Util.getMillis() % 3_600_000) / 50f;
        switch (tab) {
            case 0 -> skyTab(g, mouseX, mouseY, time, partialTick);
            case 1 -> islandTab(g, mouseX, mouseY, time);
            case 2 -> storeTab(g, mouseX, mouseY);
            case 3 -> berthTab(g, mouseX, mouseY);
            default -> bookTab(g, mouseX, mouseY, time);
        }
        for (Button button : buttons) {
            boolean hover = inside(mouseX, mouseY, button.x, button.y, button.width, 14);
            g.fill(button.x, button.y, button.x + button.width, button.y + 14, !button.active ? EDGE : hover ? 0xFFFFE2B4 : BORDER);
            g.fill(button.x + 1, button.y + 1, button.x + button.width - 1, button.y + 13, !button.active ? PANEL : hover ? 0xFF5B4728 : 0xFF3D3222);
            g.drawString(font, button.text, button.x + (button.width - font.width(button.text)) / 2 + 1, button.y + 3, button.active ? TEXT : MUTED, false);
            if (hover && button.key != null) {
                tooltip = wrap("gui.inselfang." + button.key + ".hint");
            }
        }
    }

    private void slot(GuiGraphics g, Slot slot) {
        int x = leftPos + slot.x;
        int y = topPos + slot.y;
        g.fill(x - 1, y - 1, x + 17, y + 17, slot.index < WinchBlockEntity.SLOTS ? 0xFF8A6D42 : EDGE);
        g.fill(x, y, x + 16, y + 16, SLOT);
        if (slot.index < ghosts.length && !slot.hasItem()) {
            g.renderFakeItem(ghosts[slot.index], x, y);
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.fill(x, y, x + 16, y + 16, 0xC00F1924);
            g.pose().popPose();
        }
    }

    private void rightColumn(GuiGraphics g, int mouseX, int mouseY) {
        int x = leftPos + RIGHT_X;
        int y = topPos + WinchMenu.INVENTORY_Y - 1;
        // Rechtsbündig, weil Sortier-Mods ihren Knopf neben die erste Inventarreihe setzen.
        String energy = number(winch.energy()).replace(" ", "") + " FE";
        g.drawString(font, energy, x + RIGHT_WIDTH - font.width(energy), y, winch.energy() > 0 ? ENERGY : MUTED, false);
        bar(g, x, y + 10, RIGHT_WIDTH, winch.energy() / (double) winch.energyCapacity(), ENERGY);
        if (inside(mouseX, mouseY, x, y, RIGHT_WIDTH, 15)) {
            tooltip = new ArrayList<>(List.of(Component.translatable("gui.inselfang.energy", number(winch.energy()), number(winch.energyCapacity()))));
            tooltip.addAll(wrap("gui.inselfang.energy.hint"));
        }
        buttons.add(new Button(WinchMenu.BUTTON_AUTO_OUTPUT, x, y + 20, RIGHT_WIDTH, "auto_output",
                Component.translatable("gui.inselfang.auto_output." + (winch.autoOutput() ? "on" : "off")), true));
        boolean pilot = winch.upgrades(UpgradeType.AUTOPILOT) > 0;
        g.drawString(font, Component.translatable("gui.inselfang.autopilot"), x, y + 40, pilot ? BRASS : MUTED, false);
        buttons.add(new Button(WinchMenu.BUTTON_AUTOPILOT, x, y + 50, RIGHT_WIDTH, pilot ? "autopilot" : "autopilot_missing",
                Component.translatable("gui.inselfang.autopilot." + winch.auto().name().toLowerCase(Locale.ROOT)), pilot));
        // Lockstoff erklärt sich neben seinem Platz.
        g.drawString(font, Component.translatable("gui.inselfang.lure"), leftPos + WinchMenu.UPGRADE_X + 20, topPos + WinchMenu.INVENTORY_Y + 62, MUTED, false);
    }

    /** Insel in 3D, langsam drehend. */
    private void island(GuiGraphics g, Island island, float x, float y, float size, float angle) {
        IslandMesh mesh = IslandMesh.get(island, Direction.NORTH);
        if (mesh == null) {
            return;
        }
        g.flush();
        float scale = size / (island.radius() * 2.35f);
        g.pose().pushPose();
        g.pose().translate(x, y, 120);
        g.pose().scale(scale, -scale, scale);
        g.pose().mulPose(Axis.XP.rotationDegrees(24));
        g.pose().mulPose(Axis.YP.rotationDegrees(angle));
        RenderSystem.enableDepthTest();
        mesh.draw(g.pose(), true);
        g.pose().popPose();
        Lighting.setupFor3DItems();
        RenderSystem.enableDepthTest();
    }

    private void backdrop(GuiGraphics g, int x, int y, int width, int height, float time) {
        g.enableScissor(x, y, x + width, y + height);
        int offset = (int) (time * 0.15f) % 304;
        g.blit(SKY, x - offset, y, 0, 0, 304, 110, 304, 110);
        g.blit(SKY, x - offset + 304, y, 0, 0, 304, 110, 304, 110);
        g.disableScissor();
    }

    // ---------------------------------------------------------------- Himmel

    private void skyTab(GuiGraphics g, int mouseX, int mouseY, float time, float partialTick) {
        int x = leftPos + AREA_X;
        int y = topPos + AREA_Y;
        backdrop(g, x, y, AREA_WIDTH, AREA_HEIGHT, time);
        Haul haul = winch.haul();
        if (winch.phase() != WinchBlockEntity.Phase.READY) {
            working(g, haul, x, y, time, partialTick);
            return;
        }
        List<Candidate> sky = List.copyOf(winch.candidates());
        int width = AREA_WIDTH / Math.max(3, sky.size());
        long now = winch.getLevel() == null ? 0 : winch.getLevel().getGameTime();
        g.enableScissor(x, y, x + AREA_WIDTH, y + AREA_HEIGHT);
        for (int i = 0; i < sky.size(); i++) {
            Candidate c = sky.get(i);
            int cx = x + i * width;
            boolean hover = inside(mouseX, mouseY, cx, y, width, AREA_HEIGHT);
            boolean heavy = c.island().size() > winch.tier();
            if (hover) {
                g.fill(cx, y, cx + width, y + AREA_HEIGHT, 0x40FFFFFF);
            }
            float size = Math.min(width * 1.02f, 40 + c.island().size() * 9);
            island(g, c.island(), cx + width / 2f, y + 42 + Mth.sin(time * 0.06f + i) * 2, size, time * 0.8f + i * 50);
            int color = 0xFF000000 | c.island().rarity().color;
            g.pose().pushPose();
            g.pose().translate(0, 0, 250);
            g.fill(cx + 1, y + 78, cx + width - 1, y + AREA_HEIGHT - 1, 0xB0142233);
            g.fill(cx + 1, y + 78, cx + width - 1, y + 79, color);
            small(g, c.island().kind().title(), cx + width / 2, y + 82, width - 6, color);
            small(g, Component.translatable("gui.inselfang.size", c.island().size()), cx + width / 2, y + 92, width - 6, heavy ? WARN : TEXT);
            float left = Mth.clamp((c.born() + c.life() - now) / (float) c.life(), 0, 1);
            g.fill(cx + 4, y + AREA_HEIGHT - 5, cx + width - 4, y + AREA_HEIGHT - 3, SLOT);
            g.fill(cx + 4, y + AREA_HEIGHT - 5, cx + 4 + (int) ((width - 8) * left), y + AREA_HEIGHT - 3, color);
            g.pose().popPose();
            if (hover) {
                tooltip = candidateTooltip(c, (int) ((c.born() + c.life() - now) / 20));
            }
        }
        g.disableScissor();
        if (winch.lastProblem() != WinchBlockEntity.Result.OK) {
            note(g, winch.lastProblem().message(), x + AREA_WIDTH / 2, y + 4, WARN);
        } else if (winch.docked() == null) {
            note(g, Component.translatable("gui.inselfang.choose"), x + AREA_WIDTH / 2, y + 4, TEXT);
        }
    }

    private void note(GuiGraphics g, Component text, int centerX, int y, int color) {
        int width = font.width(text);
        g.pose().pushPose();
        g.pose().translate(0, 0, 260);
        g.fill(centerX - width / 2 - 5, y, centerX + width / 2 + 5, y + 12, 0xD0142233);
        g.drawString(font, text, centerX - width / 2, y + 2, color, false);
        g.pose().popPose();
    }

    private void working(GuiGraphics g, Haul haul, int x, int y, float time, float partialTick) {
        String key = switch (winch.phase()) {
            case HAULING -> haul != null && haul.shooting() ? "shooting" : "hauling";
            case BUILDING -> "building";
            default -> "removing";
        };
        double progress = haul == null ? 1 : winch.shownProgress(partialTick);
        if (haul != null) {
            g.enableScissor(x, y, x + AREA_WIDTH, y + AREA_HEIGHT);
            float ix = x + AREA_WIDTH - 50 - (float) progress * 130;
            for (int cx = x + 6; cx < ix - 24; cx += 6) {
                g.fill(cx, y + 44, cx + 4, y + 47, 0xFF8898A8);
                g.fill(cx + 1, y + 45, cx + 3, y + 46, 0xFF3A4654);
            }
            island(g, haul.island, ix, y + 44, 88, 90 + Mth.sin(time * 0.05f) * 12);
            g.disableScissor();
        }
        g.pose().pushPose();
        g.pose().translate(0, 0, 260);
        g.fill(x, y + 88, x + AREA_WIDTH, y + AREA_HEIGHT, 0xD0142233);
        g.drawString(font, Component.translatable("gui.inselfang.phase." + key), x + 6, y + 91, TEXT, false);
        if (haul != null && !haul.shooting() && winch.phase() == WinchBlockEntity.Phase.HAULING && winch.speed() > 0) {
            Component left = Component.translatable(winch.powered() ? "gui.inselfang.seconds" : "gui.inselfang.seconds_slow", Math.max(1, Math.round((1 - progress) / winch.speed() / 20)));
            g.drawString(font, left, x + AREA_WIDTH - 6 - font.width(left), y + 91, winch.powered() ? GOOD : BRASS, false);
        }
        bar(g, x + 6, y + 102, AREA_WIDTH - 12, progress, BRASS);
        g.pose().popPose();
    }

    private List<Component> candidateTooltip(Candidate c, int seconds) {
        List<Component> lines = new ArrayList<>();
        Island island = c.island();
        lines.add(island.kind().title().withStyle(s -> s.withColor(island.rarity().color)));
        lines.add(Component.translatable("gui.inselfang.detail", Component.translatable("gui.inselfang.rarity." + island.rarity().ordinal()), island.size()).withStyle(ChatFormatting.GRAY));
        IslandYields.Yields yields = IslandYields.client(island.kind());
        if (!yields.items().isEmpty()) {
            Component names = yields.items().stream().limit(5).map(y -> (Component) y.item().getDescription())
                    .reduce((a, b) -> Component.empty().append(a).append(", ").append(b)).orElse(Component.empty());
            for (var line : font.getSplitter().splitLines(Component.translatable("gui.inselfang.gives", names), 190, net.minecraft.network.chat.Style.EMPTY)) {
                lines.add(Component.literal(line.getString()).withStyle(ChatFormatting.GRAY));
            }
        }
        lines.add(Component.translatable("gui.inselfang.time_left", seconds / 60, String.format(Locale.ROOT, "%02d", Math.max(0, seconds % 60))).withStyle(ChatFormatting.GRAY));
        lines.add(SkyAim.goalText(winch, c, false).copy().withStyle(ChatFormatting.GOLD));
        if (winch.goalFor(island, false) != Haul.Goal.SALVAGE && island.size() <= winch.tier()) {
            lines.add(Component.translatable("gui.inselfang.goal.right_click").withStyle(ChatFormatting.DARK_GRAY));
        }
        return lines;
    }

    // ---------------------------------------------------------------- Insel

    private void islandTab(GuiGraphics g, int mouseX, int mouseY, float time) {
        int x = leftPos + AREA_X;
        int y = topPos + AREA_Y;
        Docked docked = winch.docked();
        backdrop(g, x, y, 112, AREA_HEIGHT, time);
        if (docked == null) {
            paragraph(g, "gui.inselfang.no_island", x + 122, y + 30, 172);
            return;
        }
        g.enableScissor(x, y, x + 112, y + AREA_HEIGHT);
        island(g, docked.island(Math.max(1, docked.builtSize)), x + 56, y + 58, 116, time * 0.7f);
        g.disableScissor();
        int left = x + 120;
        g.drawString(font, docked.kind.title(), left, y + 5, 0xFF000000 | docked.rarity.color, false);
        Component level = Component.translatable("gui.inselfang.level", docked.level());
        g.drawString(font, level, x + AREA_WIDTH - 6 - font.width(level), y + 5, TEXT, false);
        bar(g, left, y + 16, AREA_WIDTH - 126, FangMath.levelProgress(docked.mass), 0xFF000000 | docked.kind.color);
        if (inside(mouseX, mouseY, left, y + 3, AREA_WIDTH - 126, 17)) {
            tooltip = new ArrayList<>(List.of(Component.translatable("gui.inselfang.mass", number(docked.mass), number(Math.pow(3, docked.level())))));
            tooltip.addAll(wrap("gui.inselfang.mass.hint"));
        }
        if (!docked.claimed) {
            paragraph(g, "gui.inselfang.unclaimed", left, y + 26, AREA_WIDTH - 128);
        } else {
            g.drawString(font, Component.translatable("gui.inselfang.yield", number(winch.yieldRate())), left, y + 25, GOOD, false);
            Component bonus = Component.translatable("gui.inselfang.neighbours", Math.round((FangMath.archipelago(winch.otherKinds()) - 1) * 100));
            g.drawString(font, bonus, left, y + 36, winch.otherKinds() > 0 ? BRASS : MUTED, false);
            if (inside(mouseX, mouseY, left, y + 34, font.width(bonus), 11)) {
                tooltip = wrap("gui.inselfang.neighbours.hint");
            }
            if (winch.fluid() != Fluids.EMPTY) {
                Component tank = Component.translatable("gui.inselfang.fluid", winch.fluid().getFluidType().getDescription(), number(winch.fluidAmount() / 1000.0));
                g.drawString(font, tank, x + AREA_WIDTH - 6 - font.width(tank), y + 36, 0xFF8CC8FF, false);
            }
        }
        IslandYields.Yields yields = IslandYields.client(docked.kind);
        double total = yields.totalWeight(docked.level());
        for (int i = 0; i < Math.min(20, yields.items().size()); i++) {
            IslandYields.Yield yield = yields.items().get(i);
            int ix = left + i % 10 * 18;
            int iy = y + (docked.claimed ? 49 : 58) + i / 10 * 18;
            boolean locked = yield.level() > docked.level();
            g.renderFakeItem(new ItemStack(yield.item()), ix, iy);
            if (locked) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.fill(ix, iy, ix + 16, iy + 16, 0xC0162230);
                g.pose().popPose();
            }
            if (inside(mouseX, mouseY, ix, iy, 16, 16)) {
                tooltip = List.of(yield.item().getDescription(), locked
                        ? Component.translatable("gui.inselfang.from_level", yield.level()).withStyle(ChatFormatting.RED)
                        : Component.translatable("gui.inselfang.per_minute", number(winch.yieldRate() * yield.weight() / Math.max(1e-6, total))).withStyle(ChatFormatting.GRAY));
            }
        }
        boolean ready = winch.phase() == WinchBlockEntity.Phase.READY && docked.builtSize > 0;
        buttons.add(new Button(WinchMenu.BUTTON_RIDE, left, y + 92, 84, "ride", Component.translatable("gui.inselfang.ride"), docked.builtSize > 0));
        boolean asked = Util.getMillis() - releaseAsked < 3000;
        buttons.add(new Button(WinchMenu.BUTTON_RELEASE, left + 92, y + 92, 84, "release",
                Component.translatable(asked ? "gui.inselfang.release.sure" : "gui.inselfang.release"), ready));
    }

    // ---------------------------------------------------------------- Lager

    private void storeTab(GuiGraphics g, int mouseX, int mouseY) {
        int x = leftPos + AREA_X + 3;
        int y = topPos + AREA_Y + 1;
        List<StorePayload.Row> rows = menu.rows();
        int lines = (rows.size() + COLUMNS - 1) / COLUMNS;
        scroll = Mth.clamp(scroll, 0, Math.max(0, lines - ROWS));
        for (int i = 0; i < COLUMNS * ROWS; i++) {
            int cx = x + i % COLUMNS * 18;
            int cy = y + i / COLUMNS * 18;
            g.fill(cx, cy, cx + 18, cy + 18, EDGE);
            g.fill(cx + 1, cy + 1, cx + 17, cy + 17, SLOT);
            int index = i + scroll * COLUMNS;
            if (index < rows.size()) {
                cell(g, rows.get(index), cx + 1, cy + 1, inside(mouseX, mouseY, cx, cy, 18, 18));
            }
        }
        int bx = x + COLUMNS * 18 + 3;
        g.fill(bx, y, bx + 7, y + ROWS * 18, SLOT);
        if (lines > ROWS) {
            int size = Math.max(10, ROWS * 18 * ROWS / lines);
            int top = y + (ROWS * 18 - size) * scroll / (lines - ROWS);
            g.fill(bx + 1, top, bx + 6, top + size, BORDER);
        }
        if (rows.isEmpty()) {
            note(g, Component.translatable("gui.inselfang.store_empty"), leftPos + AREA_X + AREA_WIDTH / 2, y + 48, MUTED);
        }
    }

    private void cell(GuiGraphics g, StorePayload.Row row, int x, int y, boolean hover) {
        g.renderItem(row.item(), x, y);
        g.pose().pushPose();
        g.pose().translate(0, 0, 250);
        if (row.discarded()) {
            g.fill(x, y, x + 16, y + 16, 0x90A01818);
        } else if (row.count() == 0) {
            g.fill(x, y, x + 16, y + 16, 0xB00F1924);
        }
        if (row.count() > 0) {
            String text = row.count() < 10_000 ? Long.toString(row.count()) : number(row.count()).replace(" ", "");
            float scale = 0.6f;
            g.pose().translate(x + 16.5f - font.width(text) * scale, y + 11, 0);
            g.pose().scale(scale, scale, 1);
            g.drawString(font, text, 0, 0, 0xFFFFFFFF, true);
        }
        g.pose().popPose();
        if (hover) {
            renderSlotHighlight(g, x, y, 0);
            tooltip = new ArrayList<>(getTooltipFromItem(minecraft, row.item()));
            tooltip.add(Component.translatable("gui.inselfang.count", String.format(Locale.GERMANY, "%,d", row.count())).withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.translatable("gui.inselfang.store." + (row.discarded() ? "discarded" : "keep")).withStyle(ChatFormatting.GRAY));
        }
    }

    // ---------------------------------------------------------------- Liegeplatz

    private void berthTab(GuiGraphics g, int mouseX, int mouseY) {
        int x = leftPos + AREA_X;
        int y = topPos + AREA_Y;
        map(g, x + 1, y + 1, AREA_HEIGHT - 2);
        int left = x + 120;
        int[] values = {winch.distance(), winch.side(), winch.height()};
        String[] axes = {"distance", "side", "height"};
        for (int axis = 0; axis < 3; axis++) {
            int ry = y + 6 + axis * 20;
            g.drawString(font, Component.translatable("gui.inselfang.berth." + axes[axis]), left, ry + 3, TEXT, false);
            for (int i = 0; i < WinchMenu.STEPS.length; i++) {
                int step = WinchMenu.STEPS[i];
                int bx = left + 58 + (i < 2 ? i * 22 : 28 + i * 22);
                buttons.add(new Button(WinchMenu.BUTTON_MOVE + axis * WinchMenu.STEPS.length + i, bx, ry, 20, null, Component.literal((step > 0 ? "+" : "") + step), true));
            }
            String value = Integer.toString(values[axis]);
            g.drawString(font, value, left + 58 + 44 + 14 - font.width(value) / 2, ry + 3, BRASS, false);
        }
        buttons.add(new Button(WinchMenu.BUTTON_BERTH, left, y + 68, 86, "berth.show",
                Component.translatable("gui.inselfang.berth.show." + (winch.showBerth() ? "on" : "off")), winch.docked() == null));
        buttons.add(new Button(WinchMenu.BUTTON_RESET, left + 92, y + 68, 84, "berth.reset", Component.translatable("gui.inselfang.berth.reset"), true));
        paragraph(g, winch.docked() == null ? "gui.inselfang.berth.text" : "gui.inselfang.berth.taken", left, y + 87, AREA_WIDTH - 126);
    }

    /** Karte von oben. Die Blickrichtung der Winde zeigt nach oben. */
    private void map(GuiGraphics g, int x, int y, int size) {
        g.enableScissor(x, y, x + size, y + size);
        g.fill(x, y, x + size, y + size, 0xFF2C5E8C);
        for (int i = 0; i < size; i += 16) {
            g.fill(x + i, y, x + i + 1, y + size, 0x18FFFFFF);
            g.fill(x, y + i, x + size, y + i + 1, 0x18FFFFFF);
        }
        double scale = size / 130.0;
        int ox = x + size / 2;
        int oy = y + size * 4 / 5;
        if (winch.getLevel() != null) {
            for (WinchBlockEntity other : WinchIndex.all(winch.getLevel())) {
                Docked docked = other.docked();
                if (docked != null) {
                    dot(g, ox, oy, scale, docked.center, FangMath.radius(Math.max(1, docked.builtSize)), 0xFF000000 | docked.kind.color);
                }
                if (other != winch) {
                    dot(g, ox, oy, scale, other.getBlockPos(), 1.6, 0xFF9AA8B5);
                }
            }
        }
        if (winch.docked() == null) {
            dot(g, ox, oy, scale, winch.berth(), FangMath.radius(winch.tier()), 0x6060D8FF);
            dot(g, ox, oy, scale, winch.berth(), FangMath.radius(1), 0xA0FFE08A);
        }
        dot(g, ox, oy, scale, winch.getBlockPos(), 2, BORDER);
        g.disableScissor();
    }

    private void dot(GuiGraphics g, int ox, int oy, double scale, BlockPos pos, double radius, int color) {
        Direction facing = winch.facing();
        Direction right = facing.getClockWise();
        BlockPos d = pos.subtract(winch.getBlockPos());
        double forward = d.getX() * facing.getStepX() + d.getZ() * facing.getStepZ();
        double sideways = d.getX() * right.getStepX() + d.getZ() * right.getStepZ();
        int cx = (int) Math.round(ox + sideways * scale);
        int cy = (int) Math.round(oy - forward * scale);
        int r = Math.max(1, (int) Math.round(radius * scale));
        for (int dy = -r; dy <= r; dy++) {
            int w = (int) Math.round(Math.sqrt(r * r - dy * dy + r * 0.6));
            g.fill(cx - w, cy + dy, cx + w + 1, cy + dy + 1, color);
        }
    }

    // ---------------------------------------------------------------- Logbuch

    private void bookTab(GuiGraphics g, int mouseX, int mouseY, float time) {
        int x = leftPos + AREA_X;
        int y = topPos + AREA_Y;
        LogbookPayload book = LogbookPayload.current;
        int width = AREA_WIDTH / 7;
        for (IslandKind kind : IslandKind.values()) {
            int i = kind.ordinal();
            int cx = x + i % 7 * width + 1;
            int cy = y + i / 7 * 55;
            boolean known = book.caught()[i] > 0;
            boolean hover = inside(mouseX, mouseY, cx, cy, width, 55);
            int mask = book.landmarks()[i];
            g.fill(cx + 1, cy + 1, cx + width - 1, cy + 54, hover ? 0xFF33475B : Logbook.complete(mask) ? 0xFF3A3524 : 0xFF1E2C3B);
            if (known) {
                island(g, new Island(kind, 1, Rarity.COMMON, PREVIEW_SEED), cx + width / 2f, cy + 20, 38, hover ? time * 3 : 30);
            } else {
                g.drawString(font, "?", cx + width / 2 - 2, cy + 16, EDGE, false);
            }
            g.pose().pushPose();
            g.pose().translate(0, 0, 250);
            small(g, known ? kind.title() : Component.translatable("gui.inselfang.unknown"), cx + width / 2, cy + 37, width - 4, known ? TEXT : MUTED);
            for (int k = 0; k < IslandKind.LANDMARKS_PER_KIND; k++) {
                int px = cx + width / 2 - 10 + k * 8;
                g.fill(px, cy + 47, px + 5, cy + 51, (mask & 1 << k) != 0 ? BRASS : EDGE);
            }
            g.pose().popPose();
            if (hover) {
                tooltip = bookTooltip(kind, known, mask, book.caught()[i]);
            }
        }
    }

    private List<Component> bookTooltip(IslandKind kind, boolean known, int mask, int caught) {
        List<Component> lines = new ArrayList<>();
        lines.add((known ? kind.title() : Component.translatable("gui.inselfang.unknown")).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("gui.inselfang.book.tier", kind.tier).withStyle(winch.tier() >= kind.tier ? ChatFormatting.GRAY : ChatFormatting.RED));
        if (known) {
            lines.add(Component.translatable("gui.inselfang.book.caught", caught).withStyle(ChatFormatting.GRAY));
            for (int k = 0; k < IslandKind.LANDMARKS_PER_KIND; k++) {
                boolean found = (mask & 1 << k) != 0;
                Component name = found ? kind.landmarkName(k) : Component.translatable(kind.landmarks.get(k).big() ? "gui.inselfang.book.hidden_big" : "gui.inselfang.book.hidden");
                lines.add(Component.literal(found ? "✔ " : "✘ ").append(name).withStyle(found ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
            }
            lines.add(Component.translatable("gui.inselfang.book.bonus").withStyle(Logbook.complete(mask) ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        }
        return lines;
    }

    // ---------------------------------------------------------------- Bausteine

    /** Mittig und nur so klein, wie es nötig ist. */
    private void small(GuiGraphics g, Component text, int centerX, int y, int maxWidth, int color) {
        float scale = Math.min(1, maxWidth / (float) font.width(text));
        g.pose().pushPose();
        g.pose().translate(centerX - font.width(text) * scale / 2, y + (1 - scale) * 4, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    private void paragraph(GuiGraphics g, String key, int x, int y, int width) {
        g.drawWordWrap(font, Component.translatable(key), x, y, width, MUTED);
    }

    private void bar(GuiGraphics g, int x, int y, int width, double fraction, int color) {
        g.fill(x, y, x + width, y + 4, SLOT);
        g.fill(x, y, x + (int) Math.round(width * Mth.clamp(fraction, 0, 1)), y + 4, color);
    }

    private List<Component> wrap(String key) {
        List<Component> lines = new ArrayList<>();
        font.getSplitter().splitLines(Component.translatable(key), 190, net.minecraft.network.chat.Style.EMPTY)
                .forEach(line -> lines.add(Component.literal(line.getString()).withStyle(ChatFormatting.GRAY)));
        return lines;
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
    }

    static String number(double value) {
        String[] units = {"", " k", " M", " G", " T"};
        int unit = 0;
        while (value >= 1000 && unit < units.length - 1) {
            value /= 1000;
            unit++;
        }
        boolean whole = value >= 100 || Math.abs(value - Math.rint(value)) < 0.05;
        return String.format(Locale.GERMANY, whole ? "%.0f" : "%.1f", value) + units[unit];
    }

    // ---------------------------------------------------------------- Bedienung

    private void click() {
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int mouse) {
        for (int i = 0; i < TABS.length; i++) {
            if (inside(mouseX, mouseY, leftPos + AREA_X + i * TAB_WIDTH, topPos + TAB_Y, TAB_WIDTH - 2, 14)) {
                tab = i;
                click();
                return true;
            }
        }
        for (Button button : List.copyOf(buttons)) {
            if (inside(mouseX, mouseY, button.x, button.y, button.width, 14)) {
                if (button.active) {
                    press(button);
                }
                return true;
            }
        }
        int x = leftPos + AREA_X;
        int y = topPos + AREA_Y;
        if (tab == 0 && winch.phase() == WinchBlockEntity.Phase.READY && inside(mouseX, mouseY, x, y, AREA_WIDTH, AREA_HEIGHT)) {
            List<Candidate> sky = List.copyOf(winch.candidates());
            int index = (int) (mouseX - x) / (AREA_WIDTH / Math.max(3, sky.size()));
            if (index < sky.size()) {
                click();
                PacketDistributor.sendToServer(new HookPayload(winch.getBlockPos(), sky.get(index).id(), mouse == GLFW.GLFW_MOUSE_BUTTON_RIGHT));
            }
            return true;
        }
        if (tab == 2 && menu.getCarried().isEmpty() && inside(mouseX, mouseY, x + 3, y + 1, COLUMNS * 18, ROWS * 18)) {
            int index = (int) (mouseX - x - 3) / 18 + ((int) (mouseY - y - 1) / 18 + scroll) * COLUMNS;
            if (index < menu.rows().size()) {
                int action = mouse == GLFW.GLFW_MOUSE_BUTTON_RIGHT ? StoreClickPayload.TOGGLE_DISCARDED
                        : hasShiftDown() ? StoreClickPayload.TAKE_TO_INVENTORY : StoreClickPayload.TAKE;
                PacketDistributor.sendToServer(new StoreClickPayload(menu.containerId, menu.rows().get(index).item(), action));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, mouse);
    }

    private void press(Button button) {
        click();
        if (button.id == WinchMenu.BUTTON_RELEASE) {
            if (Util.getMillis() - releaseAsked > 3000) {
                releaseAsked = Util.getMillis();
                return;
            }
            releaseAsked = 0;
        }
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button.id);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (tab == 2 && inside(mouseX, mouseY, leftPos + AREA_X, topPos + AREA_Y, AREA_WIDTH, AREA_HEIGHT)) {
            scroll -= (int) Math.signum(scrollY);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 9, 7, BRASS, false);
        Component tier = Component.translatable("gui.inselfang.tier", winch.tier());
        g.drawString(font, tier, imageWidth - 8 - font.width(tier), 7, MUTED, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        RenderSystem.enableDepthTest();
        renderTooltip(g, mouseX, mouseY);
        if (!menu.getCarried().isEmpty()) {
            return;
        }
        if (!tooltip.isEmpty()) {
            g.renderComponentTooltip(font, tooltip, mouseX, mouseY);
        } else if (hoveredSlot != null && !hoveredSlot.hasItem() && hoveredSlot.index < WinchBlockEntity.SLOTS) {
            String name = hoveredSlot.index == WinchBlockEntity.LURE_SLOT ? "lure" : UpgradeType.values()[hoveredSlot.index].name().toLowerCase(Locale.ROOT);
            g.renderComponentTooltip(font, wrap("gui.inselfang.slot." + name), mouseX, mouseY);
        }
    }
}
