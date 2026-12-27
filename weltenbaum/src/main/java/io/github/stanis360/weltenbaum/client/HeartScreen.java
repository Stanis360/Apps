package io.github.stanis360.weltenbaum.client;

import io.github.stanis360.weltenbaum.ModContent;
import io.github.stanis360.weltenbaum.TreeConfig;
import io.github.stanis360.weltenbaum.block.HeartBlockEntity;
import io.github.stanis360.weltenbaum.block.TreeLeavesBlock;
import io.github.stanis360.weltenbaum.data.Power;
import io.github.stanis360.weltenbaum.item.ScionItem;
import io.github.stanis360.weltenbaum.item.UpgradeType;
import io.github.stanis360.weltenbaum.logic.Sort;
import io.github.stanis360.weltenbaum.logic.TreeMath;
import io.github.stanis360.weltenbaum.menu.HeartMenu;
import io.github.stanis360.weltenbaum.net.FruitDataPayload;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/** Links der Baum zum Anklicken, rechts die Werte. Zweite Seite ist das Sortenbuch. */
public final class HeartScreen extends AbstractContainerScreen<HeartMenu> {
    private static final int TREE_X = 9;
    private static final int TREE_Y = 20;
    private static final int TREE_W = 112;
    private static final int TREE_H = 108;
    private static final int INFO_X = 128;
    private static final int INFO_W = 111;
    private static final int POWER_Y = 98;
    private static final String[] SLOT_HINTS = {"feed", "feed", "feed", "water", "ring", "fertilizer", "sweetness", "roots"};

    private enum Page { TREE, BOOK }

    /** Mittelpunkt und Radius einer Krone im Bild, in Bildpunkten. */
    private record Blob(int x, int y, int radius) {}

    private final HeartBlockEntity heart;
    private Page page = Page.TREE;
    private int selected;
    private Sort bookSort = Sort.WILD;
    /** Helligkeit je Bildpunkt einer Krone, 0 heißt leer. */
    private final Map<Integer, float[]> crowns = new HashMap<>();

    public HeartScreen(HeartMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        heart = menu.heart;
        imageWidth = HeartMenu.WIDTH;
        imageHeight = HeartMenu.HEIGHT;
    }

    // ---------------------------------------------------------------- Eingaben

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (Page target : Page.values()) {
            if (inside(mouseX, mouseY, tabX(target), 4, tabWidth(target), 13)) {
                page = target;
                click();
                return true;
            }
        }
        if (page == Page.BOOK) {
            Sort sort = bookSortAt(mouseX, mouseY);
            if (sort != null) {
                bookSort = sort;
                click();
                return true;
            }
        } else if (clickTree(mouseX, mouseY, button)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean clickTree(double mouseX, double mouseY, int button) {
        int site = siteAt(mouseX, mouseY);
        if (site >= 0) {
            selected = site;
            if (menu.getCarried().getItem() instanceof ScionItem) {
                press(HeartMenu.graftButton(site, button == 0));
            }
            click();
            return true;
        }
        Power power = powerAt(mouseX, mouseY);
        if (power != null) {
            press(HeartMenu.powerButton(power));
            click();
            return true;
        }
        if (heart.cuts() > 0 && inside(mouseX, mouseY, 93, HeartMenu.MACHINE_Y, 70, 16)) {
            press(HeartMenu.HEAL);
            click();
            return true;
        }
        return false;
    }

    private void press(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    private void click() {
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.2f));
        }
    }

    private boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= leftPos + x && mouseX < leftPos + x + width && mouseY >= topPos + y && mouseY < topPos + y + height;
    }

    // ---------------------------------------------------------------- Aufbau

    private Component tabLabel(Page target) {
        return Component.translatable("gui.weltenbaum.tab." + target.name().toLowerCase(Locale.ROOT));
    }

    private int tabWidth(Page target) {
        return font.width(tabLabel(target)) + 10;
    }

    private int tabX(Page target) {
        int x = imageWidth - 8 - tabWidth(Page.BOOK);
        return target == Page.BOOK ? x : x - 3 - tabWidth(Page.TREE);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        Palette.window(g, leftPos, topPos, imageWidth, imageHeight, menu);
        g.pose().pushPose();
        g.pose().translate(leftPos, topPos, 0);
        for (Page target : Page.values()) {
            boolean active = page == target;
            int x = tabX(target);
            g.fill(x, 5, x + tabWidth(target), 17, active ? Palette.RIM : Palette.SLOT_EDGE);
            g.drawString(font, tabLabel(target), x + 5, 7, active ? 0xFF2A1A13 : Palette.TEXT, false);
        }
        if (selected >= heart.sites()) {
            selected = 0;
        }
        if (page == Page.TREE) {
            renderTree(g, siteAt(mouseX, mouseY));
            renderInfo(g);
        } else {
            renderBook(g);
        }
        renderStatus(g, mouseX, mouseY);
        g.pose().popPose();
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, Component.translatable("gui.weltenbaum.stage", title, heart.stage()), 12, 7, Palette.GOLD, false);
        for (int i = 0; i < HeartBlockEntity.SLOTS; i++) {
            Palette.ghost(g, menu.slots.get(i), ghostItem(i));
        }
    }

    private ItemStack ghostItem(int slot) {
        if (slot < HeartBlockEntity.FEED_SLOTS) {
            return new ItemStack(slot == 0 ? Items.BONE_MEAL : slot == 1 ? Items.WHEAT : Items.OAK_LEAVES);
        }
        if (slot == HeartBlockEntity.WATER_SLOT) {
            return new ItemStack(Items.WATER_BUCKET);
        }
        return switch (slot - HeartBlockEntity.FIRST_UPGRADE_SLOT) {
            case 0 -> ModContent.RINGS.get(Math.min(heart.stage(), ModContent.RINGS.size()) - 1).toStack();
            case 1 -> ModContent.FERTILIZER.toStack();
            case 2 -> ModContent.SWEETNESS.toStack();
            default -> ModContent.DEEP_ROOTS.toStack();
        };
    }

    private void renderStatus(GuiGraphics g, int mouseX, int mouseY) {
        if (heart.cuts() > 0 && page == Page.TREE) {
            boolean hover = inside(mouseX, mouseY, 93, HeartMenu.MACHINE_Y, 70, 16);
            g.fill(93, HeartMenu.MACHINE_Y, 163, HeartMenu.MACHINE_Y + 16, hover ? Palette.RIM : Palette.SLOT_EDGE);
            g.drawCenteredString(font, Component.translatable("gui.weltenbaum.heal"), 128, HeartMenu.MACHINE_Y + 4, Palette.TEXT);
        }
    }

    // ---------------------------------------------------------------- Baumbild

    private Blob blob(int site) {
        int sites = heart.sites();
        int stage = heart.stage();
        int radius = Math.max(8, 15 - stage);
        if (site == 0) {
            return new Blob(TREE_W / 2, 98 - trunkHeight(), radius + 3);
        }
        double t = sites <= 2 ? 0.5 : (site - 1) / (double) (sites - 2);
        int side = site % 2 == 1 ? -1 : 1;
        // Zwei Reihen je Seite, damit sich zwölf Kronen nicht verdecken.
        boolean outer = site % 4 == 1 || site % 4 == 2;
        double spread = (outer ? 42 : 24) * (1 - 0.25 * t) * (stage < 3 ? 0.75 : 1);
        double low = 98 - trunkHeight() * 0.38;
        double high = 98 - trunkHeight() + radius * 1.2;
        return new Blob(TREE_W / 2 + (int) (side * spread), (int) Mth.lerp(t, low, high), radius);
    }

    private int trunkHeight() {
        return 40 + heart.stage() * 7;
    }

    private int siteAt(double mouseX, double mouseY) {
        if (page != Page.TREE) {
            return -1;
        }
        int best = -1;
        double nearest = 99;
        for (int site = 0; site < heart.sites(); site++) {
            Blob b = blob(site);
            double distance = Math.hypot(mouseX - leftPos - TREE_X - b.x, (mouseY - topPos - TREE_Y - b.y) * 1.25);
            if (distance <= b.radius + 1 && distance < nearest) {
                nearest = distance;
                best = site;
            }
        }
        return best;
    }

    private void renderTree(GuiGraphics g, int hovered) {
        Palette.panel(g, TREE_X, TREE_Y, TREE_W, TREE_H);
        g.pose().pushPose();
        g.pose().translate(TREE_X, TREE_Y, 0);
        renderSky(g);
        int stage = heart.stage();
        int middle = TREE_W / 2;
        for (int site = 1; site < heart.sites(); site++) {
            Blob b = blob(site);
            for (int i = 0; i <= 20; i++) {
                float t = i / 20f;
                int x = (int) Mth.lerp(t, middle, b.x);
                int y = (int) (b.y + 13 - 11 * t * t);
                g.fill(x - 1, y, x + 1, y + 2 + stage / 4, 0xFF4A2D20);
            }
        }
        int top = 98 - trunkHeight();
        for (int y = top; y < 100; y++) {
            double flare = Math.exp(-(98 - y) / 7.0);
            int half = (int) Math.round(1 + stage * 0.7 + flare * stage * 1.4);
            g.fill(middle - half, y, middle + half, y + 1, 0xFF5B3827);
            g.fill(middle - half, y, middle - half + Math.max(1, half / 2), y + 1, 0xFF6E4531);
            if (stage >= 3 && y % 5 < 3) {
                int x = middle + (int) (Math.sin(y * 0.16) * half * 0.7);
                g.fill(x, y, x + 1, y + 1, 0xFFFFC75A);
            }
        }
        g.fill(middle - 2, 94, middle + 2, 98, 0xFFFFE08A);
        for (int site = 0; site < heart.sites(); site++) {
            renderCrown(g, site, hovered);
        }
        g.pose().popPose();
    }

    /** Himmel nach der Tageszeit, davor zwei Hügelketten. */
    private void renderSky(GuiGraphics g) {
        boolean night = heart.getLevel() != null && TreeLeavesBlock.isDusk(heart.getLevel());
        g.fillGradient(0, 0, TREE_W, 98, night ? 0xFF0B1028 : 0xFF3F7FA8, night ? 0xFF3B3A63 : 0xFFF0D5A0);
        if (night) {
            for (int i = 0; i < 34; i++) {
                int x = Math.floorMod(i * 7919, TREE_W);
                int y = Math.floorMod(i * 4327, 74);
                g.fill(x, y, x + 1, y + 1, i % 4 == 0 ? 0xFFFFF6D8 : 0xFF8088B8);
            }
        } else {
            cloud(g, 12, 13);
            cloud(g, 84, 25);
        }
        for (int x = 0; x < TREE_W; x++) {
            int far = 80 + (int) Math.round(5 * Math.sin(x * 0.07 + 1) + 2 * Math.sin(x * 0.19));
            int near = 90 + (int) Math.round(3 * Math.sin(x * 0.09 + 4) + Math.sin(x * 0.31));
            g.fill(x, far, x + 1, 98, night ? 0xFF262B4C : 0xFF8FB08A);
            g.fill(x, near, x + 1, 98, night ? 0xFF1C2A35 : 0xFF6B9A55);
            int blade = Math.floorMod(x * 31, 5) == 0 ? 1 : 0;
            g.fill(x, 97 - blade, x + 1, 101, night ? 0xFF2C5030 : 0xFF57913B);
            g.fill(x, 101, x + 1, TREE_H, 0xFF5A3D28);
            g.fill(x, 101, x + 1, 102 + Math.floorMod(x * 17, 3), night ? 0xFF22402A : 0xFF447330);
            if (Math.floorMod(x * 29, 7) == 0) {
                g.fill(x, 105, x + 1, 106, 0xFF75543A);
            }
        }
    }

    private static void cloud(GuiGraphics g, int x, int y) {
        g.fill(x, y + 2, x + 17, y + 4, 0x90FFFFFF);
        g.fill(x + 3, y, x + 11, y + 2, 0x90FFFFFF);
        g.fill(x + 6, y + 4, x + 22, y + 5, 0x60FFFFFF);
    }

    private void renderCrown(GuiGraphics g, int site, int hovered) {
        Blob b = blob(site);
        Sort sort = heart.sort(site);
        boolean neighbor = TreeMath.areNeighbors(selected, site, heart.sites()) && Sort.cross(heart.sort(selected), sort) != null;
        int rim = site == selected ? 0xFFFFFFFF : site == hovered ? 0xFFFFE9B0 : neighbor ? Palette.GOLD : 0xFF1B1410;
        paintCrown(g, b, site, sort.color, rim);
        int fruits = TreeMath.fruitsPerCrown(heart.stage());
        for (int i = 0; i < fruits; i++) {
            int x = b.x - b.radius + 2 + (int) ((i + 0.5) * (b.radius * 2 - 3) / fruits);
            int y = b.y + (int) (b.radius * 0.62) + (i % 2 == 0 ? 1 : 3);
            boolean ripe = i < heart.ripeFruits(site);
            g.fill(x - 1, y - 1, x + 2, y + 2, 0xFF1B1410);
            g.fill(x, y, x + 1, y + 1, ripe ? 0xFFFFF3B8 : Palette.shade(sort.color, 0.6f));
            if (ripe) {
                g.fill(x - 1, y, x + 2, y + 1, 0xFFFFD76A);
                g.fill(x, y - 1, x + 1, y + 2, 0xFFFFD76A);
                g.fill(x, y, x + 1, y + 1, 0xFFFFFFFF);
            }
        }
    }

    private void paintCrown(GuiGraphics g, Blob b, int site, int color, int rim) {
        int half = b.radius + 3;
        int size = half * 2 + 1;
        float[] light = crowns.computeIfAbsent(site << 8 | b.radius, key -> crownLight(b.radius, site));
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float value = light[y * size + x];
                if (value > 0) {
                    g.fill(b.x + x - half, b.y + y - half, b.x + x - half + 1, b.y + y - half + 1, Palette.shade(color, value));
                } else if (x > 0 && light[y * size + x - 1] > 0 || x < size - 1 && light[y * size + x + 1] > 0
                        || y > 0 && light[(y - 1) * size + x] > 0 || y < size - 1 && light[(y + 1) * size + x] > 0) {
                    g.fill(b.x + x - half, b.y + y - half, b.x + x - half + 1, b.y + y - half + 1, rim);
                }
            }
        }
    }

    /** Die Krone besteht aus runden Laubballen, von hinten oben nach vorn unten übereinander gemalt. */
    private static float[] crownLight(int radius, int site) {
        int half = radius + 3;
        int size = half * 2 + 1;
        float[] light = new float[size * size];
        double[][] balls = {{0, -0.42, 0.52}, {-0.48, -0.2, 0.46}, {0.46, -0.16, 0.48}, {0, 0.05, 0.6},
                {-0.6, 0.2, 0.38}, {0.6, 0.24, 0.38}, {-0.22, 0.32, 0.42}, {0.28, 0.34, 0.4}};
        for (int i = 0; i < balls.length; i++) {
            double cx = (balls[i][0] + 0.09 * Math.sin(site * 2.3 + i * 1.9)) * radius;
            double cy = (balls[i][1] + 0.06 * Math.sin(site * 1.7 + i * 2.7)) * radius;
            double r = balls[i][2] * radius;
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    double dx = (x - half - cx) / r;
                    double dy = (y - half - cy) / r;
                    if (dx * dx + dy * dy > 1) {
                        continue;
                    }
                    double lit = -0.45 * dx - 0.8 * dy + 0.16 * (Math.floorMod(x * 73 ^ y * 151 ^ site * 37, 5) - 2);
                    double base = 0.94 - 0.16 * (y - half) / radius;
                    light[y * size + x] = (float) (base * (lit > 0.55 ? 1.28 : lit > 0.05 ? 1.06 : lit > -0.45 ? 0.86 : 0.64));
                }
            }
        }
        return light;
    }

    // ---------------------------------------------------------------- Werte rechts

    private void renderInfo(GuiGraphics g) {
        bar(g, 20, "water", heart.water(), heart.waterCapacity(), 0xFF5AA9E6);
        bar(g, 37, "nutrients", heart.nutrients(), heart.nutrientCapacity(), 0xFFA9743F);
        HeartBlockEntity.Status status = heart.status();
        boolean fine = status == HeartBlockEntity.Status.COMPLETE || status == HeartBlockEntity.Status.GROWING || status == HeartBlockEntity.Status.RESHAPING;
        Component text = Component.translatable("gui.weltenbaum.status." + status.name().toLowerCase(Locale.ROOT), heart.growth() / 10);
        g.drawString(font, text, INFO_X, 54, fine ? Palette.GOOD : Palette.WARN, false);

        Sort sort = heart.sort(selected);
        g.fill(INFO_X, 66, INFO_X + INFO_W, 67, Palette.SLOT_EDGE);
        Component name = selected == 0 ? Component.translatable("gui.weltenbaum.top", ScionItem.sortName(sort))
                : Component.translatable("gui.weltenbaum.branch", selected, ScionItem.sortName(sort));
        g.drawString(font, name, INFO_X, 70, Palette.TEXT, false);
        g.drawString(font, qualityText(), INFO_X, 81, Palette.MUTED, false);
        if (showsPowers()) {
            renderPowers(g);
            return;
        }
        int seconds = (int) Math.round(1 / (TreeMath.ripenPerTick(sort, heart.upgrades(UpgradeType.FERTILIZER), true) * TreeConfig.RIPEN_SPEED.get()) / 20);
        double yield = TreeMath.fruitsPerHarvest(heart.quality(selected), heart.upgrades(UpgradeType.SWEETNESS)) * TreeConfig.FRUIT_YIELD.get();
        g.drawString(font, Component.translatable("gui.weltenbaum.speed", decimal(yield), seconds), INFO_X, 92, Palette.MUTED, false);
        List<Sort> crossings = heart.crossings(selected);
        if (crossings.isEmpty()) {
            int y = 104;
            for (FormattedCharSequence line : font.split(Component.translatable("gui.weltenbaum.no_crossing"), INFO_W)) {
                g.drawString(font, line, INFO_X, y, Palette.MUTED, false);
                y += 9;
            }
            return;
        }
        g.drawString(font, Component.translatable("gui.weltenbaum.crossing"), INFO_X, 104, Palette.GOLD, false);
        for (int i = 0; i < Math.min(5, crossings.size()); i++) {
            g.renderItem(ScionItem.of(crossings.get(i), 1), INFO_X + i * 20, 113);
        }
    }

    private Component qualityText() {
        int quality = heart.quality(selected);
        return quality >= TreeMath.MAX_QUALITY ? Component.translatable("gui.weltenbaum.quality.max", quality)
                : Component.translatable("gui.weltenbaum.quality", quality, heart.invested(selected), TreeMath.scionsForNextQuality(quality));
    }

    private boolean showsPowers() {
        return selected == 0 && heart.stage() >= TreeMath.CROWN_FRUIT_STAGE;
    }

    private void renderPowers(GuiGraphics g) {
        for (Power power : Power.values()) {
            int x = INFO_X + power.ordinal() % 4 * 20;
            int y = POWER_Y - 4 + power.ordinal() / 4 * 18;
            g.fill(x - 1, y - 1, x + 17, y + 17, heart.power() == power ? Palette.GOLD : Palette.SLOT_EDGE);
            g.fill(x, y, x + 16, y + 16, Palette.SLOT);
            g.renderItem(ModContent.CROWN_FRUITS.get(power).toStack(), x, y);
        }
        int height = (int) Math.round(34 * heart.crownRipeness());
        g.fill(INFO_X + 86, POWER_Y - 5, INFO_X + 94, POWER_Y + 31, Palette.SLOT_EDGE);
        g.fill(INFO_X + 87, POWER_Y - 4, INFO_X + 93, POWER_Y + 30, Palette.SLOT);
        g.fill(INFO_X + 87, POWER_Y + 30 - height, INFO_X + 93, POWER_Y + 30, Palette.GOLD);
    }

    @Nullable
    private Power powerAt(double mouseX, double mouseY) {
        if (page == Page.TREE && showsPowers()) {
            for (Power power : Power.values()) {
                if (inside(mouseX, mouseY, INFO_X + power.ordinal() % 4 * 20, POWER_Y - 4 + power.ordinal() / 4 * 18, 16, 16)) {
                    return power;
                }
            }
        }
        return null;
    }

    private void bar(GuiGraphics g, int y, String key, int value, int max, int color) {
        g.drawString(font, Component.translatable("gui.weltenbaum." + key), INFO_X, y, Palette.TEXT, false);
        Component amount = Component.literal(number(value) + " / " + number(max));
        g.drawString(font, amount, INFO_X + INFO_W - font.width(amount), y, Palette.MUTED, false);
        g.fill(INFO_X, y + 10, INFO_X + INFO_W, y + 14, Palette.SLOT);
        g.fill(INFO_X, y + 10, INFO_X + (int) (INFO_W * Mth.clamp(value / (double) max, 0, 1)), y + 14, color);
    }

    // ---------------------------------------------------------------- Sortenbuch

    private void renderBook(GuiGraphics g) {
        Palette.panel(g, TREE_X, TREE_Y, TREE_W, TREE_H);
        for (Sort sort : Sort.values()) {
            int x = bookX(sort);
            int y = bookY(sort);
            boolean reachable = sort.minStage <= heart.stage();
            g.fill(x - 2, y - 2, x + 18, y + 18, sort == bookSort ? Palette.GOLD : Palette.shade(sort.color, reachable ? 0.55f : 0.25f));
            g.fill(x - 1, y - 1, x + 17, y + 17, Palette.SLOT);
            g.renderItem(ModContent.FRUIT_ITEMS.get(sort).toStack(), x, y);
        }
        int y = 20;
        g.drawString(font, ScionItem.sortName(bookSort), INFO_X, y, Palette.TEXT, false);
        y += 11;
        boolean reachable = bookSort.minStage <= heart.stage();
        g.drawString(font, Component.translatable("gui.weltenbaum.book.stage", bookSort.minStage), INFO_X, y, reachable ? Palette.GOOD : Palette.WARN, false);
        y += 12;
        Sort a = bookSort.parentA;
        Sort b = bookSort.parentB;
        if (a != null && b != null) {
            g.renderItem(ScionItem.of(a, 1), INFO_X, y);
            g.drawString(font, "+", INFO_X + 19, y + 4, Palette.TEXT, false);
            g.renderItem(ScionItem.of(b, 1), INFO_X + 27, y);
            y += 18;
            y = wrapped(g, Component.translatable("gui.weltenbaum.book.cross", Component.translatable("sort.weltenbaum." + a.id()),
                    Component.translatable("sort.weltenbaum." + b.id())), y);
        } else {
            y = wrapped(g, Component.translatable(bookSort == Sort.WILD ? "gui.weltenbaum.book.wild" : "gui.weltenbaum.book.basic"), y);
        }
        List<FruitDataPayload.Content> contents = FruitDataPayload.contents(bookSort);
        g.drawString(font, Component.translatable("gui.weltenbaum.book.contents"), INFO_X, contentY(0) - 9, Palette.GOLD, false);
        for (int i = 0; i < Math.min(contents.size(), 18); i++) {
            g.renderItem(new ItemStack(contents.get(i).item()), contentX(i), contentY(i));
        }
    }

    private int wrapped(GuiGraphics g, FormattedText text, int y) {
        for (FormattedCharSequence line : font.split(text, INFO_W)) {
            g.drawString(font, line, INFO_X, y, Palette.MUTED, false);
            y += 9;
        }
        return y;
    }

    private static int contentX(int i) {
        return INFO_X + i % 6 * 18;
    }

    /** Volle Früchte wie die Wildfrucht brauchen eine dritte Zeile, die beginnt weiter oben. */
    private int contentY(int i) {
        return (FruitDataPayload.contents(bookSort).size() > 12 ? 83 : 99) + i / 6 * 16;
    }

    private static int bookX(Sort sort) {
        return TREE_X + 6 + sort.ordinal() % 5 * 21;
    }

    private static int bookY(Sort sort) {
        return TREE_Y + 7 + sort.ordinal() / 5 * 26;
    }

    @Nullable
    private Sort bookSortAt(double mouseX, double mouseY) {
        for (Sort sort : Sort.values()) {
            if (inside(mouseX, mouseY, bookX(sort) - 2, bookY(sort) - 2, 20, 20)) {
                return sort;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- Hinweise

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        List<Component> lines = hints(mouseX, mouseY);
        if (!lines.isEmpty()) {
            List<FormattedCharSequence> split = new ArrayList<>();
            lines.forEach(line -> split.addAll(font.split(line, 190)));
            g.renderTooltip(font, split, mouseX, mouseY);
        }
    }

    private List<Component> hints(int mouseX, int mouseY) {
        if (hoveredSlot != null) {
            return !hoveredSlot.hasItem() && hoveredSlot.index < SLOT_HINTS.length && menu.getCarried().isEmpty()
                    ? List.of(Component.translatable("gui.weltenbaum.slot." + SLOT_HINTS[hoveredSlot.index])) : List.of();
        }
        if (page == Page.BOOK) {
            return bookHints(mouseX, mouseY);
        }
        int site = siteAt(mouseX, mouseY);
        if (site >= 0) {
            Component hint = menu.getCarried().getItem() instanceof ScionItem scion
                    ? Component.translatable(scion.sort == heart.sort(site) ? "gui.weltenbaum.hint.improve" : "gui.weltenbaum.hint.graft")
                    : Component.translatable("gui.weltenbaum.hint.crown");
            return List.of(ScionItem.sortName(heart.sort(site)),
                    Component.translatable("gui.weltenbaum.fruits", heart.ripeFruits(site), TreeMath.fruitsPerCrown(heart.stage())),
                    hint.copy().withStyle(Style.EMPTY.withColor(Palette.MUTED & 0xFFFFFF)));
        }
        Power power = powerAt(mouseX, mouseY);
        if (power != null) {
            return List.of(ModContent.CROWN_FRUITS.get(power).toStack().getHoverName(),
                    Component.translatable("power.weltenbaum." + power.id() + ".effect"),
                    Component.translatable("gui.weltenbaum.hint.power", (int) (heart.crownRipeness() * 100)).withColor(Palette.MUTED & 0xFFFFFF));
        }
        List<Sort> crossings = page == Page.TREE && !showsPowers() ? heart.crossings(selected) : List.of();
        for (int i = 0; i < Math.min(5, crossings.size()); i++) {
            if (inside(mouseX, mouseY, INFO_X + i * 20, 113, 16, 16)) {
                return List.of(ScionItem.sortName(crossings.get(i)), Component.translatable("gui.weltenbaum.hint.crossing"));
            }
        }
        return List.of();
    }

    private List<Component> bookHints(int mouseX, int mouseY) {
        Sort sort = bookSortAt(mouseX, mouseY);
        if (sort != null) {
            return List.of(ScionItem.sortName(sort));
        }
        List<FruitDataPayload.Content> contents = FruitDataPayload.contents(bookSort);
        for (int i = 0; i < Math.min(contents.size(), 18); i++) {
            if (inside(mouseX, mouseY, contentX(i), contentY(i), 16, 16)) {
                return List.of(new ItemStack(contents.get(i).item()).getHoverName(),
                        Component.translatable("gui.weltenbaum.book.average", decimal(contents.get(i).average())).withColor(Palette.MUTED & 0xFFFFFF));
            }
        }
        return List.of();
    }

    private static String decimal(double value) {
        return String.format(Locale.GERMANY, value < 0.1 ? "%.3f" : value < 10 ? "%.1f" : "%.0f", value);
    }

    private static String number(int value) {
        if (value >= 1_000_000) {
            return String.format(Locale.GERMANY, "%.1fM", value / 1_000_000.0);
        }
        return value >= 10_000 ? value / 1000 + "k" : Integer.toString(value);
    }
}
