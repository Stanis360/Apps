package io.github.stanis360.albtraumfaenger.client;

import com.mojang.blaze3d.platform.Lighting;
import io.github.stanis360.albtraumfaenger.DreamConfig;
import io.github.stanis360.albtraumfaenger.ModContent;
import io.github.stanis360.albtraumfaenger.block.CatcherBlockEntity;
import io.github.stanis360.albtraumfaenger.logic.DreamMath;
import io.github.stanis360.albtraumfaenger.logic.Fear;
import io.github.stanis360.albtraumfaenger.logic.Nightmare;
import io.github.stanis360.albtraumfaenger.menu.CatcherMenu;
import io.github.stanis360.albtraumfaenger.player.Gifts;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/** Links hängt der Traumfänger lebendig im Bild, rechts stellt man ein, wie tief geträumt wird. */
public final class CatcherScreen extends AbstractContainerScreen<CatcherMenu> {
    private static final int BACKGROUND = 0xFF1E1734;
    private static final int PANEL = 0xFF130D24;
    private static final int BORDER = 0xFF8F78D8;
    private static final int SLOT = 0xFF110B20;
    private static final int SLOT_EDGE = 0xFF544680;
    private static final int TEXT = 0xFFF3EEFF;
    private static final int MUTED = 0xFFAFA3D0;
    private static final int TITLE = 0xFFFFE2A0;
    private static final int GOOD = 0xFF9BE8C0;
    private static final int WARN = 0xFFFFB37A;
    private static final int HOVER = 0xFFFFFFFF;
    private static final int DISABLED = 0xFF6F648F;

    private static final int PICTURE_X = 9;
    private static final int PICTURE_Y = 20;
    private static final int PICTURE_WIDTH = 104;
    private static final int PICTURE_HEIGHT = 116;
    private static final int RIGHT_X = 120;
    private static final int RIGHT_WIDTH = 145;
    private static final int SLIDER_Y = 20;
    private static final int WAKE_Y = 92;
    private static final int BUTTON_HEIGHT = 14;
    private static final int GIFT_Y = 118;
    private static final int GIFT_SIZE = 18;
    private static final int GIFT_STEP = 25;

    private final CatcherBlockEntity catcher;
    private final Map<Integer, ItemStack> ghosts = new HashMap<>();

    public CatcherScreen(CatcherMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        catcher = menu.catcher;
        imageWidth = CatcherMenu.WIDTH;
        imageHeight = CatcherMenu.HEIGHT;
        ghosts.put(0, new ItemStack(Items.COAL));
        ghosts.put(1, new ItemStack(Items.FEATHER));
        ghosts.put(2, new ItemStack(Items.ROTTEN_FLESH));
        ghosts.put(CatcherBlockEntity.NET_SLOT, ModContent.NETS.getFirst().toStack());
        ghosts.put(CatcherBlockEntity.PLUSH_SLOT, ModContent.PLUSH.toStack());
        ghosts.put(CatcherBlockEntity.WATCH_SLOT, ModContent.tamed(new Nightmare(List.of(Fear.DARK), 1)));
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(new DepthSlider(leftPos + RIGHT_X, topPos + SLIDER_Y));
    }

    private void press(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    /** Je tiefer, desto stärker der Albtraum. Das Netz begrenzt die Tiefe. */
    private final class DepthSlider extends AbstractSliderButton {
        private int sent = catcher.depth();
        private int max = catcher.maxDepth();

        DepthSlider(int x, int y) {
            super(x, y, RIGHT_WIDTH, BUTTON_HEIGHT, Component.empty(), 0);
            value = share(sent);
            updateMessage();
        }

        private double share(int depth) {
            return max <= 1 ? 0 : (depth - 1.0) / (max - 1);
        }

        private int setting() {
            return 1 + (int) Math.round(value * (max - 1));
        }

        @Override
        public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            if (max != catcher.maxDepth()) {
                // Ein anderes Netz liegt drin, der Regler rückt an die passende Stelle.
                max = catcher.maxDepth();
                sent = Math.min(sent, max);
                value = share(sent);
                updateMessage();
            }
            int x = getX();
            int y = getY();
            g.fill(x, y, x + width, y + height, isHoveredOrFocused() ? HOVER : SLOT_EDGE);
            g.fillGradient(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF2A2050, 0xFF1A1236);
            int filled = (int) ((width - 2) * value);
            g.fillGradient(x + 1, y + 1, x + 1 + filled, y + height - 1, 0xFF7E5BD6, 0xFF4B2F96);
            int handle = x + 1 + (int) ((width - 5) * value);
            // Der Griff bleibt oben und unten, damit die Zahl lesbar ist.
            g.fill(handle, y + 1, handle + 3, y + 3, TITLE);
            g.fill(handle, y + height - 3, handle + 3, y + height - 1, TITLE);
            g.drawCenteredString(font, getMessage(), x + width / 2, y + 3, TEXT);
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable("gui.albtraumfaenger.depth_of", setting(), max));
        }

        @Override
        protected void applyValue() {
            if (setting() != sent) {
                sent = setting();
                press(sent);
            }
        }
    }

    /** Der Container verschluckt sonst das Ziehen, bevor es beim Regler ankommt. */
    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (getFocused() instanceof DepthSlider slider && isDragging() && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return slider.mouseDragged(x, y, button, dx, dy);
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseClicked(double x, double y, int mouse) {
        if (mouse == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            if (canWake() && overWake(x, y)) {
                click();
                press(CatcherMenu.WAKE);
                return true;
            }
            Fear gift = giftAt(x, y);
            if (gift != null && Gifts.of(minecraft.player).owns(gift)) {
                click();
                press(CatcherMenu.FIRST_GIFT + gift.ordinal());
                return true;
            }
        }
        return super.mouseClicked(x, y, mouse);
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
    }

    private boolean canWake() {
        return catcher.dream() != null && !catcher.beaten();
    }

    private boolean overWake(double x, double y) {
        return inside(RIGHT_X, WAKE_Y, RIGHT_WIDTH, BUTTON_HEIGHT, x, y);
    }

    @Nullable
    private Fear giftAt(double x, double y) {
        for (Fear fear : Fear.values()) {
            if (inside(RIGHT_X + fear.ordinal() * GIFT_STEP, GIFT_Y, GIFT_SIZE, GIFT_SIZE, x, y)) {
                return fear;
            }
        }
        return null;
    }

    private boolean inside(int x, int y, int width, int height, double mouseX, double mouseY) {
        return mouseX >= leftPos + x && mouseX < leftPos + x + width && mouseY >= topPos + y && mouseY < topPos + y + height;
    }

    // ---------------------------------------------------------------- Zeichnen

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, BORDER);
        g.fillGradient(leftPos + 1, topPos + 1, leftPos + imageWidth - 1, topPos + imageHeight - 1, BACKGROUND, 0xFF171029);
        int slots = DreamMath.fearSlots(catcher.tier());
        for (Slot slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            boolean locked = slot.index < CatcherBlockEntity.NET_SLOT && slot.index >= slots;
            Fear fear = slot.index < CatcherBlockEntity.NET_SLOT ? ModContent.fearOf(slot.getItem()) : null;
            g.fill(x - 1, y - 1, x + 17, y + 17, fear != null ? 0xFF000000 | fear.glow : locked ? 0xFF2C2446 : SLOT_EDGE);
            g.fill(x, y, x + 16, y + 16, SLOT);
            ItemStack ghost = ghosts.get(slot.index);
            if (locked && !slot.hasItem()) {
                g.fill(x + 4, y + 7, x + 12, y + 9, 0xFF3A3058);
            } else if (ghost != null && !slot.hasItem()) {
                g.renderFakeItem(ghost, x, y);
                g.fill(RenderType.guiGhostRecipeOverlay(), x, y, x + 16, y + 16, 0xB4110B20);
            }
        }
        int watchX = leftPos + menu.slots.get(CatcherBlockEntity.WATCH_SLOT).x;
        g.fill(watchX - 1, topPos + CatcherMenu.MACHINE_Y + 18, watchX + 17, topPos + CatcherMenu.MACHINE_Y + 20, SLOT);
        g.fill(watchX - 1, topPos + CatcherMenu.MACHINE_Y + 18, watchX - 1 + (int) (18 * Mth.clamp(catcher.watchShare(), 0, 1)), topPos + CatcherMenu.MACHINE_Y + 20, 0xFFFF9DB4);
        picture(g, leftPos + PICTURE_X, topPos + PICTURE_Y, partialTick);
        values(g);
        wakeButton(g, mouseX, mouseY);
        gifts(g, mouseX, mouseY);
    }

    /** Nachthimmel mit dem Fänger und dem, was darin hängt oder hängen wird. */
    private void picture(GuiGraphics g, int x0, int y0, float partialTick) {
        List<Fear> fears = catcher.dream() != null ? catcher.dream().fears() : catcher.fears();
        float time = minecraft.level == null ? 0 : minecraft.level.getGameTime() % 24000 + partialTick;
        int mood = fears.isEmpty() ? 0x5A48A8 : Pen.mix(fears.getFirst().color, 0x3A2A7A, 0.45f);
        g.fillGradient(x0, y0, x0 + PICTURE_WIDTH, y0 + PICTURE_HEIGHT, 0xFF120C2A, 0xFF000000 | Pen.mix(mood, 0x1A1238, 0.35f));
        RandomSource random = RandomSource.create(3);
        for (int i = 0; i < 40; i++) {
            int x = x0 + random.nextInt(PICTURE_WIDTH);
            int y = y0 + random.nextInt(PICTURE_HEIGHT);
            float twinkle = 0.35f + 0.35f * Mth.sin(time * 0.08f + i * 1.7f);
            g.fill(x, y, x + 1, y + 1, Pen.argb(twinkle + 0.2f, 0xFFFFFF));
        }
        g.flush();
        g.enableScissor(x0, y0, x0 + PICTURE_WIDTH, y0 + PICTURE_HEIGHT);
        g.pose().pushPose();
        int tier = catcher.tier();
        // Kleine Fänger bleiben im Bild etwas kleiner als große.
        float scale = (26 + tier * 1.8f) / DreamMath.ringRadius(tier);
        g.pose().translate(x0 + PICTURE_WIDTH / 2f, y0 + PICTURE_HEIGHT * 0.44f, 150);
        g.pose().scale(scale, -scale, scale);
        Pen pen = new Pen(g.pose(), g.bufferSource(), LightTexture.FULL_BRIGHT);
        pen.inMenu = true;
        pen.turnX(6);
        pen.turnY(18 * Mth.sin(time * 0.02f));
        Lighting.setupForEntityInInventory();
        CatcherRenderer.draw(pen, tier, fears, time, canWake());
        if (!fears.isEmpty()) {
            float size = DreamMath.ringRadius(tier) * 0.85f;
            boolean there = catcher.dream() != null;
            pen.move(0, 0, 0.3f);
            // Vor dem Traum ist er nur eine kleine Ahnung.
            Creature.draw(pen, fears, catcher.beaten() ? Creature.Mood.WORN : there ? Creature.Mood.ANGRY : Creature.Mood.WORN, time, there ? size : size * 0.7f);
        }
        g.flush();
        Lighting.setupFor3DItems();
        g.pose().popPose();
        g.disableScissor();
        g.renderOutline(x0 - 1, y0 - 1, PICTURE_WIDTH + 2, PICTURE_HEIGHT + 2, SLOT_EDGE);
    }

    private void values(GuiGraphics g) {
        Nightmare dream = catcher.dream();
        int depth = dream == null ? catcher.depth() : dream.depth();
        int kinds = Math.max(1, dream == null ? catcher.fears().size() : dream.fears().size());
        double tired = catcher.dream() == null ? 1 : catcher.tired();
        int shards = (int) Math.round(DreamMath.shards(depth, kinds, tired) * DreamConfig.SHARDS.get());
        int pearls = DreamMath.pearls(depth, kinds);
        row(g, 40, "hits", Integer.toString(DreamMath.health(depth, kinds)), TEXT);
        row(g, 51, "courage", Integer.toString(catcher.courage()), TEXT);
        row(g, 62, "loot", pearls > 0 ? Component.translatable("gui.albtraumfaenger.loot.both", shards, pearls).getString()
                : Component.translatable("gui.albtraumfaenger.loot.shards", shards).getString(), TITLE);
        boolean good = dream != null || catcher.canDream();
        g.drawString(font, status(), leftPos + RIGHT_X, topPos + 77, good ? GOOD : WARN, false);
    }

    private void row(GuiGraphics g, int y, String key, String value, int color) {
        g.drawString(font, Component.translatable("gui.albtraumfaenger." + key), leftPos + RIGHT_X, topPos + y, MUTED, false);
        g.drawString(font, value, leftPos + RIGHT_X + RIGHT_WIDTH - font.width(value), topPos + y, color, false);
    }

    private Component status() {
        if (catcher.dream() != null) {
            return Component.translatable("gui.albtraumfaenger.status." + (catcher.beaten() ? "beaten" : "caught"));
        }
        if (catcher.fears().isEmpty()) {
            return Component.translatable("gui.albtraumfaenger.status.empty");
        }
        if (!catcher.enoughFear()) {
            return Component.translatable("gui.albtraumfaenger.status.more", DreamMath.fearCost(catcher.depth()));
        }
        return Component.translatable("gui.albtraumfaenger.status.sleep");
    }

    private void wakeButton(GuiGraphics g, int mouseX, int mouseY) {
        int x = leftPos + RIGHT_X;
        int y = topPos + WAKE_Y;
        boolean on = canWake();
        boolean hovered = on && overWake(mouseX, mouseY);
        g.fill(x, y, x + RIGHT_WIDTH, y + BUTTON_HEIGHT, hovered ? HOVER : on ? 0xFFFF7E9E : SLOT_EDGE);
        if (on) {
            g.fillGradient(x + 1, y + 1, x + RIGHT_WIDTH - 1, y + BUTTON_HEIGHT - 1, 0xFFA8325A, 0xFF6A1C42);
        } else {
            g.fill(x + 1, y + 1, x + RIGHT_WIDTH - 1, y + BUTTON_HEIGHT - 1, PANEL);
        }
        g.drawCenteredString(font, Component.translatable("gui.albtraumfaenger.wake"), x + RIGHT_WIDTH / 2, y + 3, on ? TEXT : DISABLED);
    }

    private void gifts(GuiGraphics g, int mouseX, int mouseY) {
        Gifts gifts = Gifts.of(minecraft.player);
        for (Fear fear : Fear.values()) {
            int x = leftPos + RIGHT_X + fear.ordinal() * GIFT_STEP;
            int y = topPos + GIFT_Y;
            boolean owned = gifts.owns(fear);
            boolean active = gifts.active(fear);
            g.fill(x, y, x + GIFT_SIZE, y + GIFT_SIZE, owned && giftAt(mouseX, mouseY) == fear ? HOVER : active ? 0xFF000000 | fear.glow : SLOT_EDGE);
            g.fill(x + 1, y + 1, x + GIFT_SIZE - 1, y + GIFT_SIZE - 1, active ? 0xFF000000 | Pen.mix(fear.color, 0x130D24, 0.55f) : PANEL);
            g.renderFakeItem(ModContent.SHARDS.get(fear).toStack(), x + 1, y + 1);
            if (!active) {
                g.fill(RenderType.guiGhostRecipeOverlay(), x + 1, y + 1, x + GIFT_SIZE - 1, y + GIFT_SIZE - 1, owned ? 0x90130D24 : 0xD8130D24);
            }
        }
    }

    // ---------------------------------------------------------------- Texte

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        Nightmare dream = catcher.dream();
        List<Fear> fears = catcher.fears();
        Component name = dream != null ? dream.title() : fears.isEmpty() ? title : new Nightmare(fears, 1).title();
        g.drawString(font, name, 9, 7, TITLE, false);
        Component net = Component.translatable("gui.albtraumfaenger.tier." + catcher.tier());
        g.drawString(font, net, imageWidth - 9 - font.width(net), 7, MUTED, false);
        g.drawString(font, Component.translatable("gui.albtraumfaenger.gifts"), RIGHT_X, 109, MUTED, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        if (!menu.getCarried().isEmpty()) {
            return;
        }
        if (hoveredSlot != null) {
            if (!hoveredSlot.hasItem() && hoveredSlot.index < CatcherBlockEntity.SLOTS) {
                g.renderTooltip(font, slotHint(hoveredSlot.index), mouseX, mouseY);
            }
            return;
        }
        Fear gift = giftAt(mouseX, mouseY);
        if (gift != null) {
            g.renderTooltip(font, giftHint(gift), mouseX, mouseY);
        } else if (inside(RIGHT_X, SLIDER_Y, RIGHT_WIDTH, BUTTON_HEIGHT, mouseX, mouseY)) {
            tip(g, "gui.albtraumfaenger.depth.hint", mouseX, mouseY, DreamMath.fearCost(catcher.depth()));
        } else if (inside(RIGHT_X, 40, RIGHT_WIDTH, 10, mouseX, mouseY)) {
            tip(g, "gui.albtraumfaenger.hits.hint", mouseX, mouseY);
        } else if (inside(RIGHT_X, 51, RIGHT_WIDTH, 10, mouseX, mouseY)) {
            tip(g, "gui.albtraumfaenger.courage.hint", mouseX, mouseY);
        } else if (inside(RIGHT_X, 62, RIGHT_WIDTH, 10, mouseX, mouseY)) {
            tip(g, "gui.albtraumfaenger.loot.hint", mouseX, mouseY);
        } else if (overWake(mouseX, mouseY)) {
            tip(g, "gui.albtraumfaenger.wake.hint", mouseX, mouseY);
        }
    }

    private void tip(GuiGraphics g, String key, int mouseX, int mouseY, Object... args) {
        g.renderTooltip(font, font.split(Component.translatable(key, args), 190), mouseX, mouseY);
    }

    private List<FormattedCharSequence> slotHint(int slot) {
        List<FormattedCharSequence> lines = new ArrayList<>();
        if (slot < CatcherBlockEntity.NET_SLOT) {
            if (slot >= DreamMath.fearSlots(catcher.tier())) {
                return font.split(Component.translatable("gui.albtraumfaenger.slot.locked"), 190);
            }
            lines.addAll(font.split(Component.translatable("gui.albtraumfaenger.slot.fear"), 210));
            for (Fear fear : Fear.values()) {
                lines.add(Component.translatable("gui.albtraumfaenger.fear_from", Component.translatable("fear.albtraumfaenger." + fear.key()).withStyle(s -> s.withColor(fear.glow)),
                        Component.translatable("fear.albtraumfaenger." + fear.key() + ".items")).withStyle(ChatFormatting.GRAY).getVisualOrderText());
            }
            return lines;
        }
        String key = switch (slot) {
            case CatcherBlockEntity.NET_SLOT -> "net";
            case CatcherBlockEntity.PLUSH_SLOT -> "plush";
            case CatcherBlockEntity.WATCH_SLOT -> "watch";
            default -> "output";
        };
        return font.split(Component.translatable("gui.albtraumfaenger.slot." + key), 190);
    }

    private List<FormattedCharSequence> giftHint(Fear fear) {
        Gifts gifts = Gifts.of(minecraft.player);
        List<FormattedCharSequence> lines = new ArrayList<>();
        lines.add(Component.translatable("gift.albtraumfaenger." + fear.key()).withStyle(s -> s.withColor(fear.glow)).getVisualOrderText());
        lines.addAll(font.split(Component.translatable("gift.albtraumfaenger." + fear.key() + ".text"), 190));
        Component state = gifts.owns(fear) ? Component.translatable("gui.albtraumfaenger.gift." + (gifts.active(fear) ? "on" : "off")).withStyle(ChatFormatting.GREEN)
                : Component.translatable("gui.albtraumfaenger.gift.missing", Component.translatable("fear.albtraumfaenger." + fear.key()), DreamMath.GIFT_DEPTH).withStyle(ChatFormatting.GRAY);
        lines.addAll(font.split(state, 190));
        return lines;
    }
}
