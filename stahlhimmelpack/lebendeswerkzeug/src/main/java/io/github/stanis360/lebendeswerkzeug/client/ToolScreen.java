package io.github.stanis360.lebendeswerkzeug.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import io.github.stanis360.lebendeswerkzeug.Content;
import io.github.stanis360.lebendeswerkzeug.logic.LifeMath;
import io.github.stanis360.lebendeswerkzeug.logic.Talent;
import io.github.stanis360.lebendeswerkzeug.logic.Trait;
import io.github.stanis360.lebendeswerkzeug.net.ToolAction;
import io.github.stanis360.lebendeswerkzeug.net.ToolAction.Op;
import io.github.stanis360.lebendeswerkzeug.offshoot.Gene;
import io.github.stanis360.lebendeswerkzeug.offshoot.Kind;
import io.github.stanis360.lebendeswerkzeug.tool.Food;
import io.github.stanis360.lebendeswerkzeug.tool.Growth;
import io.github.stanis360.lebendeswerkzeug.tool.Life;
import io.github.stanis360.lebendeswerkzeug.tool.Pouch;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Das Menü des Werkzeugs: füttern, wachsen lassen, Fähigkeiten wählen, Ableger pflücken. */
public final class ToolScreen extends Screen {
    private static final int WIDTH = 300;
    private static final int HEIGHT = 234;
    private static final int LEFT = 9;
    private static final int LEFT_WIDTH = 92;
    private static final int RIGHT = 110;
    private static final int RIGHT_WIDTH = 181;
    private static final Item[] TALENT_ICONS = {Items.STONE, Items.IRON_ORE, Items.OAK_LOG, Items.DIRT, Items.IRON_SWORD, Items.WHEAT};
    private static final Item[] TRAIT_ICONS = {Items.GLOWSTONE_DUST, Items.SLIME_BALL, Items.SUGAR, Items.BLAZE_POWDER, Items.FEATHER, Items.RABBIT_FOOT,
            Items.ENDER_EYE, Items.CHEST, Items.WIND_CHARGE, Items.PUFFERFISH, Items.WITHER_SKELETON_SKULL, Items.ENDER_PEARL, Items.HEART_OF_THE_SEA, Items.RAW_GOLD_BLOCK, Items.NETHER_STAR};

    private record Hit(int x, int y, int width, int height, @Nullable Runnable action, List<Component> tip) {
        boolean at(double mouseX, double mouseY) {
            return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
        }
    }

    private final InteractionHand hand;
    private final List<Hit> hits = new ArrayList<>();
    private int x0;
    private int y0;
    private double mouseX;
    private double mouseY;

    ToolScreen(InteractionHand hand) {
        super(Component.translatable("item.lebendeswerkzeug.living_tool"));
        this.hand = hand;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private ItemStack tool() {
        return minecraft.player.getItemInHand(hand);
    }

    @Override
    public void tick() {
        if (minecraft.player == null || !Life.is(tool())) {
            onClose();
            return;
        }
        // Es schaut der Maus hinterher.
        float wantX = (float) Mth.clamp((mouseX - x0 - LEFT - LEFT_WIDTH / 2.0) / 90, -1, 1);
        float wantY = (float) Mth.clamp((y0 + 50 - mouseY) / 70, -1, 1);
        Morph.lookX += (wantX - Morph.lookX) * 0.5f;
        Morph.lookY += (wantY - Morph.lookY) * 0.5f;
    }

    private void send(Op op, int value) {
        Panels.click();
        PacketDistributor.sendToServer(new ToolAction(hand == InteractionHand.OFF_HAND, op, value));
    }

    private static MutableText text(String key, Object... args) {
        return new MutableText(Component.translatable("gui.lebendeswerkzeug." + key, args));
    }

    /** Kürzt die vielen {@code withStyle}-Aufrufe ab. */
    private record MutableText(net.minecraft.network.chat.MutableComponent text) {
        Component in(ChatFormatting... style) {
            return text.withStyle(style);
        }
    }

    private static String number(long value) {
        return String.format(Locale.GERMANY, "%,d", value);
    }

    private void line(GuiGraphics g, Component text, int x, int y, int width, int color) {
        float scale = Math.min(1, (float) width / Math.max(1, font.width(text)));
        g.pose().pushPose();
        g.pose().translate(x, y + (1 - scale) * 4, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    private void centered(GuiGraphics g, Component text, int x, int y, int width, int color) {
        int w = Math.min(width, font.width(text));
        line(g, text, x + (width - w) / 2, y, width, color);
    }

    private boolean add(int x, int y, int w, int h, @Nullable Runnable action, List<Component> tip) {
        Hit hit = new Hit(x, y, w, h, action, tip);
        hits.add(hit);
        return hit.at(mouseX, mouseY);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        mouseX = mx;
        mouseY = my;
        ItemStack stack = tool();
        if (!Life.is(stack)) {
            return;
        }
        Life life = Life.of(stack);
        x0 = (width - WIDTH) / 2;
        y0 = (height - HEIGHT) / 2;
        hits.clear();
        Panels.window(g, x0, y0, WIDTH, HEIGHT);
        body(g, life, partial);
        talents(g, life);
        traits(g, life);
        pouch(g, y0 + 158);
        food(g, life);
        for (Hit hit : hits) {
            if (hit.at(mx, my) && !hit.tip.isEmpty()) {
                List<net.minecraft.util.FormattedCharSequence> lines = new ArrayList<>();
                hit.tip.forEach(t -> lines.addAll(font.split(t, 210)));
                g.renderTooltip(font, lines, mx, my);
                break;
            }
        }
    }

    // ---------------------------------------------------------------- Links: das Werkzeug selbst

    private void body(GuiGraphics g, Life life, float partial) {
        int x = x0 + LEFT;
        int y = y0 + 9;
        Panels.inset(g, x, y, LEFT_WIDTH, 84);
        // Das dunkle Werkzeug der letzten Stufe braucht einen hellen Hintergrund.
        boolean grown = life.stage() == 5;
        g.fillGradient(x + 1, y + 1, x + LEFT_WIDTH - 1, y + 83, grown ? 0xFF9A8FC8 : 0xFF000000 | Boxes.shade(Critter.metal(life.stage()), 0.42f), grown ? 0xFF5E5284 : 0xFF1F1620);
        float time = Morph.ticks + partial;
        g.pose().pushPose();
        g.pose().translate(x + LEFT_WIDTH / 2f, y + 42 + Mth.sin(time * 0.07f), 150);
        g.pose().scale(46, -46, 46);
        g.pose().mulPose(Axis.YP.rotationDegrees(14 * Morph.lookX));
        g.pose().mulPose(Axis.ZP.rotationDegrees(-32));
        g.pose().translate(0, -0.05, 0);
        Lighting.setupForFlatItems();
        float sated = life.uses(Trait.EVERGREEN) ? 1 : (float) life.food() / life.maxFood();
        g.enableScissor(x + 1, y + 1, x + LEFT_WIDTH - 1, y + 83);
        new Critter(g.pose(), g.bufferSource().getBuffer(Critter.TYPE), LightTexture.FULL_BRIGHT, life.stage())
                .tool(Critter.FORMS[Critter.PICKAXE], time, life.stage(), life.buds(), sated, Morph.lookX, Morph.lookY);
        g.flush();
        g.disableScissor();
        Lighting.setupFor3DItems();
        g.pose().popPose();

        y += 88;
        centered(g, Component.translatable("tooltip.lebendeswerkzeug.stage", life.stage(), text("stage." + life.stage()).text), x, y, LEFT_WIDTH, Panels.GOLD);
        y += 11;
        boolean never = life.uses(Trait.EVERGREEN);
        Panels.bar(g, x, y, LEFT_WIDTH, 11, sated, life.hungry() ? 0xFF903020 : 0xFFE8823C, 0xFFB4502A);
        centered(g, never ? text("never_hungry").text : Component.literal(number(life.food()) + " / " + number(life.maxFood())), x + 2, y + 2, LEFT_WIDTH - 4, Panels.TEXT);
        List<Component> tip = new ArrayList<>(List.of(never ? text("never_hungry").in(ChatFormatting.GOLD) : text("food", number(life.food()), number(life.maxFood())).in(ChatFormatting.GOLD),
                text("food.tip").in(ChatFormatting.GRAY)));
        if (life.boost() > 0) {
            tip.add(text("boost", number(life.boost())).in(ChatFormatting.AQUA));
            g.fill(x + 1, y + 9, x + LEFT_WIDTH - 1, y + 10, 0xFF9FEFFF);
        }
        add(x, y, LEFT_WIDTH, 11, null, tip);
        y += 14;
        growth(g, life, x, y);
        y += 16;
        buds(g, life, x, y);
        y += 32;
        boolean over = add(x, y, LEFT_WIDTH, 13, () -> send(Op.SNACKS, 0), List.of(text("snacks.tip").in(ChatFormatting.GRAY)));
        Panels.tile(g, x, y, LEFT_WIDTH, 13, over, 0xFF6A4A44, life.snacks() ? 0xFF3F5636 : 0xFF33262C);
        centered(g, text(life.snacks() ? "snacks.on" : "snacks.off").text, x + 3, y + 3, LEFT_WIDTH - 6, life.snacks() ? Panels.GOOD : Panels.SOFT);
    }

    private void growth(GuiGraphics g, Life life, int x, int y) {
        if (life.stage() >= LifeMath.STAGES) {
            Panels.bar(g, x, y, LEFT_WIDTH, 13, 1, 0xFF5B4AA8, 0xFF3A2F78);
            centered(g, text("grown_up").text, x + 2, y + 3, LEFT_WIDTH - 4, Panels.TEXT);
            return;
        }
        int needed = LifeMath.growthNeeded(life.stage());
        int count = LifeMath.metalNeeded(life.stage());
        Component name = Growth.metalName(life.stage() + 1);
        if (!life.readyToGrow()) {
            Panels.bar(g, x, y, LEFT_WIDTH, 13, (float) life.growth() / needed, 0xFF6FA8E8, 0xFF3F68B0);
            centered(g, text("growth", number(life.growth()), number(needed)).text, x + 2, y + 3, LEFT_WIDTH - 4, Panels.TEXT);
            add(x, y, LEFT_WIDTH, 13, null, List.of(text("growth.tip", count, name).in(ChatFormatting.GRAY)));
            return;
        }
        Ingredient metal = Growth.metal(life.stage() + 1);
        int have = Growth.count(minecraft.player.getInventory(), metal);
        boolean can = have >= count || minecraft.player.getAbilities().instabuild;
        boolean over = add(x, y, LEFT_WIDTH, 13, () -> send(Op.GROW, 0), List.of(text("grow").in(ChatFormatting.LIGHT_PURPLE),
                text("grow.tip", count, name, have).in(can ? ChatFormatting.GREEN : ChatFormatting.RED)));
        int pulse = Boxes.mix(0xFF8A4FB8, 0xFFD88AF0, 0.5f + 0.5f * Mth.sin(Morph.ticks * 0.2f));
        Panels.tile(g, x, y, LEFT_WIDTH, 13, over, can ? pulse : 0xFF6A4A44, can ? 0xFF5B3478 : 0xFF33262C);
        ItemStack[] options = metal.getItems();
        if (options.length > 0) {
            small(g, options[Morph.ticks / 30 % options.length], x + 3, y + 1, 11);
        }
        centered(g, Component.literal("").append(text("grow").text).append("  " + Math.min(have, 999) + "/" + count), x + 15, y + 3, LEFT_WIDTH - 18, can ? 0xFFFFFFFF : Panels.BAD);
    }

    private void buds(GuiGraphics g, Life life, int x, int y) {
        boolean young = LifeMath.maxBuds(life.stage()) == 0 && life.buds() == 0;
        line(g, young ? text("buds.young").text : text("buds", life.buds()).text, x, y, LEFT_WIDTH, life.buds() > 0 ? Panels.GOOD : Panels.SOFT);
        for (Kind kind : Kind.values()) {
            int bx = x + kind.ordinal() * 32;
            ItemStack icon = Content.OFFSHOOTS.get(kind).toStack();
            icon.set(Content.GENE.get(), Gene.of(life));
            int left = LifeMath.BUD_COST - life.sap();
            Component wait = life.buds() >= LifeMath.maxBuds(life.stage()) ? text("buds.full").in(ChatFormatting.DARK_GRAY) : text("buds.tip", left).in(ChatFormatting.DARK_GRAY);
            boolean over = add(bx, y + 10, 28, 19, life.buds() > 0 ? () -> send(Op.PICK, kind.ordinal()) : null, List.of(icon.getHoverName(),
                    Component.translatable("tooltip.lebendeswerkzeug." + kind.id()).withStyle(ChatFormatting.GRAY), young ? text("buds.young").in(ChatFormatting.RED) : wait));
            Panels.tile(g, bx, y + 10, 28, 19, over && life.buds() > 0, life.buds() > 0 ? 0xFF7FB86C : 0xFF4A363C, 0xFF2A1E26);
            g.renderItem(icon, bx + 6, y + 11);
            if (life.buds() <= 0) {
                veil(g, bx + 1, y + 11, 26, 17);
            }
        }
    }

    private static void veil(GuiGraphics g, int x, int y, int w, int h) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.fill(x, y, x + w, y + h, 0xB0231A22);
        g.pose().popPose();
    }

    private static void small(GuiGraphics g, ItemStack stack, int x, int y, int size) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(size / 16f, size / 16f, 1);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
    }

    // ---------------------------------------------------------------- Rechts oben: Talente

    private void talents(GuiGraphics g, Life life) {
        int x = x0 + RIGHT;
        int y = y0 + 9;
        g.drawString(font, text("learns").text, x, y, Panels.TEXT, false);
        y += 11;
        for (Talent talent : Talent.values()) {
            int tx = x + talent.ordinal() % 3 * 61;
            int ty = y + talent.ordinal() / 3 * 25;
            int level = life.level(talent);
            int practice = life.practice(talent);
            boolean off = life.isOff(talent.ordinal());
            boolean capped = level < 3 && talent.learned(practice) > level;
            List<Component> tip = new ArrayList<>();
            tip.add(text("talent." + talent.id()).in(ChatFormatting.GOLD));
            if (level > 0) {
                tip.add(text("talent." + talent.id() + "." + level).in(ChatFormatting.WHITE));
            }
            if (level < 3) {
                tip.add(text("next", text("talent." + talent.id() + "." + (level + 1)).text).in(ChatFormatting.AQUA));
                tip.add(capped ? text("practice.capped", level == 1 ? 2 : 4).in(ChatFormatting.LIGHT_PURPLE)
                        : text("practice", number(practice), number(talent.needed(level + 1))).in(ChatFormatting.GRAY));
            } else {
                tip.add(text("practice.done").in(ChatFormatting.GREEN));
            }
            tip.add(text("talent." + talent.id() + ".how").in(ChatFormatting.DARK_GRAY));
            if (level > 0) {
                if (talent != Talent.FIGHT && talent != Talent.HARVEST) {
                    tip.add(text("sneak").in(ChatFormatting.DARK_GRAY));
                }
                tip.add(text(off ? "toggle.on" : "toggle.off").in(ChatFormatting.YELLOW));
            }
            boolean over = add(tx, ty, 59, 23, level > 0 ? () -> send(Op.TOGGLE, talent.ordinal()) : null, tip);
            Panels.tile(g, tx, ty, 59, 23, over && level > 0, level == 0 || off ? 0xFF4A363C : 0xFFC88A4C, level > 0 && !off ? 0xFF4A3228 : 0xFF2A1E26);
            g.renderItem(new ItemStack(TALENT_ICONS[talent.ordinal()]), tx + 3, ty + 3);
            for (int i = 0; i < 3; i++) {
                int px = tx + 23 + i * 11;
                g.fill(px, ty + 5, px + 9, ty + 11, 0xFF150F16);
                g.fill(px + 1, ty + 6, px + 8, ty + 10, i < level ? off ? 0xFF6A5A54 : 0xFFFFC04A : 0xFF3A2C34);
            }
            float part = level >= 3 || capped ? 1 : (float) practice / talent.needed(level + 1);
            Panels.bar(g, tx + 23, ty + 14, 31, 4, part, capped ? 0xFFB070E0 : 0xFF8AD070, capped ? 0xFF8048B0 : 0xFF559A48);
        }
    }

    // ---------------------------------------------------------------- Rechts Mitte: Fähigkeiten

    private void traits(GuiGraphics g, Life life) {
        int x = x0 + RIGHT;
        int y = y0 + 73;
        g.drawString(font, text("choose").text, x, y, life.openChoice() > 0 ? 0xFFE6A8FF : Panels.TEXT, false);
        y += 11;
        for (Trait trait : Trait.values()) {
            int stage = trait.stage();
            int tx = x + (stage - 1) * 37;
            int ty = y + 10 + trait.ordinal() % 3 * 21;
            if (trait.ordinal() % 3 == 0) {
                boolean open = life.stage() >= stage;
                g.fill(tx, y, tx + 33, y + 9, open ? Boxes.shade(Critter.metal(stage), 0.55f) : 0xFF2A1E26);
                g.drawCenteredString(font, String.valueOf(stage), tx + 17, y + 1, open ? 0xFFFFFFFF : 0xFF6A565C);
            }
            boolean locked = life.stage() < stage;
            boolean has = life.has(trait);
            boolean off = life.isOff(trait.bit());
            boolean open = !locked && life.chosen(stage) < 0;
            List<Component> tip = new ArrayList<>(List.of(text("trait." + trait.id()).in(has ? ChatFormatting.GOLD : ChatFormatting.WHITE), text("trait." + trait.id() + ".text").in(ChatFormatting.GRAY)));
            if (trait == Trait.HOME && has) {
                tip.add(life.home().map(at -> text("home.set", at.pos().getX(), at.pos().getY(), at.pos().getZ()).in(ChatFormatting.AQUA)).orElse(text("home.none").in(ChatFormatting.AQUA)));
            }
            Runnable action = null;
            if (locked) {
                tip.add(text("trait.locked", stage).in(ChatFormatting.RED));
            } else if (has) {
                tip.add(text(off ? "toggle.on" : "toggle.off").in(ChatFormatting.YELLOW));
                action = () -> send(Op.TOGGLE, trait.bit());
            } else if (open) {
                tip.add(text("trait.pick").in(ChatFormatting.GREEN));
                action = () -> send(Op.CHOOSE, trait.ordinal());
            } else {
                tip.add(text("trait.relearn", LifeMath.RELEARN, Growth.metalName(Growth.relearnStage(trait))).in(ChatFormatting.YELLOW));
                action = () -> send(Op.CHOOSE, trait.ordinal());
            }
            boolean over = add(tx, ty, 33, 19, action, tip);
            int border = has ? off ? 0xFF7A6A64 : 0xFFFFC04A : open ? Boxes.mix(0xFF7A4A98, 0xFFD88AF0, 0.5f + 0.5f * Mth.sin(Morph.ticks * 0.2f)) : 0xFF4A363C;
            Panels.tile(g, tx, ty, 33, 19, over && action != null, border, has && !off ? 0xFF5E4426 : 0xFF2A1E26);
            g.renderItem(new ItemStack(TRAIT_ICONS[trait.ordinal()]), tx + 9, ty + 1);
            if (locked || !has && !open || off && has) {
                veil(g, tx + 1, ty + 1, 31, 17);
            }
        }
    }

    // ---------------------------------------------------------------- Rechts unten: Futterbeutel und Füttern

    private void pouch(GuiGraphics g, int y) {
        int x = x0 + RIGHT;
        g.drawString(font, text("pouch").text, x, y + 8, Panels.GOLD, false);
        int left = x + RIGHT_WIDTH - Pouch.SLOTS * 19 - 5;
        Panels.inset(g, left, y, Pouch.SLOTS * 19 + 5, 24);
        List<ItemStack> list = Pouch.of(tool());
        for (int i = 0; i < Pouch.SLOTS; i++) {
            int slot = i;
            ItemStack stack = list.get(i);
            int fx = left + 3 + i * 19;
            boolean over = add(fx, y + 3, 18, 18, stack.isEmpty() ? null : () -> send(Op.TAKE, slot), stack.isEmpty() ? List.of(text("pouch.tip").in(ChatFormatting.GRAY))
                    : List.of(stack.getHoverName(), text("pouch.take").in(ChatFormatting.GRAY)));
            Panels.tile(g, fx, y + 3, 18, 18, over && !stack.isEmpty(), 0xFF7A5A38, 0xFF33262C);
            g.renderItem(stack, fx + 1, y + 4);
            g.renderItemDecorations(font, stack, fx + 1, y + 4);
        }
    }

    private void food(GuiGraphics g, Life life) {
        int x = x0 + RIGHT;
        int y = y0 + 187;
        g.drawString(font, text("feed").text, x, y, Panels.TEXT, false);
        y += 11;
        Panels.inset(g, x, y, RIGHT_WIDTH, 24);
        Inventory inventory = minecraft.player.getInventory();
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < inventory.items.size() && slots.size() < 9; i++) {
            ItemStack stack = inventory.items.get(i);
            if (Food.of(stack) != null && slots.stream().noneMatch(s -> ItemStack.isSameItemSameComponents(inventory.items.get(s), stack))) {
                slots.add(i);
            }
        }
        if (slots.isEmpty()) {
            centered(g, text("feed.none").text, x + 4, y + 8, RIGHT_WIDTH - 8, Panels.SOFT);
        }
        for (int n = 0; n < slots.size(); n++) {
            int slot = slots.get(n);
            ItemStack stack = inventory.items.get(slot);
            Food food = Food.of(stack);
            int fx = x + 3 + n * 19;
            List<Component> tip = new ArrayList<>(List.of(stack.getHoverName(), text("feed.tip", number(food.food())).in(ChatFormatting.GOLD)));
            if (food.boost() > 0) {
                tip.add(text("feed.boost", number(food.boost())).in(ChatFormatting.AQUA));
            }
            tip.add(text("feed.click").in(ChatFormatting.DARK_GRAY));
            boolean over = add(fx, y + 3, 18, 18, () -> send(hasShiftDown() ? Op.EAT_STACK : Op.STORE, slot), tip);
            Panels.tile(g, fx, y + 3, 18, 18, over, 0xFF5A4048, 0xFF33262C);
            g.renderItem(stack, fx + 1, y + 4);
            g.renderItemDecorations(font, stack, fx + 1, y + 4);
        }
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        for (Hit hit : List.copyOf(hits)) {
            if (button == 0 && hit.at(x, y) && hit.action != null) {
                hit.action.run();
                return true;
            }
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
}
