package io.github.stanis360.miniplanet.block;

import io.github.stanis360.miniplanet.ModContent;
import io.github.stanis360.miniplanet.PlanetConfig;
import io.github.stanis360.miniplanet.data.OreDrops;
import io.github.stanis360.miniplanet.data.PlanetOres;
import io.github.stanis360.miniplanet.item.MoonData;
import io.github.stanis360.miniplanet.item.MoonItem;
import io.github.stanis360.miniplanet.item.MoonType;
import io.github.stanis360.miniplanet.logic.OrbitMath;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;

/** Hält bis zu vier verschiedene Monde und einen Asteroidenring in der Umlaufbahn des nächsten Planeten. */
public final class OrbitBlockEntity extends MachineBlockEntity {
    public static final int MOONS = 4;
    public static final int RING_SLOT = MOONS;
    /** Der Planet behält immer so viel seiner Masse, bevor die Monde mitessen. */
    private static final double MASS_RESERVE = 0.25;
    private static final int MAX_FEED_PER_SECOND = 200;

    public enum Status { NO_PLANET, OCCUPIED, TIER_TOO_LOW, ORBITING, FULL }

    private final double[] progress = new double[MOONS + 1];
    private Status status = Status.NO_PLANET;

    public OrbitBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.ORBIT_ENTITY.get(), pos, state, MOONS + 1, 1_000_000);
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        if (slot == RING_SLOT) {
            return stack.is(ModContent.RING_SEGMENT);
        }
        if (!(stack.getItem() instanceof MoonItem moon)) {
            return false;
        }
        for (int i = 0; i < MOONS; i++) {
            if (i != slot && items.getStackInSlot(i).getItem() instanceof MoonItem other && other.type == moon.type) {
                return false;
            }
        }
        return true;
    }

    @Override
    protected int limit(int slot) {
        return slot == RING_SLOT ? OrbitMath.MAX_RING_SEGMENTS : 1;
    }

    @Override
    protected void work(ServerLevel server, long time) {
        AnchorBlockEntity anchor = anchor(server);
        if (time % 20 != 0) {
            return;
        }
        if (anchor == null) {
            status = Status.NO_PLANET;
            return;
        }
        if (!anchor.isOrbitFree(worldPosition, time)) {
            status = Status.OCCUPIED;
            return;
        }
        if (anchor.coreTier() < OrbitMath.MOON_TIER) {
            status = Status.TIER_TOO_LOW;
            return;
        }
        status = store.isFull() ? Status.FULL : Status.ORBITING;
        double laser = 1;
        double energy = 1;
        double richness = 0;
        for (int i = 0; i < MOONS; i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (!(stack.getItem() instanceof MoonItem moon)) {
                continue;
            }
            int level = feedMoon(anchor, i, stack);
            switch (moon.type) {
                case ICE -> laser += 0.1 * level;
                case EMBER -> energy -= 0.12 * level;
                case MOSS -> anchor.addMass(5 * level);
                case CRYSTAL -> richness += level;
            }
            for (int n = rolls(i, OrbitMath.moonRollsPerSecond(level, anchor.nova())); n > 0; n--) {
                roll(server, moon.type.lootTable());
                if (anchor.nova() > 0) {
                    roll(server, moon.type.novaLootTable());
                }
            }
        }
        // Etwas länger als eine Sekunde, damit die Verstärkung zwischen zwei Durchläufen nicht abreißt.
        anchor.setBonus(worldPosition, new AnchorBlockEntity.OrbitBonus(laser, energy, richness), time + 30);
        if (anchor.coreTier() >= OrbitMath.RING_TIER) {
            harvestRing(server, anchor);
        }
    }

    private int feedMoon(AnchorBlockEntity anchor, int slot, ItemStack stack) {
        MoonData data = MoonItem.data(stack);
        if (data.level() >= OrbitMath.MAX_MOON_LEVEL) {
            return data.level();
        }
        int food = (int) Math.min(MAX_FEED_PER_SECOND, anchor.mass() - anchor.massCapacity() * MASS_RESERVE);
        if (food <= 0 || !anchor.takeMass(food)) {
            return data.level();
        }
        int fed = data.fed() + food;
        int cost = OrbitMath.moonGrowthCost(data.level());
        MoonData grown = fed >= cost ? new MoonData(data.level() + 1, 0) : new MoonData(data.level(), fed);
        ItemStack updated = stack.copy();
        updated.set(ModContent.MOON_DATA, grown);
        items.setStackInSlot(slot, updated);
        return grown.level();
    }

    private void harvestRing(ServerLevel server, AnchorBlockEntity anchor) {
        int segments = items.getStackInSlot(RING_SLOT).getCount();
        for (int n = rolls(RING_SLOT, OrbitMath.ringRollsPerSecond(segments, anchor.nova())); n > 0; n--) {
            PlanetOres.Resolved ore = PlanetOres.INSTANCE.rollAny(anchor.coreTier(), server.random);
            if (ore != null) {
                OreDrops.of(ore.block().defaultBlockState(), server, worldPosition, ItemStack.EMPTY).forEach(drop -> store.add(drop, 1));
            }
        }
    }

    private int rolls(int slot, double perSecond) {
        progress[slot] += perSecond * PlanetConfig.MOON_SPEED.get();
        int whole = (int) progress[slot];
        progress[slot] -= whole;
        return whole;
    }

    private void roll(ServerLevel server, ResourceKey<LootTable> table) {
        server.getServer().reloadableRegistries().getLootTable(table)
                .getRandomItems(new LootParams.Builder(server).create(LootContextParamSets.EMPTY))
                .forEach(drop -> store.add(drop, 1));
    }

    public Status status() {
        return status;
    }

    public ItemStack moon(int slot) {
        return items.getStackInSlot(slot);
    }

    public static MoonType type(ItemStack stack) {
        return ((MoonItem) stack.getItem()).type;
    }

    @Override
    protected int clientHash() {
        int hash = status.ordinal() + (anchorPos() == null ? 0 : 17);
        for (int i = 0; i < items.getSlots(); i++) {
            hash = 31 * hash + ItemStack.hashItemAndComponents(items.getStackInSlot(i)) + items.getStackInSlot(i).getCount();
        }
        return hash;
    }

    @Override
    protected void writeState(CompoundTag tag) {
        tag.putInt("status", status.ordinal());
    }

    @Override
    protected void readState(CompoundTag tag) {
        status = Status.values()[Math.clamp(tag.getInt("status"), 0, Status.values().length - 1)];
    }
}
