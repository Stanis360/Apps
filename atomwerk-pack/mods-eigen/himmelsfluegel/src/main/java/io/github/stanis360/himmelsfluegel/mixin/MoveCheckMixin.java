package io.github.stanis360.himmelsfluegel.mixin;

import io.github.stanis360.himmelsfluegel.logic.WingMath;
import io.github.stanis360.himmelsfluegel.wings.Flight;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Minecraft setzt auf Servern jeden zurück, der in einem Tick zu weit kommt ("moved too quickly"), auch wenn nach einem Ruckler
 * nur mehrere Bewegungen zugleich ankommen. Bei Boost und Dash reichen dafür schon drei. Alle anderen Prüfungen bleiben, auch die auf Wände.
 */
@Mixin(ServerGamePacketListenerImpl.class)
abstract class MoveCheckMixin {
    /** Quadrat der Strecke, die drei Sekunden Ruckeln beim höchsten Tempo aufstauen. Gemessen auf dem Testserver: fast zwei, wenn neue Chunks entstehen. */
    private static final float RUSH = (float) Math.pow(WingMath.LONGEST_STEP * 60, 2);

    @Shadow
    public ServerPlayer player;

    @ModifyConstant(method = "handleMovePlayer", constant = @Constant(floatValue = 100.0F))
    private float himmelsfluegel$rush(float limit) {
        return Flight.of(player).mayRush() ? RUSH : limit;
    }
}
