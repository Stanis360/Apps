package io.github.stanis360.himmelsfluegel.client;

import io.github.stanis360.himmelsfluegel.logic.Look;
import io.github.stanis360.himmelsfluegel.logic.Trick;
import io.github.stanis360.himmelsfluegel.logic.WingMath;
import io.github.stanis360.himmelsfluegel.net.WingAction;
import io.github.stanis360.himmelsfluegel.net.WingAction.Op;
import io.github.stanis360.himmelsfluegel.wings.Flight;
import io.github.stanis360.himmelsfluegel.wings.Growth;
import io.github.stanis360.himmelsfluegel.wings.Wings;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Das Menü: links wachsen, rechts die Tricks, unten das Aussehen. */
public final class WingScreen extends Screen {
    private static final int WIDTH = 388;
    private static final int HEIGHT = 240;
    // Farben im Reinraum-Stil: helle Platten, feine Fugen, ein kühles Blau
    private static final int TEXT = 0xFF2B3946;
    private static final int SOFT = 0xFF5F6F7D;
    private static final int DIM = 0xFF93A1AD;
    private static final int GOOD = 0xFF1E8F52;
    private static final int BAD = 0xFFD6453F;
    private static final int BLUE = 0xFF18A5D6;
    private static final int LINE = 0xFFB4C0CA;
    private static final int EDGE = 0xFF5C6B78;
    private static final int PLATE = 0xFFE9EEF2;
    private static final int CARD = 0xFFF8FBFD;
    private static final int FIELD = 0xFFCAD4DC;
    private static final int KEY = 0xFFDDE5EB;
    private static final int WHITE = 0xFFFFFFFF;

    private record Hit(int x, int y, int width, int height, @Nullable Runnable action, List<Component> tip) {
        boolean at(double mouseX, double mouseY) {
            return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
        }
    }

    private final List<Hit> hits = new ArrayList<>();
    private float scale = 1;
    private float left;
    private float top;
    private double mouseX;
    private double mouseY;

    WingScreen() {
        super(Component.translatable("item.himmelsfluegel.wings"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        // Passt auch in kleine Fenster und zu großen Menügrößen.
        scale = Math.min(1, Math.min(width / (WIDTH + 6f), height / (HEIGHT + 6f)));
        left = (width - WIDTH * scale) / 2;
        top = (height - HEIGHT * scale) / 2;
    }

    @Override
    public void tick() {
        if (minecraft.player == null || !Wings.of(minecraft.player).worn()) {
            onClose();
        }
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("gui.himmelsfluegel." + key, args);
    }

    private void send(Op op, int value) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
        PacketDistributor.sendToServer(new WingAction(op, value));
    }

    // ---------------------------------------------------------------- Zeichenhilfen

    private boolean add(int x, int y, int w, int h, @Nullable Runnable action, Component... tip) {
        Hit hit = new Hit(x, y, w, h, action, List.of(tip));
        hits.add(hit);
        return hit.at(mouseX, mouseY);
    }

    private static void fill(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + h, color);
    }

    private static void panel(GuiGraphics g, int x, int y, int w, int h, int color) {
        fill(g, x - 1, y - 1, w + 2, h + 2, LINE);
        fill(g, x, y, w, h, color);
    }

    /** Schreibt in höchstens dieser Breite, zu lange Texte werden kleiner. */
    private void write(GuiGraphics g, Component text, int x, int y, int width, int color) {
        float size = Math.min(1, (float) width / Math.max(1, font.width(text)));
        g.pose().pushPose();
        g.pose().translate(x, y + (1 - size) * 4, 0);
        g.pose().scale(size, size, 1);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    private void centered(GuiGraphics g, Component text, int x, int y, int width, int color) {
        int w = Math.min(width, font.width(text));
        write(g, text, x + (width - w) / 2, y, width, color);
    }

    private void button(GuiGraphics g, int x, int y, int w, int h, boolean over, int color) {
        fill(g, x, y, w, h, over ? BLUE : EDGE);
        fill(g, x + 1, y + 1, w - 2, h - 2, color);
    }

    // ---------------------------------------------------------------- Ablauf

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        LocalPlayer player = minecraft.player;
        Wings wings = Wings.of(player);
        if (!wings.worn()) {
            return;
        }
        mouseX = (mx - left) / scale;
        mouseY = (my - top) / scale;
        hits.clear();
        g.pose().pushPose();
        g.pose().translate(left, top, 0);
        g.pose().scale(scale, scale, 1);
        frame(g);
        head(g, player, wings);
        growth(g, player, wings);
        tricks(g, wings);
        looks(g, wings);
        preview(g, player, partial);
        g.pose().popPose();
        for (Hit hit : hits) {
            if (hit.at(mouseX, mouseY) && !hit.tip.isEmpty()) {
                List<FormattedCharSequence> lines = new ArrayList<>();
                hit.tip.forEach(t -> lines.addAll(font.split(t, 200)));
                g.renderTooltip(font, lines, mx, my);
                break;
            }
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        double x = (mx - left) / scale;
        double y = (my - top) / scale;
        for (Hit hit : hits) {
            if (button == 0 && hit.action != null && hit.at(x, y)) {
                hit.action.run();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (HimmelsfluegelClient.KEY.matches(key, scan) || minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    private static void frame(GuiGraphics g) {
        fill(g, 1, 0, WIDTH - 2, HEIGHT, EDGE);
        fill(g, 0, 1, WIDTH, HEIGHT - 2, EDGE);
        fill(g, 1, 1, WIDTH - 2, HEIGHT - 2, LINE);
        fill(g, 1, 1, WIDTH - 3, HEIGHT - 3, CARD);
        fill(g, 2, 2, WIDTH - 4, HEIGHT - 4, PLATE);
    }

    private void head(GuiGraphics g, LocalPlayer player, Wings wings) {
        g.pose().pushPose();
        g.pose().translate(12, 10, 0);
        g.pose().scale(1.4f, 1.4f, 1);
        write(g, title(wings), 0, 0, 82, TEXT);
        g.pose().popPose();
        Component level = text("level", wings.stage());
        write(g, level, 136, 13, 50, GOOD);
        write(g, text("stage." + wings.stage()), 140 + Math.min(50, font.width(level)), 13, 54, TEXT);
        if (!wings.knows(Trick.BOOST)) {
            return;
        }
        Component name = text("wind");
        write(g, name, 284 - Math.min(40, font.width(name)), 13, 40, SOFT);
        panel(g, 290, 13, 86, 7, FIELD);
        Flight flight = Flight.of(player);
        fill(g, 290, 13, Math.round(86 * flight.wind), 7, flight.spent ? 0xFFE58A1F : BLUE);
        boolean tail = Flight.tailwind(player);
        add(244, 10, 134, 13, null, text("wind").copy().withStyle(ChatFormatting.AQUA), text("wind.tip", Math.round(1 / WingMath.windUse(wings.stage(), tail) / 20)).copy().withStyle(ChatFormatting.GRAY),
                text(tail ? "tailwind.on" : "tailwind.off").copy().withStyle(tail ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
    }

    private static Component title(Wings wings) {
        return text("title." + wings.style().id());
    }

    private void preview(GuiGraphics g, LocalPlayer player, float partial) {
        int x = 11;
        int y = 28;
        fill(g, x - 1, y - 1, 140, 120, LINE);
        g.fillGradient(x, y, x + 138, y + 118, 0xFF465968, 0xFF8FA5B5);
        float time = Pilot.ticks + partial;
        g.enableScissor(Math.round(left + x * scale), Math.round(top + y * scale), Math.round(left + (x + 138) * scale), Math.round(top + (y + 118) * scale));
        float turn = (float) Mth.clamp((mouseX - x - 69) / 6, -28, 28);
        float body = player.yBodyRot;
        float bodyBefore = player.yBodyRotO;
        float head = player.yHeadRot;
        float headBefore = player.yHeadRotO;
        float look = player.getXRot();
        float lookBefore = player.xRotO;
        float yaw = turn;
        player.yBodyRot = player.yBodyRotO = yaw;
        player.yHeadRot = player.yHeadRotO = yaw;
        player.setXRot(0);
        player.xRotO = 0;
        WingLayer.forced = Pose.flat(1, 0.1f + 0.14f * Mth.sin(time * 0.09f), 0.14f - 0.06f * Mth.cos(time * 0.09f), 0.1f);
        float span = Shape.of(Wings.of(player).style(), Wings.of(player).stage()).span();
        float size = Math.min(46, 66 / (span / 16 + 0.12f));
        try {
            InventoryScreen.renderEntityInInventory(g, x + 69, y + 62, size, new Vector3f(0, 1.05f, 0), new Quaternionf().rotateZ(Mth.PI), null, player);
        } finally {
            WingLayer.forced = null;
            player.yBodyRot = body;
            player.yBodyRotO = bodyBefore;
            player.yHeadRot = head;
            player.yHeadRotO = headBefore;
            player.setXRot(look);
            player.xRotO = lookBefore;
        }
        g.disableScissor();
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        Wings wings = Wings.of(player);
        boolean over = add(x + 3, y + 102, 60, 13, () -> send(Op.HIDE, 0), text("hidden.tip").copy().withStyle(ChatFormatting.GRAY));
        button(g, x + 3, y + 102, 60, 13, over, wings.hidden() ? BLUE : KEY);
        centered(g, text(wings.hidden() ? "hidden.on" : "hidden.off"), x + 5, y + 105, 56, wings.hidden() ? WHITE : TEXT);
        over = add(x + 75, y + 102, 60, 13, () -> send(Op.TAKE_OFF, 0), text("take_off.tip").copy().withStyle(ChatFormatting.GRAY));
        button(g, x + 75, y + 102, 60, 13, over, KEY);
        centered(g, text("take_off"), x + 77, y + 105, 56, TEXT);
        g.pose().popPose();
    }

    private void growth(GuiGraphics g, LocalPlayer player, Wings wings) {
        int x = 11;
        panel(g, x, 151, 138, 41, CARD);
        if (wings.stage() >= WingMath.STAGES) {
            write(g, text("grown_up"), x + 5, 156, 128, BLUE);
            panel(g, x + 6, 170, 126, 6, FIELD);
            fill(g, x + 6, 170, 126, 6, BLUE);
            write(g, text("flown_total", Growth.length(wings.metres())), x + 5, 180, 128, SOFT);
            button(g, x, 197, 138, 18, false, KEY);
            centered(g, text("fully_grown"), x + 4, 202, 130, SOFT);
            return;
        }
        int needed = WingMath.metresNeeded(wings.stage());
        write(g, text("next", text("stage." + (wings.stage() + 1))), x + 5, 156, 128, TEXT);
        panel(g, x + 6, 170, 126, 6, FIELD);
        fill(g, x + 6, 170, (int) Math.round(126 * Mth.clamp(wings.metres() / needed, 0, 1)), 6, BLUE);
        write(g, text("flown", Growth.length(wings.metres()), Growth.length(needed)), x + 5, 180, 128, SOFT);

        Ingredient metal = Growth.metal(wings.stage() + 1);
        int count = WingMath.metalNeeded(wings.stage());
        int have = Growth.count(player.getInventory(), metal);
        boolean rich = have >= count || player.getAbilities().instabuild;
        boolean can = wings.readyToGrow() && rich;
        ItemStack[] options = metal.getItems();
        Component name = options.length == 0 ? Component.empty() : options[Pilot.ticks / 30 % options.length].getHoverName();
        boolean over = add(x, 197, 138, 18, can ? () -> send(Op.GROW, 0) : null, text("grow.tip", count, name, have).copy().withStyle(rich ? ChatFormatting.GREEN : ChatFormatting.RED));
        button(g, x, 197, 138, 18, over && can, can ? 0xFF2FB36B : KEY);
        write(g, text("grow"), x + 7, 202, 70, can ? WHITE : SOFT);
        if (options.length > 0) {
            g.renderItem(options[Pilot.ticks / 30 % options.length], x + 88, 198);
        }
        String amount = Math.min(have, 99) + "/" + count;
        g.drawString(font, amount, x + 134 - font.width(amount), 202, !rich ? BAD : can ? WHITE : TEXT, false);
        Component hint = wings.readyToGrow() ? text(rich ? "ready" : "needs_metal") : text("fly_more", Growth.length(Math.max(1, needed - wings.metres())));
        write(g, hint, x + 1, 221, 138, can ? GOOD : SOFT);
    }

    private void tricks(GuiGraphics g, Wings wings) {
        int x = 157;
        write(g, text("tricks"), x, 29, 60, TEXT);
        Component hint = text("click");
        write(g, hint, 376 - Math.min(150, font.width(hint)), 29, 150, SOFT);
        int y = 40;
        for (Trick trick : Trick.SHOWN) {
            boolean known = wings.knows(trick);
            int number = trick.ordinal();
            boolean home = trick == Trick.HOME && known;
            boolean over = add(x + (home ? 184 : 0), y, home ? 35 : 219, 23, known ? () -> send(Op.TOGGLE, number) : null, text("trick." + trick.id() + ".tip").copy().withStyle(ChatFormatting.GRAY));
            panel(g, x, y, 219, 23, over && known ? WHITE : known ? CARD : 0xFFDCE4EA);
            write(g, text("trick." + trick.id()), x + 5, y + 3, 90, known ? TEXT : DIM);
            if (home) {
                boolean set = wings.home().isPresent();
                boolean here = add(x + 5, y + 11, 128, 11, () -> send(Op.SET_HOME, 0), text(set ? "home.forget" : "home.set").copy().withStyle(ChatFormatting.GRAY));
                write(g, text(set ? "home.here" : "home.spawn"), x + 5, y + 13, 128, here ? TEXT : BLUE);
            } else {
                write(g, about(trick, wings), x + 5, y + 13, 186, known ? SOFT : DIM);
            }
            Component key = key(trick);
            if (key != null) {
                int w = Math.min(84, font.width(key)) + 6;
                fill(g, x + 185 - w, y + 2, w, 10, KEY);
                write(g, key, x + 188 - w, y + 3, 84, known ? TEXT : DIM);
            }
            if (known) {
                boolean on = wings.uses(trick);
                fill(g, x + 196, y + 7, 18, 10, EDGE);
                fill(g, x + 197, y + 8, 16, 8, on ? BLUE : FIELD);
                fill(g, x + (on ? 206 : 198), y + 9, 6, 6, on ? WHITE : EDGE);
            } else {
                Component lock = text("lock", trick.stage());
                write(g, lock, x + 214 - Math.min(26, font.width(lock)), y + 3, 26, BAD);
            }
            y += 25;
        }
    }

    private static Component about(Trick trick, Wings wings) {
        return switch (trick) {
            case BOOST -> text("trick.boost.text", (int) WingMath.boostSpeed(Math.max(Trick.BOOST.stage(), wings.stage())));
            case DASH -> text(wings.knows(Trick.ROLL) ? "trick.dash.text.roll" : WingMath.dashCharges(wings.stage()) > 1 ? "trick.dash.text.more" : "trick.dash.text", WingMath.dashCharges(wings.stage()));
            default -> text("trick." + trick.id() + ".text");
        };
    }

    @Nullable
    private Component key(Trick trick) {
        var options = minecraft.options;
        return switch (trick) {
            case FREE -> text("key.twice", options.keyJump.getTranslatedKeyMessage());
            case CATCH -> null;
            case BOOST -> options.keySprint.getTranslatedKeyMessage();
            case HOVER -> text("key.both", options.keyShift.getTranslatedKeyMessage(), options.keyJump.getTranslatedKeyMessage());
            case DASH -> HimmelsfluegelClient.DASH.isUnbound() ? text("key.twice_way") : text("key.dash", HimmelsfluegelClient.DASH.getTranslatedKeyMessage());
            case ROLL -> null;
            case DIVE -> text("key.both", options.keySprint.getTranslatedKeyMessage(), options.keyShift.getTranslatedKeyMessage());
            case HOME -> text("key.hold", HimmelsfluegelClient.KEY.getTranslatedKeyMessage());
        };
    }

    private void looks(GuiGraphics g, Wings wings) {
        int x = 157;
        write(g, text("look"), x, 221, 30, TEXT);
        for (Look look : Look.SHOWN) {
            int bx = x + 31 + Look.SHOWN.indexOf(look) * 47;
            boolean on = wings.style() == look;
            boolean over = add(bx, 217, 47, 15, on ? null : () -> send(Op.LOOK, look.ordinal()));
            button(g, bx, 217, 47, 15, over, on ? BLUE : KEY);
            centered(g, text("look." + look.id()), bx + 3, 221, 41, on ? WHITE : TEXT);
        }
    }
}
