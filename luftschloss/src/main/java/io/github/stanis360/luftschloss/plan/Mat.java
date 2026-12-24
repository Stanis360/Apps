package io.github.stanis360.luftschloss.plan;

import net.minecraft.world.level.block.Block;

/** Ein Material als ganzer Block, Treppe und Stufe. */
public record Mat(Block full, Block stairs, Block slab) {}
