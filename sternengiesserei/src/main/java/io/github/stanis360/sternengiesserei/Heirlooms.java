package io.github.stanis360.sternengiesserei;

import io.github.stanis360.sternengiesserei.logic.Metal;
import io.github.stanis360.sternengiesserei.logic.Shape;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Ist Allthemodium nicht mehr installiert, würde Minecraft dessen Gegenstände beim Laden der Welt löschen.
 * Stattdessen wird aus jedem das passende Sternenmetall. Solange die Mod da ist, passiert hier nichts.
 */
public final class Heirlooms {
    private static final String OLD = "allthemodium";
    private static final List<String> ONE_INGOT = List.of("ingot", "dust", "plate", "rod", "gear", "clump", "shard", "crystal", "ore", "slate_ore");
    private static final Map<String, Metal> ALLOYS = Map.of("vibranium_allthemodium_alloy", Metal.LIGHTNING_GOLD,
            "unobtainium_allthemodium_alloy", Metal.VOID_STEEL, "unobtainium_vibranium_alloy", Metal.VOID_STEEL);

    private Heirlooms() {}

    static void register(DeferredRegister.Items items, DeferredRegister.Blocks blocks) {
        if (ModList.get().isLoaded(OLD)) {
            return;
        }
        for (Metal metal : Metal.values()) {
            Metal heir = metal.heir();
            if (heir == null) {
                continue;
            }
            String old = metal.id();
            for (String part : ONE_INGOT) {
                item(items, old + "_" + part, own(heir, "ingot"));
            }
            item(items, "raw_" + old, own(heir, "ingot"));
            item(items, "dirty_" + old + "_dust", own(heir, "ingot"));
            item(items, old + "_nugget", own(heir, "nugget"));
            item(items, old + "_pile", own(heir, "nugget"));
            for (String block : List.of(old + "_block", "raw_" + old + "_block")) {
                item(items, block, own(heir, "block"));
                blocks.addAlias(old(block), own(heir, "block"));
            }
            for (Shape shape : Shape.values()) {
                if (shape.tool()) {
                    item(items, old + "_" + shape.id(), own(heir, shape.id()));
                }
            }
            // Dafür hat die Gießerei kein Gegenstück. Netherit behält wenigstens die Verzauberungen.
            for (String gear : List.of("helmet", "chestplate", "leggings", "boots", "hoe", "upgrade_smithing_template")) {
                item(items, old + "_" + gear, ResourceLocation.withDefaultNamespace("netherite_" + gear));
            }
            for (String gear : List.of("mace", "brush")) {
                item(items, old + "_" + gear, ResourceLocation.withDefaultNamespace(gear));
            }
        }
        item(items, "other_vibranium_ore", own(Metal.LIGHTNING_GOLD, "ingot"));
        item(items, "allthemodium_bow", ResourceLocation.withDefaultNamespace("bow"));
        item(items, "vibranium_shield", ResourceLocation.withDefaultNamespace("shield"));
        item(items, "unobtainium_crossbow", ResourceLocation.withDefaultNamespace("crossbow"));
        item(items, "allthemodium_apple", ResourceLocation.withDefaultNamespace("enchanted_golden_apple"));
        item(items, "allthemodium_carrot", ResourceLocation.withDefaultNamespace("golden_carrot"));
        ALLOYS.forEach((alloy, heir) -> {
            item(items, alloy + "_ingot", own(heir, "ingot"));
            item(items, alloy + "_dust", own(heir, "ingot"));
            item(items, alloy + "_block", own(heir, "block"));
            blocks.addAlias(old(alloy + "_block"), own(heir, "block"));
        });
        Map.of("alloy_pick", "pickaxe", "alloy_paxel", "pickaxe", "alloy_axe", "axe", "alloy_shovel", "shovel", "alloy_sword", "sword")
                .forEach((tool, shape) -> item(items, tool, own(Metal.VOID_STEEL, shape)));
        item(items, "alloy_trident", ResourceLocation.withDefaultNamespace("trident"));
    }

    private static ResourceLocation old(String path) {
        return ResourceLocation.fromNamespaceAndPath(OLD, path);
    }

    private static ResourceLocation own(Metal metal, String part) {
        return Sternengiesserei.id(metal.id() + "_" + part);
    }

    private static void item(DeferredRegister.Items items, String from, ResourceLocation to) {
        items.addAlias(old(from), to);
    }
}
