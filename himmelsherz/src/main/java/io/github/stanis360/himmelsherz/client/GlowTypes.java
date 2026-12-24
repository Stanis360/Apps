package io.github.stanis360.himmelsherz.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;

/** Eigene Zeichenarten. Licht und Dunst schreiben keine Tiefe, damit sie sich nicht gegenseitig ausstanzen. */
final class GlowTypes extends RenderType {
    /** Hellt auf, was dahinter liegt. Für Licht. */
    static final RenderType LIGHT = flat("himmelsherz_light", LIGHTNING_TRANSPARENCY, COLOR_WRITE);
    /** Deckt durchscheinend ab, bleibt darum auch vor hellem Himmel farbig. Für Dunst und die Glasschale. */
    static final RenderType HAZE = flat("himmelsherz_haze", TRANSLUCENT_TRANSPARENCY, COLOR_WRITE);
    /** Der feste Kern des Sterns, verdeckt alles dahinter. */
    static final RenderType CORE = flat("himmelsherz_core", NO_TRANSPARENCY, COLOR_DEPTH_WRITE);

    private GlowTypes(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    private static RenderType flat(String name, TransparencyStateShard transparency, WriteMaskStateShard mask) {
        return create(name, DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, false,
                CompositeState.builder().setShaderState(RENDERTYPE_LIGHTNING_SHADER).setWriteMaskState(mask)
                        .setTransparencyState(transparency).setCullState(NO_CULL).createCompositeState(false));
    }
}
