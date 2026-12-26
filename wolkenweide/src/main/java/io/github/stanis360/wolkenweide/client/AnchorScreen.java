package io.github.stanis360.wolkenweide.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import io.github.stanis360.wolkenweide.ModContent;
import io.github.stanis360.wolkenweide.animal.Decor;
import io.github.stanis360.wolkenweide.animal.Product;
import io.github.stanis360.wolkenweide.animal.Species;
import io.github.stanis360.wolkenweide.block.AnchorBlockEntity;
import io.github.stanis360.wolkenweide.item.AnimalItem;
import io.github.stanis360.wolkenweide.logic.PastureMath;
import io.github.stanis360.wolkenweide.menu.AnchorMenu;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

public final class AnchorScreen extends AbstractContainerScreen<AnchorMenu> {
    private static final int INK = 0xFF2C4468;
    private static final int MUTED = 0xFF67809F;
    private static final int PAPER = 0xFFF7FBFF;
    private static final int LINE = 0xFFA9C4E4;
    private static final int SKY = 0xFF4E8FD0;
    private static final int GOOD = 0xFF2F8F4A;
    private static final int BAD = 0xFFC6493C;
    private static final int GOLD = 0xFFE0A020;

    private static final int LEFT = 10;
    private static final int TOP = 22;
    private static final int VIEW_WIDTH = 162;
    private static final int VIEW_HEIGHT = 98;
    private static final int RIGHT = 180;
    private static final int RIGHT_WIDTH = 148;
    private static final int ROW = 19;
    private static final int ROWS = 6;
    private static final int CELL = 23;
    private static final int COLUMNS = 7;
    private static final String[] TABS = {"herd", "book", "cloud"};
    private static final int TAB_WIDTH = 56;

    private final AnchorBlockEntity anchor;
    private final List<Button> buttons = new ArrayList<>();
    private final List<Hint> hints = new ArrayList<>();
    private int tab;
    private int scroll;
    private Species chosen;
    private Species page;

    private record Button(int x, int y, int width, int height, Component label, boolean on, Runnable action) {
        boolean at(double mouseX, double mouseY) {
            return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
        }
    }

    private record Hint(int x, int y, int width, int height, List<Component> lines) {}

    public AnchorScreen(AnchorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        anchor = menu.anchor;
        imageWidth = AnchorMenu.WIDTH;
        imageHeight = AnchorMenu.HEIGHT;
        chosen = herd().isEmpty() ? null : herd().getFirst();
        // Das Tierbuch schlägt dort auf, wo es weitergeht.
        page = anchor.project() != null ? anchor.project() : Arrays.stream(Species.values())
                .filter(s -> !anchor.knows(s) && (s.parent == null || anchor.knows(s.parent))).findFirst().orElse(Species.CHICKEN);
        if (herd().isEmpty()) {
            tab = 1;
        }
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("gui.wolkenweide." + key, args);
    }

    private static Component name(Species species) {
        return Component.translatable(species.key());
    }

    private List<Species> herd() {
        return Arrays.stream(Species.values()).filter(s -> anchor.count(s) > 0).toList();
    }

    private void press(int command, int value) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, command * 1000 + value);
        }
    }

    private float time(float partialTick) {
        return minecraft == null || minecraft.level == null ? 0 : minecraft.level.getGameTime() % 1_000_000 + partialTick;
    }

    // ---------------------------------------------------------------- Rahmen

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        buttons.clear();
        hints.clear();
        int x = leftPos;
        int y = topPos;
        int right = x + imageWidth;
        int bottom = y + imageHeight;
        // Kleine Wolkenbuckel gucken über den Rand.
        for (int i = 0; i < 9; i++) {
            int bump = 4 + (i * 5 % 4);
            int bx = x + 10 + i * 37;
            g.fill(bx, y - bump, bx + 24, y, 0xFFB9D2EE);
            g.fill(bx + 1, y - bump + 1, bx + 23, y, 0xFFFFFFFF);
        }
        g.fill(x - 2, y - 1, right + 2, bottom + 1, 0xFF6F95C4);
        g.fill(x - 1, y - 2, right + 1, bottom + 2, 0xFF6F95C4);
        g.fillGradient(x - 1, y - 1, right + 1, bottom + 1, 0xFFFFFFFF, 0xFFD5E5F7);
        g.fillGradient(x, y, right, y + 17, 0xFF9CCBF5, 0xFFC6E2FA);
        for (int i = 0; i < TABS.length; i++) {
            int tx = right - 8 - (TABS.length - i) * (TAB_WIDTH + 2);
            boolean on = tab == i;
            g.fill(tx, y + 2, tx + TAB_WIDTH, y + 17, on ? 0xFFFFFFFF : 0xFF7FB1E2);
            centered(g, text("tab." + TABS[i]), tx + TAB_WIDTH / 2f, y + 6, TAB_WIDTH - 4, on ? INK : 0xFFFFFFFF);
            int index = i;
            buttons.add(new Button(tx, y + 2, TAB_WIDTH, 15, null, on, () -> tab = index));
        }
        for (Slot slot : menu.slots) {
            slot(g, slot);
        }
        switch (tab) {
            case 0 -> herdTab(g, partialTick, mouseX, mouseY);
            case 1 -> bookTab(g, mouseX, mouseY);
            default -> cloudTab(g);
        }
        for (Button b : buttons) {
            if (b.label != null) {
                boolean over = b.at(mouseX, mouseY);
                g.fill(b.x, b.y, b.x + b.width, b.y + b.height, b.on ? 0xFF3D78B8 : 0xFF9DB2C9);
                g.fillGradient(b.x + 1, b.y + 1, b.x + b.width - 1, b.y + b.height - 1, !b.on ? 0xFFC9D6E4 : over ? 0xFF8CC4F6 : 0xFF6DAEE8, !b.on ? 0xFFB9C9DA : over ? 0xFF64A5E2 : 0xFF4E8FD0);
                centered(g, b.label, b.x + b.width / 2f, b.y + (b.height - 7) / 2f, b.width - 4, b.on ? 0xFFFFFFFF : 0xFF7088A2);
            }
        }
    }

    private void slot(GuiGraphics g, Slot slot) {
        int x = leftPos + slot.x;
        int y = topPos + slot.y;
        g.fill(x - 1, y - 1, x + 17, y + 17, slot.index == 0 ? GOLD : LINE);
        g.fill(x, y, x + 16, y + 16, 0xFFE3EDF8);
        if (slot.index == 0 && !slot.hasItem()) {
            ghost(g, new ItemStack(Items.WHEAT), x, y, 0xA0E3EDF8);
        }
    }

    private static void ghost(GuiGraphics g, ItemStack stack, int x, int y, int veil) {
        g.renderFakeItem(stack, x, y);
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.fill(x, y, x + 16, y + 16, veil);
        g.pose().popPose();
    }

    private void card(GuiGraphics g, int x, int y, int width, int height) {
        g.fill(x - 1, y - 1, x + width + 1, y + height + 1, LINE);
        g.fill(x, y, x + width, y + height, PAPER);
    }

    private void small(GuiGraphics g, Component line, float x, float y, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(0.75f, 0.75f, 1);
        g.drawString(font, line, 0, 0, color, false);
        g.pose().popPose();
    }

    /** Schrumpft zu langen Text, bis er passt. */
    private void fitted(GuiGraphics g, Component line, float x, float y, int width, int color) {
        float scale = Math.min(1, width / (float) Math.max(1, font.width(line)));
        g.pose().pushPose();
        g.pose().translate(x, y + (1 - scale) * 4, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, line, 0, 0, color, false);
        g.pose().popPose();
    }

    private void centered(GuiGraphics g, Component line, float x, float y, int width, int color) {
        float real = Math.min(width, font.width(line));
        fitted(g, line, x - real / 2, y, width, color);
    }

    private int paragraph(GuiGraphics g, Component line, int x, int y, int width, int color) {
        int height = 0;
        for (FormattedCharSequence part : font.split(line, (int) (width / 0.75f))) {
            g.pose().pushPose();
            g.pose().translate(x, y + height, 0);
            g.pose().scale(0.75f, 0.75f, 1);
            g.drawString(font, part, 0, 0, color, false);
            g.pose().popPose();
            height += 8;
        }
        return height;
    }

    private void bar(GuiGraphics g, int x, int y, int width, double part, int color) {
        g.fill(x - 1, y - 1, x + width + 1, y + 5, LINE);
        g.fill(x, y, x + width, y + 4, 0xFFE3EDF8);
        g.fill(x, y, x + (int) Math.round(width * Mth.clamp(part, 0, 1)), y + 4, color);
    }

    private static String number(double value) {
        return value >= 10_000 ? String.format(Locale.GERMANY, "%.1f k", value / 1000)
                : value >= 100 ? String.valueOf(Math.round(value)) : value >= 10 ? String.format(Locale.GERMANY, "%.1f", value) : String.format(Locale.GERMANY, "%.2f", value);
    }

    private static ItemStack icon(Product product) {
        List<? extends java.util.function.Supplier<? extends net.minecraft.world.level.ItemLike>> items = product.items();
        return new ItemStack(items.get((int) (System.currentTimeMillis() / 900 % items.size())).get());
    }

    // ---------------------------------------------------------------- Herde

    private void herdTab(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        window(g, partialTick);
        int x = leftPos + LEFT;
        int y = topPos + TOP + VIEW_HEIGHT + 5;
        int animals = anchor.animals();
        small(g, text("places", animals, anchor.places()), x, y, INK);
        bar(g, x + 1, y + 8, 134, animals / (double) anchor.places(), SKY);
        small(g, anchor.feed() > 0 ? text("feed", (int) anchor.feed(), number(anchor.hunger())) : text("feed.none"), x, y + 15, anchor.feed() > 0 ? INK : BAD);
        bar(g, x + 1, y + 23, 134, anchor.feed() / PastureMath.feedCapacity(anchor.tier()), GOLD);
        hints.add(new Hint(x, y + 14, 162, 16, List.of(text("hint.feed", PastureMath.feedCapacity(anchor.tier())))));

        List<Species> herd = herd();
        int lx = leftPos + RIGHT;
        int ly = topPos + TOP;
        card(g, lx, ly, RIGHT_WIDTH, ROWS * ROW);
        scroll = Mth.clamp(scroll, 0, Math.max(0, herd.size() - ROWS));
        if (chosen == null || anchor.count(chosen) == 0) {
            chosen = herd.isEmpty() ? null : herd.getFirst();
        }
        if (herd.isEmpty()) {
            paragraph(g, text("help.empty"), lx + 6, ly + 8, RIGHT_WIDTH - 12, MUTED);
        }
        for (int i = 0; i < Math.min(ROWS, herd.size()); i++) {
            Species species = herd.get(i + scroll);
            int ry = ly + i * ROW;
            boolean over = mouseX >= lx && mouseX < lx + RIGHT_WIDTH && mouseY >= ry && mouseY < ry + ROW;
            g.fill(lx, ry, lx + RIGHT_WIDTH, ry + ROW - 1, species == chosen ? 0xFFCFE4F9 : over ? 0xFFE6F1FC : PAPER);
            g.fill(lx, ry + ROW - 1, lx + RIGHT_WIDTH, ry + ROW, 0xFFDCE8F5);
            g.renderFakeItem(ModContent.animal(species), lx + 2, ry + 1);
            fitted(g, name(species), lx + 21, ry + 1, 78, INK);
            small(g, text(anchor.count(species) < anchor.wanted(species) ? "grows" : "count", anchor.count(species), anchor.wanted(species)), lx + 21, ry + 10, MUTED);
            boolean shift = hasShiftDown();
            buttons.add(new Button(lx + 104, ry + 3, 12, 12, Component.literal("−"), anchor.wanted(species) > 0,
                    () -> press(shift ? AnchorMenu.WANT_MINUS_10 : AnchorMenu.WANT_MINUS, species.ordinal())));
            centered(g, Component.literal(String.valueOf(anchor.wanted(species))), lx + 125, ry + 5, 16, INK);
            buttons.add(new Button(lx + 133, ry + 3, 12, 12, Component.literal("+"), true,
                    () -> press(shift ? AnchorMenu.WANT_PLUS_10 : AnchorMenu.WANT_PLUS, species.ordinal())));
            hints.add(new Hint(lx + 104, ry + 3, 41, 12, List.of(text("hint.wanted"), text("hint.wanted.shift").copy().withStyle(ChatFormatting.GRAY))));
        }
        for (int i = 0; i < Math.min(ROWS, herd.size()); i++) {
            Species species = herd.get(i + scroll);
            buttons.add(new Button(lx, ly + i * ROW, 103, ROW, null, true, () -> chosen = species));
        }
        if (herd.size() > ROWS) {
            int tall = ROWS * ROW;
            int from = ly + tall * scroll / herd.size();
            g.fill(lx + RIGHT_WIDTH - 2, from, lx + RIGHT_WIDTH, from + tall * ROWS / herd.size(), SKY);
        }
        if (chosen != null) {
            details(g, chosen, lx, ly + ROWS * ROW + 6);
        }
    }

    private void details(GuiGraphics g, Species species, int x, int y) {
        g.drawString(font, name(species), x, y, INK, false);
        int percent = (int) Math.round(anchor.mood(species) * PastureMath.speed(anchor.tier()) * 100);
        Component speed = text("tempo", percent);
        small(g, speed, x + RIGHT_WIDTH - font.width(speed) * 0.75f, y + 1, GOOD);
        List<Component> why = new ArrayList<>();
        why.add(text("hint.tempo"));
        why.add(text("hint.tempo.tier", number(PastureMath.speed(anchor.tier()))).copy().withStyle(ChatFormatting.GRAY));
        why.add(mark(anchor.feed() > 0, text("hint.tempo.feed")));
        why.add(mark(anchor.count(species) >= PastureMath.COMPANY, text("hint.tempo.company", PastureMath.COMPANY)));
        why.add(mark(anchor.has(species.favourite), text("hint.tempo.decor", ModContent.DECOR.get(species.favourite).get().getDescription())));
        why.add(mark(anchor.count(Species.GOLDEN_RAM) > 0, text("hint.tempo.ram")));
        hints.add(new Hint(x, y - 1, RIGHT_WIDTH, 10, why));
        y += 11;
        for (int p = 0; p < species.products.size(); p++) {
            Product product = species.products.get(p);
            // Etwas eingerückt, weil andere Mods gern einen Knopf rechts ans Inventar hängen.
            int px = x + 5 + p % 2 * 72;
            int py = y + p / 2 * 18;
            boolean off = anchor.isMuted(species, p);
            if (off) {
                ghost(g, icon(product), px, py, 0xB0EAF2FB);
            } else {
                g.renderFakeItem(icon(product), px, py);
            }
            small(g, off ? text("off") : product.isLiquid() ? text("liquid.minute", number(anchor.perMinute(species, p))) : text("minute", number(anchor.perMinute(species, p))),
                    px + 19, py + 5, off ? MUTED : INK);
            int index = p;
            buttons.add(new Button(px, py, 71, 17, null, true, () -> press(AnchorMenu.MUTE, species.ordinal() * 8 + index)));
            List<Component> lines = new ArrayList<>(List.of(AnimalItem.name(species, product)));
            if (product.isLiquid()) {
                var tank = product.liquid() == Product.Liquid.MILK ? anchor.milk() : anchor.lava();
                lines.add(text("hint.tank", tank.getFluidAmount() / 1000, tank.getCapacity() / 1000).copy().withStyle(ChatFormatting.AQUA));
                lines.add(text("hint.bucket").copy().withStyle(ChatFormatting.GRAY));
            }
            lines.add(text(off ? "hint.unmute" : "hint.mute").copy().withStyle(ChatFormatting.GRAY));
            hints.add(new Hint(px, py, 71, 17, lines));
        }
        int by = topPos + imageHeight - 21;
        buttons.add(new Button(x, by, RIGHT_WIDTH, 14, text("let_down"), true, () -> press(AnchorMenu.LET_DOWN, species.ordinal())));
        hints.add(new Hint(x, by, RIGHT_WIDTH, 14, List.of(text("hint.let_down"))));
    }

    private static Component mark(boolean yes, Component line) {
        return Component.literal(yes ? "✔ " : "✘ ").append(line).withStyle(yes ? ChatFormatting.GREEN : ChatFormatting.GRAY);
    }

    /** Blick auf die Wolke, dieselbe wie draußen. */
    private void window(GuiGraphics g, float partialTick) {
        int x = leftPos + LEFT;
        int y = topPos + TOP;
        float time = time(partialTick);
        g.fill(x - 1, y - 1, x + VIEW_WIDTH + 1, y + VIEW_HEIGHT + 1, 0xFF6F95C4);
        g.fillGradient(x, y, x + VIEW_WIDTH, y + VIEW_HEIGHT, 0xFF6FB4F0, 0xFFD8EEFF);
        g.enableScissor(x, y, x + VIEW_WIDTH, y + VIEW_HEIGHT);
        for (int i = 0; i < 4; i++) {
            int cx = x + (int) ((time * (0.05f + i * 0.02f) + i * 57) % (VIEW_WIDTH + 50)) - 40;
            int cy = y + 8 + i * 21;
            g.fill(cx, cy + 3, cx + 34, cy + 8, 0x70FFFFFF);
            g.fill(cx + 7, cy, cx + 24, cy + 8, 0x70FFFFFF);
        }
        g.flush();
        PastureView view = PastureView.of(anchor);
        if (minecraft != null && minecraft.level != null) {
            view.update(minecraft.level.getGameTime());
        }
        float scale = VIEW_WIDTH / (PastureMath.radius(anchor.tier()) * 2.15f + 1.6f);
        g.pose().pushPose();
        g.pose().translate(x + VIEW_WIDTH / 2f, y + VIEW_HEIGHT * 0.55f, 120);
        // Flach gedrückt, damit nichts über die Texte ragt.
        g.pose().scale(scale, -scale, scale * 0.6f);
        g.pose().mulPose(Axis.XP.rotationDegrees(28));
        g.pose().mulPose(Axis.YP.rotationDegrees(time * 0.25f % 360));
        Lighting.setupForEntityInInventory();
        view.draw(g.pose(), g.bufferSource(), LightTexture.FULL_BRIGHT, partialTick, time, true);
        g.flush();
        Lighting.setupFor3DItems();
        g.pose().popPose();
        g.disableScissor();
        Component warning = anchor.jammed() ? text("warn.jammed") : anchor.noChest() ? text("warn.no_chest") : null;
        if (warning != null) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 300);
            g.fill(x, y + VIEW_HEIGHT - 20, x + VIEW_WIDTH, y + VIEW_HEIGHT, 0xE0FFF2D6);
            paragraph(g, warning, x + 4, y + VIEW_HEIGHT - 18, VIEW_WIDTH - 8, BAD);
            g.pose().popPose();
        }
    }

    // ---------------------------------------------------------------- Tierbuch

    private void bookTab(GuiGraphics g, int mouseX, int mouseY) {
        for (Species species : Species.values()) {
            int x = leftPos + LEFT + species.ordinal() % COLUMNS * CELL;
            int y = topPos + TOP + species.ordinal() / COLUMNS * CELL;
            boolean known = anchor.knows(species);
            boolean over = mouseX >= x && mouseX < x + CELL - 2 && mouseY >= y && mouseY < y + CELL - 2;
            g.fill(x, y, x + CELL - 2, y + CELL - 2, species == page ? GOLD : over ? SKY : LINE);
            g.fill(x + 1, y + 1, x + CELL - 3, y + CELL - 3, known ? 0xFFE3F3E4 : 0xFFE3EDF8);
            g.pose().pushPose();
            g.pose().translate(x + 1.5f, y + 1.5f, 0);
            g.pose().scale(1.125f, 1.125f, 1.125f);
            g.renderFakeItem(ModContent.animal(species), 0, 0);
            g.pose().popPose();
            if (!known) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 260);
                g.fill(x + 1, y + 1, x + CELL - 3, y + CELL - 3, 0x98DDE8F5);
                g.pose().popPose();
            }
            buttons.add(new Button(x, y, CELL - 2, CELL - 2, null, true, () -> page = species));
            hints.add(new Hint(x, y, CELL - 2, CELL - 2, List.of(name(species))));
        }
        int x = leftPos + LEFT;
        int y = topPos + TOP + 4 * CELL + 6;
        Species project = anchor.project();
        if (project == null) {
            long found = Arrays.stream(Species.values()).filter(anchor::knows).count();
            small(g, text("book.found", found, Species.values().length), x, y, INK);
        } else {
            int left = (int) Math.ceil(PastureMath.projectSeconds(project.special(), anchor.has(Decor.BELL)) * (1 - anchor.projectProgress()));
            Component line = anchor.projectProgress() >= 1 ? text("project.waits", name(project)) : text("project", name(project), String.format("%d:%02d", left / 60, left % 60));
            fitted(g, line, x, y - 1, 140, INK);
            bar(g, x + 1, y + 10, 136, anchor.projectProgress(), 0xFFFF7FAE);
        }
        page(g, page);
    }

    private void page(GuiGraphics g, Species species) {
        int x = leftPos + RIGHT;
        int y = topPos + TOP;
        card(g, x, y, RIGHT_WIDTH, 189);
        x += 6;
        int width = RIGHT_WIDTH - 12;
        fitted(g, name(species), x, y + 5, width, INK);
        y += 16;
        y += paragraph(g, Component.translatable(species.key() + ".text"), x, y, width, MUTED) + 3;
        small(g, text("book.gives"), x, y, SKY);
        y += 8;
        int slot = 0;
        for (Product product : species.products) {
            int px = x + slot++ * 19;
            g.renderFakeItem(icon(product), px, y);
            hints.add(new Hint(px, y, 16, 16, List.of(AnimalItem.name(species, product),
                    text(product.isLiquid() ? "liquid.minute" : "minute", number(product.perMinute())).copy().withStyle(ChatFormatting.GRAY),
                    text("hint.per_animal").copy().withStyle(ChatFormatting.GRAY))));
        }
        ItemStack likes = ModContent.DECOR.get(species.favourite).toStack();
        g.renderFakeItem(likes, x + width - 16, y);
        Component love = Component.literal("♥");
        g.drawString(font, love, x + width - 26, y + 4, 0xFFFF5C93, false);
        hints.add(new Hint(x + width - 26, y, 26, 16, List.of(likes.getHoverName(), text("hint.likes").copy().withStyle(ChatFormatting.GRAY))));
        y += 20;
        small(g, text(species.special() ? "book.breed" : "book.lure"), x, y, SKY);
        y += 9;
        if (species.parent != null) {
            need(g, ModContent.animal(species.parent), text("need.parent", name(species.parent)), Math.min(2, anchor.count(species.parent)), 2, x, y, width);
            y += 17;
        }
        Decor needed = species.needs != null ? species.needs : species.swims() ? Decor.POND : null;
        if (needed != null) {
            ItemStack stand = ModContent.DECOR.get(needed).toStack();
            need(g, stand, stand.getHoverName(), anchor.has(needed) ? 1 : 0, 1, x, y, width);
            y += 17;
        }
        for (Species.Cost cost : species.costs()) {
            ItemStack[] kinds = cost.what().getItems();
            if (kinds.length > 0 && minecraft != null && minecraft.player != null) {
                ItemStack shown = kinds[(int) (System.currentTimeMillis() / 900 % kinds.length)];
                Component label = kinds.length > 1 ? Component.translatable("cost.wolkenweide." + species.id) : shown.getHoverName();
                need(g, shown, label, AnchorBlockEntity.carried(minecraft.player, cost.what()), cost.count(), x, y, width);
                y += 17;
            }
        }
        Component obstacle = minecraft == null || minecraft.player == null ? null : anchor.obstacle(minecraft.player, species);
        int by = topPos + TOP + 189 - 19;
        if (obstacle != null) {
            // Der Hinweis sitzt direkt über dem Knopf.
            int lines = font.split(obstacle, (int) (width / 0.75f)).size();
            paragraph(g, obstacle, x, by - 2 - lines * 8, width, BAD);
        }
        buttons.add(new Button(x, by, width, 15, text(species.special() ? "button.breed" : "button.lure"), obstacle == null, () -> press(AnchorMenu.START, species.ordinal())));
    }

    private void need(GuiGraphics g, ItemStack icon, Component label, int have, int wanted, int x, int y, int width) {
        g.renderFakeItem(icon, x, y);
        boolean enough = have >= wanted || minecraft != null && minecraft.player != null && minecraft.player.hasInfiniteMaterials() && !(icon.is(ModContent.ANIMAL_ITEM));
        Component count = Component.literal(Math.min(have, 999) + "/" + wanted);
        float wide = font.width(count) * 0.75f;
        small(g, count, x + width - wide, y + 5, enough ? GOOD : BAD);
        float scale = Math.min(0.75f, (width - 22 - wide) / font.width(label));
        g.pose().pushPose();
        g.pose().translate(x + 19, y + 5, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, label, 0, 0, INK, false);
        g.pose().popPose();
    }

    // ---------------------------------------------------------------- Wolke

    private void cloudTab(GuiGraphics g) {
        int x = leftPos + LEFT;
        int y = topPos + TOP;
        small(g, text("decor", anchor.decorCount(), PastureMath.decorPlaces(anchor.tier())), x, y, INK);
        y += 10;
        for (Decor what : Decor.values()) {
            int cx = x + what.ordinal() % 4 * 41;
            int cy = y + what.ordinal() / 4 * 44;
            boolean stands = anchor.has(what);
            Item item = ModContent.DECOR.get(what).get();
            boolean carried = minecraft != null && minecraft.player != null && (minecraft.player.hasInfiniteMaterials() || minecraft.player.getInventory().contains(new ItemStack(item)));
            boolean ready = !stands && carried && anchor.decorCount() < PastureMath.decorPlaces(anchor.tier());
            g.fill(cx, cy, cx + 38, cy + 41, stands ? 0xFF6DBB7A : ready ? GOLD : LINE);
            g.fill(cx + 1, cy + 1, cx + 37, cy + 40, stands ? 0xFFE3F3E4 : 0xFFEDF4FB);
            g.pose().pushPose();
            g.pose().translate(cx + 7, cy + 4, 0);
            g.pose().scale(1.5f, 1.5f, 1);
            g.renderFakeItem(new ItemStack(item), 0, 0);
            g.pose().popPose();
            if (!stands && !ready) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.fill(cx + 1, cy + 1, cx + 37, cy + 30, 0x90EDF4FB);
                g.pose().popPose();
            }
            Component state = text(stands ? "decor.stands" : ready ? "decor.place" : carried ? "decor.full" : "decor.missing");
            centered(g, state, cx + 19, cy + 31, 34, stands ? GOOD : ready ? GOLD : MUTED);
            buttons.add(new Button(cx, cy, 38, 41, null, true, () -> press(AnchorMenu.DECOR, what.ordinal())));
            hints.add(new Hint(cx, cy, 38, 41, List.of(item.getDescription(), Component.translatable(item.getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY),
                    text(stands ? "hint.decor.back" : "hint.decor.place").copy().withStyle(ChatFormatting.AQUA))));
        }

        x = leftPos + RIGHT;
        y = topPos + TOP;
        card(g, x, y, RIGHT_WIDTH, 96);
        int width = RIGHT_WIDTH - 12;
        int tier = anchor.tier();
        fitted(g, text("tier." + tier), x + 6, y + 5, width, INK);
        small(g, text("tier.info", anchor.places(), number(PastureMath.speed(tier)), PastureMath.decorPlaces(tier)), x + 6, y + 16, MUTED);
        if (tier < PastureMath.MAX_TIER) {
            Item heart = ModContent.HEARTS.get(tier - 1).get();
            boolean carried = minecraft != null && minecraft.player != null && (minecraft.player.hasInfiniteMaterials() || minecraft.player.getInventory().contains(new ItemStack(heart)));
            small(g, text("tier.next", text("tier." + (tier + 1))), x + 6, y + 30, SKY);
            small(g, text("tier.info", PastureMath.places(tier + 1), number(PastureMath.speed(tier + 1)), PastureMath.decorPlaces(tier + 1)), x + 6, y + 39, MUTED);
            need(g, new ItemStack(heart), heart.getDescription(), carried ? 1 : 0, 1, x + 6, y + 52, width);
            hints.add(new Hint(x + 6, y + 52, width, 16, List.of(heart.getDescription(), Component.translatable(heart.getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY))));
            buttons.add(new Button(x + 6, y + 75, width, 15, text("button.upgrade"), carried, () -> press(AnchorMenu.UPGRADE, 0)));
        } else {
            paragraph(g, text("tier.max"), x + 6, y + 34, width, GOOD);
        }

        y += 104;
        card(g, x, y, RIGHT_WIDTH, 85);
        small(g, text("position"), x + 6, y + 5, INK);
        small(g, text("position.now", anchor.height(), direction(anchor.shiftX(), "east", "west"), direction(anchor.shiftZ(), "south", "north")), x + 6, y + 15, MUTED);
        int px = x + 8;
        int py = y + 30;
        move(px, py + 4, 26, "up", 0);
        move(px, py + 26, 26, "down", 1);
        move(px + 72, py, 26, "north", 2);
        move(px + 72, py + 34, 26, "south", 3);
        move(px + 43, py + 17, 26, "west", 4);
        move(px + 101, py + 17, 26, "east", 5);
    }

    private static Component direction(int blocks, String plus, String minus) {
        return blocks == 0 ? Component.literal("0") : text("way", Math.abs(blocks), text("move." + (blocks > 0 ? plus : minus)));
    }

    private void move(int x, int y, int width, String way, int index) {
        buttons.add(new Button(x, y, width, 15, text("move." + way), true, () -> press(AnchorMenu.MOVE, index)));
        hints.add(new Hint(x, y, width, 15, List.of(text("hint.move." + way))));
    }

    // ---------------------------------------------------------------- Bedienung

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int mouse) {
        for (Button b : List.copyOf(buttons)) {
            if (b.at(mouseX, mouseY)) {
                if (b.on || b.label == null) {
                    if (minecraft != null) {
                        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
                    }
                    b.action.run();
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, mouse);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (tab == 0 && mouseX >= leftPos + RIGHT && mouseY < topPos + TOP + ROWS * ROW) {
            scroll -= (int) Math.signum(scrollY);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        fitted(g, text("tier." + anchor.tier()), 8, 5, 146, INK);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        if (!menu.getCarried().isEmpty() || hoveredSlot != null && hoveredSlot.hasItem()) {
            return;
        }
        Hint hint = hovered(mouseX, mouseY);
        if (hint != null) {
            List<FormattedCharSequence> lines = new ArrayList<>();
            hint.lines.forEach(line -> lines.addAll(font.split(line, 210)));
            g.renderTooltip(font, lines, mouseX, mouseY);
        }
    }

    @Nullable
    private Hint hovered(int mouseX, int mouseY) {
        for (Hint h : hints) {
            if (mouseX >= h.x && mouseY >= h.y && mouseX < h.x + h.width && mouseY < h.y + h.height) {
                return h;
            }
        }
        return null;
    }
}
