package io.github.stanis360.wurmloch.block;

import io.github.stanis360.wurmloch.Kind;
import io.github.stanis360.wurmloch.ModContent;
import io.github.stanis360.wurmloch.data.PressRecipe;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Presst aus den Teilen anderer Maschinen die Bauteile für größere Wurmlöcher. */
final class SpacePress extends Machine {
    private PressRecipe recipe;
    private boolean lookAgain = true;

    SpacePress(BlockPos pos, BlockState state) {
        super(Kind.SPACE_PRESS, pos, state);
    }

    @Override
    protected void inputChanged() {
        lookAgain = true;
    }

    @Override
    protected Status work() {
        if (lookAgain) {
            lookAgain = false;
            PressRecipe before = recipe;
            recipe = PressRecipe.of(level, kind).filter(r -> r.matches(new PressRecipe.Input(inputs()), level)).findFirst().orElse(null);
            if (recipe != before) {
                progress = 0;
            }
        }
        if (recipe == null) {
            return Status.NEED;
        }
        if (recipe.tier() > tier) {
            return Status.NEED_TIER;
        }
        int ticks = Math.max(1, recipe.time() >> (tier - 1));
        int power = Math.max(1, recipe.energy() / ticks);
        if (!powered(power)) {
            return Status.NO_POWER;
        }
        if (advance(ticks, power)) {
            recipe.consume(items, kind.inputs, 1);
            sound(ModContent.Sounds.PRESS, 0.5f, 0.9f + level.random.nextFloat() * 0.2f);
            produce(List.of(recipe.result().copy()));
            lookAgain = true;
        }
        return Status.RUNNING;
    }

    /** Große Aufträge brauchen mehr Strom auf einmal als andere kleine Maschinen. */
    @Override
    public int energyCapacity() {
        return Math.max(super.energyCapacity(), new int[]{40_000, 200_000, 2_000_000, 20_000_000, 100_000_000, 500_000_000, 2_000_000_000}[tier - 1]);
    }
}
