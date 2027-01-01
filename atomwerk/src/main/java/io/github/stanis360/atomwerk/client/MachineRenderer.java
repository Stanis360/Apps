package io.github.stanis360.atomwerk.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.atomwerk.Element;
import io.github.stanis360.atomwerk.machine.Catcher;
import io.github.stanis360.atomwerk.machine.Fuser;
import io.github.stanis360.atomwerk.machine.HandSplitter;
import io.github.stanis360.atomwerk.machine.MachineBlock;
import io.github.stanis360.atomwerk.machine.Splitter;
import io.github.stanis360.atomwerk.machine.Status;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Das Bewegte an den Maschinen: Kern und Umlaufbahnen, Elementsymbole, Kurbel. */
final class MachineRenderer<T extends BlockEntity> implements BlockEntityRenderer<T> {
    private static final List<Element> STONE = List.of(Element.O, Element.SI, Element.FE, Element.AL, Element.CU, Element.C);

    @Override
    public void render(T entity, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float time = entity.getLevel().getGameTime() % 72_000 + partial;
        switch ((BlockEntity) entity) {
            case Splitter splitter -> {
                pose.pushPose();
                Draw.face(pose, splitter.getBlockState().getValue(MachineBlock.FACING));
                boolean on = splitter.status() == Status.RUNS;
                VertexConsumer out = buffers.getBuffer(Draw.WHITE);
                pose.translate(0, 0, 0.32);
                orbit(out, pose, STONE, on ? time * 5 : 0);
                core(out, pose, on ? time * 6 : 20, on);
                pose.popPose();
            }
            case Catcher catcher -> {
                Element e = catcher.element();
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    pose.pushPose();
                    Draw.face(pose, side);
                    if (e != null) {
                        Draw.box(buffers.getBuffer(Draw.WHITE), pose.last(), -0.22F, -0.13F, 0.49F, 0.22F, 0.31F, 0.503F, 0x10181F, LightTexture.FULL_BRIGHT);
                        boolean ok = catcher.status() == Status.RUNS;
                        Draw.box(buffers.getBuffer(Draw.WHITE), pose.last(), -0.22F, -0.13F, 0.49F, 0.22F, -0.09F, 0.506F, ok ? 0x2FB57A : catcher.status().color, LightTexture.FULL_BRIGHT);
                    }
                    Draw.text(pose, buffers, e == null ? "?" : e.symbol, 0.11F, 0.508F, 0.26F, e == null ? 0x6F8796 : e == Element.C ? 0xB8C4CC : e.color);
                    pose.popPose();
                }
            }
            case Fuser fuser -> {
                pose.pushPose();
                Draw.face(pose, fuser.getBlockState().getValue(MachineBlock.FACING));
                pose.translate(0, 0, 0.32);
                boolean on = fuser.status() == Status.RUNS;
                if (fuser.recipe() == null) {
                    Draw.text(pose, buffers, "?", 0, 0, 0.3F, 0x6F8796);
                } else {
                    List<Element> formula = List.copyOf(fuser.recipe().atoms().map().keySet());
                    orbit(buffers.getBuffer(Draw.WHITE), pose, formula, on ? time * 7 : 0);
                    pose.mulPose(Axis.YP.rotationDegrees(on ? time * 3 : 20));
                    pose.scale(0.3F, 0.3F, 0.3F);
                    Minecraft.getInstance().getItemRenderer().renderStatic(fuser.product(), ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, buffers, entity.getLevel(), 0);
                }
                pose.popPose();
            }
            case HandSplitter hand -> {
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    pose.pushPose();
                    Draw.face(pose, side);
                    Draw.box(buffers.getBuffer(Draw.WHITE), pose.last(), -0.2F, -0.3F, 0.3F, 0.2F, -0.01F, 0.315F, 0x10181F, light);
                    Draw.text(pose, buffers, hand.element().symbol, -0.15F, 0.318F, 0.2F, hand.element() == Element.C ? 0xB8C4CC : hand.element().color);
                    pose.popPose();
                }
                hand.angle += (hand.turns() * 90 - hand.angle) * 0.15F;
                pose.pushPose();
                pose.translate(0.5, 0.75, 0.5);
                pose.mulPose(Axis.YN.rotationDegrees(hand.angle));
                VertexConsumer out = buffers.getBuffer(Draw.WHITE);
                Draw.box(out, pose.last(), -0.05F, 0, -0.05F, 0.05F, 0.16F, 0.05F, 0x8A98A3, light);
                Draw.box(out, pose.last(), -0.04F, 0.16F, -0.05F, 0.36F, 0.22F, 0.05F, 0xA9B7C1, light);
                Draw.box(out, pose.last(), 0.29F, 0.22F, -0.04F, 0.37F, 0.4F, 0.04F, 0x9A6B3F, light);
                pose.popPose();
            }
            default -> {}
        }
    }

    private static void core(VertexConsumer out, PoseStack pose, float angle, boolean on) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(angle));
        pose.mulPose(Axis.XP.rotationDegrees(angle * 0.6F));
        float r = 0.045F;
        for (int i = 0; i < 8; i++) {
            Draw.cube(out, pose.last(), (i & 1) == 0 ? -r : r, (i & 2) == 0 ? -r : r, (i & 4) == 0 ? -r : r, r * 0.95F, Integer.bitCount(i) % 2 == 0 ? on ? 0x49E6DA : 0x4C6A74 : on ? 0xFF8A5C : 0x6E5A58,
                    LightTexture.FULL_BRIGHT);
        }
        pose.popPose();
    }

    private static void orbit(VertexConsumer out, PoseStack pose, List<Element> atoms, float angle) {
        int n = atoms.size();
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians(angle + 360.0 * i / n);
            double tilt = i % 2 == 0 ? 0.5 : -0.5;
            float x = (float) (Math.cos(a) * 0.25);
            float y = (float) (Math.sin(a) * 0.16 + Math.cos(a) * tilt * 0.14);
            Draw.cube(out, pose.last(), x, y, (float) Math.sin(a) * 0.08F, 0.028F, atoms.get(i).color, LightTexture.FULL_BRIGHT);
        }
    }

    @Override
    public int getViewDistance() {
        return 40;
    }
}
