package io.github.stanis360.leerenwerk.leben;

import io.github.stanis360.leerenwerk.Leerenwerk;
import io.github.stanis360.leerenwerk.maschine.MaschinenBlock;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

/**
 * Sucht zweimal je Sekunde für jede Klangart die nächste laufende Maschine und lässt nur dort eine Schleife laufen.
 * Hundert Mühlen klingen darum wie eine, und die Zahl der Töne bleibt klein.
 */
final class Klangwelt {
    private static final int WEITE = 14;
    private static final int PAUSE = 10;
    /** So viele verschiedene Schleifen klingen höchstens zugleich, die nächsten zuerst. */
    private static final int ZUGLEICH = 6;
    /** Eine andere Maschine übernimmt erst, wenn sie um so viel näher ist. Sonst springt der Ton beim Gehen hin und her. */
    private static final double TREUE = 2;

    private static final class Schleife extends AbstractTickableSoundInstance {
        private final BlockPos ort;
        private float laut;
        private boolean leiser;

        Schleife(Klangart art, BlockPos ort) {
            super(Leben.SCHLEIFEN.get(art).get(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
            this.ort = ort;
            x = ort.getX() + 0.5;
            y = ort.getY() + 0.5;
            z = ort.getZ() + 0.5;
            looping = true;
            delay = 0;
            volume = 0;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            // In etwa einer Sekunde ein- und ausblenden
            laut = leiser ? laut - 0.05f : Math.min(1, laut + 0.04f);
            volume = Math.max(0, laut) * Einstellungen.lautstaerke();
            if (leiser && laut <= 0) {
                stop();
            }
        }
    }

    private record Fund(Klangart art, BlockPos ort, double abstand) {}

    private static final Map<Klangart, Schleife> LAEUFT = new EnumMap<>(Klangart.class);
    private static Object welt;
    private static int zaehler;
    private static long letztesFertig;

    private Klangwelt() {}

    static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != welt) {
            welt = mc.level;
            LAEUFT.values().forEach(s -> s.leiser = true);
            LAEUFT.clear();
        }
        if (mc.level == null || mc.player == null || mc.isPaused() || ++zaehler % PAUSE != 0) {
            return;
        }
        Map<Klangart, Fund> naechste = new EnumMap<>(Klangart.class);
        if (Einstellungen.lautstaerke() > 0) {
            suchen(mc, naechste);
        }
        List<Fund> auswahl = new ArrayList<>(naechste.values());
        auswahl.sort((a, b) -> Double.compare(a.abstand, b.abstand));
        Map<Klangart, Fund> soll = new EnumMap<>(Klangart.class);
        auswahl.stream().limit(ZUGLEICH).forEach(f -> soll.put(f.art, f));
        for (Klangart k : Klangart.values()) {
            Fund f = soll.get(k);
            Schleife s = LAEUFT.get(k);
            if (s != null && (f == null || !f.ort.equals(s.ort) || !mc.getSoundManager().isActive(s))) {
                s.leiser = true;
                LAEUFT.remove(k);
                s = null;
            }
            if (f != null && s == null) {
                s = new Schleife(k, f.ort);
                LAEUFT.put(k, s);
                mc.getSoundManager().play(s);
            }
        }
    }

    /** Geht nur die Block-Entitäten der nächsten neun Chunks durch. */
    private static void suchen(Minecraft mc, Map<Klangart, Fund> naechste) {
        Vec3 ohr = mc.gameRenderer.getMainCamera().getPosition();
        int cx = (int) Math.floor(ohr.x) >> 4;
        int cz = (int) Math.floor(ohr.z) >> 4;
        for (int i = 0; i < 9; i++) {
            LevelChunk c = mc.level.getChunkSource().getChunk(cx - 1 + i % 3, cz - 1 + i / 3, false);
            if (c == null) {
                continue;
            }
            for (Map.Entry<BlockPos, BlockEntity> e : c.getBlockEntities().entrySet()) {
                double d = ohr.distanceToSqr(Vec3.atCenterOf(e.getKey()));
                if (d > WEITE * WEITE) {
                    continue;
                }
                BlockState b = e.getValue().getBlockState();
                Klangart k = b.hasProperty(MaschinenBlock.AKTIV) && b.getValue(MaschinenBlock.AKTIV) ? Klangart.von(b.getBlock()) : null;
                if (k != null) {
                    Schleife s = LAEUFT.get(k);
                    double abstand = Math.sqrt(d) - (s != null && s.ort.equals(e.getKey()) ? TREUE : 0);
                    Fund bisher = naechste.get(k);
                    if (bisher == null || abstand < bisher.abstand) {
                        naechste.put(k, new Fund(k, e.getKey().immutable(), abstand));
                    }
                }
            }
        }
    }

    /** Die kurzen Töne kommen vom Server. Hier greifen die eigene Lautstärke und eine Bremse, damit es nie dauernd klingelt. */
    static void spielen(PlaySoundEvent e) {
        SoundInstance s = e.getSound();
        if (s == null || !s.getLocation().getNamespace().equals(Leerenwerk.ID) || s instanceof AbstractTickableSoundInstance) {
            return;
        }
        float laut = Einstellungen.lautstaerke();
        if (e.getName().equals("fertig")) {
            long jetzt = net.minecraft.Util.getMillis();
            if (!Einstellungen.FERTIGTON.get() || jetzt - letztesFertig < 1500) {
                e.setSound(null);
                return;
            }
            letztesFertig = jetzt;
        }
        // Lautstärke und Tonhöhe stehen erst fest, wenn der Ton aufgelöst ist. Alle kurzen Töne spielen darum mit fester Höhe.
        e.setSound(laut <= 0 ? null : new SimpleSoundInstance(s.getLocation(), s.getSource(), laut, e.getName().equals("blitz") ? 0.9f + 0.2f * (float) Math.random() : 1, SoundInstance.createUnseededRandom(), false, 0,
                s.getAttenuation(), s.getX(), s.getY(), s.getZ(), s.isRelative()));
    }
}
