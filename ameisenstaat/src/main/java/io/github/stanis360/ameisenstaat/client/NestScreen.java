package io.github.stanis360.ameisenstaat.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import io.github.stanis360.ameisenstaat.Ameisenstaat;
import io.github.stanis360.ameisenstaat.ModContent;
import io.github.stanis360.ameisenstaat.block.Cell;
import io.github.stanis360.ameisenstaat.block.Depot;
import io.github.stanis360.ameisenstaat.block.NestBlockEntity;
import io.github.stanis360.ameisenstaat.block.Prices;
import io.github.stanis360.ameisenstaat.item.QueenItem;
import io.github.stanis360.ameisenstaat.logic.AntMath;
import io.github.stanis360.ameisenstaat.logic.Chamber;
import io.github.stanis360.ameisenstaat.logic.Queen;
import io.github.stanis360.ameisenstaat.menu.NestMenu;
import io.github.stanis360.ameisenstaat.net.NestAction;
import io.github.stanis360.ameisenstaat.net.NestAction.Op;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

public final class NestScreen extends AbstractContainerScreen<NestMenu> {
    private static final ResourceLocation ATLAS = Ameisenstaat.id("textures/entity/nest.png");
    private static final int DARK = 0xFF1B120C;
    private static final int EDGE = 0xFF7A5534;
    private static final int PANEL = 0xFF3A281B;
    private static final int TEXT = 0xFFF6ECDC;
    private static final int MUTED = 0xFFC3AB8D;
    private static final int GOLD = 0xFFFFC95E;
    private static final int GOOD = 0xFF9EDB6E;
    private static final int BAD = 0xFFFF8368;
    private static final int JELLY = 0xFFFFE08A;

    private static final int MAP_X = 9;
    private static final int MAP_Y = 20;
    private static final int MAP_W = 162;
    private static final int MAP_H = 112;
    private static final int SIDE_X = NestMenu.RIGHT_X - 1;
    private static final int SIDE_W = 162;
    private static final int TAB_Y = 20;
    private static final int TAB_H = 14;
    private static final int TOP = 38;
    private static final int BUTTON_Y = TOP + 93;
    private static final int ROW_H = 37;
    private static final int ROWS = 3;

    private enum Tab { CHAMBER, CHESTS, QUEEN }

    /** Eine anklickbare Fläche des letzten Bildes. */
    private record Spot(int x, int y, int w, int h, Click click, @Nullable List<Component> tip) {
        boolean holds(double mx, double my) {
            return mx >= x && my >= y && mx < x + w && my < y + h;
        }
    }

    private interface Click {
        void run(int button);
    }

    /** Ein Feld, in das man einen Gegenstand nur zeigt, nicht hineinlegt. */
    private record Ghost(int x, int y, Op op, long target, int slot, ItemStack item) {}

    private final NestBlockEntity nest;
    private final List<Spot> spots = new ArrayList<>();
    private final List<Ghost> ghosts = new ArrayList<>();
    private Tab tab = Tab.CHAMBER;
    private int selected;
    private int scroll;

    public NestScreen(NestMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        nest = menu.nest;
        selected = menu.startCell;
        imageWidth = NestMenu.WIDTH;
        imageHeight = NestMenu.HEIGHT;
        if (nest.queen() == null) {
            tab = Tab.QUEEN;
        }
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("gui.ameisenstaat." + key, args);
    }

    static ItemLike icon(Chamber chamber) {
        return switch (chamber) {
            case QUEEN -> ModContent.QUEEN;
            case TUNNEL -> Items.IRON_SHOVEL;
            case HARVEST -> Items.WHEAT;
            case GATHER -> Items.HOPPER;
            case SORT -> Items.CHEST;
            case SMELT -> Items.FURNACE;
            case CRAFT -> Items.CRAFTING_TABLE;
            case FUNGUS -> Items.RED_MUSHROOM;
            case BROOD -> Items.EGG;
        };
    }

    private void send(Op op, long target, int value, ItemStack stack) {
        PacketDistributor.sendToServer(new NestAction(menu.containerId, op, target, value, stack));
    }

    private void send(Op op, long target, int value) {
        send(op, target, value, ItemStack.EMPTY);
    }

    // ---------------------------------------------------------------- Zeichnen

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        spots.clear();
        ghosts.clear();
        frame(g);
        map(g, mouseX, mouseY);
        for (Slot slot : menu.slots) {
            slot(g, slot);
        }
        stores(g);
        tabs(g, mouseX, mouseY);
        switch (tab) {
            case CHAMBER -> chamberTab(g, mouseX, mouseY);
            case CHESTS -> chestTab(g, mouseX, mouseY);
            case QUEEN -> queenTab(g, mouseX, mouseY, partialTick);
        }
    }

    /** Ein Holzrahmen wie um das Glas selbst. */
    private void frame(GuiGraphics g) {
        int r = leftPos + imageWidth;
        int b = topPos + imageHeight;
        g.fill(leftPos - 3, topPos - 2, r + 3, b + 2, DARK);
        g.fill(leftPos - 2, topPos - 3, r + 2, b + 3, DARK);
        g.fillGradient(leftPos - 2, topPos - 2, r + 2, b + 2, 0xFFB98A55, 0xFF6B4526);
        g.fill(leftPos, topPos, r, b, 0xFF2A1B11);
        g.fillGradient(leftPos + 1, topPos + 1, r - 1, b - 1, 0xFF5A3F2A, 0xFF402B1C);
        g.fillGradient(leftPos + 1, topPos + 1, r - 1, topPos + 15, 0xFF7A5534, 0xFF5E4029);
        g.fill(leftPos + 1, topPos + 15, r - 1, topPos + 16, GOLD);
    }

    private void inset(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, EDGE);
        g.fill(x, y, x + w, y + h, DARK);
    }

    private void slot(GuiGraphics g, Slot slot) {
        int x = leftPos + slot.x;
        int y = topPos + slot.y;
        int index = slot.index;
        int edge = index == NestBlockEntity.QUEEN ? GOLD : EDGE;
        g.fill(x - 1, y - 1, x + 17, y + 17, edge);
        g.fill(x, y, x + 16, y + 16, DARK);
        if (!slot.hasItem() && index >= NestBlockEntity.QUEEN && index < NestBlockEntity.SLOTS) {
            ghostItem(g, new ItemStack(index == NestBlockEntity.FOOD ? Items.BREAD : ModContent.QUEEN), x, y);
        }
    }

    private void ghostItem(GuiGraphics g, ItemStack stack, int x, int y) {
        g.renderFakeItem(stack, x, y);
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.fill(x, y, x + 16, y + 16, 0xB81B120C);
        g.pose().popPose();
    }

    private void small(GuiGraphics g, Component line, float x, float y, int color) {
        small(g, line, x, y, color, 999);
    }

    /** Kleine Schrift, zu lange Zeilen werden noch kleiner, statt abgeschnitten zu werden. */
    private void small(GuiGraphics g, Component line, float x, float y, int color, int width) {
        float scale = Math.min(0.75f, width / (float) Math.max(1, font.width(line)));
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, line, 0, 0, color, false);
        g.pose().popPose();
    }

    private int paragraph(GuiGraphics g, Component text, int x, int y, int width, int color) {
        for (FormattedCharSequence line : font.split(text, (int) (width / 0.75f))) {
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().scale(0.75f, 0.75f, 1);
            g.drawString(font, line, 0, 0, color, false);
            g.pose().popPose();
            y += 8;
        }
        return y;
    }

    private void button(GuiGraphics g, int x, int y, int w, int h, Component label, boolean on, boolean enabled, int mouseX, int mouseY,
            @Nullable List<Component> tip, Click click) {
        boolean hover = enabled && mouseX >= x && mouseY >= y && mouseX < x + w && mouseY < y + h;
        g.fill(x, y, x + w, y + h, hover ? 0xFFFFF3DC : on ? GOLD : EDGE);
        g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, on ? 0xFF8A5F2C : 0xFF5E4330, on ? 0xFF5F3F1B : 0xFF412D1F);
        float scale = Math.min(1, (w - 5) / (float) Math.max(1, font.width(label)));
        g.pose().pushPose();
        g.pose().translate(x + w / 2f - font.width(label) * scale / 2, y + h / 2f - 4 * scale + (scale < 1 ? 0.5f : 0), 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, label, 0, 0, enabled ? TEXT : 0xFF8F7A62, true);
        g.pose().popPose();
        spots.add(new Spot(x, y, w, h, enabled ? click : b -> { }, tip));
    }

    private void ghost(GuiGraphics g, int x, int y, Op op, long target, int slot, ItemStack item, int mouseX, int mouseY) {
        g.fill(x, y, x + 18, y + 18, EDGE);
        g.fill(x + 1, y + 1, x + 17, y + 17, 0xFF2A1D14);
        if (!item.isEmpty()) {
            g.renderFakeItem(item, x + 1, y + 1);
        }
        boolean hover = mouseX >= x && mouseY >= y && mouseX < x + 17 && mouseY < y + 18;
        if (hover) {
            renderSlotHighlight(g, x + 1, y + 1, 0);
        }
        ghosts.add(new Ghost(x, y, op, target, slot, item));
        spots.add(new Spot(x, y, 17, 18, b -> {
            ItemStack held = menu.getCarried();
            if (held.isEmpty() && item.isEmpty()) {
                return;
            }
            send(op, target, slot, b == GLFW.GLFW_MOUSE_BUTTON_RIGHT ? ItemStack.EMPTY : held.copyWithCount(held.isEmpty() ? 0 : 1));
        }, item.isEmpty() ? List.of(text("ghost.empty")) : null));
    }

    // ---------------------------------------------------------------- Karte

    private int cellSize() {
        return Math.clamp(Math.min(MAP_W / (nest.right() - nest.left() + 1), MAP_H / (nest.top() - nest.bottom() + 1)), 6, 26);
    }

    private void map(GuiGraphics g, int mouseX, int mouseY) {
        inset(g, leftPos + MAP_X, topPos + MAP_Y, MAP_W, MAP_H);
        int s = cellSize();
        int rows = nest.top() - nest.bottom() + 1;
        int x0 = leftPos + MAP_X + (MAP_W - s * (nest.right() - nest.left() + 1)) / 2;
        int y0 = topPos + MAP_Y + (MAP_H - s * rows) / 2;
        for (int key : nest.linked()) {
            int cx = Cell.keyX(key);
            int cy = Cell.keyY(key);
            int x = x0 + (cx - nest.left()) * s;
            int y = y0 + (nest.top() - cy) * s;
            int layer = rows == 1 ? 1 : Math.clamp((nest.top() - cy) * 5L / Math.max(4, rows), 0, 4);
            g.blit(ATLAS, x, y, s, s, layer % 4 * 32 + Math.floorMod(cx, 2) * 16, layer / 4 * 32 + Math.floorMod(cy, 2) * 16, 16, 16, 128, 128);
        }
        for (int key : nest.linked()) {
            int cx = Cell.keyX(key);
            int cy = Cell.keyY(key);
            int x = x0 + (cx - nest.left()) * s;
            int y = y0 + (nest.top() - cy) * s;
            cell(g, key, cx, cy, x, y, s);
            boolean hover = mouseX >= x && mouseY >= y && mouseX < x + s && mouseY < y + s;
            if (key == selected && tab == Tab.CHAMBER) {
                g.renderOutline(x, y, s, s, GOLD);
            } else if (hover) {
                g.renderOutline(x, y, s, s, 0xFFFFFFFF);
            }
            spots.add(new Spot(x, y, s, s, b -> {
                selected = key;
                tab = Tab.CHAMBER;
            }, cellTip(key)));
        }
    }

    private void cell(GuiGraphics g, int key, int cx, int cy, int x, int y, int s) {
        Cell cell = nest.cell(key);
        boolean queen = cx == 0 && cy == 0;
        if (!queen && cell == null) {
            return;
        }
        int hollow = 0xFF2B1C12;
        int gang = Math.max(1, s / 8);
        int mx = x + s / 2;
        int my = y + s / 2;
        if (WallMesh.isOpen(nest, cx, cy)) {
            if (WallMesh.isOpen(nest, cx, cy + 1)) {
                g.fill(mx - gang, y, mx + gang, my, hollow);
            }
            if (WallMesh.isOpen(nest, cx, cy - 1)) {
                g.fill(mx - gang, my, mx + gang, y + s, hollow);
            }
            if (WallMesh.isOpen(nest, cx - 1, cy)) {
                g.fill(x, my - gang, mx, my + gang, hollow);
            }
            if (WallMesh.isOpen(nest, cx + 1, cy)) {
                g.fill(mx, my - gang, x + s, my + gang, hollow);
            }
        }
        Chamber chamber = queen ? Chamber.QUEEN : cell.chamber;
        if (chamber != Chamber.TUNNEL) {
            int in = Math.max(1, s / 10);
            g.fill(x + in + 1, y + in, x + s - in - 1, y + s - in, hollow);
            g.fill(x + in, y + in + 1, x + s - in, y + s - in - 1, hollow);
            float scale = (s - 2 * in - 1) / 17f;
            g.pose().pushPose();
            g.pose().translate(mx - 8 * scale, my - 8 * scale, 0);
            g.pose().scale(scale, scale, 1);
            ItemStack icon = queen && nest.queen() != null ? nest.items().getStackInSlot(NestBlockEntity.QUEEN) : new ItemStack(icon(chamber));
            g.renderFakeItem(icon.isEmpty() ? new ItemStack(icon(chamber)) : icon, 0, 0);
            g.pose().popPose();
        } else if (!cell.open()) {
            g.fill(mx - gang, my - gang, mx + gang, my + gang, hollow);
        }
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        if (cell != null && !cell.open()) {
            int done = (int) ((s - 4) * cell.dug());
            g.fill(x + 1, y + 1, x + s - 1, y + s - 1, 0x90402818);
            g.fill(x + 2, y + s - 4, x + s - 2, y + s - 2, DARK);
            g.fill(x + 2, y + s - 4, x + 2 + done, y + s - 2, GOLD);
        } else if (chamber.works() && s >= 10) {
            for (int i = 0; i < cell.level(); i++) {
                g.fill(x + 2 + i * 3, y + s - 4, x + 4 + i * 3, y + s - 2, GOLD);
            }
            int light = switch (cell.state()) {
                case WORKING -> GOOD;
                case FULL, NO_RECIPE -> BAD;
                default -> 0xFF9A8468;
            };
            g.fill(x + s - 5, y + 2, x + s - 2, y + 5, DARK);
            g.fill(x + s - 4, y + 2, x + s - 2, y + 4, light);
        }
        g.pose().popPose();
    }

    private List<Component> cellTip(int key) {
        Cell cell = nest.cell(key);
        List<Component> lines = new ArrayList<>();
        if (key == Cell.key(0, 0)) {
            lines.add(text("chamber.queen"));
        } else if (cell == null) {
            lines.add(text("earth"));
            lines.add(text(nest.canDig(key) ? "earth.dig" : "earth.far").copy().withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(text("chamber." + cell.chamber.id()));
            if (!cell.open()) {
                lines.add(text("digging", (int) (cell.dug() * 100)).copy().withStyle(ChatFormatting.GRAY));
            } else if (cell.chamber.works()) {
                lines.add(text("ants", cell.ants(), nest.capacity(cell)).copy().withStyle(ChatFormatting.GRAY));
                lines.add(state(cell).copy().withStyle(ChatFormatting.GRAY));
            }
        }
        return lines;
    }

    private Component state(Cell cell) {
        String key = nest.queen() == null ? "no_queen" : nest.hungry() && cell.state() == Cell.State.WORKING ? "hungry"
                : cell.state().name().toLowerCase(Locale.ROOT);
        return text("state." + key);
    }

    // ---------------------------------------------------------------- Vorräte

    private void stores(GuiGraphics g) {
        int x = leftPos + NestMenu.LEFT_X + 63;
        int y = topPos + NestMenu.QUEEN_Y;
        double limit = AntMath.foodLimit(nest.ants());
        small(g, text("food", number(nest.food()), number(limit)), x, y - 1, nest.hungry() ? BAD : MUTED, 98);
        g.fill(x, y + 6, x + 98, y + 10, DARK);
        g.fill(x, y + 6, x + (int) (98 * Math.min(1, nest.food() / limit)), y + 10, nest.food() < limit * 0.1 ? BAD : GOOD);
        small(g, text("jelly", decimal(nest.jelly())), x, y + 12, JELLY, 98);
        Queen queen = nest.queen();
        double use = queen == null ? 0 : AntMath.hunger(nest.ants(), queen.thrift()) * 60;
        double grown = nest.cells().stream().filter(c -> c.chamber == Chamber.FUNGUS && c.open()).mapToDouble(c -> c.ants() * AntMath.rate(Chamber.FUNGUS) * nest.power(c)).sum() * 60;
        spots.add(new Spot(x, y - 1, 98, 12, b -> { }, List.of(text("food.title"), text("food.use", decimal(use)).copy().withStyle(ChatFormatting.GRAY),
                text("food.grown", decimal(grown)).copy().withStyle(ChatFormatting.GRAY), text("food.hint").copy().withStyle(ChatFormatting.GRAY))));
        spots.add(new Spot(x, y + 11, 98, 8, b -> { }, List.of(text("jelly.title"), text("jelly.hint").copy().withStyle(ChatFormatting.GRAY))));
        small(g, text("input"), leftPos + NestMenu.LEFT_X, topPos + NestMenu.INPUT_Y - 8, MUTED);
        small(g, text("output"), leftPos + NestMenu.LEFT_X, topPos + NestMenu.OUTPUT_Y - 8, MUTED);
    }

    private void tabs(GuiGraphics g, int mouseX, int mouseY) {
        for (Tab t : Tab.values()) {
            String name = t.name().toLowerCase(Locale.ROOT);
            Component label = t == Tab.CHESTS ? text("tab.chests", nest.depots().size()) : text("tab." + name);
            button(g, leftPos + SIDE_X + t.ordinal() * 55, topPos + TAB_Y, 52, TAB_H, label, t == tab, true, mouseX, mouseY, null, b -> tab = t);
        }
    }

    // ---------------------------------------------------------------- Kammer

    private void chamberTab(GuiGraphics g, int mouseX, int mouseY) {
        int x = leftPos + SIDE_X;
        int y = topPos + TOP;
        Cell cell = nest.cell(selected);
        if (selected == Cell.key(0, 0)) {
            nestPanel(g, x, y, mouseX, mouseY);
        } else if (cell != null) {
            chamberPanel(g, cell, x, y, mouseX, mouseY);
        } else if (!nest.linked().contains(selected)) {
            paragraph(g, text("not_linked", AntMath.cells(nest.level())), x + 2, y + 4, SIDE_W - 4, MUTED);
        } else if (!nest.canDig(selected)) {
            paragraph(g, text("earth.far"), x + 2, y + 4, SIDE_W - 4, MUTED);
        } else {
            digPanel(g, x, y, mouseX, mouseY);
        }
    }

    private void digPanel(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        for (int i = 0; i < Chamber.DIGGABLE.length; i++) {
            Chamber chamber = Chamber.DIGGABLE[i];
            int bx = x + i % 2 * 82;
            int by = y + i / 2 * 24;
            List<Component> tip = new ArrayList<>();
            tip.add(text("chamber." + chamber.id()));
            tip.add(text("chamber." + chamber.id() + ".hint").copy().withStyle(ChatFormatting.GRAY));
            if (chamber.works()) {
                boolean good = nest.wellPlaced(chamber, Cell.keyX(selected), Cell.keyY(selected));
                tip.add(text("place." + chamber.id()).copy().withStyle(good ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
            }
            prices(tip, Prices.dig(chamber), 0);
            boolean good = chamber.works() && nest.wellPlaced(chamber, Cell.keyX(selected), Cell.keyY(selected));
            button(g, bx, by, 80, 22, Component.empty(), good, true, mouseX, mouseY, tip, b -> send(Op.DIG, selected, chamber.ordinal()));
            g.renderFakeItem(new ItemStack(icon(chamber)), bx + 3, by + 3);
            small(g, text("chamber." + chamber.id() + ".short"), bx + 22, by + 8, TEXT, 56);
        }
        small(g, text("dig.note"), x + 1, y + 99, MUTED, SIDE_W - 2);
    }

    /** Hängt den Preis an und zeigt, was davon schon da ist. */
    private void prices(List<Component> tip, List<Prices.Price> prices, int jelly) {
        for (Prices.Price price : prices) {
            int have = 0;
            for (Slot slot : menu.slots) {
                have += price.what().test(slot.getItem()) ? slot.getItem().getCount() : 0;
            }
            tip.add(text("price", price.count(), price.icon().getHoverName(), Math.min(have, price.count()))
                    .copy().withStyle(have >= price.count() ? ChatFormatting.GREEN : ChatFormatting.GOLD));
        }
        if (jelly > 0) {
            tip.add(text("price.jelly", jelly, (int) Math.min(nest.jelly(), jelly)).copy().withStyle(nest.jelly() >= jelly ? ChatFormatting.GREEN : ChatFormatting.RED));
        }
    }

    private void nestPanel(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        int level = nest.level();
        g.drawString(font, text("nest.level", level), x + 1, y + 1, GOLD, false);
        int line = y + 14;
        long used = nest.cells().size() + 1;
        for (Component row : List.of(text("nest.cells", used, nest.linked().size(), AntMath.cells(level)), text("nest.ants", number(nest.ants()), number(nest.maxAnts())),
                text("nest.made", number(nest.totalMade())), text("nest.carried", number(nest.totalCarried())), text("nest.harvested", number(nest.totalHarvested())))) {
            small(g, row, x + 1, line, TEXT, SIDE_W - 2);
            line += 9;
        }
        paragraph(g, text(nest.linked().size() < AntMath.cells(level) ? "nest.more_glass" : "nest.full"), x + 1, line + 3, SIDE_W - 2, MUTED);
        List<Component> tip = new ArrayList<>();
        boolean max = level >= AntMath.MAX_LEVEL;
        if (!max) {
            tip.add(text("nest.next", AntMath.cells(level + 1), level + 1));
            prices(tip, Prices.nest(level + 1), AntMath.jelly(level + 1, true));
        }
        button(g, x, topPos + BUTTON_Y, SIDE_W, 17, max ? text("max") : text("nest.upgrade", level + 1), !max, !max, mouseX, mouseY, max ? null : tip,
                b -> send(Op.UPGRADE, selected, 0));
    }

    private void chamberPanel(GuiGraphics g, Cell cell, int x, int y, int mouseX, int mouseY) {
        Chamber chamber = cell.chamber;
        g.renderFakeItem(new ItemStack(icon(chamber)), x, y);
        g.drawString(font, text("chamber." + chamber.id()), x + 20, y, GOLD, false);
        if (!cell.open()) {
            small(g, text("digging", (int) (cell.dug() * 100)), x + 20, y + 10, MUTED);
        } else if (chamber.works()) {
            small(g, text("ants", cell.ants(), nest.capacity(cell)).copy().append("  ·  ").append(state(cell)), x + 20, y + 10, switch (cell.state()) {
                case WORKING -> GOOD;
                case FULL, NO_RECIPE -> BAD;
                default -> MUTED;
            }, SIDE_W - 22);
            Component level = text("level", cell.level());
            g.drawString(font, level, x + SIDE_W - font.width(level), y, TEXT, false);
            double rate = cell.ants() * AntMath.rate(chamber) * nest.power(cell) * 60;
            small(g, text("rate." + chamber.id(), decimal(rate)), x + 1, y + 20, TEXT, SIDE_W - 2);
        } else {
            paragraph(g, text("chamber.tunnel.hint"), x + 1, y + 22, SIDE_W - 2, MUTED);
        }
        switch (chamber) {
            case SMELT -> {
                boolean all = cell.mode() == Cell.SmeltMode.ALL;
                button(g, x, y + 30, 80, 14, text("smelt.ores"), !all, true, mouseX, mouseY, List.of(text("smelt.ores.hint")), b -> send(Op.SMELT_MODE, selected, 0));
                button(g, x + 82, y + 30, 80, 14, text("smelt.all"), all, true, mouseX, mouseY, List.of(text("smelt.all.hint")), b -> send(Op.SMELT_MODE, selected, 1));
                list(g, cell, text(all ? "smelt.except" : "smelt.also"), x, y + 49, mouseX, mouseY);
            }
            case SORT, GATHER -> {
                list(g, cell, text("list.only"), x, y + 32, mouseX, mouseY);
                paragraph(g, chamber == Chamber.SORT ? text("sort.how") : text("gather.how", AntMath.range(cell.level())), x + 1, y + 62, SIDE_W - 2, MUTED);
            }
            case CRAFT -> craftPanel(g, cell, x, y + 28, mouseX, mouseY);
            case HARVEST -> paragraph(g, text("harvest.how", AntMath.range(cell.level())), x + 1, y + 34, SIDE_W - 2, MUTED);
            case FUNGUS, BROOD -> paragraph(g, text(chamber.id() + ".how", AntMath.brood(cell.level())), x + 1, y + 34, SIDE_W - 2, MUTED);
            default -> { }
        }
        if (chamber.works() && cell.open()) {
            boolean max = cell.level() >= AntMath.MAX_LEVEL;
            boolean nestFirst = !max && cell.level() >= nest.level();
            List<Component> tip = new ArrayList<>();
            if (nestFirst) {
                tip.add(text("upgrade.nest_first"));
            } else if (!max) {
                tip.add(text("upgrade.next", AntMath.capacity(cell.level() + 1, nest.queen() == null ? 0 : nest.queen().strength()), cell.level() + 1));
                prices(tip, Prices.chamber(cell.level() + 1), AntMath.jelly(cell.level() + 1, false));
            }
            button(g, x, topPos + BUTTON_Y, 52, 17, text(max ? "max" : "upgrade"), !max && !nestFirst, !max && !nestFirst, mouseX, mouseY, tip.isEmpty() ? null : tip,
                    b -> send(Op.UPGRADE, selected, 0));
            int next = cell.priority() == 0 ? 1 : cell.priority() == 1 ? 3 : 0;
            button(g, x + 55, topPos + BUTTON_Y, 52, 17, text("priority." + cell.priority()), cell.priority() == 3, true, mouseX, mouseY, List.of(text("priority.hint")),
                    b -> send(Op.PRIORITY, selected, next));
        }
        button(g, x + 110, topPos + BUTTON_Y, 52, 17, text("fill_in"), false, true, mouseX, mouseY,
                List.of(text("fill_in.hint"), text("fill_in.shift").copy().withStyle(ChatFormatting.RED)), b -> {
                    if (hasShiftDown()) {
                        send(Op.FILL_IN, selected, 0);
                    }
                });
    }

    private void list(GuiGraphics g, Cell cell, Component label, int x, int y, int mouseX, int mouseY) {
        small(g, label, x + 1, y, MUTED, SIDE_W - 2);
        for (int i = 0; i < Cell.LIST; i++) {
            ghost(g, x + i * 18, y + 8, Op.LIST, selected, i, cell.listed(i), mouseX, mouseY);
        }
    }

    private void craftPanel(GuiGraphics g, Cell cell, int x, int y, int mouseX, int mouseY) {
        for (int i = 0; i < Cell.LIST; i++) {
            ghost(g, x + i % 3 * 18, y + 7 + i / 3 * 18, Op.LIST, selected, i, cell.listed(i), mouseX, mouseY);
        }
        g.drawString(font, "→", x + 58, y + 30, GOLD, false);
        inset(g, x + 69, y + 26, 16, 16);
        if (!cell.result().isEmpty()) {
            g.renderFakeItem(cell.result(), x + 69, y + 26);
            g.renderItemDecorations(font, cell.result(), x + 69, y + 26);
            spots.add(new Spot(x + 69, y + 26, 16, 16, b -> { }, getTooltipFromItem(minecraft, cell.result())));
        }
        button(g, x + 62, y + 47, 30, 13, text("clear"), false, true, mouseX, mouseY, null, b -> send(Op.CLEAR_LIST, selected, 0));
        small(g, text("keep"), x + 97, y + 8, MUTED, 64);
        int keep = cell.keep();
        Component amount = keep == 0 ? text("keep.endless") : Component.literal(number(keep));
        g.fill(x + 111, y + 17, x + 148, y + 31, DARK);
        float scale = Math.min(1, 35f / font.width(amount));
        g.pose().pushPose();
        g.pose().translate(x + 129.5f - font.width(amount) * scale / 2, y + 24 - 4 * scale, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, amount, 0, 0, TEXT, false);
        g.pose().popPose();
        List<Component> tip = List.of(text("keep.hint"), text("keep.steps").copy().withStyle(ChatFormatting.GRAY));
        button(g, x + 97, y + 17, 14, 14, Component.literal("−"), false, true, mouseX, mouseY, tip, b -> send(Op.KEEP, selected, Math.max(0, keep - step())));
        button(g, x + 148, y + 17, 14, 14, Component.literal("+"), false, true, mouseX, mouseY, tip, b -> send(Op.KEEP, selected, keep + step()));
        paragraph(g, text(cell.result().isEmpty() ? "craft.how" : "craft.sources"), x + 97, y + 36, 65, MUTED);
    }

    private static int step() {
        return hasControlDown() ? 1000 : hasShiftDown() ? 64 : 8;
    }

    // ---------------------------------------------------------------- Kisten

    private void chestTab(GuiGraphics g, int mouseX, int mouseY) {
        int x = leftPos + SIDE_X;
        int y = topPos + TOP;
        List<Depot> depots = new ArrayList<>(nest.depots());
        scroll = Mth.clamp(scroll, 0, Math.max(0, depots.size() - ROWS));
        if (depots.isEmpty()) {
            paragraph(g, text("chests.none"), x + 1, y + 2, SIDE_W - 2, MUTED);
            return;
        }
        for (int i = 0; i < Math.min(ROWS, depots.size()); i++) {
            Depot depot = depots.get(i + scroll);
            long at = depot.pos.asLong();
            int ry = y + i * ROW_H;
            g.fill(x - 1, ry - 1, x + SIDE_W + 1, ry + ROW_H - 3, PANEL);
            BlockState state = minecraft.level.getBlockState(depot.pos);
            ItemStack icon = new ItemStack(state.getBlock());
            if (!icon.isEmpty()) {
                g.pose().pushPose();
                g.pose().translate(x + 1, ry, 0);
                g.pose().scale(0.85f, 0.85f, 1);
                g.renderFakeItem(icon, 0, 0);
                g.pose().popPose();
            }
            small(g, Component.empty().append(state.getBlock().getName()), x + 17, ry + 1, TEXT, 76);
            small(g, where(depot), x + 17, ry + 8, MUTED, 76);
            button(g, x + 95, ry, 21, 13, Component.literal(depot.filter(0).isEmpty() && empty(depot) ? "☰" : "✕"), false, true, mouseX, mouseY,
                    List.of(text(empty(depot) ? "chests.learn" : "chests.forget")), b -> send(Op.DEPOT_LEARN, at, 0));
            Depot.Mode mode = depot.mode();
            String key = "mode." + mode.name().toLowerCase(Locale.ROOT);
            button(g, x + 118, ry, 44, 13, text(key), mode != Depot.Mode.OFF, true, mouseX, mouseY,
                    List.of(text(key), text(key + ".hint").copy().withStyle(ChatFormatting.GRAY), text("mode.hint").copy().withStyle(ChatFormatting.DARK_GRAY)),
                    b -> send(Op.DEPOT_MODE, at, mode.ordinal() + (b == GLFW.GLFW_MOUSE_BUTTON_RIGHT ? -1 : 1)));
            for (int s = 0; s < Cell.LIST; s++) {
                ghost(g, x + s * 18, ry + 15, Op.DEPOT_FILTER, at, s, depot.filter(s), mouseX, mouseY);
            }
        }
        if (depots.size() > ROWS) {
            int h = ROWS * ROW_H - 3;
            int size = Math.max(8, h * ROWS / depots.size());
            int top = y + (h - size) * scroll / (depots.size() - ROWS);
            g.fill(x + SIDE_W + 2, y, x + SIDE_W + 5, y + h, DARK);
            g.fill(x + SIDE_W + 2, top, x + SIDE_W + 5, top + size, GOLD);
        }
    }

    private static boolean empty(Depot depot) {
        for (int i = 0; i < Cell.LIST; i++) {
            if (!depot.filter(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** Lage von vorne gesehen, damit man die Kiste wiederfindet. */
    private Component where(Depot depot) {
        int key = nest.keyOf(depot.pos);
        int dx = Cell.keyX(key);
        int dy = Cell.keyY(key);
        int depth = depot.pos.subtract(nest.getBlockPos()).get(nest.facing().getAxis()) * nest.facing().getAxisDirection().getStep();
        String side = depth < 0 ? "where.behind" : depth > 0 ? "where.front" : dx < nest.left() ? "where.left" : dx > nest.right() ? "where.right"
                : dy > nest.top() ? "where.above" : "where.below";
        return text(side, dx, dy);
    }

    // ---------------------------------------------------------------- Königin

    private void queenTab(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int x = leftPos + SIDE_X;
        int y = topPos + TOP;
        Queen queen = nest.queen();
        if (queen == null) {
            g.drawString(font, text("queen.none"), x + 1, y + 1, GOLD, false);
            int next = paragraph(g, text(nest.luring() ? "queen.coming" : "queen.lure"), x + 1, y + 14, SIDE_W - 2, TEXT);
            if (!nest.luring()) {
                paragraph(g, text("queen.lures"), x + 1, next + 3, SIDE_W - 2, MUTED);
            }
            return;
        }
        Queen mate = nest.mate();
        genes(g, x, y, text("queen"), queen, nest.items().getStackInSlot(NestBlockEntity.QUEEN), partialTick);
        genes(g, x + 83, y, text("mate"), mate, nest.items().getStackInSlot(NestBlockEntity.MATE), partialTick);
        if (mate == null) {
            paragraph(g, text(nest.luring() ? "queen.coming" : "mate.none"), x + 84, y + 12, 77, MUTED);
        }
        boolean flying = nest.flightSeconds() > 0;
        int price = nest.flightJelly();
        List<Component> tip = new ArrayList<>(List.of(text("flight"), text("flight.hint").copy().withStyle(ChatFormatting.GRAY)));
        if (mate != null) {
            prices(tip, List.of(), price);
            tip.add(text("flight.ants", AntMath.FLIGHT_ANTS).copy().withStyle(nest.ants() >= AntMath.FLIGHT_ANTS ? ChatFormatting.GREEN : ChatFormatting.RED));
        }
        boolean ready = mate != null && !flying && nest.jelly() >= price && nest.ants() >= AntMath.FLIGHT_ANTS;
        button(g, x, topPos + BUTTON_Y, 107, 17, flying ? text("flight.running", nest.flightSeconds()) : text("flight"), ready || flying, ready, mouseX, mouseY, tip,
                b -> send(Op.FLIGHT, 0, 0));
        button(g, x + 110, topPos + BUTTON_Y, 52, 17, text("swap"), false, mate != null && !flying, mouseX, mouseY, List.of(text("swap.hint")),
                b -> send(Op.SWAP_QUEENS, 0, 0));
    }

    private void genes(GuiGraphics g, int x, int y, Component title, @Nullable Queen queen, ItemStack stack, float partialTick) {
        g.fill(x - 1, y - 1, x + 80, y + 90, PANEL);
        small(g, title, x + 1, y + 1, GOLD, 77);
        if (queen == null) {
            return;
        }
        portrait(g, queen, x + 42, y + 21, partialTick);
        small(g, QueenItem.speciesName(queen), x + 1, y + 34, TEXT, 77);
        spots.add(new Spot(x, y, 79, 41, b -> { }, getTooltipFromItem(minecraft, stack)));
        for (int i = 0; i < Queen.GENES.length; i++) {
            int gene = queen.gene(i);
            int gy = y + 43 + i * 12;
            small(g, text("gene." + Queen.GENES[i]), x + 1, gy, MUTED, 60);
            String value = String.valueOf(gene);
            small(g, Component.literal(value), x + 78 - font.width(value) * 0.75f, gy, gene >= AntMath.MAX_GENE ? GOOD : TEXT);
            for (int k = 0; k < AntMath.MAX_GENE; k++) {
                g.fill(x + 1 + k * 8, gy + 7, x + 8 + k * 8, gy + 9, k < gene ? gene >= AntMath.MAX_GENE ? GOOD : GOLD : DARK);
            }
            spots.add(new Spot(x, gy, 79, 11, b -> { }, List.of(text("gene." + Queen.GENES[i] + ".hint"))));
        }
    }

    private void portrait(GuiGraphics g, Queen queen, int x, int y, float partialTick) {
        float time = minecraft.level.getGameTime() % 24000 + partialTick;
        g.flush();
        g.pose().pushPose();
        g.pose().translate(x, y, 100);
        g.pose().scale(7.5f, -7.5f, 7.5f);
        g.pose().mulPose(Axis.XP.rotationDegrees(-28));
        g.pose().mulPose(Axis.ZP.rotationDegrees(8 * Mth.sin(time * 0.04f)));
        Lighting.setupForFlatItems();
        var out = g.bufferSource().getBuffer(RenderType.entityCutout(ATLAS));
        AntModel.queen(g.pose().last(), out, LightTexture.FULL_BRIGHT, AntModel.body(queen), AntModel.belly(queen), Mth.sin(time * 0.08f), 0.6f);
        if (queen.empress()) {
            AntModel.crown(g.pose().last(), out, LightTexture.FULL_BRIGHT);
        }
        g.flush();
        Lighting.setupFor3DItems();
        g.pose().popPose();
    }

    // ---------------------------------------------------------------- Bedienung

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = spots.size() - 1; i >= 0; i--) {
            Spot spot = spots.get(i);
            if (spot.holds(mouseX, mouseY)) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
                spot.click.run(button);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (tab == Tab.CHESTS && mouseX >= leftPos + SIDE_X && mouseY >= topPos + TOP && mouseY < topPos + NestMenu.INVENTORY_Y) {
            scroll -= (int) Math.signum(scrollY);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 9, 4, TEXT, false);
        Component ants = text("header", number(nest.ants()), number(nest.maxAnts()), nest.level());
        g.drawString(font, ants, imageWidth - 9 - font.width(ants), 4, MUTED, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        RenderSystem.enableDepthTest();
        renderTooltip(g, mouseX, mouseY);
        if (hoveredSlot != null && hoveredSlot.hasItem()) {
            return;
        }
        for (Ghost ghost : ghosts) {
            if (!ghost.item.isEmpty() && mouseX >= ghost.x && mouseY >= ghost.y && mouseX < ghost.x + 17 && mouseY < ghost.y + 18) {
                g.renderTooltip(font, ghost.item, mouseX, mouseY);
                return;
            }
        }
        if (hoveredSlot != null && hoveredSlot.index < NestBlockEntity.SLOTS && menu.getCarried().isEmpty()) {
            int i = hoveredSlot.index;
            String key = i < NestBlockEntity.INPUTS ? "input" : i < NestBlockEntity.QUEEN ? "output" : i == NestBlockEntity.QUEEN ? "queen" : i == NestBlockEntity.MATE ? "mate" : "food";
            tip(g, List.of(text("slot." + key)), mouseX, mouseY);
            return;
        }
        for (int i = spots.size() - 1; i >= 0; i--) {
            Spot spot = spots.get(i);
            if (spot.holds(mouseX, mouseY)) {
                if (spot.tip != null) {
                    tip(g, spot.tip, mouseX, mouseY);
                }
                return;
            }
        }
    }

    private void tip(GuiGraphics g, List<Component> lines, int mouseX, int mouseY) {
        List<FormattedCharSequence> split = new ArrayList<>();
        lines.forEach(line -> split.addAll(Language.getInstance().getVisualOrder(new ArrayList<>(font.getSplitter().splitLines(line, 210, net.minecraft.network.chat.Style.EMPTY)))));
        g.renderTooltip(font, split, mouseX, mouseY);
    }

    // ---------------------------------------------------------------- Für JEI

    public List<Rect2i> ghostAreas() {
        return ghosts.stream().map(ghost -> new Rect2i(ghost.x + 1, ghost.y + 1, 16, 16)).toList();
    }

    public void dropOnGhost(int index, ItemStack stack) {
        if (index < ghosts.size()) {
            Ghost ghost = ghosts.get(index);
            send(ghost.op, ghost.target, ghost.slot, stack.copyWithCount(1));
        }
    }

    @Nullable
    public ItemStack itemUnderMouse(double x, double y) {
        for (Ghost ghost : ghosts) {
            if (x >= ghost.x && y >= ghost.y && x < ghost.x + 17 && y < ghost.y + 18) {
                return ghost.item;
            }
        }
        return null;
    }

    /** Die Werkkammer, die gerade offen ist, dorthin gehen Rezepte aus JEI. Sonst die erste, die noch frei ist. */
    public static int craftCell(NestMenu menu) {
        if (net.minecraft.client.Minecraft.getInstance().screen instanceof NestScreen screen && screen.menu == menu) {
            return screen.chosenCraftCell();
        }
        // Während JEI offen ist, ist unser Bildschirm nur im Hintergrund.
        return last == null || last.menu != menu ? -1 : last.chosenCraftCell();
    }

    @Nullable
    private static NestScreen last;

    @Override
    protected void init() {
        super.init();
        last = this;
    }

    @Override
    public void onClose() {
        last = null;
        super.onClose();
    }

    private int chosenCraftCell() {
        Cell cell = nest.cell(selected);
        if (cell != null && cell.chamber == Chamber.CRAFT) {
            return selected;
        }
        for (Cell other : nest.cells()) {
            if (other.chamber == Chamber.CRAFT && other.result().isEmpty()) {
                return other.key();
            }
        }
        return -1;
    }

    // ---------------------------------------------------------------- Zahlen

    private static String decimal(double value) {
        if (value >= 10_000) {
            return number(value);
        }
        return String.format(Locale.GERMANY, value >= 100 || Math.abs(value - Math.rint(value)) < 0.05 ? "%.0f" : "%.1f", value);
    }

    private static String number(double value) {
        String[] units = {"", " k", " M", " G", " T"};
        int unit = 0;
        while (value >= 10_000 && unit < units.length - 1) {
            value /= 1000;
            unit++;
        }
        return unit == 0 ? String.format(Locale.GERMANY, "%.0f", value) : String.format(Locale.GERMANY, value >= 100 ? "%.0f" : "%.1f", value) + units[unit];
    }
}
