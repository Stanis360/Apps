package io.github.stanis360.miniplanet.block;

import io.github.stanis360.miniplanet.ModContent;
import io.github.stanis360.miniplanet.PlanetConfig;
import io.github.stanis360.miniplanet.data.OreDrops;
import io.github.stanis360.miniplanet.data.PlanetOres;
import io.github.stanis360.miniplanet.item.CapsuleItem;
import io.github.stanis360.miniplanet.item.PlanetData;
import io.github.stanis360.miniplanet.logic.OrbitMath;
import io.github.stanis360.miniplanet.logic.PlanetMath;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.VisibleForTesting;

/** Das Endziel: eine eigene Sonne, um die eingefangene Planeten kreisen und ohne Pause Erz liefern. */
public final class StarBlockEntity extends MachineBlockEntity {
    public static final int FEED_SLOTS = 3;
    public static final int FIRST_PLANET_SLOT = FEED_SLOTS;
    public static final int SPEED_SLOT = FIRST_PLANET_SLOT + OrbitMath.STAR_PLANETS;
    public static final int MASS_CAPACITY = 200_000;
    /** Nur im Sonnensystem gibt es Erze dieser Stufe. */
    private static final int STAR_TIER = 6;

    public enum Status { COLD, HUNGRY, NO_PLANETS, SHINING, FULL }

    private double mass;
    private int ignition;
    private Status status = Status.COLD;
    private final Map<Block, Double> fractions = new IdentityHashMap<>();

    public StarBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.STAR_ENTITY.get(), pos, state, SPEED_SLOT + 1, 100_000_000);
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        if (slot < FEED_SLOTS) {
            return AnchorBlockEntity.feedMass(stack) > 0;
        }
        return slot == SPEED_SLOT ? stack.is(ModContent.GROWTH) : CapsuleItem.isFull(stack);
    }

    @Override
    protected int limit(int slot) {
        return slot < FEED_SLOTS ? 64 : slot == SPEED_SLOT ? 8 : 1;
    }

    @Override
    protected void work(ServerLevel server, long time) {
        eat();
        if (time % 20 != 0) {
            return;
        }
        if (ignition < OrbitMath.STAR_IGNITION_MASS) {
            burnIn(server);
            return;
        }
        List<PlanetData> planets = planets();
        double cost = OrbitMath.starMassPerSecond(planets.size(), speedUpgrades());
        if (planets.isEmpty()) {
            status = Status.NO_PLANETS;
        } else if (store.isFull()) {
            status = Status.FULL;
        } else if (mass < cost) {
            status = Status.HUNGRY;
        } else {
            status = Status.SHINING;
            mass -= cost;
            planets.forEach(planet -> produce(server, planet));
            setChanged();
        }
    }

    private void eat() {
        for (int slot = 0; slot < FEED_SLOTS; slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            int perItem = AnchorBlockEntity.feedMass(stack);
            int count = perItem == 0 ? 0 : Math.min(stack.getCount(), (int) ((MASS_CAPACITY - mass) / perItem));
            if (count > 0) {
                items.extractItem(slot, count, false);
                mass += (double) count * perItem;
            }
        }
    }

    @VisibleForTesting
    public void addMass(double amount) {
        mass = Math.min(MASS_CAPACITY, mass + amount);
        setChanged();
    }

    private void burnIn(ServerLevel server) {
        int used = (int) Math.min(mass, OrbitMath.STAR_IGNITION_MASS - ignition);
        mass -= used;
        ignition += used;
        status = Status.COLD;
        if (used > 0) {
            setChanged();
        }
        if (ignition >= OrbitMath.STAR_IGNITION_MASS) {
            server.playSound(null, worldPosition, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 10, 0.7f);
        }
    }

    /** Verteilt die Ausbeute einer Sekunde nach den Erzanteilen und merkt sich Bruchteile, statt einzeln zu würfeln. */
    private void produce(ServerLevel server, PlanetData planet) {
        double blocks = OrbitMath.starBlocksPerSecond(planet.nova(), planet.richness(), planet.tier(), speedUpgrades()) * PlanetConfig.STAR_SPEED.get();
        // Nur ausgewachsene Planeten der höchsten Stufe geben die Erze, die es allein im Sonnensystem gibt.
        int oreTier = planet.tier() >= PlanetMath.MAX_TIER ? STAR_TIER : planet.tier();
        List<PlanetOres.Share> shares = planet.mixed() ? PlanetOres.INSTANCE.mixedShares(oreTier, 1)
                : PlanetOres.INSTANCE.shares(oreTier, 1, planet.heat(), planet.pressure());
        for (PlanetOres.Share share : shares) {
            double amount = fractions.getOrDefault(share.block(), 0.0) + blocks * share.chance();
            int whole = (int) amount;
            fractions.put(share.block(), amount - whole);
            if (whole > 0) {
                OreDrops.of(share.block().defaultBlockState(), server, worldPosition, ItemStack.EMPTY).forEach(drop -> store.add(drop, whole));
            }
        }
    }

    public List<PlanetData> planets() {
        List<PlanetData> planets = new ArrayList<>();
        for (int i = 0; i < OrbitMath.STAR_PLANETS; i++) {
            PlanetData data = items.getStackInSlot(FIRST_PLANET_SLOT + i).get(ModContent.PLANET_DATA);
            if (data != null) {
                planets.add(data);
            }
        }
        return planets;
    }

    public int speedUpgrades() {
        return items.getStackInSlot(SPEED_SLOT).getCount();
    }

    public int mass() {
        return (int) mass;
    }

    /** 0 bis 1, bei 1 brennt die Sonne. */
    public double ignition() {
        return ignition / (double) OrbitMath.STAR_IGNITION_MASS;
    }

    public Status status() {
        return status;
    }

    @Override
    protected void writeKept(CompoundTag tag) {
        if (ignition > 0) {
            tag.putInt("ignition", ignition);
            tag.putDouble("mass", mass);
        }
    }

    @Override
    protected void readKept(CompoundTag tag) {
        ignition = tag.getInt("ignition");
        mass = tag.getDouble("mass");
    }

    @Override
    protected int clientHash() {
        return java.util.Objects.hash((int) mass, ignition, status, planets(), speedUpgrades());
    }

    @Override
    protected void writeState(CompoundTag tag) {
        tag.putDouble("mass", mass);
        tag.putInt("ignition", ignition);
        tag.putInt("status", status.ordinal());
    }

    @Override
    protected void readState(CompoundTag tag) {
        mass = tag.getDouble("mass");
        ignition = tag.getInt("ignition");
        status = Status.values()[Math.clamp(tag.getInt("status"), 0, Status.values().length - 1)];
    }
}
