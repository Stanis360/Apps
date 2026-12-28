package io.github.stanis360.leerenwerk.leitwarte;

import appeng.api.AECapabilities;
import io.github.stanis360.leerenwerk.Leerenwerk;
import io.github.stanis360.leerenwerk.Register;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.registries.DeferredBlock;

/** Meldet Leitwarte und Leittablett an. */
@EventBusSubscriber(modid = Leerenwerk.ID, bus = EventBusSubscriber.Bus.MOD)
public final class Leitwarten {
    public static final DeferredBlock<LeitwarteBlock> BLOCK = Register.BLOECKE.register("leitwarte", () -> new LeitwarteBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(2, 8).sound(SoundType.METAL).noOcclusion().lightLevel(s -> 5).isRedstoneConductor((s, l, p) -> false)));
    public static final Supplier<BlockEntityType<LeitwarteBE>> BE = Register.BES.register("leitwarte", () -> BlockEntityType.Builder.of(LeitwarteBE::new, BLOCK.get()).build(null));
    public static final Supplier<MenuType<LeitwarteMenu>> MENUE = Register.MENUES.register("leitwarte", () -> IMenuTypeExtension.create(LeitwarteMenu::new));
    /** Zu welcher Leitwarte ein Leittablett gehört. */
    public static final Supplier<DataComponentType<GlobalPos>> ZIEL = Register.DATEN.register("leitwarte",
            () -> DataComponentType.<GlobalPos>builder().persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC).build());

    /** Was auf einem Bildschirm in der Welt zu sehen ist, für alle, die davorstehen. */
    public record Bild(BlockPos ort, CompoundTag daten) implements CustomPacketPayload {
        public static final Type<Bild> TYPE = new Type<>(Leerenwerk.id("leitwarte"));
        static final StreamCodec<RegistryFriendlyByteBuf, Bild> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Bild::ort, ByteBufCodecs.TRUSTED_COMPOUND_TAG, Bild::daten, Bild::new);

        @Override
        public Type<Bild> type() {
            return TYPE;
        }

        void behandeln(IPayloadContext ctx) {
            if (ctx.player().level().getBlockEntity(ort) instanceof LeitwarteBE be) {
                be.anzeige = Stand.lesen(daten);
            }
        }
    }

    private Leitwarten() {}

    /** Wird aus dem statischen Teil von Register aufgerufen. */
    public static void laden() {
        Register.BLOCK.put("leitwarte", BLOCK);
        Register.ITEM.put("leitwarte", Register.ITEMS.register("leitwarte", () -> new LeitwarteItem(BLOCK.get(), new Item.Properties())));
    }

    @SubscribeEvent
    static void nachrichten(RegisterPayloadHandlersEvent e) {
        e.registrar("1").playToClient(Bild.TYPE, Bild.CODEC, Bild::behandeln);
    }

    @SubscribeEvent
    static void anschluesse(RegisterCapabilitiesEvent e) {
        e.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, BE.get(), (b, v) -> b);
    }
}
