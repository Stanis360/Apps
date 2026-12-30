package io.github.stanis360.stahlhimmel.compat;

import io.github.stanis360.stahlhimmel.ModContent;
import io.github.stanis360.stahlhimmel.Stahlhimmel;
import io.github.stanis360.stahlhimmel.block.Machine;
import io.github.stanis360.stahlhimmel.block.MachineBlock;
import io.github.stanis360.stahlhimmel.block.Plant;
import io.github.stanis360.stahlhimmel.client.StatusLine;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** Beim Anschauen einer Maschine steht gleich da, ob sie läuft und was ihr fehlt. Jade bleibt freiwillig. */
@WailaPlugin
public final class JadeSupport implements IWailaPlugin, IBlockComponentProvider {
    private static final ResourceLocation ID = Stahlhimmel.id("status");

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(this, MachineBlock.class);
        registration.registerBlockComponent(this, Block.class);
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        Machine machine = accessor.getBlockEntity() instanceof Machine there ? there : accessor.getBlockState().is(ModContent.FRAMES) ? plant(accessor.getPosition()) : null;
        if (machine == null || accessor.getBlock() instanceof MachineBlock && tooltip.get(ID).iterator().hasNext()) {
            return;
        }
        if (machine.kind.maxTier > machine.kind.minTier) {
            tooltip.add(Component.translatable("tier.stahlhimmel." + machine.tier()).append(machine.chipped() ? " x4" : "").withColor(0xE0B44C), ID);
        }
        StatusLine.of(machine).forEach(line -> tooltip.add(line, ID));
    }

    private static Machine plant(BlockPos pos) {
        for (Machine machine : Machine.SEEN) {
            BlockPos d = pos.subtract(machine.getBlockPos());
            if (machine instanceof Plant plant && Math.max(Math.abs(d.getX()), Math.abs(d.getZ())) <= 4 && d.getY() >= 0 && d.getY() < 8
                    && plant.built() > 0 && Math.max(Math.abs(d.getX()), Math.abs(d.getZ())) == plant.built() + 1) {
                return plant;
            }
        }
        return null;
    }

    @Override
    public ResourceLocation getUid() {
        return ID;
    }
}
