package io.github.stanis360.schleimlabor.client;

import io.github.stanis360.schleimlabor.Content;
import io.github.stanis360.schleimlabor.LabConfig;
import io.github.stanis360.schleimlabor.block.JarBlockEntity;
import io.github.stanis360.schleimlabor.block.Pile;
import io.github.stanis360.schleimlabor.block.SideMode;
import io.github.stanis360.schleimlabor.item.SampleItem;
import io.github.stanis360.schleimlabor.logic.Genes;
import io.github.stanis360.schleimlabor.logic.SlimeMath;
import io.github.stanis360.schleimlabor.logic.Species;
import io.github.stanis360.schleimlabor.menu.JarMenu;
import io.github.stanis360.schleimlabor.net.JarAction;
import io.github.stanis360.schleimlabor.net.JarAction.Op;
import io.github.stanis360.schleimlabor.work.Work;
import io.github.stanis360.schleimlabor.work.Works;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

public final class JarScreen extends LabScreen<JarMenu> {
    private static final int LIST_X = 181;
    private static final int LIST_Y = 56;
    private static final int COLUMNS = 5;
    private static final int ROWS = 9;
    private static final int[] MODE_COLOR = {0, 0xFF8EE05A, 0xFF5BB8FF, 0xFFFFB347, 0xFF4A5F5B};

    private final JarBlockEntity jar;
    private EditBox search;
    private int scroll;
    private boolean dragging;
    private Species listed;
    private String filter = "";
    private List<Work> works = List.of();
    private List<Work> source = List.of();

    public JarScreen(JarMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        jar = menu.jar;
        imageWidth = JarMenu.WIDTH;
        imageHeight = JarMenu.HEIGHT;
    }

    @Override
    protected void init() {
        super.init();
        search = new EditBox(font, leftPos + LIST_X + 3, topPos + 22, 100, 10, text("search"));
        search.setBordered(false);
        search.setHint(text("search").copy().withStyle(ChatFormatting.DARK_GRAY));
        search.setMaxLength(40);
        search.setValue(filter);
        search.setResponder(value -> scroll = 0);
        addRenderableWidget(search);
    }

    private void send(Op op, int index, int value) {
        send(op, index, value, JarAction.NONE);
    }

    private void send(Op op, int index, int value, ResourceLocation work) {
        PacketDistributor.sendToServer(new JarAction(menu.containerId, op, index, value, work));
    }

    private static int mode(int button) {
        return hasShiftDown() ? 2 : button;
    }

    // ---------------------------------------------------------------- Zeichnen

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        spots.clear();
        Species species = jar.species();
        Component heading = jar.slime().isEmpty() ? title : jar.slime().getHoverName();
        frame(g, heading, species == null ? GOO : 0xFF000000 | species.body);
        playerSlots(g, 0);
        slime(g, species, partialTick);
        stores(g, mouseX, mouseY);
        status(g);
        sides(g, mouseX, mouseY);
        if (species != null) {
            genes(g, mouseX, mouseY);
        }
        orders(g, species, mouseX, mouseY);
    }

    private void slime(GuiGraphics g, Species species, float partialTick) {
        int x = leftPos + 9;
        int y = topPos + 21;
        inset(g, x, y, 54, 58, EDGE);
        g.fillGradient(x, y, x + 54, y + 58, 0xFF17302E, 0xFF24514A);
        g.fill(x + 3, y + 3, x + 4, y + 40, 0x40FFFFFF);
        float beat = jar.age + partialTick;
        List<Component> tip = new ArrayList<>();
        ItemStack item = jar.slime();
        if (species != null) {
            boolean busy = jar.status() == JarBlockEntity.Status.WORKING;
            portrait(g, species, x + 27, y + 48, 20 + jar.genes().size() * 2.4f, 24, beat, busy, ItemStack.EMPTY);
            tip.addAll(getTooltipFromItem(minecraft, item));
            tip.add(text("slime.take").copy().withStyle(ChatFormatting.DARK_GRAY));
        } else if (item.getItem() instanceof SampleItem sample) {
            portrait(g, sample.species, x + 27, y + 44, 6 + 14 * jar.hatching(), 24, beat, false, ItemStack.EMPTY);
            bar(g, x + 5, y + 51, 44, 3, jar.hatching(), GOO);
            tip.add(text("status.hatching", Math.round(jar.hatching() * 100)));
        } else {
            g.pose().pushPose();
            g.pose().translate(x + 15, y + 17, 0);
            g.pose().scale(1.5f, 1.5f, 1);
            g.renderFakeItem(new ItemStack(Content.DISH.get()), 0, 0);
            g.pose().popPose();
            tip.add(text("slime.empty"));
            tip.add(gray(text("slime.empty.how")));
        }
        spots.add(new Spot(x, y, 54, 58, b -> send(Op.SLIME, 0, 0), tip, item, FluidStack.EMPTY));
    }

    private void bar(GuiGraphics g, int x, int y, int w, int h, float part, int color) {
        g.fill(x, y, x + w, y + h, 0xFF06100F);
        g.fill(x, y, x + Math.round(w * Math.clamp(part, 0f, 1f)), y + h, color);
    }

    private void genes(GuiGraphics g, int mouseX, int mouseY) {
        Genes genes = jar.genes();
        int[] values = {genes.tempo(), genes.yield(), genes.thrift()};
        String[] names = {"tempo", "yield", "thrift"};
        int[] colors = {0xFFFFB347, 0xFF8EE05A, 0xFF5BB8FF};
        for (int i = 0; i < 3; i++) {
            int x = leftPos + 9;
            int y = topPos + 83 + i * 10;
            small(g, text("gene." + names[i]), x, y, MUTED, 40);
            String number = Integer.toString(values[i]);
            small(g, Component.literal(number), x + 54 - font.width(number) * 0.75f, y, values[i] == Genes.BEST ? GOLD : TEXT, 20);
            for (int k = 0; k < Genes.BEST; k++) {
                int px = x + k * 54 / 10;
                g.fill(px, y + 7, px + 4, y + 8, k < values[i] ? colors[i] : 0xFF0B1716);
            }
            Component detail = switch (i) {
                case 0 -> text("gene.tempo.tip", decimal(SlimeMath.speed(jar.species(), genes, false)));
                case 1 -> text("gene.yield.tip", Math.round(SlimeMath.bonus(genes) * LabConfig.BONUS.get() * 100));
                default -> text("gene.thrift.tip", SlimeMath.snack(genes) / 20);
            };
            spots.add(new Spot(x, y - 1, 54, 10, null, List.of(text("gene." + names[i]).copy().append(" " + values[i] + "/10"), gray(detail)), ItemStack.EMPTY, FluidStack.EMPTY));
        }
        int size = genes.size();
        boolean top = size >= SlimeMath.MAX_SIZE;
        boolean payable = !top && jar.canPay(minecraft.player);
        List<Component> tip = new ArrayList<>();
        tip.add(text("size", Component.translatable("size.schleimlabor." + size), size));
        if (top) {
            tip.add(gray(text("grow.top")));
        } else {
            tip.add(gray(text("grow.gain")));
            tip.add(cost(jar.growGel(), Content.GEL.toStack(), minecraft.player.getInventory().countItem(Content.GEL.get()) + jar.gel().count()));
            if (jar.growPlastic() > 0) {
                tip.add(cost(jar.growPlastic(), Content.PLASTIC.toStack(), minecraft.player.getInventory().countItem(Content.PLASTIC.get())));
            }
            tip.add(text("grow.where").copy().withStyle(ChatFormatting.DARK_GRAY));
        }
        button(g, leftPos + 8, topPos + 114, 56, 14, top ? text("grow.done") : text("grow"), payable, payable, mouseX, mouseY, tip, b -> send(Op.GROW, 0, 0));
    }

    private static String decimal(double value) {
        return value >= 100 ? Long.toString(Math.round(value)) : String.format(Locale.GERMANY, "%.1f", value);
    }

    private static Component cost(int needed, ItemStack what, int have) {
        return Component.literal(needed + "× ").append(what.getHoverName()).withStyle(have >= needed ? ChatFormatting.GREEN : ChatFormatting.RED);
    }

    private void stores(GuiGraphics g, int mouseX, int mouseY) {
        int x = leftPos + 71;
        int y = topPos + 21;
        Work order = jar.order() == null ? null : jar.current();
        for (int i = 0; i < JarBlockEntity.INPUTS; i++) {
            int slot = i;
            Pile pile = jar.input(i);
            ItemStack ghost = order != null && i < order.items().size() ? sample(order.items().get(i)) : ItemStack.EMPTY;
            pile(g, pile, ghost, x, y + i * 19, mouseX, mouseY, text("input"), b -> send(Op.INPUT, slot, mode(b) % 2), EDGE);
        }
        for (int i = 0; i < JarBlockEntity.TANKS; i++) {
            tank(g, jar.tank(i), i, x + 21 + i * 15, y, 12, 54, order != null && i < order.fluids().size() ? order.fluids().get(i) : null);
        }
        arrow(g, x + 53, y + 19);
        pile(g, jar.output(), ItemStack.EMPTY, x + 83, y, mouseX, mouseY, text("output"), b -> send(Op.OUTPUT, 0, mode(b)), GOLD);
        tank(g, jar.outputFluid(), JarBlockEntity.TANKS, x + 85, y + 21, 12, 33, null);
        // Nährgel
        pile(g, jar.gel(), Content.GEL.toStack(), x, y + 62, mouseX, mouseY, text("gel"), b -> send(Op.GEL, 0, mode(b) % 2), jar.isFed() ? GOO : EDGE);
    }

    private static ItemStack sample(SizedIngredient ingredient) {
        ItemStack[] items = ingredient.getItems();
        return items.length == 0 ? ItemStack.EMPTY : items[(int) (System.currentTimeMillis() / 1000 % items.length)];
    }

    private void pile(GuiGraphics g, Pile pile, ItemStack ghost, int x, int y, int mouseX, int mouseY, Component name, Click click, int edge) {
        inset(g, x, y, 16, 16, edge);
        List<Component> tip = new ArrayList<>();
        if (pile.isEmpty()) {
            if (!ghost.isEmpty()) {
                g.renderFakeItem(ghost, x, y);
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.fill(x, y, x + 16, y + 16, 0xB00B1716);
                g.pose().popPose();
            }
            tip.add(name);
            if (!ghost.isEmpty()) {
                tip.add(gray(ghost.getHoverName()));
            }
        } else {
            item(g, pile.kind(), pile.count(), x, y);
            tip.addAll(getTooltipFromItem(minecraft, pile.kind()));
            tip.add(text("count", String.format(Locale.GERMANY, "%,d", pile.count())).copy().withStyle(ChatFormatting.AQUA));
        }
        if (mouseX >= x && mouseY >= y && mouseX < x + 16 && mouseY < y + 16) {
            renderSlotHighlight(g, x, y, 0);
        }
        spots.add(new Spot(x, y, 16, 16, click, tip, pile.isEmpty() ? ghost : pile.kind(), FluidStack.EMPTY));
    }

    private void tank(GuiGraphics g, FluidStack fluid, int index, int x, int y, int w, int h, SizedFluidIngredient wanted) {
        inset(g, x, y, w, h, index == JarBlockEntity.TANKS ? GOLD : EDGE);
        Liquid.tank(g, fluid, x, y, w, h, fluid.getAmount() / (float) jar.fluidRoom());
        for (int i = 1; i < h / 9; i++) {
            g.fill(x, y + i * 9, x + (i % 2 == 0 ? 5 : 3), y + i * 9 + 1, 0x60FFFFFF);
        }
        List<Component> tip = new ArrayList<>();
        if (fluid.isEmpty()) {
            tip.add(text(index == JarBlockEntity.TANKS ? "tank.output" : "tank.input"));
            if (wanted != null && wanted.getFluids().length > 0) {
                tip.add(gray(text("tank.wanted", wanted.getFluids()[0].getHoverName())));
            }
        } else {
            tip.add(fluid.getHoverName());
            tip.add(gray(text("tank.amount", String.format(Locale.GERMANY, "%,d", fluid.getAmount()), String.format(Locale.GERMANY, "%,d", jar.fluidRoom()))));
            tip.add(text("tank.dump").copy().withStyle(ChatFormatting.DARK_GRAY));
        }
        spots.add(new Spot(x, y, w, h, b -> send(Op.TANK, index, mode(b)), tip, ItemStack.EMPTY, fluid));
    }

    /** Ein Pfeil aus Schleim, der sich füllt. */
    private void arrow(GuiGraphics g, int x, int y) {
        for (int pass = 0; pass < 2; pass++) {
            int w = pass == 0 ? 24 : Math.round(24 * jar.shownProgress);
            int color = pass == 0 ? 0xFF0B1716 : GOO;
            for (int i = 0; i < w; i++) {
                int half = i < 14 ? 2 + (i * 5 % 7 == 0 ? 1 : 0) : 24 - i > 8 ? 8 : 24 - i;
                g.fill(x + i, y + 8 - half, x + i + 1, y + 8 + half, color);
            }
        }
    }

    private void status(GuiGraphics g) {
        int x = leftPos + 91;
        int y = topPos + 83;
        JarBlockEntity.Status status = jar.status();
        Component line = status == JarBlockEntity.Status.HATCHING ? text("status.hatching", Math.round(jar.hatching() * 100)) : text("status." + status.name().toLowerCase(Locale.ROOT));
        int color = switch (status) {
            case WORKING, HATCHING -> GOO;
            case FULL -> BAD;
            default -> MUTED;
        };
        small(g, line, x, y, color, 80);
        Species species = jar.species();
        Work work = jar.current();
        if (species != null && work != null && status == JarBlockEntity.Status.WORKING) {
            double perMinute = 1200 * SlimeMath.speed(species, jar.genes(), jar.isFed()) * LabConfig.SPEED.get() / work.time();
            boolean liquid = work.result().isEmpty();
            double amount = perMinute * (work.spreads() ? 1 : liquid ? work.resultFluid().getAmount() : work.result().getCount())
                    * (work.bonus() ? 1 + SlimeMath.bonus(jar.genes()) * LabConfig.BONUS.get() : 1);
            small(g, text(work.spreads() ? "rate.garden" : liquid ? "rate.fluid" : "rate", brief(Math.round(amount))), x, y + 8, TEXT, 80);
        } else if (species != null) {
            small(g, jar.isFed() ? text("fed") : text("not_fed"), x, y + 8, jar.isFed() ? GOO : MUTED, 80);
        }
    }

    // ---------------------------------------------------------------- Seiten

    private void sides(GuiGraphics g, int mouseX, int mouseY) {
        small(g, text("sides"), leftPos + 71, topPos + 104, MUTED, 100);
        for (Direction side : Direction.values()) {
            int x = leftPos + 71 + side.get3DDataValue() * 17;
            int y = topPos + 112;
            SideMode mode = jar.side(side);
            SideMode effective = jar.effective(side);
            Block block = minecraft.level.getBlockState(jar.getBlockPos().relative(side)).getBlock();
            inset(g, x, y, 14, 14, MODE_COLOR[effective.ordinal()]);
            ItemStack icon = new ItemStack(block);
            if (!icon.isEmpty()) {
                g.pose().pushPose();
                g.pose().translate(x + 1, y + 1, 0);
                g.pose().scale(0.75f, 0.75f, 1);
                g.renderFakeItem(icon, 0, 0);
                g.pose().popPose();
            }
            if (mode != SideMode.AUTO) {
                g.fill(x + 11, y, x + 14, y + 3, 0xFFFFFFFF);
            }
            Component name = Component.translatable("side.schleimlabor." + side.getName());
            Component what = text("mode." + effective.id());
            spots.add(new Spot(x, y, 14, 14, b -> send(Op.SIDE, side.get3DDataValue(), b), List.of(
                    name.copy().append(": ").append(block.getName()),
                    (mode == SideMode.AUTO ? text("mode.auto", what) : what).copy().withStyle(ChatFormatting.GREEN),
                    text("mode.click").copy().withStyle(ChatFormatting.DARK_GRAY)), ItemStack.EMPTY, FluidStack.EMPTY));
            if (mouseX >= x && mouseY >= y && mouseX < x + 14 && mouseY < y + 14) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.renderOutline(x - 1, y - 1, 16, 16, 0xFFFFFFFF);
                g.pose().popPose();
            }
        }
    }

    // ---------------------------------------------------------------- Aufträge

    private void refresh(Species species) {
        String now = search.getValue().trim().toLowerCase(Locale.ROOT);
        List<Work> all = species == null ? List.of() : Works.of(minecraft.level, species).all;
        if (listed != species || !filter.equals(now) || source != all) {
            listed = species;
            filter = now;
            source = all;
            works = now.isEmpty() ? all : all.stream().filter(work -> name(work).getString().toLowerCase(Locale.ROOT).contains(now)
                    || work.items().stream().anyMatch(i -> i.getItems().length > 0 && i.getItems()[0].getHoverName().getString().toLowerCase(Locale.ROOT).contains(now))).toList();
        }
        scroll = Math.clamp(scroll, 0, maxScroll());
    }

    private int maxScroll() {
        return Math.max(0, (works.size() + COLUMNS - 1) / COLUMNS - ROWS);
    }

    private static Component name(Work work) {
        return work.spreads() ? text("garden") : work.result().isEmpty() ? work.resultFluid().getHoverName() : work.result().getHoverName();
    }

    private void orders(GuiGraphics g, Species species, int mouseX, int mouseY) {
        refresh(species);
        int x = leftPos + LIST_X;
        inset(g, x, topPos + 20, 106, 12, search.isFocused() ? GOO : EDGE);
        // Der Auftrag selbst
        int y = topPos + 36;
        inset(g, x, y, 106, 16, jar.order() == null ? EDGE : GOLD);
        Work order = jar.order() == null ? null : jar.current();
        if (order == null) {
            small(g, text(species == null ? "order.no_slime" : species == Species.KING ? "order.king" : "order.none"), x + 4, y + 5, MUTED, 99);
            spots.add(new Spot(x, y, 106, 16, null, List.of(text("order"), gray(text("order.tip"))), ItemStack.EMPTY, FluidStack.EMPTY));
        } else {
            icon(g, order, x, y);
            small(g, name(order), x + 19, y + 5, TEXT, 76);
            small(g, Component.literal("✕"), x + 97, y + 5, BAD, 10);
            List<Component> tip = describe(order);
            tip.add(text("order.clear").copy().withStyle(ChatFormatting.DARK_GRAY));
            spots.add(new Spot(x, y, 106, 16, b -> send(Op.ORDER, 0, 0, JarAction.NONE), tip, order.result(), order.resultFluid()));
        }
        y = topPos + LIST_Y;
        inset(g, x, y, 106, ROWS * 18 - 1, EDGE);
        for (int i = 0; i < ROWS * COLUMNS; i++) {
            int at = scroll * COLUMNS + i;
            if (at >= works.size()) {
                break;
            }
            Work work = works.get(at);
            int cx = x + 2 + i % COLUMNS * 19;
            int cy = y + 1 + i / COLUMNS * 18;
            boolean chosen = work.id().equals(jar.order());
            boolean hover = mouseX >= cx && mouseY >= cy && mouseX < cx + 18 && mouseY < cy + 17;
            g.fill(cx, cy, cx + 18, cy + 17, chosen ? 0xFF4C8A35 : hover ? 0xFF3A6A62 : 0xFF17302E);
            icon(g, work, cx + 1, cy);
            spots.add(new Spot(cx, cy, 18, 17, b -> send(Op.ORDER, 0, 0, work.id()), hover ? describe(work) : null, work.result(), work.resultFluid()));
        }
        int max = maxScroll();
        if (max > 0) {
            int track = ROWS * 18 - 1;
            int knob = Math.max(10, track * ROWS / (max + ROWS));
            int ky = y + (track - knob) * scroll / max;
            g.fill(x + 99, y, x + 106, y + track, 0xFF06100F);
            g.fill(x + 100, ky, x + 105, ky + knob, dragging ? GOO : 0xFF5E9A8D);
        } else if (works.isEmpty() && species != null) {
            small(g, text("order.nothing"), x + 6, y + 8, MUTED, 90);
        }
    }

    private void icon(GuiGraphics g, Work work, int x, int y) {
        if (work.spreads()) {
            g.renderFakeItem(new ItemStack(Items.WHEAT), x, y);
        } else if (work.result().isEmpty()) {
            g.fill(x + 2, y + 2, x + 14, y + 14, DARK);
            Liquid.tank(g, work.resultFluid(), x + 3, y + 3, 10, 10, 1);
        } else {
            item(g, work.result(), work.result().getCount(), x, y);
        }
    }

    private List<Component> describe(Work work) {
        List<Component> lines = new ArrayList<>();
        lines.add(work.result().getCount() > 1 ? Component.literal(work.result().getCount() + "× ").append(name(work)) : name(work));
        for (SizedIngredient ingredient : work.items()) {
            lines.add(gray(Component.literal(ingredient.count() + "× ").append(sample(ingredient).getHoverName())
                    .append(ingredient.getItems().length > 1 ? text("or_similar") : Component.empty())));
        }
        for (SizedFluidIngredient fluid : work.fluids()) {
            if (fluid.getFluids().length > 0) {
                lines.add(gray(Component.literal(fluid.amount() + " mB ").append(fluid.getFluids()[0].getHoverName()).append(work.keepFluids() ? text("kept") : Component.empty())));
            }
        }
        if (work.items().isEmpty() && work.fluids().isEmpty()) {
            lines.add(gray(text("from_nothing")));
        }
        if (work.manual() && work.species() != Species.KING) {
            lines.add(text("manual").copy().withStyle(ChatFormatting.YELLOW));
        }
        return lines;
    }

    // ---------------------------------------------------------------- Eingaben

    private boolean overList(double x, double y) {
        return x >= leftPos + LIST_X && x < leftPos + LIST_X + 106 && y >= topPos + LIST_Y && y < topPos + LIST_Y + ROWS * 18;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (overList(x, y)) {
            scroll = Math.clamp(scroll - (int) Math.signum(dy), 0, maxScroll());
            return true;
        }
        return super.mouseScrolled(x, y, dx, dy);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button == 0 && overList(x, y) && x >= leftPos + LIST_X + 98 && maxScroll() > 0) {
            dragging = true;
            drag(y);
            return true;
        }
        if (search.isFocused() && !search.isMouseOver(x, y)) {
            setFocused(null);
        }
        return super.mouseClicked(x, y, button);
    }

    private void drag(double y) {
        scroll = Math.clamp(Math.round((y - topPos - LIST_Y - 6) / (ROWS * 18 - 12) * maxScroll()), 0, maxScroll());
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (dragging) {
            drag(y);
            return true;
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        dragging = false;
        return super.mouseReleased(x, y, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        // Beim Tippen soll „E“ das Menü nicht schließen.
        if (search.isFocused() && key != GLFW.GLFW_KEY_ESCAPE) {
            return search.keyPressed(key, scan, modifiers) || search.canConsumeInput();
        }
        return super.keyPressed(key, scan, modifiers);
    }
}
