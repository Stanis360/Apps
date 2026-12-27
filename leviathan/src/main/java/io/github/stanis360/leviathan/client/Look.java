package io.github.stanis360.leviathan.client;

import io.github.stanis360.leviathan.ModContent;
import io.github.stanis360.leviathan.body.Mat;
import io.github.stanis360.leviathan.body.Species;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Übersetzt die Bestandteile eines Körpers in Blöcke. */
final class Look {
    private Look() {}

    static BlockState of(Species species, Mat mat, int seed) {
        int roll = Math.floorMod(seed * 31 ^ seed >>> 5, 16);
        return switch (mat) {
            case SKIN -> own("scales_" + species.skin);
            case DARK, SHELL_ALT -> own("scales_" + species.dark);
            case SHELL -> own("scales_" + (species.form == io.github.stanis360.leviathan.body.Form.NAUTILUS ? species.skin : species.dark));
            case BELLY -> own("hide_" + species.belly);
            case GLOW -> own("glow_" + species.glow);
            case EYE -> own("eye_" + species.eye);
            case PUPIL -> Blocks.BLACK_CONCRETE.defaultBlockState();
            case TOOTH -> own("horn");
            case LOG -> (species.zone == 6 ? Blocks.CHERRY_LOG : Blocks.OAK_LOG).defaultBlockState();
            case LEAVES -> (species.zone == 6 ? Blocks.CHERRY_LEAVES : roll < 6 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES).defaultBlockState()
                    .setValue(LeavesBlock.PERSISTENT, true);
            case CRYSTAL -> crystal(species, roll);
            case CRUST -> pick(roll, crust(species.ground));
            case CRUST_ALT -> pick(roll, crustAlt(species.ground));
            case OVERGROWTH -> pick(roll, growth(species.ground));
        };
    }

    private static BlockState own(String name) {
        return ModContent.SKIN.get(name).get().defaultBlockState();
    }

    private static BlockState pick(int roll, Block... blocks) {
        return blocks[roll % blocks.length].defaultBlockState();
    }

    private static Block[] crust(Species.Ground ground) {
        return switch (ground) {
            case STONE -> new Block[] {Blocks.STONE, Blocks.STONE, Blocks.ANDESITE};
            case MOSS, GARDEN -> new Block[] {Blocks.MOSSY_COBBLESTONE, Blocks.STONE, Blocks.ROOTED_DIRT};
            case ICE -> new Block[] {Blocks.PACKED_ICE, Blocks.STONE, Blocks.PACKED_ICE};
            case NETHER -> new Block[] {Blocks.BLACKSTONE, Blocks.BASALT, Blocks.NETHERRACK};
            case CRYSTAL -> new Block[] {Blocks.CALCITE, Blocks.STONE, Blocks.SMOOTH_BASALT};
            case DEEP -> new Block[] {Blocks.DEEPSLATE, Blocks.TUFF, Blocks.COBBLED_DEEPSLATE};
            case SKY -> new Block[] {Blocks.CALCITE, Blocks.DIORITE};
            case END -> new Block[] {Blocks.END_STONE, Blocks.END_STONE, Blocks.END_STONE_BRICKS};
            case SCULK -> new Block[] {Blocks.DEEPSLATE, Blocks.SCULK, Blocks.COBBLED_DEEPSLATE};
        };
    }

    private static Block[] crustAlt(Species.Ground ground) {
        return switch (ground) {
            case STONE -> new Block[] {Blocks.COBBLESTONE, Blocks.GRAVEL, Blocks.ANDESITE};
            case MOSS, GARDEN -> new Block[] {Blocks.MOSS_BLOCK, Blocks.COBBLESTONE};
            case ICE -> new Block[] {Blocks.SNOW_BLOCK, Blocks.BLUE_ICE};
            case NETHER -> new Block[] {Blocks.MAGMA_BLOCK, Blocks.BLACKSTONE, Blocks.BLACKSTONE};
            case CRYSTAL -> new Block[] {Blocks.AMETHYST_BLOCK, Blocks.CALCITE};
            case DEEP -> new Block[] {Blocks.POLISHED_BLACKSTONE, Blocks.COBBLED_DEEPSLATE};
            case SKY -> new Block[] {Blocks.QUARTZ_BLOCK, Blocks.PRISMARINE_BRICKS};
            case END -> new Block[] {Blocks.PURPUR_BLOCK, Blocks.END_STONE};
            case SCULK -> new Block[] {Blocks.SCULK, Blocks.SCULK, Blocks.TUFF};
        };
    }

    private static Block[] growth(Species.Ground ground) {
        return switch (ground) {
            case STONE, CRYSTAL -> new Block[] {Blocks.MOSS_BLOCK, Blocks.MOSSY_COBBLESTONE};
            case MOSS, GARDEN -> new Block[] {Blocks.MOSS_BLOCK, Blocks.MOSS_BLOCK, Blocks.FLOWERING_AZALEA_LEAVES};
            case ICE -> new Block[] {Blocks.SNOW_BLOCK};
            case NETHER -> new Block[] {Blocks.CRIMSON_NYLIUM, Blocks.NETHER_WART_BLOCK, Blocks.MAGMA_BLOCK};
            case DEEP -> new Block[] {Blocks.WARPED_WART_BLOCK, Blocks.TUFF};
            case SKY -> new Block[] {Blocks.PRISMARINE, Blocks.SEA_LANTERN, Blocks.PRISMARINE};
            case END -> new Block[] {Blocks.END_STONE, Blocks.PURPUR_BLOCK};
            case SCULK -> new Block[] {Blocks.SCULK, Blocks.SCULK_CATALYST};
        };
    }

    private static BlockState crystal(Species species, int roll) {
        return switch (species.ground) {
            case ICE, SKY -> Blocks.BLUE_ICE.defaultBlockState();
            case NETHER -> roll < 8 ? Blocks.SHROOMLIGHT.defaultBlockState() : Blocks.BASALT.defaultBlockState();
            case SCULK -> own("glow_cyan");
            case END -> Blocks.PURPUR_PILLAR.defaultBlockState();
            default -> roll < 5 ? own("glow_" + species.glow) : Blocks.AMETHYST_BLOCK.defaultBlockState();
        };
    }
}
