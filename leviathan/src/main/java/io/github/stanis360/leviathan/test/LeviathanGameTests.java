package io.github.stanis360.leviathan.test;

import com.mojang.logging.LogUtils;
import io.github.stanis360.leviathan.Leviathan;
import io.github.stanis360.leviathan.ModContent;
import io.github.stanis360.leviathan.block.CraneEntity;
import io.github.stanis360.leviathan.block.DockEntity;
import io.github.stanis360.leviathan.block.MachineBlock;
import io.github.stanis360.leviathan.block.MachineEntity;
import io.github.stanis360.leviathan.block.NestEntity;
import io.github.stanis360.leviathan.block.Store;
import io.github.stanis360.leviathan.block.TowerEntity;
import io.github.stanis360.leviathan.body.Species;
import io.github.stanis360.leviathan.data.Bait;
import io.github.stanis360.leviathan.data.Creature;
import io.github.stanis360.leviathan.data.SpeciesOres;
import io.github.stanis360.leviathan.item.PearlItem;
import io.github.stanis360.leviathan.logic.LevMath;
import io.github.stanis360.leviathan.logic.Taste;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts. */
@GameTestHolder(Leviathan.ID)
@PrefixGameTestTemplate(false)
public final class LeviathanGameTests {
    private LeviathanGameTests() {}

    /** Jeder Test bekommt seinen eigenen Himmel, weit weg von den anderen. */
    private static BlockPos field(GameTestHelper helper, int field) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = new BlockPos(2000 + field * 400, 200, 2000);
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                level.setChunkForced((pos.getX() >> 4) + x, (pos.getZ() >> 4) + z, true);
                level.getChunk((pos.getX() >> 4) + x, (pos.getZ() >> 4) + z);
            }
        }
        return pos;
    }

    @SuppressWarnings("unchecked")
    private static <T extends MachineEntity> T place(GameTestHelper helper, BlockPos pos, Block block) {
        helper.getLevel().setBlockAndUpdate(pos, block.defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
        return (T) Objects.requireNonNull(helper.getLevel().getBlockEntity(pos));
    }

    private static CraneEntity crane(GameTestHelper helper, BlockPos pos, int tier, Species target) {
        CraneEntity crane = place(helper, pos, ModContent.CRANE.get());
        if (tier > 1) {
            crane.items().setStackInSlot(0, ModContent.CHAINS.get(tier - 2).toStack());
        }
        crane.items().setStackInSlot(CraneEntity.BAIT_SLOT, new ItemStack(Items.APPLE, 64));
        crane.items().setStackInSlot(CraneEntity.BAIT_SLOT + 1, new ItemStack(Items.COD, 64));
        crane.items().setStackInSlot(CraneEntity.BAIT_SLOT + 2, new ItemStack(Items.COBBLESTONE, 64));
        crane.select(target);
        helper.assertTrue(crane.target() == target, "Art nicht wählbar: " + target);
        return crane;
    }

    /** Überspringt Sinken und Warten und schlägt an, bis der Fang am Haken hängt. */
    private static void rush(CraneEntity crane) {
        if (crane.phase() != CraneEntity.Phase.HOOKED) {
            if (crane.phase() == CraneEntity.Phase.IDLE || crane.phase() == CraneEntity.Phase.BITE) {
                crane.act();
            }
            crane.hurry();
        }
    }

    private static long count(Store store, Item item) {
        Store.Entry entry = store.find(new ItemStack(item));
        return entry == null ? 0 : entry.count();
    }

    private static long total(Store store) {
        return store.entries().stream().mapToLong(Store.Entry::count).sum();
    }

    private static Creature pet(Species species, int level) {
        return new Creature(species, 0, level, 0, 3, 3, 3, 0);
    }

    // ---------------------------------------------------------------- Daten

    @GameTest(template = "empty")
    public static void everythingHasARecipe(GameTestHelper helper) {
        Set<String> without = Set.of("scale", "glow_scale", "elder_scale");
        BuiltInRegistries.ITEM.entrySet().stream().map(e -> e.getKey().location()).filter(id -> id.getNamespace().equals(Leviathan.ID)).forEach(id -> {
            var recipes = helper.getLevel().getRecipeManager();
            boolean direct = recipes.byKey(id).isPresent();
            boolean cut = recipes.byKey(id.withPrefix("stonecutting/")).isPresent();
            helper.assertTrue(direct || cut || without.contains(id.getPath()), "Rezept fehlt oder ist kaputt: " + id);
        });
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void advancementsExist(GameTestHelper helper) {
        for (String name : List.of("root", "first_catch", "chain_2", "chain_3", "chain_4", "chain_5", "chain_6", "tamed", "docked", "ride", "hatched", "hybrid", "molt", "all_species")) {
            helper.assertTrue(helper.getLevel().getServer().getAdvancements().get(Leviathan.id(name)) != null, "Fortschritt fehlt: " + name);
        }
        helper.succeed();
    }

    /** Was in den Zonen der einen Kettenstufe wächst, muss für die nächste Kette reichen. */
    @GameTest(template = "empty")
    public static void chainsAreReachable(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Set<Item> found = new HashSet<>();
        Map<Integer, List<Item>> needed = Map.of(1, List.of(Items.RAW_IRON, Items.RAW_COPPER, Items.COAL, Items.RAW_GOLD, Items.LAPIS_LAZULI, Items.QUARTZ, Items.REDSTONE,
                        Items.GLOWSTONE_DUST, Items.CLAY_BALL, Items.SAND, Items.GRAVEL, Items.MOSS_BLOCK, Items.NETHERRACK, Items.SOUL_SOIL, Items.MAGMA_BLOCK),
                2, List.of(Items.DIAMOND, Items.EMERALD, Items.AMETHYST_BLOCK, Items.OBSIDIAN), 3, List.of(Items.END_STONE), 4, List.of(Items.ANCIENT_DEBRIS));
        for (int tier = 1; tier <= LevMath.MAX_TIER; tier++) {
            for (Species species : Species.values()) {
                if (LevMath.tierFor(species.zone) == tier) {
                    List<SpeciesOres.Ore> ores = SpeciesOres.INSTANCE.of(species.bit(), tier);
                    helper.assertTrue(ores.size() >= 2, "Zu wenige Erze ohne andere Mods: " + species);
                    for (SpeciesOres.Ore ore : ores) {
                        SpeciesOres.drops(level, BlockPos.ZERO, ore.block(), 64, CraneEntity.tool(level, 0), (stack, amount) -> found.add(stack.getItem()));
                    }
                }
            }
            for (Item item : needed.getOrDefault(tier, List.of())) {
                helper.assertTrue(found.contains(item), "Fehlt bis Kettenstufe " + tier + ": " + item);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void baitTags(GameTestHelper helper) {
        helper.assertTrue(Bait.taste(new ItemStack(Items.OAK_SAPLING)) == Taste.PLANT, "Setzling");
        helper.assertTrue(Bait.taste(new ItemStack(Items.OAK_LEAVES)) == Taste.PLANT, "Laub");
        helper.assertTrue(Bait.taste(new ItemStack(Items.COD)) == Taste.MEAT, "Fisch");
        helper.assertTrue(Bait.taste(new ItemStack(Items.COBBLESTONE)) == Taste.STONE, "Bruchstein");
        helper.assertTrue(Bait.taste(new ItemStack(Items.IRON_INGOT)) == null, "Eisen ist kein Futter");
        helper.succeed();
    }

    // ---------------------------------------------------------------- Kran

    /** Der Weg vom ersten Tag: nur der nackte Kran und eine Holzspitzhacke. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void catchByHand(GameTestHelper helper) {
        CraneEntity crane = crane(helper, field(helper, 0), 1, Species.PEBBLEFIN);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atCenterOf(crane.getBlockPos().above()));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WOODEN_PICKAXE));
        helper.onEachTick(() -> {
            rush(crane);
            if (crane.phase() == CraneEntity.Phase.HOOKED && crane.body() != null) {
                for (int i = 0; i < 20; i++) {
                    player.tick();
                }
                crane.mine(player, new AABB(crane.body().blockPosition()));
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(player.getInventory().countItem(Items.COAL) > 0, "Noch keine Kohle von Hand abgebaut");
            helper.assertTrue(count(crane.store(), ModContent.SCALE.get()) > 0, "Noch keine Schuppe");
        });
    }

    /** Steuermann und Klaue angeln allein und füllen die Kiste daneben. */
    @GameTest(template = "empty", timeoutTicks = 2400)
    public static void automaticFishing(GameTestHelper helper) {
        BlockPos pos = field(helper, 1);
        CraneEntity crane = crane(helper, pos, 1, Species.PEBBLEFIN);
        crane.items().setStackInSlot(4, ModContent.CLAW.toStack(4));
        crane.items().setStackInSlot(6, ModContent.PILOT.toStack());
        helper.getLevel().setBlockAndUpdate(pos.south(), Blocks.CHEST.defaultBlockState());
        ChestBlockEntity chest = (ChestBlockEntity) Objects.requireNonNull(helper.getLevel().getBlockEntity(pos.south()));
        Set<CraneEntity.Phase> seen = new HashSet<>();
        helper.onEachTick(() -> seen.add(crane.phase()));
        helper.succeedWhen(() -> {
            helper.assertTrue(chest.countItem(Items.RAW_IRON) > 0, "Kein Eisen in der Kiste, Phase " + crane.phase());
            helper.assertTrue(chest.countItem(ModContent.SCALE.get()) > 1, "Noch kein zweiter Fang");
            helper.assertTrue(seen.size() == CraneEntity.Phase.values().length, "Phasen übersprungen: " + seen);
        });
    }

    /** Auf einem Fang steht man fest, auch wenn andere Mods die Kollisionen umbauen (Lithium). */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void standOnTheCatch(GameTestHelper helper) {
        CraneEntity crane = crane(helper, field(helper, 11), 3, Species.CRYSTALWHALE);
        crane.toggleHold();
        helper.onEachTick(() -> rush(crane));
        helper.succeedWhen(() -> {
            helper.assertTrue(crane.phase() == CraneEntity.Phase.HOOKED && crane.body() != null, "Noch kein Fang");
            Vec3 above = crane.body().point(0, crane.body().species().body().top + 4, 0);
            Pig pig = Objects.requireNonNull(EntityType.PIG.create(helper.getLevel()));
            pig.setPos(above);
            pig.move(MoverType.SELF, new Vec3(0, -20, 0));
            helper.assertTrue(above.y - pig.getY() < 10, "Durch den Fang gefallen: " + (above.y - pig.getY()));
        });
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void everySpeciesCanBeCaught(GameTestHelper helper) {
        Map<Species, CraneEntity> cranes = new HashMap<>();
        for (Species species : Species.values()) {
            CraneEntity crane = crane(helper, field(helper, 20 + species.ordinal()), LevMath.tierFor(species.zone), species);
            crane.items().setStackInSlot(4, ModContent.CLAW.toStack(8));
            cranes.put(species, crane);
        }
        Set<Species> hooked = new HashSet<>();
        helper.onEachTick(() -> cranes.forEach((species, crane) -> {
            if (!hooked.contains(species)) {
                rush(crane);
                if (crane.phase() == CraneEntity.Phase.HOOKED) {
                    helper.assertTrue(crane.prey() != null && crane.prey().species() == species, "Falsche Art am Haken bei " + species);
                    hooked.add(species);
                }
            }
        }));
        helper.succeedWhen(() -> cranes.forEach((species, crane) ->
                helper.assertTrue(total(crane.store()) > LevMath.catchOres(species.zone, 0.6, true, 0), "Noch nicht geerntet: " + species + " " + total(crane.store()))));
    }

    @GameTest(template = "empty")
    public static void needsVoidAndChain(GameTestHelper helper) {
        BlockPos pos = field(helper, 2);
        CraneEntity crane = crane(helper, pos, 1, Species.MOSSBACK);
        crane.select(Species.CRYSTALWHALE);
        helper.assertTrue(crane.target() == Species.MOSSBACK, "Zone 3 ohne längere Kette gewählt");
        BlockPos below = BlockPos.containing(crane.tip(3)).below(8);
        helper.getLevel().setBlockAndUpdate(below, Blocks.STONE.defaultBlockState());
        crane.act();
        helper.assertTrue(crane.problem() == CraneEntity.Problem.NO_VOID, "Boden unter dem Kran übersehen");
        helper.getLevel().removeBlock(below, false);
        crane.act();
        helper.assertTrue(crane.phase() == CraneEntity.Phase.SINKING, "Köder sinkt nicht");
        helper.succeed();
    }

    /** Abbauen und wieder hinstellen verliert nichts. */
    @GameTest(template = "empty")
    public static void craneKeepsContents(GameTestHelper helper) {
        BlockPos pos = field(helper, 3);
        CraneEntity crane = crane(helper, pos, 3, Species.ENDNAUTILUS);
        crane.store(new ItemStack(Items.DIAMOND), 5000);
        ServerLevel level = helper.getLevel();
        ItemStack drop = Block.getDrops(level.getBlockState(pos), level, pos, crane).getFirst();
        level.removeBlock(pos, false);
        CraneEntity again = place(helper, pos.above(), ModContent.CRANE.get());
        again.applyComponentsFromItemStack(drop);
        net.minecraft.world.item.BlockItem.updateCustomBlockEntityTag(level, null, pos.above(), drop);
        helper.assertTrue(again.tier() == 3 && again.target() == Species.ENDNAUTILUS, "Kette oder Ziel weg");
        helper.assertTrue(count(again.store(), Items.DIAMOND) == 5000, "Lager weg: " + count(again.store(), Items.DIAMOND));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pipes(GameTestHelper helper) {
        BlockPos pos = field(helper, 4);
        CraneEntity crane = crane(helper, pos, 1, Species.MOSSBACK);
        crane.items().setStackInSlot(CraneEntity.BAIT_SLOT, ItemStack.EMPTY);
        crane.store(new ItemStack(Items.RAW_IRON), 100);
        IItemHandler pipe = Objects.requireNonNull(helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP));
        ItemStack rest = new ItemStack(Items.WHEAT, 10);
        for (int i = 0; i < pipe.getSlots(); i++) {
            rest = pipe.insertItem(i, rest, false);
        }
        helper.assertTrue(rest.isEmpty() && crane.items().getStackInSlot(CraneEntity.BAIT_SLOT).getCount() == 10, "Köder kommt nicht durch die Leitung");
        int got = 0;
        for (int i = 0; i < pipe.getSlots(); i++) {
            ItemStack out = pipe.extractItem(i, 64, false);
            got += out.is(Items.RAW_IRON) ? out.getCount() : 0;
            helper.assertTrue(out.isEmpty() || out.is(Items.RAW_IRON), "Leitung zieht falsche Sachen: " + out);
        }
        helper.assertTrue(got == 64, "Erz kommt nicht heraus: " + got);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void towersHunt(GameTestHelper helper) {
        BlockPos pos = field(helper, 5);
        CraneEntity crane = crane(helper, pos, 4, Species.SCULKDRAKE);
        for (int i = 0; i < 5; i++) {
            TowerEntity tower = place(helper, pos.east(2 + i * 2), ModContent.TOWERS.get(3).get());
            tower.setEnergy(tower.energyCapacity());
        }
        helper.succeedWhen(() -> {
            helper.assertTrue(total(crane.store()) >= 96, "Zu wenig Beute: " + total(crane.store()));
            long crowded = java.util.stream.IntStream.range(0, 5).filter(i -> helper.getLevel().getBlockEntity(pos.east(2 + i * 2)) instanceof TowerEntity t
                    && t.hunting() == TowerEntity.State.CROWDED).count();
            helper.assertTrue(crowded == 1, "Der fünfte Turm jagt mit: " + crowded);
        });
    }

    // ---------------------------------------------------------------- Zahme Leviathane

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void tameAndDock(GameTestHelper helper) {
        BlockPos pos = field(helper, 6);
        CraneEntity crane = crane(helper, pos, 1, Species.MOSSBACK);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atCenterOf(pos.above()));
        DockEntity dock = place(helper, pos.south(20), ModContent.DOCK.get());
        dock.items().setStackInSlot(DockEntity.FOOD_SLOT, new ItemStack(Items.APPLE, 64));
        helper.onEachTick(() -> {
            if (dock.creature() != null) {
                return;
            }
            rush(crane);
            if (crane.phase() == CraneEntity.Phase.HOOKED) {
                crane.touch(player, InteractionHand.MAIN_HAND, ModContent.PEARL.toStack());
                helper.assertTrue(crane.phase() == CraneEntity.Phase.HOOKED, "Ohne Vertrauen eingefangen");
                ItemStack food = new ItemStack(Items.APPLE, 64);
                for (int i = 0; i < 64 && crane.trustShare() < 1; i++) {
                    crane.touch(player, InteractionHand.MAIN_HAND, food);
                }
                crane.touch(player, InteractionHand.MAIN_HAND, ModContent.PEARL.toStack());
                for (ItemStack stack : player.getInventory().items) {
                    if (PearlItem.creature(stack) != null) {
                        dock.items().setStackInSlot(DockEntity.PEARL_SLOT, stack.copy());
                    }
                }
                helper.assertTrue(dock.creature() != null, "Keine volle Perle erhalten");
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(dock.creature() != null && dock.body() != null && dock.body().isAlive(), "Kein Leviathan am Liegeplatz");
            helper.assertTrue(total(dock.store()) >= 2, "Noch kein Erz");
            helper.assertTrue(dock.creature().xp() > 0, "Er wächst nicht");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void hungerSlowsDown(GameTestHelper helper) {
        BlockPos pos = field(helper, 7);
        DockEntity fed = place(helper, pos, ModContent.DOCK.get());
        DockEntity hungry = place(helper, pos.east(60), ModContent.DOCK.get());
        fed.items().setStackInSlot(DockEntity.PEARL_SLOT, PearlItem.of(pet(Species.STARWHALE, 10)));
        hungry.items().setStackInSlot(DockEntity.PEARL_SLOT, PearlItem.of(pet(Species.STARWHALE, 10)));
        fed.items().setStackInSlot(DockEntity.FOOD_SLOT, new ItemStack(Items.HAY_BLOCK, 64));
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(hungry.hungry() && !fed.hungry(), "Hunger falsch erkannt");
            helper.assertTrue(fed.rate() > 9 * hungry.rate(), "Hunger bremst nicht: " + fed.rate() + " / " + hungry.rate());
            helper.assertTrue(total(fed.store()) > 5 * Math.max(1, total(hungry.store())), "Ertrag passt nicht");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void molting(GameTestHelper helper) {
        DockEntity dock = place(helper, field(helper, 8), ModContent.DOCK.get());
        dock.items().setStackInSlot(DockEntity.PEARL_SLOT, PearlItem.of(pet(Species.ELDERDRAKE, 9)));
        dock.molt();
        helper.assertTrue(count(dock.store(), ModContent.ELDER_SCALE.get()) == 0, "Häutung vor Stufe 10");
        dock.items().setStackInSlot(DockEntity.PEARL_SLOT, PearlItem.of(pet(Species.ELDERDRAKE, 10)));
        dock.molt();
        Creature after = Objects.requireNonNull(dock.creature());
        helper.assertTrue(after.level() == 1 && after.molts() == 1, "Häutung wirkt nicht: " + after);
        helper.assertTrue(count(dock.store(), ModContent.ELDER_SCALE.get()) == LevMath.elderScales(0), "Urschuppen fehlen");
        helper.assertTrue(total(dock.store()) > 1000, "Kein Erz bei der Häutung");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void breeding(GameTestHelper helper) {
        NestEntity nest = place(helper, field(helper, 9), ModContent.NEST.get());
        nest.toggleAutoOutput();
        nest.items().setStackInSlot(NestEntity.FIRST_SLOT, PearlItem.of(pet(Species.CRYSTALWHALE, 5)));
        nest.items().setStackInSlot(NestEntity.SECOND_SLOT, PearlItem.of(pet(Species.EMBEREEL, 5)));
        nest.items().setStackInSlot(NestEntity.FOOD_SLOT, new ItemStack(Items.HAY_BLOCK, 64));
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(nest.progress() > 0, "Es brütet nicht");
            nest.hurry();
        });
        helper.succeedWhen(() -> {
            Creature child = nest.child();
            helper.assertTrue(child != null, "Noch kein Jungtier");
            helper.assertTrue(child.species() == Species.CRYSTALWHALE && child.lineage() == (Species.CRYSTALWHALE.bit() | Species.EMBEREEL.bit()), "Falsche Abstammung: " + child);
            helper.assertTrue(child.rich() >= 2 && nest.parent(NestEntity.FIRST_SLOT) != null, "Eltern verloren oder Anlagen zu schlecht");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void breakingTheDockFreesThePlace(GameTestHelper helper) {
        BlockPos pos = field(helper, 10);
        DockEntity dock = place(helper, pos, ModContent.DOCK.get());
        dock.items().setStackInSlot(DockEntity.PEARL_SLOT, PearlItem.of(pet(Species.WORLDTURTLE, 10)));
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(dock.body() != null, "Kein Körper");
            var body = Objects.requireNonNull(dock.body());
            helper.assertTrue(body.getParts() != null && body.getParts().length > 0, "Keine Teile");
            helper.getLevel().removeBlock(pos, false);
            helper.runAfterDelay(40, () -> {
                helper.assertTrue(body.isRemoved(), "Der Leviathan ist ohne Liegeplatz noch da");
                helper.succeed();
            });
        });
    }

    /** Misst grob, was viele Maschinen auf einmal kosten. */
    @GameTest(template = "empty", timeoutTicks = 400, batch = "zuletzt")
    public static void manyMachines(GameTestHelper helper) {
        BlockPos pos = field(helper, 12);
        for (int i = 0; i < 32; i++) {
            BlockPos at = pos.offset(i % 8 * 5, i / 8 * 6, 0);
            if (i % 4 == 0) {
                CraneEntity crane = crane(helper, at, 6, Species.values()[i % 21]);
                crane.items().setStackInSlot(4, ModContent.CLAW.toStack(8));
                crane.items().setStackInSlot(6, ModContent.PILOT.toStack());
            } else {
                DockEntity dock = place(helper, at, ModContent.DOCK.get());
                dock.items().setStackInSlot(DockEntity.PEARL_SLOT, PearlItem.of(pet(Species.values()[i % 21], 10)));
                dock.items().setStackInSlot(DockEntity.FOOD_SLOT, new ItemStack(Items.HAY_BLOCK, 64));
            }
        }
        helper.runAfterDelay(300, () -> {
            double ms = helper.getLevel().getServer().getAverageTickTimeNanos() / 1e6;
            LogUtils.getLogger().info("Leviathan: 8 Kräne und 24 Liegeplätze, im Schnitt {} ms pro Tick", String.format("%.2f", ms));
            helper.assertTrue(ms < 25, "Zu langsam: " + ms);
            helper.succeed();
        });
    }
}
