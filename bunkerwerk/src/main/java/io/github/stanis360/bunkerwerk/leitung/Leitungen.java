package io.github.stanis360.bunkerwerk.leitung;

import io.github.stanis360.bunkerwerk.Bunkerwerk;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jetbrains.annotations.Nullable;

/** Alle Leitungen einer Welt. Zusammenhängende Rohre bilden ein {@link LeitungsNetz}. Ändert sich eins, wird sein Netz im nächsten Tick neu gesucht, sonst kostet kein Rohr etwas. */
@EventBusSubscriber(modid = Bunkerwerk.ID)
public final class Leitungen {
    private static final Map<ServerLevel, Leitungen> WELTEN = new HashMap<>();
    private final Map<BlockPos, LeitungBE> rohre = new HashMap<>();
    private final Map<BlockPos, LeitungsNetz> zugehoerig = new HashMap<>();
    private final Set<LeitungsNetz> netze = new LinkedHashSet<>();
    private final Set<BlockPos> offen = new LinkedHashSet<>();

    private Leitungen() {}

    private static Leitungen von(LeitungBE be) {
        return WELTEN.computeIfAbsent((ServerLevel) be.getLevel(), l -> new Leitungen());
    }

    static void dazu(LeitungBE be) {
        Leitungen w = von(be);
        w.rohre.put(be.getBlockPos(), be);
        w.offen.add(be.getBlockPos());
    }

    static void weg(LeitungBE be) {
        Leitungen w = WELTEN.get((ServerLevel) be.getLevel());
        if (w != null && w.rohre.remove(be.getBlockPos(), be)) {
            w.aufloesen(be.getBlockPos());
            w.offen.remove(be.getBlockPos());
        }
    }

    static void geaendert(LeitungBE be) {
        Leitungen w = von(be);
        w.aufloesen(be.getBlockPos());
        if (w.rohre.containsKey(be.getBlockPos())) {
            w.offen.add(be.getBlockPos());
        }
    }

    @Nullable
    public static LeitungsNetz netz(LeitungBE be) {
        return von(be).zugehoerig.get(be.getBlockPos());
    }

    private void aufloesen(BlockPos p) {
        LeitungsNetz n = zugehoerig.get(p);
        if (n != null) {
            netze.remove(n);
            for (LeitungBE b : n.rohre) {
                zugehoerig.remove(b.getBlockPos());
                if (rohre.containsKey(b.getBlockPos())) {
                    offen.add(b.getBlockPos());
                }
            }
        }
    }

    private void suchen(ServerLevel l) {
        while (!offen.isEmpty()) {
            BlockPos start = offen.iterator().next();
            Set<BlockPos> da = new HashSet<>();
            List<LeitungBE> teile = new ArrayList<>();
            Deque<BlockPos> weiter = new ArrayDeque<>(List.of(start));
            da.add(start);
            while (!weiter.isEmpty()) {
                BlockPos p = weiter.poll();
                offen.remove(p);
                LeitungBE be = rohre.get(p);
                if (be == null) {
                    continue;
                }
                if (zugehoerig.containsKey(p)) {
                    aufloesen(p);
                    offen.remove(p);
                }
                LeitungBlock.anpassen(l, be);
                teile.add(be);
                for (Direction d : Direction.values()) {
                    BlockPos n = p.relative(d);
                    if (rohre.containsKey(n) && LeitungBlock.arm(l, be, d) == LeitungBlock.Arm.ROHR && da.add(n)) {
                        weiter.add(n);
                    }
                }
            }
            if (!teile.isEmpty()) {
                LeitungsNetz n = new LeitungsNetz(l, teile);
                netze.add(n);
                teile.forEach(b -> zugehoerig.put(b.getBlockPos(), n));
            }
        }
    }

    @SubscribeEvent
    static void schliessen(LevelEvent.Unload e) {
        if (e.getLevel() instanceof ServerLevel l) {
            WELTEN.remove(l);
        }
    }

    @SubscribeEvent
    static void tick(LevelTickEvent.Post e) {
        if (e.getLevel() instanceof ServerLevel l) {
            Leitungen w = WELTEN.get(l);
            if (w != null) {
                w.suchen(l);
                List.copyOf(w.netze).forEach(LeitungsNetz::tick);
            }
        }
    }
}
