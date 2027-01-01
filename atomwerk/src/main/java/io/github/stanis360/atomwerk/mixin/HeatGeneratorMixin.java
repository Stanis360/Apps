package io.github.stanis360.atomwerk.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Mekanisms Wärmegenerator verbrennt Brennstoff weiter, solange auch nur ein Joule in seinen Speicher passt.
 * Hier wartet er, bis sich ein Tick lohnt. So bleibt Kohle übrig, statt ungenutzt zu verpuffen.
 */
@Pseudo
@Mixin(targets = "mekanism.generators.common.tile.TileEntityHeatGenerator", remap = false)
abstract class HeatGeneratorMixin {
    /** In Joule. Der Speicher fasst 160.000. */
    private static final long WORTH = 20_000;

    @ModifyExpressionValue(method = "onUpdateServer", require = 0, remap = false,
            at = @At(value = "INVOKE", target = "Lmekanism/common/capabilities/energy/BasicEnergyContainer;getNeeded()J"))
    private long atomwerk$waitUntilWorthIt(long needed) {
        return needed < WORTH ? 0 : needed;
    }

    /** Fester Brennstoff wird im Tank zu Lava. Er zählt zehnfach, sonst wäre ein Eimer Lava so viel wert wie zwölf Kohle. */
    @ModifyReturnValue(method = "lambda$getInitialInventory$2", require = 0, remap = false, at = @At("RETURN"))
    private static int atomwerk$solidFuel(int lava) {
        return lava * 10;
    }
}
