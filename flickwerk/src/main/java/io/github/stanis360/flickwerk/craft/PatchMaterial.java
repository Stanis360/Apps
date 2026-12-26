package io.github.stanis360.flickwerk.craft;

import com.mojang.serialization.Codec;
import io.github.stanis360.flickwerk.Flickwerk;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.datamaps.DataMapType;

/** Material für alles, was am Amboss keines hat, etwa Bogen und Schere. */
public record PatchMaterial(Ingredient material) {
    private static final Codec<PatchMaterial> CODEC = Ingredient.CODEC_NONEMPTY.xmap(PatchMaterial::new, PatchMaterial::material);
    public static final DataMapType<Item, PatchMaterial> TYPE =
            DataMapType.builder(Flickwerk.id("repair_material"), Registries.ITEM, CODEC).synced(CODEC, false).build();

    static boolean fits(ItemStack tool, ItemStack material) {
        PatchMaterial extra = tool.getItemHolder().getData(TYPE);
        return extra != null && extra.material.test(material) || tool.getItem().isValidRepairItem(tool, material);
    }
}
