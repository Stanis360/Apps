package io.github.stanis360.vulkanzucht.client;

import com.mojang.logging.LogUtils;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

/** Blocktexturen für den gezeichneten Berg. */
final class Sprites {
    private static final String LAVA_STILL = "lava_still";
    private static final String LAVA_FLOW = "lava_flow";
    private static final String MAGMA = "magma";
    @Nullable
    private static final MethodHandle MARK_ACTIVE = findMarkActive();

    private Sprites() {}

    static TextureAtlasSprite get(String block) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ResourceLocation.withDefaultNamespace("block/" + block));
    }

    static TextureAtlasSprite lavaStill() {
        return get(LAVA_STILL);
    }

    static TextureAtlasSprite lavaFlow() {
        return get(LAVA_FLOW);
    }

    /** Sodium bewegt nur Texturen, die es selbst zeichnet. Ohne diesen Hinweis stünde unsere Lava still. */
    static void keepLavaMoving() {
        if (MARK_ACTIVE == null) {
            return;
        }
        try {
            MARK_ACTIVE.invoke(lavaStill());
            MARK_ACTIVE.invoke(lavaFlow());
            MARK_ACTIVE.invoke(get(MAGMA));
        } catch (Throwable e) {
            // Dann steht die Lava eben still, das stört das Spiel nicht.
        }
    }

    @Nullable
    private static MethodHandle findMarkActive() {
        if (!ModList.get().isLoaded("sodium")) {
            return null;
        }
        try {
            Class<?> api = Class.forName("net.caffeinemc.mods.sodium.api.texture.SpriteUtil");
            Object instance = api.getField("INSTANCE").get(null);
            return MethodHandles.publicLookup().findVirtual(api, "markSpriteActive", MethodType.methodType(void.class, TextureAtlasSprite.class)).bindTo(instance);
        } catch (ReflectiveOperationException | LinkageError e) {
            LogUtils.getLogger().warn("Vulkanzucht: Sodium antwortet nicht, die Lava am Berg kann stillstehen", e);
            return null;
        }
    }
}
