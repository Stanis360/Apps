package io.github.stanis360.wolkenweide.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.wolkenweide.Wolkenweide;
import io.github.stanis360.wolkenweide.animal.Species;
import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.SheepFurModel;
import net.minecraft.client.model.SheepModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.BeeRenderer;
import net.minecraft.client.renderer.entity.ChickenRenderer;
import net.minecraft.client.renderer.entity.CowRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.PigRenderer;
import net.minecraft.client.renderer.entity.RabbitRenderer;
import net.minecraft.client.renderer.entity.SheepRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.jetbrains.annotations.Nullable;

/** Zeichnet die Tiere. Besondere Arten nehmen das Fell des geladenen Ressourcenpakets und färben es um. */
final class AnimalRenders {
    private static final Map<Species, EntityRenderer<?>> OWN = new EnumMap<>(Species.class);
    private static final Map<Species, LivingEntity> MODELS = new EnumMap<>(Species.class);
    @Nullable
    private static Level modelLevel;

    private AnimalRenders() {}

    static boolean glows(Species species) {
        return switch (species) {
            case GLOW_COW, LAVA_COW, CRYSTAL_SHEEP, MOON_RABBIT, GOLDEN_RAM -> true;
            default -> false;
        };
    }

    static void load(EntityRenderersEvent.AddLayers event) {
        EntityRendererProvider.Context context = event.getContext();
        OWN.clear();
        ResourceLocation glowCow = dye("cow/cow", Species.GLOW_COW, 0, 0x5A2C00, 0xD98516, 0xFFD34A, 0xFFF6C2);
        ResourceLocation lavaCow = dye("cow/cow", Species.LAVA_COW, 0, 0x1C0B0B, 0x4A140A, 0xE2480F, 0xFFC23A);
        OWN.put(Species.GLOW_COW, cow(context, glowCow));
        OWN.put(Species.LAVA_COW, cow(context, lavaCow));
        OWN.put(Species.GOLD_HEN, chicken(context, dye("chicken", Species.GOLD_HEN, 0, 0x8A4E00, 0xE8A21A, 0xFFD54A, 0xFFF3B0)));
        OWN.put(Species.PEARL_HEN, chicken(context, dye("chicken", Species.PEARL_HEN, 0xDFFFF6, 0x06302F, 0x14695F, 0x1F8C7C, 0x2FB59A)));
        OWN.put(Species.SILK_RABBIT, rabbit(context, dye("rabbit/white", Species.SILK_RABBIT, 0, 0x7A4660, 0xE9B6CC, 0xFFE3EE, 0xFFF8FB)));
        OWN.put(Species.SNOW_RABBIT, rabbit(context, dye("rabbit/white", Species.SNOW_RABBIT, 0, 0x2C5C94, 0x9CCBF0, 0xDDF1FF, 0xFFFFFF)));
        OWN.put(Species.MOON_RABBIT, rabbit(context, dye("rabbit/white", Species.MOON_RABBIT, 0, 0x10143A, 0x3B459C, 0x7886E0, 0xD9DFFF)));
        ResourceLocation earth = dye("pig/pig", Species.EARTH_PIG, 0x7FB05A, 0x2B1A0E, 0x6B4326, 0x94653C, 0xC79A68);
        OWN.put(Species.EARTH_PIG, new PigRenderer(context) {
            @Override
            public ResourceLocation getTextureLocation(Pig pig) {
                return earth;
            }
        });
        ResourceLocation blossom = dye("bee/bee", Species.BLOSSOM_BEE, 0, 0x4A1F3C, 0xD65A9A, 0xFF9CCB, 0xFFE6F3);
        OWN.put(Species.BLOSSOM_BEE, new BeeRenderer(context) {
            @Override
            public ResourceLocation getTextureLocation(Bee bee) {
                return blossom;
            }
        });
        sheep(context, Species.CLOUD_SHEEP, new int[] {0x4F6E9E, 0x9CBCE6, 0xD6E6FB, 0xFFFFFF}, new int[] {0x9FC0EC, 0xCFE2FA, 0xF2F8FF, 0xFFFFFF});
        sheep(context, Species.CRYSTAL_SHEEP, new int[] {0x35205A, 0x8A62B8, 0xCDA8EA, 0xF4E4FF}, new int[] {0x4B2A8A, 0x8D54E0, 0xC792FF, 0xF6E2FF});
        sheep(context, Species.RAINBOW_SHEEP, null, null);
        sheep(context, Species.GOLDEN_RAM, new int[] {0x4A2C12, 0xA87838, 0xE8C884, 0xFFF0CC}, new int[] {0x9A5E00, 0xEBA417, 0xFFD23C, 0xFFF4A8});
    }

    private static EntityRenderer<?> cow(EntityRendererProvider.Context context, ResourceLocation skin) {
        return new CowRenderer(context) {
            @Override
            public ResourceLocation getTextureLocation(Cow cow) {
                return skin;
            }
        };
    }

    private static EntityRenderer<?> chicken(EntityRendererProvider.Context context, ResourceLocation skin) {
        return new ChickenRenderer(context) {
            @Override
            public ResourceLocation getTextureLocation(Chicken chicken) {
                return skin;
            }
        };
    }

    private static EntityRenderer<?> rabbit(EntityRendererProvider.Context context, ResourceLocation skin) {
        return new RabbitRenderer(context) {
            @Override
            public ResourceLocation getTextureLocation(Rabbit rabbit) {
                return skin;
            }
        };
    }

    private static void sheep(EntityRendererProvider.Context context, Species species, int @Nullable [] face, int @Nullable [] fur) {
        ResourceLocation skin = face == null ? vanilla("sheep/sheep") : dye("sheep/sheep", species, 0, face);
        ResourceLocation wool = fur == null ? vanilla("sheep/sheep_fur") : dye("sheep/sheep_fur", species, 0, fur);
        OWN.put(species, new WoolRenderer(context, species, skin, wool));
    }

    private static ResourceLocation vanilla(String path) {
        return ResourceLocation.withDefaultNamespace("textures/entity/" + path + ".png");
    }

    /** Ordnet den Helligkeiten der Vorlage einen Farbverlauf zu. {@code dots} streut Tupfen in dieser Farbe ein, 0 heißt keine. */
    private static ResourceLocation dye(String source, Species species, int dots, int... ramp) {
        ResourceLocation from = vanilla(source);
        ResourceLocation to = Wolkenweide.id("dynamic/" + species.id + "/" + source.replace('/', '_'));
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(from)) {
            NativeImage image = NativeImage.read(in);
            int low = 255;
            int high = 0;
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int c = image.getPixelRGBA(x, y);
                    if ((c >>> 24) > 20) {
                        low = Math.min(low, bright(c));
                        high = Math.max(high, bright(c));
                    }
                }
            }
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int c = image.getPixelRGBA(x, y);
                    if ((c >>> 24) <= 20) {
                        continue;
                    }
                    float t = (bright(c) - low) / (float) Math.max(1, high - low) * (ramp.length - 1);
                    int i = Math.min((int) t, ramp.length - 2);
                    int rgb = Boxes.mix(ramp[i], ramp[i + 1], t - i);
                    if (dots != 0 && t > 0.8f && (x + y * 2) % 5 == 0 && (x * 3 + y) % 2 == 0) {
                        rgb = dots;
                    }
                    // NativeImage hält Rot und Blau vertauscht.
                    image.setPixelRGBA(x, y, c & 0xFF000000 | (rgb & 255) << 16 | rgb & 0xFF00 | rgb >> 16 & 255);
                }
            }
            Minecraft.getInstance().getTextureManager().register(to, new DynamicTexture(image));
            return to;
        } catch (IOException e) {
            return from;
        }
    }

    private static int bright(int abgr) {
        return ((abgr & 255) * 3 + (abgr >> 8 & 255) * 6 + (abgr >> 16 & 255)) / 10;
    }

    /** Ein Tier, das nie in der Welt steht, sondern nur gezeichnet wird. */
    static LivingEntity create(Species species, Level level) {
        LivingEntity body = (LivingEntity) species.body.create(level);
        if (body == null) {
            throw new IllegalStateException("Kein Körper für " + species.id);
        }
        body.setOnGround(!(body instanceof Bee));
        return body;
    }

    /** Das eine Tier, das für Gegenstände und Menüs Modell steht. */
    static LivingEntity model(Species species) {
        Minecraft minecraft = Minecraft.getInstance();
        if (modelLevel != minecraft.level) {
            MODELS.clear();
            modelLevel = minecraft.level;
        }
        return MODELS.computeIfAbsent(species, s -> create(s, minecraft.level));
    }

    static void forget() {
        MODELS.clear();
        modelLevel = null;
    }

    @SuppressWarnings("unchecked")
    static void draw(Species species, LivingEntity body, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        EntityRenderer<LivingEntity> renderer = (EntityRenderer<LivingEntity>) OWN.getOrDefault(species,
                Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(body));
        renderer.render(body, yaw, partialTick, pose, buffers, glows(species) ? LightTexture.FULL_BRIGHT : light);
    }

    /** Schaf mit eigener Wolle, dazu Kristalle oder Hörner. */
    private static final class WoolRenderer extends SheepRenderer {
        private final ResourceLocation skin;

        WoolRenderer(EntityRendererProvider.Context context, Species species, ResourceLocation skin, ResourceLocation wool) {
            super(context);
            this.skin = skin;
            layers.clear();
            SheepFurModel<Sheep> fur = new SheepFurModel<>(context.bakeLayer(ModelLayers.SHEEP_FUR));
            layers.add(new RenderLayer<>(this) {
                @Override
                public void render(PoseStack pose, MultiBufferSource buffers, int light, Sheep sheep, float swing, float amount, float partialTick,
                        float age, float headYaw, float headPitch) {
                    int color = species == Species.RAINBOW_SHEEP ? 0xFF000000 | Mth.hsvToRgb((age * 0.004f + sheep.getId() * 0.13f) % 1, 0.55f, 1) : -1;
                    coloredCutoutModelCopyLayerRender(getParentModel(), fur, wool, pose, buffers, light, sheep, swing, amount, age, headYaw, headPitch, partialTick, color);
                    if (sheep.isBaby()) {
                        return;
                    }
                    VertexConsumer out = buffers.getBuffer(Boxes.TYPE);
                    if (species == Species.CRYSTAL_SHEEP) {
                        crystals(pose, out, light);
                    } else if (species == Species.GOLDEN_RAM) {
                        pose.pushPose();
                        getParentModel().head.translateAndRotate(pose);
                        horn(pose, out, light, 1);
                        horn(pose, out, light, -1);
                        pose.popPose();
                    }
                }
            });
        }

        private static void crystals(PoseStack pose, VertexConsumer out, int light) {
            // In Modellmaßen zeigt y nach unten, der Rücken liegt bei 3 Pixeln.
            int[][] spikes = {{-2, -5, 7, 2}, {2, -1, 9, 2}, {-3, 3, 6, 2}, {1, 6, 5, 1}, {4, 2, 4, 1}};
            for (int[] s : spikes) {
                for (int part = 0; part < 2; part++) {
                    float half = (s[3] - part * 0.7f) / 16f * 0.75f;
                    float from = part == 0 ? 4 : 4 - s[2] * 0.6f;
                    float to = part == 0 ? 4 - s[2] * 0.6f : 4 - s[2];
                    Boxes.box(pose.last(), out, part == 0 ? 0xB57BFF : 0xF0D9FF, light, s[0] / 16f - half, to / 16, s[1] / 16f - half, s[0] / 16f + half, from / 16, s[1] / 16f + half);
                }
            }
        }

        private static void horn(PoseStack pose, VertexConsumer out, int light, int side) {
            float[][] parts = {{3, -6, -2, 6, -3, 1, 0xFFE07A}, {4.5f, -5, 1, 7.5f, -1, 4, 0xF2B632}, {5, -1, -1, 8, 2, 4, 0xE09A1C}, {5.5f, 0, -4, 7.5f, 2, -1, 0xFFE07A}};
            for (float[] p : parts) {
                float a = p[0] * side / 16;
                float b = p[3] * side / 16;
                Boxes.box(pose.last(), out, (int) p[6], light, Math.min(a, b), p[1] / 16, p[2] / 16, Math.max(a, b), p[4] / 16, p[5] / 16);
            }
        }

        @Override
        public ResourceLocation getTextureLocation(Sheep sheep) {
            return skin;
        }
    }
}
