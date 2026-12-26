package io.github.stanis360.lagerkrake.store;

import io.github.stanis360.lagerkrake.KrakenContent;
import io.github.stanis360.lagerkrake.block.KrakenBlockEntity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

/** Alle Kisten, in denen eine Krake ihre Arme hat. */
public final class Chests {
    /** Eine Kiste und der Arm, über den sie erreicht wird. */
    public record Box(BlockPos pos, int arm) {}

    /** Bekommt den Arm und den Stapel mit, damit man die Bewegung zeigen kann. */
    public interface Watcher {
        void moved(int arm, ItemStack stack, boolean toChest);
    }

    private final Level level;
    private final List<Box> boxes = new ArrayList<>();
    private final Watcher watcher;

    public Chests(Level level, Watcher watcher) {
        this.level = level;
        this.watcher = watcher;
    }

    public List<Box> boxes() {
        return boxes;
    }

    /** Das Fach dieser Kiste, oder null wenn die Krake dort nichts zu suchen hat. */
    @Nullable
    public static IItemHandler open(Level level, BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return null;
        }
        BlockEntity entity = level.getBlockEntity(pos);
        if (entity == null || entity instanceof KrakenBlockEntity || entity instanceof AbstractFurnaceBlockEntity) {
            return null;
        }
        BlockState state = entity.getBlockState();
        if (state.is(KrakenContent.NO_CHEST)) {
            return null;
        }
        IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, state, entity, null);
        if (items == null) {
            items = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, state, entity, Direction.UP);
        }
        return items == null || items.getSlots() == 0 ? null : items;
    }

    /** Beide Hälften einer Doppelkiste zeigen denselben Inhalt, darum zählt nur eine davon. */
    public static BlockPos first(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.hasProperty(BlockStateProperties.CHEST_TYPE) && state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                && state.getValue(BlockStateProperties.CHEST_TYPE) != ChestType.SINGLE) {
            Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            BlockPos other = pos.relative(state.getValue(BlockStateProperties.CHEST_TYPE) == ChestType.LEFT ? facing.getClockWise() : facing.getCounterClockWise());
            if (level.isLoaded(other) && level.getBlockState(other).is(state.getBlock()) && other.compareTo(pos) < 0) {
                return other;
            }
        }
        return pos;
    }

    /** Sucht von jeder gezeigten Kiste aus alle Kisten, die sich berühren. */
    public void scan(List<BlockPos> arms, int limit) {
        boxes.clear();
        Set<BlockPos> seen = new HashSet<>();
        Set<String> controlled = new HashSet<>();
        for (int arm = 0; arm < arms.size(); arm++) {
            Deque<BlockPos> open = new ArrayDeque<>();
            open.add(arms.get(arm));
            while (!open.isEmpty() && boxes.size() < limit) {
                BlockPos pos = open.poll();
                if (!seen.add(pos) || open(level, pos) == null) {
                    continue;
                }
                BlockState state = level.getBlockState(pos);
                if (state.is(KrakenContent.CONTROLLERS)) {
                    controlled.add(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace());
                }
                if (first(level, pos).equals(pos)) {
                    boxes.add(new Box(pos, arm));
                }
                if (state.is(KrakenContent.CHESTS)) {
                    for (Direction side : Direction.values()) {
                        BlockPos next = pos.relative(side);
                        if (level.isLoaded(next) && level.getBlockState(next).is(KrakenContent.CHESTS)) {
                            open.add(next.immutable());
                        }
                    }
                }
            }
        }
        if (!controlled.isEmpty()) {
            // Eine Lagersteuerung zeigt ihre Fächer schon selbst, sonst zählte alles doppelt.
            boxes.removeIf(box -> {
                BlockState state = level.getBlockState(box.pos);
                return !state.is(KrakenContent.CONTROLLERS) && controlled.contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace());
            });
        }
    }

    public Stock count() {
        Stock stock = new Stock();
        for (Box box : boxes) {
            IItemHandler items = open(level, box.pos);
            if (items != null) {
                for (int i = 0; i < items.getSlots(); i++) {
                    ItemStack stack = items.getStackInSlot(i);
                    if (!stack.isEmpty()) {
                        stock.add(stack, stack.getCount());
                    }
                }
            }
        }
        return stock;
    }

    /** Nimmt höchstens so viel von genau dieser Sorte heraus und sagt, wie viel es war. */
    public int take(ItemStack like, int amount) {
        int taken = 0;
        for (Box box : boxes) {
            IItemHandler items = open(level, box.pos);
            if (items == null) {
                continue;
            }
            int before = taken;
            for (int i = 0; i < items.getSlots() && taken < amount; i++) {
                // Große Fächer geben nur einen Stapel auf einmal heraus.
                while (taken < amount && ItemStack.isSameItemSameComponents(items.getStackInSlot(i), like)) {
                    int got = items.extractItem(i, amount - taken, false).getCount();
                    if (got == 0) {
                        break;
                    }
                    taken += got;
                }
            }
            if (taken > before) {
                watcher.moved(box.arm, like, false);
            }
            if (taken >= amount) {
                break;
            }
        }
        return taken;
    }

    /** Legt zuerst dorthin, wo schon Gleiches liegt, dann in große Kisten und zuletzt in leere Schubladen. Gibt den Rest zurück. */
    public ItemStack put(ItemStack stack, boolean simulate) {
        List<Box> same = new ArrayList<>();
        List<Box> large = new ArrayList<>();
        List<Box> small = new ArrayList<>();
        for (Box box : boxes) {
            IItemHandler items = open(level, box.pos);
            if (items != null) {
                (holds(items, stack) ? same : items.getSlots() >= 9 ? large : small).add(box);
            }
        }
        ItemStack rest = stack.copy();
        for (Collection<Box> group : List.of(same, large, small)) {
            for (Box box : group) {
                if (rest.isEmpty()) {
                    return ItemStack.EMPTY;
                }
                IItemHandler items = open(level, box.pos);
                int before = rest.getCount();
                rest = ItemHandlerHelper.insertItemStacked(items, rest, simulate);
                if (!simulate && rest.getCount() < before) {
                    watcher.moved(box.arm, stack, true);
                }
            }
        }
        return rest;
    }

    private static boolean holds(IItemHandler items, ItemStack stack) {
        for (int i = 0; i < items.getSlots(); i++) {
            if (items.getStackInSlot(i).is(stack.getItem())) {
                return true;
            }
        }
        return false;
    }
}
