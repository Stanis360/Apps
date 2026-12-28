package io.github.stanis360.bunkerwerk.welt;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

/** Zugang für die GameTests: baut einen Bunker an einem anderen Ort und fragt nach Maßen und Sperren. */
public final class Bauprobe {
    private Bauprobe() {}

    /** Die Testwelt bleibt zwischen zwei Läufen liegen, darum beginnt der Fortschritt hier von vorn. */
    public static void bauen(ServerLevel l, BlockPos u) {
        Fortschritt.von(l.getServer()).zuruecksetzen();
        Bunker.umbauVergessen();
        Bunkerbau.bauen(l, u);
        Fortschritt.von(l.getServer()).ursprung = u;
    }

    public static void vergessen(MinecraftServer s) {
        Fortschritt.von(s).ursprung = null;
    }

    public static BoundingBox kasten(BlockPos u, String raum) {
        return raum.equals("tor") ? Bunker.torraum(u) : Bunker.kasten(u, raum);
    }

    public static BlockPos tuer(BlockPos u, String halle) {
        Bunker.Lage l = Bunker.LAGE.get(halle);
        return u.offset(l.ost() ? 5 : -5, 5, l.platz() * Bunker.HALLE + 11);
    }

    public static BlockPos tor(BlockPos u) {
        return u.offset(0, 10, Bunker.TOR_Z);
    }

    @Nullable
    public static String gesperrt(MinecraftServer s, BlockPos p) {
        return Bunker.gesperrt(Fortschritt.von(s), p);
    }

    public static BlockPos einstieg(BlockPos u) {
        return u.offset(Bunkerbau.EINSTIEG);
    }
}
