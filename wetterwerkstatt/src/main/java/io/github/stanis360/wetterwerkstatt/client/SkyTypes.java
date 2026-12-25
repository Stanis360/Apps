package io.github.stanis360.wetterwerkstatt.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.stanis360.wetterwerkstatt.Wetterwerkstatt;
import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** Zeichenarten für den Himmel. Licht, Dunst und Niederschlag schreiben keine Tiefe, damit sie sich nicht ausstanzen. */
final class SkyTypes extends RenderType {
    /** Hellt auf, was dahinter liegt. */
    static final RenderType LIGHT = flat("wetterwerkstatt_light", LIGHTNING_TRANSPARENCY);
    /** Deckt durchscheinend ab und bleibt darum auch vor hellem Himmel farbig. */
    static final RenderType HAZE = flat("wetterwerkstatt_haze", TRANSLUCENT_TRANSPARENCY);
    static final RenderType CLOUD = RenderType.entityTranslucentCull(Wetterwerkstatt.id("textures/environment/white.png"));

    /** Fallendes: Regen, Schnee, Gold und Funken. */
    static final Function<ResourceLocation, RenderType> FALLING = Util.memoize(texture -> create("wetterwerkstatt_falling", DefaultVertexFormat.PARTICLE,
            VertexFormat.Mode.QUADS, 1536, false, false, CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getParticleShader))
                    .setTextureState(new RenderStateShard.TextureStateShard(texture, false, false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setLightmapState(LIGHTMAP).setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE).createCompositeState(false)));

    private SkyTypes(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    private static RenderType flat(String name, TransparencyStateShard transparency) {
        return create(name, DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, false,
                CompositeState.builder().setShaderState(RENDERTYPE_LIGHTNING_SHADER).setWriteMaskState(COLOR_WRITE)
                        .setTransparencyState(transparency).setCullState(NO_CULL).createCompositeState(false));
    }
}
