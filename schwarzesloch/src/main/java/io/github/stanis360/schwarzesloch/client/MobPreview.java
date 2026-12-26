package io.github.stanis360.schwarzesloch.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/** Kleine Mobs zum Zeichnen. Sie stehen nie in der Welt, es gibt pro Art genau einen. */
final class MobPreview {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<ResourceLocation, Entity> MOBS = new HashMap<>();
    /** Mobs aus fremden Mods, die sich so nicht zeichnen lassen. */
    private static final Set<ResourceLocation> BROKEN = new HashSet<>();
    /** Bei diesen Mobs passt die Trefferbox nicht zum sichtbaren Körper. */
    private static final Map<EntityType<?>, Float> SCALE = Map.of(EntityType.GHAST, 0.62f, EntityType.CHICKEN, 0.72f, EntityType.ENDER_DRAGON, 2f, EntityType.SQUID, 0.6f,
            EntityType.GLOW_SQUID, 0.6f, EntityType.GUARDIAN, 0.8f, EntityType.ELDER_GUARDIAN, 0.8f, EntityType.PHANTOM, 0.6f);
    /** Tentakel hängen unter den Füßen, so viel höher muss der Mob. */
    private static final Map<EntityType<?>, Float> LIFT = Map.of(EntityType.GHAST, 0.34f, EntityType.SQUID, 0.55f, EntityType.GLOW_SQUID, 0.55f,
            EntityType.PHANTOM, 0.35f, EntityType.ENDER_DRAGON, 0.3f);
    private static Level level;

    private MobPreview() {}

    @Nullable
    private static Entity get(ResourceLocation id) {
        Level current = Minecraft.getInstance().level;
        if (current != level) {
            MOBS.clear();
            level = current;
        }
        if (current == null || BROKEN.contains(id)) {
            return null;
        }
        Entity mob = MOBS.get(id);
        if (mob == null) {
            try {
                mob = BuiltInRegistries.ENTITY_TYPE.getOptional(id).map(type -> type.create(current)).orElse(null);
            } catch (RuntimeException e) {
                LOGGER.warn("Mob {} lässt sich nicht anzeigen", id, e);
            }
            if (mob == null) {
                BROKEN.add(id);
                return null;
            }
            MOBS.put(id, mob);
        }
        return mob;
    }

    /** Zeichnet den Mob mit den Füßen im Ursprung, längste Seite einen Block lang. */
    static void draw(ResourceLocation id, PoseStack pose, MultiBufferSource buffers, float partialTick, int light) {
        Entity mob = get(id);
        if (mob == null) {
            return;
        }
        mob.tickCount = (int) (level.getGameTime() % 24000);
        // Eigener Stapel: bricht ein fremder Renderer ab, bleibt der echte Stapel heil.
        PoseStack own = new PoseStack();
        own.last().pose().set(pose.last().pose());
        own.last().normal().set(pose.last().normal());
        float scale = SCALE.getOrDefault(mob.getType(), 1f) / Math.max(mob.getBbHeight(), mob.getBbWidth() * 1.45f);
        own.translate(0, LIFT.getOrDefault(mob.getType(), 0f), 0);
        own.scale(scale, scale, scale);
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        dispatcher.setRenderShadow(false);
        try {
            dispatcher.render(mob, 0, 0, 0, 0, partialTick, own, buffers, light);
        } catch (RuntimeException e) {
            LOGGER.warn("Mob {} lässt sich nicht zeichnen", id, e);
            BROKEN.add(id);
        } finally {
            dispatcher.setRenderShadow(true);
        }
    }
}
