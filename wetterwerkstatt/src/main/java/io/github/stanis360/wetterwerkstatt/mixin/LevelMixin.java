package io.github.stanis360.wetterwerkstatt.mixin;

import io.github.stanis360.wetterwerkstatt.logic.Weather;
import io.github.stanis360.wetterwerkstatt.world.WeatherCell;
import io.github.stanis360.wetterwerkstatt.world.Weathers;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Freigelassener Regen gilt auch für das Spiel als Regen: Er löscht Feuer, tränkt Äcker und füllt den Sturmkessel. */
@Mixin(Level.class)
abstract class LevelMixin {
    @Inject(method = "isRainingAt", at = @At("RETURN"), cancellable = true)
    private void wetterwerkstatt$ownRain(BlockPos pos, CallbackInfoReturnable<Boolean> info) {
        if (!info.getReturnValueZ()) {
            Level level = (Level) (Object) this;
            WeatherCell cell = Weathers.at(level, pos);
            if (cell != null && cell.weather().contains(Weather.RAIN) && level.canSeeSky(pos)) {
                info.setReturnValue(true);
            }
        }
    }
}
