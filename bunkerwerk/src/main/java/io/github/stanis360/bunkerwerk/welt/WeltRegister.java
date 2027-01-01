package io.github.stanis360.bunkerwerk.welt;

import appeng.api.AECapabilities;
import io.github.stanis360.bunkerwerk.Bunkerwerk;
import io.github.stanis360.bunkerwerk.Register;
import io.github.stanis360.bunkerwerk.item.WerksBlockItem;
import java.util.function.Supplier;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;

/** Meldet Türen, Tor, Pulte und die Wände des Bunkers an. */
@EventBusSubscriber(modid = Bunkerwerk.ID, bus = EventBusSubscriber.Bus.MOD)
public final class WeltRegister {
    public static final DeferredBlock<PanzerbetonBlock> PANZERBETON = Register.block("panzerbeton", PanzerbetonBlock::new, fest(), WerksBlockItem::new);
    public static final DeferredBlock<TransparentBlock> PANZERGLAS = Register.block("panzerglas", TransparentBlock::new,
            fest().sound(SoundType.GLASS).noOcclusion().isRedstoneConductor((s, l, p) -> false).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false), WerksBlockItem::new);
    public static final DeferredBlock<HallentuerBlock> HALLENTUER = Register.block("hallentuer", HallentuerBlock::new, tuer(), WerksBlockItem::new);
    public static final DeferredBlock<TorBlock> TOR = Register.block("grosses_tor", TorBlock::new, tuer(), WerksBlockItem::new);
    public static final DeferredBlock<BauplanpultBlock> PULT = Register.block("bauplanpult", BauplanpultBlock::new, tuer().lightLevel(s -> 6), WerksBlockItem::new);
    public static final DeferredBlock<HallenlampeBlock> LAMPE = Register.block("hallenlampe", HallenlampeBlock::new,
            Register.geraet().lightLevel(s -> s.getValue(HallenlampeBlock.OFFEN) ? 11 : 7), WerksBlockItem::new);

    public static final Supplier<BlockEntityType<HallentuerBE>> HALLENTUER_BE = Register.be("hallentuer", HallentuerBE::new, HALLENTUER);
    public static final Supplier<BlockEntityType<TorBE>> TOR_BE = Register.be("grosses_tor", TorBE::new, TOR);

    private WeltRegister() {}

    /** Stößt nur das Laden der Klasse an. */
    public static void laden() {}

    /** Hält Hand, Werkzeug, Sprengung und Kolben stand. */
    private static BlockBehaviour.Properties fest() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(-1, 3_600_000).noLootTable().sound(SoundType.NETHERITE_BLOCK).pushReaction(PushReaction.BLOCK)
                .isValidSpawn((s, l, p, e) -> false);
    }

    private static BlockBehaviour.Properties tuer() {
        return fest().mapColor(MapColor.METAL).noOcclusion().isRedstoneConductor((s, l, p) -> false).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false);
    }

    @SubscribeEvent
    static void faehigkeiten(RegisterCapabilitiesEvent e) {
        for (AnnahmeBlock b : new AnnahmeBlock[] {HALLENTUER.get(), TOR.get()}) {
            e.registerBlock(AECapabilities.IN_WORLD_GRID_NODE_HOST, (l, p, s, x, c) -> b.be(l, p, s) instanceof AnnahmeBE be ? new AnschlussTeil(be, p.immutable()) : null, b);
            e.registerBlock(Capabilities.ItemHandler.BLOCK, (l, p, s, x, c) -> b.be(l, p, s) instanceof AnnahmeBE be ? be.annahme : null, b);
        }
    }
}
