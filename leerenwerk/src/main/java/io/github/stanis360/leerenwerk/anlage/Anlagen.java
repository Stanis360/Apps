package io.github.stanis360.leerenwerk.anlage;

import appeng.api.AECapabilities;
import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.item.StufenBlockItem;
import io.github.stanis360.leerenwerk.kraftwerk.ErdwaermeBE;
import io.github.stanis360.leerenwerk.kraftwerk.LeerenkraftwerkBE;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;

/** Meldet Leerenbohrer, Kraftwerke, Speicher und die Weltmaschine an. */
public final class Anlagen {
    public static final Map<String, Supplier<BlockEntityType<BlockEntity>>> BE = new LinkedHashMap<>();
    public static final Supplier<MenuType<AnlagenMenu>> MENUE = Register.MENUES.register("anlage", () -> IMenuTypeExtension.create(AnlagenMenu::new));

    private Anlagen() {}

    /** Wird aus dem statischen Teil von Register aufgerufen, dort sind die DeferredRegister schon da. */
    public static void laden() {
        anlage("leerenbohrer", LeerenbohrerBE::new);
        anlage("magnetkran", MagnetkranBE::new);
        anlage("nebelfaenger", NebelfaengerBE::new);
        anlage("schwungrad", SchwungradBE::new);
        anlage("spiegelturm", SpiegelturmBE::new);
        DeferredBlock<HeliostatBlock> spiegel = Register.BLOECKE.register("heliostat", () -> new HeliostatBlock(Register.gehaeuse()));
        Register.BLOCK.put("heliostat", spiegel);
        Register.ITEM.put("heliostat", Register.ITEMS.register("heliostat", () -> new BlockItem(spiegel.get(), new Item.Properties()) {
            @Override
            public void appendHoverText(ItemStack s, TooltipContext c, List<Component> text, TooltipFlag f) {
                text.add(Component.translatable(getDescriptionId() + ".info").withStyle(ChatFormatting.GRAY));
            }
        }));
        be("heliostat", HeliostatBE::new, spiegel);
        anlage("gasturbine", VerbrennerBE.Gasturbine::new);
        anlage("plasmakraftwerk", VerbrennerBE.Plasma::new);
        anlage("akku", AkkuBE::new);
        anlage("tank", TankBE::new);
        anlage("weltmaschine", WeltmaschineBE::new);
        anlage("versandrampe", io.github.stanis360.leerenwerk.versand.VersandrampeBE::new);
        anlage("sternenherz", io.github.stanis360.leerenwerk.versand.SternenherzBE::new);
        anlage("erdwaerme", ErdwaermeBE::new);
        anlage("leerenkraftwerk", LeerenkraftwerkBE::new);
    }

    private static void anlage(String id, BiFunction<BlockPos, BlockState, AnlagenBE> neu) {
        DeferredBlock<AnlagenBlock> block = Register.BLOECKE.register(id, () -> new AnlagenBlock(neu, Register.gehaeuse()));
        Register.BLOCK.put(id, block);
        Register.ITEM.put(id, Register.ITEMS.register(id, () -> new StufenBlockItem(block.get(), new Item.Properties())));
        be(id, neu, block);
    }

    private static void be(String id, BiFunction<BlockPos, BlockState, ? extends BlockEntity> neu, DeferredBlock<?> block) {
        BE.put(id, Register.BES.register(id, () -> BlockEntityType.Builder.<BlockEntity>of(neu::apply, block.get()).build(null)));
    }

    public static void faehigkeiten(RegisterCapabilitiesEvent e) {
        BE.forEach((id, be) -> {
            if (id.equals("heliostat")) {
                return;
            }
            e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, be.get(), (b, d) -> ((AnlagenBE) b).itemAussen(d));
            e.registerBlockEntity(Capabilities.FluidHandler.BLOCK, be.get(), (b, d) -> ((AnlagenBE) b).fluidAussen(d));
            e.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, be.get(), (b, d) -> ((AnlagenBE) b).stromAussen(d));
            e.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, be.get(), (b, v) -> (AnlagenBE) b);
        });
    }
}
