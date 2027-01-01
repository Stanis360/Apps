package io.github.stanis360.bunkerwerk.welt;

import io.github.stanis360.bunkerwerk.Bunkerwerk;
import io.github.stanis360.bunkerwerk.Inhalt;
import io.github.stanis360.bunkerwerk.Register;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CopperBulbBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

/**
 * Wo im Bunker was liegt, was gesperrt ist und was beim Öffnen passiert. Alle Maße gelten ab dem Ursprung: Anfang des Gangs, Mitte, Bodenhöhe.
 * Der Gang läuft nach Süden (z wächst), Hallen liegen im Osten (x wächst) und Westen.
 */
public final class Bunker {
    /** Eine Halle mit Wänden ist 23 breit und tief, innen 19. */
    static final int HALLE = 23;
    static final int GANG = 5 * HALLE;
    static final int TOR_Z = GANG + 14;
    public static final BlockPos ORT = new BlockPos(0, 40, 0);

    /** Seite und Platz am Gang. */
    record Lage(boolean ost, int platz) {}

    static final Map<String, Lage> LAGE = Map.of("zerlegen", new Lage(false, 0), "schmelzen", new Lage(false, 1), "mechanik", new Lage(true, 1), "chemie", new Lage(false, 2),
            "leben", new Lage(true, 2), "baustoffe", new Lage(false, 3), "recycling", new Lage(true, 3), "elektronik", new Lage(false, 4), "hochtechnik", new Lage(true, 4));

    private Bunker() {}

    static BoundingBox kasten(BlockPos u, String halle) {
        Lage l = LAGE.get(halle);
        int z = l.platz * HALLE;
        return l.ost ? new BoundingBox(5, -1, z, 27, 10, z + 22).moved(u.getX(), u.getY(), u.getZ()) : new BoundingBox(-27, -1, z, -5, 10, z + 22).moved(u.getX(), u.getY(), u.getZ());
    }

    static BoundingBox torraum(BlockPos u) {
        return new BoundingBox(-17, -1, TOR_Z, 17, 15, TOR_Z + 24).moved(u.getX(), u.getY(), u.getZ());
    }

    /** Wo man vor der verschlossenen Tür steht. */
    static BlockPos vorDerTuer(BlockPos u, String halle) {
        Lage l = LAGE.get(halle);
        return u.offset(l.ost ? 2 : -2, 1, l.platz * HALLE + 11);
    }

    /** Name der gesperrten Halle, „tor“ für den Raum dahinter, sonst null. */
    @Nullable
    static String gesperrt(Fortschritt f, BlockPos p) {
        BlockPos u = f.ursprung();
        if (u == null) {
            return null;
        }
        for (Inhalt.Halle h : Inhalt.HALLEN) {
            if (!f.offen(h.id()) && LAGE.containsKey(h.id()) && kasten(u, h.id()).isInside(p)) {
                return h.id();
            }
        }
        return !f.torOffen() && torraum(u).isInside(p) ? "tor" : null;
    }

    static BlockPos davor(BlockPos u, String raum) {
        return raum.equals("tor") ? u.offset(0, 1, TOR_Z - 4) : vorDerTuer(u, raum);
    }

    // ------------------------------------------------------------ Öffnen

    public static void halleOeffnen(MinecraftServer s, String halle) {
        Fortschritt f = Fortschritt.von(s);
        if (!f.merkeOffen(halle)) {
            return;
        }
        Component name = Component.translatable("halle.bunkerwerk." + halle).withColor(Inhalt.halle(halle).farbe());
        sagen(s, Component.translatable("text.bunkerwerk.halle.offen", name));
        titel(s, name, Component.translatable("text.bunkerwerk.halle.offen.titel"));
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            p.playNotifySound(SoundEvents.VAULT_OPEN_SHUTTER, SoundSource.MASTER, 1, 0.6f);
            auszeichnen(p, "halle_" + halle);
        }
        if (f.ursprung() != null) {
            umbauen(s.overworld(), kasten(f.ursprung(), halle), halle, LAGE.get(halle).ost ? 1 : -1, 0);
        }
    }

    public static void torOeffnen(MinecraftServer s) {
        Fortschritt f = Fortschritt.von(s);
        if (!f.merkeTor()) {
            return;
        }
        titel(s, Component.translatable("text.bunkerwerk.tor.offen.titel").withColor(0x4FD8FF), Component.translatable("text.bunkerwerk.tor.offen.unter"));
        sagen(s, Component.translatable("text.bunkerwerk.tor.offen"));
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            p.playNotifySound(SoundEvents.END_PORTAL_SPAWN, SoundSource.MASTER, 0.6f, 0.6f);
            auszeichnen(p, "tor");
        }
        if (f.ursprung() != null) {
            umbauen(s.overworld(), torraum(f.ursprung()), "tor", 0, 1);
        }
    }

    static void sagen(MinecraftServer s, Component c) {
        s.getPlayerList().broadcastSystemMessage(c, false);
    }

    private static void titel(MinecraftServer s, Component gross, Component klein) {
        s.getPlayerList().broadcastAll(new ClientboundSetSubtitleTextPacket(klein));
        s.getPlayerList().broadcastAll(new ClientboundSetTitleTextPacket(gross));
    }

    static void auszeichnen(ServerPlayer p, String was) {
        AdvancementHolder a = p.server.getAdvancements().get(Bunkerwerk.id(was));
        if (a != null) {
            p.getAdvancements().getOrStartProgress(a).getRemainingCriteria().forEach(k -> p.getAdvancements().award(a, k));
        }
    }

    /** Was schon erreicht ist, auch für Spieler, die später dazukommen. */
    static void nachholen(ServerPlayer p) {
        Fortschritt f = Fortschritt.von(p.server);
        auszeichnen(p, "start");
        f.offeneHallen().forEach(h -> auszeichnen(p, "halle_" + h));
        if (f.torOffen()) {
            auszeichnen(p, "tor");
        }
    }

    // ------------------------------------------------------------ Umbau: Panzerbeton wird Werkbeton, die Lichter gehen an

    /** Eine Scheibe des Umbaus. Der Umbau läuft als Welle von der Tür nach hinten. */
    private record Scheibe(ServerLevel l, BoundingBox teil, String raum, boolean letzte) {}

    private static final Queue<Scheibe> UMBAU = new ArrayDeque<>();

    static void umbauen(ServerLevel l, BoundingBox k, String raum, int dx, int dz) {
        List<Scheibe> s = new ArrayList<>();
        if (dx != 0) {
            for (int x = k.minX(); x <= k.maxX(); x++) {
                s.add(new Scheibe(l, new BoundingBox(x, k.minY(), k.minZ(), x, k.maxY(), k.maxZ()), raum, x == (dx > 0 ? k.maxX() : k.minX())));
            }
        } else {
            for (int z = k.minZ(); z <= k.maxZ(); z++) {
                s.add(new Scheibe(l, new BoundingBox(k.minX(), k.minY(), z, k.maxX(), k.maxY(), z), raum, z == k.maxZ()));
            }
        }
        if (dx < 0 || dz < 0) {
            java.util.Collections.reverse(s);
        }
        UMBAU.addAll(s);
    }

    static void umbauVergessen() {
        UMBAU.clear();
    }

    /** Nach einem Neustart mitten im Umbau: von vorn, Fertiges bleibt dabei unberührt. */
    static void umbauFortsetzen(MinecraftServer s) {
        UMBAU.clear();
        Fortschritt f = Fortschritt.von(s);
        if (f.ursprung() == null) {
            return;
        }
        for (Inhalt.Halle h : Inhalt.HALLEN) {
            if (f.offen(h.id()) && !f.umgebaut.contains(h.id())) {
                umbauen(s.overworld(), kasten(f.ursprung(), h.id()), h.id(), LAGE.get(h.id()).ost ? 1 : -1, 0);
            }
        }
        if (f.torOffen() && !f.umgebaut.contains("tor")) {
            umbauen(s.overworld(), torraum(f.ursprung()), "tor", 0, 1);
        }
    }

    static void umbauTick(MinecraftServer s) {
        if (UMBAU.isEmpty() || s.getTickCount() % 3 != 0) {
            return;
        }
        Scheibe a = UMBAU.poll();
        BlockState beton = Register.BLOCK.get("werkbeton").get().defaultBlockState();
        BlockState glas = Register.BLOCK.get("werkglas_gerahmt").get().defaultBlockState();
        int lichter = 0;
        BlockPos klang = null;
        for (BlockPos p : BlockPos.betweenClosed(a.teil.minX(), a.teil.minY(), a.teil.minZ(), a.teil.maxX(), a.teil.maxY(), a.teil.maxZ())) {
            BlockState b = a.l.getBlockState(p);
            if (b.is(WeltRegister.PANZERBETON.get())) {
                a.l.setBlock(p, b.getValue(PanzerbetonBlock.STREIFEN) == 0 || p.getY() > a.teil.minY() + 2 ? beton : Hallenbau.streifen(Inhalt.HALLEN.get(b.getValue(PanzerbetonBlock.STREIFEN) - 1).farbe()), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            } else if (b.is(WeltRegister.PANZERGLAS.get())) {
                a.l.setBlock(p, glas, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            } else if (b.is(Blocks.WAXED_COPPER_BULB) && !b.getValue(CopperBulbBlock.LIT)) {
                a.l.setBlock(p, b.setValue(CopperBulbBlock.LIT, true), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                lichter++;
                klang = p.immutable();
            }
        }
        if (lichter > 0) {
            a.l.playSound(null, klang, SoundEvents.COPPER_BULB_TURN_ON, SoundSource.BLOCKS, 2, 0.6f);
        }
        // Die Lampen an der Tür hängen im Gang vor der Wand
        BoundingBox k = a.teil.inflatedBy(1);
        for (BlockPos p : BlockPos.betweenClosed(k.minX(), k.minY(), k.minZ(), k.maxX(), k.maxY(), k.maxZ())) {
            BlockState b = a.l.getBlockState(p);
            if (b.is(WeltRegister.LAMPE.get()) && !b.getValue(HallenlampeBlock.OFFEN) && a.teil.isInside(p.relative(b.getValue(HallenlampeBlock.SEITE).getOpposite()))) {
                a.l.setBlock(p, b.setValue(HallenlampeBlock.OFFEN, true), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
        if (a.letzte) {
            Fortschritt f = Fortschritt.von(s);
            f.umgebaut.add(a.raum);
            f.setDirty();
        }
    }
}
