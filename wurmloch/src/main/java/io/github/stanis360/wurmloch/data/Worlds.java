package io.github.stanis360.wurmloch.data;

import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/** Was hinter den Löchern liegt: die Welten der Linsen und die Fächer des winzigen Lochs. */
public final class Worlds {
    /** weight gilt fürs winzige Loch, rarity (0 häufig bis 3 sehr selten) für den Bagger. */
    public record Find(Goods goods, int weight) {}

    private static final int[][] DEPTH = {{100, 20, 2, 0}, {70, 40, 10, 1}, {40, 45, 25, 5}, {15, 40, 40, 15}};
    public static final int DEPTHS = DEPTH.length;

    public enum Lens {
        OVERWORLD(f("minecraft:cobblestone", 0), f("minecraft:coal", 0), f("minecraft:raw_copper", 0), f("minecraft:raw_iron", 0),
                f("minecraft:redstone", 1, 4), f("minecraft:lapis_lazuli", 1, 4), f("minecraft:raw_gold", 1), f("wurmloch:shard", 1),
                f("minecraft:diamond", 2), f("minecraft:emerald", 3)),
        INDUSTRY(f("#c:raw_materials/tin", 0), f("#c:raw_materials/osmium", 0), f("#c:raw_materials/lead", 1), f("minecraft:raw_iron", 0),
                f("#c:gems/fluorite", 1, 3), f("#c:raw_materials/uranium", 2), f("#c:dusts/sulfur", 1, 2), f("wurmloch:shard", 1),
                f("mekanism:salt", 0, 2)),
        CRYSTAL(f("minecraft:amethyst_shard", 0, 2), f("ae2:certus_quartz_crystal", 0), f("ae2:sky_stone_block", 0, 2), f("minecraft:quartz", 0),
                f("ae2:charged_certus_quartz_crystal", 1), f("wurmloch:shard", 1, 2), f("minecraft:prismarine_crystals", 1),
                f("minecraft:diamond", 2), f("minecraft:echo_shard", 3)),
        NETHER(f("minecraft:netherrack", 0, 2), f("minecraft:quartz", 0, 3), f("minecraft:soul_sand", 0), f("minecraft:magma_block", 0),
                f("minecraft:glowstone_dust", 1, 3), f("minecraft:raw_gold", 1), f("minecraft:blaze_rod", 2), f("minecraft:nether_wart", 1),
                f("minecraft:ghast_tear", 3), f("minecraft:ancient_debris", 3)),
        END(f("minecraft:end_stone", 0, 2), f("minecraft:chorus_fruit", 0), f("minecraft:ender_pearl", 1), f("minecraft:obsidian", 0),
                f("wurmloch:shard", 1, 3), f("minecraft:dragon_breath", 2), f("minecraft:shulker_shell", 3), f("minecraft:phantom_membrane", 2));

        public final List<Find> finds;

        Lens(Find... finds) {
            this.finds = List.of(finds);
        }

        public List<Find> available() {
            return finds.stream().filter(f -> f.goods.exists()).toList();
        }

        public int total(int depth) {
            return available().stream().mapToInt(f -> DEPTH[depth][f.weight]).sum();
        }

        /** Zieht count-mal und fasst gleiche Funde zusammen, damit auch hunderte Züge billig bleiben. */
        public List<ItemStack> roll(int depth, int count, RandomSource random) {
            List<Find> list = available();
            int total = list.stream().mapToInt(f -> DEPTH[depth][f.weight]).sum();
            int[] hits = new int[list.size()];
            for (int i = 0; i < count; i++) {
                int n = random.nextInt(total);
                int pick = 0;
                while ((n -= DEPTH[depth][list.get(pick).weight]) >= 0) {
                    pick++;
                }
                hits[pick]++;
            }
            return IntStream.range(0, hits.length).filter(i -> hits[i] > 0)
                    .mapToObj(i -> list.get(i).goods.stack().copyWithCount(hits[i] * list.get(i).goods.count())).toList();
        }

        public float chance(Find find, int depth) {
            return (float) DEPTH[depth][find.weight] / total(depth);
        }
    }

    /** Die Fächer des winzigen Lochs, mit dem jede Insel anfängt. */
    public enum Tiny {
        STONE(30, f("minecraft:cobblestone", 60), f("minecraft:gravel", 12), f("minecraft:sand", 14), f("minecraft:dirt", 10), f("minecraft:clay_ball", 4, 4)),
        ORE(60, f("minecraft:coal", 24), f("minecraft:raw_copper", 26), f("minecraft:raw_iron", 26), f("minecraft:redstone", 8, 2),
                f("minecraft:raw_gold", 5), f("minecraft:lapis_lazuli", 3, 2), f("wurmloch:shard", 14)),
        LIFE(60, f("minecraft:wheat_seeds", 14), f("minecraft:oak_sapling", 8), f("minecraft:spruce_sapling", 5), f("minecraft:birch_sapling", 5),
                f("minecraft:jungle_sapling", 4), f("minecraft:acacia_sapling", 4), f("minecraft:dark_oak_sapling", 4), f("minecraft:cherry_sapling", 4),
                f("minecraft:mangrove_propagule", 3), f("minecraft:carrot", 6), f("minecraft:potato", 6), f("minecraft:beetroot_seeds", 4),
                f("minecraft:pumpkin_seeds", 4), f("minecraft:melon_seeds", 4), f("minecraft:sugar_cane", 6), f("minecraft:cactus", 4),
                f("minecraft:bamboo", 4), f("minecraft:kelp", 4), f("minecraft:cocoa_beans", 3), f("minecraft:sweet_berries", 3),
                f("minecraft:brown_mushroom", 3), f("minecraft:red_mushroom", 3), f("minecraft:string", 8), f("minecraft:bone", 8),
                f("minecraft:slime_ball", 3), f("minecraft:grass_block", 4), f("minecraft:vine", 2), f("minecraft:lily_pad", 2)),
        FIRE_AND_ICE(60, f("minecraft:magma_block", 30), f("minecraft:snow_block", 30), f("minecraft:ice", 14), f("minecraft:obsidian", 4),
                f("minecraft:netherrack", 16), f("minecraft:blaze_powder", 4));

        public final int ticks;
        public final List<Find> finds;

        Tiny(int ticks, Find... finds) {
            this.ticks = ticks;
            this.finds = List.of(finds);
        }

        public ItemStack roll(RandomSource random) {
            int n = random.nextInt(finds.stream().mapToInt(Find::weight).sum());
            for (Find f : finds) {
                n -= f.weight;
                if (n < 0) {
                    return f.goods.stack();
                }
            }
            return ItemStack.EMPTY;
        }
    }

    private Worlds() {}

    private static Find f(String key, int weight) {
        return f(key, weight, 1);
    }

    private static Find f(String key, int weight, int count) {
        return new Find(Goods.of(key, count), weight);
    }

    /** Eine Runde weiter im Endlosfall: aus einem Bruchstein wird nach n Runden das n-te Stück dieser Reihe. */
    private static final List<Goods> FALL = List.of(Goods.of("minecraft:coal"), Goods.of("minecraft:raw_copper"), Goods.of("minecraft:raw_iron"),
            Goods.of("wurmloch:shard"), Goods.of("minecraft:redstone", 4), Goods.of("minecraft:lapis_lazuli", 4),
            Goods.of("#c:raw_materials/tin"), Goods.of("#c:raw_materials/osmium"), Goods.of("minecraft:raw_gold"), Goods.of("minecraft:quartz", 3),
            Goods.of("#c:raw_materials/lead"), Goods.of("ae2:certus_quartz_crystal", 2), Goods.of("#c:gems/fluorite", 2),
            Goods.of("#c:raw_materials/uranium"), Goods.of("minecraft:diamond"), Goods.of("minecraft:emerald"), Goods.of("minecraft:netherite_scrap"));
    private static final int[] FALL_LIMIT = {4, 9, 13, 15, 17, 17};

    public static List<Goods> fall() {
        return FALL.stream().filter(Goods::exists).toList();
    }

    /** Ab welcher Stufe diese Runde erreichbar ist. */
    public static int fallTier(int round) {
        return 1 + (int) IntStream.of(FALL_LIMIT).filter(limit -> round > limit).count();
    }
}
