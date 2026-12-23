package io.github.stanis360.klangkraftwerk.client;

import io.github.stanis360.klangkraftwerk.KlangConfig;
import io.github.stanis360.klangkraftwerk.ModContent;
import io.github.stanis360.klangkraftwerk.block.HeartBlockEntity;
import io.github.stanis360.klangkraftwerk.item.UpgradeType;
import io.github.stanis360.klangkraftwerk.logic.Chord;
import io.github.stanis360.klangkraftwerk.logic.Conductor;
import io.github.stanis360.klangkraftwerk.logic.Harmony;
import io.github.stanis360.klangkraftwerk.logic.KlangMath;
import io.github.stanis360.klangkraftwerk.menu.HeartMenu;
import io.github.stanis360.klangkraftwerk.net.SetBarPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Drei Seiten: das Lied schreiben, im Klangbuch blättern, das Herz ausbauen. Takte und Strom bleiben immer sichtbar. */
final class HeartScreen extends AbstractContainerScreen<HeartMenu> {
    private static final int BRASS = 0xFFC79A4B;
    private static final int BRASS_DARK = 0xFF6B4E26;
    private static final int BACKGROUND = 0xFF171A2B;
    private static final int PANEL = 0xFF0F1120;
    private static final int LINE = 0xFF343B5E;
    private static final int TEXT = 0xFFEDEBF7;
    private static final int MUTED = 0xFF9AA2C6;
    private static final int GOLD = 0xFFFFD98A;
    private static final int GOOD = 0xFF9BE8C0;
    private static final int WARN = 0xFFFFB27A;

    private static final int WIDTH = 252;
    private static final int HEIGHT = 230;
    private static final int PANEL_X = 7;
    private static final int PANEL_Y = 22;
    private static final int PANEL_WIDTH = WIDTH - 2 * PANEL_X;
    private static final int PANEL_HEIGHT = 134;
    private static final int WHEEL_X = 72;
    private static final int WHEEL_Y = PANEL_Y + 67;
    private static final int WHEEL_RADIUS = 52;
    private static final int TONE_RADIUS = 8;
    private static final int INFO_X = 144;
    private static final int INFO_WIDTH = 96;
    private static final int BARS_Y = 160;
    private static final int BAR_SIZE = 28;
    private static final int BAR_STEP = 30;
    private static final int BOOK_COLUMNS = 8;
    private static final int BOOK_STEP_X = 29;
    private static final int BOOK_STEP_Y = 34;
    private static final int BOOK_X = PANEL_X + 3;
    private static final int BOOK_Y = PANEL_Y + 5;
    private static final int FOOTER_Y = 193;
    private static final int VOLUME_X = 190;
    private static final int VOLUME_WIDTH = 50;
    private static final int TAB_WIDTH = 56;
    private static final int TAB_STEP = 58;
    private static final int BANNER_TICKS = 80;
    private static final String[] SLOT_HINTS = {"heart", "power", "echo", "growth", "conductor", "shards"};
    private static final List<Supplier<ItemStack>> SLOT_ICONS = List.of(() -> ModContent.HEART_TIERS.getFirst().toStack(), ModContent.POWER::toStack,
            ModContent.ECHO::toStack, ModContent.GROWTH::toStack, ModContent.CONDUCTOR::toStack, ModContent.SHARD::toStack);

    private enum Page { SONG, BOOK, BUILD }

    private static Page page = Page.SONG;

    private final HeartBlockEntity heart;
    private final List<Button> songButtons = new ArrayList<>();
    private Button conductButton;
    private int selectedBar;
    private int seenChords;
    @Nullable
    private Chord bannerChord;
    private int bannerTicks;
    private boolean draggingVolume;

    HeartScreen(HeartMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        heart = menu.heart;
        imageWidth = WIDTH;
        imageHeight = HEIGHT;
        seenChords = heart.known();
    }

    // ---------------------------------------------------------------- Aufbau

    @Override
    protected void init() {
        super.init();
        songButtons.clear();
        int y = topPos + PANEL_Y + 86;
        songButton("turn_left", INFO_X, y, 22, () -> edit(Harmony.transpose(tones(), -1)));
        songButton("turn_right", INFO_X + 24, y, 22, () -> edit(Harmony.transpose(tones(), 1)));
        songButton("listen", INFO_X + 48, y, 22, () -> HeartPlayer.preview(heart, tones()));
        songButton("clear", INFO_X + 72, y, 22, () -> edit(0));
        conductButton = songButton("conduct", INFO_X, y + 22, 94, () -> {
            if (minecraft != null && minecraft.gameMode != null) {
                heart.acceptBars();
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, HeartMenu.CONDUCT_BUTTON);
            }
        });
        show(page);
    }

    private Button songButton(String key, int x, int y, int width, Runnable action) {
        Button button = Button.builder(text(key), b -> action.run()).bounds(leftPos + x, y, width, 18)
                .tooltip(Tooltip.create(text(key + ".hint"))).build();
        songButtons.add(addRenderableWidget(button));
        return button;
    }

    private void show(Page next) {
        page = next;
        menu.slotsVisible = page == Page.BUILD;
        songButtons.forEach(button -> button.visible = page == Page.SONG);
    }

    @Override
    protected void containerTick() {
        selectedBar = Math.min(selectedBar, heart.maxBars() - 1);
        boolean canConduct = heart.upgrades(UpgradeType.CONDUCTOR) > 0;
        if (conductButton.active != canConduct) {
            conductButton.active = canConduct;
            conductButton.setTooltip(Tooltip.create(text(canConduct ? "conduct.hint" : "conduct.missing")));
        }
        int gained = heart.known() & ~seenChords;
        if (gained != 0) {
            // Beim Öffnen kennt der Bildschirm den Stand noch nicht, das ist keine Entdeckung.
            if (Integer.bitCount(gained) == 1) {
                bannerChord = Chord.values()[Integer.numberOfTrailingZeros(gained)];
                bannerTicks = BANNER_TICKS;
                HeartPlayer.fanfare(heart, bannerChord.mask);
            }
            seenChords = heart.known();
        }
        bannerTicks = Math.max(0, bannerTicks - 1);
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("gui.klangkraftwerk." + key, args);
    }

    private static Component chordName(Chord chord) {
        return Component.translatable("chord.klangkraftwerk." + chord.key());
    }

    private static Component toneName(int tone) {
        return Component.translatable("tone.klangkraftwerk." + tone);
    }

    private static Component fullName(@Nullable Harmony.Match match) {
        if (match == null) {
            return text("noise");
        }
        // Gleichmäßige Klänge haben keinen eindeutigen Grundton, da stört ein Name nur.
        return match.chord().symmetric() ? chordName(match.chord())
                : text("chord", toneName(match.root()), chordName(match.chord()));
    }

    private boolean knows(Chord chord) {
        return (heart.known() & chord.bit()) != 0;
    }

    private int tones() {
        return heart.bar(selectedBar);
    }

    // ---------------------------------------------------------------- Eingaben

    private void edit(int tones) {
        if (tones == tones()) {
            return;
        }
        heart.setBar(selectedBar, tones);
        PacketDistributor.sendToServer(new SetBarPayload(menu.containerId, selectedBar, tones));
        HeartPlayer.preview(heart, tones);
    }

    private void click() {
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = mouseX - leftPos;
        double y = mouseY - topPos;
        int tab = tabAt(x, y);
        if (tab >= 0) {
            show(Page.values()[tab]);
            click();
            return true;
        }
        int bar = barAt(x, y);
        if (bar >= 0) {
            if (bar < heart.maxBars()) {
                selectedBar = bar;
                if (button == 1) {
                    edit(0);
                } else {
                    HeartPlayer.preview(heart, tones());
                }
            }
            return true;
        }
        if (overVolume(x, y)) {
            draggingVolume = true;
            setVolume(x);
            return true;
        }
        int tone = page == Page.SONG ? toneAt(x, y) : -1;
        if (tone >= 0) {
            int next = tones() ^ 1 << tone;
            if (heart.allows(selectedBar, next)) {
                edit(next);
            }
            return true;
        }
        Chord chord = page == Page.BOOK ? chordAt(x, y) : null;
        if (chord != null) {
            if (knows(chord) && chord.size() <= heart.maxTones()) {
                int previous = heart.bar(Math.floorMod(selectedBar - 1, heart.maxBars()));
                edit(Conductor.place(chord, previous));
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (draggingVolume) {
            setVolume(mouseX - leftPos);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (draggingVolume) {
            draggingVolume = false;
            KlangConfig.VOLUME.save();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private static void setVolume(double x) {
        KlangConfig.VOLUME.set((int) Math.round(Mth.clamp((x - VOLUME_X) / VOLUME_WIDTH, 0, 1) * 100));
    }

    private static boolean overVolume(double x, double y) {
        return x >= VOLUME_X - 14 && x <= VOLUME_X + VOLUME_WIDTH + 3 && y >= FOOTER_Y + 15 && y <= FOOTER_Y + 28;
    }

    private static int tabX(int tab) {
        return WIDTH - 5 - (3 - tab) * TAB_STEP;
    }

    private static int tabAt(double x, double y) {
        for (int tab = 0; tab < 3; tab++) {
            if (x >= tabX(tab) && x < tabX(tab) + TAB_WIDTH && y >= 5 && y < 20) {
                return tab;
            }
        }
        return -1;
    }

    private static int barAt(double x, double y) {
        int bar = (int) Math.floor((x - PANEL_X) / BAR_STEP);
        boolean inside = bar >= 0 && bar < KlangMath.MAX_BARS && x < PANEL_X + bar * BAR_STEP + BAR_SIZE && y >= BARS_Y && y < BARS_Y + BAR_SIZE;
        return inside ? bar : -1;
    }

    private static int toneAt(double x, double y) {
        for (int tone = 0; tone < Harmony.TONES; tone++) {
            if (Math.hypot(x - WHEEL_X - Wheel.x(tone, WHEEL_RADIUS), y - WHEEL_Y - Wheel.y(tone, WHEEL_RADIUS)) <= TONE_RADIUS + 1.5) {
                return tone;
            }
        }
        return -1;
    }

    @Nullable
    private static Chord chordAt(double x, double y) {
        int column = (int) Math.floor((x - BOOK_X) / BOOK_STEP_X);
        int row = (int) Math.floor((y - BOOK_Y) / BOOK_STEP_Y);
        int index = row * BOOK_COLUMNS + column;
        return column >= 0 && column < BOOK_COLUMNS && row >= 0 && index < Chord.values().length ? Chord.values()[index] : null;
    }

    // ---------------------------------------------------------------- Zeichnen

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.pose().pushPose();
        g.pose().translate(leftPos, topPos, 0);
        frame(g, 0, 0, WIDTH, HEIGHT);
        g.fill(PANEL_X, PANEL_Y, WIDTH - PANEL_X, PANEL_Y + PANEL_HEIGHT, PANEL);
        g.renderOutline(PANEL_X, PANEL_Y, PANEL_WIDTH, PANEL_HEIGHT, LINE);
        tabs(g, mouseX - leftPos, mouseY - topPos);
        switch (page) {
            case SONG -> songPage(g, mouseX - leftPos, mouseY - topPos);
            case BOOK -> bookPage(g, mouseX - leftPos, mouseY - topPos);
            case BUILD -> buildPage(g);
        }
        bars(g, partialTick);
        footer(g);
        g.pose().popPose();
    }

    private static void frame(GuiGraphics g, int x, int y, int width, int height) {
        g.fill(x + 1, y, x + width - 1, y + height, BRASS_DARK);
        g.fill(x, y + 1, x + width, y + height - 1, BRASS_DARK);
        g.fill(x + 1, y + 1, x + width - 1, y + height - 1, BRASS);
        g.fill(x + 2, y + 2, x + width - 2, y + height - 2, BRASS_DARK);
        g.fillGradient(x + 3, y + 3, x + width - 3, y + height - 3, 0xFF20243C, BACKGROUND);
    }

    private void tabs(GuiGraphics g, int mouseX, int mouseY) {
        for (int tab = 0; tab < 3; tab++) {
            boolean active = page.ordinal() == tab;
            int x = tabX(tab);
            g.fill(x, 5, x + TAB_WIDTH, 20, active ? BRASS : LINE);
            g.fill(x + 1, 6, x + TAB_WIDTH - 1, active ? 22 : 19, active ? PANEL : BACKGROUND);
            Component name = text("page." + Page.values()[tab].name().toLowerCase(Locale.ROOT));
            g.drawString(font, name, x + (TAB_WIDTH - font.width(name)) / 2, 9, active ? GOLD : tabAt(mouseX, mouseY) == tab ? TEXT : MUTED, false);
        }
    }

    private void songPage(GuiGraphics g, int mouseX, int mouseY) {
        int mask = tones();
        Wheel.disc(g, WHEEL_X, WHEEL_Y, WHEEL_RADIUS + 13, 0xFF1A1E34);
        Wheel.disc(g, WHEEL_X, WHEEL_Y, WHEEL_RADIUS - 11, PANEL);
        for (int tone = 0; tone < Harmony.TONES; tone++) {
            Wheel.line(g, WHEEL_X, WHEEL_Y, WHEEL_X + Wheel.x(tone, WHEEL_RADIUS - 11), WHEEL_Y + Wheel.y(tone, WHEEL_RADIUS - 11), 0.6, 0x00343B5E, 0xFF343B5E);
        }
        Wheel.shape(g, WHEEL_X, WHEEL_Y, WHEEL_RADIUS, mask, 2, 1);
        int hovered = toneAt(mouseX, mouseY);
        boolean full = Integer.bitCount(mask) >= heart.maxTones();
        for (int tone = 0; tone < Harmony.TONES; tone++) {
            double x = WHEEL_X + Wheel.x(tone, WHEEL_RADIUS);
            double y = WHEEL_Y + Wheel.y(tone, WHEEL_RADIUS);
            boolean on = (mask >> tone & 1) != 0;
            int color = ToneColors.of(tone);
            boolean light = on || hovered == tone && !full;
            Wheel.disc(g, x, y, TONE_RADIUS + (hovered == tone ? 1.5 : 0.8), ToneColors.argb(light ? color : ToneColors.mix(color, 0x1A1E34, full ? 0.75f : 0.5f), 1));
            Wheel.disc(g, x, y, TONE_RADIUS - 0.4, on ? ToneColors.argb(color, 1) : BACKGROUND);
            Component name = toneName(tone);
            g.drawString(font, name, (int) Math.round(x - font.width(name) / 2.0 + 0.5), (int) Math.round(y) - 4, on ? 0xFF14162A : full ? 0xFF656D94 : TEXT, false);
        }
        if (mask != 0) {
            Component power = text("factor", decimal(Harmony.chordPower(mask, heart.crystals().size())));
            g.drawString(font, power, WHEEL_X - font.width(power) / 2, WHEEL_Y - 4, TEXT, true);
        }

        Harmony.Match match = Harmony.recognize(mask);
        int y = PANEL_Y + 8;
        g.drawString(font, text("bar", selectedBar + 1, heart.maxBars()), INFO_X, y, MUTED, false);
        right(g, text("tones", Integer.bitCount(mask), heart.maxTones()), INFO_X + INFO_WIDTH - 2, y, MUTED);
        y += 13;
        Component name = mask == 0 ? text("empty") : fullName(match);
        y = wrapped(g, name, y, match != null ? GOLD : TEXT) + 3;
        wrapped(g, advice(mask, match), y, MUTED);
    }

    /** Ein Satz, der beim Suchen hilft. */
    private Component advice(int mask, @Nullable Harmony.Match match) {
        int size = Integer.bitCount(mask);
        if (size == 0) {
            return text("advice.empty");
        }
        if (size > heart.crystals().size()) {
            return text("advice.crystals", size, heart.crystals().size());
        }
        if (match != null) {
            int previous = heart.bar(Math.floorMod(selectedBar - 1, heart.maxBars()));
            boolean leap = previous != 0 && previous != mask && (previous & mask) == 0;
            return leap ? text("advice.leap") : previous == mask && heart.song().size() > 1 ? text("advice.same") : text("advice.known");
        }
        return text("advice." + Harmony.hint(mask, heart.known(), heart.maxTones()).name().toLowerCase(Locale.ROOT));
    }

    private int wrapped(GuiGraphics g, Component text, int y, int color) {
        for (FormattedCharSequence line : font.split(text, INFO_WIDTH)) {
            g.drawString(font, line, INFO_X, y, color, false);
            y += 10;
        }
        return y;
    }

    private void bookPage(GuiGraphics g, int mouseX, int mouseY) {
        Chord hovered = chordAt(mouseX, mouseY);
        for (Chord chord : Chord.values()) {
            int x = BOOK_X + chord.ordinal() % BOOK_COLUMNS * BOOK_STEP_X;
            int y = BOOK_Y + chord.ordinal() / BOOK_COLUMNS * BOOK_STEP_Y;
            boolean known = knows(chord);
            boolean reachable = chord.size() <= heart.maxTones();
            g.fill(x, y, x + 27, y + 32, known ? 0xFF1C2140 : 0xFF14172A);
            g.renderOutline(x, y, 27, 32, chord == hovered ? BRASS : known ? LINE : 0xFF20253F);
            if (known) {
                Wheel.small(g, x + 13.5, y + 13, 9, chord.mask, reachable ? 1 : 0.4f);
                Component factor = text("factor", decimal(chord.power));
                scaled(g, factor, x + 13.5f, y + 25, reachable ? TEXT : MUTED);
            } else {
                Component mark = Component.literal("?");
                g.drawString(font, mark, x + 11, y + 8, reachable ? MUTED : 0xFF454C70, false);
                scaled(g, text("tone_count", chord.size()), x + 13.5f, y + 25, reachable ? MUTED : 0xFF454C70);
            }
        }
        int known = Integer.bitCount(heart.known());
        int y = PANEL_Y + PANEL_HEIGHT - 24;
        g.drawString(font, text("book", known, Chord.values().length), BOOK_X + 2, y, GOLD, false);
        right(g, text("book.bonus", known * 4), WIDTH - PANEL_X - 5, y, GOOD);
        g.drawString(font, text("book.click", selectedBar + 1), BOOK_X + 2, y + 11, MUTED, false);
    }

    private void scaled(GuiGraphics g, Component text, float centerX, float y, int color) {
        g.pose().pushPose();
        g.pose().translate(centerX, y, 0);
        g.pose().scale(0.6f, 0.6f, 1);
        g.drawString(font, text, -font.width(text) / 2, 0, color, false);
        g.pose().popPose();
    }

    private void buildPage(GuiGraphics g) {
        for (Slot slot : menu.slots) {
            boolean machine = slot.index < HeartBlockEntity.SLOTS;
            g.fill(slot.x - 1, slot.y - 1, slot.x + 17, slot.y + 17, machine ? BRASS_DARK : LINE);
            g.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, 0xFF1C2038);
            if (machine && !slot.hasItem()) {
                // Der blasse Gegenstand zeigt, was hier hineingehört.
                g.renderFakeItem(SLOT_ICONS.get(slot.index).get(), slot.x, slot.y);
                g.fill(RenderType.guiGhostRecipeOverlay(), slot.x, slot.y, slot.x + 16, slot.y + 16, 0xC81C2038);
            }
        }
        int y = HeartMenu.MACHINE_Y + 23;
        g.drawString(font, text("crystals", heart.crystals().size(), heart.maxCrystals()), HeartMenu.MACHINE_X, y,
                heart.crystals().isEmpty() ? WARN : TEXT, false);
        if (heart.surplusCrystals() > 0) {
            right(g, text("surplus", heart.surplusCrystals()), WIDTH - 14, y, WARN);
        } else {
            right(g, text("song_bonus", decimal(Harmony.songPower(heart.song()))), WIDTH - 14, y, GOOD);
        }
    }

    private void bars(GuiGraphics g, float partialTick) {
        List<Integer> song = heart.song();
        int playing = -1;
        long time = heart.getLevel() == null ? 0 : heart.getLevel().getGameTime();
        if (heart.stage() > 0 && !song.isEmpty()) {
            int place = (int) (time / HeartBlockEntity.BAR_TICKS % song.size());
            for (int bar = 0; bar < heart.maxBars() && playing < 0; bar++) {
                boolean counts = heart.bar(bar) != 0 && Integer.bitCount(heart.bar(bar)) <= heart.maxTones();
                if (counts && place-- == 0) {
                    playing = bar;
                }
            }
        }
        for (int bar = 0; bar < KlangMath.MAX_BARS; bar++) {
            int x = PANEL_X + bar * BAR_STEP;
            boolean open = bar < heart.maxBars();
            g.fill(x, BARS_Y, x + BAR_SIZE, BARS_Y + BAR_SIZE, open ? PANEL : 0xFF14172A);
            if (bar == playing) {
                float beat = (time % HeartBlockEntity.BAR_TICKS + partialTick) / HeartBlockEntity.BAR_TICKS;
                g.fill(x, BARS_Y, x + BAR_SIZE, BARS_Y + BAR_SIZE, ToneColors.argb(0xFFD98A, 0.22f * (1 - beat)));
                g.fill(x + 1, BARS_Y + BAR_SIZE - 3, x + 1 + (int) ((BAR_SIZE - 2) * beat), BARS_Y + BAR_SIZE - 1, GOLD);
            }
            g.renderOutline(x, BARS_Y, BAR_SIZE, BAR_SIZE, bar == selectedBar && open ? BRASS : open ? LINE : 0xFF20253F);
            if (!open) {
                lock(g, x + 10, BARS_Y + 9);
            } else if (heart.bar(bar) == 0) {
                g.drawString(font, "+", x + 11, BARS_Y + 10, LINE, false);
            } else {
                Wheel.small(g, x + 14, BARS_Y + 13.5, 9.5, heart.bar(bar), 1);
            }
        }
    }

    private static void lock(GuiGraphics g, int x, int y) {
        g.renderOutline(x + 2, y, 4, 5, 0xFF454C70);
        g.fill(x, y + 4, x + 8, y + 10, 0xFF454C70);
    }

    private void footer(GuiGraphics g) {
        Component output = text("output", number(heart.output()));
        g.drawString(font, output, PANEL_X + 1, FOOTER_Y, GOLD, false);
        right(g, text("energy", number(heart.energy()), number(heart.energyCapacity())), WIDTH - PANEL_X - 1, FOOTER_Y, MUTED);

        int y = FOOTER_Y + 13;
        int width = 160;
        float value = (float) heart.resonance();
        g.fill(PANEL_X, y, PANEL_X + width, y + 6, PANEL);
        for (int i = 0; i < (width - 2) * value; i++) {
            int color = ToneColors.of(i * Harmony.TONES / (width - 2));
            int next = ToneColors.of(i * Harmony.TONES / (width - 2) + 1);
            float within = i * Harmony.TONES / (float) (width - 2) % 1;
            g.fill(PANEL_X + 1 + i, y + 1, PANEL_X + 2 + i, y + 5, ToneColors.argb(ToneColors.mix(color, next, within), 1));
        }
        g.renderOutline(PANEL_X, y, width, 6, LINE);
        boolean fine = heart.status().ordinal() >= HeartBlockEntity.Status.FULL.ordinal();
        Component status = heart.stage() > 0 && fine
                ? text("stage", text("stage." + heart.stage()), text("status." + heart.status().name().toLowerCase(Locale.ROOT), (int) (value * 100)))
                : text("status." + heart.status().name().toLowerCase(Locale.ROOT));
        g.drawString(font, status, PANEL_X + 1, y + 9, fine ? GOOD : WARN, false);

        int volume = KlangConfig.VOLUME.get();
        speaker(g, VOLUME_X - 13, y + 3, volume);
        g.fill(VOLUME_X, y + 6, VOLUME_X + VOLUME_WIDTH, y + 8, LINE);
        g.fill(VOLUME_X, y + 6, VOLUME_X + VOLUME_WIDTH * volume / 100, y + 8, BRASS);
        Wheel.disc(g, VOLUME_X + VOLUME_WIDTH * volume / 100.0, y + 7, 3, TEXT);
    }

    private static void speaker(GuiGraphics g, int x, int y, int volume) {
        g.fill(x, y + 2, x + 2, y + 6, MUTED);
        g.fill(x + 2, y + 1, x + 3, y + 7, MUTED);
        g.fill(x + 3, y, x + 4, y + 8, MUTED);
        if (volume > 0) {
            g.fill(x + 6, y + 2, x + 7, y + 6, MUTED);
        }
        if (volume > 50) {
            g.fill(x + 8, y + 1, x + 9, y + 7, MUTED);
        }
        if (volume == 0) {
            Wheel.line(g, x + 5, y + 2, x + 9, y + 6, 1, WARN, WARN);
            Wheel.line(g, x + 9, y + 2, x + 5, y + 6, 1, WARN, WARN);
        }
    }

    private void banner(GuiGraphics g) {
        if (bannerChord == null || bannerTicks == 0) {
            return;
        }
        float shown = Mth.clamp(Math.min(bannerTicks, BANNER_TICKS - bannerTicks) / 6f, 0, 1);
        int width = 176;
        int x = leftPos + (WIDTH - width) / 2;
        int y = topPos - 6 - (int) (26 * shown) + 14;
        g.pose().pushPose();
        g.pose().translate(0, 0, 350);
        frame(g, x, y, width, 34);
        Wheel.small(g, x + 19, y + 17, 11, bannerChord.mask, 1);
        g.drawString(font, text("discovered"), x + 38, y + 8, MUTED, false);
        g.drawString(font, chordName(bannerChord), x + 38, y + 19, GOLD, false);
        right(g, text("discovered.bonus"), x + width - 8, y + 19, GOOD);
        g.pose().popPose();
    }

    private void right(GuiGraphics g, Component text, int x, int y, int color) {
        g.drawString(font, text, x - font.width(text), y, color, false);
    }

    private static String decimal(double value) {
        return String.format(Locale.GERMANY, "%.2f", value).replaceAll("0$", "");
    }

    private static String number(int value) {
        if (value >= 1_000_000_000) {
            return String.format(Locale.GERMANY, "%.2f G", value / 1e9);
        }
        if (value >= 1_000_000) {
            return String.format(Locale.GERMANY, "%.1f M", value / 1e6);
        }
        return String.format(Locale.GERMANY, "%,d", value);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 9, 9, GOLD, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        banner(g);
        renderTooltip(g, mouseX, mouseY);
        List<Component> lines = hoverText(mouseX - leftPos, mouseY - topPos);
        if (!lines.isEmpty()) {
            g.renderTooltip(font, lines.stream().flatMap(line -> font.split(line, 180).stream()).toList(), mouseX, mouseY);
        }
    }

    private List<Component> hoverText(int x, int y) {
        if (page == Page.BUILD && hoveredSlot != null) {
            boolean hint = hoveredSlot.index < SLOT_HINTS.length && !hoveredSlot.hasItem() && menu.getCarried().isEmpty();
            return hint ? List.of(text("slot." + SLOT_HINTS[hoveredSlot.index])) : List.of();
        }
        int bar = barAt(x, y);
        if (bar >= heart.maxBars()) {
            return List.of(text("bar.locked"));
        }
        if (bar >= 0) {
            int mask = heart.bar(bar);
            return mask == 0 ? List.of(text("bar", bar + 1, heart.maxBars()), gray("bar.empty"))
                    : List.of(text("bar", bar + 1, heart.maxBars()), fullName(Harmony.recognize(mask)), gray("bar.hint"));
        }
        if (overVolume(x, y)) {
            return List.of(text("volume", KlangConfig.VOLUME.get()));
        }
        Chord chord = page == Page.BOOK ? chordAt(x, y) : null;
        if (chord == null) {
            return List.of();
        }
        if (chord.size() > heart.maxTones()) {
            return List.of(knows(chord) ? chordName(chord) : text("unknown"), gray("book.tier", chord.size()));
        }
        return List.of(knows(chord) ? chordName(chord) : text("unknown"),
                Component.translatable("chord.klangkraftwerk." + chord.key() + ".hint").withStyle(ChatFormatting.GRAY));
    }

    private static Component gray(String key, Object... args) {
        return text(key, args).copy().withStyle(ChatFormatting.GRAY);
    }
}
