package io.github.stanis360.spiegelinsel.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.stanis360.spiegelinsel.Spiegelinsel;
import java.io.IOException;
import java.io.UncheckedIOException;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.jetbrains.annotations.Nullable;

/** Eigene Zeichenarten: die Insel in Gegenfarben, die Spiegelfläche und zwei Arten Licht. */
final class MirrorShader extends RenderType {
    @Nullable
    private static ShaderInstance shader;
    @Nullable
    private static ShaderInstance surface;

    /** Blöcke in ihren Gegenfarben. */
    static final RenderType ISLAND = create("spiegelinsel_island", DefaultVertexFormat.BLOCK, VertexFormat.Mode.QUADS, 1024, false, false,
            CompositeState.builder().setShaderState(new ShaderStateShard(() -> shader)).setTextureState(BLOCK_SHEET_MIPPED).setLightmapState(LIGHTMAP)
                    .createCompositeState(false));
    /** Die Spiegelfläche. UV ist der Abstand zum Kern in Blöcken, Rot der doppelte Radius, Alpha die Öffnung. */
    static final RenderType SURFACE = create("spiegelinsel_surface", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 1024, false, false,
            CompositeState.builder().setShaderState(new ShaderStateShard(() -> surface)).setWriteMaskState(COLOR_WRITE)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).createCompositeState(false));
    /** Durchscheinend, auch vor hellem Himmel gut zu sehen. */
    static final RenderType VEIL = create("spiegelinsel_veil", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 65536, false, true,
            CompositeState.builder().setShaderState(RENDERTYPE_LIGHTNING_SHADER).setWriteMaskState(COLOR_WRITE)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).createCompositeState(false));
    /** Hellt nur auf. */
    static final RenderType GLOW = create("spiegelinsel_glow", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 65536, false, true,
            CompositeState.builder().setShaderState(RENDERTYPE_LIGHTNING_SHADER).setWriteMaskState(COLOR_WRITE)
                    .setTransparencyState(LIGHTNING_TRANSPARENCY).setCullState(NO_CULL).createCompositeState(false));

    private MirrorShader() {
        super("", DefaultVertexFormat.BLOCK, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { });
    }

    static void register(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), Spiegelinsel.id("mirror"), DefaultVertexFormat.BLOCK), loaded -> shader = loaded);
            event.registerShader(new ShaderInstance(event.getResourceProvider(), Spiegelinsel.id("surface"), DefaultVertexFormat.POSITION_TEX_COLOR), loaded -> surface = loaded);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Nullable
    static ShaderInstance island() {
        return shader;
    }
}
