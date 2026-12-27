package io.github.stanis360.himmelszentrale.client;

import io.github.stanis360.himmelszentrale.HubConfig;
import io.github.stanis360.himmelszentrale.hub.StationView;
import io.github.stanis360.himmelszentrale.logic.MapLayout;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.himmelszentrale.screen.ScreenBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** Die Insel von oben mit allen Anlagen an ihrem Platz. Rechts daneben steht groß, was dich braucht. */
final class IslandMap {
    private static final int SKY = 0xFF0A1530;
    private static final int STARS = 90;
    /** Platz unter den Kacheln für die Zahlen und alles, was nicht auf der Karte ist. */
    private static final int OVERVIEW = 52;
    private static final int LINE = 12;
    private static final int SMALL_ICON = 12;

    private IslandMap() {}

    /** Die Anlagen, die nah genug am Bildschirm stehen. */
    private static List<StationView> onMap(ScreenBlockEntity screen, List<StationView> stations) {
        BlockPos here = screen.getBlockPos();
        return stations.stream().filter(station -> station.pos().filter(pos -> pos.dimension() == screen.getLevel().dimension()
                && Math.abs(pos.pos().getX() - here.getX()) <= MapLayout.REACH - 16 && Math.abs(pos.pos().getZ() - here.getZ()) <= MapLayout.REACH - 16).isPresent()).toList();
    }

    /** {@code null}, wenn hier Kacheln besser passen: zu klein, ausgeschaltet oder nichts in der Nähe. */
    @Nullable
    static MapLayout layout(ScreenBlockEntity screen, List<StationView> stations) {
        if (!HubConfig.ISLAND_MAP.get() || !MapLayout.isLarge(screen.width(), screen.height())) {
            return null;
        }
        int near = onMap(screen, stations).size();
        return near == 0 ? null : MapLayout.fit(screen.width(), screen.height(), near);
    }

    static void draw(Canvas canvas, MapLayout layout, ScreenBlockEntity screen) {
        List<StationView> stations = ClientHub.board().stations();
        ScreenRenderer.header(canvas, layout.width());
        List<StationView> near = onMap(screen, stations);
        map(canvas, layout, screen, near);
        side(canvas, layout, stations, stations.stream().filter(station -> !near.contains(station)).toList());
    }

    private static void map(Canvas canvas, MapLayout layout, ScreenBlockEntity screen, List<StationView> stations) {
        float left = MapLayout.GAP;
        float top = MapLayout.TOP;
        canvas.fill(left, top, layout.mapWidth(), layout.mapHeight(), SKY);
        canvas.raise();
        for (int i = 0; i < STARS; i++) {
            canvas.fill(left + (i * 73 + 11) % (layout.mapWidth() - 2), top + (i * 41 + 7) % (layout.mapHeight() - 2), 1, 1, i % 4 == 0 ? 0xFF51609C : 0xFF26335F);
        }
        canvas.raise();
        MapLayout.Area area = layout.area(stations.stream().map(station -> new int[] {x(station), z(station)}).toList());
        canvas.image(ClientTerrain.picture(screen.getLevel(), screen.getBlockPos(), area), left, top, layout.mapWidth(), layout.mapHeight());
        canvas.raise();
        canvas.text(Component.translatable("gui.himmelszentrale.north"), left + layout.mapWidth() - 9, top + 3, 1, Style.MUTED);

        int count = stations.size();
        float[] x = new float[count];
        float[] y = new float[count];
        float[] radius = new float[count];
        for (int i = 0; i < count; i++) {
            x[i] = (x(stations.get(i)) + 0.5f - area.x()) * area.scale();
            y[i] = (z(stations.get(i)) + 0.5f - area.z()) * area.scale();
            radius[i] = stations.get(i).isProblem() ? MapLayout.BIG_ICON + 1 : MapLayout.ICON;
        }
        float[] placeX = x.clone();
        float[] placeY = y.clone();
        layout.spread(x, y, radius);
        for (int i = 0; i < count; i++) {
            StationView station = stations.get(i);
            // Musste das Bild ausweichen, zeigt ein Punkt den echten Platz.
            if (Math.max(Math.abs(placeX[i] - x[i]), Math.abs(placeY[i] - y[i])) > radius[i]) {
                canvas.fill(left + placeX[i] - 1.5f, top + placeY[i] - 1.5f, 3, 3, color(station));
            }
        }
        canvas.raise();
        for (int i = 0; i < count; i++) {
            icon(canvas, stations.get(i), left + x[i], top + y[i]);
        }
        for (int i = 0; i < 4; i++) {
            canvas.lower();
        }
    }

    private static void icon(Canvas canvas, StationView station, float x, float y) {
        int color = color(station);
        float r = station.isProblem() ? MapLayout.BIG_ICON : MapLayout.ICON;
        if (station.isProblem()) {
            // Was stillsteht, atmet auch hier.
            float glow = station.state() == State.ALARM ? 0.55f + 0.2f * (float) Math.sin(Util.getMillis() % 2000 / 2000.0 * Math.PI * 2) : 0.45f;
            canvas.fill(x - r - 1, y - r - 1, 2 * r + 2, 2 * r + 2, Style.mix(SKY, color, glow));
        }
        canvas.raise();
        canvas.fill(x - r + 1, y - r + 1, 2 * r - 2, 2 * r - 2, color);
        canvas.raise();
        canvas.fill(x - r + 2, y - r + 2, 2 * r - 4, 2 * r - 4, Style.BACKGROUND);
        canvas.raise();
        canvas.item(station.icon(), x - r + 3, y - r + 3, 2 * r - 6);
        canvas.lower();
        canvas.lower();
        canvas.lower();
    }

    private static void side(Canvas canvas, MapLayout layout, List<StationView> stations, List<StationView> elsewhere) {
        float left = layout.sideX();
        float y = MapLayout.TOP;
        List<StationView> problems = stations.stream().filter(StationView::isProblem).toList();
        int perPage = layout.cards(OVERVIEW);
        int pages = Math.max(1, Math.ceilDiv(problems.size(), perPage));
        int page = ScreenRenderer.page(pages);
        for (StationView station : problems.subList(page * perPage, Math.min(problems.size(), (page + 1) * perPage))) {
            Card.draw(canvas, station, left, y, MapLayout.SIDE, MapLayout.CARD, false);
            y += MapLayout.CARD + MapLayout.GAP;
        }
        float bottom = layout.height() - MapLayout.GAP;
        canvas.fill(left, y, MapLayout.SIDE, bottom - y, Style.PANEL);
        canvas.raise();
        for (int i = 0; pages > 1 && i < pages; i++) {
            canvas.fill(left + MapLayout.SIDE / 2f - pages * 3 + i * 6, y + 2, 4, 1, i == page ? Style.GOLD : Style.EDGE);
        }
        overview(canvas, stations, elsewhere, left + 7, y + 7, bottom - 4);
        canvas.lower();
    }

    private static void overview(Canvas canvas, List<StationView> stations, List<StationView> elsewhere, float x, float y, float bottom) {
        float width = MapLayout.SIDE - 14;
        float column = 0;
        for (State state : List.of(State.GOOD, State.IDLE, State.ASLEEP)) {
            long count = stations.stream().filter(station -> station.state() == state).count();
            if (count == 0) {
                continue;
            }
            Component text = Component.literal(count + " ").append(Component.translatable("gui.himmelszentrale.state." + state.name().toLowerCase(Locale.ROOT)));
            float needs = canvas.font.width(text) + 20;
            if (column > 0 && column + needs - 8 > width) {
                column = 0;
                y += LINE;
            }
            canvas.text(Style.icon(state), x + column, y, 1, Style.color(state));
            canvas.text(text, x + column + 11, y, 1, Style.TEXT);
            column += needs;
        }
        y += LINE + 3;
        if (elsewhere.isEmpty() || y + 9 + SMALL_ICON > bottom) {
            return;
        }
        canvas.text(Component.translatable("gui.himmelszentrale.elsewhere"), x, y, 1, Style.MUTED);
        y += 10;
        List<StationView> shown = new ArrayList<>(elsewhere);
        int fits = (int) (width / (SMALL_ICON + 5)) * Math.max(1, (int) ((bottom - y) / (SMALL_ICON + 4)));
        for (int i = 0; i < Math.min(shown.size(), fits); i++) {
            int perRow = (int) (width / (SMALL_ICON + 5));
            float left = x + i % perRow * (SMALL_ICON + 5);
            float top = y + i / perRow * (SMALL_ICON + 4);
            canvas.item(shown.get(i).icon(), left, top, SMALL_ICON);
            canvas.fill(left, top + SMALL_ICON, SMALL_ICON, 1, color(shown.get(i)));
        }
    }

    private static int color(StationView station) {
        return station.muted() ? Style.MUTED : Style.color(station.state());
    }

    private static int x(StationView station) {
        return station.pos().orElseThrow().pos().getX();
    }

    private static int z(StationView station) {
        return station.pos().orElseThrow().pos().getZ();
    }
}
