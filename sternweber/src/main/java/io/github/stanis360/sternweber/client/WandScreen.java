package io.github.stanis360.sternweber.client;

import io.github.stanis360.sternweber.ModContent;
import io.github.stanis360.sternweber.item.WandData;
import io.github.stanis360.sternweber.item.WandItem;
import io.github.stanis360.sternweber.logic.OwnSpell;
import io.github.stanis360.sternweber.logic.Shape;
import io.github.stanis360.sternweber.logic.StarColor;
import io.github.stanis360.sternweber.logic.StarMath;
import io.github.stanis360.sternweber.net.SpellText;
import io.github.stanis360.sternweber.net.WandPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Das Menü des Stabs. Jede Änderung gilt sofort, es gibt nichts zu speichern. */
final class WandScreen extends Screen {
    private static final int WIDTH = 316;
    private static final int HEIGHT = 226;
    private static final int LEFT = 8;
    private static final int SKY_Y = 22;
    private static final int SKY_W = 146;
    private static final int SKY_H = 92;
    private static final int SHAPE_Y = 118;
    private static final int SHAPE_W = 24;
    private static final int COLOR_Y = 144;
    private static final int COLOR_W = 49;
    private static final int COLOR_H = 27;
    private static final int TEXT_X = 160;
    private static final int TEXT_W = 148;
    private static final int STEP_Y = 47;
    private static final int STEP_H = 18;
    private static final int SLOT_Y = 188;
    private static final int SLOT_H = 32;
    private static final int TEMPLATE_H = 30;

    private static final int TAB_W = 52;
    private static final String[] TABS = {"own.tab", "own.templates", "beast.tab"};
    private static final int TEMPLATES = 1;
    private static final int BEASTS = 2;

    private static int tab;

    private BeastTab beasts;

    private int slot;
    private int left;
    private int top;
    private final List<Component> tooltip = new ArrayList<>();

    WandScreen() {
        super(Component.translatable("item.sternweber.star_wand"));
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        beasts = new BeastTab(font);
        WandData data = data();
        if (data != null && data.currentSlot() >= 0) {
            slot = data.currentSlot();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Nullable
    private WandData data() {
        var stack = minecraft == null || minecraft.player == null ? null : minecraft.player.getMainHandItem();
        return stack != null && stack.getItem() instanceof WandItem ? stack.get(ModContent.WAND_DATA.get()) : null;
    }

    private OwnSpell spell() {
        WandData data = data();
        return data == null ? OwnSpell.EMPTY : data.own().spells().get(slot);
    }

    /** Zeigt die Änderung sofort und schickt sie zum Server. */
    private void change(OwnSpell spell, float pitch) {
        if (minecraft != null && minecraft.player != null) {
            WandItem.setOwn(minecraft.player.getMainHandItem(), slot, spell);
            PacketDistributor.sendToServer(new WandPayload(slot, spell));
        }
        click(pitch);
    }

    private void click(float pitch) {
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, pitch, 0.6f));
        }
    }

    private static MutableComponent text(String key, Object... args) {
        return Component.translatable("gui.sternweber." + key, args);
    }

    private static boolean inside(double x, double y, int left, int top, int width, int height) {
        return x >= left && y >= top && x < left + width && y < top + height;
    }

    @Override
    public void tick() {
        if (data() == null) {
            onClose();
        } else if (tab == BEASTS) {
            beasts.tick();
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return tab == BEASTS && scrollY != 0 && beasts.scroll(mouseX - left, mouseY - top, scrollY)
                || super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (minecraft != null && minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    // ---- Maus

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = mouseX - left;
        double y = mouseY - top;
        for (int i = 0; i < TABS.length; i++) {
            if (inside(x, y, tabX(i), 4, TAB_W, 14)) {
                tab = i;
                click(1.2f);
                return true;
            }
        }
        if (tab == BEASTS) {
            float pitch = beasts.click(x, y, button);
            if (pitch > 0) {
                click(pitch);
            }
            return pitch > 0 || super.mouseClicked(mouseX, mouseY, button);
        }
        for (int i = 0; i < OwnSpell.SLOTS; i++) {
            if (inside(x, y, slotX(i), SLOT_Y, COLOR_W, SLOT_H)) {
                slot = i;
                if (button == 1) {
                    change(new OwnSpell(spell().shape(), List.of()), 0.6f);
                } else {
                    change(spell(), 1);
                }
                return true;
            }
        }
        if (tab == TEMPLATES) {
            for (OwnSpell.Template template : OwnSpell.Template.values()) {
                if (inside(x, y, templateX(template), templateY(template), 148, TEMPLATE_H)) {
                    change(template.spell, 1.4f);
                    tab = 0;
                    return true;
                }
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }
        OwnSpell spell = spell();
        for (Shape shape : Shape.values()) {
            if (inside(x, y, shapeX(shape), SHAPE_Y, SHAPE_W, 22)) {
                change(spell.withShape(shape), 1.1f);
                return true;
            }
        }
        for (StarColor color : StarColor.values()) {
            if (inside(x, y, slotX(color.ordinal()), COLOR_Y, COLOR_W, COLOR_H)) {
                if (spell.colors().size() < OwnSpell.MAX_STARS) {
                    change(spell.add(color), 0.9f + color.ordinal() * 0.1f);
                }
                return true;
            }
        }
        int star = starAt(spell, x, y);
        if (star >= 0) {
            change(spell.remove(star), 0.6f);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** Stern unter der Maus, auf dem Bild oder in der Liste, sonst -1. */
    private static int starAt(OwnSpell spell, double x, double y) {
        for (int i = 0; i < spell.colors().size(); i++) {
            if (inside(x, y, TEXT_X, STEP_Y + i * STEP_H, TEXT_W, STEP_H - 2)
                    || Math.hypot(x - SpellPicture.x(spell.shape(), i, LEFT, SKY_W), y - SpellPicture.y(spell.shape(), i, SKY_Y, SKY_H)) < 8) {
                return i;
            }
        }
        return -1;
    }

    // ---- Zeichnen

    private static int tabX(int tab) {
        return WIDTH - 8 - (TABS.length - tab) * (TAB_W + 2) + 2;
    }

    private static int slotX(int i) {
        return LEFT + i * (COLOR_W + 1);
    }

    private static int shapeX(Shape shape) {
        return LEFT + shape.ordinal() * (SHAPE_W + 1) - shape.ordinal() / 3;
    }

    private static int templateX(OwnSpell.Template template) {
        return LEFT + template.ordinal() % 2 * 151;
    }

    private static int templateY(OwnSpell.Template template) {
        return SKY_Y + template.ordinal() / 2 * (TEMPLATE_H + 2);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        WandData data = data();
        if (data == null) {
            return;
        }
        tooltip.clear();
        int x = mouseX - left;
        int y = mouseY - top;
        g.pose().pushPose();
        g.pose().translate(left, top, 0);
        Ui.window(g, WIDTH, HEIGHT);
        g.drawString(font, title, LEFT + 1, 7, Ui.GOLD, false);
        for (int i = 0; i < TABS.length; i++) {
            boolean active = tab == i;
            g.fill(tabX(i), 4, tabX(i) + TAB_W, 18, active ? Ui.BORDER : inside(x, y, tabX(i), 4, TAB_W, 14) ? Ui.PANEL_HOVER : Ui.PANEL);
            center(g, text(TABS[i]), tabX(i) + TAB_W / 2, 7, active ? 0xFF1A1530 : Ui.TEXT);
        }
        switch (tab) {
            case TEMPLATES -> drawTemplates(g, x, y);
            case BEASTS -> beasts.draw(g, x, y, tooltip);
            default -> drawSpell(g, data, x, y);
        }
        if (tab != BEASTS) {
            drawSlots(g, data, x, y);
        }
        g.pose().popPose();
        if (!tooltip.isEmpty()) {
            g.renderTooltip(font, tooltip.stream().flatMap(line -> font.split(line, 200).stream()).toList(), mouseX, mouseY);
        }
    }

    private void center(GuiGraphics g, Component text, int x, int y, int color) {
        g.drawString(font, text, x - font.width(text) / 2, y, color, false);
    }

    /** Kürzt einen Text, der nicht in die Breite passt. */
    private void fit(GuiGraphics g, Component text, int x, int y, int width, int color) {
        FormattedCharSequence line = font.width(text) <= width ? text.getVisualOrderText()
                : Component.literal(font.plainSubstrByWidth(text.getString(), width - 6) + "…").getVisualOrderText();
        g.drawString(font, line, x, y, color, false);
    }

    private void drawSpell(GuiGraphics g, WandData data, int x, int y) {
        OwnSpell spell = spell();
        Ui.frame(g, LEFT - 1, SKY_Y - 1, SKY_W + 2, SKY_H + 2, Ui.EDGE, 0xFF0E1330);
        SpellPicture.sky(g, spell, LEFT, SKY_Y, SKY_W, SKY_H);
        SpellPicture.draw(g, spell, LEFT, SKY_Y, SKY_W, SKY_H, true);
        for (int i = 0; i < spell.colors().size(); i++) {
            int px = SpellPicture.x(spell.shape(), i, LEFT, SKY_W) + 6;
            int py = SpellPicture.y(spell.shape(), i, SKY_Y, SKY_H) - 9;
            g.drawString(font, String.valueOf(i + 1), px, py, Ui.TEXT, true);
        }
        for (Shape shape : Shape.values()) {
            boolean hover = inside(x, y, shapeX(shape), SHAPE_Y, SHAPE_W, 22);
            Ui.frame(g, shapeX(shape), SHAPE_Y, SHAPE_W, 22, shape == spell.shape() ? Ui.BORDER : Ui.EDGE, hover ? Ui.PANEL_HOVER : Ui.PANEL);
            Ui.shape(g, shapeX(shape) + 4, SHAPE_Y + 3, shape, shape == spell.shape() ? 0xFFD77A : 0x8C98C8);
            if (hover) {
                tooltip.add(text("shape." + shape.id()).withColor(Ui.GOLD));
                tooltip.add(Component.translatable("own.sternweber.form." + shape.id()));
            }
        }
        fit(g, SpellText.name(spell), TEXT_X, SKY_Y, TEXT_W, Ui.GOLD);
        fit(g, Component.translatable("own.sternweber.form." + spell.shape().id()), TEXT_X, SKY_Y + 11, TEXT_W, Ui.MUTED);
        if (spell.isEmpty()) {
            g.drawWordWrap(font, text("own.start"), TEXT_X, STEP_Y, TEXT_W, Ui.TEXT);
        }
        int hovered = starAt(spell, x, y);
        for (int i = 0; i < spell.colors().size(); i++) {
            StarColor color = spell.colors().get(i);
            int rowY = STEP_Y + i * STEP_H;
            g.fill(TEXT_X, rowY, TEXT_X + TEXT_W, rowY + STEP_H - 2, hovered == i ? Ui.PANEL_HOVER : Ui.PANEL);
            g.fill(TEXT_X, rowY, TEXT_X + 2, rowY + STEP_H - 2, Draw.argb(color.rgb, 1));
            Ui.star(g, TEXT_X + 10, rowY + 8, color.rgb, 5, 1);
            fit(g, SpellText.star(spell, i), TEXT_X + 19, rowY + 4, TEXT_W - 21, Ui.TEXT);
        }
        if (hovered >= 0) {
            tooltip.add(SpellText.star(spell, hovered));
            tooltip.add(text("own.remove").withColor(Ui.MUTED));
        }
        for (StarColor color : StarColor.values()) {
            int cx = slotX(color.ordinal());
            boolean full = spell.colors().size() >= OwnSpell.MAX_STARS;
            boolean hover = inside(x, y, cx, COLOR_Y, COLOR_W, COLOR_H);
            Ui.frame(g, cx, COLOR_Y, COLOR_W, COLOR_H, hover && !full ? Ui.BORDER : Ui.EDGE, hover && !full ? Ui.PANEL_HOVER : Ui.PANEL);
            Ui.star(g, cx + COLOR_W / 2, COLOR_Y + 9, color.rgb, 5, full ? 0.35f : 1);
            center(g, text("own.color." + color.id()), cx + COLOR_W / 2, COLOR_Y + 17, full ? Ui.MUTED : Ui.TEXT);
            if (hover) {
                if (full) {
                    tooltip.add(text("own.full"));
                } else {
                    tooltip.add(text("own.next").withColor(Ui.MUTED));
                    tooltip.add(SpellText.star(spell.add(color), spell.colors().size()));
                }
                if (data.own().focus() == color.ordinal()) {
                    tooltip.add(text("own.focus").withColor(Ui.GOLD));
                }
            }
        }
        int level = data.own().levelOf(spell);
        Component line = text("own.info", Ui.number(spell.cost()), level, StarMath.ownReach(level));
        fit(g, line, LEFT + 1, COLOR_Y + COLOR_H + 5, 180, Ui.MUTED);
        Component storage = text(data.own().storage().isPresent() ? "own.storage" : "own.no_storage");
        g.drawString(font, storage, WIDTH - LEFT - font.width(storage), COLOR_Y + COLOR_H + 5, data.own().storage().isPresent() ? Ui.GOOD : Ui.MUTED, false);
        if (inside(x, y, 190, COLOR_Y + COLOR_H + 3, WIDTH - 198, 12)) {
            data.own().storage().ifPresent(pos -> tooltip.add(Component.literal(pos.pos().toShortString())));
            tooltip.add(text("own.storage.hint"));
        }
    }

    private void drawTemplates(GuiGraphics g, int x, int y) {
        for (OwnSpell.Template template : OwnSpell.Template.values()) {
            int tx = templateX(template);
            int ty = templateY(template);
            int h = TEMPLATE_H;
            boolean hover = inside(x, y, tx, ty, 148, h);
            Ui.frame(g, tx, ty, 148, h, hover ? Ui.BORDER : Ui.EDGE, hover ? Ui.PANEL_HOVER : Ui.PANEL);
            SpellPicture.draw(g, template.spell, tx + 2, ty + 2, h - 4, h - 4, false);
            fit(g, SpellText.template(template), tx + h + 2, ty + 5, 90, Ui.GOLD);
            fit(g, Component.translatable("own.sternweber.template." + template.id() + ".short"), tx + h + 2, ty + 16, 146 - h, Ui.MUTED);
            for (int i = 0; i < template.spell.colors().size(); i++) {
                Ui.star(g, tx + 141 - (template.spell.colors().size() - 1 - i) * 8, ty + 8, template.spell.colors().get(i).rgb, 2, 1);
            }
            if (hover) {
                tooltip.add(SpellText.template(template).withColor(Ui.GOLD));
                tooltip.add(Component.translatable("own.sternweber.template." + template.id() + ".hint"));
                tooltip.add(text("own.take", slot + 1).withColor(Ui.MUTED));
            }
        }
    }

    private void drawSlots(GuiGraphics g, WandData data, int x, int y) {
        for (int i = 0; i < OwnSpell.SLOTS; i++) {
            OwnSpell spell = data.own().spells().get(i);
            int sx = slotX(i);
            boolean hover = inside(x, y, sx, SLOT_Y, COLOR_W, SLOT_H);
            Ui.frame(g, sx, SLOT_Y, COLOR_W, SLOT_H, i == slot ? Ui.BORDER : Ui.EDGE, i == slot ? 0xFF1A2046 : hover ? Ui.PANEL_HOVER : Ui.PANEL);
            g.drawString(font, String.valueOf(i + 1), sx + 3, SLOT_Y + 3, i == slot ? Ui.GOLD : Ui.MUTED, false);
            if (!spell.isEmpty()) {
                SpellPicture.draw(g, spell, sx + 12, SLOT_Y + 2, 28, 28, false);
            }
            if (hover) {
                tooltip.add(SpellText.name(spell).withColor(Ui.GOLD));
                tooltip.add(text(spell.isEmpty() ? "own.slot_empty" : "own.slot").withColor(Ui.MUTED));
            }
        }
    }
}
