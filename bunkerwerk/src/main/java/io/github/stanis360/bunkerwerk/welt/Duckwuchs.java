package io.github.stanis360.bunkerwerk.welt;

import io.github.stanis360.bunkerwerk.Bunkerwerk;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.AzaleaBlock;
import net.minecraft.world.level.block.BambooSaplingBlock;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.PitcherCropBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Wer sich neben Setzlingen und Angebautem duckt, lässt es schneller wachsen. Es zählt jedes neue Ducken, gedrückt halten bringt nichts. */
@EventBusSubscriber(modid = Bunkerwerk.ID)
public final class Duckwuchs {
    private static final int WEIT = 3;
    /** So oft wirkt ein Ducken auf eine einzelne Pflanze. Ein Setzling braucht damit im Schnitt knapp zwanzig Mal. */
    private static final float CHANCE = 0.25f;
    /** Zuckerrohr, Kaktus und Netherwarze kennen kein Knochenmehl, sie bekommen stattdessen so viele Wachstumsschritte. */
    private static final int SCHRITTE = 8;
    /** Mindestabstand in Ticks, damit ein Klickprogramm nicht mehr schafft als ein Mensch. */
    private static final int ABSTAND = 3;

    private static final Map<ServerPlayer, Stand> STAND = new WeakHashMap<>();

    private record Stand(boolean geduckt, long zuletzt) {}

    private Duckwuchs() {}

    @SubscribeEvent
    static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p instanceof FakePlayer) {
            return;
        }
        boolean jetzt = p.isShiftKeyDown();
        Stand s = STAND.getOrDefault(p, new Stand(false, -ABSTAND));
        if (jetzt == s.geduckt) {
            return;
        }
        boolean wirkt = jetzt && !p.isSpectator() && p.tickCount - s.zuletzt >= ABSTAND;
        STAND.put(p, new Stand(jetzt, wirkt ? p.tickCount : s.zuletzt));
        if (wirkt) {
            ducken(p.serverLevel(), p.blockPosition());
        }
    }

    /** Ein Ducken an dieser Stelle: Alle Pflanzen ringsum haben eine Chance auf einen Schub. */
    public static void ducken(ServerLevel l, BlockPos mitte) {
        for (BlockPos p : BlockPos.betweenClosed(mitte.offset(-WEIT, -1, -WEIT), mitte.offset(WEIT, 2, WEIT))) {
            if (l.isLoaded(p) && l.random.nextFloat() < CHANCE && wachsen(l, p.immutable(), l.getBlockState(p))) {
                l.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, p, 5);
            }
        }
    }

    private static boolean wachsen(ServerLevel l, BlockPos p, BlockState s) {
        Block b = s.getBlock();
        if (b instanceof SugarCaneBlock || b instanceof CactusBlock || b instanceof NetherWartBlock) {
            // Beim Rohr wächst nur das oberste Stück, die unteren täten nichts
            if (!(b instanceof NetherWartBlock) && !l.isEmptyBlock(p.above())) {
                return false;
            }
            for (int i = 0; i < SCHRITTE && l.getBlockState(p).is(b); i++) {
                l.getBlockState(p).randomTick(l, p, l.random);
            }
            return true;
        }
        if (!(b instanceof BonemealableBlock k) || !angebaut(s) || !k.isValidBonemealTarget(l, p, s)) {
            return false;
        }
        if (k.isBonemealSuccess(l, l.random, p, s)) {
            k.performBonemeal(l, l.random, p, s);
        }
        return true;
    }

    /** Gras, Moos und Blumen bleiben, wie sie sind. */
    private static boolean angebaut(BlockState s) {
        Block b = s.getBlock();
        return b instanceof SaplingBlock || b instanceof AzaleaBlock || b instanceof CropBlock || b instanceof StemBlock || b instanceof CocoaBlock || b instanceof SweetBerryBushBlock
                || b instanceof PitcherCropBlock || b instanceof BambooSaplingBlock || b instanceof BambooStalkBlock || s.is(BlockTags.SAPLINGS) || s.is(BlockTags.CROPS);
    }
}
