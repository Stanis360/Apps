package io.github.stanis360.himmelszentrale.client;

import io.github.stanis360.himmelszentrale.hub.Gauge;
import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Hub;
import io.github.stanis360.himmelszentrale.hub.StationView;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.himmelszentrale.net.BoardPayload;
import io.github.stanis360.himmelszentrale.net.EditPayload;
import io.github.stanis360.himmelszentrale.net.RequestPayload;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/** Die Zentrale als Menü, vom Tablet und vom Bildschirm aus. Links alle Anlagen, rechts eine genauer oder der Strom. */
final class HubScreen extends Screen {
    private static final int MAX_WIDTH = 460;
    private static final int MAX_HEIGHT = 290;
    private static final int HEADER = 20;
    private static final int TABS = 15;
    private static final int GAP = 4;
    private static final int SIDE = 152;
    private static final int CARD_WIDTH = 112;
    private static final int CARD_HEIGHT = 32;
    private static final int BUTTON = 15;
    private static final int GRAPH = 46;
    private static final int LINE = 10;

    private record Tab(Component title, int count, Predicate<StationView> filter, boolean problem) {}

    /** Etwas Anklickbares. Wird bei jedem Bild neu gesammelt, passt also immer zu dem, was zu sehen ist. */
    private record Spot(int x, int y, int width, int height, @Nullable Component hint, @Nullable Runnable action) {
        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        }
    }

    private final List<Spot> spots = new ArrayList<>();
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    private int tab;
    private int selected = -1;
    private double scroll;
    private double sideScroll;
    private int maxScroll;
    private int maxSideScroll;
    @Nullable
    private EditBox nameBox;

    HubScreen() {
        super(Component.translatable("gui.himmelszentrale.title"));
    }

    @Override
    protected void init() {
        panelWidth = Math.min(width - 16, MAX_WIDTH);
        panelHeight = Math.min(height - 16, MAX_HEIGHT);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        String typed = nameBox == null ? null : nameBox.getValue();
        nameBox = null;
        if (typed != null) {
            startNaming(typed);
        }
    }

    // ---------------------------------------------------------------- Aufteilung

    private int listTop() {
        return top + HEADER + TABS + GAP;
    }

    private int bottom() {
        return top + panelHeight - 6;
    }

    private int listLeft() {
        return left + 6;
    }

    private int listWidth() {
        return panelWidth - SIDE - 12 - GAP;
    }

    private int sideLeft() {
        return left + panelWidth - 6 - SIDE;
    }

    private static List<Tab> tabs(List<StationView> stations) {
        List<Tab> tabs = new ArrayList<>();
        tabs.add(tab(Component.translatable("gui.himmelszentrale.tab.all"), stations, s -> true, false));
        tabs.add(tab(Component.translatable("gui.himmelszentrale.tab.problems"), stations, StationView::isProblem, true));
        for (Group group : Group.values()) {
            tabs.add(tab(group.title(), stations, s -> s.group() == group, false));
        }
        return tabs;
    }

    private static Tab tab(Component title, List<StationView> stations, Predicate<StationView> filter, boolean problem) {
        return new Tab(title, (int) stations.stream().filter(filter).count(), filter, problem);
    }

    @Nullable
    private StationView selected() {
        return ClientHub.board().stations().stream().filter(s -> s.id() == selected).findFirst().orElse(null);
    }

    // ---------------------------------------------------------------- Zeichnen

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        g.fill(left, top, left + panelWidth, top + panelHeight, Style.GOLD);
        g.fill(left + 1, top + 1, left + panelWidth - 1, top + panelHeight - 1, Style.BACKGROUND);
        for (int i = 0; i < 60; i++) {
            int x = left + 2 + (i * 61 + 13) % (panelWidth - 4);
            int y = top + 2 + (i * 47 + 9) % (panelHeight - 4);
            g.fill(x, y, x + 1, y + 1, i % 5 == 0 ? 0xFF6C76AE : 0xFF2A325A);
        }
        spots.clear();
        GuiCanvas canvas = new GuiCanvas(g);
        BoardPayload board = ClientHub.board();
        List<Tab> tabs = tabs(board.stations());
        header(canvas, board);
        tabs(canvas, tabs, mouseX, mouseY);
        list(g, canvas, board.stations().stream().filter(tabs.get(tab).filter).toList(), mouseX, mouseY);
        g.fill(sideLeft(), listTop(), sideLeft() + SIDE, bottom(), Style.PANEL);
        StationView station = selected();
        if (station == null) {
            overview(canvas, board, mouseX, mouseY);
        } else {
            details(g, canvas, station, mouseX, mouseY);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        for (Spot spot : spots) {
            if (spot.hint != null && spot.contains(mouseX, mouseY)) {
                g.renderTooltip(font, font.split(spot.hint, 180), mouseX, mouseY);
            }
        }
    }

    private void header(Canvas canvas, BoardPayload board) {
        canvas.text(title, left + 8, top + 7, 1, Style.GOLD);
        long problems = board.stations().stream().filter(StationView::isProblem).count();
        State worst = ScreenRenderer.worst(board.stations());
        if (!board.stations().isEmpty()) {
            Component text = problems == 0 ? Component.translatable("gui.himmelszentrale.fine")
                    : problems == 1 ? Component.translatable("gui.himmelszentrale.problem") : Component.translatable("gui.himmelszentrale.problems", problems);
            int right = left + panelWidth - 8;
            canvas.textRight(text, right, top + 7, 1, Style.color(worst));
            canvas.text(Style.icon(worst), right - font.width(text) - 11, top + 7, 1, Style.color(worst));
        }
    }

    private void tabs(Canvas canvas, List<Tab> tabs, int mouseX, int mouseY) {
        int x = listLeft();
        int y = top + HEADER;
        for (int i = 0; i < tabs.size(); i++) {
            Tab each = tabs.get(i);
            Component text = Component.empty().append(each.title).append(" " + each.count);
            int w = font.width(text) + 10;
            int index = i;
            Spot spot = new Spot(x, y, w, TABS, null, () -> {
                tab = index;
                scroll = 0;
            });
            spots.add(spot);
            boolean active = i == tab;
            canvas.fill(x, y, w, TABS, active ? Style.EDGE : spot.contains(mouseX, mouseY) ? Style.PANEL_HOVER : Style.PANEL);
            if (active) {
                canvas.fill(x, y + TABS - 1, w, 1, Style.GOLD);
            }
            int color = each.problem && each.count > 0 ? Style.color(State.WARN) : active ? Style.TEXT : Style.MUTED;
            canvas.text(text, x + 5, y + 4, 1, color);
            x += w + 2;
        }
    }

    private void list(GuiGraphics g, Canvas canvas, List<StationView> stations, int mouseX, int mouseY) {
        int x0 = listLeft();
        int y0 = listTop();
        int w = listWidth();
        int h = bottom() - y0;
        if (stations.isEmpty()) {
            boolean none = ClientHub.board().stations().isEmpty();
            int y = y0 + 8;
            for (var line : font.split(Component.translatable(none ? "gui.himmelszentrale.empty" : "gui.himmelszentrale.empty_tab"), w - 12)) {
                canvas.text(line, x0 + 6, y, 1, Style.MUTED);
                y += LINE;
            }
            maxScroll = 0;
            return;
        }
        int columns = Math.max(1, (w + GAP) / (CARD_WIDTH + GAP));
        int rows = Math.ceilDiv(stations.size(), columns);
        maxScroll = Math.max(0, rows * (CARD_HEIGHT + GAP) - GAP - h);
        scroll = Mth.clamp(scroll, 0, maxScroll);
        int inner = maxScroll > 0 ? w - 5 : w;
        int cardWidth = (inner - (columns - 1) * GAP) / columns;
        boolean over = mouseX >= x0 && mouseX < x0 + inner && mouseY >= y0 && mouseY < y0 + h;
        g.enableScissor(x0, y0, x0 + w, y0 + h);
        for (int i = 0; i < stations.size(); i++) {
            StationView station = stations.get(i);
            int x = x0 + i % columns * (cardWidth + GAP);
            int y = y0 + i / columns * (CARD_HEIGHT + GAP) - (int) scroll;
            if (y + CARD_HEIGHT < y0 || y > y0 + h) {
                continue;
            }
            int visibleTop = Math.max(y, y0);
            Spot spot = new Spot(x, visibleTop, cardWidth, Math.min(y + CARD_HEIGHT, y0 + h) - visibleTop, null, () -> select(station.id()));
            spots.add(spot);
            Card.draw(canvas, station, x, y, cardWidth, CARD_HEIGHT, over && spot.contains(mouseX, mouseY));
            if (station.id() == selected) {
                g.renderOutline(x, y, cardWidth, CARD_HEIGHT, Style.GOLD);
            }
        }
        g.disableScissor();
        scrollbar(canvas, x0 + w - 2, y0, h, scroll, maxScroll);
    }

    private static void scrollbar(Canvas canvas, int x, int y, int height, double scroll, int max) {
        if (max > 0) {
            int size = Math.max(12, height * height / (height + max));
            canvas.fill(x, y, 2, height, Style.TRACK);
            canvas.fill(x, y + (int) ((height - size) * scroll / max), 2, size, Style.EDGE);
        }
    }

    // ---------------------------------------------------------------- Rechts: Übersicht

    private void overview(Canvas canvas, BoardPayload board, int mouseX, int mouseY) {
        int x = sideLeft() + 7;
        int right = sideLeft() + SIDE - 7;
        int y = listTop() + 7;
        canvas.text(Component.translatable("gui.himmelszentrale.power"), x, y, 1, Style.MUTED);
        y += 12;
        canvas.text(Style.rate(board.power()), x, y, 1.5f, Style.POWER);
        y += 18;
        graph(canvas, board.history(), x, y, right - x, mouseX, mouseY);
        y += GRAPH + 3;
        canvas.text(Component.translatable("gui.himmelszentrale.history", Math.max(1, Math.round(board.history().length * Hub.HISTORY_SECONDS / 60f))), x, y, 1, Style.MUTED);
        y += 16;
        for (State state : new State[] {State.GOOD, State.IDLE, State.ASLEEP, State.WARN, State.ALARM}) {
            long count = board.stations().stream().filter(s -> s.state() == state).count();
            if (count > 0 && y + 9 < bottom()) {
                canvas.text(Style.icon(state), x, y, 1, Style.color(state));
                canvas.fitted(Component.translatable("gui.himmelszentrale.state." + state.name().toLowerCase(java.util.Locale.ROOT)), x + 12, y, right - x - 32, 1, Style.TEXT);
                canvas.textRight(Component.literal(String.valueOf(count)), right, y, 1, Style.TEXT);
                y += 11;
            }
        }
        List<net.minecraft.util.FormattedCharSequence> hint = font.split(Component.translatable("gui.himmelszentrale.hint"), right - x);
        int hintTop = bottom() - 5 - hint.size() * LINE;
        if (hintTop > y + 2) {
            for (int i = 0; i < hint.size(); i++) {
                canvas.text(hint.get(i), x, hintTop + i * LINE, 1, Style.MUTED);
            }
        }
    }

    private void graph(Canvas canvas, long[] history, int x, int y, int width, int mouseX, int mouseY) {
        canvas.fill(x, y, width, GRAPH, Style.TRACK);
        long max = Math.max(1, Arrays.stream(history).max().orElse(1));
        for (int i = 0; i < history.length; i++) {
            // Das Neueste steht immer ganz rechts.
            int slot = Hub.HISTORY - history.length + i;
            int from = x + slot * width / Hub.HISTORY;
            int to = x + (slot + 1) * width / Hub.HISTORY;
            int h = (int) Math.round((GRAPH - 4) * (history[i] / (double) max));
            boolean over = mouseX >= from && mouseX < to && mouseY >= y && mouseY < y + GRAPH;
            if (over) {
                int ago = (history.length - i) * Hub.HISTORY_SECONDS;
                spots.add(new Spot(from, y, to - from, GRAPH, Component.translatable("gui.himmelszentrale.history_at", Style.rate(history[i]), Style.duration(ago)), null));
            }
            canvas.fill(from, y + GRAPH - h, to - from, h, over ? 0xFF8C7A3A : 0xFF4D4526);
            if (history[i] > 0) {
                canvas.fill(from, y + GRAPH - h - 1, to - from, 1, Style.POWER);
            }
        }
    }

    // ---------------------------------------------------------------- Rechts: eine Anlage

    private void details(GuiGraphics g, Canvas canvas, StationView station, int mouseX, int mouseY) {
        int x = sideLeft() + 7;
        int right = sideLeft() + SIDE - 7;
        int buttons = bottom() - 5 - BUTTON;
        int y0 = listTop() + 6;
        int areaBottom = buttons - 4;
        canvas.item(station.icon(), x, y0, 16);
        if (nameBox == null) {
            canvas.fitted(station.name(), x + 21, y0 + 4, right - x - 33, 1, Style.GOLD);
        }
        Spot close = new Spot(right - 8, y0 + 2, 11, 12, null, () -> select(-1));
        spots.add(close);
        canvas.text(Component.literal("×"), right - 5, y0 + 4, 1, close.contains(mouseX, mouseY) ? Style.TEXT : Style.MUTED);

        int clipTop = y0 + 20;
        g.enableScissor(sideLeft(), clipTop, sideLeft() + SIDE, areaBottom);
        int y = clipTop + 1 - (int) sideScroll;
        int start = y;
        y = paragraph(canvas, station.headline(), x, y, right - x, Style.color(station.state())) + 2;
        for (Component note : station.notes()) {
            y = paragraph(canvas, note, x, y, right - x, Style.MUTED) + 2;
        }
        y += 3;
        for (Gauge gauge : station.gauges()) {
            Component value = Style.value(gauge);
            int valueWidth = font.width(value);
            boolean narrow = font.width(gauge.label()) + valueWidth + 6 > right - x;
            canvas.fitted(gauge.label(), x, y, narrow ? right - x : right - x - valueWidth - 6, 1, Style.TEXT);
            y += narrow ? LINE : 0;
            canvas.textRight(value, right, y, 1, gauge.unit() == Gauge.Unit.ENERGY_RATE ? Style.POWER : Style.MUTED);
            y += LINE;
            if (gauge.share() >= 0) {
                canvas.bar(x, y, right - x, 3, gauge.share(), gauge.color());
                y += 5;
            }
            if (gauge.secondsLeft() > 0) {
                canvas.text(Style.CLOCK, x, y + 1, 1, Style.MUTED);
                canvas.fitted(Component.translatable("gui.himmelszentrale.lasts", Style.duration(gauge.secondsLeft())), x + 11, y + 1, right - x - 11, 1, Style.MUTED);
                y += LINE + 1;
            }
            y += 3;
        }
        if (station.pos().isPresent()) {
            y = place(canvas, station.pos().get(), x, y + 2, right - x);
        }
        g.disableScissor();
        maxSideScroll = Math.max(0, y - start - (areaBottom - clipTop - 2));
        sideScroll = Mth.clamp(sideScroll, 0, maxSideScroll);
        scrollbar(canvas, sideLeft() + SIDE - 4, clipTop, areaBottom - clipTop, sideScroll, maxSideScroll);

        boolean placed = station.pos().isPresent();
        int w = (right - x - (placed ? 2 : 1) * 3) / (placed ? 3 : 2);
        int bx = x;
        if (placed) {
            button(canvas, "show", bx, buttons, w, mouseX, mouseY, () -> {
                Marker.set(station.pos().get(), station.name());
                onClose();
            });
            bx += w + 3;
        }
        button(canvas, nameBox == null ? "name" : "save", bx, buttons, w, mouseX, mouseY, () -> {
            if (nameBox == null) {
                startNaming(station.number() == 0 ? station.title().getString() : "");
            } else {
                saveName();
            }
        });
        bx += w + 3;
        button(canvas, station.muted() ? "unmute" : "mute", bx, buttons, right - bx, mouseX, mouseY,
                () -> PacketDistributor.sendToServer(new EditPayload(station.id(), Optional.empty())));
    }

    private int place(Canvas canvas, GlobalPos pos, int x, int y, int width) {
        boolean here = minecraft != null && minecraft.player != null && minecraft.player.level().dimension() == pos.dimension();
        Component where = here ? Component.translatable("gui.himmelszentrale.distance", Math.round(Math.sqrt(pos.pos().distToCenterSqr(minecraft.player.position()))))
                : Marker.dimension(pos);
        canvas.fitted(where, x, y, width, 1, Style.MUTED);
        canvas.fitted(Component.literal(pos.pos().getX() + ", " + pos.pos().getY() + ", " + pos.pos().getZ()), x, y + LINE, width, 1, Style.MUTED);
        return y + 2 * LINE;
    }

    private int paragraph(Canvas canvas, Component text, int x, int y, int width, int color) {
        for (var line : font.split(text, width)) {
            canvas.text(line, x, y, 1, color);
            y += LINE;
        }
        return y;
    }

    private void button(Canvas canvas, String key, int x, int y, int width, int mouseX, int mouseY, Runnable action) {
        Spot spot = new Spot(x, y, width, BUTTON, Component.translatable("gui.himmelszentrale." + key + ".hint"), action);
        spots.add(spot);
        boolean over = spot.contains(mouseX, mouseY);
        canvas.fill(x, y, width, BUTTON, over ? Style.GOLD : Style.EDGE);
        canvas.fill(x + 1, y + 1, width - 2, BUTTON - 2, over ? Style.PANEL_HOVER : Style.BACKGROUND);
        canvas.textCentered(Component.translatable("gui.himmelszentrale." + key), x + width / 2f, y + 4, 1, Style.TEXT);
    }

    // ---------------------------------------------------------------- Bedienen

    private void select(int id) {
        stopNaming();
        selected = selected == id ? -1 : id;
        sideScroll = 0;
    }

    private void startNaming(String text) {
        nameBox = new EditBox(font, sideLeft() + 27, listTop() + 6, SIDE - 46, 16, Component.translatable("gui.himmelszentrale.name"));
        nameBox.setMaxLength(Hub.MAX_NAME);
        nameBox.setValue(text);
        addRenderableWidget(nameBox);
        setFocused(nameBox);
        nameBox.setHighlightPos(0);
    }

    private void stopNaming() {
        if (nameBox != null) {
            removeWidget(nameBox);
            nameBox = null;
        }
    }

    private void saveName() {
        StationView station = selected();
        if (nameBox != null && station != null) {
            // Der Name des Blocks ist kein eigener Name, sonst fehlte später die Nummer.
            String name = nameBox.getValue().strip();
            PacketDistributor.sendToServer(new EditPayload(selected, Optional.of(name.equals(station.icon().getHoverName().getString()) ? "" : name)));
        }
        stopNaming();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (button == 0) {
            for (Spot spot : List.copyOf(spots)) {
                if (spot.action != null && spot.contains(mouseX, mouseY)) {
                    minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
                    spot.action.run();
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX >= sideLeft()) {
            sideScroll = Mth.clamp(sideScroll - scrollY * LINE, 0, maxSideScroll);
        } else {
            scroll = Mth.clamp(scroll - scrollY * (CARD_HEIGHT + GAP) / 2, 0, maxScroll);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (nameBox != null) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                saveName();
                return true;
            }
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                stopNaming();
                return true;
            }
            return super.keyPressed(key, scan, modifiers) || nameBox.canConsumeInput();
        }
        if (super.keyPressed(key, scan, modifiers)) {
            return true;
        }
        if (minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return false;
    }

    @Override
    public void removed() {
        PacketDistributor.sendToServer(new RequestPayload(false));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
