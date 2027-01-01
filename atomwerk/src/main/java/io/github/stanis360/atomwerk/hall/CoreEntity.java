package io.github.stanis360.atomwerk.hall;

import io.github.stanis360.atomwerk.Content;
import io.github.stanis360.atomwerk.Element;
import io.github.stanis360.atomwerk.machine.Ticks;
import io.github.stanis360.atomwerk.ring.RingNode;
import io.github.stanis360.atomwerk.ring.Taker;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Die Urknall-Maschine. Kern, Kreis aus Magneten, von jedem Element etwas und sehr viel Strom.
 * Nach dem Zünden gibt sie jedes Element, das am Ring gebraucht wird, und Strom für alles.
 */
public final class CoreEntity extends RingNode implements Taker, Ticks, Board {
    public static final int ATOMS = 10_000;
    public static final long ENERGY = 1_000_000_000L;
    public static final int COUNTDOWN = 240;
    /** So viele Atome je Element und Tick danach höchstens. */
    private static final int FLOW = 1000;
    private static final int OUTPUT = 2_000_000;
    public static final List<BlockPos> CIRCLE = circle();

    /** Was noch fehlt, und danach. */
    public enum Phase {
        BUILD, LOAD, READY, COUNTDOWN, BORN
    }

    private int[] got = new int[Element.COUNT];
    private long samples;
    private long energy;
    private int count;
    private int magnets;
    private long lit;
    private Phase phase = Phase.BUILD;
    /** Nur auf dem Client: Spielzeit beim Beginn der Phase. */
    public long since = -10_000;
    private int age;

    public CoreEntity(BlockPos pos, BlockState state) {
        super(Content.CORE_ENTITY.get(), pos, state);
    }

    private static List<BlockPos> circle() {
        List<BlockPos> all = new ArrayList<>();
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                if (Math.round(Math.sqrt(x * x + z * z)) == 6) {
                    all.add(new BlockPos(x, 0, z));
                }
            }
        }
        all.sort(Comparator.comparingDouble(p -> Math.atan2(p.getZ(), p.getX())));
        return List.copyOf(all);
    }

    public Phase phase() {
        return phase;
    }

    public int got(Element e) {
        return got[e.ordinal()];
    }

    public boolean sample(Cell cell) {
        return (samples & cell.bit()) != 0;
    }

    public long energy() {
        return energy;
    }

    public int magnets() {
        return magnets;
    }

    public long lit() {
        return lit;
    }

    private boolean loading() {
        return phase == Phase.BUILD || phase == Phase.LOAD;
    }

    @Override
    public boolean misses(Element e) {
        return loading() && got[e.ordinal()] < ATOMS;
    }

    @Override
    public int wants(Element e) {
        return ring() != null && ring().get(e) > 0 && misses(e) ? ATOMS - got[e.ordinal()] : 0;
    }

    @Override
    public void take(Element e, int amount) {
        got[e.ordinal()] += amount;
        setChanged();
    }

    public boolean accept(Cell cell) {
        if (!needs(cell)) {
            return false;
        }
        samples |= cell.bit();
        level.playSound(null, worldPosition, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 1, 1);
        setChanged();
        sync();
        return true;
    }

    private boolean needs(Cell cell) {
        return level != null && !level.isClientSide && loading() && cell.ring == null && !sample(cell);
    }

    public final IItemHandler input = new SampleInput(this::needs, this::accept);

    public final IEnergyStorage power = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int most, boolean simulate) {
            int n = loading() ? (int) Math.min(most, ENERGY - energy) : 0;
            if (!simulate && n > 0) {
                energy += n;
                setChanged();
            }
            return n;
        }

        @Override
        public int extractEnergy(int most, boolean simulate) {
            return phase == Phase.BORN ? Math.min(most, OUTPUT) : 0;
        }

        @Override
        public int getEnergyStored() {
            return phase == Phase.BORN ? Integer.MAX_VALUE : (int) Math.min(Integer.MAX_VALUE, energy);
        }

        @Override
        public int getMaxEnergyStored() {
            return phase == Phase.BORN ? Integer.MAX_VALUE : (int) ENERGY;
        }

        @Override
        public boolean canExtract() {
            return phase == Phase.BORN;
        }

        @Override
        public boolean canReceive() {
            return loading();
        }
    };

    /** Setzt so viele Magnete aus der Hand wie möglich an ihren Platz. */
    public void build(Player player, ItemStack stack) {
        int before = stack.getCount();
        BlockPos blocked = null;
        for (BlockPos offset : CIRCLE) {
            BlockPos pos = worldPosition.offset(offset);
            BlockState there = level.getBlockState(pos);
            if (there.is(Content.MAGNET.get()) || stack.isEmpty()) {
                continue;
            }
            if (there.canBeReplaced() && level.mayInteract(player, pos)) {
                level.setBlock(pos, Content.MAGNET.get().defaultBlockState(), 3);
                stack.consume(1, player);
                if (player.hasInfiniteMaterials()) {
                    before++;
                }
            } else {
                blocked = pos;
            }
        }
        if (before != stack.getCount()) {
            level.playSound(null, worldPosition, SoundType.METAL.getPlaceSound(), SoundSource.BLOCKS, 1, 0.8F);
        }
        look((ServerLevel) level);
        player.displayClientMessage(blocked == null ? Component.translatable("message.atomwerk.magnets", magnets, CIRCLE.size())
                : Component.translatable("message.atomwerk.blocked", blocked.getX(), blocked.getY(), blocked.getZ()), true);
    }

    private boolean full() {
        for (int n : got) {
            if (n < ATOMS) {
                return false;
            }
        }
        for (Cell cell : Cell.ALL) {
            if (cell.ring == null && !sample(cell)) {
                return false;
            }
        }
        return energy >= ENERGY;
    }

    private void look(ServerLevel level) {
        Progress progress = Progress.of(level.getServer());
        magnets = (int) CIRCLE.stream().filter(p -> level.getBlockState(worldPosition.offset(p)).is(Content.MAGNET.get())).count();
        lit = progress.lit();
        boolean built = magnets == CIRCLE.size();
        Phase next = phase == Phase.COUNTDOWN && built ? phase : !built ? Phase.BUILD : progress.born() ? Phase.BORN : full() && lit == Cell.EVERY ? Phase.READY : Phase.LOAD;
        if (next != phase) {
            phase = next;
            setChanged();
            sync();
        }
    }

    @Override
    public void tick() {
        ServerLevel level = (ServerLevel) this.level;
        if (age++ % 20 == 0) {
            look(level);
        }
        if (phase == Phase.COUNTDOWN) {
            countdown(level);
        } else if (phase == Phase.BORN) {
            flow(level);
        }
    }

    private void countdown(ServerLevel level) {
        int left = COUNTDOWN - count++;
        var at = worldPosition.getCenter().add(0, 1.5, 0);
        if (left > 40 && left % 20 == 0) {
            float pitch = 2 - left / (float) COUNTDOWN * 1.5F;
            level.playSound(null, worldPosition, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 3, pitch);
            say(level, Component.translatable("message.atomwerk.countdown", (left - 40) / 20));
        }
        if (left == 40) {
            level.playSound(null, worldPosition, SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.BLOCKS, 4, 0.5F);
        }
        if (left > 0) {
            return;
        }
        level.playSound(null, worldPosition, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 8, 0.5F);
        level.playSound(null, worldPosition, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 3, 1);
        level.sendParticles(ParticleTypes.FLASH, at.x, at.y, at.z, 4, 0.5, 0.5, 0.5, 0);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 600, 0.3, 0.3, 0.3, 0.9);
        level.sendParticles(ParticleTypes.FIREWORK, at.x, at.y, at.z, 400, 0.3, 0.3, 0.3, 0.6);
        phase = Phase.BORN;
        say(level, Component.translatable("message.atomwerk.born"));
        Progress.of(level.getServer()).born(level.getServer());
        setChanged();
        sync();
    }

    private void say(ServerLevel level, Component text) {
        level.players().stream().filter(p -> p.blockPosition().closerThan(worldPosition, 64)).forEach(p -> p.displayClientMessage(text, true));
    }

    /** Gibt dem Ring, was dort gerade gebraucht wird, und jedem Nachbarn Strom. */
    private void flow(ServerLevel level) {
        if (ring() != null) {
            for (Element e : Element.ALL) {
                int n = ring().missing(e) ? Math.min(FLOW - ring().get(e), ring().room()) : 0;
                if (n > 0) {
                    ring().put(e, n);
                }
            }
        }
        for (Direction side : Direction.values()) {
            IEnergyStorage there = level.getCapability(Capabilities.EnergyStorage.BLOCK, worldPosition.relative(side), side.getOpposite());
            if (there != null && there.canReceive()) {
                there.receiveEnergy(OUTPUT, false);
            }
        }
    }

    @Override
    public CompoundTag look(HolderLookup.Provider registries) {
        return getUpdateTag(registries);
    }

    @Override
    public void press(ServerPlayer player, int button) {
        if (phase == Phase.READY) {
            phase = Phase.COUNTDOWN;
            count = 0;
            setChanged();
            sync();
            player.closeContainer();
        }
    }

    /** Was schon geladen ist, bleibt beim Abbauen im Gegenstand. */
    public void pack(ItemStack stack) {
        if (phase != Phase.BORN && (energy > 0 || samples != 0 || java.util.Arrays.stream(got).anyMatch(n -> n > 0))) {
            CompoundTag tag = new CompoundTag();
            keep(tag);
            tag.putByte("phase", (byte) Phase.BUILD.ordinal());
            tag.putInt("count", 0);
            BlockItem.setBlockEntityData(stack, getType(), tag);
        }
    }

    /** Für Tests: alles auf einmal laden. */
    public void fill() {
        java.util.Arrays.fill(got, ATOMS);
        samples = Cell.EVERY;
        energy = ENERGY;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    private void keep(CompoundTag tag) {
        tag.putIntArray("got", got.clone());
        tag.putLong("samples", samples);
        tag.putLong("energy", energy);
        tag.putInt("count", count);
        tag.putByte("phase", (byte) phase.ordinal());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        keep(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        got = tag.getIntArray("got").length == Element.COUNT ? tag.getIntArray("got") : new int[Element.COUNT];
        samples = tag.getLong("samples");
        energy = tag.getLong("energy");
        count = tag.getInt("count");
        Phase now = Phase.values()[Math.clamp(tag.getByte("phase"), 0, Phase.values().length - 1)];
        if (now != phase && level != null) {
            since = level.getGameTime() - (now == Phase.COUNTDOWN ? count : 0);
        }
        phase = now;
        magnets = tag.getInt("magnets");
        lit = tag.getLong("lit");
    }

    @Override
    protected void view(CompoundTag tag, HolderLookup.Provider registries) {
        keep(tag);
        tag.putInt("magnets", magnets);
        tag.putLong("lit", lit);
    }
}
