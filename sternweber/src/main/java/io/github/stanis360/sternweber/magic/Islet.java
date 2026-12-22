package io.github.stanis360.sternweber.magic;

import io.github.stanis360.sternweber.logic.StarColor;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;

/** Eine kleine schwebende Insel, die der Drachen wachsen lässt. Ersetzt nur Luft und Pflanzen, nie gebaute Blöcke. */
public final class Islet {
    private record Style(Block top, Block below, Block core, Block speckle, Block[] plants, ResourceKey<ConfiguredFeature<?, ?>> tree) {}

    private record Part(BlockPos pos, BlockState state) {}

    private Islet() {}

    private static Style style(StarColor color) {
        return switch (color) {
            case RED -> new Style(Blocks.CRIMSON_NYLIUM, Blocks.NETHERRACK, Blocks.BLACKSTONE, Blocks.MAGMA_BLOCK,
                    new Block[] {Blocks.CRIMSON_ROOTS, Blocks.CRIMSON_FUNGUS}, TreeFeatures.CRIMSON_FUNGUS_PLANTED);
            case GOLD -> new Style(Blocks.SAND, Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.TERRACOTTA,
                    new Block[] {Blocks.DEAD_BUSH, Blocks.CACTUS}, null);
            case GREEN -> new Style(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.MOSSY_COBBLESTONE,
                    new Block[] {Blocks.SHORT_GRASS, Blocks.DANDELION, Blocks.POPPY, Blocks.CORNFLOWER, Blocks.OXEYE_DAISY}, TreeFeatures.FANCY_OAK);
            case BLUE -> new Style(Blocks.PRISMARINE, Blocks.PRISMARINE, Blocks.DARK_PRISMARINE, Blocks.SEA_LANTERN, new Block[0], null);
            case VIOLET -> new Style(Blocks.END_STONE, Blocks.END_STONE, Blocks.END_STONE, Blocks.OBSIDIAN, new Block[0], TreeFeatures.CHERRY);
            case WHITE -> new Style(Blocks.SNOW_BLOCK, Blocks.CALCITE, Blocks.CALCITE, Blocks.PACKED_ICE,
                    new Block[] {Blocks.WHITE_TULIP, Blocks.AZURE_BLUET}, TreeFeatures.SPRUCE);
        };
    }

    /** @param top Mitte der Oberfläche */
    public static void raise(ServerLevel level, Player player, BlockPos top, StarColor color, int radius) {
        Style style = style(color);
        List<Part> parts = plan(level.random, top, style, color, radius);
        int perTick = Math.max(3, parts.size() / 60);
        int growTicks = (parts.size() + perTick - 1) / perTick;
        DustParticleOptions dust = new DustParticleOptions(Vec3.fromRGB24(color.rgb).toVector3f(), 2);
        Tasks.run(growTicks, tick -> {
            for (Part part : parts.subList(tick * perTick, Math.min(parts.size(), (tick + 1) * perTick))) {
                place(level, player, part.pos, part.state);
            }
            Vec3 at = Vec3.atCenterOf(parts.get(tick * perTick).pos);
            level.sendParticles(dust, at.x, at.y, at.z, 8, radius * 0.4, radius * 0.3, radius * 0.4, 0);
            if (tick % 4 == 0) {
                level.playSound(null, top, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 0.6f + tick / (float) growTicks);
            }
        });
        Tasks.later(growTicks + 1, () -> decorate(level, player, top, style, radius));
    }

    private static List<Part> plan(RandomSource random, BlockPos top, Style style, StarColor color, int radius) {
        SimplexNoise noise = new SimplexNoise(random);
        List<Part> parts = new ArrayList<>();
        boolean pond = color == StarColor.BLUE;
        for (int x = -radius - 1; x <= radius + 1; x++) {
            for (int z = -radius - 1; z <= radius + 1; z++) {
                double edge = radius * (0.88 + 0.16 * noise.getValue(x * 0.18, z * 0.18));
                double distance = Math.sqrt(x * x + z * z);
                if (distance > edge) {
                    continue;
                }
                double inner = 1 - distance / edge;
                int depth = 1 + (int) (Math.pow(inner, 0.75) * radius * 0.95 + noise.getValue(x * 0.35 + 40, z * 0.35) * 1.3 * Math.min(1, inner * 4));
                for (int y = 0; y < Math.max(1, depth); y++) {
                    Block block = y == 0 ? style.top : y < 1 + radius / 4 ? style.below : style.core;
                    if (y > 0 && random.nextInt(12) == 0) {
                        block = style.speckle;
                    }
                    if (pond && inner > 0.3 && y < 2) {
                        block = y == 0 ? Blocks.WATER : Blocks.SAND;
                    }
                    parts.add(new Part(top.offset(x, -y, z), block.defaultBlockState()));
                }
            }
        }
        // Von der Mitte nach außen, Wasser zuletzt, damit es nicht ausläuft.
        parts.sort(Comparator.comparing((Part p) -> p.state.is(Blocks.WATER)).thenComparingDouble(p -> p.pos.distSqr(top.below(radius / 3))));
        return parts;
    }

    private static void decorate(ServerLevel level, Player player, BlockPos top, Style style, int radius) {
        RandomSource random = level.random;
        if (style.tree != null && radius >= 4 && level.getBlockState(top).is(style.top)) {
            Optional<Holder.Reference<ConfiguredFeature<?, ?>>> tree =
                    level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE).get(style.tree);
            tree.ifPresent(t -> t.value().place(level, level.getChunkSource().getGenerator(), random, top.above()));
        }
        for (int i = 0; style.plants.length > 0 && i < radius * radius; i++) {
            BlockPos pos = top.offset(random.nextInt(radius * 2 + 1) - radius, 1, random.nextInt(radius * 2 + 1) - radius);
            BlockState plant = style.plants[random.nextInt(style.plants.length)].defaultBlockState();
            if (level.isEmptyBlock(pos) && level.getBlockState(pos.below()).is(style.top) && plant.canSurvive(level, pos)) {
                place(level, player, pos, plant);
            }
        }
    }

    private static void place(ServerLevel level, Player player, BlockPos pos, BlockState state) {
        if (level.isOutsideBuildHeight(pos) || !level.isLoaded(pos) || !level.getBlockState(pos).canBeReplaced()
                || !level.mayInteract(player, pos)) {
            return;
        }
        BlockSnapshot before = BlockSnapshot.create(level.dimension(), level, pos);
        level.setBlock(pos, state, Block.UPDATE_ALL);
        // Schutzmods wie FTB Chunks lehnen das Ereignis in fremden Gebieten ab.
        if (EventHooks.onBlockPlace(player, before, Direction.UP)) {
            before.restore(Block.UPDATE_ALL);
        }
    }
}
