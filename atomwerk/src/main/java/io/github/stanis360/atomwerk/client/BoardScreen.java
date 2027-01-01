package io.github.stanis360.atomwerk.client;

import io.github.stanis360.atomwerk.Content;
import io.github.stanis360.atomwerk.Element;
import io.github.stanis360.atomwerk.hall.BoardMenu;
import io.github.stanis360.atomwerk.hall.Bonus;
import io.github.stanis360.atomwerk.hall.Cell;
import io.github.stanis360.atomwerk.hall.CoreEntity;
import io.github.stanis360.atomwerk.hall.Overview;
import io.github.stanis360.atomwerk.hall.Station;
import io.github.stanis360.atomwerk.hall.TableEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.player.Inventory;

/** Grundlage der Menüs ohne Fächer: Leitstand, Periodensystem, Urknall. */
abstract class BoardScreen extends AbstractContainerScreen<BoardMenu> {
    record Spot(int x, int y, int w, int h, Runnable click, List<Component> tip) {
        boolean has(double mx, double my) {
            return mx >= x && my >= y && mx < x + w && my < y + h;
        }
    }

    final List<Spot> spots = new ArrayList<>();

    BoardScreen(BoardMenu menu, Inventory inventory, Component title, int width, int height) {
        super(menu, inventory, title);
        imageWidth = width;
        imageHeight = height;
    }

    static BoardScreen of(BoardMenu menu, Inventory inventory, Component title) {
        return switch (menu.board) {
            case Station station -> new Control(menu, inventory, title, station);
            case TableEntity table -> new Table(menu, inventory, title, table);
            case CoreEntity core -> new Core(menu, inventory, title, core);
            default -> throw new IllegalStateException();
        };
    }

    /** Eine Zeile sagt auch, was die Maschine gerade macht. */
    static Component name(Overview.Row row) {
        MutableComponent name = Content.MACHINES.get(row.kind()).get().getName();
        return row.element() != null ? name.append(" " + row.element().symbol) : row.making().isEmpty() ? name : name.append(": ").append(row.making().getHoverName());
    }

    abstract void draw(GuiGraphics g, int mouseX, int mouseY);

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        for (Spot spot : spots) {
            if (!spot.tip.isEmpty() && spot.has(mouseX - leftPos, mouseY - topPos)) {
                g.renderComponentTooltip(font, spot.tip, mouseX, mouseY);
                return;
            }
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        spots.clear();
        g.pose().pushPose();
        g.pose().translate(leftPos, topPos, 0);
        Look.box(g, 0, 0, imageWidth, imageHeight, Look.PANEL, Look.LIGHT, Look.DARK);
        g.fill(2, 2, imageWidth - 2, 4, Look.ACCENT);
        g.drawString(font, title, 10, 9, Look.TEXT, false);
        draw(g, mouseX - leftPos, mouseY - topPos);
        g.pose().popPose();
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {}

    void right(GuiGraphics g, Component text, int y, int color) {
        g.drawString(font, text, imageWidth - 10 - font.width(text), y, color, false);
    }

    void button(GuiGraphics g, int x, int y, int w, int h, Component text, int color, int mouseX, int mouseY, Runnable click, List<Component> tip) {
        Spot spot = new Spot(x, y, w, h, click, tip);
        Look.box(g, x, y, w, h, spot.has(mouseX, mouseY) ? 0xFF4A5E6D : 0xFF3A4B58, Look.LIGHT, Look.DARK);
        Look.fit(g, text, x + Math.max(2, (w - font.width(text)) / 2), y + (h - 8) / 2, w - 4, color);
        spots.add(spot);
    }

    void send(int button) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        for (Spot spot : spots) {
            if (spot.click != null && spot.has(x - leftPos, y - topPos)) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
                spot.click.run();
                return true;
            }
        }
        return super.mouseClicked(x, y, button);
    }

    /** Alle Maschinen mit Schalter und Vorrat, darunter der Inhalt der Ringe. */
    private static final class Control extends BoardScreen {
        private static final int ROWS = 8;
        private static final int ROW = 16;
        private static final int TOP = 38;
        private final Station station;
        private int scroll;

        Control(BoardMenu menu, Inventory inventory, Component title, Station station) {
            super(menu, inventory, title, 300, 222);
            this.station = station;
        }

        @Override
        void draw(GuiGraphics g, int mouseX, int mouseY) {
            Overview o = station.overview;
            right(g, Component.translatable("gui.atomwerk.control.use", Look.number(o.use())), 9, Look.SOFT);
            g.drawString(font, o.total() == 0 ? Component.translatable("gui.atomwerk.control.empty") : o.standing() == 0 ? Component.translatable("gui.atomwerk.control.fine", o.total())
                    : Component.translatable("gui.atomwerk.control.stands", o.standing(), o.total()), 10, 24, o.standing() == 0 ? 0xFF4FD69A : 0xFFFFB05A, false);
            button(g, 182, 21, 52, 13, Component.translatable("gui.atomwerk.control.all_on"), Look.TEXT, mouseX, mouseY, () -> send(Station.ALL_ON), List.of());
            button(g, 238, 21, 52, 13, Component.translatable("gui.atomwerk.control.all_off"), Look.TEXT, mouseX, mouseY, () -> send(Station.ALL_OFF), List.of());
            Look.well(g, 8, TOP - 1, 284, ROWS * ROW + 2);
            scroll = Math.clamp(scroll, 0, Math.max(0, o.rows().size() - ROWS));
            for (int i = 0; i < ROWS && scroll + i < o.rows().size(); i++) {
                row(g, o.rows().get(scroll + i), TOP + i * ROW, i, mouseX, mouseY);
            }
            if (o.rows().size() > ROWS) {
                int track = ROWS * ROW;
                int size = Math.max(10, track * ROWS / o.rows().size());
                int at = (track - size) * scroll / (o.rows().size() - ROWS);
                g.fill(288, TOP, 291, TOP + track, Look.DARK);
                g.fill(288, TOP + at, 291, TOP + at + size, Look.ACCENT);
            }
            int sum = 0;
            int most = 1;
            for (int n : o.atoms()) {
                sum += n;
                most = Math.max(most, n);
            }
            g.drawString(font, Component.translatable("gui.atomwerk.ring").append(" " + Look.number(sum) + " / " + Look.number(o.capacity())), 10, 173, Look.SOFT, false);
            right(g, Component.translatable("gui.atomwerk.control.table", o.lit(), Cell.ALL.length), 173, Look.SOFT);
            for (Element e : Element.ALL) {
                int x = 10 + e.ordinal() % 21 * 13;
                int n = o.atoms()[e.ordinal()];
                Look.well(g, x, 184, 12, 20);
                int full = Math.round(18F * n / most);
                g.fill(x + 1, 203 - full, x + 11, 203, 0xFF000000 | (e == Element.C ? 0x8C98A2 : e.color));
                Look.fit(g, Component.literal(e.symbol), x + 6 - Math.min(10, font.width(e.symbol)) / 2, 206, 10, n > 0 ? Look.TEXT : 0xFF6F8796);
                spots.add(new Spot(x, 184, 12, 31, null, List.of(e.label(), Component.literal(Look.number(n)).withColor(0x9FB4C0))));
            }
        }

        private void row(GuiGraphics g, Overview.Row row, int y, int i, int mouseX, int mouseY) {
            int color = 0xFF000000 | row.status().color;
            boolean here = row.world().equals(minecraft.level.dimension().location().toString());
            if (i % 2 == 0) {
                g.fill(9, y, 288, y + ROW, 0xFF1E2A34);
            }
            g.fill(9, y, 11, y + ROW, color);
            g.pose().pushPose();
            g.pose().translate(14, y + 2, 0);
            g.pose().scale(0.75F, 0.75F, 1);
            g.renderItem(Content.MACHINES.get(row.kind()).toStack(), 0, 0);
            g.pose().popPose();
            Look.fit(g, name(row), 29, y + 4, 92, row.off() ? 0xFF7F92A0 : Look.TEXT);
            Look.fit(g, row.status().text(), 125, y + 4, 72, color);
            int base = row.id() * 4;
            if (row.limit() >= 0) {
                button(g, 201, y + 2, 10, 12, Component.literal("-"), Look.TEXT, mouseX, mouseY, () -> send(base + Station.LESS), List.of());
                Component limit = row.limit() == 0 ? Component.translatable("gui.atomwerk.limit.none") : Component.literal(Look.number(row.limit()));
                Look.fit(g, limit, 227 - Math.min(28, font.width(limit)) / 2, y + 4, 28, Look.SOFT);
                spots.add(new Spot(211, y + 2, 32, 12, null, List.of(Component.translatable("gui.atomwerk.limit").append(": ").append(limit),
                        row.stored() < 0 ? Component.translatable("gui.atomwerk.no_container") : Component.translatable("gui.atomwerk.stored", row.stored()))));
                button(g, 243, y + 2, 10, 12, Component.literal("+"), Look.TEXT, mouseX, mouseY, () -> send(base + Station.MORE), List.of());
            }
            button(g, 257, y + 2, 28, 12, Component.translatable(row.off() ? "gui.atomwerk.control.off" : "gui.atomwerk.control.on"), row.off() ? 0xFFFFB05A : 0xFF4FD69A, mouseX, mouseY,
                    () -> send(base + Station.TOGGLE), List.of(Component.translatable("gui.atomwerk.control.toggle")));
            spots.add(new Spot(9, y, 190, ROW, here ? () -> {
                Beacon.mark(row.pos());
                onClose();
            } : null, List.of(name(row), row.status().text().withColor(row.status().color),
                    Component.translatable("gui.atomwerk.control.place", row.pos().getX(), row.pos().getY(), row.pos().getZ()).withColor(0x9FB4C0),
                    (here ? Component.translatable("gui.atomwerk.control.show") : Component.translatable("gui.atomwerk.control.elsewhere", row.world())).withColor(0x9FB4C0))));
        }

        @Override
        public boolean mouseScrolled(double x, double y, double dx, double dy) {
            scroll -= (int) Math.signum(dy);
            return true;
        }
    }

    /** Jedes Feld sagt beim Anfahren, was es bringt und wo das Element herkommt. */
    private static final class Table extends BoardScreen {
        private final TableEntity table;

        Table(BoardMenu menu, Inventory inventory, Component title, TableEntity table) {
            super(menu, inventory, title, 326, 226);
            this.table = table;
        }

        @Override
        void draw(GuiGraphics g, int mouseX, int mouseY) {
            right(g, Component.translatable("gui.atomwerk.table.count", Long.bitCount(table.lit()), Cell.ALL.length), 9, Look.SOFT);
            for (int y = 1; y < Cell.ROWS; y++) {
                for (int x = 0; x < Cell.COLUMNS; x++) {
                    Cell cell = Cell.at(x, y);
                    if (!Cell.frame(x, y)) {
                        continue;
                    }
                    int px = 10 + x * 17;
                    int py = 22 + (9 - y) * 17 - (y < 3 ? 9 : 0);
                    boolean lit = cell != null && (table.lit() & cell.bit()) != 0;
                    int color = Cell.color(x, y);
                    g.fill(px, py, px + 16, py + 16, lit ? 0xFF000000 | FastColor.ARGB32.lerp(0.5F, color, 0xFFFFFF) : 0xFF34434F);
                    g.fill(px + 1, py + 1, px + 15, py + 15, lit ? 0xFF000000 | color : 0xFF18212A);
                    if (cell == null) {
                        continue;
                    }
                    g.drawString(font, cell.symbol, px + 8 - font.width(cell.symbol) / 2, py + 4, lit ? 0xFFFFFFFF : 0xFF7F92A0, false);
                    List<Component> tip = new ArrayList<>();
                    tip.add(Component.literal(cell.number + " ").append(cell.label()));
                    tip.add(cell.bonus.text(1).withColor(lit ? 0x4FD69A : 0x9FB4C0));
                    if (!lit) {
                        tip.add((cell.ring == null ? Component.translatable("gui.atomwerk.table.forge") : Component.translatable("gui.atomwerk.table.ring", table.got(cell.ring), TableEntity.NEED)).withColor(0xFFB05A));
                        if (cell.ring != null) {
                            Look.bar(g, px + 2, py + 13, 12, 1, table.got(cell.ring) / (double) TableEntity.NEED, Look.ACCENT);
                        }
                    }
                    spots.add(new Spot(px, py, 16, 16, null, tip));
                }
            }
            g.drawString(font, Component.translatable("gui.atomwerk.table.sum"), 10, 180, Look.TEXT, false);
            int i = 0;
            for (Bonus bonus : Bonus.values()) {
                int count = (int) java.util.Arrays.stream(Cell.ALL).filter(c -> c.bonus == bonus && (table.lit() & c.bit()) != 0).count();
                Look.fit(g, bonus.text(count), 10 + i % 3 * 104, 191 + i / 3 * 11, 100, count > 0 ? 0xFF4FD69A : 0xFF6F8796);
                i++;
            }
        }
    }

    /** Was der Urknall noch braucht. */
    private static final class Core extends BoardScreen {
        private final CoreEntity core;

        Core(BoardMenu menu, Inventory inventory, Component title, CoreEntity core) {
            super(menu, inventory, title, 222, 206);
            this.core = core;
        }

        private void line(GuiGraphics g, int y, boolean done, Component text) {
            g.fill(10, y, 14, y + 8, done ? 0xFF2FB57A : 0xFFE08A2A);
            Look.fit(g, text, 18, y, 192, done ? 0xFF4FD69A : Look.TEXT);
        }

        @Override
        void draw(GuiGraphics g, int mouseX, int mouseY) {
            if (core.phase() == CoreEntity.Phase.BORN) {
                int y = 30;
                for (String each : new String[] {"1", "2", "3", "4"}) {
                    for (var part : font.split(Component.translatable("gui.atomwerk.core.born" + each), 200)) {
                        g.drawString(font, part, 10, y, Look.TEXT, false);
                        y += 10;
                    }
                    y += 6;
                }
                return;
            }
            int circle = CoreEntity.CIRCLE.size();
            line(g, 24, core.magnets() == circle, Component.translatable("gui.atomwerk.core.magnets", core.magnets(), circle));
            spots.add(new Spot(10, 22, 200, 11, null, List.of(Component.translatable("gui.atomwerk.core.magnets.hint"))));
            int lit = Long.bitCount(core.lit());
            line(g, 36, lit == Cell.ALL.length, Component.translatable("gui.atomwerk.core.table", lit, Cell.ALL.length));
            line(g, 48, core.energy() >= CoreEntity.ENERGY, Component.translatable("gui.atomwerk.core.energy", Look.number(core.energy()), Look.number(CoreEntity.ENERGY)));
            Look.bar(g, 18, 58, 192, 3, core.energy() / (double) CoreEntity.ENERGY, 0xFFE2554C);
            g.drawString(font, Component.translatable("gui.atomwerk.core.atoms"), 10, 67, Look.SOFT, false);
            for (Element e : Element.ALL) {
                int x = 10 + e.ordinal() % 11 * 18;
                int y = 78 + e.ordinal() / 11 * 21;
                int n = core.got(e);
                Look.chip(g, e, x, y, n >= CoreEntity.ATOMS);
                Look.bar(g, x, y + 17, 16, 2, n / (double) CoreEntity.ATOMS, Look.ACCENT);
                spots.add(new Spot(x, y, 16, 19, null, List.of(e.label(), Component.translatable("gui.atomwerk.amount", Look.number(n), Look.number(CoreEntity.ATOMS)).withColor(0x9FB4C0))));
            }
            g.drawString(font, Component.translatable("gui.atomwerk.core.samples"), 10, 123, Look.SOFT, false);
            int i = 0;
            for (Cell cell : Cell.ALL) {
                if (cell.ring != null) {
                    continue;
                }
                int x = 10 + i % 11 * 18;
                int y = 134 + i / 11 * 18;
                i++;
                boolean there = core.sample(cell);
                g.fill(x, y, x + 16, y + 16, there ? 0xFF000000 | Cell.color(cell.x, cell.y) : 0xFF18212A);
                g.drawString(font, cell.symbol, x + 8 - font.width(cell.symbol) / 2, y + 4, there ? 0xFFFFFFFF : 0xFF7F92A0, false);
                spots.add(new Spot(x, y, 16, 16, null, List.of(cell.label(), Component.translatable(there ? "gui.atomwerk.core.there" : "gui.atomwerk.core.insert").withColor(0x9FB4C0))));
            }
            boolean ready = core.phase() == CoreEntity.Phase.READY;
            button(g, 61, 180, 100, 18, Component.translatable(core.phase() == CoreEntity.Phase.COUNTDOWN ? "gui.atomwerk.core.running" : "gui.atomwerk.core.ignite"), ready ? 0xFFFFE27A : 0xFF6F8796, mouseX, mouseY,
                    ready ? () -> send(0) : null, ready ? List.of() : List.of(Component.translatable("gui.atomwerk.core.not_yet")));
        }
    }
}
