package io.github.stanis360.albtraumfaenger.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.stanis360.albtraumfaenger.entity.NightmareEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

final class NightmareRenderer extends EntityRenderer<NightmareEntity> {
    /** Wesen aus Träumen sind nie ganz dunkel. */
    private static final int DREAM_LIGHT = 12;
    /** Shader färben helles Blocklicht wie Fackelschein, darum dort weniger davon. */
    static final int SHADER_LIGHT = 8;

    NightmareRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    static int dreamLight(int light) {
        return LightTexture.pack(Math.max(ShaderPacks.active() ? SHADER_LIGHT : DREAM_LIGHT, LightTexture.block(light)), LightTexture.sky(light));
    }

    @Override
    public void render(NightmareEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        Pen pen = new Pen(pose, buffers, dreamLight(light));
        float time = entity.tickCount + partialTick;
        float hit = Math.max(0, 1 - (entity.hitTime + partialTick) / 12);
        NightmareEntity.State state = entity.state();
        float shrink = state == NightmareEntity.State.LEAVING ? 0.6f : 1;
        pen.flash = hit * 0.8f;
        pen.push();
        pen.move(0, entity.getBbHeight() / 2, 0);
        pen.turnY(-Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot()));
        if (hit > 0) {
            pen.move(Mth.sin(time * 4) * hit * 0.15f, 0, -hit * 0.4f);
            pen.turnZ(Mth.sin(time * 3) * hit * 14);
        }
        if (state == NightmareEntity.State.BEATEN) {
            pen.move(0, -0.06f * entity.size(), 0);
            pen.turnX(8);
        }
        Creature.Mood mood = state == NightmareEntity.State.BEATEN || state == NightmareEntity.State.LEAVING ? Creature.Mood.WORN : Creature.Mood.ANGRY;
        Creature.draw(pen, entity.fears(), mood, time, entity.size() * shrink);
        pen.pop();
    }

    @Override
    public ResourceLocation getTextureLocation(NightmareEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
