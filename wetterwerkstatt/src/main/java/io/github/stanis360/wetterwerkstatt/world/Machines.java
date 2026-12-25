package io.github.stanis360.wetterwerkstatt.world;

import io.github.stanis360.wetterwerkstatt.ModContent;
import io.github.stanis360.wetterwerkstatt.WeatherConfig;
import io.github.stanis360.wetterwerkstatt.block.TrayBlockEntity;
import io.github.stanis360.wetterwerkstatt.logic.Weather;
import io.github.stanis360.wetterwerkstatt.logic.WeatherMath;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

/** Gibt Anlagen, die ein Wetter mögen, zusätzliche Ticks. Welche das sind, steht in den Tags {@code likes/<wetter>}. */
final class Machines {
    private static final int SEARCH_INTERVAL = 40;
    private static final String OWN_PACKAGE = "io.github.stanis360.";
    /**
     * Die Mods von Stanis lassen sich von Zeitbeschleunigern absichtlich nicht antreiben und merken sich dafür den
     * letzten Tick in diesem Feld. Das Wetter darf es, mit den Grenzen aus der Konfiguration.
     */
    private static final Map<Class<?>, Optional<Field>> GUARDS = new ConcurrentHashMap<>();

    private record Machine(BlockPos pos, boolean powerPlant) {}

    private final List<Machine> machines = new ArrayList<>();
    private final List<BlockPos> trays = new ArrayList<>();
    private int age;

    int count() {
        return machines.size();
    }

    List<BlockPos> trays() {
        return trays;
    }

    void tick(ServerLevel level, WeatherCell cell) {
        if (age++ % SEARCH_INTERVAL == 0) {
            search(level, cell);
        }
        double boost = WeatherMath.boost(cell.weather().tier(), cell.grade()) * WeatherConfig.MACHINES.get();
        for (Machine machine : machines) {
            double extra = boost * (machine.powerPlant ? WeatherConfig.POWER_PLANTS.get() : 1);
            // Der Rest wird gewürfelt. Fest verteilte Ticks fielen bei manchen Anlagen immer auf dieselbe Aufgabe.
            int ticks = (int) extra + (level.random.nextDouble() < extra - (int) extra ? 1 : 0);
            for (int i = 0; i < ticks; i++) {
                if (!run(level, machine.pos)) {
                    break;
                }
            }
        }
    }

    private static boolean run(ServerLevel level, BlockPos pos) {
        BlockEntity machine = level.shouldTickBlocksAt(pos) ? level.getBlockEntity(pos) : null;
        return machine != null && !machine.isRemoved() && run(level, pos, machine, machine.getBlockState());
    }

    @SuppressWarnings("unchecked")
    private static <T extends BlockEntity> boolean run(ServerLevel level, BlockPos pos, T machine, BlockState state) {
        BlockEntityTicker<T> ticker = state.getTicker(level, (BlockEntityType<T>) machine.getType());
        if (ticker == null) {
            return false;
        }
        release(machine);
        ticker.tick(level, pos, state, machine);
        return true;
    }

    private static void release(BlockEntity machine) {
        GUARDS.computeIfAbsent(machine.getClass(), Machines::guard).ifPresent(field -> {
            try {
                field.setLong(machine, -1);
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    private static Optional<Field> guard(Class<?> type) {
        for (Class<?> c = type; c != null && c.getName().startsWith(OWN_PACKAGE); c = c.getSuperclass()) {
            try {
                Field field = c.getDeclaredField("lastTick");
                if (field.getType() == long.class) {
                    field.setAccessible(true);
                    return Optional.of(field);
                }
            } catch (NoSuchFieldException | RuntimeException e) {
                // Diese Anlage hat keine Sperre.
            }
        }
        return Optional.empty();
    }

    private void search(ServerLevel level, WeatherCell cell) {
        machines.clear();
        trays.clear();
        List<Weather> parts = Weather.ALL.stream().filter(cell.weather()::contains).toList();
        int limit = WeatherConfig.MACHINE_LIMIT.get();
        BlockPos center = cell.center();
        int radius = cell.radius();
        for (int x = (center.getX() - radius) >> 4; x <= (center.getX() + radius) >> 4; x++) {
            for (int z = (center.getZ() - radius) >> 4; z <= (center.getZ() + radius) >> 4; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity machine : chunk.getBlockEntities().values()) {
                    BlockPos pos = machine.getBlockPos();
                    if (!cell.equals(Weathers.at(level, pos))) {
                        continue;
                    }
                    if (machine instanceof TrayBlockEntity) {
                        trays.add(pos.immutable());
                    }
                    BlockState state = machine.getBlockState();
                    if (machines.size() < limit && parts.stream().anyMatch(w -> state.is(ModContent.LIKES.get(w)))) {
                        machines.add(new Machine(pos.immutable(), state.is(ModContent.POWER_PLANTS)));
                    }
                }
            }
        }
    }
}
