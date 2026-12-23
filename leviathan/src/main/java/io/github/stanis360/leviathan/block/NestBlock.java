package io.github.stanis360.leviathan.block;

import io.github.stanis360.leviathan.ModContent;
import net.minecraft.world.level.block.Block;

public final class NestBlock extends MachineBlock {
    public NestBlock(Properties properties) {
        super(properties, ModContent.NEST_ENTITY, Block.box(0, 0, 0, 16, 8, 16));
    }
}
