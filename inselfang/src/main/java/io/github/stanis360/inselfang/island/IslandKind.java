package io.github.stanis360.inselfang.island;

import static io.github.stanis360.inselfang.island.Landmark.big;
import static io.github.stanis360.inselfang.island.Landmark.small;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.EntityType;

/** Alle Inselarten. {@code tier} ist die Windenstufe, ab der sie auftauchen. */
public enum IslandKind {
    MEADOW(1, 0x7CC24A, List.of(EntityType.COW, EntityType.SHEEP, EntityType.CHICKEN, EntityType.PIG, EntityType.HORSE), List.of(),
            small("well", Landmarks::well), small("hayfield", Landmarks::hayfield), big("windmill", Landmarks::windmill)),
    DESERT(1, 0xE6D08A, List.of(EntityType.CAMEL, EntityType.RABBIT), List.of(EntityType.HUSK),
            small("oasis", Landmarks::oasis), small("tomb", Landmarks::tomb), big("pyramid", Landmarks::pyramid)),
    SNOW(1, 0xDDF1FA, List.of(EntityType.FOX, EntityType.SNOW_GOLEM, EntityType.POLAR_BEAR), List.of(EntityType.STRAY),
            small("igloo", Landmarks::igloo), small("ice_spikes", Landmarks::iceSpikes), big("lodge", Landmarks::lodge)),
    JUNGLE(2, 0x3E9A2C, List.of(EntityType.PARROT, EntityType.OCELOT, EntityType.PANDA), List.of(EntityType.CAVE_SPIDER),
            small("shrine", Landmarks::jungleShrine), small("ruins", Landmarks::jungleRuins), big("treehouse", Landmarks::treehouse)),
    MUSHROOM(2, 0xB05A5A, List.of(EntityType.MOOSHROOM), List.of(),
            small("mushroom_house", Landmarks::mushroomHouse), small("fairy_ring", Landmarks::fairyRing), big("mushroom_tower", Landmarks::mushroomTower)),
    CHERRY(2, 0xF5A9C8, List.of(EntityType.BEE, EntityType.PIG, EntityType.RABBIT), List.of(),
            small("torii", Landmarks::torii), small("koi_pond", Landmarks::koiPond), big("pagoda", Landmarks::pagoda)),
    OCEAN(3, 0x3F7FE0, List.of(EntityType.TROPICAL_FISH, EntityType.COD, EntityType.TURTLE, EntityType.SQUID), List.of(EntityType.DROWNED),
            small("reef", MoreLandmarks::reef), small("sunken_ruin", MoreLandmarks::sunkenRuin), big("shipwreck", MoreLandmarks::shipwreck)),
    CAVE(3, 0xA06AE0, List.of(EntityType.AXOLOTL, EntityType.GOAT, EntityType.GLOW_SQUID), List.of(EntityType.CREEPER),
            small("geode", MoreLandmarks::geode), small("dripstone", MoreLandmarks::dripstone), big("glow_garden", MoreLandmarks::glowGarden)),
    VILLAGE(3, 0xC9A063, List.of(EntityType.VILLAGER, EntityType.VILLAGER, EntityType.CAT, EntityType.IRON_GOLEM), List.of(),
            small("cottage", MoreLandmarks::cottage), small("market", MoreLandmarks::market), big("church", MoreLandmarks::church)),
    NETHER(4, 0xA8322E, List.of(EntityType.STRIDER), List.of(EntityType.PIGLIN, EntityType.MAGMA_CUBE, EntityType.BLAZE),
            small("ruined_portal", MoreLandmarks::ruinedPortal), small("lava_spring", MoreLandmarks::lavaSpring), big("fortress", MoreLandmarks::fortress)),
    MESA(4, 0xC8652E, List.of(EntityType.ARMADILLO, EntityType.DONKEY), List.of(EntityType.SKELETON),
            small("mineshaft", MoreLandmarks::mineshaft), small("gold_spire", MoreLandmarks::goldSpire), big("rock_arch", MoreLandmarks::rockArch)),
    END(5, 0xE2E0A0, List.of(), List.of(EntityType.ENDERMAN, EntityType.ENDERMITE, EntityType.SHULKER),
            small("obsidian_tower", MoreLandmarks::obsidianTower), small("chorus_grove", MoreLandmarks::chorusGrove), big("end_ship", MoreLandmarks::endShip)),
    DEEP(6, 0x17808C, List.of(EntityType.BAT), List.of(EntityType.SKELETON),
            small("sculk_altar", MoreLandmarks::sculkAltar), small("echo_hall", MoreLandmarks::echoHall), big("ancient_gate", MoreLandmarks::ancientGate)),
    SKY(6, 0x8FE6F2, List.of(EntityType.ALLAY, EntityType.ALLAY), List.of(EntityType.BREEZE),
            small("crystal_spire", MoreLandmarks::crystalSpire), small("cloud_temple", MoreLandmarks::cloudTemple), big("observatory", MoreLandmarks::observatory));

    public static final int LANDMARKS_PER_KIND = 3;

    public final int tier;
    public final int color;
    public final List<EntityType<?>> animals;
    public final List<EntityType<?>> guards;
    public final List<Landmark> landmarks;

    IslandKind(int tier, int color, List<EntityType<?>> animals, List<EntityType<?>> guards, Landmark... landmarks) {
        this.tier = tier;
        this.color = color;
        this.animals = animals;
        this.guards = guards;
        this.landmarks = List.of(landmarks);
    }

    public String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    public MutableComponent title() {
        return Component.translatable("island.inselfang." + id());
    }

    public Component landmarkName(int index) {
        return Component.translatable("landmark.inselfang." + landmarks.get(index).id());
    }

    public static IslandKind byId(int id) {
        return values()[Math.clamp(id, 0, values().length - 1)];
    }
}
