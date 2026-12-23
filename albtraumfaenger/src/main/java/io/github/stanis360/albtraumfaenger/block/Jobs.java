package io.github.stanis360.albtraumfaenger.block;

import io.github.stanis360.albtraumfaenger.DreamConfig;
import io.github.stanis360.albtraumfaenger.logic.DreamMath;
import io.github.stanis360.albtraumfaenger.logic.Fear;
import io.github.stanis360.albtraumfaenger.logic.Nightmare;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

/** Die Arbeiten der gezähmten Albträume. Der Wächter fehlt hier, er wirkt über {@link CushionBlockEntity#guarded}. */
final class Jobs {
    private static final int COLLECT_PAUSE = 10;
    private static final int CARRY_PAUSE = 20;
    private static final int HARVEST_PAUSE = 10;
    private static final int FURNACE_SEARCH = 100;
    private static final int KEEP_LIT = 40;
    private static final int HARVEST_HEIGHT = 2;
    private static final int BLOCKS_PER_LOOK = 400;

    private final CushionBlockEntity home;
    private List<AbstractFurnaceBlockEntity> furnaces = List.of();
    private int cursor;

    Jobs(CushionBlockEntity home) {
        this.home = home;
    }

    void work(ServerLevel level, Nightmare nightmare) {
        int depth = nightmare.depth();
        // Jedes Kissen arbeitet zu einem anderen Zeitpunkt, damit nicht alle im selben Tick rechnen.
        long time = level.getGameTime() + home.getBlockPos().hashCode() % 1000;
        if (nightmare.has(Fear.FIRE)) {
            heat(level, depth, time);
        }
        boolean collects = nightmare.has(Fear.DEEP) && time % COLLECT_PAUSE == 0;
        boolean carries = nightmare.has(Fear.HEIGHT) && time % CARRY_PAUSE == 0;
        boolean feeds = nightmare.has(Fear.SILENCE) && time % DreamMath.feedPause(depth) == 0;
        boolean harvests = nightmare.has(Fear.HUNGER) && time % HARVEST_PAUSE == 0;
        if (!collects && !carries && !feeds && !harvests) {
            return;
        }
        IItemHandler container = home.container();
        if (container == null) {
            return;
        }
        if (collects) {
            collect(level, container, depth);
        }
        if (carries) {
            carry(level, container, depth);
        }
        if (feeds) {
            feed(level, container, depth);
        }
        if (harvests) {
            harvest(level, container, depth);
        }
    }

    // ---------------------------------------------------------------- Strudel

    private void collect(ServerLevel level, IItemHandler container, int depth) {
        AABB area = new AABB(home.getBlockPos()).inflate(DreamMath.collectRadius(depth));
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, area, e -> e.isAlive() && !e.getPersistentData().getBoolean("PreventRemoteMovement"))) {
            ItemStack rest = ItemHandlerHelper.insertItemStacked(container, entity.getItem().copy(), false);
            if (rest.getCount() == entity.getItem().getCount()) {
                continue;
            }
            level.sendParticles(ParticleTypes.BUBBLE_POP, entity.getX(), entity.getY() + 0.2, entity.getZ(), 5, 0.15, 0.15, 0.15, 0.02);
            if (rest.isEmpty()) {
                entity.discard();
            } else {
                entity.setItem(rest);
            }
        }
    }

    // ---------------------------------------------------------------- Träger

    private void carry(ServerLevel level, IItemHandler from, int depth) {
        BlockPos target = home.target();
        if (target == null || !home.getBlockPos().closerThan(target, DreamMath.carryRange(depth)) || !level.isLoaded(target)) {
            return;
        }
        IItemHandler to = level.getCapability(Capabilities.ItemHandler.BLOCK, target, Direction.UP);
        if (to == null || to == from) {
            return;
        }
        int left = DreamMath.carried(depth);
        for (int slot = 0; slot < from.getSlots() && left > 0; slot++) {
            ItemStack offer = from.extractItem(slot, left, true);
            if (offer.isEmpty()) {
                continue;
            }
            int fits = offer.getCount() - ItemHandlerHelper.insertItemStacked(to, offer, true).getCount();
            if (fits > 0) {
                ItemStack moved = from.extractItem(slot, fits, false);
                left -= moved.getCount();
                giveBack(level, from, ItemHandlerHelper.insertItemStacked(to, moved, false));
            }
        }
        if (left < DreamMath.carried(depth)) {
            level.sendParticles(ParticleTypes.CLOUD, target.getX() + 0.5, target.getY() + 1.1, target.getZ() + 0.5, 3, 0.2, 0.05, 0.2, 0.01);
        }
    }

    private void giveBack(ServerLevel level, IItemHandler container, ItemStack rest) {
        ItemStack left = rest.isEmpty() ? rest : ItemHandlerHelper.insertItemStacked(container, rest, false);
        if (!left.isEmpty()) {
            Block.popResource(level, home.getBlockPos().above(), left);
        }
    }

    // ---------------------------------------------------------------- Heizer

    private void heat(ServerLevel level, int depth, long time) {
        if (time % FURNACE_SEARCH == 0) {
            furnaces = findFurnaces(level, depth);
        }
        int extra = DreamMath.furnaceBoost(depth);
        for (AbstractFurnaceBlockEntity furnace : furnaces) {
            if (furnace.isRemoved() || furnace.getItem(0).isEmpty()) {
                continue;
            }
            if (furnace.litTime < KEEP_LIT) {
                furnace.litTime = KEEP_LIT;
                furnace.litDuration = KEEP_LIT;
            }
            for (int i = 0; i < extra; i++) {
                AbstractFurnaceBlockEntity.serverTick(level, furnace.getBlockPos(), level.getBlockState(furnace.getBlockPos()), furnace);
            }
        }
    }

    private List<AbstractFurnaceBlockEntity> findFurnaces(ServerLevel level, int depth) {
        List<AbstractFurnaceBlockEntity> found = new ArrayList<>();
        BlockPos center = home.getBlockPos();
        int radius = DreamMath.workRadius(depth);
        for (int x = SectionPos.blockToSectionCoord(center.getX() - radius); x <= SectionPos.blockToSectionCoord(center.getX() + radius); x++) {
            for (int z = SectionPos.blockToSectionCoord(center.getZ() - radius); z <= SectionPos.blockToSectionCoord(center.getZ() + radius); z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity entity : chunk.getBlockEntities().values()) {
                    if (entity instanceof AbstractFurnaceBlockEntity furnace && center.closerThan(entity.getBlockPos(), radius + 0.5)) {
                        found.add(furnace);
                    }
                }
            }
        }
        found.sort((a, b) -> Double.compare(center.distSqr(a.getBlockPos()), center.distSqr(b.getBlockPos())));
        return found.subList(0, Math.min(found.size(), DreamMath.furnaces(depth)));
    }

    // ---------------------------------------------------------------- Hirte

    private void feed(ServerLevel level, IItemHandler container, int depth) {
        Map<EntityType<?>, List<Animal>> herds = new HashMap<>();
        for (Animal animal : level.getEntitiesOfClass(Animal.class, new AABB(home.getBlockPos()).inflate(DreamMath.workRadius(depth)), Animal::isAlive)) {
            herds.computeIfAbsent(animal.getType(), type -> new ArrayList<>()).add(animal);
        }
        for (List<Animal> herd : herds.values()) {
            int room = DreamConfig.ANIMAL_LIMIT.get() - herd.size();
            List<Animal> ready = herd.stream().filter(a -> !a.isBaby() && a.getAge() == 0 && a.canFallInLove()).toList();
            for (int i = 0; i + 1 < ready.size() && room > 0; i += 2, room--) {
                int slot = food(container, ready.get(i));
                if (slot < 0) {
                    break;
                }
                container.extractItem(slot, 2, false);
                ready.get(i).setInLove(null);
                ready.get(i + 1).setInLove(null);
            }
        }
    }

    private static int food(IItemHandler container, Animal animal) {
        for (int slot = 0; slot < container.getSlots(); slot++) {
            if (animal.isFood(container.getStackInSlot(slot)) && container.extractItem(slot, 2, true).getCount() == 2) {
                return slot;
            }
        }
        return -1;
    }

    // ---------------------------------------------------------------- Ernte

    /** Sucht das Feld stückweise ab, damit große Felder nicht ruckeln. */
    private void harvest(ServerLevel level, IItemHandler container, int depth) {
        int radius = DreamMath.workRadius(depth);
        int side = radius * 2 + 1;
        int total = side * side * (HARVEST_HEIGHT * 2 + 1);
        int left = DreamMath.harvests(depth);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockPos corner = home.getBlockPos().offset(-radius, -HARVEST_HEIGHT, -radius);
        for (int i = 0; i < Math.min(total, BLOCKS_PER_LOOK) && left > 0; i++) {
            cursor = (cursor + 1) % total;
            pos.setWithOffset(corner, cursor % side, cursor / (side * side), cursor / side % side);
            if (level.isLoaded(pos) && reap(level, container, pos.immutable())) {
                left--;
            }
        }
    }

    private boolean reap(ServerLevel level, IItemHandler container, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return false;
        }
        BlockState young = young(state);
        if (young != null) {
            take(level, container, pos, state, true);
            level.setBlock(pos, young, Block.UPDATE_ALL);
            return true;
        }
        if ((state.is(Blocks.MELON) || state.is(Blocks.PUMPKIN)) && onStem(level, pos)) {
            take(level, container, pos, state, false);
            level.removeBlock(pos, false);
            return true;
        }
        if ((state.is(Blocks.SUGAR_CANE) || state.is(Blocks.CACTUS)) && level.getBlockState(pos.below()).is(state.getBlock())
                && !level.getBlockState(pos.below(2)).is(state.getBlock())) {
            BlockPos top = pos;
            while (level.getBlockState(top.above()).is(state.getBlock())) {
                top = top.above();
            }
            for (BlockPos p = top; p.getY() >= pos.getY(); p = p.below()) {
                take(level, container, p, level.getBlockState(p), false);
                level.removeBlock(p, false);
            }
            return true;
        }
        return false;
    }

    /** Wie die reife Pflanze frisch gesät aussieht, {@code null} wenn sie noch wächst oder keine ist. */
    @Nullable
    private static BlockState young(BlockState state) {
        if (state.getBlock() instanceof CropBlock crop) {
            return crop.isMaxAge(state) ? crop.getStateForAge(0) : null;
        }
        if (state.getBlock() instanceof NetherWartBlock) {
            return state.getValue(NetherWartBlock.AGE) == NetherWartBlock.MAX_AGE ? state.setValue(NetherWartBlock.AGE, 0) : null;
        }
        if (state.getBlock() instanceof CocoaBlock) {
            return state.getValue(CocoaBlock.AGE) == CocoaBlock.MAX_AGE ? state.setValue(CocoaBlock.AGE, 0) : null;
        }
        return null;
    }

    private static boolean onStem(ServerLevel level, BlockPos pos) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockState beside = level.getBlockState(pos.relative(side));
            if (beside.getBlock() instanceof AttachedStemBlock && beside.getValue(AttachedStemBlock.FACING) == side.getOpposite()) {
                return true;
            }
        }
        return false;
    }

    private void take(ServerLevel level, IItemHandler container, BlockPos pos, BlockState state, boolean replant) {
        List<ItemStack> drops = Block.getDrops(state, level, pos, null);
        if (replant) {
            ItemStack seed = state.getBlock().getCloneItemStack(level, pos, state);
            for (ItemStack drop : drops) {
                if (drop.is(seed.getItem())) {
                    drop.shrink(1);
                    break;
                }
            }
        }
        for (ItemStack drop : drops) {
            giveBack(level, container, drop);
        }
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3, 0.25, 0.2, 0.25, 0);
    }
}
