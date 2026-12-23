package io.github.stanis360.albtraumfaenger.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;

/** Eigene Zeichenarten: Leuchten und Dunst schreiben keine Tiefe, damit sie sich nicht gegenseitig ausstanzen. */
final class GlowTypes extends RenderType {
    /** Hellt auf, was dahinter liegt. */
    static final RenderType LIGHT = flat("albtraumfaenger_light", LIGHTNING_TRANSPARENCY, LEQUAL_DEPTH_TEST);
    /** Deckt durchscheinend ab, bleibt darum auch vor hellem Himmel farbig. */
    static final RenderType HAZE = flat("albtraumfaenger_haze", TRANSLUCENT_TRANSPARENCY, LEQUAL_DEPTH_TEST);
    static final RenderType BLOCKS = RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS);

    private GlowTypes(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    private static RenderType flat(String name, TransparencyStateShard transparency, DepthTestStateShard depth) {
        return create(name, DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, false,
                CompositeState.builder().setShaderState(RENDERTYPE_LIGHTNING_SHADER).setWriteMaskState(COLOR_WRITE)
                        .setDepthTestState(depth).setTransparencyState(transparency).setCullState(NO_CULL).createCompositeState(false));
    }
}
