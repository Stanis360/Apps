package io.github.stanis360.stahlhimmel.client;

import io.github.stanis360.stahlhimmel.Stahlhimmel;
import io.github.stanis360.stahlhimmel.cable.EndConfig.Mode;
import io.github.stanis360.stahlhimmel.cable.Lane;
import io.github.stanis360.stahlhimmel.cable.CableBlockEntity;
import io.github.stanis360.stahlhimmel.cable.CableBlockEntity.View;
import io.github.stanis360.stahlhimmel.cable.CableLook;
import io.github.stanis360.stahlhimmel.cable.CableLook.Box;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockFaceUV;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.ExtraFaceData;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.apache.commons.lang3.mutable.MutableObject;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/** Rohre stehen fertig im Chunk und kosten beim Zeichnen nichts extra. In der Wand zeigt das Modell den Wandblock. */
final class CableModel extends BakedModelWrapper<BakedModel> {
    private static final ModelProperty<ModelData> COVER_DATA = new ModelProperty<>();
    private static final FaceBakery BAKERY = new FaceBakery();

    private final TextureAtlasSprite body;
    private final TextureAtlasSprite flange;
    private final TextureAtlasSprite ring;
    private final TextureAtlasSprite[] stripes = new TextureAtlasSprite[Lane.ALL.length];
    private final TextureAtlasSprite[] lights = new TextureAtlasSprite[Mode.values().length];

    CableModel(BakedModel original, Function<Material, TextureAtlasSprite> textures) {
        super(original);
        body = sprite(textures, "cable_item");
        flange = sprite(textures, "cable_flange");
        ring = sprite(textures, "cable_ring");
        for (Lane lane : Lane.ALL) {
            stripes[lane.ordinal()] = sprite(textures, "cable_" + lane.id);
        }
        lights[Mode.PUT.ordinal()] = sprite(textures, "cable_put");
        lights[Mode.TAKE.ordinal()] = sprite(textures, "cable_take");
        lights[Mode.OFF.ordinal()] = flange;
    }

    private static TextureAtlasSprite sprite(Function<Material, TextureAtlasSprite> textures, String name) {
        return textures.apply(new Material(TextureAtlas.LOCATION_BLOCKS, Stahlhimmel.id("block/" + name)));
    }

    private static BakedModel model(BlockState cover) {
        return Minecraft.getInstance().getBlockRenderer().getBlockModel(cover);
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
        View view = data.get(CableBlockEntity.VIEW);
        if (view == null || view.cover() == null) {
            return data;
        }
        return data.derive().with(COVER_DATA, model(view.cover()).getModelData(level, pos, view.cover(), ModelData.EMPTY)).build();
    }

    private static ModelData coverData(ModelData data) {
        ModelData inner = data.get(COVER_DATA);
        return inner == null ? ModelData.EMPTY : inner;
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        View view = data.get(CableBlockEntity.VIEW);
        return view == null || view.cover() == null ? ChunkRenderTypeSet.of(RenderType.solid()) : model(view.cover()).getRenderTypes(view.cover(), random, coverData(data));
    }

    @Override
    public TextureAtlasSprite getParticleIcon(ModelData data) {
        View view = data.get(CableBlockEntity.VIEW);
        return view == null || view.cover() == null ? body : model(view.cover()).getParticleIcon(coverData(data));
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random, ModelData data, @Nullable RenderType type) {
        View view = data.get(CableBlockEntity.VIEW);
        if (view == null) {
            return List.of();
        }
        if (view.cover() != null) {
            return model(view.cover()).getQuads(view.cover(), side, random, coverData(data), type);
        }
        if (side != null) {
            return List.of();
        }
        List<BakedQuad> quads = new ArrayList<>();
        for (Box box : view.look().boxes()) {
            for (Direction d : Direction.values()) {
                if (!CableLook.has(box.skip(), d)) {
                    quads.add(quad(box, d));
                }
            }
        }
        return quads;
    }

    private BakedQuad quad(Box b, Direction d) {
        TextureAtlasSprite sprite = switch (b.part()) {
            case BODY -> stripes[b.lane()];
            case FLANGE -> flange;
            case RING -> ring;
            case LIGHT -> lights[b.mode()];
        };
        boolean glows = b.part() == CableLook.Part.LIGHT && b.mode() != Mode.OFF.ordinal();
        float u0;
        float u1;
        float v0;
        float v1;
        switch (d.getAxis()) {
            case X -> {
                u0 = b.z0();
                u1 = b.z1();
                v0 = 16 - b.y1();
                v1 = 16 - b.y0();
            }
            case Y -> {
                u0 = b.x0();
                u1 = b.x1();
                v0 = b.z0();
                v1 = b.z1();
            }
            default -> {
                u0 = b.x0();
                u1 = b.x1();
                v0 = 16 - b.y1();
                v1 = 16 - b.y0();
            }
        }
        float[] uv = {clamp(u0), clamp(v0), clamp(u1), clamp(v1)};
        BlockElementFace face = new BlockElementFace(null, -1, "", new BlockFaceUV(uv, 0), new ExtraFaceData(-1, glows ? 11 : 0, 0, false), new MutableObject<>());
        return BAKERY.bakeQuad(new Vector3f(b.x0(), b.y0(), b.z0()), new Vector3f(b.x1(), b.y1(), b.z1()), face, sprite, d, BlockModelRotation.X0_Y0, null, true);
    }

    private static float clamp(float v) {
        return Math.clamp(v, 0, 16);
    }
}
