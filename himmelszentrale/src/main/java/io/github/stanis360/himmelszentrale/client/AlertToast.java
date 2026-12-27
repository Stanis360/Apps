package io.github.stanis360.himmelszentrale.client;

import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.himmelszentrale.net.AlertPayload;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.util.FormattedCharSequence;

/** Meldung oben rechts, wenn etwas stehen geblieben ist. */
final class AlertToast implements Toast {
    private static final int SHOW_MILLIS = 7000;
    private static final int WIDTH = 176;
    private static final int LINE = 10;

    private final AlertPayload alert;
    private final List<FormattedCharSequence> lines;

    AlertToast(AlertPayload alert) {
        this.alert = alert;
        List<FormattedCharSequence> all = net.minecraft.client.Minecraft.getInstance().font.split(alert.text(), WIDTH - 34);
        lines = all.subList(0, Math.min(2, all.size()));
    }

    @Override
    public Visibility render(GuiGraphics g, ToastComponent toasts, long millis) {
        int red = Style.color(State.ALARM);
        g.fill(0, 0, WIDTH, height(), Style.EDGE);
        g.fill(1, 1, WIDTH - 1, height() - 1, Style.BACKGROUND);
        g.fill(1, 1, 3, height() - 1, red);
        GuiCanvas canvas = new GuiCanvas(g);
        canvas.item(alert.icon(), 8, (height() - 16) / 2f, 16);
        canvas.fitted(alert.title(), 30, 7, WIDTH - 36, 1, Style.TEXT);
        for (int i = 0; i < lines.size(); i++) {
            canvas.text(lines.get(i), 30, 18 + i * LINE, 1, red);
        }
        return millis >= SHOW_MILLIS * toasts.getNotificationDisplayTimeMultiplier() ? Visibility.HIDE : Visibility.SHOW;
    }

    @Override
    public int width() {
        return WIDTH;
    }

    @Override
    public int height() {
        return 22 + lines.size() * LINE;
    }
}
