package io.github.stanis360.schleimlabor.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.schleimlabor.block.JarBlockEntity;
import io.github.stanis360.schleimlabor.item.SampleItem;
import io.github.stanis360.schleimlabor.logic.Species;
import io.github.stanis360.schleimlabor.work.Work;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

final class JarRenderer implements BlockEntityRenderer<JarBlockEntity> {
    /** Kantenlänge je Größe, der Riese füllt sein Glas fast aus. */
    private static final float[] SIZES = {0.28f, 0.35f, 0.42f, 0.49f, 0.56f};

    @Override
    public void render(JarBlockEntity jar, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float floor = 2.05f;
        for (int i = 0; i <= JarBlockEntity.TANKS; i++) {
            FluidStack fluid = i < JarBlockEntity.TANKS ? jar.tank(i) : jar.outputFluid();
            if (!fluid.isEmpty()) {
                float height = 0.4f + 1.6f * Mth.sqrt(Math.min(1, fluid.getAmount() / (float) jar.fluidRoom()));
                Liquid.layer(pose, buffers, fluid, 1.3f + i * 0.05f, floor, floor + height, light);
                floor += height;
            }
        }
        float beat = jar.age + partialTick + (jar.getBlockPos().hashCode() & 63);
        pose.pushPose();
        pose.translate(0.5, floor / 16, 0.5);
        Species species = jar.species();
        if (species != null) {
            pose.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partialTick, jar.yawBefore, jar.yaw)));
            boolean busy = jar.status() == JarBlockEntity.Status.WORKING;
            SlimeModel.draw(pose, buffers, species, SIZES[jar.genes().size() - 1], beat, busy, light, busy ? inside(jar) : ItemStack.EMPTY);
        } else if (jar.slime().getItem() instanceof SampleItem sample) {
            // Aus der Probe wächst nach und nach ein winziger Schleim.
            SlimeModel.draw(pose, buffers, sample.species, 0.06f + 0.2f * jar.hatching(), beat, false, light, ItemStack.EMPTY);
        }
        pose.popPose();
    }

    /** Man sieht im Bauch, woran er arbeitet: erst die Zutat, dann das Ergebnis. */
    private static ItemStack inside(JarBlockEntity jar) {
        Work work = jar.current();
        if (work == null) {
            return ItemStack.EMPTY;
        }
        ItemStack first = jar.input(0).kind();
        for (int i = 1; i < JarBlockEntity.INPUTS && first.isEmpty(); i++) {
            first = jar.input(i).kind();
        }
        return jar.age % 40 < 20 || work.result().isEmpty() ? first.isEmpty() ? work.result() : first : work.result();
    }
}
