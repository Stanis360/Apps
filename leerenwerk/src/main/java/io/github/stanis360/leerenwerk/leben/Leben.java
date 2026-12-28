package io.github.stanis360.leerenwerk.leben;

import com.mojang.serialization.MapCodec;
import io.github.stanis360.leerenwerk.Leerenwerk;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Klänge und Partikel der Maschinen. Die Töne baut tools/klang.py, die Bilder tools/bild_partikel.py. */
public final class Leben {
    private static final DeferredRegister<SoundEvent> KLAENGE = DeferredRegister.create(Registries.SOUND_EVENT, Leerenwerk.ID);
    private static final DeferredRegister<ParticleType<?>> PARTIKEL = DeferredRegister.create(Registries.PARTICLE_TYPE, Leerenwerk.ID);

    /** Jeder Partikel trägt seine Farbe selbst. */
    public enum Art { DAMPF, NEBEL, ABGAS, FUNKE, STAUB, BLITZ, BLASE, BLATT, SCHIMMER, SOG }

    public static final Map<Art, Supplier<ParticleType<ColorParticleOption>>> ARTEN = new EnumMap<>(Art.class);
    public static final Map<Klangart, Supplier<SoundEvent>> SCHLEIFEN = new EnumMap<>(Klangart.class);
    public static final Supplier<SoundEvent> FERTIG = ton("fertig");
    public static final Supplier<SoundEvent> AUSBAU = ton("ausbau");
    public static final Supplier<SoundEvent> BLITZ = ton("blitz");

    static {
        for (Klangart k : Klangart.values()) {
            SCHLEIFEN.put(k, ton("schleife." + k.id()));
        }
        for (Art a : Art.values()) {
            ARTEN.put(a, PARTIKEL.register(a.name().toLowerCase(java.util.Locale.ROOT), () -> new ParticleType<ColorParticleOption>(false) {
                @Override
                public MapCodec<ColorParticleOption> codec() {
                    return ColorParticleOption.codec(this);
                }

                @Override
                public StreamCodec<? super RegistryFriendlyByteBuf, ColorParticleOption> streamCodec() {
                    return ColorParticleOption.streamCodec(this);
                }
            }));
        }
    }

    private Leben() {}

    private static Supplier<SoundEvent> ton(String id) {
        return KLAENGE.register(id, () -> SoundEvent.createVariableRangeEvent(Leerenwerk.id(id)));
    }

    public static ColorParticleOption partikel(Art a, int farbe) {
        return ColorParticleOption.create(ARTEN.get(a).get(), 0xFF000000 | farbe);
    }

    /** Ton und ein Kranz aus Licht um die ausgebaute Maschine */
    public static void ausbau(ServerLevel level, BlockPos pos) {
        level.playSound(null, pos, AUSBAU.get(), SoundSource.BLOCKS, 1, 1);
        level.sendParticles(partikel(Art.SCHIMMER, 0x6FE6FF), pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 30, 0.42, 0.4, 0.42, 0.02);
    }

    public static void anmelden(IEventBus bus) {
        KLAENGE.register(bus);
        PARTIKEL.register(bus);
    }
}
