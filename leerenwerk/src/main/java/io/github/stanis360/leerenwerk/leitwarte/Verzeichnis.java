package io.github.stanis360.leerenwerk.leitwarte;

import io.github.stanis360.leerenwerk.Leerenwerk;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** Alle geladenen Maschinen und Anlagen. So muss niemand die Welt nach ihnen absuchen. */
@EventBusSubscriber(modid = Leerenwerk.ID)
public final class Verzeichnis {
    private static final Map<Level, Set<Meldend>> ALLE = new IdentityHashMap<>();

    private Verzeichnis() {}

    public static <T extends BlockEntity & Meldend> void eintragen(T be) {
        if (be.getLevel() != null && !be.getLevel().isClientSide && !be.isRemoved()) {
            ALLE.computeIfAbsent(be.getLevel(), l -> new ReferenceOpenHashSet<>()).add(be);
        }
    }

    public static <T extends BlockEntity & Meldend> void austragen(T be) {
        Set<Meldend> hier = ALLE.get(be.getLevel());
        if (hier != null) {
            hier.remove(be);
        }
    }

    static void jede(BiConsumer<BlockEntity, Meldend> was) {
        ALLE.values().forEach(l -> l.forEach(m -> was.accept((BlockEntity) m, m)));
    }

    public static boolean kennt(BlockEntity be) {
        Set<Meldend> hier = ALLE.get(be.getLevel());
        return hier != null && be instanceof Meldend m && hier.contains(m);
    }

    @SubscribeEvent
    static void entladen(LevelEvent.Unload e) {
        ALLE.remove(e.getLevel());
    }

    @SubscribeEvent
    static void ende(ServerStoppedEvent e) {
        ALLE.clear();
        Zentrale.alleVergessen();
    }
}
