package io.github.stanis360.lebendeswerk.logic;

import java.util.Map;

/** Farben für Säfte aus Metallen. Unbekannte Metalle bekommen eine feste Farbe aus ihrem Namen. */
public final class Material {
    private static final Map<String, Integer> COLORS = Map.ofEntries(
            Map.entry("iron", 0xD8AF93), Map.entry("copper", 0xE77C56), Map.entry("gold", 0xFCD34D), Map.entry("netherite_scrap", 0x7D5B52),
            Map.entry("tin", 0xB9D3DE), Map.entry("lead", 0x6E7CA0), Map.entry("silver", 0xD6E6F0), Map.entry("nickel", 0xCFC79A), Map.entry("aluminum", 0xDDE0E6),
            Map.entry("zinc", 0xA9C3A6), Map.entry("uranium", 0x7BD45A), Map.entry("osmium", 0x9CC3E6), Map.entry("platinum", 0x9FE0EA), Map.entry("iridium", 0xE4E1F2),
            Map.entry("coal", 0x4A4A52), Map.entry("diamond", 0x5CE6DC), Map.entry("emerald", 0x3BD66B), Map.entry("lapis", 0x3F62D8), Map.entry("redstone", 0xE8281E),
            Map.entry("quartz", 0xF0E6DC), Map.entry("allthemodium", 0xFFC928), Map.entry("vibranium", 0x33D6A5), Map.entry("unobtainium", 0xB65CFF),
            Map.entry("ruby", 0xE8304A), Map.entry("sapphire", 0x3C74E8), Map.entry("peridot", 0x9FD84A), Map.entry("fluorite", 0xC9A6E8), Map.entry("cinnabar", 0xC8402E),
            Map.entry("sulfur", 0xF0E05A), Map.entry("salt", 0xF2EDE8));

    private Material() {}

    public static int color(String material) {
        Integer known = COLORS.get(material);
        if (known != null) {
            return known;
        }
        int h = material.hashCode();
        return 0x707070 + (h & 0x7F) * 0x10000 + (h >> 7 & 0x7F) * 0x100 + (h >> 14 & 0x7F);
    }
}
