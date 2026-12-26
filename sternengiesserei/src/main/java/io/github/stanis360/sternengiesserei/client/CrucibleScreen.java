package io.github.stanis360.sternengiesserei.client;

import io.github.stanis360.sternengiesserei.Content;
import io.github.stanis360.sternengiesserei.block.CrucibleBlockEntity;
import io.github.stanis360.sternengiesserei.block.Room;
import io.github.stanis360.sternengiesserei.cast.AlloyRecipe;
import io.github.stanis360.sternengiesserei.cast.Melting;
import io.github.stanis360.sternengiesserei.logic.FoundryMath;
import io.github.stanis360.sternengiesserei.logic.Metal;
import io.github.stanis360.sternengiesserei.menu.CrucibleMenu;
import io.github.stanis360.sternengiesserei.net.CrucibleAction;
import io.github.stanis360.sternengiesserei.net.CrucibleAction.Op;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

public final class CrucibleScreen extends AbstractContainerScreen<CrucibleMenu> {
    private static final int DARK = 0xFF0B0E1A;
    private static final int EDGE = 0xFF4A5478;
    private static final int TEXT = 0xFFEAF0FF;
    private static final int MUTED = 0xFF9AA8CC;
    private static final int EMBER = 0xFFFF9A3D;
    private static final int GOOD = 0xFF8EE6A0;
    private static final int BAD = 0xFFFF7D6B;
    private static final int STAR = 0xFFA9E8FF;

    private static final int TANK_X = 9;
    private static final int TANK_Y = 21;
    private static final int TANK_W = 74;
    private static final int TANK_H = 114;
    private static final int LAVA_X = 88;
    private static final int LAVA_W = 12;
    private static final int SIDE_X = 178;
    private static final int SIDE_W = 114;
    private static final int ROW = 16;
    private static final int ROWS = 5;
    private static final int LIST_Y = 134;

    private interface Click {
        void at(int button);
    }

    private record Spot(int x, int y, int w, int h, Click click, @Nullable List<Component> tip) {
        boolean has(double mx, double my) {
            return mx >= x && my >= y && mx < x + w && my < y + h;
        }
    }

    private final CrucibleBlockEntity crucible;
    private final List<Spot> spots = new ArrayList<>();
    private int scroll;

    public CrucibleScreen(CrucibleMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        crucible = menu.crucible;
        imageWidth = CrucibleMenu.WIDTH;
        imageHeight = CrucibleMenu.HEIGHT;
    }

    private static MutableComponent text(String key, Object... args) {
        return Component.translatable("gui.sternengiesserei." + key, args);
    }

    private void send(Op op, int index, ResourceLocation alloy) {
        PacketDistributor.sendToServer(new CrucibleAction(menu.containerId, op, index, alloy));
    }

    private void send(Op op, int index) {
        send(op, index, CrucibleAction.NONE);
    }

    /** Welche Flüssigkeit unter der Maus liegt, für JEI. */
    @Nullable
    public FluidStack fluidUnderMouse(double x, double y) {
        int[] tops = layers();
        for (int i = 0; i < tops.length; i++) {
            int bottom = i == 0 ? TANK_Y + TANK_H : tops[i - 1];
            if (x >= leftPos + TANK_X && x < leftPos + TANK_X + TANK_W && y >= topPos + tops[i] && y < topPos + bottom) {
                return crucible.metals().get(i);
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- Zeichnen

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        spots.clear();
        frame(g);
        tank(g, mouseX, mouseY);
        lava(g);
        for (Slot slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            boolean hot = slot.index < CrucibleBlockEntity.SLOTS;
            g.fill(x - 1, y - 1, x + 17, y + 17, hot ? 0xFF8A5A34 : EDGE);
            g.fill(x, y, x + 16, y + 16, DARK);
        }
        melting(g);
        side(g, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {}

    private void frame(GuiGraphics g) {
        int r = leftPos + imageWidth;
        int b = topPos + imageHeight;
        g.fill(leftPos - 3, topPos - 2, r + 3, b + 2, DARK);
        g.fill(leftPos - 2, topPos - 3, r + 2, b + 3, DARK);
        g.fillGradient(leftPos - 2, topPos - 2, r + 2, b + 2, 0xFF6F7DAF, 0xFF343C5C);
        g.fillGradient(leftPos, topPos, r, b, 0xFF252C48, 0xFF1A1F36);
        g.fillGradient(leftPos, topPos, r, topPos + 15, 0xFF3A446C, 0xFF2B3354);
        g.fill(leftPos, topPos + 15, r, topPos + 16, EMBER);
        // Ein paar Sterne in der Kopfzeile, immer an denselben Stellen.
        for (int i = 0; i < 22; i++) {
            int x = leftPos + 90 + i * 53 % 205;
            int y = topPos + 2 + i * 7 % 11;
            g.fill(x, y, x + 1, y + 1, i % 3 == 0 ? 0xC0FFFFFF : 0x608FA8E8);
        }
        g.drawString(font, title, leftPos + 9, topPos + 4, TEXT, false);
        Room room = crucible.room();
        if (room != null) {
            Component size = text("size", room.width(), room.depth(), room.height());
            small(g, size, leftPos + imageWidth - 9 - font.width(size) * 0.75f, topPos + 5, MUTED, 120);
        }
    }

    private void inset(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, EDGE);
        g.fill(x, y, x + w, y + h, DARK);
    }

    private void small(GuiGraphics g, Component line, float x, float y, int color, int width) {
        float scale = Math.min(0.75f, width / (float) Math.max(1, font.width(line)));
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, line, 0, 0, color, false);
        g.pose().popPose();
    }

    private void button(GuiGraphics g, int x, int y, int w, int h, Component label, boolean on, boolean enabled, int mouseX, int mouseY, List<Component> tip, Click click) {
        boolean hover = enabled && mouseX >= x && mouseY >= y && mouseX < x + w && mouseY < y + h;
        g.fill(x, y, x + w, y + h, hover ? 0xFFFFFFFF : on ? EMBER : EDGE);
        g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, on ? 0xFF7A4420 : 0xFF36406A, on ? 0xFF4E2A16 : 0xFF262D4C);
        float scale = Math.min(1, (w - 6) / (float) Math.max(1, font.width(label)));
        g.pose().pushPose();
        g.pose().translate(x + w / 2f - font.width(label) * scale / 2, y + h / 2f - 4 * scale, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, label, 0, 0, enabled ? TEXT : 0xFF6E7AA0, false);
        g.pose().popPose();
        spots.add(new Spot(x, y, w, h, enabled ? click : b -> { }, tip));
    }

    static void fluid(GuiGraphics g, Fluid fluid, int x, int y, int w, int h) {
        int color = Content.metal(fluid) == null ? 0xFFFFFFFF : Paint.color(fluid);
        ResourceLocation still = IClientFluidTypeExtensions.of(fluid).getStillTexture();
        TextureAtlasSprite sprite = Paint.sprite(still);
        g.enableScissor(x, y, x + w, y + h);
        tile(g, sprite, color, x, y, w, h);
        if (Content.metal(fluid) != null) {
            tile(g, Paint.sprite(Paint.VEINS), Paint.mix(color, 0xFFFFFFF0, 0.6f), x, y, w, h);
        }
        g.disableScissor();
    }

    private static void tile(GuiGraphics g, TextureAtlasSprite sprite, int color, int x, int y, int w, int h) {
        for (int ty = y + h - 16; ty > y - 16; ty -= 16) {
            for (int tx = x; tx < x + w; tx += 16) {
                g.blit(tx, ty, 0, 16, 16, sprite, (color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, 1);
            }
        }
    }

    /** Obere Kante jeder Schicht. Auch winzige Reste bekommen drei Pixel, sonst könnte man sie nicht anklicken. */
    private int[] layers() {
        int n = crucible.metals().size();
        int[] tops = new int[n];
        int[] high = new int[n];
        int sum = 0;
        for (int i = 0; i < n; i++) {
            high[i] = Math.max(3, (int) ((long) TANK_H * crucible.metals().get(i).getAmount() / Math.max(1, crucible.capacity())));
            sum += high[i];
        }
        while (sum > TANK_H) {
            int widest = 0;
            for (int i = 1; i < n; i++) {
                widest = high[i] > high[widest] ? i : widest;
            }
            high[widest]--;
            sum--;
        }
        int y = TANK_Y + TANK_H;
        for (int i = 0; i < n; i++) {
            y -= high[i];
            tops[i] = y;
        }
        return tops;
    }

    private void tank(GuiGraphics g, int mouseX, int mouseY) {
        int x = leftPos + TANK_X;
        inset(g, x, topPos + TANK_Y, TANK_W, TANK_H);
        int[] tops = layers();
        int bottom = topPos + TANK_Y + TANK_H;
        for (int i = 0; i < tops.length; i++) {
            int index = i;
            FluidStack metal = crucible.metals().get(i);
            int y = topPos + tops[i];
            fluid(g, metal.getFluid(), x, y, TANK_W, bottom - y);
            boolean hover = mouseX >= x && mouseX < x + TANK_W && mouseY >= y && mouseY < bottom;
            g.fill(x, y, x + TANK_W, y + 1, 0x60FFFFFF);
            if (hover) {
                g.renderOutline(x, y, TANK_W, bottom - y, 0xFFFFFFFF);
            }
            boolean light = metal.is(Content.molten(Metal.STARLIGHT));
            List<Component> tip = new ArrayList<>(List.of(metal.getHoverName(), amount(metal.getAmount(), light).withStyle(ChatFormatting.GRAY)));
            tip.add(text(light ? "layer.starlight" : i == 0 ? "layer.bottom" : "layer.click").withStyle(ChatFormatting.DARK_GRAY));
            tip.add(text("layer.spill").withStyle(ChatFormatting.DARK_GRAY));
            spots.add(new Spot(x, y, TANK_W, bottom - y, b -> {
                if (b == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                    send(Op.BOTTOM, index);
                } else if (b == GLFW.GLFW_MOUSE_BUTTON_RIGHT && hasShiftDown()) {
                    send(Op.SPILL, index);
                }
            }, tip));
            bottom = y;
        }
        for (int i = 1; i < 8; i++) {
            int y = topPos + TANK_Y + TANK_H * i / 8;
            g.fill(x, y, x + (i % 2 == 0 ? 8 : 5), y + 1, 0x90FFFFFF);
        }
        if (tops.length == 0) {
            small(g, text("empty"), x + 6, topPos + TANK_Y + TANK_H / 2f - 3, MUTED, TANK_W - 12);
        }
        spots.add(new Spot(x, topPos + TANK_Y, TANK_W, TANK_H, b -> { }, List.of(text("tank"),
                text("tank.fill", number(crucible.total() / (double) FoundryMath.INGOT), number(crucible.capacity() / (double) FoundryMath.INGOT)).withStyle(ChatFormatting.GRAY))));
    }

    private void lava(GuiGraphics g) {
        int x = leftPos + LAVA_X;
        int y = topPos + TANK_Y;
        inset(g, x, y, LAVA_W, TANK_H);
        int high = TANK_H * crucible.lava() / FoundryMath.LAVA_TANK;
        if (crucible.lava() > 0) {
            fluid(g, Fluids.LAVA, x, y + TANK_H - Math.max(1, high), LAVA_W, Math.max(1, high));
        }
        spots.add(new Spot(x, y, LAVA_W, TANK_H, b -> { }, List.of(text("lava"), text("lava.amount", crucible.lava(), FoundryMath.LAVA_TANK).withStyle(ChatFormatting.GRAY),
                text("lava.hint").withStyle(ChatFormatting.GRAY))));
    }

    private void melting(GuiGraphics g) {
        int x = leftPos + CrucibleMenu.INPUT_X - 1;
        small(g, text("input"), x, topPos + 21, MUTED, 60);
        int y = topPos + CrucibleMenu.INPUT_Y + 56;
        g.fill(x, y, x + 54, y + 4, DARK);
        if (crucible.working()) {
            int w = crucible.speed() > 8 ? 54 : (int) (54 * crucible.progress());
            g.fillGradient(x, y, x + w, y + 4, 0xFFFFD27A, EMBER);
        }
        // Was für diese Stufe zu heiß ist, bekommt einen roten Rand.
        for (int i = 0; i < CrucibleBlockEntity.INPUTS; i++) {
            Slot slot = menu.slots.get(i);
            Melting.Melt melt = Melting.of(crucible.getLevel(), slot.getItem());
            if (melt != null && melt.level() > crucible.stage()) {
                g.renderOutline(leftPos + slot.x - 1, topPos + slot.y - 1, 18, 18, BAD);
            }
        }
        small(g, text("fuel"), x, topPos + CrucibleMenu.FUEL_Y - 9, MUTED, 60);
        var fuel = crucible.items().getStackInSlot(CrucibleBlockEntity.FUEL);
        double ticks = crucible.burn() + crucible.lava() * (double) FoundryMath.TICKS_PER_LAVA + (fuel.isEmpty() ? 0 : fuel.getBurnTime(null) * (double) fuel.getCount());
        double per = crucible.fuelPerPortion();
        List<Component> tip = List.of(text("fuel.title"), text("fuel.lasts", per <= 0 ? "∞" : number(ticks / per)).withStyle(ChatFormatting.GRAY));
        spots.add(new Spot(x, topPos + CrucibleMenu.FUEL_Y - 10, 54, 9, b -> { }, tip));
        String key = "status." + crucible.status().name().toLowerCase(Locale.ROOT);
        int color = switch (crucible.status()) {
            case WORKING -> GOOD;
            case IDLE -> MUTED;
            default -> BAD;
        };
        small(g, text(key), x, topPos + 124, color, 62);
    }

    // ---------------------------------------------------------------- Rechte Seite

    private void side(GuiGraphics g, int mouseX, int mouseY) {
        int x = leftPos + SIDE_X;
        int y = topPos + 21;
        int stage = crucible.stage();
        g.drawString(font, text("stage", stage), x, y, EMBER, false);
        for (int i = 0; i < FoundryMath.MAX_LEVEL; i++) {
            star(g, x + SIDE_W - 48 + i * 10, y, i < stage ? EMBER : 0xFF3C466E);
        }
        int light = crucible.amount(Content.molten(Metal.STARLIGHT));
        boolean refined = crucible.refining() && light > 0;
        Component[] lines = {
                text("speed", number(crucible.speed())),
                text("yield", String.format(Locale.GERMANY, "%.2f", FoundryMath.yield(stage, refined) / (double) FoundryMath.INGOT)),
                text(crucible.moonBellows() > 0 ? "bellows.moon" : "bellows", crucible.bellows(), FoundryMath.MAX_BELLOWS),
                text("sky", crucible.openColumns(), crucible.room() == null ? 0 : crucible.room().columns())};
        String[] tips = {"speed.tip", "yield.tip", "bellows.tip", "sky.tip"};
        for (int i = 0; i < lines.length; i++) {
            small(g, lines[i], x, y + 13 + i * 9, i == 3 && crucible.openColumns() > 0 ? STAR : TEXT, SIDE_W);
            spots.add(new Spot(x, y + 12 + i * 9, SIDE_W, 9, b -> { }, List.of(lines[i], text(tips[i]).withStyle(ChatFormatting.GRAY))));
        }
        upgrade(g, x, topPos + 73, mouseX, mouseY);
        List<Component> tip = List.of(text("refine"), text("refine.tip").withStyle(ChatFormatting.GRAY));
        button(g, x, topPos + 101, SIDE_W, 16, text(crucible.refining() ? "refine.on" : "refine.off"), crucible.refining(), true, mouseX, mouseY, tip, b -> send(Op.REFINE, 0));
        alloys(g, x, mouseX, mouseY);
    }

    private static void star(GuiGraphics g, int x, int y, int color) {
        g.fill(x + 3, y, x + 5, y + 8, color);
        g.fill(x, y + 3, x + 8, y + 5, color);
        g.fill(x + 2, y + 2, x + 6, y + 6, color);
    }

    private void upgrade(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        int stage = crucible.stage();
        if (stage >= FoundryMath.MAX_LEVEL) {
            button(g, x, y, SIDE_W, 18, text("upgrade.max"), true, false, mouseX, mouseY, List.of(text("upgrade.max")), b -> { });
            return;
        }
        Metal metal = Metal.forUpgrade(stage);
        int cost = FoundryMath.upgradeCost(stage);
        int have = crucible.amount(Content.molten(metal));
        Component name = name(Content.molten(metal, 1));
        boolean ready = crucible.canUpgrade();
        List<Component> tip = List.of(text("upgrade", stage + 1), text("upgrade.cost", cost / FoundryMath.INGOT, name).withStyle(ready ? ChatFormatting.GREEN : ChatFormatting.GOLD),
                text("upgrade.gain", number(FoundryMath.speed(stage + 1, 0, 0) / FoundryMath.speed(stage, 0, 0))).withStyle(ChatFormatting.GRAY),
                text("upgrade.tip").withStyle(ChatFormatting.GRAY));
        button(g, x, y, SIDE_W, 18, text("upgrade", stage + 1), ready, ready, mouseX, mouseY, tip, b -> send(Op.UPGRADE, 0));
        g.fill(x, y + 20, x + SIDE_W, y + 24, DARK);
        g.fill(x, y + 20, x + (int) (SIDE_W * Math.min(1, have / (double) cost)), y + 24, Paint.color(Content.molten(metal)));
        spots.add(new Spot(x, y + 19, SIDE_W, 6, b -> { }, tip));
    }

    private List<RecipeHolder<AlloyRecipe>> recipes() {
        return crucible.getLevel().getRecipeManager().getAllRecipesFor(Content.ALLOYING.get()).stream().filter(r -> r.value().useful())
                .sorted(Comparator.<RecipeHolder<AlloyRecipe>>comparingInt(r -> own(r) ? 0 : 1).thenComparingInt(r -> r.value().level()).thenComparing(RecipeHolder::id)).toList();
    }

    private static boolean own(RecipeHolder<AlloyRecipe> recipe) {
        Metal metal = Content.metal(recipe.value().result().getFluid());
        return metal != null && metal.own;
    }

    private void alloys(GuiGraphics g, int x, int mouseX, int mouseY) {
        List<RecipeHolder<AlloyRecipe>> all = recipes();
        scroll = Math.clamp(scroll, 0, Math.max(0, all.size() - ROWS));
        small(g, text("alloys"), x, topPos + LIST_Y - 11, MUTED, SIDE_W);
        for (int i = 0; i < Math.min(ROWS, all.size()); i++) {
            var recipe = all.get(scroll + i);
            int y = topPos + LIST_Y + i * (ROW + 2);
            boolean on = crucible.mixes(recipe.id());
            boolean locked = recipe.value().level() > crucible.stage();
            FluidStack result = recipe.value().result();
            List<Component> tip = new ArrayList<>();
            tip.add(result.getHoverName().copy().append(" ").append(amount(result.getAmount(), false).withStyle(ChatFormatting.GRAY)));
            for (FluidStack input : recipe.value().inputs()) {
                boolean enough = crucible.amount(input.getFluid()) >= input.getAmount();
                tip.add(text("alloy.input", amount(input.getAmount(), input.is(Content.molten(Metal.STARLIGHT))), name(input))
                        .withStyle(enough ? ChatFormatting.GREEN : ChatFormatting.GOLD));
            }
            tip.add(locked ? text("alloy.locked", recipe.value().level()).withStyle(ChatFormatting.RED) : text(on ? "alloy.on" : "alloy.off").withStyle(ChatFormatting.GRAY));
            button(g, x, y, SIDE_W - 5, ROW, Component.empty(), on, !locked, mouseX, mouseY, tip, b -> send(Op.ALLOY, 0, recipe.id()));
            fluid(g, result.getFluid(), x + 3, y + 3, 10, 10);
            small(g, name(result), x + 17, y + 5, locked ? 0xFF6E7AA0 : TEXT, SIDE_W - 36);
            g.fill(x + SIDE_W - 15, y + 5, x + SIDE_W - 9, y + 11, DARK);
            g.fill(x + SIDE_W - 14, y + 6, x + SIDE_W - 10, y + 10, locked ? BAD : on ? GOOD : 0xFF55608A);
        }
        if (all.size() > ROWS) {
            int high = ROWS * (ROW + 2) - 2;
            int bar = high * ROWS / all.size();
            int at = (high - bar) * scroll / (all.size() - ROWS);
            g.fill(x + SIDE_W - 3, topPos + LIST_Y, x + SIDE_W, topPos + LIST_Y + high, DARK);
            g.fill(x + SIDE_W - 3, topPos + LIST_Y + at, x + SIDE_W, topPos + LIST_Y + at + bar, EDGE);
        }
    }

    // ---------------------------------------------------------------- Zahlen

    /** Der Name ohne „Flüssiges“ davor. */
    private static Component name(FluidStack fluid) {
        Metal metal = Content.metal(fluid.getFluid());
        return metal == null ? fluid.getHoverName() : Component.translatable("metal.sternengiesserei." + metal.id());
    }

    static String number(double value) {
        if (value >= 1_000_000) {
            return String.format(Locale.GERMANY, "%.1f Mio.", value / 1_000_000);
        }
        if (value >= 10_000) {
            return String.format(Locale.GERMANY, "%.1f k", value / 1000);
        }
        return value >= 100 || value == Math.floor(value) ? String.format(Locale.GERMANY, "%.0f", value) : String.format(Locale.GERMANY, "%.1f", value);
    }

    /** Metall in Barren, weil sich niemand mB vorstellen kann. */
    public static MutableComponent amount(int amount, boolean plain) {
        return plain || amount < FoundryMath.INGOT ? text("mb", number(amount)) : amount % FoundryMath.INGOT == 0 ? text("ingots", number(amount / (double) FoundryMath.INGOT))
                : text("ingots", number(Math.floor(amount * 10.0 / FoundryMath.INGOT) / 10));
    }

    // ---------------------------------------------------------------- Maus

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        if (menu.getCarried().isEmpty() && hoveredSlot == null) {
            for (Spot spot : spots) {
                if (spot.has(mouseX, mouseY) && spot.tip != null) {
                    List<FormattedCharSequence> lines = new ArrayList<>();
                    spot.tip.forEach(line -> lines.addAll(font.split(line, 190)));
                    g.renderTooltip(font, lines, mouseX, mouseY);
                    break;
                }
            }
        }
    }

    @Override
    protected List<Component> getTooltipFromContainerItem(ItemStack stack) {
        List<Component> lines = new ArrayList<>(super.getTooltipFromContainerItem(stack));
        Melting.Melt melt = Melting.of(crucible.getLevel(), stack);
        if (melt != null && melt.level() > crucible.stage()) {
            lines.add(text("alloy.locked", melt.level()).withStyle(ChatFormatting.RED));
        }
        return lines;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        for (Spot spot : spots) {
            if (spot.has(x, y)) {
                spot.click.at(button);
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
                return true;
            }
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (x >= leftPos + SIDE_X && y >= topPos + LIST_Y - 12) {
            scroll -= (int) Math.signum(dy);
            return true;
        }
        return super.mouseScrolled(x, y, dx, dy);
    }
}
