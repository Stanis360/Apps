package io.github.stanis360.himmelsfluegel;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import io.github.stanis360.himmelsfluegel.logic.Look;
import io.github.stanis360.himmelsfluegel.logic.WingMath;
import io.github.stanis360.himmelsfluegel.wings.Flight;
import io.github.stanis360.himmelsfluegel.wings.WingItem;
import io.github.stanis360.himmelsfluegel.wings.Wings;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class Content {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Himmelsfluegel.ID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Himmelsfluegel.ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Himmelsfluegel.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Himmelsfluegel.ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Wings>> WINGS = COMPONENTS.registerComponentType("wings",
            b -> b.persistent(Wings.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(Wings.CODEC)).cacheEncoding());

    /** Die Flügel auf dem Rücken. Sie bleiben auch nach dem Tod dort. */
    public static final Supplier<AttachmentType<Wings>> WORN = ATTACHMENTS.register("worn",
            () -> AttachmentType.builder(() -> Wings.NONE).serialize(Wings.CODEC, Wings::worn).copyOnDeath().sync(ByteBufCodecs.fromCodec(Wings.CODEC)).build());
    public static final Supplier<AttachmentType<Flight>> FLIGHT = ATTACHMENTS.register("flight", () -> AttachmentType.builder(Flight::new).build());

    public static final DeferredItem<WingItem> ITEM = ITEMS.registerItem("wings", WingItem::new, new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.RARE));

    /** Was an einem Jetpack aus Iron Jetpacks hängt. Ohne Platzhalter dafür ginge der ganze Gegenstand beim Laden verloren. */
    private static final List<DeferredHolder<DataComponentType<?>, DataComponentType<Dynamic<?>>>> OLD = new ArrayList<>();

    static {
        for (String name : List.of("jetpack_id", "jetpack_engine", "jetpack_hover", "jetpack_throttle", "jetpack_hud", "jetpack_energy")) {
            OLD.add(COMPONENTS.registerComponentType("old_" + name, b -> b.persistent(Codec.PASSTHROUGH).networkSynchronized(ByteBufCodecs.fromCodec(Codec.PASSTHROUGH))));
        }
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.himmelsfluegel"))
                .icon(() -> Wings.FLUFF.withStage(3).toStack())
                .displayItems((params, out) -> {
                    for (Look look : Look.values()) {
                        for (int stage = 1; stage <= WingMath.STAGES; stage++) {
                            out.accept(Wings.FLUFF.withStage(stage).withLook(look.ordinal()).toStack());
                        }
                    }
                })
                .build());
    }

    private Content() {}

    /** Ersetzt Iron Jetpacks: Fehlt die Mod, werden Jetpacks aus alten Welten zu Flügeln. */
    private static void adopt() {
        if (ModList.get().isLoaded("ironjetpacks")) {
            return;
        }
        ITEMS.addAlias(old("jetpack"), Himmelsfluegel.id("wings"));
        for (var component : OLD) {
            COMPONENTS.addAlias(old(component.getId().getPath().substring("old_".length())), component.getId());
        }
    }

    private static ResourceLocation old(String path) {
        return ResourceLocation.fromNamespaceAndPath("ironjetpacks", path);
    }

    /** Wer schon ein Jetpack hatte, konnte fliegen und fängt deshalb auf Stufe 2 an. */
    public static void freeOldJetpack(ItemStack stack) {
        boolean old = false;
        for (var component : OLD) {
            old |= stack.remove(component.get()) != null;
        }
        if (old && !stack.has(WINGS.get())) {
            stack.set(WINGS.get(), Wings.FLUFF.withStage(2));
        }
    }

    public static void register(IEventBus bus) {
        adopt();
        COMPONENTS.register(bus);
        ITEMS.register(bus);
        ATTACHMENTS.register(bus);
        TABS.register(bus);
    }
}
