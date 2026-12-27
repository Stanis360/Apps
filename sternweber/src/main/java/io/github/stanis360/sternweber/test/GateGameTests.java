package io.github.stanis360.sternweber.test;

import com.mojang.authlib.GameProfile;
import io.github.stanis360.sternweber.ModContent;
import io.github.stanis360.sternweber.Sternweber;
import io.github.stanis360.sternweber.beast.Beast;
import io.github.stanis360.sternweber.block.GateBlockEntity;
import io.github.stanis360.sternweber.block.LoomBlockEntity;
import io.github.stanis360.sternweber.logic.BeastKind;
import io.github.stanis360.sternweber.logic.StarColor;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Sternentore, der Fuchs auf dem Weg hindurch und Sternenlicht als Flüssigkeit. */
@GameTestHolder(Sternweber.ID)
@PrefixGameTestTemplate(false)
public final class GateGameTests {
    private static final BlockPos LOOM = new BlockPos(8, 2, 14);
    private static final BlockPos CHEST = new BlockPos(3, 2, 10);
    private static final BlockPos GATE = new BlockPos(8, 2, 6);

    private GateGameTests() {}

    private static GateBlockEntity gate(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, ModContent.GATE.get().defaultBlockState().setValue(io.github.stanis360.sternweber.block.GateBlock.FACING, Direction.SOUTH));
        return (GateBlockEntity) level.getBlockEntity(pos);
    }

    private static void floor(ServerLevel level, BlockPos center) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-8, -1, -8), center.offset(8, 6, 8))) {
            level.setBlock(pos, (pos.getY() < center.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2);
        }
    }

    /** Ein Platz im Nether, für jeden Test ein eigener. */
    private static BlockPos nether(ServerLevel nether, int index) {
        BlockPos pos = new BlockPos(1000 * index, 80, 0);
        nether.getChunk(pos);
        floor(nether, pos);
        return pos;
    }

    private static int count(ServerLevel level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ChestBlockEntity chest ? chest.countItem(Items.IRON_INGOT) : -1;
    }

    @GameTest(batch = "gate1", template = "empty", timeoutTicks = 3000)
    public static void travelsToNetherAndBack(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerLevel nether = level.getServer().getLevel(Level.NETHER);
        BlockPos far = nether(nether, 1);
        GateBlockEntity here = gate(level, helper.absolutePos(GATE));
        GateBlockEntity there = gate(nether, far);
        here.linkWith(level, there);
        helper.assertTrue(here.color() == StarColor.RED && there.color() == StarColor.GREEN, "Falsche Farben");
        Vec3 inside = here.step().add(0, 1, 0);
        // Der Testserver läuft schneller, als der Nether entsteht.
        nether.setChunkForced(far.getX() >> 4, far.getZ() >> 4, true);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(nether.isPositionEntityTicking(far), "Nether lädt noch")).thenExecuteAfter(5, () -> {
            // Die Testwelt bleibt zwischen zwei Läufen erhalten.
            nether.getEntitiesOfClass(ItemEntity.class, new AABB(far).inflate(8)).forEach(Entity::discard);
            ItemEntity diamond = new ItemEntity(level, inside.x, inside.y, inside.z, new ItemStack(Items.DIAMOND));
            level.addFreshEntity(diamond);
            var zombie = EntityType.ZOMBIE.create(level);
            zombie.setPos(inside);
            zombie.setNoAi(true);
            level.addFreshEntity(zombie);
        }).thenExecuteAfter(30, () -> {
            var arrived = nether.getEntitiesOfClass(Entity.class, new AABB(far).inflate(4), e -> !(e instanceof net.minecraft.world.entity.player.Player));
            helper.assertTrue(arrived.size() == 1 && arrived.getFirst() instanceof ItemEntity item && item.getItem().getCount() == 1, "Im Nether: " + arrived + ", hier: "
                    + level.getEntitiesOfClass(Entity.class, new AABB(helper.absolutePos(GATE)).inflate(4)));
            helper.assertTrue(arrived.getFirst().getZ() > far.getZ() + 1, "Nicht vor dem Tor");
            level.getEntitiesOfClass(net.minecraft.world.entity.monster.Zombie.class, new AABB(helper.absolutePos(GATE)).inflate(4)).forEach(Entity::discard);
            arrived.forEach(e -> e.setPos(there.step().add(0, 1, 0)));
        }).thenExecuteAfter(30, () -> {
            helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(GATE)).inflate(4)).size() == 1, "Nicht zurückgekommen");
            nether.setBlockAndUpdate(far, Blocks.AIR.defaultBlockState());
            helper.assertTrue(here.link() == null, "Noch verbunden, obwohl das andere Tor fort ist");
            helper.killAllEntities();
            helper.setBlock(GATE, Blocks.AIR);
            nether.setChunkForced(far.getX() >> 4, far.getZ() >> 4, false);
        }).thenSucceed();
    }

    @GameTest(batch = "gate2", template = "empty", timeoutTicks = 1200)
    public static void foxCarriesThroughGate(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerLevel nether = level.getServer().getLevel(Level.NETHER);
        floor(level, helper.absolutePos(new BlockPos(8, 2, 8)));
        BlockPos far = nether(nether, 2);
        BlockPos farChest = far.offset(4, 0, 4);
        nether.setBlockAndUpdate(farChest, Blocks.CHEST.defaultBlockState());
        ((ChestBlockEntity) nether.getBlockEntity(farChest)).setItem(0, new ItemStack(Items.IRON_INGOT, 40));
        helper.setBlock(LOOM, ModContent.LOOM.get());
        helper.setBlock(CHEST, Blocks.CHEST);
        ServerPlayer player = FakePlayerFactory.get(level, new GameProfile(new UUID(7, 9), "Fuchshirte"));
        LoomBlockEntity loom = helper.getBlockEntity(LOOM);
        loom.addLight(10_000);
        loom.pouch().add(BeastKind.FOX.color, 4);
        Beast fox = loom.beasts().call(BeastKind.FOX, player);
        helper.assertTrue(loom.beasts().show(nether, fox.id(), farChest, Direction.UP).equals("far_gate"), "Ohne Tor angenommen");
        GateBlockEntity here = gate(level, helper.absolutePos(GATE));
        here.linkWith(level, gate(nether, far));
        helper.runAtTickTime(5, () -> {
            String take = loom.beasts().show(nether, fox.id(), farChest, Direction.UP);
            helper.assertTrue(take.equals("fox.take"), take);
            loom.beasts().show(level, fox.id(), helper.absolutePos(CHEST), Direction.UP);
            helper.assertTrue(loom.beasts().show(level, fox.id(), helper.absolutePos(CHEST), Direction.UP).equals("fox.give"), "Kein Ziel");
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(count(level, helper.absolutePos(CHEST)) == 40, "Kiste: " + count(level, helper.absolutePos(CHEST)) + ", Fuchs " + fox.status() + " bei " + fox.position());
            helper.assertTrue(count(nether, farChest) == 0 && fox.cargo().isEmpty(), "Verdoppelt");
            helper.setBlock(LOOM, Blocks.AIR);
            helper.setBlock(GATE, Blocks.AIR);
        });
    }

    @GameTest(batch = "gate3", template = "empty")
    public static void lightFlowsLikeWater(GameTestHelper helper) {
        helper.setBlock(LOOM, ModContent.LOOM.get());
        LoomBlockEntity loom = helper.getBlockEntity(LOOM);
        loom.addLight(500);
        IFluidHandler tank = loom.lightTank();
        helper.assertTrue(tank.fill(new FluidStack(Fluids.WATER, 100), IFluidHandler.FluidAction.EXECUTE) == 0, "Nimmt Wasser");
        FluidStack out = tank.drain(300, IFluidHandler.FluidAction.EXECUTE);
        helper.assertTrue(out.getAmount() == 300 && loom.light() == 200, "Licht: " + loom.light());
        double gathered = loom.gathered();
        tank.fill(out, IFluidHandler.FluidAction.EXECUTE);
        helper.assertTrue(loom.light() == 500 && loom.gathered() == gathered, "Zurückgegossenes Licht zählt nicht als gesammelt");
        helper.setBlock(LOOM, Blocks.AIR);
        helper.succeed();
    }
}
