package io.github.stanis360.himmelsfluegel.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.stanis360.himmelsfluegel.wings.Wings;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.EquipmentSlot;
import org.jetbrains.annotations.Nullable;

/** Die Flügel auf dem Rücken eines Spielers. */
final class WingLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    /** Im Menü sind die Flügel immer offen, egal was der Spieler gerade tut. */
    @Nullable static Pose forced;

    WingLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack stack, MultiBufferSource buffers, int light, AbstractClientPlayer player, float swing, float amount, float partial, float age, float yaw, float pitch) {
        Wings wings = Wings.of(player);
        if (!wings.worn() || player.isInvisible() || forced == null && wings.hidden() && !Motion.airborne(player)) {
            return;
        }
        stack.pushPose();
        getParentModel().body.translateAndRotate(stack);
        boolean armor = !player.getItemBySlot(EquipmentSlot.CHEST).isEmpty();
        stack.translate(0, 4 / 16f, (armor ? 3.1f : 2.1f) / 16f);
        stack.scale(1, -1, 1);
        WingPainter.draw(stack, buffers, light, wings.style(), wings.stage(), forced != null ? forced : Motion.of(player).pose(partial), age, forced != null ? 0.25f : Motion.of(player).thrust(partial));
        stack.popPose();
    }
}
