package io.github.stanis360.beutegolem.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import io.github.stanis360.beutegolem.ModContent;
import io.github.stanis360.beutegolem.block.GateBlockEntity;
import io.github.stanis360.beutegolem.data.Area;
import io.github.stanis360.beutegolem.entity.GolemEntity;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/** Was der Golem gerade erlebt, als kleine Szene: für das Bild im Menü und für den Blick durch das Tor. */
final class Scene {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<GateBlockEntity, Scene> SCENES = new WeakHashMap<>();
    /** Mobs aus fremden Mods, die sich so nicht zeichnen lassen. */
    private static final Set<ResourceLocation> BROKEN = new HashSet<>();
    /** Tentakel und Flossen hängen unter den Füßen, so viel höher muss der Mob. */
    private static final Map<EntityType<?>, Float> LIFT = Map.of(EntityType.GHAST, 1.3f, EntityType.PHANTOM, 1.2f, EntityType.GUARDIAN, 0.6f,
            EntityType.ELDER_GUARDIAN, 0.4f, EntityType.VEX, 0.8f, EntityType.BLAZE, 0.3f, EntityType.BREEZE, 0.1f, EntityType.SQUID, 0.8f, EntityType.GLOW_SQUID, 0.8f);
    private static final int SWING_TICKS = 6;
    private static final int HURT_TICKS = 8;
    private static final int DEATH_TICKS = 16;
    private static final float WALK_SPEED = 0.55f;

    private final GateBlockEntity gate;
    private final GolemEntity golem;
    @Nullable
    private LivingEntity mob;
    @Nullable
    private ResourceLocation mobId;
    private long mobGone = Long.MIN_VALUE / 2;
    private long lastTick;
    private float distance;
    private float lastDistance;

    private Scene(GateBlockEntity gate) {
        this.gate = gate;
        golem = new GolemEntity(ModContent.GOLEM.get(), gate.getLevel());
    }

    static Scene of(GateBlockEntity gate) {
        Scene scene = SCENES.get(gate);
        if (scene == null || scene.golem.level() != gate.getLevel()) {
            scene = new Scene(gate);
            SCENES.put(gate, scene);
        }
        scene.update();
        return scene;
    }

    private boolean walking() {
        return gate.phase() == GateBlockEntity.Phase.AWAY && !gate.fighting();
    }

    private void update() {
        long now = gate.getLevel().getGameTime();
        golem.dress(gate.items(), gate.body(), null);
        if (gate.fighting() && gate.mob() != null && (!gate.mob().equals(mobId) || mobGone > 0)) {
            mobId = gate.mob();
            mob = create(mobId);
            mobGone = Long.MIN_VALUE / 2;
        } else if (!gate.fighting() && mob != null && mobGone < 0) {
            mobGone = now;
        }
        long steps = Math.min(20, now - lastTick);
        lastTick = now;
        for (int i = 0; i < steps; i++) {
            lastDistance = distance;
            golem.walkAnimation.update(walking() ? WALK_SPEED : 0, 0.4f);
            distance += walking() ? 1 : 0;
            golem.tickCount++;
            if (mob != null) {
                mob.walkAnimation.update(0, 0.4f);
                mob.tickCount++;
            }
        }
    }

    /** Wie weit der Golem auf dieser Reise gegangen ist, damit der Hintergrund mitläuft. */
    float distance(float partialTick) {
        return Mth.lerp(partialTick, lastDistance, distance);
    }

    @Nullable
    private LivingEntity create(ResourceLocation id) {
        if (BROKEN.contains(id)) {
            return null;
        }
        try {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(id);
            if (type.create(gate.getLevel()) instanceof LivingEntity living) {
                if (living instanceof Slime slime) {
                    slime.setSize(2, true);
                }
                weapon(id, living);
                return living;
            }
        } catch (RuntimeException e) {
            LOGGER.warn("Mob {} lässt sich nicht anzeigen", id, e);
        }
        BROKEN.add(id);
        return null;
    }

    private void weapon(ResourceLocation id, LivingEntity living) {
        Area.Active area = gate.area(gate.tripArea());
        if (area == null) {
            return;
        }
        for (Area.Encounter encounter : area.area().mobs()) {
            if (encounter.mob().equals(id)) {
                encounter.hand().ifPresent(item -> living.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(item))));
            }
        }
        if (area.area().leader().mob().equals(id) && living.getMainHandItem().isEmpty()) {
            area.area().leader().hand().ifPresent(item -> living.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(item))));
        }
    }

    /**
     * Zeichnet beide mit den Füßen auf Höhe 0. X zeigt nach rechts, Y nach oben und Z zum Betrachter. Der Golem ist
     * rund 2,4 hoch.
     */
    void draw(PoseStack pose, MultiBufferSource buffers, float partialTick, int light) {
        float now = gate.getLevel().getGameTime() + partialTick;
        float swing = swing(now - gate.golemHitTime());
        float struck = swing(now - gate.mobHitTime());
        boolean alone = mob == null || mobGone > 0 && now - mobGone > DEATH_TICKS;
        golem.attackAnim = swing;
        golem.oAttackAnim = swing;
        golem.hurtTime = now - gate.mobHitTime() < HURT_TICKS ? 5 : 0;
        entity(golem, pose, buffers, partialTick, light, (alone ? 0 : -1.15f) + Mth.sin(swing * Mth.PI) * 0.45f, 0, 1, -58);
        if (alone) {
            return;
        }
        mob.attackAnim = struck;
        mob.oAttackAnim = struck;
        mob.hurtTime = now - gate.golemHitTime() < HURT_TICKS ? 5 : 0;
        mob.deathTime = mobGone > 0 ? (int) (now - mobGone) + 1 : 0;
        float height = mob.getBbHeight();
        float size = Math.min(1.1f, 2.5f / Math.max(height, mob.getBbWidth() * 1.25f));
        float lift = LIFT.getOrDefault(mob.getType(), 0f) * size;
        entity(mob, pose, buffers, partialTick, light, 1.15f - Mth.sin(struck * Mth.PI) * 0.45f, lift, size, 58);
    }

    private static float swing(float since) {
        return since >= 0 && since < SWING_TICKS ? since / SWING_TICKS : 0;
    }

    private void entity(LivingEntity entity, PoseStack pose, MultiBufferSource buffers, float partialTick, int light, float x, float y, float size, float yaw) {
        entity.yBodyRot = yaw;
        entity.yBodyRotO = yaw;
        entity.yHeadRot = yaw;
        entity.yHeadRotO = yaw;
        entity.setYRot(yaw);
        entity.yRotO = yaw;
        // Eigener Stapel: bricht ein fremder Renderer ab, bleibt der echte Stapel heil.
        PoseStack own = new PoseStack();
        own.last().pose().set(pose.last().pose());
        own.last().normal().set(pose.last().normal());
        own.translate(x, y, 0);
        own.scale(size, size, size);
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        dispatcher.setRenderShadow(false);
        try {
            dispatcher.render(entity, 0, 0, 0, yaw, partialTick, own, buffers, light);
        } catch (RuntimeException e) {
            LOGGER.warn("{} lässt sich nicht zeichnen", entity.getType(), e);
            if (entity == mob) {
                BROKEN.add(mobId);
                mob = null;
            }
        } finally {
            dispatcher.setRenderShadow(true);
        }
    }
}
