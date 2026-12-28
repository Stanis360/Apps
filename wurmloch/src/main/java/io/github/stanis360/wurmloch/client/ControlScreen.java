package io.github.stanis360.wurmloch.client;

import io.github.stanis360.wurmloch.Kind;
import io.github.stanis360.wurmloch.ModContent;
import io.github.stanis360.wurmloch.block.Option;
import io.github.stanis360.wurmloch.block.Status;
import io.github.stanis360.wurmloch.menu.MachineMenu;
import io.github.stanis360.wurmloch.net.OverviewPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Leitzentrale: oben alle Maschinen, was steht zuerst. Unten ein Ziel wählen und sehen, was dafür noch fehlt. */
public final class ControlScreen extends AbstractContainerScreen<MachineMenu> {
    private static final int ROWS = 7;
    private static final int ROW = 14;
    private static final int LIST_Y = 38;
    private static final int GOALS_Y = LIST_Y + ROWS * ROW + 18;
    private static final int PARTS_Y = GOALS_Y + 22;
    private int scroll;

    public ControlScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = MachineMenu.WIDTH;
        imageHeight = PARTS_Y + 42;
    }

    private List<OverviewPayload.Row> rows() {
        return menu.overview == null ? List.of() : menu.overview.rows();
    }

    private int first() {
        return scroll = Math.clamp(scroll, 0, Math.max(0, rows().size() - ROWS));
    }

    private static Kind kind(OverviewPayload.Row row) {
        return Kind.values()[row.kind()];
    }

    private static Status status(OverviewPayload.Row row) {
        return Status.values()[row.status()];
    }

    private static int color(Status status) {
        return status == Status.RUNNING || status == Status.DONE ? Look.GOOD : status == Status.PAUSED ? Look.SOFT : Look.BAD;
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
        List<OverviewPayload.Row> rows = rows();
        for (int i = 0; i < ROWS && first() + i < rows.size(); i++) {
            OverviewPayload.Row row = rows.get(first() + i);
            int y = LIST_Y + i * ROW;
            int color = color(status(row));
            if (i % 2 == 0) {
                g.fill(9, y, imageWidth - 9, y + ROW, 0xFF231E3E);
            }
            g.fill(9, y, 11, y + ROW, color);
            g.pose().pushPose();
            g.pose().translate(13, y + 1, 0);
            g.pose().scale(0.75f, 0.75f, 1);
            g.renderItem(ModContent.MACHINES.get(kind(row)).toStack(), 0, 0);
            g.pose().popPose();
            Component name = name(row);
            Look.fit(g, name, 28, y + 3, 84, Look.TEXT);
            // Lange Sätze wären hier winzig, die stehen ganz im Hinweis unter der Maus.
            Component full = Look.status(kind(row), status(row), row.open(), row.needed());
            int space = imageWidth - 132;
            Look.fit(g, font.width(full) * 0.75f > space ? Component.translatable("short.wurmloch." + status(row).name().toLowerCase(Locale.ROOT)) : full, 116, y + 3, space, color);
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
            boolean chosen = i == menu.machine.choice();
            int x = 8 + i * 18;
            Look.box(g, x, GOALS_Y, 18, 18, chosen ? 0xFF8A6D14 : 0xFF47416B, chosen ? Look.BRASS : Look.EDGE_LIGHT, chosen ? Look.BRASS : Look.EDGE_DARK);
            g.renderItem(goals.get(i).icon(), x + 1, GOALS_Y + 1);
            if (menu.overview != null && (menu.overview.segments() >> i & 1) == 1) {
                g.fill(RenderType.guiOverlay(), x + 11, GOALS_Y + 11, x + 17, GOALS_Y + 17, Look.GOOD);
            }
        }
        Look.well(g, 8, PARTS_Y, imageWidth - 16, 34);
        if (menu.overview != null) {
            List<OverviewPayload.Part> parts = menu.overview.parts();
            for (int i = 0; i < parts.size(); i++) {
                OverviewPayload.Part part = parts.get(i);
                int x = 10 + i * 21;
                boolean enough = part.have() >= part.need();
                g.renderItem(part.stack(), x + 2, PARTS_Y + 3);
                Component text = Component.literal(enough ? String.valueOf(part.need()) : part.have() + "/" + part.need());
                float scale = Math.min(0.75f, 20f / font.width(text));
                g.pose().pushPose();
                g.pose().translate(x + 10 - font.width(text) * scale / 2, PARTS_Y + 23, 0);
                g.pose().scale(scale, scale, 1);
                g.drawString(font, text, 0, 0, enough ? Look.GOOD : Look.BAD, false);
                g.pose().popPose();
            }
        }
        g.pose().popPose();
    }

    private static Component name(OverviewPayload.Row row) {
        Kind kind = kind(row);
        Component name = ModContent.MACHINES.get(kind).get().getName();
        return kind.maxTier > 1 ? name.copy().append(" " + row.tier()) : name;
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 9, 7, Look.TEXT, false);
        OverviewPayload o = menu.overview;
        if (o == null) {
            return;
        }
        Component power = Component.translatable("gui.wurmloch.power", Numbers.format(o.made()), Numbers.format(o.used()));
        int space = imageWidth - 26 - font.width(title);
        Look.fit(g, power, imageWidth - 9 - Math.min(space, font.width(power)), 7, space, Look.BRASS);
        long standing = o.rows().stream().filter(r -> color(status(r)) == Look.BAD).count();
        g.drawString(font, o.rows().isEmpty() ? Component.translatable("gui.wurmloch.empty") : standing == 0 ? Component.translatable("gui.wurmloch.all_running", o.rows().size())
                : Component.translatable("gui.wurmloch.standing", standing, o.rows().size()), 9, 23, standing == 0 ? Look.GOOD : Look.BAD, false);
        List<Option> goals = menu.machine.options();
        Look.fit(g, Component.translatable("gui.wurmloch.goal", goals.get(menu.machine.choice()).name()), 9, GOALS_Y - 11, imageWidth - 18, Look.TEXT);
    }

    private void tooltip(GuiGraphics g, int mouseX, int mouseY) {
        int x = mouseX - leftPos;
        int y = mouseY - topPos;
        List<Component> lines = new ArrayList<>();
        int index = first() + (y - LIST_Y) / ROW;
        if (x >= 9 && x < imageWidth - 14 && y >= LIST_Y && y < LIST_Y + ROWS * ROW && index < rows().size()) {
            OverviewPayload.Row row = rows().get(index);
            lines.add(name(row));
            lines.add(Look.status(kind(row), status(row), row.open(), row.needed()).copy().withColor(color(status(row)) & 0xFFFFFF));
            lines.add(Component.translatable("gui.wurmloch.place", row.pos().getX(), row.pos().getY(), row.pos().getZ()).withStyle(ChatFormatting.GRAY));
            if (!row.dimension().equals(minecraft.level.dimension().location())) {
                lines.add(Component.translatable("gui.wurmloch.other_world", row.dimension().toString()).withStyle(ChatFormatting.GRAY));
            }
        }
        List<Option> goals = menu.machine.options();
        int goal = (x - 8) / 18;
        if (x >= 8 && goal < goals.size() && y >= GOALS_Y && y < GOALS_Y + 18) {
            lines.add(goals.get(goal).name());
            if (menu.overview != null && (menu.overview.segments() >> goal & 1) == 1) {
                lines.add(Component.translatable("gui.wurmloch.have").withStyle(ChatFormatting.GREEN));
            }
        }
        if (menu.overview != null && y >= PARTS_Y && y < PARTS_Y + 34) {
            int part = (x - 10) / 21;
            if (x >= 10 && part < menu.overview.parts().size()) {
                OverviewPayload.Part p = menu.overview.parts().get(part);
                lines.addAll(getTooltipFromItem(minecraft, p.stack()));
                lines.add(Component.translatable("gui.wurmloch.stock", p.have(), p.need()).withStyle(ChatFormatting.GRAY));
                if (!menu.overview.connected()) {
                    lines.add(Component.translatable("gui.wurmloch.connect").withStyle(ChatFormatting.GOLD));
                }
            }
        }
        if (!lines.isEmpty()) {
            g.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double dx, double dy) {
        scroll -= (int) Math.signum(dy) * 2;
        first();
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = (int) mouseX - leftPos;
        int y = (int) mouseY - topPos;
        int goal = (x - 8) / 18;
        if (x >= 8 && goal < menu.machine.options().size() && y >= GOALS_Y && y < GOALS_Y + 18) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, goal);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
