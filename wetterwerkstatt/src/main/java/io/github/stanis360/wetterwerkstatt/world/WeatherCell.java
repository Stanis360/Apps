package io.github.stanis360.wetterwerkstatt.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.wetterwerkstatt.logic.Weather;
import io.github.stanis360.wetterwerkstatt.logic.WeatherMath;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Ein freigelassenes Wetter. Es reicht vom Himmel bis ins Nichts, der Umkreis zählt nur waagerecht. */
public record WeatherCell(int id, BlockPos center, Weather weather, int grade, int radius, long start, long end) {
    static final Codec<WeatherCell> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("id").forGetter(WeatherCell::id),
            BlockPos.CODEC.fieldOf("center").forGetter(WeatherCell::center),
            Codec.STRING.xmap(id -> Weather.byId(id) == null ? Weather.SUN : Weather.byId(id), Weather::id).fieldOf("weather").forGetter(WeatherCell::weather),
            Codec.intRange(1, WeatherMath.MAX_GRADE).fieldOf("grade").forGetter(WeatherCell::grade),
            Codec.INT.fieldOf("radius").forGetter(WeatherCell::radius),
            Codec.LONG.fieldOf("start").forGetter(WeatherCell::start),
            Codec.LONG.fieldOf("end").forGetter(WeatherCell::end)).apply(i, WeatherCell::new));

    private static final StreamCodec<ByteBuf, Weather> WEATHER = ByteBufCodecs.idMapper(i -> Weather.ALL.get(Math.floorMod(i, Weather.ALL.size())), Weather::ordinal);
    public static final StreamCodec<ByteBuf, WeatherCell> STREAM_CODEC = StreamCodec.of((out, c) -> {
        ByteBufCodecs.VAR_INT.encode(out, c.id);
        BlockPos.STREAM_CODEC.encode(out, c.center);
        WEATHER.encode(out, c.weather);
        ByteBufCodecs.VAR_INT.encode(out, c.grade);
        ByteBufCodecs.VAR_INT.encode(out, c.radius);
        ByteBufCodecs.VAR_LONG.encode(out, c.start);
        ByteBufCodecs.VAR_LONG.encode(out, c.end);
    }, in -> new WeatherCell(ByteBufCodecs.VAR_INT.decode(in), BlockPos.STREAM_CODEC.decode(in), WEATHER.decode(in), ByteBufCodecs.VAR_INT.decode(in),
            ByteBufCodecs.VAR_INT.decode(in), ByteBufCodecs.VAR_LONG.decode(in), ByteBufCodecs.VAR_LONG.decode(in)));

    public double distanceSqr(double x, double z) {
        double dx = x - center.getX() - 0.5;
        double dz = z - center.getZ() - 0.5;
        return dx * dx + dz * dz;
    }

    public boolean covers(double x, double z) {
        return distanceSqr(x, z) <= (radius + 0.5) * (radius + 0.5);
    }

    public int left(long time) {
        return (int) Math.max(0, end - time);
    }

    WeatherCell until(long newEnd) {
        return new WeatherCell(id, center, weather, grade, radius, start, newEnd);
    }
}
