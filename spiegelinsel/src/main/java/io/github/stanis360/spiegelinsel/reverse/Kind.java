package io.github.stanis360.spiegelinsel.reverse;

import io.github.stanis360.spiegelinsel.Spiegelinsel;
import java.util.List;
import java.util.Locale;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Was ein Block oben auf der Insel unten im Spiegelbild bewirkt. */
public enum Kind {
    /** Werkbank: Gebautes wird wieder zu Zutaten. */
    TAKE_APART(Blocks.CRAFTING_TABLE),
    /** Zaubertisch: Verzauberungen wandern in Bücher. */
    UNENCHANT(Blocks.ENCHANTING_TABLE),
    /** Schmiedetisch: Netherit und Rüstungsbesatz lösen sich wieder ab. */
    UNFORGE(Blocks.SMITHING_TABLE),
    /** Amboss: Abgenutztes wird wieder neu. */
    REPAIR(Blocks.ANVIL),
    /** Ofen: Gebranntes wird wieder roh. */
    UNBURN(Blocks.FURNACE),
    /** Heuballen: Aus Beute werden wieder Tiere. */
    BIRTH(Blocks.HAY_BLOCK),
    /** Blitzableiter: Strom wird zu Schimmer. */
    CONDENSE(Blocks.LIGHTNING_ROD),
    /** Lesepult: Seltenes wird abgeschrieben. */
    COPY(Blocks.LECTERN);

    /** In dieser Reihenfolge sucht sich ein Gegenstand aus dem Rohr seinen Weg. */
    public static final List<Kind> ROUTES = List.of(UNENCHANT, UNFORGE, BIRTH, UNBURN, TAKE_APART, REPAIR);
    /** Was man mit einem Gegenstand vor dem Spiegel tun kann. */
    public static final List<Kind> ACTIONS = List.of(REPAIR, UNENCHANT, UNFORGE, TAKE_APART, UNBURN, BIRTH, COPY);
    public static final int COUNT = values().length;

    public final TagKey<Block> blocks;
    private final ItemLike icon;

    Kind(ItemLike icon) {
        this.icon = icon;
        blocks = BlockTags.create(Spiegelinsel.id("spiegelt/" + key()));
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public ItemStack icon() {
        return new ItemStack(icon);
    }
}
