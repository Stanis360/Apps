package io.github.stanis360.atomwerk.client;

import io.github.stanis360.atomwerk.Element;
import io.github.stanis360.atomwerk.machine.Catcher;
import io.github.stanis360.atomwerk.machine.Fuser;
import io.github.stanis360.atomwerk.machine.Output;
import io.github.stanis360.atomwerk.machine.PanelMenu;
import io.github.stanis360.atomwerk.machine.Power;
import io.github.stanis360.atomwerk.machine.Splitter;
import io.github.stanis360.atomwerk.recipe.Book;
import io.github.stanis360.atomwerk.recipe.CatchRecipe;
import io.github.stanis360.atomwerk.recipe.FuseRecipe;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.crafting.RecipeHolder;

/** Ein Menü für Spalter, Fänger und Fügekammer. */
public final class PanelScreen extends AbstractContainerScreen<PanelMenu> {
    private static final int COLUMNS = 8;
    private static final int ROWS = 3;
    private record Spot(int x, int y, int w, int h, int button, List<Component> tip) {
        boolean has(double mx, double my) {
            return mx >= x && my >= y && mx < x + w && my < y + h;
        }
    }

    private final List<Spot> spots = new ArrayList<>();
    private int scroll;

    public PanelScreen(PanelMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 200;
        imageHeight = 214;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
        for (Spot spot : spots) {
            if (spot.has(mouseX - leftPos, mouseY - topPos) && !spot.tip.isEmpty()) {
                g.renderComponentTooltip(font, spot.tip, mouseX, mouseY);
            }
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        spots.clear();
        g.pose().pushPose();
        g.pose().translate(leftPos, topPos, 0);
        Look.box(g, 0, 0, imageWidth, imageHeight, Look.PANEL, Look.LIGHT, Look.DARK);
        g.fill(2, 2, imageWidth - 2, 4, Look.ACCENT);
        for (Slot slot : menu.slots) {
            Look.well(g, slot.x - 1, slot.y - 1, 18, 18);
        }
        switch (menu.panel) {
            case Splitter splitter -> splitter(g, splitter);
            case Catcher catcher -> catcher(g, catcher);
            case Fuser fuser -> fuser(g, fuser, mouseX - leftPos, mouseY - topPos);
            default -> {}
        }
        g.pose().popPose();
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 12, 9, Look.TEXT, false);
    }

    private void status(GuiGraphics g, Component text, int color, int y, int width) {
        g.fill(12, y, 16, y + 8, 0xFF000000 | color);
        Look.fit(g, text, 20, y, width, Look.TEXT);
    }

    private void power(GuiGraphics g, Power power, int use, int x, int y, int h) {
        Look.well(g, x, y, 10, h);
        int full = Math.round((h - 2) * power.getEnergyStored() / (float) power.getMaxEnergyStored());
        g.fill(x + 1, y + h - 1 - full, x + 9, y + h - 1, 0xFFE2554C);
        spots.add(new Spot(x, y, 10, h, -1, List.of(Component.translatable("gui.atomwerk.power", Look.number(power.getEnergyStored()), Look.number(power.getMaxEnergyStored()), use))));
    }

    private void splitter(GuiGraphics g, Splitter splitter) {
        power(g, splitter.power, splitter.use(), 36, 29, 54);
        spots.add(new Spot(13, 65, 18, 18, -1, splitter.slots().getStackInSlot(1).isEmpty() ? List.of(Component.translatable("gui.atomwerk.speed")) : List.of()));
        int total = 0;
        for (int n : splitter.shownAmounts) {
            total += n;
        }
        Component inside = Component.translatable("gui.atomwerk.ring").append(" " + Look.number(total) + " / " + Look.number(splitter.shownCapacity));
        g.drawString(font, inside, 186 - font.width(inside), 9, Look.SOFT, false);
        int most = 1;
        for (int n : splitter.shownAmounts) {
            most = Math.max(most, n);
        }
        for (Element e : Element.ALL) {
            int x = 54 + e.ordinal() % 7 * 19;
            int y = 26 + e.ordinal() / 7 * 24;
            int n = splitter.shownAmounts[e.ordinal()];
            boolean wanted = (splitter.shownWanted >> e.ordinal() & 1) != 0;
            Look.chip(g, e, x, y, n > 0 || wanted);
            if (wanted) {
                g.renderOutline(x - 1, y - 1, 18, 18, Look.ACCENT);
            }
            Look.bar(g, x, y + 18, 16, 2, n / (double) most, 0xFF000000 | e.color);
            spots.add(new Spot(x, y, 16, 21, -1, List.of(e.label(), Component.literal(Look.number(n)).withColor(0x9FB4C0),
                    Component.translatable(wanted ? "gui.atomwerk.wanted" : "gui.atomwerk.returns").withColor(wanted ? 0x26BEB4 : 0xF0963C))));
        }
        boolean again = splitter.status() == io.github.stanis360.atomwerk.machine.Status.RUNS && splitter.recycles();
        status(g, again ? Component.translatable("gui.atomwerk.recycle") : splitter.status().text(), splitter.status().color, 103, 166);
        Look.bar(g, 12, 117, 174, 4, splitter.progress(), Look.ACCENT);
    }

    private void limit(GuiGraphics g, Output output, int y) {
        g.drawString(font, Component.translatable("gui.atomwerk.limit"), 12, y + 2, Look.SOFT, false);
        int x = 62;
        for (int i = 0; i < 2; i++) {
            int bx = x + i * 52;
            Look.box(g, bx, y, 12, 12, 0xFF3A4B58, Look.LIGHT, Look.DARK);
            g.drawString(font, i == 0 ? "-" : "+", bx + 4, y + 2, Look.TEXT, false);
            spots.add(new Spot(bx, y, 12, 12, i, List.of()));
        }
        Look.well(g, x + 12, y, 40, 12);
        Component value = output.limit() == 0 ? Component.translatable("gui.atomwerk.limit.none") : Component.literal(Look.number(output.limit()));
        g.drawString(font, value, x + 32 - font.width(value) / 2, y + 2, Look.TEXT, false);
        spots.add(new Spot(x + 12, y, 40, 12, -1, List.of(Component.translatable("gui.atomwerk.limit.hint"))));
        Component stock = output.stored() < 0 ? Component.translatable("gui.atomwerk.no_container") : Component.literal(Look.number(output.stored()));
        Look.fit(g, stock, 130, y + 2, 36, Look.SOFT);
        if (output.stored() >= 0) {
            spots.add(new Spot(130, y, 36, 12, -1, List.of(Component.translatable("gui.atomwerk.stored", output.stored()))));
        }
    }

    private void catcher(GuiGraphics g, Catcher catcher) {
        List<CatchRecipe> all = Book.catching(minecraft.level);
        for (int i = 0; i < all.size(); i++) {
            CatchRecipe recipe = all.get(i);
            int x = 14 + i % 9 * 19;
            int y = 26 + i / 9 * 20;
            boolean on = recipe.element() == catcher.element();
            Look.chip(g, recipe.element(), x, y, on || catcher.element() == null);
            if (on) {
                g.renderOutline(x - 1, y - 1, 18, 18, Look.ACCENT);
            }
            spots.add(new Spot(x, y, 16, 16, 1000 + i, List.of(recipe.element().label(), recipe.result().getHoverName().copy().withColor(0x26BEB4))));
        }
        limit(g, catcher, 92);
        status(g, catcher.element() == null ? Component.translatable("gui.atomwerk.choose") : catcher.status().text(), catcher.status().color, 112, 166);
    }

    private void fuser(GuiGraphics g, Fuser fuser, int mouseX, int mouseY) {
        List<RecipeHolder<FuseRecipe>> all = Book.fusing(minecraft.level, fuser.core());
        int rows = (all.size() + COLUMNS - 1) / COLUMNS;
        scroll = Math.clamp(scroll, 0, Math.max(0, rows - ROWS));
        Look.well(g, 11, 21, COLUMNS * 18 + 2, ROWS * 18 + 2);
        for (int i = scroll * COLUMNS; i < Math.min(all.size(), (scroll + ROWS) * COLUMNS); i++) {
            RecipeHolder<FuseRecipe> recipe = all.get(i);
            int x = 12 + i % COLUMNS * 18;
            int y = 22 + (i / COLUMNS - scroll) * 18;
            if (recipe.id().equals(fuser.choice())) {
                g.fill(x, y, x + 18, y + 18, Look.ACCENT);
            } else if (mouseX >= x && mouseY >= y && mouseX < x + 18 && mouseY < y + 18) {
                g.fill(x, y, x + 18, y + 18, 0xFF3A4B58);
            }
            g.renderItem(recipe.value().result(), x + 1, y + 1);
            List<Component> tip = new ArrayList<>();
            tip.add(recipe.value().result().getHoverName());
            recipe.value().atoms().map().forEach((e, n) -> tip.add(Component.literal(n + " ").append(e.label()).withColor(0x9FB4C0)));
            spots.add(new Spot(x, y, 18, 18, 1000 + i, tip));
        }
        if (rows > ROWS) {
            int h = ROWS * 18;
            g.fill(158, 22, 161, 22 + h, Look.DARK);
            g.fill(158, 22 + h * scroll / rows, 161, 22 + h * (scroll + ROWS) / rows, Look.ACCENT);
        }
        power(g, fuser.power, fuser.use(), 173, 44, 44);
        spots.add(new Spot(169, 23, 18, 18, -1, fuser.slots().getStackInSlot(1).isEmpty() ? List.of(Component.translatable("gui.atomwerk.speed")) : List.of()));
        FuseRecipe recipe = fuser.recipe();
        if (recipe != null) {
            int i = 0;
            for (Map.Entry<Element, Integer> need : recipe.atoms().map().entrySet()) {
                int x = 12 + i++ * 20;
                int have = fuser.held(need.getKey());
                Look.chip(g, need.getKey(), x, 79, have >= need.getValue());
                Look.bar(g, x, 96, 16, 2, have / (double) need.getValue(), Look.ACCENT);
                spots.add(new Spot(x, 79, 16, 19, -1, List.of(need.getKey().label(), Component.translatable("gui.atomwerk.amount", have, need.getValue()))));
            }
        }
        limit(g, fuser, 101);
        status(g, recipe == null ? Component.translatable("gui.atomwerk.choose_fuse") : fuser.status().text(), fuser.status().color, 116, 130);
        Look.bar(g, 12, 126, 174, 2, fuser.progress(), Look.ACCENT);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        scroll -= (int) Math.signum(dy);
        return true;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        for (Spot spot : spots) {
            if (spot.button >= 0 && spot.has(x - leftPos, y - topPos)) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, spot.button);
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
                return true;
            }
        }
        return super.mouseClicked(x, y, button);
    }
}
