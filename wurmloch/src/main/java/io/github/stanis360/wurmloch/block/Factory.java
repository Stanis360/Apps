package io.github.stanis360.wurmloch.block;

import io.github.stanis360.wurmloch.Kind;
import io.github.stanis360.wurmloch.ModContent;
import io.github.stanis360.wurmloch.data.PressRecipe;
import io.github.stanis360.wurmloch.data.Smelting;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Fabrik aus mehreren Blöcken: die Maschine steht in der Mitte, um sie herum ein quadratischer Rahmen mit vier Ecksäulen.
 * Stufe 3 braucht 5 x 5 Blöcke, jede weitere Stufe zwei mehr je Kante. Rohre und Kabel dürfen an jeden Block der unteren Kante.
 */
public abstract class Factory extends Machine {
    private static final Set<Factory> LOADED = ConcurrentHashMap.newKeySet();

    /** Größte Stufe, deren Rahmen vollständig steht, sonst 0. */
    private int built;
    private int goal;
    private List<BlockPos> missing = List.of();
    private long inspected = -1;
    /** Stufe, für die der Rahmen gerade als Anschluss angemeldet ist. */
    private int ports;

    Factory(Kind kind, BlockPos pos, BlockState state) {
        super(kind, pos, state);
    }

    // --- Rahmen ---

    public static int size(int tier) {
        return tier * 2 - 1;
    }

    /** Höhe der Säulen über der unteren Kante. */
    public static int height(int tier) {
        return tier * 2 - 3;
    }

    private List<BlockPos> ring(int tier) {
        List<BlockPos> list = new ArrayList<>();
        int half = tier - 1;
        for (int x = -half; x <= half; x++) {
            for (int z = -half; z <= half; z++) {
                if (Math.max(Math.abs(x), Math.abs(z)) == half) {
                    list.add(worldPosition.offset(x, 0, z));
                }
            }
        }
        return list;
    }

    private List<BlockPos> frame(int tier) {
        List<BlockPos> list = ring(tier);
        int half = tier - 1;
        for (int y = 1; y <= height(tier); y++) {
            for (int corner = 0; corner < 4; corner++) {
                list.add(worldPosition.offset(corner < 2 ? -half : half, y, corner % 2 == 0 ? -half : half));
            }
        }
        return list;
    }

    private List<BlockPos> holes(int tier) {
        // Nicht geladene Blöcke zählen als vorhanden, sonst ginge die Fabrik am Rand der Sichtweite aus.
        return frame(tier).stream().filter(p -> level.isLoaded(p) && !level.getBlockState(p).is(ModContent.FRAMES)).toList();
    }

    /** Sieht höchstens einmal pro Sekunde nach. Läuft auf Server und Client, dadurch muss nichts übertragen werden. */
    private void inspect() {
        long now = level.getGameTime();
        if (inspected >= 0 && now >= inspected && now - inspected < 20) {
            return;
        }
        inspected = now;
        built = 0;
        goal = tier;
        missing = holes(tier);
        if (missing.isEmpty()) {
            built = tier;
            return;
        }
        for (int t = tier - 1; t >= kind.minTier; t--) {
            List<BlockPos> open = holes(t);
            if (open.isEmpty()) {
                // Kleiner läuft sie schon, gezeigt wird, was bis zur vollen Größe fehlt.
                built = t;
                goal = tier;
                missing = holes(tier);
                return;
            }
            if (open.size() < missing.size() && (long) open.size() * frame(goal).size() < (long) missing.size() * frame(t).size()) {
                goal = t;
                missing = open;
            }
        }
    }

    public final int built() {
        inspect();
        return built;
    }

    public final int goal() {
        inspect();
        return goal;
    }

    public final List<BlockPos> missing() {
        inspect();
        return missing;
    }

    /** Muster wie auf den Bildern: Ecken und Kantenmitten aus Messing, dazwischen abwechselnd dunkel und hell. */
    private Block wanted(BlockPos pos, int tier) {
        BlockPos d = pos.subtract(worldPosition);
        int half = tier - 1;
        if (d.getY() > 0) {
            return d.getY() == height(tier) ? ModContent.FRAME_LAMP.get() : d.getY() % 3 == 0 ? ModContent.FRAME_BRASS.get() : ModContent.FRAME_LIGHT.get();
        }
        if (Math.abs(d.getX()) == Math.abs(d.getZ()) || d.getX() == 0 || d.getZ() == 0) {
            return ModContent.FRAME_BRASS.get();
        }
        return (d.getX() + d.getZ() + half) % 2 == 0 ? ModContent.FRAME_LIGHT.get() : ModContent.FRAME_DARK.get();
    }

    /** Setzt fehlende Rahmenblöcke aus dem Inventar. Fehlt die passende Sorte, nimmt es eine andere. */
    public final void build(Player player) {
        inspected = -1;
        List<BlockPos> open = missing();
        int placed = 0;
        int blocked = 0;
        int lacking = 0;
        for (BlockPos pos : open) {
            if (!level.getBlockState(pos).canBeReplaced() || !player.mayInteract(level, pos)) {
                blocked++;
                continue;
            }
            Block wanted = wanted(pos, goal);
            ItemStack stack = player.isCreative() ? new ItemStack(wanted) : frameItem(player, wanted);
            if (stack.isEmpty()) {
                lacking++;
                continue;
            }
            level.setBlockAndUpdate(pos, ((BlockItem) stack.getItem()).getBlock().defaultBlockState());
            stack.shrink(1);
            placed++;
        }
        if (placed > 0) {
            level.playSound(null, worldPosition, SoundEvents.COPPER_PLACE, SoundSource.BLOCKS, 1, 0.8f);
        }
        inspected = -1;
        player.displayClientMessage(open.isEmpty() ? Component.translatable("message.wurmloch.frame.done", size(goal))
                : blocked > 0 ? Component.translatable("message.wurmloch.frame.blocked", placed, blocked)
                : lacking > 0 ? Component.translatable("message.wurmloch.frame.lacking", placed, lacking)
                : Component.translatable("message.wurmloch.frame.placed", placed), true);
    }

    private static ItemStack frameItem(Player player, Block wanted) {
        ItemStack other = ItemStack.EMPTY;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(wanted.asItem())) {
                return stack;
            }
            if (stack.getItem() instanceof BlockItem item && item.getBlock().defaultBlockState().is(ModContent.FRAMES)) {
                other = stack;
            }
        }
        return other;
    }

    @Override
    public boolean handUse(Player player) {
        build(player);
        return true;
    }

    /** Der eine Knopf im Menü baut den Rahmen. */
    @Override
    public List<Option> options() {
        return List.of(new Option(ModContent.FRAME_LIGHT.toStack(), Component.translatable("option.wurmloch.frame"), Component.translatable("option.wurmloch.frame.detail"), 1));
    }

    @Override
    public void choose(int index, Player player) {
        build(player);
    }

    // --- Anschlüsse ---

    /** Die Fabrik, zu deren unterer Kante dieser Block gehört. */
    @Nullable
    public static Factory at(Level level, BlockPos pos) {
        for (Factory factory : LOADED) {
            BlockPos d = pos.subtract(factory.worldPosition);
            if (factory.level == level && factory.ports > 0 && d.getY() == 0 && Math.max(Math.abs(d.getX()), Math.abs(d.getZ())) == factory.ports - 1) {
                return factory;
            }
        }
        return null;
    }

    /** Rechtsklick mit leerer Hand auf die untere Kante öffnet das Menü, denn die Maschine selbst liegt unter ihrem Aufbau versteckt. */
    public static void click(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide || !event.getItemStack().isEmpty() || event.getEntity().isSecondaryUseActive()) {
            return;
        }
        Factory factory = at(event.getLevel(), event.getPos());
        if (factory != null) {
            event.getEntity().openMenu(factory, factory.worldPosition);
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    private void connect(int now) {
        if (now == ports) {
            return;
        }
        int before = ports;
        ports = now;
        for (int t : new int[] {before, now}) {
            if (t > 0) {
                ring(t).forEach(level::invalidateCapabilities);
            }
        }
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        if (level != null && !level.isClientSide) {
            LOADED.add(this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        LOADED.remove(this);
        if (level != null && !level.isClientSide) {
            connect(0);
        }
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        LOADED.remove(this);
        connect(0);
    }

    public static void clear() {
        LOADED.clear();
    }

    /** Fertiges geht nur durch Messingblöcke hinaus, sonst landete es auch in der Kiste, aus der die Zutaten kommen. */
    @Override
    protected void pushItems() {
        int half = ports - 1;
        if (half <= 0) {
            return;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            for (int along = 1 - half; along < half; along++) {
                BlockPos edge = worldPosition.relative(side, half).relative(side.getClockWise(), along);
                if (level.getBlockState(edge).is(ModContent.FRAME_BRASS.get())) {
                    pushItems(edge, side);
                }
            }
        }
    }

    // --- Arbeit ---

    @Override
    protected final Status work() {
        connect(built());
        if (built == 0) {
            return Status.NEED_FRAME;
        }
        return run(built);
    }

    protected abstract Status run(int level);

    @Override
    public final int needed() {
        return status == Status.NEED_FRAME ? missing().size() : super.needed();
    }

    @Override
    public Component detail() {
        if (missing().isEmpty()) {
            return Component.translatable("detail.wurmloch.frame", size(built));
        }
        return Component.translatable(built == 0 ? "detail.wurmloch.frame.none" : "detail.wurmloch.frame.grow", size(goal), missing.size());
    }

    /** Schmilzt alle Fächer gleichzeitig. */
    static final class GiantSmelter extends Factory {
        private static final int[] COUNT = {32, 128, 512, 576, 576};
        private static final int[] TICKS = {20, 20, 20, 5, 1};

        GiantSmelter(BlockPos pos, BlockState state) {
            super(Kind.GIANT_SMELTER, pos, state);
        }

        @Override
        protected boolean accepts(int slot, ItemStack stack) {
            return level == null || !Smelting.result(level, stack).isEmpty();
        }

        @Override
        protected Status run(int size) {
            boolean empty = true;
            for (int slot = 0; slot < kind.inputs && empty; slot++) {
                empty = items.getStackInSlot(slot).isEmpty();
            }
            if (empty) {
                progress = 0;
                return Status.NEED;
            }
            int power = kind.perTick(size);
            if (!powered(power)) {
                return Status.NO_POWER;
            }
            if (advance(TICKS[size - kind.minTier], power)) {
                List<ItemStack> out = new ArrayList<>();
                int room = COUNT[size - kind.minTier];
                for (int slot = 0; slot < kind.inputs && room > 0; slot++) {
                    ItemStack result = Smelting.result(level, items.getStackInSlot(slot));
                    if (!result.isEmpty()) {
                        int taken = items.extractItem(slot, room, false).getCount();
                        room -= taken;
                        out.add(result.copyWithCount(result.getCount() * taken));
                    }
                }
                produce(out);
            }
            return Status.RUNNING;
        }
    }

    /** Prozessorfabrik und Chemiefabrik: arbeiten Rezepte ohne Zwischenschritt ab, von jeder Sorte abwechselnd. */
    static final class RecipeFactory extends Factory {
        private static final int[] PROCESSORS = {8, 16, 64, 64, 64};
        private static final int[] CHEMISTRY = {16, 64, 256, 256, 512};
        private static final int[] TICKS = {40, 20, 20, 5, 1};
        private boolean lookAgain = true;
        private boolean ready;
        private int lookedFor;
        /** Wer als Nächstes zuerst darf. Kommt eine Zutat nur tröpfchenweise, bekäme sonst immer dieselbe Sorte alles. */
        private int turn;

        RecipeFactory(Kind kind, BlockPos pos, BlockState state) {
            super(kind, pos, state);
        }

        /** Jede Zutat bekommt nur ein Fach, sonst verstopft die häufigste alle anderen. */
        @Override
        protected boolean accepts(int slot, ItemStack stack) {
            for (int other = 0; other < kind.inputs; other++) {
                if (other != slot && ItemStack.isSameItemSameComponents(items.getStackInSlot(other), stack)) {
                    return false;
                }
            }
            return level == null || PressRecipe.of(level, kind).anyMatch(r -> r.ingredients().stream().anyMatch(i -> i.ingredient().test(stack)));
        }

        @Override
        protected void inputChanged() {
            lookAgain = true;
        }

        /**
         * Was gerade geht. Liegen auch alle Zutaten für etwas Besseres da, das dieselben und noch mehr braucht, bleibt das Einfachere liegen:
         * Mit Diamant dabei entsteht verstärkte Legierung und nicht die infundierte.
         */
        private List<PressRecipe> possible(int size) {
            List<ItemStack> stacks = inputs();
            List<PressRecipe> begun = PressRecipe.of(level, kind).filter(r -> r.tier() <= size && r.slots(stacks) != 0).toList();
            return begun.stream().filter(r -> r.enough(stacks) && begun.stream().noneMatch(better -> {
                int mine = r.slots(stacks);
                int more = better.slots(stacks);
                return more != mine && (more & mine) == mine;
            })).toList();
        }

        @Override
        protected Status run(int size) {
            if (lookAgain || lookedFor != size) {
                lookAgain = false;
                lookedFor = size;
                ready = !possible(size).isEmpty();
            }
            if (!ready) {
                progress = 0;
                return Status.NEED;
            }
            int power = kind.perTick(size);
            if (!powered(power)) {
                return Status.NO_POWER;
            }
            if (advance(TICKS[size - kind.minTier], power)) {
                List<PressRecipe> recipes = possible(size);
                int[] made = new int[recipes.size()];
                int room = (kind == Kind.CHEMISTRY_FACTORY ? CHEMISTRY : PROCESSORS)[size - kind.minTier];
                // Große Fabriken teilen in Portionen aus, einzeln wäre das zu viel Rechnerei.
                int portion = Math.max(1, room / 16);
                for (boolean any = true; any && room > 0;) {
                    any = false;
                    for (int n = 0; n < made.length && room > 0; n++) {
                        int i = (n + turn) % made.length;
                        int times = Math.min(Math.min(portion, room), recipes.get(i).times(inputs()));
                        if (times > 0) {
                            recipes.get(i).consume(items, kind.inputs, times);
                            made[i] += times;
                            room -= times;
                            any = true;
                        }
                    }
                }
                turn = (turn + 1) % 1000;
                List<ItemStack> out = new ArrayList<>();
                for (int i = 0; i < made.length; i++) {
                    if (made[i] > 0) {
                        out.add(recipes.get(i).result().copyWithCount(made[i] * recipes.get(i).yield(size)));
                    }
                }
                produce(out);
            }
            return Status.RUNNING;
        }
    }
}
