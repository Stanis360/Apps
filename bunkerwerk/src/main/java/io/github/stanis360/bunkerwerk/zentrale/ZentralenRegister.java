package io.github.stanis360.bunkerwerk.zentrale;

import appeng.api.AECapabilities;
import io.github.stanis360.bunkerwerk.Bunkerwerk;
import io.github.stanis360.bunkerwerk.Register;
import io.github.stanis360.bunkerwerk.item.WerksBlockItem;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Meldet Kommandopult und Großbildschirm an. */
@EventBusSubscriber(modid = Bunkerwerk.ID, bus = EventBusSubscriber.Bus.MOD)
public final class ZentralenRegister {
    public static final DeferredBlock<KommandopultBlock> KOMMANDOPULT = Register.block("kommandopult", KommandopultBlock::new,
            Register.geraet().lightLevel(s -> s.getValue(ZentralenBlock.AN) ? 7 : 0), WerksBlockItem::new);
    public static final DeferredBlock<GrossbildschirmBlock> GROSSBILDSCHIRM = Register.block("grossbildschirm", GrossbildschirmBlock::new,
            Register.geraet().lightLevel(s -> s.getValue(ZentralenBlock.AN) ? 9 : 0), WerksBlockItem::new);
    public static final Supplier<BlockEntityType<KommandopultBE>> KOMMANDOPULT_BE = Register.be("kommandopult", KommandopultBE::new, KOMMANDOPULT);
    public static final Supplier<BlockEntityType<GrossbildschirmBE>> GROSSBILDSCHIRM_BE = Register.be("grossbildschirm", GrossbildschirmBE::new, GROSSBILDSCHIRM);
    public static final MenuType<PultMenu> PULT_MENU = IMenuTypeExtension.create(PultMenu::new);

    private ZentralenRegister() {}

    /** Stößt nur das Laden der Klasse an. */
    public static void laden() {}

    @SubscribeEvent
    static void menues(RegisterEvent e) {
        e.register(Registries.MENU, Bunkerwerk.id("kommandopult"), () -> PULT_MENU);
    }

    @SubscribeEvent
    static void faehigkeiten(RegisterCapabilitiesEvent e) {
        e.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, KOMMANDOPULT_BE.get(), (b, s) -> b);
        e.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, GROSSBILDSCHIRM_BE.get(), (b, s) -> b);
    }

    @SubscribeEvent
    static void pakete(RegisterPayloadHandlersEvent e) {
        PultNetz.anmelden(e.registrar("1"));
    }
}
