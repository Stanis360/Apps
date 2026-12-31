package io.github.stanis360.stahlhimmel.client;

import io.github.stanis360.stahlhimmel.ModContent;
import io.github.stanis360.stahlhimmel.block.Option;
import io.github.stanis360.stahlhimmel.block.Status;
import io.github.stanis360.stahlhimmel.menu.MachineMenu;
import io.github.stanis360.stahlhimmel.menu.Overview;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

/** Leitstand: oben alle Maschinen, was steht zuerst. Unten ein Großbauteil oder einen Kern wählen und sehen, was dafür noch fehlt. */
public final class ControlScreen extends AbstractContainerScreen<MachineMenu> {
    private static final int ROWS = 7;
    private static final int ROW = 14;
    private static final int LIST_Y = 38;
    private static final int GOALS_Y = LIST_Y + ROWS * ROW + 18;
    private static final int PARTS_Y = GOALS_Y + 22;
    private int scroll;

    public ControlScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 250;
        imageHeight = PARTS_Y + 42;
    }

    private List<Overview.Row> rows() {
        return menu.overview == null ? List.of() : menu.overview.rows();
    }

    private int first() {
        return scroll = Math.clamp(scroll, 0, Math.max(0, rows().size() - ROWS));
    }

    private static int color(Status status) {
        return switch (status) {
            case RUNNING, CHARGING -> Look.GOOD;
            case IDLE, PAUSED -> Look.SOFT;
            default -> Look.BAD;
        };
    }

    private static Component name(Overview.Row row) {
        return ModContent.MACHINES.get(row.kind()).get().getName().append(row.kind().maxTier > row.kind().minTier ? " " + row.tier() : "");
    }

    private static Component status(Overview.Row row) {
        return Look.status(row.kind(), row.status(), row.needed(), row.item(), row.fluid(), row.tier());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        tooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        g.pose().pushPose();
        g.pose().translate(leftPos, topPos, 0);
        Look.panel(g, imageWidth, imageHeight);
        Look.well(g, 8, LIST_Y - 1, imageWidth - 16, ROWS * ROW + 2);
        List<Overview.Row> rows = rows();
        for (int i = 0; i < ROWS && first() + i < rows.size(); i++) {
            Overview.Row row = rows.get(first() + i);
            int y = LIST_Y + i * ROW;
            int color = color(row.status());
            if (rowAt(mouseX - leftPos, mouseY - topPos) == first() + i) {
                g.fill(9, y, imageWidth - 14, y + ROW, 0xFF3A3366);
            } else if (i % 2 == 0) {
                g.fill(9, y, imageWidth - 9, y + ROW, 0xFF231E3E);
            }
            g.fill(9, y, 11, y + ROW, color);
            g.pose().pushPose();
            g.pose().translate(13, y + 1, 0);
            g.pose().scale(0.75f, 0.75f, 1);
            g.renderItem(ModContent.MACHINES.get(row.kind()).toStack(), 0, 0);
            g.pose().popPose();
            Look.fit(g, name(row), 28, y + 3, 78, Look.TEXT);
            // Lange Sätze wären hier winzig, sie werden abgeschnitten und stehen ganz im Hinweis unter der Maus.
            String full = status(row).getString().replaceFirst("^(Steht|Stopped): ", "");
            int space = imageWidth - 124;
            g.drawString(font, font.width(full) > space ? font.plainSubstrByWidth(full, space - 6) + "..." : full, 109, y + 3, color, false);
        }
        if (rows.size() > ROWS) {
            int track = ROWS * ROW;
            int size = Math.max(10, track * ROWS / rows.size());
            int at = (track - size) * first() / (rows.size() - ROWS);
            g.fill(imageWidth - 13, LIST_Y, imageWidth - 9, LIST_Y + track, Look.EDGE_DARK);
            g.fill(imageWidth - 13, LIST_Y + at, imageWidth - 9, LIST_Y + at + size, Look.BRASS);
        }
        List<Option> goals = menu.machine.options();
        for (int i = 0; i < goals.size(); i++) {
            boolean chosen = i == menu.choice();
            int x = goalX(i);
            Look.box(g, x, GOALS_Y, 18, 18, chosen ? 0xFF8A6D14 : 0xFF47416B, chosen ? Look.BRASS : Look.EDGE_LIGHT, chosen ? Look.BRASS : Look.EDGE_DARK);
            g.renderItem(goals.get(i).icon(), x + 1, GOALS_Y + 1);
        }
        Look.well(g, 8, PARTS_Y, imageWidth - 16, 34);
        if (menu.overview != null) {
            List<Overview.Part> parts = menu.overview.parts();
            for (int i = 0; i < parts.size(); i++) {
                Overview.Part part = parts.get(i);
                int x = 10 + i * 29;
                boolean enough = part.have() >= part.need();
                g.renderItem(part.stack(), x + 6, PARTS_Y + 3);
                Component text = Component.literal(enough ? String.valueOf(part.need()) : part.have() + "/" + part.need());
                int width = Math.min(27, font.width(text));
                Look.fit(g, text, x + 14 - width / 2, PARTS_Y + 22, 27, enough ? Look.GOOD : Look.BAD);
            }
        }
        g.pose().popPose();
    }

    private int goalX(int i) {
        return 10 + i * 21;
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 9, 7, Look.TEXT, false);
        Overview o = menu.overview;
        if (o == null) {
            return;
        }
        Component power = Component.translatable("gui.stahlhimmel.power", Numbers.format(o.made()), Numbers.format(o.used()));
        int space = imageWidth - 26 - font.width(title);
        Look.fit(g, power, imageWidth - 9 - Math.min(space, font.width(power)), 7, space, Look.BRASS);
        g.drawString(font, o.total() == 0 ? Component.translatable("gui.stahlhimmel.empty") : o.standing() == 0 ? Component.translatable("gui.stahlhimmel.all_running", o.total())
                : Component.translatable("gui.stahlhimmel.standing", o.standing(), o.total()), 9, 23, o.standing() == 0 ? Look.GOOD : Look.BAD, false);
        Look.fit(g, Component.translatable("gui.stahlhimmel.goal", menu.machine.options().get(menu.choice()).name()), 9, GOALS_Y - 11, imageWidth - 18, Look.TEXT);
    }

    private int rowAt(int x, int y) {
        int index = first() + Math.floorDiv(y - LIST_Y, ROW);
        return x >= 9 && x < imageWidth - 14 && y >= LIST_Y && y < LIST_Y + ROWS * ROW && index < rows().size() ? index : -1;
    }

    private int goalAt(int x, int y) {
        for (int i = 0; i < menu.machine.options().size(); i++) {
            if (y >= GOALS_Y && y < GOALS_Y + 18 && x >= goalX(i) && x < goalX(i) + 18) {
                return i;
            }
        }
        return -1;
    }

    private void tooltip(GuiGraphics g, int mouseX, int mouseY) {
        int x = mouseX - leftPos;
        int y = mouseY - topPos;
        List<Component> lines = new ArrayList<>();
        int index = rowAt(x, y);
        if (index >= 0) {
            Overview.Row row = rows().get(index);
            lines.add(name(row));
            lines.add(status(row).copy().withColor(color(row.status()) & 0xFFFFFF));
            lines.add(Component.translatable("gui.stahlhimmel.place", row.pos().getX(), row.pos().getY(), row.pos().getZ()).withStyle(ChatFormatting.GRAY));
            lines.add((here(row) ? Component.translatable("gui.stahlhimmel.show") : Component.translatable("gui.stahlhimmel.other_world", row.dimension().toString())).withStyle(ChatFormatting.GRAY));
        }
        int goal = goalAt(x, y);
        if (goal >= 0) {
            lines.add(menu.machine.options().get(goal).name());
        }
        if (menu.overview != null && y >= PARTS_Y && y < PARTS_Y + 34 && x >= 10 && (x - 10) / 29 < menu.overview.parts().size()) {
            Overview.Part part = menu.overview.parts().get((x - 10) / 29);
            lines.add(part.stack().getHoverName());
            lines.add(Component.translatable(part.have() >= part.need() ? "gui.stahlhimmel.part.ok" : "gui.stahlhimmel.part.open", Math.min(part.have(), part.need()), part.need(), part.need() - part.have())
                    .withStyle(part.have() >= part.need() ? ChatFormatting.GREEN : ChatFormatting.GOLD));
            lines.add(Component.translatable("gui.stahlhimmel.stock").withStyle(ChatFormatting.GRAY));
        }
        if (!lines.isEmpty()) {
            g.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
    }

    private boolean here(Overview.Row row) {
        return row.dimension().equals(minecraft.level.dimension().location());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double byX, double byY) {
        scroll -= (int) Math.signum(byY);
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = (int) mouseX - leftPos;
        int y = (int) mouseY - topPos;
        int goal = goalAt(x, y);
        int row = rowAt(x, y);
        if (goal < 0 && row < 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
        if (goal >= 0) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, goal);
        } else if (here(rows().get(row))) {
            XRay.mark(rows().get(row).pos());
            onClose();
        }
        return true;
    }
}
