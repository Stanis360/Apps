package io.github.stanis360.schleichrohre.line;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Eine Leitungsfarbe in einem Block. Funkstücke verbinden auch Dimensionen, darum gehört die Dimension dazu. */
public record Node(ResourceKey<Level> level, BlockPos pos, int lane) {}
