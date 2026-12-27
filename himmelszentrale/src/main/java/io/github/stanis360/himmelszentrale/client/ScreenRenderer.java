package io.github.stanis360.himmelszentrale.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.himmelszentrale.HubConfig;
import io.github.stanis360.himmelszentrale.hub.StationView;
import io.github.stanis360.himmelszentrale.logic.CardGrid;
import io.github.stanis360.himmelszentrale.logic.MapLayout;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.himmelszentrale.net.BoardPayload;
import io.github.stanis360.himmelszentrale.screen.ScreenBlock;
import io.github.stanis360.himmelszentrale.screen.ScreenBlockEntity;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Malt die Zentrale auf den Bildschirm. Das macht nur die Tafel oben links, für alle anderen mit. */
final class ScreenRenderer implements BlockEntityRenderer<ScreenBlockEntity> {
    /** So breit ist der Rahmen am Rand, in Blöcken. */
    private static final float FRAME = 1 / 16f;
    private static final float GLASS = -0.5f + ScreenBlock.DEPTH / 16f + 0.004f;
    /** Ein Bildschirm, der für Kacheln zu schmal ist, zeigt nur, ob alles gut ist. */
    private static final int SMALL_UNITS = 40;

    @Override
    public void render(ScreenBlockEntity screen, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!screen.isController() || screen.getLevel() == null) {
            return;
        }
        List<StationView> stations = ClientHub.board().stations();
        MapLayout map = IslandMap.layout(screen, stations);
        CardGrid grid = CardGrid.fit(screen.width(), screen.height(), stations.size());
        int units = map != null ? map.units() : grid == null ? SMALL_UNITS : grid.units();
        Direction facing = screen.getBlockState().getValue(ScreenBlock.FACING);

        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        pose.translate(-0.5f + FRAME, 0.5f - FRAME, GLASS);
        // Das Bild ist um den Rahmen kleiner als die Tafeln, bleibt aber in ganzen Blöcken gerechnet.
        float fitX = (screen.width() - 2 * FRAME) / screen.width();
        float fitY = (screen.height() - 2 * FRAME) / screen.height();
        float fit = Math.min(fitX, fitY);
        pose.scale(fit / units, -fit / units, 1f / units);
        float width = (screen.width() - 2 * FRAME) * units / fit;
        float height = (screen.height() - 2 * FRAME) * units / fit;

        WorldCanvas canvas = new WorldCanvas(pose, buffers, screen.getLevel(), units);
        if (!ClientHub.isFresh()) {
            canvas.textCentered(Component.literal("…"), width / 2, height / 2 - 4, 1, Style.MUTED);
        } else if (map != null) {
            pose.translate((width - map.width()) / 2, 0, 0);
            IslandMap.draw(canvas, map, screen);
        } else if (grid == null) {
            summary(canvas, width, height);
        } else {
            pose.translate((width - grid.width()) / 2, 0, 0);
            board(canvas, grid);
        }
        pose.popPose();
    }

    private static void summary(Canvas canvas, float width, float height) {
        List<StationView> stations = ClientHub.board().stations();
        long problems = stations.stream().filter(StationView::isProblem).count();
        State worst = worst(stations);
        canvas.textCentered(Style.icon(worst), width / 2, height / 2 - 13, 2, Style.color(worst));
        Component text = problems == 0 ? Component.translatable("gui.himmelszentrale.fine_short") : Component.literal(String.valueOf(problems));
        canvas.textCentered(text, width / 2, height / 2 + 6, 1, Style.TEXT);
    }

    /** Das Schlimmste, was gerade los ist. Ohne Problem ist alles gut, auch wenn etwas wartet. */
    static State worst(List<StationView> stations) {
        return stations.stream().filter(StationView::isProblem).map(StationView::state).max(State::compareTo).orElse(State.GOOD);
    }

    /** Welche von mehreren Seiten gerade dran ist. */
    static int page(int pages) {
        return (int) (Util.getMillis() / 1000 / HubConfig.PAGE_SECONDS.get() % pages);
    }

    /** Oben links, ob alles gut ist, oben rechts der Strom. */
    static void header(Canvas canvas, float width) {
        BoardPayload board = ClientHub.board();
        List<StationView> stations = board.stations();
        long problems = stations.stream().filter(StationView::isProblem).count();
        State worst = worst(stations);
        float right = width - CardGrid.GAP;
        if (board.power() > 0) {
            Component power = Style.rate(board.power());
            canvas.textRight(power, right, 5, 1, Style.POWER);
            right -= canvas.font.width(power) + 9;
            canvas.text(Style.BOLT, right, 5, 1, Style.POWER);
            right -= 6;
        }
        canvas.text(Style.icon(worst), CardGrid.GAP + 1, 5, 1, Style.color(worst));
        Component title = stations.isEmpty() ? Component.translatable("gui.himmelszentrale.title")
                : problems == 0 ? Component.translatable("gui.himmelszentrale.fine")
                : problems == 1 ? Component.translatable("gui.himmelszentrale.problem") : Component.translatable("gui.himmelszentrale.problems", problems);
        canvas.fitted(title, CardGrid.GAP + 13, 5, right - CardGrid.GAP - 13, 1, problems == 0 ? Style.GOLD : Style.color(worst));
    }

    private static void board(Canvas canvas, CardGrid grid) {
        List<StationView> stations = ClientHub.board().stations();
        int pages = grid.pages(stations.size());
        int page = page(pages);
        header(canvas, grid.width());

        if (stations.isEmpty()) {
            int y = CardGrid.HEADER + 6;
            for (var line : canvas.font.split(Component.translatable("gui.himmelszentrale.empty"), grid.width() - 12)) {
                canvas.text(line, 6, y, 1, Style.MUTED);
                y += 10;
            }
        }
        int first = page * grid.perPage();
        for (int i = first; i < Math.min(stations.size(), first + grid.perPage()); i++) {
            Card.draw(canvas, stations.get(i), grid.x(i - first), grid.y(i - first), grid.cardWidth(), grid.cardHeight(), false);
        }
        for (int i = 0; pages > 1 && i < pages; i++) {
            canvas.fill(grid.width() / 2f - pages * 3 + i * 6, grid.height() - 1.5f, 4, 1, i == page ? Style.GOLD : Style.EDGE);
        }
    }

    @Override
    public int getViewDistance() {
        return HubConfig.VIEW_DISTANCE.get();
    }

    @Override
    public boolean shouldRender(ScreenBlockEntity screen, Vec3 camera) {
        if (!screen.isController()) {
            return false;
        }
        Direction facing = screen.getBlockState().getValue(ScreenBlock.FACING);
        AABB box = getRenderBoundingBox(screen);
        // Von hinten ist nichts zu sehen, das spart die ganze Schrift.
        Vec3 toCamera = camera.subtract(Vec3.atCenterOf(screen.getBlockPos()));
        return toCamera.x * facing.getStepX() + toCamera.z * facing.getStepZ() > -0.5 && box.distanceToSqr(camera) < (double) getViewDistance() * getViewDistance();
    }

    @Override
    public boolean shouldRenderOffScreen(ScreenBlockEntity screen) {
        return screen.width() * screen.height() > 1;
    }

    @Override
    public AABB getRenderBoundingBox(ScreenBlockEntity screen) {
        BlockPos pos = screen.getBlockPos();
        if (!screen.isController()) {
            return new AABB(pos);
        }
        Direction right = screen.getBlockState().getValue(ScreenBlock.FACING).getCounterClockWise();
        return AABB.encapsulatingFullBlocks(pos, pos.relative(right, screen.width() - 1).below(screen.height() - 1));
    }
}
