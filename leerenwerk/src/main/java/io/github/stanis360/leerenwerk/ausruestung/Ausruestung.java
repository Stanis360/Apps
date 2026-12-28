package io.github.stanis360.leerenwerk.ausruestung;

import appeng.api.features.GridLinkables;
import appeng.api.features.IGridLinkableHandler;
import com.mojang.serialization.Codec;
import io.github.stanis360.leerenwerk.Leerenwerk;
import io.github.stanis360.leerenwerk.Register;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

/** Meldet Anzug, Bohrer und Module an. Die Gegenstände selbst stehen in der Inhaltsliste. */
public final class Ausruestung {
    private static final DeferredRegister<DataComponentType<?>> DATEN = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, Leerenwerk.ID);
    private static final DeferredRegister<ArmorMaterial> STOFFE = DeferredRegister.create(Registries.ARMOR_MATERIAL, Leerenwerk.ID);

    public static final Supplier<DataComponentType<Integer>> STROM = DATEN.register("strom",
            () -> DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final Supplier<DataComponentType<Einbau>> EINBAU = DATEN.register("einbau",
            () -> DataComponentType.<Einbau>builder().persistent(Einbau.CODEC).networkSynchronized(Einbau.NETZ).build());
    public static final Supplier<DataComponentType<Integer>> FLAECHE = DATEN.register("flaeche",
            () -> DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final Supplier<DataComponentType<GlobalPos>> NETZ = DATEN.register("netz",
            () -> DataComponentType.<GlobalPos>builder().persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC).build());

    /** Schutzwerte und Zähigkeit rechnet AnzugItem selbst aus, hier steht nur, was das Spiel sonst noch wissen will. */
    private static final DeferredHolder<ArmorMaterial, ArmorMaterial> REINRAUM = STOFFE.register("reinraum", () -> new ArmorMaterial(
            Map.of(ArmorItem.Type.HELMET, 1, ArmorItem.Type.CHESTPLATE, 3, ArmorItem.Type.LEGGINGS, 2, ArmorItem.Type.BOOTS, 1), 12, SoundEvents.ARMOR_EQUIP_GENERIC, () -> Ingredient.EMPTY,
            List.of(new ArmorMaterial.Layer(Leerenwerk.id("reinraum"))), 0, 0));

    public static final List<String> GERAETE = List.of("reinraumhelm", "reinraumjacke", "reinraumhose", "reinraumstiefel", "akkubohrer");

    private Ausruestung() {}

    public static void anmelden(IEventBus bus) {
        DATEN.register(bus);
        STOFFE.register(bus);
        bus.addListener(Ausruestung::faehigkeiten);
        bus.addListener(Ausruestung::nachrichten);
        bus.addListener(Ausruestung::start);
        NeoForge.EVENT_BUS.addListener(Anzug::tick);
        NeoForge.EVENT_BUS.addListener(Anzug::schadenKommt);
        NeoForge.EVENT_BUS.addListener(Anzug::schaden);
        NeoForge.EVENT_BUS.addListener(Anzug::fall);
        NeoForge.EVENT_BUS.addListener(Anzug::sprung);
        NeoForge.EVENT_BUS.addListener(Anzug::tempo);
        NeoForge.EVENT_BUS.addListener(Sender::beute);
    }

    /** Der Gegenstand zu einer Id aus der Inhaltsliste, oder null, wenn er nicht hierher gehört. */
    @Nullable
    public static Item neu(String id) {
        return switch (id) {
            case "reinraumhelm" -> new AnzugItem(Modul.Teil.HELM, REINRAUM, ArmorItem.Type.HELMET);
            case "reinraumjacke" -> new AnzugItem(Modul.Teil.JACKE, REINRAUM, ArmorItem.Type.CHESTPLATE);
            case "reinraumhose" -> new AnzugItem(Modul.Teil.HOSE, REINRAUM, ArmorItem.Type.LEGGINGS);
            case "reinraumstiefel" -> new AnzugItem(Modul.Teil.STIEFEL, REINRAUM, ArmorItem.Type.BOOTS);
            case "akkubohrer" -> new BohrerItem(new Item.Properties());
            default -> {
                Modul m = Modul.von(id);
                yield m == null ? null : new ModulItem(m, new Item.Properties().stacksTo(16));
            }
        };
    }

    private static void faehigkeiten(RegisterCapabilitiesEvent e) {
        e.registerItem(Capabilities.EnergyStorage.ITEM, (s, nichts) -> new Geraet.Zelle(s), GERAETE.stream().map(Register::item).toArray(Item[]::new));
    }

    private static void start(FMLCommonSetupEvent e) {
        // Damit geht das Verknüpfen auch im Fach des Wireless Access Point, so wie bei den Terminals von AE2.
        e.enqueueWork(() -> GridLinkables.register(Register.item("akkubohrer"), new IGridLinkableHandler() {
            @Override
            public boolean canLink(ItemStack s) {
                return Geraet.einbau(s).zahl(Modul.ME_SENDER) > 0;
            }

            @Override
            public void link(ItemStack s, GlobalPos ort) {
                s.set(NETZ.get(), ort);
            }

            @Override
            public void unlink(ItemStack s) {
                s.remove(NETZ.get());
            }
        }));
    }

    // ------------------------------------------------------------ Nachrichten

    /** Ein Modul umschalten, platz -1 dreht die Fläche des Bohrers in der Hand um wert weiter. */
    public record Schalten(int platz, int wert) implements CustomPacketPayload {
        public static final Type<Schalten> TYPE = new Type<>(Leerenwerk.id("ausruestung_schalten"));
        static final StreamCodec<RegistryFriendlyByteBuf, Schalten> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Schalten::platz, ByteBufCodecs.VAR_INT, Schalten::wert, Schalten::new);

        @Override
        public Type<Schalten> type() {
            return TYPE;
        }

        void behandeln(IPayloadContext ctx) {
            if (ctx.player() instanceof ServerPlayer p) {
                schalten(p, platz, wert);
            }
        }
    }

    public static final int FLAECHE_WEITER = -1;
    private static final EquipmentSlot[] PLAETZE = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND};

    /** Die fünf Plätze des Menüs: Helm, Jacke, Hose, Stiefel, Bohrer. Leer, wenn dort nichts von uns ist. */
    public static ItemStack amPlatz(Player p, int platz) {
        if (platz < 0 || platz >= PLAETZE.length) {
            return ItemStack.EMPTY;
        }
        ItemStack s = p.getItemBySlot(PLAETZE[platz]);
        return platz == 4 ? s.getItem() instanceof BohrerItem ? s : ItemStack.EMPTY : AnzugItem.getragen(p, PLAETZE[platz]) ? s : ItemStack.EMPTY;
    }

    public static void schalten(ServerPlayer p, int platz, int wert) {
        ItemStack s = amPlatz(p, platz == FLAECHE_WEITER ? 4 : platz);
        if (s.isEmpty()) {
            return;
        }
        if (platz == FLAECHE_WEITER) {
            BohrerItem.flaecheWeiter(s, Integer.signum(wert), p);
        } else if (wert >= 0 && wert < Geraet.einbau(s).plaetze().size()) {
            s.set(EINBAU.get(), Geraet.einbau(s).umgeschaltet(wert));
            Anzug.umgeschaltet(p);
        }
    }

    private static void nachrichten(RegisterPayloadHandlersEvent e) {
        var r = e.registrar("1");
        r.playToServer(Schalten.TYPE, Schalten.CODEC, Schalten::behandeln);
        r.playToClient(Werkstattblick.Liste.TYPE, Werkstattblick.Liste.CODEC, (l, ctx) -> {
            Werkstattblick.gesehen = l.halte();
            Werkstattblick.gesehenUm = System.currentTimeMillis();
        });
    }
}
