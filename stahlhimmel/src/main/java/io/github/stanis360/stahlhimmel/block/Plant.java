package io.github.stanis360.stahlhimmel.block;

import io.github.stanis360.stahlhimmel.Kind;
import io.github.stanis360.stahlhimmel.ModContent;
import io.github.stanis360.stahlhimmel.cable.CableBlockEntity;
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
 * Große Anlage: die Maschine steht in der Mitte, um sie herum ein quadratischer Rahmen mit vier Ecksäulen.
 * Größe 1 ist 5 x 5 Blöcke, 2 ist 7 x 7 und 3 ist 9 x 9. Der Rahmen bestimmt die Menge, die Stromstufe das Tempo.
 * Kabel dürfen an jeden Block der unteren Kante.
 */
public final class Plant extends Worker {
    public static final int MAX_SIZE = 3;

    private static final Set<Plant> LOADED = ConcurrentHashMap.newKeySet();

    /** Größte Größe, deren Rahmen vollständig steht, sonst 0. */
    private int built;
    private int goal;
    private List<BlockPos> missing = List.of();
    private long inspected = -1;
    /** Stufe, für die der Rahmen gerade als Anschluss angemeldet ist. */
    private int ports;

    Plant(Kind kind, BlockPos pos, BlockState state) {
        super(kind, pos, state);
    }

    // --- Rahmen ---

    public static int size(int tier) {
        return tier * 2 + 3;
    }

    /** Höhe der Säulen über der unteren Kante. */
    public static int height(int tier) {
        return tier * 2 + 1;
    }

    private List<BlockPos> ring(int tier) {
        List<BlockPos> list = new ArrayList<>();
        int half = tier + 1;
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
        int half = tier + 1;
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
        for (int size = MAX_SIZE; size > 0 && built == 0; size--) {
            if (holes(size).isEmpty()) {
                built = size;
            }
        }
        if (built > 0) {
            goal = Math.min(MAX_SIZE, built + 1);
            missing = holes(goal);
            return;
        }
        // Noch kein Rahmen: gezeigt wird die Größe, von der schon der größte Teil steht.
        double best = -1;
        for (int size = 1; size <= MAX_SIZE; size++) {
            List<BlockPos> open = holes(size);
            double share = 1 - (double) open.size() / frame(size).size();
            if (share > best) {
                best = share;
                goal = size;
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
        int half = tier + 1;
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
        player.displayClientMessage(open.isEmpty() ? Component.translatable("message.stahlhimmel.frame.done", size(goal))
                : blocked > 0 ? Component.translatable("message.stahlhimmel.frame.blocked", placed, blocked)
                : lacking > 0 ? Component.translatable("message.stahlhimmel.frame.lacking", placed, lacking)
                : Component.translatable("message.stahlhimmel.frame.placed", placed), true);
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
        if (level == null || missing().isEmpty()) {
            return List.of();
        }
        return List.of(new Option("frame", ModContent.FRAME_LIGHT.toStack(), Component.translatable("option.stahlhimmel.frame", size(goal())), Component.translatable("option.stahlhimmel.frame.detail"), 1));
    }

    @Override
    public void choose(int index, Player player) {
        build(player);
    }

    // --- Anschlüsse ---

    /** Die Fabrik, zu deren unterer Kante dieser Block gehört. */
    @Nullable
    public static Plant at(Level level, BlockPos pos) {
        for (Plant plant : LOADED) {
            BlockPos d = pos.subtract(plant.worldPosition);
            if (plant.level == level && plant.ports > 0 && d.getY() == 0 && Math.max(Math.abs(d.getX()), Math.abs(d.getZ())) == plant.ports + 1) {
                return plant;
            }
        }
        return null;
    }

    /** Rechtsklick mit leerer Hand auf die untere Kante öffnet das Menü, denn die Maschine selbst liegt unter ihrem Aufbau versteckt. */
    public static void click(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide || !event.getItemStack().isEmpty() || event.getEntity().isSecondaryUseActive()) {
            return;
        }
        Plant plant = at(event.getLevel(), event.getPos());
        if (plant != null) {
            event.getEntity().openMenu(plant, plant.worldPosition);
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
                ring(t).forEach(pos -> {
                    level.invalidateCapabilities(pos);
                    // Kabel, die schon daneben liegen, merken es sonst nicht.
                    CableBlockEntity.around(level, pos);
                });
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
        int half = ports + 1;
        if (ports == 0) {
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

    @Override
    public boolean givesHere(int lane, BlockPos pos, Direction side) {
        boolean out = lane == 0 ? kind.outputs > 0 : lane == 1 && kind.tanksOut > 0;
        return out && level.getBlockState(pos).is(ModContent.FRAME_BRASS.get());
    }

    // --- Arbeit ---

    @Override
    protected int parallel() {
        return Kind.parallel(built);
    }

    @Override
    protected int perTick() {
        return kind.perTick(tier, built);
    }

    @Override
    protected Status work() {
        connect(built());
        if (built == 0) {
            needed = missing.size();
            return Status.NEED_FRAME;
        }
        return super.work();
    }

    @Override
    public Component detail() {
        if (missing().isEmpty()) {
            return Component.translatable("detail.stahlhimmel.frame", size(built), Kind.parallel(built));
        }
        return built == 0 ? Component.translatable("detail.stahlhimmel.frame.none", size(goal), missing.size()) : Component.translatable("detail.stahlhimmel.frame", size(built), Kind.parallel(built));
    }
}
