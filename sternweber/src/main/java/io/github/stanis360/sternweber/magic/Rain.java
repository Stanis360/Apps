package io.github.stanis360.sternweber.magic;

import io.github.stanis360.sternweber.Sternweber;
import io.github.stanis360.sternweber.logic.StarColor;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;

/** Beute der Kronen. Die Tabellen liegen als Loot Tables unter rain/farbe_stufe und lassen sich per Datenpaket ändern. */
public final class Rain {
    public static final int TIER_2 = 4;
    public static final int TIER_3 = 8;

    private Rain() {}

    public static List<ItemStack> roll(ServerLevel level, StarColor color, int spellLevel) {
        float luck = level.random.nextFloat();
        int tier = spellLevel >= TIER_3 && luck < 0.12f ? 3 : spellLevel >= TIER_2 && luck < 0.45f ? 2 : 1;
        var key = ResourceKey.create(Registries.LOOT_TABLE, Sternweber.id("rain/" + color.id() + "_" + tier));
        return level.getServer().reloadableRegistries().getLootTable(key)
                .getRandomItems(new LootParams.Builder(level).create(LootContextParamSets.EMPTY));
    }
}
