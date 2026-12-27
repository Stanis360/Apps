package io.github.stanis360.sternweber;

import io.github.stanis360.sternweber.ae.AeNet;
import io.github.stanis360.sternweber.block.GateBlockEntity;
import io.github.stanis360.sternweber.magic.Tasks;
import io.github.stanis360.sternweber.net.BeastPayload;
import io.github.stanis360.sternweber.net.BeastsPayload;
import io.github.stanis360.sternweber.net.CyclePayload;
import io.github.stanis360.sternweber.net.FxPayload;
import io.github.stanis360.sternweber.net.LoomPayload;
import io.github.stanis360.sternweber.net.WandPayload;
import io.github.stanis360.sternweber.test.AeGameTests;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@Mod(Sternweber.ID)
public final class Sternweber {
    public static final String ID = "sternweber";
    private static final int SOFT_LANDING = 200;

    public Sternweber(IEventBus modBus, ModContainer container) {
        ModContent.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, Config.SERVER);
        container.registerConfig(ModConfig.Type.CLIENT, Config.CLIENT);
        modBus.addListener((RegisterCapabilitiesEvent event) -> event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,
                ModContent.LOOM_ENTITY.get(), (loom, side) -> loom.automationItems()));
        modBus.addListener((RegisterCapabilitiesEvent event) -> event.registerBlockEntity(Capabilities.FluidHandler.BLOCK,
                ModContent.LOOM_ENTITY.get(), (loom, side) -> loom.lightTank()));
        if (ModList.get().isLoaded("ae2")) {
            AeNet.register(modBus);
            modBus.addListener((RegisterGameTestsEvent event) -> event.register(AeGameTests.class));
        }
        modBus.addListener(Sternweber::registerPayloads);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> Tasks.tick());
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            Tasks.clear();
            GateBlockEntity.clear();
        });
        NeoForge.EVENT_BUS.addListener(Sternweber::softLanding);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("4");
        registrar.playToClient(FxPayload.TYPE, FxPayload.CODEC, FxPayload::handle);
        registrar.playToServer(LoomPayload.TYPE, LoomPayload.CODEC, LoomPayload::handle);
        registrar.playToClient(BeastsPayload.TYPE, BeastsPayload.CODEC, BeastsPayload::handle);
        registrar.playToServer(BeastPayload.TYPE, BeastPayload.CODEC, BeastPayload::handle);
        registrar.playToServer(WandPayload.TYPE, WandPayload.CODEC, WandPayload::handle);
        registrar.playToServer(CyclePayload.TYPE, CyclePayload.CODEC, CyclePayload::handle);
    }

    /** Wer beim Ende des Sternenflugs in der Luft ist, sinkt sanft herunter statt ins Leere zu stürzen. */
    private static void softLanding(MobEffectEvent.Expired event) {
        if (event.getEffectInstance() != null && event.getEffectInstance().is(ModContent.STAR_FLIGHT) && !event.getEntity().level().isClientSide) {
            var entity = event.getEntity();
            Tasks.later(1, () -> entity.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, SOFT_LANDING)));
        }
    }
}
