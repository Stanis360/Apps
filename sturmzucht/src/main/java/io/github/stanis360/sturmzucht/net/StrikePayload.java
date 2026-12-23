package io.github.stanis360.sturmzucht.net;

import io.github.stanis360.sturmzucht.StormConfig;
import io.github.stanis360.sturmzucht.Sturmzucht;
import io.github.stanis360.sturmzucht.block.KettleBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Sagt den Spielern in der Nähe, wo gerade ein Blitz eingeschlagen ist. */
public record StrikePayload(BlockPos kettle, BlockPos target, boolean caught) implements CustomPacketPayload {
    public static final Type<StrikePayload> TYPE = new Type<>(Sturmzucht.id("strike"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StrikePayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, StrikePayload::kettle,
            BlockPos.STREAM_CODEC, StrikePayload::target,
            ByteBufCodecs.BOOL, StrikePayload::caught,
            StrikePayload::new);

    @Override
    public Type<StrikePayload> type() {
        return TYPE;
    }

    void handleOnClient(Level level) {
        if (level.getBlockEntity(kettle) instanceof KettleBlockEntity storm && storm.addBolt(target, caught)) {
            sparks(level);
            float volume = StormConfig.THUNDER_VOLUME.get().floatValue();
            if (volume > 0) {
                level.playLocalSound(target, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.BLOCKS, volume,
                        1.2f + level.random.nextFloat() * 0.5f, false);
            }
        }
    }

    private void sparks(Level level) {
        RandomSource random = level.random;
        double y = target.getY() + (caught ? 1.85 : 0.1);
        for (int i = 0; i < 12; i++) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, target.getX() + 0.5, y, target.getZ() + 0.5,
                    (random.nextDouble() - 0.5) * 3, random.nextDouble() * 2, (random.nextDouble() - 0.5) * 3);
        }
        for (int i = 0; i < 5 && !caught; i++) {
            level.addParticle(ParticleTypes.LARGE_SMOKE, target.getX() + random.nextDouble(), y, target.getZ() + random.nextDouble(), 0, 0.03, 0);
        }
    }

    public static void handle(StrikePayload payload, IPayloadContext context) {
        payload.handleOnClient(context.player().level());
    }
}
