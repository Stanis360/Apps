package io.github.stanis360.sternengiesserei.cast;

import io.github.stanis360.sternengiesserei.block.LightningCoilBlockEntity;
import io.github.stanis360.sternengiesserei.logic.FoundryMath;
import io.github.stanis360.sternengiesserei.logic.Metal;
import io.github.stanis360.sternengiesserei.logic.Shape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/** Metalle, die erst beim Erstarren zu etwas Besserem werden: Mondsilber unter den Sternen, Blitzgold durch einen Stromstoß. */
public final class Refining {
    private Refining() {}

    /** Nur Barren, Klumpen und Blöcke verwandeln sich. Werkzeug und Bauteile bleiben, was sie sind. */
    private static boolean changes(Shape shape) {
        return shape == Shape.INGOT || shape == Shape.NUGGET || shape == Shape.BLOCK;
    }

    /** Was an dieser Stelle gerade aus dem Metall würde. */
    public static Metal target(Level level, BlockPos pos, Metal metal, Shape shape) {
        if (!changes(shape)) {
            return metal;
        }
        if (metal == Metal.NOVA && isStarry(level) && level.canSeeSky(pos.above())) {
            return Metal.MOON_SILVER;
        }
        return metal == Metal.MOON_SILVER && hasCoil(level, pos) ? Metal.LIGHTNING_GOLD : metal;
    }

    /** Für wie viele Teile der Strom in den Blitzspulen reicht. */
    public static int affordable(Level level, BlockPos pos, Metal target, Shape shape, int count) {
        if (target != Metal.LIGHTNING_GOLD || !changes(shape) || !hasCoil(level, pos)) {
            return count;
        }
        long stored = 0;
        for (Direction side : Direction.values()) {
            stored += level.getBlockEntity(pos.relative(side)) instanceof LightningCoilBlockEntity coil ? coil.energy() : 0;
        }
        return (int) Math.min(count, stored / FoundryMath.surge(shape.cost));
    }

    /** Zieht den Strom für {@code count} Teile aus den Blitzspulen daneben. */
    public static void pay(Level level, BlockPos pos, Metal target, Shape shape, int count) {
        if (target != Metal.LIGHTNING_GOLD || !changes(shape)) {
            return;
        }
        long left = FoundryMath.surge(shape.cost) * count;
        for (Direction side : Direction.values()) {
            if (left > 0 && level.getBlockEntity(pos.relative(side)) instanceof LightningCoilBlockEntity coil) {
                left -= coil.discharge(left, side.getOpposite());
            }
        }
    }

    private static boolean hasCoil(Level level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            if (level.getBlockEntity(pos.relative(side)) instanceof LightningCoilBlockEntity) {
                return true;
            }
        }
        return false;
    }

    /** Nacht in einer Welt mit Himmel. */
    public static boolean isStarry(Level level) {
        long time = level.getDayTime() % 24000;
        return level.dimensionType().hasSkyLight() && (level.dimensionType().hasFixedTime() ? level.isNight() : time > 13000 && time < 23000);
    }
}
