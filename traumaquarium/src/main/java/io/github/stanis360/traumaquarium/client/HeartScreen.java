package io.github.stanis360.traumaquarium.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.traumaquarium.ModContent;
import io.github.stanis360.traumaquarium.block.HeartBlockEntity;
import io.github.stanis360.traumaquarium.block.TankBuilder;
import io.github.stanis360.traumaquarium.item.FishItem;
import io.github.stanis360.traumaquarium.logic.Coral;
import io.github.stanis360.traumaquarium.logic.ReefMath;
import io.github.stanis360.traumaquarium.logic.Species;
import io.github.stanis360.traumaquarium.menu.HeartMenu;
import java.util.ArrayList;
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
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class HeartScreen extends AbstractContainerScreen<HeartMenu> {
    private static final int SLOT = 0xFF071626;
    private static final int EDGE = 0xFF2E6A8C;
    private static final int PANEL = 0xFF0D2438;
    private static final int TEXT = 0xFFEAF7FF;
    private static final int MUTED = 0xFF8FB2C6;
    private static final int AQUA = 0xFF6FE3F2;
    private static final int PINK = 0xFFFF9CCB;
    private static final int GOLD = 0xFFFFD36E;
    private static final int BAD = 0xFFFF8B7A;

    private static final int VIEW_X = 10;
    private static final int VIEW_Y = 21;
    private static final int VIEW_WIDTH = 162;
    private static final int VIEW_HEIGHT = 68;
    private static final int RIGHT_X = 181;
    private static final int RIGHT_WIDTH = 140;
    private static final int LIST_Y = 47;
    private static final int ROW = 11;
    private static final int ROWS = 9;
    private static final int BOOK_CELL = 27;
    private static final int BOOK_COLUMNS = 6;
    private static final String[] TABS = {"reef", "breeding", "book"};
    private static final int TAB_WIDTH = 46;

    private final HeartBlockEntity heart;
    private final List<Button> buttons = new ArrayList<>();
    private int scroll;
    private int size;
    private Species chosen;
    private TankBuilder.Plan plan;
    private long planned;

    /** Ein Knopf, der nur aus Rechteck, Text und Wirkung besteht. {@code hint} ist der Schlüssel der Erklärung. */
    private record Button(int x, int y, int width, Component label, boolean on, String hint, Runnable action) {}

    public HeartScreen(HeartMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        heart = menu.heart;
        imageWidth = HeartMenu.WIDTH;
        imageHeight = HeartMenu.HEIGHT;
        size = heart.tier();
        chosen = Species.AEHRLING;
        for (Species species : Species.values()) {
            // Das Buch schlägt dort auf, wo es weitergeht.
            if (!heart.discovered(species)) {
                chosen = species;
                break;
            }
        }
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("gui.traumaquarium." + key, args);
    }

    private static Component name(Species species) {
        return ModContent.FISH.get(species).get().getDescription();
    }

    private void press(int button) {
        if (minecraft != null && minecraft.gameMode != null && minecraft.player != null && menu.clickMenuButton(minecraft.player, button)) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
        }
    }

    private void clickSound() {
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
        }
    }

    private float time(float partialTick) {
        return minecraft == null || minecraft.level == null ? 0 : minecraft.level.getGameTime() % 1_000_000 + partialTick;
    }

    // ---------------------------------------------------------------- Rahmen

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int right = leftPos + imageWidth;
        int bottom = topPos + imageHeight;
        g.fill(leftPos - 3, topPos - 2, right + 3, bottom + 2, 0xFF04101C);
        g.fill(leftPos - 2, topPos - 3, right + 2, bottom + 3, 0xFF04101C);
        g.fillGradient(leftPos - 2, topPos - 2, right + 2, bottom + 2, 0xFF5FC9DC, 0xFF23557A);
        g.fillGradient(leftPos, topPos, right, bottom, 0xFF17405C, 0xFF0A1D30);
        g.fillGradient(leftPos, topPos, right, topPos + 16, 0xFF22607F, 0xFF184661);
        g.fill(leftPos, topPos + 16, right, topPos + 17, AQUA);
        buttons.clear();
        tabs(g, mouseX, mouseY);
        for (Slot slot : menu.slots) {
            if (slot.isActive()) {
                slot(g, slot);
            }
        }
        switch (menu.tab()) {
            case HeartMenu.TAB_REEF -> reef(g, partialTick, mouseX, mouseY);
            case HeartMenu.TAB_BREEDING -> breeding(g, partialTick);
            default -> book(g, partialTick, mouseX, mouseY);
        }
        for (Button button : buttons) {
            button(g, button, mouseX, mouseY);
        }
    }

    private int tabX(int tab) {
        return leftPos + imageWidth - 8 - (TABS.length - tab) * (TAB_WIDTH + 2);
    }

    private void tabs(GuiGraphics g, int mouseX, int mouseY) {
        for (int i = 0; i < TABS.length; i++) {
            boolean on = menu.tab() == i;
            boolean hover = inside(mouseX, mouseY, tabX(i), topPos + 2, TAB_WIDTH, 14);
            g.fill(tabX(i), topPos + 2, tabX(i) + TAB_WIDTH, topPos + 16, on ? AQUA : hover ? 0xFF4A90AE : 0xFF2A6483);
            g.fill(tabX(i) + 1, topPos + 3, tabX(i) + TAB_WIDTH - 1, topPos + 16, on ? 0xFF17405C : 0xFF133A54);
            g.drawCenteredString(font, text("tab." + TABS[i]), tabX(i) + TAB_WIDTH / 2, topPos + 5, on ? TEXT : MUTED);
        }
    }

    private void inset(GuiGraphics g, int x, int y, int width, int height) {
        g.fill(x - 1, y - 1, x + width + 1, y + height + 1, EDGE);
        g.fill(x, y, x + width, y + height, PANEL);
    }

    private void button(GuiGraphics g, Button b, int mouseX, int mouseY) {
        boolean hover = inside(mouseX, mouseY, b.x, b.y, b.width, 15);
        g.fill(b.x, b.y, b.x + b.width, b.y + 15, hover ? 0xFFFFFFFF : b.on ? AQUA : EDGE);
        g.fillGradient(b.x + 1, b.y + 1, b.x + b.width - 1, b.y + 14, b.on ? 0xFF2B7F96 : 0xFF1F4E6B, b.on ? 0xFF1B5A70 : 0xFF153850);
        g.drawCenteredString(font, b.label, b.x + b.width / 2, b.y + 4, TEXT);
    }

    private void slot(GuiGraphics g, Slot slot) {
        int x = leftPos + slot.x;
        int y = topPos + slot.y;
        int index = slot.index;
        int edge = EDGE;
        if (index >= HeartBlockEntity.CORAL && index < HeartBlockEntity.NEST) {
            edge = 0xFF000000 | Coral.values()[index - HeartBlockEntity.CORAL].rgb;
        } else if (index < HeartBlockEntity.CORAL && slot.hasItem()) {
            edge = heart.swims(index) ? AQUA : BAD;
        } else if (index == HeartBlockEntity.PEARL || index == HeartBlockEntity.RELEASE) {
            edge = PINK;
        }
        g.fill(x - 1, y - 1, x + 17, y + 17, edge);
        g.fill(x, y, x + 16, y + 16, SLOT);
        if (slot.hasItem()) {
            return;
        }
        ItemStack ghost = index >= HeartBlockEntity.CORAL && index < HeartBlockEntity.NEST ? ModContent.CORALS.get(Coral.values()[index - HeartBlockEntity.CORAL]).toStack()
                : index == HeartBlockEntity.FOOD ? ModContent.FOOD.toStack()
                : index == HeartBlockEntity.PEARL ? ModContent.PEARL.toStack()
                : index == HeartBlockEntity.NEST || index == HeartBlockEntity.NEST + 1 || index == HeartBlockEntity.RELEASE ? ModContent.JAR.toStack() : ItemStack.EMPTY;
        if (!ghost.isEmpty()) {
            g.renderFakeItem(ghost, x, y);
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.fill(x, y, x + 16, y + 16, 0xB8071626);
            g.pose().popPose();
        }
    }

    private void small(GuiGraphics g, Component line, float x, float y, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(0.75f, 0.75f, 1);
        g.drawString(font, line, 0, 0, color, false);
        g.pose().popPose();
    }

    /** Kleiner Text mit Umbruch. Gibt die Höhe zurück. */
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

    /** Zeichnet eine Figur, {@code pixels} ist die Breite eines Blocks. */
    private void figure(GuiGraphics g, String mesh, float x, float y, float depth, float pixels, float turn, float tilt, float time, boolean dim) {
        g.pose().pushPose();
        g.pose().translate(x, y, depth);
        g.pose().scale(pixels, -pixels, pixels);
        g.pose().mulPose(Axis.XP.rotationDegrees(tilt));
        g.pose().mulPose(Axis.YP.rotationDegrees(turn));
        VertexConsumer out = g.bufferSource().getBuffer(VoxelMesh.TYPE);
        VoxelMesh.of(mesh).draw(g.pose(), out, LightTexture.FULL_BRIGHT, time, dim);
        g.pose().popPose();
    }

    // ---------------------------------------------------------------- Riff

    private void reef(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        window(g, partialTick);
        int x = leftPos + RIGHT_X;
        int y = topPos + VIEW_Y;
        int places = heart.places();
        g.drawString(font, text("places", heart.usedPlaces(), places), x, y, TEXT, false);
        Component water = text("water", heart.water());
        small(g, water, x + RIGHT_WIDTH - font.width(water) * 0.75f, y + 1, MUTED);
        g.fill(x - 1, y + 10, x + RIGHT_WIDTH + 1, y + 16, EDGE);
        g.fill(x, y + 11, x + RIGHT_WIDTH, y + 15, SLOT);
        int max = ReefMath.maxPlaces(heart.tier());
        g.fill(x, y + 11, x + RIGHT_WIDTH * places / max, y + 15, 0xFF1D5C78);
        g.fill(x, y + 11, x + RIGHT_WIDTH * Math.min(max, heart.usedPlaces()) / max, y + 15, heart.usedPlaces() >= places ? GOLD : AQUA);

        inset(g, x, topPos + LIST_Y - 5, RIGHT_WIDTH, ROWS * ROW + 7);
        List<Integer> living = living();
        scroll = Mth.clamp(scroll, 0, Math.max(0, living.size() - ROWS));
        if (living.isEmpty()) {
            paragraph(g, text(places == 0 ? "help.tank" : "help.fish"), x + 5, topPos + LIST_Y + 2, RIGHT_WIDTH - 10, MUTED);
        }
        for (int i = 0; i < Math.min(ROWS, living.size()); i++) {
            int slot = living.get(i + scroll);
            Species species = heart.species(slot);
            int rowY = topPos + LIST_Y - 2 + i * ROW;
            boolean hover = inside(mouseX, mouseY, x, rowY, RIGHT_WIDTH, ROW);
            if (hover) {
                g.fill(x, rowY, x + RIGHT_WIDTH, rowY + ROW, 0xFF1A4058);
            }
            boolean works = heart.effect(species) > 0;
            g.fill(x + 3, rowY + 3, x + 8, rowY + 8, works ? 0xFF000000 | species.coral.rgb : 0xFF35556A);
            Component line = !heart.swims(slot) ? text("no_place", name(species)) : heart.isMuted(species) ? text("muted", name(species))
                    : heart.asleep() ? text("sleeping", name(species)) : FishItem.describeShort(species, heart.effect(species));
            small(g, line, x + 11, rowY + 3, !heart.swims(slot) ? BAD : works ? TEXT : MUTED);
        }
        if (living.size() > ROWS) {
            int height = ROWS * ROW;
            int top = topPos + LIST_Y - 2 + height * scroll / living.size();
            g.fill(x + RIGHT_WIDTH - 2, top, x + RIGHT_WIDTH, top + height * ROWS / living.size(), AQUA);
        }

        int bx = x - 1;
        int by = topPos + HeartMenu.INVENTORY_Y - 1;
        refreshPlan();
        g.fill(bx + 17, by, bx + RIGHT_WIDTH - 15, by + 15, PANEL);
        g.drawCenteredString(font, text("size", ReefMath.tankSize(size), ReefMath.tankHeight(size)), bx + RIGHT_WIDTH / 2 + 1, by + 4, TEXT);
        buttons.add(new Button(bx, by, 16, Component.literal("−"), false, "size", () -> resize(-1)));
        buttons.add(new Button(bx + RIGHT_WIDTH - 14, by, 16, Component.literal("+"), false, "size", () -> resize(1)));
        buttons.add(new Button(bx, by + 18, RIGHT_WIDTH + 2, plan == null || plan.needed() == 0 ? text("button.built") : text("button.build", plan.needed()),
                true, "build", () -> press(HeartMenu.BUTTON_BUILD + size)));
        buttons.add(new Button(bx, by + 36, RIGHT_WIDTH + 2, text("button.fill"), false, "fill", () -> press(HeartMenu.BUTTON_FILL)));
        int wanted = ReefMath.tankSize(size) - 2;
        int gain = ReefMath.places(heart.tier(), wanted * wanted * (ReefMath.tankHeight(size) - 1));
        paragraph(g, text("size.gain", gain, max), bx + 1, by + 56, RIGHT_WIDTH, MUTED);
    }

    private void resize(int step) {
        size = Mth.clamp(size + step, 1, ReefMath.MAX_TIER);
        plan = null;
    }

    private void refreshPlan() {
        long now = minecraft == null || minecraft.level == null ? 0 : minecraft.level.getGameTime();
        if (heart.getLevel() != null && (plan == null || now - planned >= 20 || now < planned)) {
            planned = now;
            plan = TankBuilder.plan(heart.getLevel(), heart.getBlockPos(), size);
        }
    }

    private List<Integer> living() {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < HeartBlockEntity.FISH_SLOTS; i++) {
            if (heart.species(i) != null) {
                out.add(i);
            }
        }
        return out;
    }

    /** Blick ins Becken: dieselben Tiere wie draußen, nur vor einer gemalten Kulisse. */
    private void window(GuiGraphics g, float partialTick) {
        int x = leftPos + VIEW_X;
        int y = topPos + VIEW_Y;
        float time = time(partialTick);
        g.fill(x - 1, y - 1, x + VIEW_WIDTH + 1, y + VIEW_HEIGHT + 1, 0xFF8FE9F5);
        g.fillGradient(x, y, x + VIEW_WIDTH, y + VIEW_HEIGHT, 0xFF3FB4D6, 0xFF0B3A66);
        g.enableScissor(x, y, x + VIEW_WIDTH, y + VIEW_HEIGHT);
        for (int i = 0; i < 5; i++) {
            // Schräge Lichtstrahlen, Zeile für Zeile versetzt.
            float start = i * 38 - 14 + 8 * Mth.sin(time * 0.012f + i * 2);
            for (int row = 0; row < VIEW_HEIGHT - 8; row += 2) {
                int alpha = (int) ((34 - row * 0.45f) * (0.7f + 0.3f * Mth.sin(time * 0.03f + i)));
                if (alpha > 3) {
                    int from = x + (int) (start + row * 0.35f);
                    g.fill(from, y + row, from + 9 + row / 5, y + row + 2, alpha << 24 | 0xE8FFFF);
                }
            }
        }
        g.fillGradient(x, y + VIEW_HEIGHT - 9, x + VIEW_WIDTH, y + VIEW_HEIGHT, 0xFFE4CF96, 0xFFB08E58);
        for (int i = 0; i < VIEW_WIDTH; i += 7) {
            g.fill(x + i, y + VIEW_HEIGHT - 10 + (i * 5 % 3), x + i + 5, y + VIEW_HEIGHT - 8, 0xFFEBD9A6);
        }
        g.flush();
        Lighting.setupForEntityInInventory();
        for (Coral coral : Coral.values()) {
            int level = heart.coralLevel(coral);
            if (level > 0) {
                VoxelMesh mesh = VoxelMesh.of("coral_" + coral.id());
                float scale = 9 + level * 3;
                figure(g, "coral_" + coral.id(), x + 18 + coral.ordinal() * 32, y + VIEW_HEIGHT - 6 - mesh.height * scale / 2, 20, scale, 20, 8, 0, false);
            }
        }
        for (int slot : living()) {
            if (!heart.swims(slot)) {
                continue;
            }
            Species species = heart.species(slot);
            VoxelMesh mesh = VoxelMesh.of(species.id());
            int shown = Math.min(species.school, 3);
            for (int i = 0; i < shown; i++) {
                float seed = species.ordinal() * 37 + i * 1.7f;
                float speed = (0.55f - species.tier * 0.07f) * (species.ordinal() % 2 == 0 ? 1 : 0.8f);
                float lane = VIEW_WIDTH + 60;
                float way = (time * speed + species.ordinal() * 91 + i * 15) % (lane * 2);
                boolean back = way > lane;
                float fx = x - 30 + (back ? lane * 2 - way : way);
                float fy = y + 13 + (species.ordinal() * 23 % 34) + (i % 2 == 0 ? 0 : 6) + 3 * Mth.sin(time * 0.05f + seed);
                if (species == Species.UHRWERKSKRABBE) {
                    fy = y + VIEW_HEIGHT - 9;
                }
                figure(g, species.id(), fx, fy, 40 + species.ordinal() * 4 + i, 13, back ? 180 : 0, mesh.width > mesh.height * 1.5f ? 28 : 6, time + seed * 9, false);
            }
        }
        g.flush();
        Lighting.setupFor3DItems();
        g.disableScissor();
        if (heart.asleep()) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.fill(x, y, x + VIEW_WIDTH, y + VIEW_HEIGHT, 0xC0081A2C);
            paragraph(g, text("help.asleep"), x + 8, y + 18, VIEW_WIDTH - 16, TEXT);
            g.pose().popPose();
        }
    }

    // ---------------------------------------------------------------- Zucht

    private void breeding(GuiGraphics g, float partialTick) {
        int x = leftPos + 10;
        int y = topPos;
        g.drawString(font, text("parents"), x + 16, y + 26, AQUA, false);
        g.drawString(font, text("young"), x + 132, y + 26, AQUA, false);
        g.drawString(font, text("pearls"), x + 194, y + 26, PINK, false);
        g.drawString(font, text("release"), x + 194, y + 66, PINK, false);
        // Ein Herz, das sich mit der Brut füllt.
        int hx = leftPos + 54;
        int hy = topPos + 45;
        String[] shape = {".##.##.", "#######", "#######", "#######", ".#####.", "..###..", "...#..."};
        for (int row = 0; row < shape.length; row++) {
            for (int col = 0; col < 7; col++) {
                if (shape[row].charAt(col) == '#') {
                    boolean full = 1 - (row + 0.5) / shape.length < heart.progress();
                    g.fill(hx + col * 2, hy + row * 2, hx + col * 2 + 2, hy + row * 2 + 2, full ? 0xFFFF5C93 : 0xFF2E5A73);
                }
            }
        }
        g.drawString(font, "→", leftPos + 118, topPos + 58, MUTED, false);

        ReefMath.Brood brood = heart.brood();
        inset(g, x, y + 100, RIGHT_X + RIGHT_WIDTH - 90 - 10, 50);
        int left = x + 5;
        int top = y + 105;
        String status = heart.nest().name().toLowerCase(Locale.ROOT);
        Component line = switch (heart.nest()) {
            case BREEDING -> {
                int seconds = (int) Math.ceil(heart.breedTicks(brood) * (1 - heart.progress()) / 20);
                yield text("nest.breeding", name(brood.child()), brood.quality(), String.format("%d:%02d", seconds / 60, seconds % 60));
            }
            case TOO_WEAK -> text("nest.too_weak", name(brood.child()), ReefMath.neededQuality(brood.child()));
            case NO_FOOD -> text("nest.no_food", ReefMath.breedFood(brood.child()));
            default -> text("nest." + status);
        };
        int height = paragraph(g, line, left, top, 215, heart.nest() == HeartBlockEntity.Nest.BREEDING ? TEXT : GOLD);
        paragraph(g, text(brood != null && brood.match() == ReefMath.Match.PERFECT ? "nest.hint.perfect" : heart.refine() ? "nest.hint.refine" : "nest.hint.collect"),
                left, top + height + 3, 215, MUTED);

        int px = leftPos + 243;
        inset(g, px, y + 100, 78, 50);
        if (brood != null && brood.child() != null) {
            preview(g, brood.child(), px + 39, y + 125, 66, 34, partialTick, !heart.discovered(brood.child()));
        }
        buttons.add(new Button(px - 1, y + 43, 80, text(heart.refine() ? "button.refine.on" : "button.refine.off"), heart.refine(), "refine",
                () -> press(HeartMenu.BUTTON_REFINE)));
        g.drawString(font, text("stage", heart.tier()), leftPos + RIGHT_X, topPos + HeartMenu.INVENTORY_Y + 2, AQUA, false);
        int below = topPos + HeartMenu.INVENTORY_Y + 14;
        below += paragraph(g, text("stage.info", ReefMath.maxPlaces(heart.tier()), heart.reach()), leftPos + RIGHT_X, below, RIGHT_WIDTH, TEXT) + 3;
        if (heart.tier() < ReefMath.MAX_TIER) {
            paragraph(g, text("stage.next", ModContent.SHELLS.get(heart.tier() - 1).get().getDescription()), leftPos + RIGHT_X, below, RIGHT_WIDTH, MUTED);
        }
    }

    /** Dreht eine Art langsam im Kreis und passt sie in das Feld ein. */
    private void preview(GuiGraphics g, Species species, int x, int y, int width, int height, float partialTick, boolean dim) {
        VoxelMesh mesh = VoxelMesh.of(species.id());
        float pixels = Math.min(width / Math.max(mesh.length, mesh.width), height / Math.max(mesh.height, mesh.width * 0.45f));
        float time = time(partialTick);
        g.flush();
        Lighting.setupForEntityInInventory();
        figure(g, species.id(), x, y, 150, pixels, time * 0.9f % 360, 22, time, dim);
        g.flush();
        Lighting.setupFor3DItems();
    }

    // ---------------------------------------------------------------- Buch

    private void book(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        for (Species species : Species.values()) {
            int x = leftPos + 10 + species.ordinal() % BOOK_COLUMNS * BOOK_CELL;
            int y = topPos + 36 + species.ordinal() / BOOK_COLUMNS * (BOOK_CELL + 11);
            boolean on = species == chosen;
            boolean known = heart.discovered(species);
            boolean hover = inside(mouseX, mouseY, x, y, BOOK_CELL - 2, BOOK_CELL - 2);
            g.fill(x, y, x + BOOK_CELL - 2, y + BOOK_CELL - 2, on ? GOLD : hover ? 0xFFFFFFFF : known ? AQUA : EDGE);
            g.fill(x + 1, y + 1, x + BOOK_CELL - 3, y + BOOK_CELL - 3, known ? 0xFF14405A : SLOT);
            g.pose().pushPose();
            g.pose().translate(x + 1.5f, y + 1.5f, 0);
            g.pose().scale(1.375f, 1.375f, 1);
            g.renderFakeItem(ModContent.fish(species, 1), 0, 0);
            g.pose().popPose();
            if (!known) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 250);
                g.fill(x + 1, y + 1, x + BOOK_CELL - 3, y + BOOK_CELL - 3, 0xB4071626);
                g.pose().popPose();
            }
        }
        long found = java.util.Arrays.stream(Species.values()).filter(heart::discovered).count();
        g.drawString(font, text("book.found", found, Species.values().length), leftPos + 10, topPos + 23, AQUA, false);

        int x = leftPos + RIGHT_X;
        int y = topPos + VIEW_Y;
        inset(g, x, y, RIGHT_WIDTH, 50);
        g.fillGradient(x, y, x + RIGHT_WIDTH, y + 50, 0xFF1C6A8C, 0xFF0B2F4E);
        preview(g, chosen, x + RIGHT_WIDTH / 2, y + 25, 110, 38, partialTick, false);
        g.pose().pushPose();
        g.pose().translate(0, 0, 320);
        y += 55;
        g.drawString(font, name(chosen), x, y, heart.discovered(chosen) ? TEXT : MUTED, false);
        y += 11;
        y += paragraph(g, FishItem.describe(chosen, ReefMath.effect(chosen, 1, 0, 0)), x, y, RIGHT_WIDTH, AQUA);
        y += paragraph(g, text("book.best", FishItem.describeShort(chosen, ReefMath.effect(chosen, ReefMath.MAX_QUALITY, 0, 0))), x, y, RIGHT_WIDTH, MUTED) + 2;
        y += paragraph(g, Component.translatable("tooltip.traumaquarium.space", chosen.space(),
                Component.translatable("coral.traumaquarium." + chosen.coral.id()).withColor(chosen.coral.rgb)), x, y, RIGHT_WIDTH, MUTED);
        g.pose().popPose();

        y = topPos + HeartMenu.INVENTORY_Y;
        g.drawString(font, text("book.origin"), x, y + 2, GOLD, false);
        if (chosen.mother == null) {
            paragraph(g, text("book.craft"), x, y + 14, RIGHT_WIDTH, TEXT);
            return;
        }
        parent(g, chosen.mother, x, y + 14);
        parent(g, chosen.father, x, y + 33);
        paragraph(g, text("book.quality", ReefMath.neededQuality(chosen)), x, y + 54, RIGHT_WIDTH, MUTED);
    }

    private void parent(GuiGraphics g, Species species, int x, int y) {
        g.fill(x - 1, y - 1, x + 17, y + 17, heart.discovered(species) ? AQUA : BAD);
        g.fill(x, y, x + 16, y + 16, SLOT);
        g.renderFakeItem(ModContent.fish(species, 1), x, y);
        small(g, name(species), x + 21, y + 1, TEXT);
        small(g, text(heart.discovered(species) ? "book.known" : "book.unknown"), x + 21, y + 9, heart.discovered(species) ? MUTED : BAD);
    }

    // ---------------------------------------------------------------- Bedienung

    private static boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
    }

    @Nullable
    private Species hoveredRow(double mouseX, double mouseY) {
        int y = topPos + LIST_Y - 2;
        if (menu.tab() != HeartMenu.TAB_REEF || !inside(mouseX, mouseY, leftPos + RIGHT_X, y, RIGHT_WIDTH, ROWS * ROW)) {
            return null;
        }
        int index = ((int) mouseY - y) / ROW + scroll;
        List<Integer> living = living();
        return index < living.size() ? heart.species(living.get(index)) : null;
    }

    @Nullable
    private Species hoveredBook(double mouseX, double mouseY) {
        if (menu.tab() != HeartMenu.TAB_BOOK) {
            return null;
        }
        for (Species species : Species.values()) {
            if (inside(mouseX, mouseY, leftPos + 10 + species.ordinal() % BOOK_COLUMNS * BOOK_CELL,
                    topPos + 36 + species.ordinal() / BOOK_COLUMNS * (BOOK_CELL + 11), BOOK_CELL - 2, BOOK_CELL - 2)) {
                return species;
            }
        }
        return null;
    }

    @Nullable
    private Button hoveredButton(double mouseX, double mouseY) {
        for (Button b : buttons) {
            if (inside(mouseX, mouseY, b.x, b.y, b.width, 15)) {
                return b;
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = 0; i < TABS.length; i++) {
            if (inside(mouseX, mouseY, tabX(i), topPos + 2, TAB_WIDTH, 14)) {
                clickSound();
                press(HeartMenu.BUTTON_TAB + i);
                return true;
            }
        }
        Button hovered = hoveredButton(mouseX, mouseY);
        if (hovered != null) {
            clickSound();
            hovered.action.run();
            return true;
        }
        Species row = hoveredRow(mouseX, mouseY);
        if (row != null) {
            clickSound();
            press(HeartMenu.BUTTON_MUTE + row.ordinal());
            return true;
        }
        Species page = hoveredBook(mouseX, mouseY);
        if (page != null) {
            clickSound();
            chosen = page;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (menu.tab() == HeartMenu.TAB_REEF && inside(mouseX, mouseY, leftPos + RIGHT_X, topPos + LIST_Y - 2, RIGHT_WIDTH, ROWS * ROW)) {
            scroll -= (int) Math.signum(scrollY);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 9, 5, TEXT, false);
        g.drawString(font, text("stage.short", heart.tier()), 9 + font.width(title) + 6, 5, AQUA, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        RenderSystem.enableDepthTest();
        renderTooltip(g, mouseX, mouseY);
        if (!menu.getCarried().isEmpty()) {
            return;
        }
        Button button = hoveredButton(mouseX, mouseY);
        Species row = hoveredRow(mouseX, mouseY);
        Species page = hoveredBook(mouseX, mouseY);
        if (button != null) {
            hint(g, List.of(text("hint." + button.hint)), mouseX, mouseY);
        } else if (row != null) {
            int slot = living().stream().filter(i -> heart.species(i) == row).findFirst().orElse(0);
            int quality = FishItem.quality(heart.items().getStackInSlot(slot));
            hint(g, List.of(name(row).copy().withStyle(ChatFormatting.AQUA),
                    FishItem.describe(row, heart.effect(row)),
                    text("row.quality", quality, ReefMath.MAX_QUALITY),
                    text("row.coral", Component.translatable("coral.traumaquarium." + row.coral.id()).withColor(row.coral.rgb),
                            Math.round(ReefMath.CORAL_BONUS * heart.coralLevel(row.coral) * 100)),
                    text(heart.isMuted(row) ? "row.unmute" : "row.mute").copy().withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
        } else if (page != null) {
            hint(g, List.of(name(page)), mouseX, mouseY);
        } else if (hoveredSlot != null && !hoveredSlot.hasItem() && hoveredSlot.index < HeartBlockEntity.SLOTS) {
            int index = hoveredSlot.index;
            String key = index < HeartBlockEntity.CORAL ? "fish" : index < HeartBlockEntity.NEST ? "coral" : index < HeartBlockEntity.FOOD ? "nest"
                    : index == HeartBlockEntity.FOOD ? "food" : index < HeartBlockEntity.PEARL ? "fry" : index == HeartBlockEntity.PEARL ? "pearl" : "release";
            hint(g, List.of(text("slot." + key)), mouseX, mouseY);
        }
    }

    private void hint(GuiGraphics g, List<Component> lines, int mouseX, int mouseY) {
        List<FormattedCharSequence> split = new ArrayList<>();
        lines.forEach(line -> split.addAll(font.split(line, 190)));
        g.renderTooltip(font, split, mouseX, mouseY);
    }
}
