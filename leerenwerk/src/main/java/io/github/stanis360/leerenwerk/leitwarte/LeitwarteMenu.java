package io.github.stanis360.leerenwerk.leitwarte;

import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.maschine.GrossMenu;
import io.github.stanis360.leerenwerk.net.Netz;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Menü ohne Fächer, am Bildschirm und auf dem Leittablett. */
public final class LeitwarteMenu extends GrossMenu {
    @Nullable
    private final Zentrale zentrale;
    @Nullable
    private final GlobalPos ort;
    private final boolean tablett;
    @Nullable
    private Stand gesendet;
    /** Nur im Client. */
    public Stand stand = Stand.LEER;
    /** Nur im Client: Sekunden seit der letzten Abfrage. */
    public int alter;

    public LeitwarteMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, null, null, false);
    }

    private LeitwarteMenu(int id, Inventory inv, @Nullable GlobalPos ort, @Nullable Zentrale zentrale, boolean tablett) {
        super(Leitwarten.MENUE.get(), id, inv, null, CompoundTag::new);
        this.ort = ort;
        this.zentrale = zentrale;
        this.tablett = tablett;
    }

    static void oeffnen(ServerPlayer p, LeitwarteBE be, boolean tablett) {
        Zentrale z = be.zentrale();
        z.offen(be.getLevel().getGameTime());
        be.messen();
        oeffnen(p, be.ort(), z, tablett);
    }

    /** Die Gegend der Leitwarte ist nicht geladen: nur der letzte Stand. */
    static void oeffnen(ServerPlayer p, GlobalPos ort, Zentrale z) {
        oeffnen(p, ort, z, true);
    }

    private static void oeffnen(ServerPlayer p, GlobalPos ort, Zentrale z, boolean tablett) {
        p.openMenu(new SimpleMenuProvider((id, inv, wer) -> new LeitwarteMenu(id, inv, ort, z, tablett), Component.translatable("block.leerenwerk.leitwarte")));
    }

    @Nullable
    private LeitwarteBE schirm() {
        ServerLevel level = ort == null || !(player instanceof ServerPlayer p) ? null : p.server.getLevel(ort.dimension());
        return level != null && level.isLoaded(ort.pos()) && level.getBlockEntity(ort.pos()) instanceof LeitwarteBE be && be.steuert() ? be : null;
    }

    @Override
    public boolean stillValid(Player p) {
        if (zentrale == null || ort == null) {
            return true;
        }
        if (tablett) {
            return p.getInventory().hasAnyMatching((ItemStack s) -> s.is(Register.item("leittablett")) && ort.equals(s.get(Leitwarten.ZIEL.get())));
        }
        LeitwarteBE be = schirm();
        // Ein großer Bildschirm ist weit breiter als der Arm lang ist.
        double weit = be == null ? 0 : 8 + be.breite() + be.hoehe();
        return be != null && p.level() == be.getLevel() && p.position().distanceToSqr(Vec3.atCenterOf(ort.pos())) < weit * weit;
    }

    @Override
    public void broadcastChanges() {
        if (!(player instanceof ServerPlayer p) || zentrale == null) {
            return;
        }
        long zeit = p.server.overworld().getGameTime();
        zentrale.offen(zeit);
        Stand s = zentrale.stand();
        int alt = (int) ((zeit - s.zeit()) / 20);
        if (s != gesendet || alt > 10 && zeit % 20 == 0) {
            gesendet = s;
            CompoundTag t = s.nbt(true);
            t.putInt("alter", alt);
            PacketDistributor.sendToPlayer(p, new Netz.Zustand(containerId, t));
        }
    }

    @Override
    public void zustand(CompoundTag t) {
        stand = Stand.lesen(t);
        alter = t.getInt("alter");
    }

    @Override
    public void aktion(ServerPlayer p, String was, String text, int wert) {
        LeitwarteBE be = schirm();
        if (was.equals("signal") && be != null) {
            be.signalart(wert);
        }
    }
}
