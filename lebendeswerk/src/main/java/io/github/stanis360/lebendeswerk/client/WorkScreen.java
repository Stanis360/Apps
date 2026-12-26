package io.github.stanis360.lebendeswerk.client;

import io.github.stanis360.lebendeswerk.Lebendeswerk;
import io.github.stanis360.lebendeswerk.block.NestBlockEntity;
import io.github.stanis360.lebendeswerk.item.OrganItem;
import io.github.stanis360.lebendeswerk.logic.Growth;
import io.github.stanis360.lebendeswerk.logic.Organ;
import io.github.stanis360.lebendeswerk.logic.Plan;
import io.github.stanis360.lebendeswerk.logic.RoomKind;
import io.github.stanis360.lebendeswerk.logic.Style;
import io.github.stanis360.lebendeswerk.logic.WorkMath;
import io.github.stanis360.lebendeswerk.menu.WorkMenu;
import io.github.stanis360.lebendeswerk.net.WorkAction;
import io.github.stanis360.lebendeswerk.net.WorkAction.Op;
import io.github.stanis360.lebendeswerk.net.WorkState;
import io.github.stanis360.lebendeswerk.work.Juices;
import io.github.stanis360.lebendeswerk.work.Metabolism;
import io.github.stanis360.lebendeswerk.work.Metabolism.Status;
import io.github.stanis360.lebendeswerk.work.Way;
import io.github.stanis360.lebendeswerk.work.Ways;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Links die Grundrisse aller Stockwerke, darunter Vorrat und Säfte, rechts das angeklickte Organ. */
public final class WorkScreen extends AbstractContainerScreen<WorkMenu> {
    private static final int BODY_X = 8;
    private static final int BODY_Y = 18;
    private static final int BODY_W = 234;
    private static final int BODY_H = 92;
    private static final int STOCK_X = 9;
    private static final int STOCK_Y = 116;
    private static final int STOCK_COLS = 9;
    private static final int STOCK_ROWS = 2;
    private static final int TANK_X = 176;
    private static final int SIDE_X = 248;
    private static final int SIDE_W = 132;
    private static final int BUTTON_Y = 208;

    private static final int TEXT = 0xFFF1F2F4;
    private static final int SOFT = 0xFFA9ADB6;
    private static final int GOOD = 0xFF9BE070;
    private static final int BAD = 0xFFFF7A5A;
    private static final int GOLD = 0xFFFFC95A;

    private record Button(int x, int y, int w, int h, List<Component> tip, @Nullable Runnable click) {}

    private final List<Button> buttons = new ArrayList<>();
    private int selected;
    private int pressed = -1;
    private int scroll;
    /** Ob rechts der Überfluss aufgeschlagen ist. */
    private boolean feast;
    private int first;

    public WorkScreen(WorkMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = WorkMenu.WIDTH;
        imageHeight = WorkMenu.HEIGHT;
        titleLabelX = 9;
        titleLabelY = 7;
        selected = menu.first;
    }

    private NestBlockEntity nest() {
        return menu.nest;
    }

    private ItemStack organ(int chamber) {
        return WorkMath.open(nest().stage(), chamber) ? menu.slots.get(chamber).getItem() : ItemStack.EMPTY;
    }

    @Nullable
    private WorkState.Report report(int chamber) {
        for (WorkState.Report report : menu.state.reports()) {
            if (report.chamber() == chamber) {
                return report;
            }
        }
        return null;
    }

    private void send(Op op, int index, String program, ItemStack stack) {
        PacketDistributor.sendToServer(new WorkAction(menu.containerId, op, index, program, stack));
    }

    private void press(Op op, int index, String program) {
        send(op, index, program, ItemStack.EMPTY);
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
    }

    // ---------------------------------------------------------------- Zeichnen

    private static void panel(GuiGraphics g, int x, int y, int w, int h, int fill) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF0C0D0F);
        g.fill(x, y, x + w, y + h, fill);
        g.fill(x, y, x + w, y + 1, 0x30000000);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        buttons.clear();
        int x = leftPos;
        int y = topPos;
        // Weißer Rahmen mit glühenden Ecken
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF0E0F11);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, 0xFFC9CBD0);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + 2, 0xFFFFFFFF);
        g.fill(x + 1, y + 1, x + 2, y + imageHeight - 1, 0xFFFFFFFF);
        g.fill(x + 3, y + 3, x + imageWidth - 3, y + imageHeight - 3, 0xFF2A2C31);
        for (int[] c : new int[][] {{4, 4}, {imageWidth - 7, 4}, {4, imageHeight - 7}, {imageWidth - 7, imageHeight - 7}}) {
            g.fill(x + c[0], y + c[1], x + c[0] + 3, y + c[1] + 3, 0xFFE0702A);
            g.fill(x + c[0], y + c[1], x + c[0] + 1, y + c[1] + 1, 0xFFFFB070);
        }
        float time = Minecraft.getInstance().level.getGameTime() % 72000 + partialTick;
        anatomy(g, x, y, time, mouseX, mouseY);
        stock(g, x, y, mouseX, mouseY);
        tanks(g, x, y);
        for (int i = WorkMath.CHAMBERS; i < menu.slots.size(); i++) {
            Slot slot = menu.slots.get(i);
            panel(g, x + slot.x, y + slot.y, 16, 16, 0xFF43464D);
        }
        side(g, x + SIDE_X, y + BODY_Y, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        int stage = nest().stage();
        g.drawString(font, title, titleLabelX, titleLabelY, TEXT, false);
        Component size = Component.translatable("stage.lebendeswerk." + stage);
        g.drawString(font, size, BODY_X + BODY_W - font.width(size), titleLabelY, GOLD, false);
    }

    /** Die Stockwerke nebeneinander, unten die Straßenseite mit dem Gesicht. */
    private void anatomy(GuiGraphics g, int left, int top, float time, int mouseX, int mouseY) {
        int stage = nest().stage();
        int p = WorkMenu.PITCH;
        panel(g, left + BODY_X, top + BODY_Y, BODY_W, BODY_H, 0xFF1B1D21);
        boolean alive = nest().anyWorking();
        for (int f = 0; f < WorkMath.FLOORS; f++) {
            Slot corner = menu.slots.get(WorkMath.chamber(f, 0, 0));
            int x = left + corner.x;
            int y = top + corner.y;
            boolean there = WorkMath.open(stage, f, 1, 0);
            g.drawString(font, Component.translatable("gui.lebendeswerk.floor." + f), x - 2, y - 2 * p - 14, there ? TEXT : 0xFF5C6068, false);
            // Das Gesicht: in der Hütte sitzen die Augen unten, sonst im ersten Stock.
            if (f == 0) {
                g.fill(x + p, y + 20, x + p + 16, y + 22, 0xFFB23A44);
                for (int i = 0; i < 4; i++) {
                    g.fill(x + p + i * 4 + 1, y + 19, x + p + i * 4 + 3, y + 21, 0xFFF4F1E8);
                }
            }
            if (f == (stage == 1 ? 0 : 1)) {
                for (int i = 0; i < 2; i++) {
                    int ex = x + 4 + i * 2 * p;
                    g.fill(ex, y + 20, ex + 8, y + (alive ? 24 : 22), 0xFFE9EAEC);
                    g.fill(ex + 3, y + 20, ex + 6, y + (alive ? 23 : 21), alive ? 0xFFF0A030 : 0xFF6A5030);
                }
            }
        }
        // Blass die Räume der nächsten Größe
        if (stage < WorkMath.MAX_STAGE) {
            for (int c = 0; c < WorkMath.CHAMBERS; c++) {
                if (WorkMath.open(stage + 1, c) && !WorkMath.open(stage, c)) {
                    g.renderOutline(left + menu.slots.get(c).x - 1, top + menu.slots.get(c).y - 1, 18, 18, 0x40FFFFFF);
                }
            }
        }
        for (int c = 0; c < WorkMath.CHAMBERS; c++) {
            if (WorkMath.open(stage, c)) {
                int cx = left + menu.slots.get(c).x;
                int cy = top + menu.slots.get(c).y;
                g.fill(cx - 3, cy - 3, cx + 19, cy + 19, 0xFFE8E9EB);
            }
        }
        ItemStack carried = menu.getCarried();
        Organ held = OrganItem.organ(carried);
        for (int c = 0; c < WorkMath.CHAMBERS; c++) {
            if (!WorkMath.open(stage, c)) {
                continue;
            }
            int cx = left + menu.slots.get(c).x;
            int cy = top + menu.slots.get(c).y;
            double pulse = Metabolism.pulse(this::organ, stage, c);
            // Je wärmer der Hintergrund, desto mehr Blut kommt an.
            if (!nest().hosts(c)) {
                g.fill(cx - 2, cy - 2, cx + 18, cy + 18, 0xFF3A3228);
                g.blit(icon("room_" + nest().room(c).kind().id()), cx, cy, 0, 0, 16, 16, 16, 16);
                continue;
            }
            int fill = Parts.mix(0x1A1518, 0x6A241C, (float) Math.min(1, pulse) * 0.8f);
            g.fill(cx - 2, cy - 2, cx + 18, cy + 18, 0xFF000000 | fill);
            if (held != null && organ(c).isEmpty()) {
                // Beim Umbauen zeigt jeder freie Raum, wie gut das Organ dort sitzt.
                double fit = held.works ? pulse * Math.max(0.1, 1 + Metabolism.influence(this::organ, stage, c, held) / 100.0) : 1;
                g.fill(cx - 2, cy - 2, cx + 18, cy + 18, fit >= 1.15 ? 0x5060FF40 : fit >= 0.85 ? 0x30FFFFFF : 0x50FF3020);
            }
        }
        links(g, left, top, stage);
        for (int c = 0; c < WorkMath.CHAMBERS; c++) {
            WorkState.Report report = report(c);
            if (report == null || organ(c).isEmpty()) {
                continue;
            }
            int cx = left + menu.slots.get(c).x;
            int cy = top + menu.slots.get(c).y;
            int color = color(report.status());
            if (report.status() == Status.WORKING) {
                int a = (int) (110 + 90 * Mth.sin(time * 0.25f + c));
                g.fill(cx - 1, cy + 16, cx + 17, cy + 18, a << 24 | color & 0xFFFFFF);
            } else if (report.status() != Status.PASSIVE) {
                g.fill(cx + 13, cy - 2, cx + 18, cy + 3, 0xFF0C0D0F);
                g.fill(cx + 14, cy - 1, cx + 17, cy + 2, color);
            }
        }
        if (WorkMath.open(stage, selected)) {
            int cx = left + menu.slots.get(selected).x - 2;
            int cy = top + menu.slots.get(selected).y - 2;
            for (int n : WorkMath.neighbours(stage, selected)) {
                if (n >= 0) {
                    g.renderOutline(left + menu.slots.get(n).x - 2, top + menu.slots.get(n).y - 2, 20, 20, 0x90FFC95A);
                }
            }
            g.renderOutline(cx, cy, 20, 20, GOLD);
        }
        if (menu.state != WorkState.EMPTY && menu.state.reports().isEmpty()) {
            g.drawString(font, Component.translatable("gui.lebendeswerk.no_heart"), left + BODY_X + 100, top + BODY_Y + 80, GOLD, false);
        }
    }

    private static int color(Status status) {
        return switch (status) {
            case WORKING, PASSIVE -> GOOD;
            case MISSING, FULL -> GOLD;
            case ENERGY, BLOODLESS -> BAD;
            default -> SOFT;
        };
    }

    /** Striche zwischen Nachbarn: golden, wenn ein Organ das andere braucht, grün oder rot für schneller und langsamer. */
    private void links(GuiGraphics g, int left, int top, int stage) {
        for (int c = 0; c < WorkMath.CHAMBERS; c++) {
            Organ a = OrganItem.organ(organ(c));
            if (a == null) {
                continue;
            }
            int[] next = WorkMath.neighbours(stage, c);
            for (int i = 1; i < 6; i += 2) {
                Organ b = next[i] < 0 ? null : OrganItem.organ(organ(next[i]));
                if (b == null) {
                    continue;
                }
                int sum = a.influence(b, 1) + b.influence(a, 1);
                boolean needs = needs(stage, c, a, b) || needs(stage, next[i], b, a);
                int color = sum < 0 ? BAD : needs ? GOLD : sum > 0 ? GOOD : 0xFF7A2A20;
                int cx = left + menu.slots.get(c).x;
                int cy = top + menu.slots.get(c).y;
                if (i == 1) {
                    g.fill(cx + 16, cy + 6, cx + 20, cy + 10, 0xFF0C0D0F);
                    g.fill(cx + 16, cy + 7, cx + 20, cy + 9, color);
                } else if (i == 3) {
                    g.fill(cx + 6, cy - 4, cx + 10, cy, 0xFF0C0D0F);
                    g.fill(cx + 7, cy - 4, cx + 9, cy, color);
                } else {
                    // Nach oben und unten: ein Pfeil an beiden Enden
                    arrow(g, cx - 2, cy - 2, true, color);
                    arrow(g, left + menu.slots.get(next[i]).x - 2, top + menu.slots.get(next[i]).y + 14, false, color);
                }
            }
        }
    }

    private static void arrow(GuiGraphics g, int x, int y, boolean up, int color) {
        g.fill(x, y, x + 5, y + 4, 0xFF0C0D0F);
        g.fill(x + 2, y + (up ? 0 : 3), x + 3, y + (up ? 1 : 4), color);
        g.fill(x + 1, y + (up ? 1 : 2), x + 4, y + (up ? 2 : 3), color);
        g.fill(x, y + (up ? 2 : 0), x + 5, y + (up ? 4 : 2), color);
    }

    /** Ob das Organ für einen seiner eingeschalteten Wege genau diesen Nachbarn nutzt. */
    private boolean needs(int stage, int chamber, Organ self, Organ neighbour) {
        Set<Organ> near = Metabolism.neighbours(this::organ, stage, chamber);
        for (Ways.Program program : ways().programs(self)) {
            if (OrganItem.enabled(organ(chamber), program)) {
                Way way = Metabolism.best(program.ways, near);
                if (way != null && way.near().contains(neighbour)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static Ways ways() {
        return Ways.of(Minecraft.getInstance().level);
    }

    private void stock(GuiGraphics g, int left, int top, int mouseX, int mouseY) {
        List<WorkState.Thing> things = menu.state.stock();
        scroll = Mth.clamp(scroll, 0, Math.max(0, (things.size() - 1) / STOCK_COLS - STOCK_ROWS + 1));
        for (int i = 0; i < STOCK_COLS * STOCK_ROWS; i++) {
            int x = left + STOCK_X + i % STOCK_COLS * 18;
            int y = top + STOCK_Y + i / STOCK_COLS * 18;
            panel(g, x, y, 16, 16, 0xFF383B41);
            int at = i + scroll * STOCK_COLS;
            if (at >= things.size()) {
                continue;
            }
            WorkState.Thing thing = things.get(at);
            g.renderItem(thing.item(), x, y);
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            String count = shorten(thing.count());
            float s = count.length() > 2 ? 0.6f : 1;
            g.pose().translate(x + 17, y + 17, 0);
            g.pose().scale(s, s, 1);
            g.drawString(font, count, -font.width(count), -8, thing.spare() > 0 ? 0xFFFFFFFF : 0xFFB4B8C0);
            g.pose().popPose();
        }
        if (things.size() > STOCK_COLS * STOCK_ROWS) {
            int max = (things.size() - 1) / STOCK_COLS - STOCK_ROWS + 1;
            int y = top + STOCK_Y + (max == 0 ? 0 : scroll * 24 / max);
            g.fill(left + STOCK_X + STOCK_COLS * 18 - 1, y, left + STOCK_X + STOCK_COLS * 18 + 1, y + 10, 0xFFE0702A);
        }
    }

    /** Links der Strom, daneben die vollsten Säfte. */
    private void tanks(GuiGraphics g, int left, int top) {
        int x = left + TANK_X;
        int y = top + STOCK_Y;
        int h = 34;
        WorkState state = menu.state;
        panel(g, x, y, 8, h, 0xFF1B1D21);
        int full = (int) Math.ceil(h * Math.min(1, state.energy() / (double) Math.max(1, state.energyCap())));
        g.fillGradient(x, y + h - full, x + 8, y + h, 0xFFFFE070, 0xFFE0702A);
        buttons.add(new Button(x, y, 8, h, List.of(Component.translatable("gui.lebendeswerk.energy", shorten(state.energy()), shorten(state.energyCap())),
                Component.translatable("gui.lebendeswerk.usage", shorten(Math.round(state.usage()))).withStyle(ChatFormatting.GRAY)), null));
        List<Map.Entry<String, Integer>> juices = new ArrayList<>(state.juices().entrySet());
        juices.sort(Comparator.comparing((Map.Entry<String, Integer> e) -> e.getKey().contains(":")).thenComparing(e -> -e.getValue()));
        for (int i = 0; i < 5; i++) {
            int tx = x + 11 + i * 11;
            panel(g, tx, y, 8, h, 0xFF1B1D21);
            if (i >= juices.size()) {
                continue;
            }
            var juice = juices.get(i);
            int level = (int) Math.ceil(h * Math.min(1, juice.getValue() / (double) Math.max(1, state.juiceCap())));
            int color = 0xFF000000 | Juices.color(juice.getKey());
            g.fill(tx, y + h - level, tx + 8, y + h, color);
            g.fill(tx + 1, y + h - level, tx + 3, y + h, 0x40FFFFFF);
        }
        List<Component> tip = new ArrayList<>();
        for (var juice : juices.subList(0, Math.min(14, juices.size()))) {
            tip.add(Component.empty().append(Component.literal("■ ").withColor(Juices.color(juice.getKey()))).append(Juices.name(juice.getKey()))
                    .append(Component.literal("  ").append(Component.translatable("gui.lebendeswerk.juice", shorten(juice.getValue()), shorten(state.juiceCap()))).withStyle(ChatFormatting.GRAY)));
        }
        if (tip.isEmpty()) {
            tip.add(Component.translatable("gui.lebendeswerk.no_juice"));
        }
        buttons.add(new Button(x + 11, y, 54, h, tip, null));
    }

    // ---------------------------------------------------------------- Rechte Seite

    private int text(GuiGraphics g, Component text, int x, int y, int color) {
        for (FormattedCharSequence line : font.split(text, SIDE_W - 8)) {
            g.drawString(font, line, x, y, color, false);
            y += 10;
        }
        return y;
    }

    private void side(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        panel(g, x, y, SIDE_W, topPos + imageHeight - 8 - y, 0xFF1F2125);
        ItemStack stack = organ(selected);
        Organ organ = OrganItem.organ(stack);
        if (organ == null) {
            if (WorkMath.open(nest().stage(), selected)) {
                rooms(g, x + 4, y + 5, mouseX, mouseY);
            } else {
                if (feast && menu.state.orders() != -1) {
                    feast(g, x + 4, y + 5, mouseX, mouseY);
                } else {
                    overview(g, x + 4, y + 5, mouseX, mouseY);
                }
            }
            return;
        }
        int stage = nest().stage();
        int level = OrganItem.level(stack);
        x += 4;
        y += 5;
        y = text(g, Component.translatable(stack.getDescriptionId()), x, y, GOLD);
        y = text(g, Component.translatable("gui.lebendeswerk.level", level), x, y, SOFT) + 2;
        WorkState.Report report = report(selected);
        if (report != null && report.status() != Status.EMPTY) {
            String key = "status.lebendeswerk." + report.status().name().toLowerCase(java.util.Locale.ROOT);
            Component status = report.missing().isPresent() ? Component.translatable(key, report.missing().get()) : Component.translatable(key);
            y = text(g, status, x, y, color(report.status())) + 2;
        }
        if (organ.works) {
            double speed = Metabolism.speed(this::organ, stage, selected, organ, level) * Growth.pace(menu.state.growth().spent()[Growth.Branch.PACE.ordinal()]);
            y = text(g, Component.translatable("gui.lebendeswerk.speed", number(speed)), x, y, TEXT);
            y = text(g, Component.translatable("gui.lebendeswerk.pulse", Math.round(Metabolism.pulse(this::organ, stage, selected) * 100)), x, y, SOFT);
            Map<Organ, Integer> sums = new LinkedHashMap<>();
            for (int n : WorkMath.neighbours(stage, selected)) {
                Organ other = n < 0 ? null : OrganItem.organ(organ(n));
                int percent = other == null ? 0 : organ.influence(other, OrganItem.level(organ(n)));
                if (percent != 0) {
                    sums.merge(other, percent, Integer::sum);
                }
            }
            for (var sum : sums.entrySet()) {
                y = text(g, Component.translatable("gui.lebendeswerk.influence", (sum.getValue() > 0 ? "+" : "−") + Math.abs(sum.getValue()),
                        Component.translatable("item.lebendeswerk." + sum.getKey().id())), x, y, sum.getValue() > 0 ? GOOD : BAD);
            }
            y += 3;
            programs(g, stack, organ, x, y, mouseX, mouseY);
        } else {
            y = text(g, Component.translatable("organ.lebendeswerk." + organ.id() + ".does"), x, y, TEXT) + 3;
            text(g, Component.translatable("organ.lebendeswerk." + organ.id() + ".near"), x, y, SOFT);
        }
        if (level >= WorkMath.MAX_LEVEL) {
            text(g, Component.translatable("gui.lebendeswerk.best"), x, topPos + BUTTON_Y + 6, GOOD);
        } else {
            button(g, x, topPos + BUTTON_Y, Component.translatable("gui.lebendeswerk.upgrade"), NestBlockEntity.upgradePrice(level), mouseX, mouseY, () -> press(Op.UPGRADE, selected, ""));
        }
    }

    private void programs(GuiGraphics g, ItemStack stack, Organ organ, int x, int y, int mouseX, int mouseY) {
        Set<Organ> near = Metabolism.neighbours(this::organ, nest().stage(), selected);
        List<Ways.Program> all = List.copyOf(ways().programs(organ));
        int room = Math.max(1, (topPos + BUTTON_Y - 2 - y) / 12);
        first = Mth.clamp(first, 0, Math.max(0, all.size() - room));
        if (all.size() > room) {
            int h = room * 12 - 1;
            int bar = Math.max(6, h * room / all.size());
            int at = y + (h - bar) * first / (all.size() - room);
            g.fill(x + SIDE_W - 7, y, x + SIDE_W - 5, y + h, 0xFF0C0D0F);
            g.fill(x + SIDE_W - 7, at, x + SIDE_W - 5, at + bar, 0xFFE0702A);
        }
        for (Ways.Program program : all.subList(first, Math.min(all.size(), first + room))) {
            boolean on = OrganItem.enabled(stack, program);
            boolean possible = Metabolism.best(program.ways, near) != null;
            boolean over = inside(mouseX, mouseY, x - 1, y, SIDE_W - 6, 11);
            if (over) {
                g.fill(x - 1, y, x + SIDE_W - 7, y + 11, 0x30FFFFFF);
            }
            g.fill(x, y + 1, x + 9, y + 10, 0xFF0C0D0F);
            g.fill(x + 1, y + 2, x + 8, y + 9, on ? possible ? 0xFF6AB04A : 0xFFB0702A : 0xFF43464D);
            if (on) {
                g.fill(x + 3, y + 4, x + 6, y + 7, 0xFFFFFFFF);
            }
            Component name = name(program);
            String shown = font.plainSubstrByWidth(name.getString(), SIDE_W - 21);
            g.drawString(font, shown, x + 12, y + 2, possible ? TEXT : SOFT, false);
            buttons.add(new Button(x - 1, y, SIDE_W - 6, 11, explain(program, name, possible), () -> press(Op.TOGGLE, selected, program.id)));
            y += 12;
        }
    }

    /** Schalter aus festen Gruppen haben einen eigenen Namen, einzelne Rezepte heißen wie ihr Ergebnis. */
    private static Component name(Ways.Program program) {
        Way way = program.ways.getFirst();
        return program.id.contains(":") && !way.makes().isEmpty() ? way.makes().getFirst().getHoverName() : Component.translatable("program.lebendeswerk." + program.id);
    }

    private static List<Component> explain(Ways.Program program, Component name, boolean possible) {
        List<Component> tip = new ArrayList<>();
        tip.add(name);
        if (program.ways.size() == 1) {
            Way way = program.ways.getFirst();
            for (Way.Need need : way.items()) {
                tip.add(Component.literal(need.count() + " × ").append(need.ingredient().getItems()[0].getHoverName()).withStyle(ChatFormatting.GRAY));
            }
            way.drinks().forEach((juice, amount) -> tip.add(Component.literal(amount + " mB ").append(Juices.name(juice)).withStyle(ChatFormatting.GRAY)));
            if (!way.near().isEmpty()) {
                tip.add(Component.translatable("gui.lebendeswerk.near", organs(way.near())).withStyle(possible ? ChatFormatting.GREEN : ChatFormatting.RED));
            }
        }
        return tip;
    }

    static Component organs(Set<Organ> organs) {
        MutableComponent out = Component.empty();
        for (Organ organ : organs) {
            out.append(out.getSiblings().isEmpty() ? "" : ", ").append(Component.translatable("item.lebendeswerk." + organ.id()));
        }
        return out;
    }

    private static ResourceLocation icon(String name) {
        return Lebendeswerk.id("textures/gui/" + name + ".png");
    }

    /** Ein Raum ohne Organ: was daraus werden soll. */
    private void rooms(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        RoomKind.Use now = nest().room(selected);
        y = text(g, Component.translatable("gui.lebendeswerk.room"), x, y, GOLD);
        y = text(g, Component.translatable("gui.lebendeswerk.room.tip"), x, y, SOFT) + 1;
        for (RoomKind kind : RoomKind.values()) {
            boolean on = now.kind() == kind;
            boolean over = inside(mouseX, mouseY, x - 1, y, SIDE_W - 6, 16);
            g.fill(x - 1, y, x + SIDE_W - 7, y + 16, on ? 0xFF6A4326 : over ? 0xFF43464D : 0xFF2A2C31);
            g.blit(icon("room_" + kind.id()), x, y, 0, 0, 16, 16, 16, 16);
            Component name = Component.translatable("room.lebendeswerk." + kind.id());
            g.drawString(font, name, x + 20, y + 4, on ? 0xFFFFFFFF : TEXT, false);
            List<Component> tip = new ArrayList<>(List.of(name, Component.translatable("room.lebendeswerk." + kind.id() + ".tip").withStyle(ChatFormatting.GRAY)));
            if (on && kind.furnished()) {
                tip.add(Component.translatable("gui.lebendeswerk.room.turn").withStyle(ChatFormatting.GOLD));
            }
            // Noch ein Klick auf denselben Raum dreht die Möbel.
            String next = new RoomKind.Use(kind, on && kind.furnished() ? (now.turn() + 1) % 4 : 0).toString();
            buttons.add(new Button(x - 1, y, SIDE_W - 6, 16, tip, () -> press(Op.ROOM, selected, next)));
            y += 17;
        }
    }

    private int styles(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        y = text(g, Component.translatable("gui.lebendeswerk.style"), x, y, GOLD) + 1;
        for (Style style : Style.values()) {
            boolean on = nest().style() == style;
            boolean over = inside(mouseX, mouseY, x, y, 26, 26);
            g.fill(x, y, x + 26, y + 26, on ? 0xFFFF9A4A : over ? 0xFFFFFFFF : 0xFF0C0D0F);
            g.blit(icon("style_" + style.id()), x + 1, y + 1, 24, 24, 0, 0, 16, 16, 16, 16);
            buttons.add(new Button(x, y, 26, 26, List.of(Component.translatable("style.lebendeswerk." + style.id()), Component.translatable("gui.lebendeswerk.style.tip").withStyle(ChatFormatting.GRAY)),
                    () -> press(Op.STYLE, 0, style.id())));
            x += 31;
        }
        return y + 30;
    }

    /** Nichts ausgewählt: Größe, Wachsen und zwei Hinweise. */
    private void overview(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        int stage = nest().stage();
        y = text(g, Component.translatable("gui.lebendeswerk.stage", stage, Component.translatable("stage.lebendeswerk." + stage)), x, y, GOLD) + 4;
        y = text(g, Component.translatable("gui.lebendeswerk.empty_1"), x, y, TEXT) + 4;
        y = text(g, Component.translatable("gui.lebendeswerk.empty_2"), x, y, SOFT) + 6;
        y = styles(g, x, y, mouseX, mouseY);
        if (menu.state.orders() != -1) {
            jobs(g, x, y, mouseX, mouseY);
            Growth.View growth = menu.state.growth();
            Component label = Component.translatable("gui.lebendeswerk.feast.row", growth.level());
            row(g, x, y + 15, SIDE_W - 8, label, growth.free() > 0 ? 0xFFFFC23A : 0xFFFFFFFF, List.of(label, Component.translatable("gui.lebendeswerk.feast.tip").withStyle(ChatFormatting.GRAY)), mouseX, mouseY, () -> feast = true);
        }
        if (stage >= WorkMath.MAX_STAGE) {
            text(g, Component.translatable("gui.lebendeswerk.grown"), x, topPos + BUTTON_Y + 6, GOOD);
            return;
        }
        text(g, stage + 1 == Plan.WING ? Component.translatable("gui.lebendeswerk.next_wing") : Component.translatable("gui.lebendeswerk.next", WorkMath.rooms(stage + 1)), x, topPos + BUTTON_Y - 22, SOFT);
        button(g, x, topPos + BUTTON_Y, Component.translatable("gui.lebendeswerk.grow"), NestBlockEntity.growPrice(stage), mouseX, mouseY, () -> press(Op.GROW, 0, ""));
    }

    /** Ein flacher Knopf mit einer Zeile Text. */
    private void row(GuiGraphics g, int x, int y, int w, Component text, int color, List<Component> tip, int mouseX, int mouseY, @Nullable Runnable click) {
        boolean over = click != null && inside(mouseX, mouseY, x, y, w, 14);
        g.fill(x, y, x + w, y + 14, 0xFF0C0D0F);
        g.fill(x + 1, y + 1, x + w - 1, y + 13, over ? 0xFF7C818B : 0xFF43464D);
        g.drawString(font, text, x + (w < 20 ? (w - font.width(text) + 1) / 2 : 5), y + 3, click == null ? SOFT : color, false);
        buttons.add(new Button(x, y, w, 14, tip, click));
    }

    /** Der Überfluss: was das Haus fressen darf und wofür es die Stufen nutzt. */
    private void feast(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        Growth.View growth = menu.state.growth();
        int w = SIDE_W - 8;
        y = text(g, Component.translatable("gui.lebendeswerk.feast.row", growth.level()), x, y, GOLD) + 1;
        g.fill(x, y, x + w, y + 6, 0xFF0C0D0F);
        g.fill(x + 1, y + 1, x + 1 + (int) ((w - 2) * Mth.clamp(growth.progress(), 0, 1)), y + 5, 0xFFFF9A4A);
        y = text(g, Component.translatable("gui.lebendeswerk.feast.sorts", growth.sorts()), x, y + 9, SOFT) + 2;
        long limit = Growth.limit(growth.limit());
        Component keep = limit == 0 ? Component.translatable("gui.lebendeswerk.feast.off") : Component.translatable("gui.lebendeswerk.feast.limit", shorten(limit));
        row(g, x, y, w, keep, 0xFFFFFFFF, List.of(keep, Component.translatable("gui.lebendeswerk.feast.limit.tip").withStyle(ChatFormatting.GRAY)), mouseX, mouseY,
                () -> press(Op.GROWTH, 2 * Growth.Branch.values().length, ""));
        y = text(g, Component.translatable("gui.lebendeswerk.feast.free", growth.free()), x, y + 18, growth.free() > 0 ? GOLD : SOFT) + 1;
        for (Growth.Branch branch : Growth.Branch.values()) {
            int i = branch.ordinal();
            int spent = growth.spent()[i];
            String key = "gui.lebendeswerk.feast." + branch.name().toLowerCase(java.util.Locale.ROOT);
            Component name = Component.translatable(key, spent);
            List<Component> tip = List.of(name, effect(branch, spent, key).withStyle(ChatFormatting.GREEN), Component.translatable(key + ".tip").withStyle(ChatFormatting.GRAY));
            row(g, x, y, 14, Component.literal("−"), 0xFFFFFFFF, tip, mouseX, mouseY, spent > 0 ? () -> press(Op.GROWTH, i + Growth.Branch.values().length, "") : null);
            row(g, x + w - 14, y, 14, Component.literal("+"), 0xFFFFC23A, tip, mouseX, mouseY, growth.free() > 0 ? () -> press(Op.GROWTH, i, "") : null);
            g.drawCenteredString(font, name, x + w / 2, y + 3, spent > 0 ? TEXT : SOFT);
            buttons.add(new Button(x + 15, y, w - 30, 14, tip, null));
            y += 16;
        }
        row(g, x, topPos + BUTTON_Y + 7, w, Component.translatable("gui.back"), 0xFFFFFFFF, List.of(Component.translatable("gui.back")), mouseX, mouseY, () -> feast = false);
    }

    private static MutableComponent effect(Growth.Branch branch, int level, String key) {
        return switch (branch) {
            case PACE -> Component.translatable(key + ".now", percent(Growth.pace(level) - 1));
            case YIELD -> Component.translatable(key + ".now", percent(Growth.yield(level)), percent(Growth.oreYield(level)));
            case SUIT, HOUSE -> Component.translatable(key + ".now", percent(Growth.room(level) - 1), percent(1 - Growth.thrift(level)));
        };
    }

    private static String percent(double part) {
        return part < 0.1 ? String.format("%.1f", part * 100) : Long.toString(Math.round(part * 100));
    }

    /** Welche Aufträge aus AE2 das Haus annimmt. Der Punkt leuchtet, wenn ein ME-Netz anliegt. */
    private void jobs(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        int w = SIDE_W - 25;
        String mode = "gui.lebendeswerk.jobs." + menu.state.jobs();
        boolean linked = menu.state.orders() >= 0;
        boolean over = inside(mouseX, mouseY, x, y, w, 14);
        g.fill(x, y, x + w, y + 14, 0xFF0C0D0F);
        g.fill(x + 1, y + 1, x + w - 1, y + 13, over ? 0xFF7C818B : 0xFF43464D);
        g.fill(x + 5, y + 5, x + 9, y + 9, linked ? 0xFF7BE07B : 0xFFB04040);
        g.drawString(font, Component.translatable(mode), x + 13, y + 3, 0xFFFFFFFF, false);
        buttons.add(new Button(x, y, w, 14, List.of(Component.translatable(mode), Component.translatable(mode + ".tip").withStyle(ChatFormatting.GRAY),
                linked ? Component.translatable("gui.lebendeswerk.jobs.open", menu.state.orders()).withStyle(ChatFormatting.GREEN)
                        : Component.translatable("gui.lebendeswerk.jobs.unlinked").withStyle(ChatFormatting.RED)), () -> press(Op.JOBS, 0, "")));
        int bx = x + w + 2;
        boolean overStore = linked && inside(mouseX, mouseY, bx, y, 15, 14);
        g.fill(bx, y, bx + 15, y + 14, 0xFF0C0D0F);
        g.fill(bx + 1, y + 1, bx + 14, y + 13, overStore ? 0xFF7C818B : 0xFF43464D);
        g.blit(icon("store"), bx + 2, y + 1, 12, 12, 0, 0, 16, 16, 16, 16);
        buttons.add(new Button(bx, y, 15, 14, List.of(Component.translatable("gui.lebendeswerk.store"), Component.translatable("gui.lebendeswerk.store.tip").withStyle(ChatFormatting.GRAY)),
                linked ? () -> press(Op.STORE, 0, "") : null));
    }

    private void button(GuiGraphics g, int x, int y, Component label, ItemStack price, int mouseX, int mouseY, Runnable click) {
        int w = SIDE_W - 8;
        int have = minecraft.player.getInventory().countItem(price.getItem());
        for (WorkState.Thing thing : menu.state.stock()) {
            have += thing.item().is(price.getItem()) ? thing.count() : 0;
        }
        boolean enough = have >= price.getCount() || minecraft.player.hasInfiniteMaterials();
        boolean over = inside(mouseX, mouseY, x, y, w, 21);
        g.fill(x, y, x + w, y + 21, 0xFF0C0D0F);
        g.fill(x + 1, y + 1, x + w - 1, y + 20, enough ? over ? 0xFF7C818B : 0xFF5C6069 : 0xFF43464D);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, enough ? 0xFFFFFFFF : 0xFF55585F);
        g.renderItem(price, x + w - 19, y + 2);
        g.renderItemDecorations(font, price, x + w - 19, y + 2);
        List<FormattedCharSequence> lines = font.split(label, w - 24);
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            g.drawString(font, lines.get(i), x + 4, y + (lines.size() == 1 ? 7 : 2 + i * 9), enough ? 0xFFFFFFFF : SOFT, false);
        }
        List<Component> tip = List.of(label, Component.literal(have + " / " + price.getCount() + " ").append(price.getHoverName()).withStyle(enough ? ChatFormatting.GREEN : ChatFormatting.RED));
        buttons.add(new Button(x, y, w, 21, tip, enough ? click : null));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        if (menu.getCarried().isEmpty()) {
            for (Button button : buttons) {
                if (inside(mouseX, mouseY, button.x, button.y, button.w, button.h)) {
                    List<FormattedCharSequence> lines = new ArrayList<>();
                    button.tip.forEach(t -> lines.addAll(font.split(t, 200)));
                    g.renderTooltip(font, lines, mouseX, mouseY);
                }
            }
            WorkState.Thing thing = thing(mouseX, mouseY);
            if (thing != null) {
                List<Component> tip = new ArrayList<>(getTooltipFromItem(minecraft, thing.item()));
                tip.add(Component.translatable("gui.lebendeswerk.stock", thing.count(), thing.spare()).withStyle(ChatFormatting.GOLD));
                tip.add(Component.translatable("gui.lebendeswerk.stock.tip").withStyle(ChatFormatting.GRAY));
                g.renderTooltip(font, tip, thing.item().getTooltipImage(), thing.item(), mouseX, mouseY);
            } else if (overStock(mouseX, mouseY)) {
                g.renderTooltip(font, Component.translatable("gui.lebendeswerk.feed"), mouseX, mouseY);
            }
        }
        renderTooltip(g, mouseX, mouseY);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    private boolean overStock(double x, double y) {
        return inside(x, y, leftPos + STOCK_X, topPos + STOCK_Y, STOCK_COLS * 18, STOCK_ROWS * 18);
    }

    @Nullable
    private WorkState.Thing thing(double x, double y) {
        if (!overStock(x, y)) {
            return null;
        }
        int at = (int) (x - leftPos - STOCK_X) / 18 + ((int) (y - topPos - STOCK_Y) / 18 + scroll) * STOCK_COLS;
        return at < menu.state.stock().size() ? menu.state.stock().get(at) : null;
    }

    /** Für JEI: was im Vorrat gerade unter der Maus liegt. */
    @Nullable
    public ItemStack stockUnderMouse(double x, double y) {
        WorkState.Thing thing = thing(x, y);
        return thing == null ? null : thing.item();
    }

    static String number(double value) {
        return String.format(Minecraft.getInstance().getLocale(), value < 10 ? "%.1f" : "%.0f", value);
    }

    static String shorten(long value) {
        String[] units = {"", "k", "M", "G", "T"};
        double v = value;
        int unit = 0;
        while (v >= 1000 && unit < units.length - 1) {
            v /= 1000;
            unit++;
        }
        return unit == 0 ? Long.toString(value) : number(v) + units[unit];
    }

    // ---------------------------------------------------------------- Maus

    private int chamberAt(double x, double y) {
        for (int c = 0; c < WorkMath.CHAMBERS; c++) {
            if (WorkMath.open(nest().stage(), c) && inside(x, y, leftPos + menu.slots.get(c).x - 2, topPos + menu.slots.get(c).y - 2, 20, 20)) {
                return c;
            }
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(double x, double y, int key) {
        for (Button button : buttons) {
            if (button.click != null && key == 0 && inside(x, y, button.x, button.y, button.w, button.h)) {
                button.click.run();
                return true;
            }
        }
        if (overStock(x, y)) {
            WorkState.Thing thing = thing(x, y);
            if (!menu.getCarried().isEmpty()) {
                send(Op.PUT, 0, "", ItemStack.EMPTY);
            } else if (thing != null) {
                send(Op.TAKE, hasShiftDown() ? 1 : 0, "", thing.item());
            }
            return true;
        }
        int chamber = chamberAt(x, y);
        if (chamber >= 0 && key == 0 && menu.getCarried().isEmpty() && !hasShiftDown()) {
            // Ein Klick wählt aus, erst Ziehen hebt das Organ hoch.
            selected = chamber;
            pressed = organ(chamber).isEmpty() ? -1 : chamber;
            return true;
        }
        if (chamber < 0 && inside(x, y, leftPos + BODY_X, topPos + BODY_Y, BODY_W, BODY_H)) {
            selected = -1;
        }
        return super.mouseClicked(x, y, key);
    }

    @Override
    public boolean mouseDragged(double x, double y, int key, double dx, double dy) {
        if (pressed >= 0) {
            if (chamberAt(x, y) != pressed && menu.getCarried().isEmpty()) {
                slotClicked(menu.slots.get(pressed), pressed, 0, ClickType.PICKUP);
            }
            return true;
        }
        return super.mouseDragged(x, y, key, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int key) {
        if (pressed >= 0) {
            int from = pressed;
            pressed = -1;
            if (!menu.getCarried().isEmpty()) {
                int to = chamberAt(x, y);
                if (to >= 0) {
                    slotClicked(menu.slots.get(to), to, 0, ClickType.PICKUP);
                    selected = to;
                    if (!menu.getCarried().isEmpty()) {
                        // Zwei Organe tauschen die Plätze.
                        slotClicked(menu.slots.get(from), from, 0, ClickType.PICKUP);
                    }
                }
            }
            return true;
        }
        return super.mouseReleased(x, y, key);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (overStock(x, y)) {
            scroll -= (int) Math.signum(dy);
            return true;
        }
        if (inside(x, y, leftPos + SIDE_X, topPos + BODY_Y, SIDE_W, BUTTON_Y - BODY_Y)) {
            first -= (int) Math.signum(dy);
            return true;
        }
        return super.mouseScrolled(x, y, dx, dy);
    }
}
