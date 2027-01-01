package io.github.stanis360.atomwerk.compat;

import io.github.stanis360.atomwerk.Atomwerk;
import io.github.stanis360.atomwerk.hall.Cell;
import io.github.stanis360.atomwerk.hall.WallBlock;
import io.github.stanis360.atomwerk.machine.Catcher;
import io.github.stanis360.atomwerk.machine.Collector;
import io.github.stanis360.atomwerk.machine.Fuser;
import io.github.stanis360.atomwerk.machine.HandSplitter;
import io.github.stanis360.atomwerk.machine.MachineBlock;
import io.github.stanis360.atomwerk.machine.Output;
import io.github.stanis360.atomwerk.machine.Panel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** Beim Anschauen steht da, was eingestellt ist und woran es hakt. */
@WailaPlugin
public final class JadeSupport implements IWailaPlugin, IBlockComponentProvider {
    private static final ResourceLocation ID = Atomwerk.id("status");

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(this, MachineBlock.class);
        registration.registerBlockComponent(this, WallBlock.class);
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        if (accessor.getBlock() instanceof WallBlock.Table table) {
            Cell cell = Cell.at(table.x(accessor.getBlockState()), table.y(accessor.getBlockState()));
            if (cell != null) {
                boolean lit = accessor.getBlockState().getValue(WallBlock.LIT);
                tooltip.add(Component.literal(cell.number + " ").append(cell.label()).withColor(lit ? Cell.color(cell.x, cell.y) : 0x8899A5));
                tooltip.add(cell.bonus.text(1).withColor(lit ? 0x2FB57A : 0x6F8796));
            }
            return;
        }
        switch (accessor.getBlockEntity()) {
            case HandSplitter hand when hand.recipe() != null ->
                    tooltip.add(Component.translatable("message.atomwerk.hand", hand.recipe().result().getHoverName(), hand.progress(), hand.recipe().hand()));
            case Collector collector -> tooltip.add(collector.status().text().withColor(collector.status().color));
            case Panel panel -> {
                if (panel instanceof Catcher catcher && catcher.element() != null) {
                    tooltip.add(catcher.element().label().withColor(0x26BEB4));
                } else if (panel instanceof Fuser fuser && !fuser.product().isEmpty()) {
                    tooltip.add(fuser.product().getHoverName().copy().withColor(0x26BEB4));
                }
                tooltip.add(panel.status().text().withColor(panel.status().color));
                if (panel instanceof Output output && output.stored() >= 0) {
                    tooltip.add(Component.translatable("gui.atomwerk.stored", output.stored()));
                }
            }
            case null, default -> {}
        }
    }

    @Override
    public ResourceLocation getUid() {
        return ID;
    }
}
