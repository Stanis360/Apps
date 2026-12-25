package io.github.stanis360.wetterwerkstatt.world;

import io.github.stanis360.wetterwerkstatt.WeatherConfig;
import io.github.stanis360.wetterwerkstatt.logic.Weather;
import io.github.stanis360.wetterwerkstatt.logic.WeatherMath;
import io.github.stanis360.wetterwerkstatt.net.CellsPayload;
import io.github.stanis360.wetterwerkstatt.net.Send;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.saveddata.SavedData;

/** Alle freigelassenen Wetter einer Welt. */
public final class WeatherMap extends SavedData {
    private static final Factory<WeatherMap> FACTORY = new Factory<>(WeatherMap::new, WeatherMap::load);

    private final List<WeatherCell> cells = new ArrayList<>();
    private final Map<Integer, CellEngine> engines = new HashMap<>();
    private int nextId = 1;
    private boolean unsent;

    public static WeatherMap of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "wetterwerkstatt");
    }

    private static WeatherMap load(CompoundTag tag, HolderLookup.Provider registries) {
        WeatherMap map = new WeatherMap();
        for (Tag entry : tag.getList("cells", Tag.TAG_COMPOUND)) {
            WeatherCell.CODEC.parse(NbtOps.INSTANCE, entry).result().ifPresent(map.cells::add);
        }
        map.nextId = tag.getInt("next");
        return map;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        cells.forEach(cell -> WeatherCell.CODEC.encodeStart(NbtOps.INSTANCE, cell).result().ifPresent(list::add));
        tag.put("cells", list);
        tag.putInt("next", nextId);
        return tag;
    }

    public List<WeatherCell> cells() {
        return cells;
    }

    /** Lässt ein Wetter frei. Dasselbe Wetter an derselben Stelle hält nur länger an, ein anderes löst das alte ab. */
    public WeatherCell release(ServerLevel level, BlockPos center, Weather weather, int grade, int radius, int ticks) {
        long now = level.getGameTime();
        int duration = (int) Math.max(WeatherMath.SECOND, ticks * WeatherConfig.DURATION.get());
        WeatherCell old = Weathers.at(cells, center.getX() + 0.5, center.getZ() + 0.5);
        WeatherCell cell;
        if (old != null && old.weather() == weather && old.grade() == grade && old.radius() >= radius) {
            cell = old.until(Math.max(old.end(), Math.min(old.end() + duration, now + (long) duration * WeatherMath.MAX_STACKED)));
            cells.set(cells.indexOf(old), cell);
        } else {
            if (old != null) {
                remove(old);
            }
            cell = new WeatherCell(nextId++, center.immutable(), weather, grade, radius, now, now + duration);
            cells.add(cell);
        }
        level.playSound(null, center.getX(), center.getY() + 12, center.getZ(), weather.contains(Weather.THUNDER) ? SoundEvents.LIGHTNING_BOLT_THUNDER
                : SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.WEATHER, 3, 0.8f + 0.1f * grade);
        changed();
        Milestones.released(level, cell);
        return cell;
    }

    public void end(WeatherCell cell) {
        if (cells.contains(cell)) {
            remove(cell);
            changed();
        }
    }

    private void remove(WeatherCell cell) {
        cells.remove(cell);
        engines.remove(cell.id());
    }

    private void changed() {
        setDirty();
        unsent = true;
    }

    void tick(ServerLevel level) {
        if (cells.isEmpty() && !unsent) {
            return;
        }
        long now = level.getGameTime();
        for (WeatherCell cell : List.copyOf(cells)) {
            if (cell.end() <= now) {
                end(cell);
            } else {
                engines.computeIfAbsent(cell.id(), id -> new CellEngine()).tick(level, cell);
            }
        }
        if (unsent) {
            unsent = false;
            Send.to(level.players(), new CellsPayload(List.copyOf(cells)));
        }
    }

    @Nullable
    CellEngine engine(WeatherCell cell) {
        return engines.get(cell.id());
    }

    /** Wie viele Anlagen dieses Wetter gerade schneller macht. */
    public int machines(WeatherCell cell) {
        CellEngine engine = engine(cell);
        return engine == null ? 0 : engine.machines();
    }
}
