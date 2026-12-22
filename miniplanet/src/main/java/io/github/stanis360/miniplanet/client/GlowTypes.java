package io.github.stanis360.miniplanet.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;

/** Eigene Zeichenarten: beide schreiben keine Tiefe, damit sich Leuchten und Dunst nicht gegenseitig ausstanzen. */
final class GlowTypes extends RenderType {
    /** Hellt auf, was dahinter liegt. Für Licht. */
    static final RenderType LIGHT = flat("miniplanet_light", LIGHTNING_TRANSPARENCY);
    /** Deckt durchscheinend ab, bleibt darum auch vor hellem Himmel farbig. Für Dunst, Wolken und Staub. */
    static final RenderType HAZE = flat("miniplanet_haze", TRANSLUCENT_TRANSPARENCY);
    /**
     * Blocktexturen für gezeichnete Himmelskörper. Bewusst nicht die Variante aus {@code Sheets}: Die wird erst nach
     * allem anderen gezeichnet und würde das Leuchten übermalen.
     */
    static final RenderType BLOCKS = RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS);

    private GlowTypes(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    private static RenderType flat(String name, TransparencyStateShard transparency) {
        return create(name, DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, false,
                CompositeState.builder().setShaderState(RENDERTYPE_LIGHTNING_SHADER).setWriteMaskState(COLOR_WRITE)
                        .setTransparencyState(transparency).setCullState(NO_CULL).createCompositeState(false));
    }
}
