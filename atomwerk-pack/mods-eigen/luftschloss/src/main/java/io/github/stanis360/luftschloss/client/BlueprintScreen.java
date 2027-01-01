package io.github.stanis360.luftschloss.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.luftschloss.build.Model;
import io.github.stanis360.luftschloss.net.SavePlanPayload;
import io.github.stanis360.luftschloss.net.StockPayload;
import io.github.stanis360.luftschloss.net.StockRequestPayload;
import io.github.stanis360.luftschloss.net.UndoPayload;
import io.github.stanis360.luftschloss.plan.BuildKind;
import io.github.stanis360.luftschloss.plan.Carving;
import io.github.stanis360.luftschloss.plan.Clean;
import io.github.stanis360.luftschloss.plan.Finish;
import io.github.stanis360.luftschloss.plan.Lamp;
import io.github.stanis360.luftschloss.plan.Option;
import io.github.stanis360.luftschloss.plan.Plan;
import io.github.stanis360.luftschloss.plan.RoofKind;
import io.github.stanis360.luftschloss.plan.Sketch;
import io.github.stanis360.luftschloss.plan.Style;
import io.github.stanis360.luftschloss.plan.Template;
import io.github.stanis360.luftschloss.plan.Wish;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/** Das Zeichenbrett: Vorlagen, Anpassen, Zeichnen und Material, rechts dreht sich immer die Vorschau. */
public final class BlueprintScreen extends Screen {
    enum Tab { TEMPLATES, ADJUST, BLOCKS, DRAW, MATERIAL }

    private static final int PANEL = 172;
    private static final int HEAD = 20;
    private static final int FOOT = 26;
    private static final int BACK = 0xF00D2136;
    private static final int SIDE = 0xF0122B45;
    private static final int GRID = 0x14A8D4FF;
    private static final int LINE = 0xFF3E6A94;
    private static final int TEXT = 0xFFE8F3FF;
    private static final int DIM = 0xFF9DBCD8;
    private static final int HOVER = 0x405FA8E8;
    private static final int ACTIVE = 0xFF2F78B7;
    private static final int GO = 0xFF2C9159;
    private static final int[] FLOOR_COLORS = {0, 0xFFD5DEE8, 0xFFB4C4D6, 0xFF92A9C2, 0xFF738EAC, 0xFF577494, 0xFF405C7B, 0xFF2D4662, 0xFF1E334B};

    static Tab tab = Tab.TEMPLATES;
    @Nullable
    private static StockPayload stock;

    /** Bereich auf dem Bildschirm, der auf Klicks reagiert. Wird bei jedem Bild neu aufgebaut. */
    private record Hot(int x, int y, int w, int h, Runnable click) {
        boolean has(double mx, double my) {
            return mx >= x && my >= y && mx < x + w && my < y + h;
        }
    }

    private record Slide(int x, int y, int w, int now, int min, int max, java.util.function.IntConsumer set) {}

    private Plan plan;
    private final List<Hot> hots = new ArrayList<>();
    private final List<Slide> slides = new ArrayList<>();
    @Nullable
    private Slide held;
    @Nullable
    private Component tip;
    private int mouseX;
    private int mouseY;
    private EditBox wish;
    private Component answer = Component.empty();

    private float yaw = 32;
    private float pitch = 26;
    private float zoom = 1;
    private boolean turning;
    private boolean touched;
    private Plan shown;
    private long changed;

    /** 1 bis 8 Stockwerke, dann Garten, Teich, Weg, Tür, 0 löscht. */
    private int tool = 1;
    private boolean freehand;
    private boolean mirror;
    private final byte[] cells;
    private final Deque<byte[]> undo = new ArrayDeque<>();
    private int dragX = -1;
    private int dragZ = -1;
    private int lastX;
    private int lastZ;
    private int gridX;
    private int gridY;
    private int cell;
    private int scroll;
    private static Finish.Part part = Finish.Part.WALL;
    private static Template.Group group = Template.Group.CLEAN;
    /** Welche Gebäudearten unter Anpassen stehen: Reinraum-Fabriken oder alle anderen. */
    private static boolean cleanKinds;

    public BlueprintScreen(@Nullable Plan plan) {
        super(Component.translatable("item.luftschloss.blueprint"));
        this.plan = plan != null ? plan : Template.CLEAN_STARTER.plan;
        cleanKinds = this.plan.kind().clean();
        this.shown = this.plan;
        this.cells = this.plan.sketch().copy();
        if (plan != null && tab == Tab.TEMPLATES) {
            tab = plan.kind() == BuildKind.SKETCH ? Tab.DRAW : Tab.ADJUST;
        }
    }

    static void stock(StockPayload payload) {
        stock = payload;
    }

    @Override
    protected void init() {
        String old = wish == null ? "" : wish.getValue();
        wish = new EditBox(font, PANEL + 8, HEAD + 5, width - PANEL - 16, 16, Component.translatable("luftschloss.wish"));
        wish.setMaxLength(120);
        wish.setHint(Component.translatable("luftschloss.wish").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        wish.setValue(old);
        addRenderableWidget(wish);
        ask();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        if (touched && !plan.isEmpty()) {
            PacketDistributor.sendToServer(new SavePlanPayload(plan));
        }
    }

    private void change(Plan next) {
        if (!next.equals(plan)) {
            plan = next;
            cleanKinds = plan.kind().clean();
            changed = System.currentTimeMillis();
        }
        touched = true;
    }

    private void ask() {
        if (!plan.isEmpty()) {
            PacketDistributor.sendToServer(new StockRequestPayload(List.copyOf(Model.of(plan).materials().keySet().stream().limit(256).toList())));
        }
    }

    private void place() {
        if (plan.isEmpty()) {
            return;
        }
        // Zuerst speichern: Die Vorschau in der Welt liest den Plan vom Gegenstand
        PacketDistributor.sendToServer(new SavePlanPayload(plan));
        touched = false;
        var player = Minecraft.getInstance().player;
        var hand = player == null ? null : io.github.stanis360.luftschloss.item.BlueprintItem.hand(player);
        if (hand != null) {
            player.getItemInHand(hand).set(io.github.stanis360.luftschloss.Luftschloss.PLAN.get(), plan);
        }
        onClose();
        Ghost.show();
    }

    // ---------------------------------------------------------------- Bausteine der Oberfläche

    private boolean over(int x, int y, int w, int h) {
        return mouseX >= x && mouseY >= y && mouseX < x + w && mouseY < y + h;
    }

    private void hot(int x, int y, int w, int h, @Nullable Component tooltip, Runnable click) {
        hots.add(new Hot(x, y, w, h, click));
        if (tooltip != null && over(x, y, w, h)) {
            tip = tooltip;
        }
    }

    private void button(GuiGraphics g, int x, int y, int w, int h, Component label, int color, @Nullable Component tooltip, Runnable click) {
        g.fill(x, y, x + w, y + h, color);
        if (over(x, y, w, h)) {
            g.fill(x, y, x + w, y + h, HOVER);
        }
        g.renderOutline(x, y, w, h, LINE);
        String text = font.plainSubstrByWidth(label.getString(), w - 4);
        g.drawString(font, text, x + (w - font.width(text)) / 2, y + (h - 8) / 2 + 1, TEXT, false);
        hot(x, y, w, h, tooltip, click);
    }

    private void icon(GuiGraphics g, int x, int y, int size, ItemStack stack, boolean on, Component tooltip, Runnable click) {
        g.fill(x, y, x + size, y + size, on ? ACTIVE : 0x60081626);
        if (over(x, y, size, size)) {
            g.fill(x, y, x + size, y + size, HOVER);
        }
        g.renderOutline(x, y, size, size, on ? TEXT : LINE);
        g.renderItem(stack, x + (size - 16) / 2, y + (size - 16) / 2);
        hot(x, y, size, size, tooltip, click);
    }

    private void slider(GuiGraphics g, int x, int y, int w, String key, int value, int min, int max, java.util.function.IntConsumer set) {
        g.drawString(font, Component.translatable(key), x, y + 2, DIM, false);
        int from = x + 62;
        int length = w - 62 - 20;
        g.fill(from, y + 5, from + length, y + 7, LINE);
        int knob = from + (max == min ? 0 : (value - min) * (length - 6) / (max - min));
        g.fill(knob, y + 1, knob + 6, y + 11, over(from, y, length, 12) || held != null && held.y == y ? TEXT : 0xFF8FC7FF);
        g.drawString(font, String.valueOf(value), x + w - font.width(String.valueOf(value)), y + 2, TEXT, false);
        if (max > min) {
            slides.add(new Slide(from, y, length, value, min, max, set));
        }
    }

    // ---------------------------------------------------------------- Zeichnen

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        g.fill(0, 0, width, height, BACK);
        for (int x = PANEL; x < width; x += 12) {
            g.fill(x, HEAD, x + 1, height, GRID);
        }
        for (int y = HEAD; y < height; y += 12) {
            g.fill(PANEL, y, width, y + 1, GRID);
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        mouseX = mx;
        mouseY = my;
        hots.clear();
        slides.clear();
        tip = null;
        wish.visible = tab != Tab.DRAW;
        if (!plan.equals(shown) && System.currentTimeMillis() - changed > 90) {
            shown = plan;
            ask();
        }
        renderBackground(g, mx, my, partial);
        if (tab != Tab.DRAW) {
            preview(g, PANEL, HEAD + 24, width - PANEL, height - HEAD - 24, partial);
        }
        g.fill(0, HEAD, PANEL, height, SIDE);
        g.fill(PANEL, HEAD, PANEL + 1, height, LINE);
        g.fill(0, 0, width, HEAD, 0xFF081626);
        g.fill(0, HEAD, width, HEAD + 1, LINE);
        tabs(g);
        switch (tab) {
            case TEMPLATES -> templates(g);
            case ADJUST -> adjust(g);
            case BLOCKS -> blocks(g);
            case DRAW -> draw(g, partial);
            case MATERIAL -> material(g);
        }
        footer(g);
        wish.render(g, mx, my, partial);
        if (tab != Tab.DRAW && !answer.getString().isEmpty()) {
            g.drawString(font, answer, PANEL + 10, HEAD + 25, 0xFFFFD98A, false);
        }
        if (tip != null) {
            g.renderTooltip(font, font.split(tip, 200), mx, my);
        }
    }

    private void tabs(GuiGraphics g) {
        int w = Math.min(90, width / Tab.values().length);
        for (Tab t : Tab.values()) {
            int x = t.ordinal() * w;
            if (t == tab) {
                g.fill(x, 0, x + w, HEAD, ACTIVE);
            } else if (over(x, 0, w, HEAD)) {
                g.fill(x, 0, x + w, HEAD, HOVER);
            }
            Component name = Component.translatable("luftschloss.tab." + t.name().toLowerCase(Locale.ROOT));
            g.drawCenteredString(font, name, x + w / 2, 6, t == tab ? TEXT : DIM);
            hot(x, 0, w, HEAD, null, () -> {
                tab = t;
                scroll = 0;
                if (t == Tab.DRAW) {
                    change(plan.kind() == BuildKind.SKETCH ? plan : plan.withKind(BuildKind.SKETCH).withSketch(Sketch.of(cells)));
                }
            });
        }
    }

    private void footer(GuiGraphics g) {
        int y = height - FOOT + 4;
        button(g, 6, y, 78, 18, Component.translatable("luftschloss.place"), plan.isEmpty() ? 0xFF33475C : GO, Component.translatable("luftschloss.place.tip"), this::place);
        button(g, 88, y, 78, 18, Component.translatable("luftschloss.undo"), SIDE, Component.translatable("luftschloss.undo.tip"), () -> {
            PacketDistributor.sendToServer(new UndoPayload());
            onClose();
        });
    }

    private void templates(GuiGraphics g) {
        int slot = 0;
        for (Template.Group one : Template.Group.SHOWN) {
            icon(g, 5 + slot++ * 18, HEAD + 5, 18, new ItemStack(one.icon), group == one, Component.translatable(one.key()), () -> {
                group = one;
                scroll = 0;
            });
        }
        g.drawString(font, Component.translatable(group.key()), 7, HEAD + 29, DIM, false);
        List<Template> list = group.templates();
        int top = HEAD + 40;
        int step = 19;
        int room = height - FOOT - top;
        scroll = Mth.clamp(scroll, 0, Math.max(0, list.size() * step - room));
        g.enableScissor(0, top, PANEL, height - FOOT);
        for (int i = 0; i < list.size(); i++) {
            Template t = list.get(i);
            int y = top + i * step - scroll;
            if (y < top - step || y > height - FOOT) {
                continue;
            }
            boolean on = plan.equals(t.plan.withFinish(plan.finish()));
            g.fill(5, y, PANEL - 5, y + step - 2, on ? ACTIVE : 0x60081626);
            if (over(5, y, PANEL - 10, step - 2)) {
                g.fill(5, y, PANEL - 5, y + step - 2, HOVER);
            }
            g.renderItem(new ItemStack(t.icon), 7, y + (step - 18) / 2);
            g.drawString(font, font.plainSubstrByWidth(Component.translatable(t.key()).getString(), PANEL - 48), 27, y + (step - 10) / 2, TEXT, false);
            if (t.plan.accent() >= 0) {
                g.fill(PANEL - 17, y + 5, PANEL - 9, y + 13, 0xFF000000 | DyeColor.byId(t.plan.accent()).getTextureDiffuseColor());
            }
            if (y >= top - 6 && y + step - 8 <= height - FOOT) {
                hot(5, y, PANEL - 10, step - 2, null, () -> {
                    answer = Component.empty();
                    change(t.plan.withFinish(plan.finish())); // eigene Blöcke bleiben
                });
            }
        }
        g.disableScissor();
    }

    private void adjust(GuiGraphics g) {
        int x0 = 6;
        int y = HEAD + 5;
        int i = 0;
        for (BuildKind kind : BuildKind.values()) {
            if (kind == BuildKind.SKETCH || kind.clean() != cleanKinds) {
                continue;
            }
            icon(g, x0 + i % 10 * 16, y + i / 10 * 17, 16, new ItemStack(kind.icon), plan.kind() == kind, Component.translatable(kind.key()),
                    () -> change(kind.clean() && !plan.kind().clean() ? plan.withKind(kind).withStyle(Style.CLEANROOM).withAccent(Plan.NO_ACCENT) : plan.withKind(kind)));
            i++;
        }
        // Letztes Feld der dritten Reihe schaltet um
        icon(g, x0 + 9 * 16, y + 2 * 17, 16, new ItemStack(Items.ENDER_EYE), false,
                Component.translatable(cleanKinds ? "luftschloss.kinds.other" : "luftschloss.kinds.clean"), () -> cleanKinds = !cleanKinds);
        y += 54;
        i = 0;
        for (Style style : Style.values()) {
            ItemStack face = new ItemStack(style == Style.COLORFUL ? Items.MAGENTA_CONCRETE : style == Style.CLEANROOM ? Clean.STRIP.block() : style == Style.TIMBER ? style.frame : style.wall);
            icon(g, x0 + i % 10 * 16, y + i / 10 * 17, 16, face, plan.style() == style, Component.translatable(style.key()), () -> change(plan.withStyle(style)));
            i++;
        }
        y += 38;
        for (int a = -1; a < 16; a++) {
            int x = x0 + (a + 1) * 9 + (a >= 0 ? 4 : 0);
            int accent = a;
            if (a < 0) {
                g.drawString(font, "×", x + 2, y + 1, TEXT, false);
            } else {
                g.fill(x, y, x + 8, y + 10, 0xFF000000 | DyeColor.byId(a).getTextureDiffuseColor());
            }
            if (plan.accent() == a || over(x, y, 9, 10)) {
                g.renderOutline(x - 1, y - 1, a < 0 ? 11 : 10, 12, plan.accent() == a ? 0xFFFFFFFF : 0xFF8FC7FF);
            }
            Component name = a < 0 ? Component.translatable("luftschloss.accent.none")
                    : Component.translatable("luftschloss.accent", Component.translatable("color.minecraft." + DyeColor.byId(a).getName()));
            hot(x, y, 9, 11, name, () -> change(plan.withAccent(accent)));
        }
        y += 15;
        BuildKind k = plan.kind();
        if (k != BuildKind.SKETCH) {
            slider(g, x0, y, PANEL - 12, k.round() ? "luftschloss.diameter" : "luftschloss.width", plan.width(), k.minWidth, k.maxWidth, v -> change(plan.withSize(v, plan.depth(), plan.floors())));
            y += 13;
            if (!k.round()) {
                slider(g, x0, y, PANEL - 12, "luftschloss.depth", plan.depth(), k.minDepth, k.maxDepth, v -> change(plan.withSize(plan.width(), v, plan.floors())));
            }
            y += 13;
            slider(g, x0, y, PANEL - 12, k.storey() == 0 && (k.industrial() || k == BuildKind.HALL) ? "luftschloss.height" : "luftschloss.floors", plan.floors(), k.minFloors, k.maxFloors, v -> change(plan.withSize(plan.width(), plan.depth(), v)));
            y += 15;
        }
        for (Option option : Option.values()) {
            Item item = switch (option) {
                case FURNITURE -> Items.CRAFTING_TABLE;
                case GARDEN -> Items.OXEYE_DAISY;
                case ISLAND -> Items.GRASS_BLOCK;
                case TOWER -> Items.LIGHTNING_ROD;
                case CHIMNEY -> Items.CAMPFIRE;
                case BALCONY -> Items.OAK_FENCE;
                case CELLAR -> Items.LADDER;
            };
            int x = x0 + option.ordinal() * 20;
            boolean allowed = k.allows(option);
            Component name = Component.translatable("luftschloss.option." + option.name().toLowerCase(Locale.ROOT));
            icon(g, x, y, 19, new ItemStack(item), allowed && plan.has(option), allowed ? name : Component.translatable("luftschloss.option.no", name),
                    () -> change(plan.withOptions(plan.options() ^ option.bit())));
            if (!allowed) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.fill(x, y, x + 19, y + 19, 0xB0122B45);
                g.pose().popPose();
            }
        }
        y += 22;
        Component roof = Component.translatable("luftschloss.roof", Component.translatable("luftschloss.roof." + plan.roof().name().toLowerCase(Locale.ROOT)));
        button(g, x0, y, 98, 17, roof, k.roofChoice ? 0x60081626 : 0xFF33475C, Component.translatable("luftschloss.roof.tip"),
                () -> change(plan.withRoof(plan.roof().next(k))));
        button(g, x0 + 101, y, 58, 17, Component.translatable("luftschloss.dice"), 0xFF9A5B1E, Component.translatable("luftschloss.dice.tip"),
                () -> change(plan.withSeed(ThreadLocalRandom.current().nextInt(100_000))));
        y += 20;
        button(g, x0, y, 159, 17, Component.translatable("luftschloss.surprise"), 0xFF6B3F8F, Component.translatable("luftschloss.surprise.tip"), () -> {
            answer = Component.empty();
            Plan rolled = Wish.random(new Random());
            change(rolled.withFinish(rolled.finish().withLamp(plan.finish().lamp())));
        });
    }

    // ---------------------------------------------------------------- Lampen und Betonmuster

    private void blocks(GuiGraphics g) {
        int x0 = 6;
        int y = HEAD + 5;
        Finish finish = plan.finish();
        g.drawString(font, font.plainSubstrByWidth(Component.translatable("luftschloss.lamps", Component.translatable(finish.lamp().key())).getString(), PANEL - 10), x0, y, DIM, false);
        y += 11;
        int i = 0;
        for (Lamp lamp : Lamp.choices()) {
            ItemStack face = lamp == Lamp.AUTO ? new ItemStack(Items.NETHER_STAR) : new ItemStack(lamp.state(lamp.colored && plan.accent() < 0 ? DyeColor.LIGHT_BLUE.getId() : plan.accent()).getBlock());
            icon(g, x0 + i++ * 18, y, 17, face, finish.lamp() == lamp, Component.translatable(lamp.key()), () -> change(plan.withFinish(plan.finish().withLamp(lamp))));
        }
        y += 22;
        for (Finish.Part one : Finish.Part.values()) {
            button(g, x0 + one.ordinal() * 54, y, 52, 14, Component.translatable("luftschloss.part." + one.name().toLowerCase(Locale.ROOT)), one == part ? ACTIVE : 0x60081626,
                    Component.translatable("luftschloss.part." + one.name().toLowerCase(Locale.ROOT) + ".tip"), () -> part = one);
        }
        y += 17;
        List<Carving> all = Carving.choices();
        g.drawString(font, font.plainSubstrByWidth(Component.translatable(finish.pattern(part).key()).getString(), PANEL - 10), x0, y, TEXT, false);
        y += 10;
        i = 0;
        Carving big = finish.pattern(part);
        for (Carving carving : all) {
            int x = x0 + i % 10 * 16;
            int at = y + i / 10 * 16;
            Component name = Component.translatable(carving.key());
            Runnable click = () -> change(plan.withFinish(plan.finish().with(part, carving)));
            if (carving == Carving.AUTO) {
                icon(g, x, at, 16, new ItemStack(Items.NETHER_STAR), big == carving, name, click);
            } else {
                // Flach gezeichnet, sonst sehen die feinen Muster alle gleich aus
                g.blit(x, at, 0, 15, 15, face(carving));
                hot(x, at, 16, 16, name, click);
                if (finish.pattern(part) == carving || over(x, at, 16, 16)) {
                    g.renderOutline(x - 1, at - 1, 17, 17, finish.pattern(part) == carving ? 0xFFFFD98A : TEXT);
                }
            }
            big = over(x, at, 16, 16) ? carving : big;
            i++;
        }
        y += (all.size() + 9) / 10 * 16 + 2;
        if (all.size() <= 2) {
            for (var line : font.split(Component.translatable("luftschloss.pattern.none"), PANEL - 12)) {
                g.drawString(font, line, x0, y, DIM, false);
                y += 10;
            }
            return;
        }
        button(g, x0, y, 159, 14, Component.translatable("luftschloss.pattern.roll"), 0xFF9A5B1E, Component.translatable("luftschloss.pattern.roll.tip"),
                () -> change(plan.withFinish(plan.finish().roll(new Random()))));
        y += 18;
        if (y + 32 < height - FOOT) {
            var sprite = face(big == Carving.AUTO ? plan.finish().resolve(part, plan.style(), plan.seed()) : big);
            for (int n = 0; n < 5; n++) {
                g.blit(x0 + n * 32, y, 0, 32, 32, sprite);
            }
        }
    }

    private static net.minecraft.client.renderer.texture.TextureAtlasSprite face(Carving carving) {
        return Minecraft.getInstance().getBlockRenderer().getBlockModel(carving.block(DyeColor.WHITE).defaultBlockState()).getParticleIcon(net.neoforged.neoforge.client.model.data.ModelData.EMPTY);
    }

    // ---------------------------------------------------------------- Grundriss zeichnen

    private void draw(GuiGraphics g, float partial) {
        int x0 = 6;
        int y = HEAD + 6;
        g.drawString(font, Component.translatable("luftschloss.draw.floors"), x0, y, DIM, false);
        y += 11;
        for (int f = 1; f <= Sketch.MAX_FLOORS; f++) {
            int x = x0 + (f - 1) * 20;
            int floor = f;
            g.fill(x, y, x + 19, y + 17, FLOOR_COLORS[f]);
            g.drawString(font, String.valueOf(f), x + 7, y + 5, f < 4 ? 0xFF10202F : TEXT, false);
            if (tool == f || over(x, y, 19, 17)) {
                g.renderOutline(x - 1, y - 1, 21, 19, tool == f ? 0xFFFFD98A : TEXT);
            }
            hot(x, y, 19, 17, Component.translatable("luftschloss.draw.floors.tip", f), () -> tool = floor);
        }
        y += 22;
        int[] codes = {Sketch.GARDEN, Sketch.POND, Sketch.PATH, Sketch.DOOR, 0};
        Item[] icons = {Items.GRASS_BLOCK, Items.WATER_BUCKET, Items.GRAVEL, Items.OAK_DOOR, Items.BARRIER};
        String[] names = {"garden", "pond", "path", "door", "erase"};
        for (int i = 0; i < codes.length; i++) {
            int code = codes[i];
            icon(g, x0 + i * 20, y, 19, new ItemStack(icons[i]), tool == code, Component.translatable("luftschloss.draw." + names[i]), () -> tool = code);
        }
        button(g, x0 + 104, y, 55, 19, Component.translatable("luftschloss.draw.back"), SIDE, null, this::undoStroke);
        y += 24;
        button(g, x0, y, 78, 16, Component.translatable(freehand ? "luftschloss.draw.brush" : "luftschloss.draw.rect"), 0x60081626,
                Component.translatable("luftschloss.draw.mode.tip"), () -> freehand = !freehand);
        button(g, x0 + 81, y, 78, 16, Component.translatable(mirror ? "luftschloss.draw.mirror.on" : "luftschloss.draw.mirror.off"), mirror ? ACTIVE : 0x60081626,
                Component.translatable("luftschloss.draw.mirror.tip"), () -> mirror = !mirror);
        y += 20;
        preview(g, 0, y, PANEL, height - FOOT - y, partial);

        cell = Math.max(3, Math.min((height - HEAD - 34) / Sketch.SIZE, (width - PANEL - 16) / Sketch.SIZE));
        int size = cell * Sketch.SIZE;
        gridX = PANEL + (width - PANEL - size) / 2;
        gridY = HEAD + 14;
        g.drawCenteredString(font, Component.translatable("luftschloss.draw.back_side"), gridX + size / 2, gridY - 10, DIM);
        g.drawCenteredString(font, Component.translatable("luftschloss.draw.front"), gridX + size / 2, gridY + size + 4, 0xFFFFD98A);
        g.fill(gridX, gridY, gridX + size, gridY + size, 0xA0061120);
        for (int x = 0; x < Sketch.SIZE; x++) {
            for (int z = 0; z < Sketch.SIZE; z++) {
                byte value = cells[z * Sketch.SIZE + x];
                if (value != 0) {
                    g.fill(gridX + x * cell, gridY + z * cell, gridX + (x + 1) * cell, gridY + (z + 1) * cell, color(value));
                }
            }
        }
        for (int i = 0; i <= Sketch.SIZE; i++) {
            int color = i == Sketch.SIZE / 2 ? 0x80FFD98A : i % 8 == 0 ? 0x509DBCD8 : 0x189DBCD8;
            g.fill(gridX + i * cell, gridY, gridX + i * cell + 1, gridY + size, color);
            g.fill(gridX, gridY + i * cell, gridX + size, gridY + i * cell + 1, i == Sketch.SIZE / 2 ? 0x509DBCD8 : color);
        }
        int cx = cellAt(mouseX, gridX);
        int cz = cellAt(mouseY, gridY);
        if (dragX >= 0 && !freehand && tool != Sketch.DOOR) {
            frame(g, dragX, dragZ, Mth.clamp(cx, 0, Sketch.SIZE - 1), Mth.clamp(cz, 0, Sketch.SIZE - 1));
        } else if (inGrid(cx, cz)) {
            frame(g, cx, cz, cx, cz);
        }
        if (plan.isEmpty() && dragX < 0) {
            int ty = gridY + size / 2 - 14;
            for (var line : font.split(Component.translatable("luftschloss.draw.help"), size - 20)) {
                g.drawString(font, line, gridX + (size - font.width(line)) / 2, ty, TEXT, true);
                ty += 11;
            }
        }
    }

    private void frame(GuiGraphics g, int ax, int az, int bx, int bz) {
        int x0 = Math.min(ax, bx);
        int z0 = Math.min(az, bz);
        int x1 = Math.max(ax, bx) + 1;
        int z1 = Math.max(az, bz) + 1;
        g.renderOutline(gridX + x0 * cell, gridY + z0 * cell, (x1 - x0) * cell + 1, (z1 - z0) * cell + 1, 0xFFFFD98A);
        if (mirror) {
            g.renderOutline(gridX + (Sketch.SIZE - x1) * cell, gridY + z0 * cell, (x1 - x0) * cell + 1, (z1 - z0) * cell + 1, 0x90FFD98A);
        }
        if (dragX >= 0) {
            String text = x1 - x0 + "×" + (z1 - z0);
            g.drawString(font, text, mouseX + 8, mouseY - 10, 0xFFFFD98A, true);
        }
    }

    private static int color(byte value) {
        if ((value & Sketch.DOOR) != 0) {
            return 0xFFE8A33C;
        }
        return switch (value) {
            case Sketch.GARDEN -> 0xFF5E9E4A;
            case Sketch.POND -> 0xFF3B7FD0;
            case Sketch.PATH -> 0xFFB09A78;
            default -> FLOOR_COLORS[value];
        };
    }

    private int cellAt(double mouse, int start) {
        return Mth.floor((mouse - start) / Math.max(1, cell));
    }

    private static boolean inGrid(int x, int z) {
        return x >= 0 && z >= 0 && x < Sketch.SIZE && z < Sketch.SIZE;
    }

    private void paint(int ax, int az, int bx, int bz) {
        for (int x = Math.min(ax, bx); x <= Math.max(ax, bx); x++) {
            for (int z = Math.min(az, bz); z <= Math.max(az, bz); z++) {
                dot(x, z);
                if (mirror) {
                    dot(Sketch.SIZE - 1 - x, z);
                }
            }
        }
        change(plan.withSketch(Sketch.of(cells)));
    }

    private void dot(int x, int z) {
        if (!inGrid(x, z)) {
            return;
        }
        int i = z * Sketch.SIZE + x;
        if (tool == Sketch.DOOR) {
            int type = cells[i] & ~Sketch.DOOR;
            cells[i] = type >= 1 && type <= Sketch.MAX_FLOORS ? (byte) (cells[i] ^ Sketch.DOOR) : cells[i];
        } else {
            cells[i] = (byte) tool;
        }
    }

    private void remember() {
        undo.push(cells.clone());
        if (undo.size() > 40) {
            undo.removeLast();
        }
    }

    private void undoStroke() {
        if (!undo.isEmpty()) {
            System.arraycopy(undo.pop(), 0, cells, 0, cells.length);
            change(plan.withSketch(Sketch.of(cells)));
        }
    }

    // ---------------------------------------------------------------- Material

    private void material(GuiGraphics g) {
        Map<Item, Integer> need = plan.isEmpty() ? Map.of() : Model.of(shown).materials();
        Map<Item, Integer> have = new HashMap<>();
        if (stock != null) {
            for (int i = 0; i < stock.items().size(); i++) {
                have.put(stock.items().get(i), stock.counts().get(i));
            }
        }
        boolean free = stock != null && stock.free();
        int y = HEAD + 5;
        Component head = Component.translatable(free ? "luftschloss.material.free" : stock != null && stock.linked() ? "luftschloss.material.linked" : "luftschloss.material.inventory");
        for (var line : font.split(head, PANEL - 12)) {
            g.drawString(font, line, 6, y, DIM, false);
            y += 10;
        }
        y += 3;
        int top = y;
        int room = height - FOOT - y;
        scroll = Mth.clamp(scroll, 0, Math.max(0, need.size() * 18 - room));
        g.enableScissor(0, top, PANEL, height - FOOT);
        y -= scroll;
        for (Map.Entry<Item, Integer> e : need.entrySet()) {
            if (y > top - 18 && y < height - FOOT) {
                int got = have.getOrDefault(e.getKey(), 0);
                g.renderItem(new ItemStack(e.getKey()), 6, y);
                String count = free ? String.valueOf(e.getValue()) : amount(got) + "/" + e.getValue();
                g.drawString(font, count, PANEL - 6 - font.width(count), y + 4, free || got >= e.getValue() ? 0xFF7CE08A : 0xFFFF9E8A, false);
                g.drawString(font, font.plainSubstrByWidth(e.getKey().getDescription().getString(), PANEL - 38 - font.width(count)), 26, y + 4, TEXT, false);
                if (y >= top && over(4, y, PANEL - 8, 18)) {
                    tip = e.getKey().getDescription();
                }
            }
            y += 18;
        }
        g.disableScissor();
    }

    private static String amount(int n) {
        return n >= 1_000_000 ? n / 1_000_000 + "M" : n >= 10_000 ? n / 1000 + "k" : String.valueOf(n);
    }

    // ---------------------------------------------------------------- Vorschau

    private void preview(GuiGraphics g, int x, int y, int w, int h, float partial) {
        if (shown.isEmpty()) {
            return;
        }
        ModelMesh mesh = ModelMesh.get(shown);
        if (mesh == null) {
            return;
        }
        Model model = mesh.model;
        float sx = model.max.getX() - model.min.getX() + 1;
        float sy = model.max.getY() - model.min.getY() + 1;
        float sz = model.max.getZ() - model.min.getZ() + 1;
        float flat = (float) Math.sqrt(sx * sx + sz * sz);
        double tilt = Math.toRadians(pitch);
        float high = (float) (sy * Math.cos(tilt) + flat * Math.sin(tilt));
        float scale = Math.min((w - 16) / flat, (h - 16) / high) * zoom;
        g.flush();
        g.enableScissor(x, y, x + w, y + h);
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x + w / 2f, y + h / 2f, 400);
        pose.scale(scale, -scale, scale);
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.translate(-(model.min.getX() + model.max.getX()) / 2f, -(model.min.getY() + model.max.getY() + 1) / 2f, -(model.min.getZ() + model.max.getZ()) / 2f);
        RenderSystem.enableDepthTest();
        mesh.draw(pose);
        pose.popPose();
        g.disableScissor();
        RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        if (tab != Tab.DRAW) {
            String size = (int) sx + "×" + (int) sz + "×" + (int) sy + "   " + model.solid + " ";
            Component text = Component.literal(size).append(Component.translatable("luftschloss.blocks"));
            g.drawString(font, text, width - 6 - font.width(text), height - 12, DIM, false);
        }
    }

    // ---------------------------------------------------------------- Eingaben

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) {
            return true;
        }
        setFocused(null);
        for (Slide slide : slides) {
            if (mx >= slide.x - 3 && mx < slide.x + slide.w + 3 && my >= slide.y && my < slide.y + 12) {
                held = slide;
                slide(mx);
                return true;
            }
        }
        for (Hot hot : List.copyOf(hots)) {
            if (hot.has(mx, my)) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
                hot.click.run();
                return true;
            }
        }
        if (tab == Tab.DRAW && button <= 1) {
            int x = cellAt(mx, gridX);
            int z = cellAt(my, gridY);
            if (inGrid(x, z)) {
                remember();
                dragX = x;
                dragZ = z;
                lastX = x;
                lastZ = z;
                if (button == 1) {
                    // Rechte Maustaste löscht immer
                    int old = tool;
                    tool = 0;
                    paint(x, z, x, z);
                    tool = old;
                    dragX = -1;
                } else if (freehand || tool == Sketch.DOOR) {
                    paint(x, z, x, z);
                }
                return true;
            }
        }
        turning = mx > PANEL || tab == Tab.DRAW;
        return turning;
    }

    private void slide(double mx) {
        if (held != null) {
            double t = Mth.clamp((mx - held.x - 3) / (held.w - 6), 0, 1);
            held.set.accept((int) Math.round(held.min + t * (held.max - held.min)));
        }
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (held != null) {
            slide(mx);
            return true;
        }
        if (dragX >= 0) {
            int x = cellAt(mx, gridX);
            int z = cellAt(my, gridY);
            if (freehand && tool != Sketch.DOOR && (x != lastX || z != lastZ)) {
                int steps = Math.max(Math.abs(x - lastX), Math.abs(z - lastZ));
                for (int i = 1; i <= steps; i++) {
                    int px = lastX + Math.round((x - lastX) * i / (float) steps);
                    int pz = lastZ + Math.round((z - lastZ) * i / (float) steps);
                    dot(px, pz);
                    if (mirror) {
                        dot(Sketch.SIZE - 1 - px, pz);
                    }
                }
                change(plan.withSketch(Sketch.of(cells)));
                lastX = x;
                lastZ = z;
            }
            return true;
        }
        if (turning) {
            yaw += (float) dx * 0.8f;
            pitch = Mth.clamp(pitch + (float) dy * 0.6f, -5, 88);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (dragX >= 0 && !freehand && tool != Sketch.DOOR) {
            paint(dragX, dragZ, Mth.clamp(cellAt(mx, gridX), 0, Sketch.SIZE - 1), Mth.clamp(cellAt(my, gridY), 0, Sketch.SIZE - 1));
        }
        dragX = -1;
        held = null;
        turning = false;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        for (Slide slide : slides) { // Regler genau auf einen Wert stellen
            if (mx < PANEL && my >= slide.y && my < slide.y + 12) {
                slide.set.accept(Mth.clamp(slide.now + (sy > 0 ? 1 : -1), slide.min, slide.max));
                return true;
            }
        }
        if (mx < PANEL && tab != Tab.DRAW) {
            scroll -= (int) (sy * 18);
        } else {
            zoom = Mth.clamp(zoom * (sy > 0 ? 1.12f : 0.89f), 0.5f, 8);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (wish.isFocused() && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER)) {
            wish(wish.getValue());
            return true;
        }
        if (tab == Tab.DRAW && key == GLFW.GLFW_KEY_Z && hasControlDown()) {
            undoStroke();
            return true;
        }
        if (!wish.isFocused() && minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    void wish(String text) {
        Plan base = plan.kind() == BuildKind.SKETCH ? Template.MODERN_HOUSE.plan : plan;
        if (text.isBlank()) {
            return;
        }
        Wish.Result result = Wish.read(text, base, ThreadLocalRandom.current().nextInt(100_000));
        Plan next = result.plan();
        answer = Component.translatable(result.known() ? "luftschloss.wish.known" : "luftschloss.wish.unknown", Component.translatable(next.kind().key()),
                Component.translatable(next.style().key()), next.width() + "×" + next.depth());
        change(next);
        tab = Tab.ADJUST;
    }

    /** Nur für Bilder aus dem Testlauf. */
    void show(Plan plan, float yaw) {
        this.yaw = yaw;
        change(plan);
        System.arraycopy(plan.sketch().copy(), 0, cells, 0, cells.length);
    }
}
