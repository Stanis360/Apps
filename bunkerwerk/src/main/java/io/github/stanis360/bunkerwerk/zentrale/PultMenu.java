package io.github.stanis360.bunkerwerk.zentrale;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import io.github.stanis360.bunkerwerk.net.WerksMenu;
import io.github.stanis360.bunkerwerk.me.WerksBE;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Das Menü des Kommandopults. Der Server schickt nur, was der offene Reiter braucht, und von langen Listen nur die geänderten Zeilen. Das Inventar ist bloß zum
 * Aussuchen da, bewegen lässt sich hier nichts.
 */
public final class PultMenu extends AbstractContainerMenu {
    public static final int BREITE = 380;
    public static final int HOEHE = 240;
    public static final int INVENTAR_X = 9;
    public static final int INVENTAR_Y = 159;
    public static final int UEBERSICHT = 0;
    public static final int MASCHINEN = 1;
    public static final int VORRAT = 2;
    public static final int HALLEN = 3;
    public static final int ALARM = 4;

    public final BlockPos pos;
    @Nullable
    private final KommandopultBE be;
    private final Player spieler;
    /** Auf dem Client vom Bildschirm gesetzt, auf dem Server vom Paket. */
    public int reiter;
    private int takt;
    private CompoundTag gesendet = new CompoundTag();
    private final Map<String, Map<String, CompoundTag>> zeilen = new HashMap<>();
    /** Sorten in Schriftform. Tausende davon alle zwei Sekunden neu zu schreiben hält den Server auf. */
    private final Map<AEKey, CompoundTag> marken = new HashMap<>();
    private final Map<AEKey, String> namen = new HashMap<>();

    /** Letzter Stand auf dem Client, und die Zeilen von „geraete“ und „lager“ nach Schlüssel. */
    public CompoundTag daten = new CompoundTag();
    public final Map<String, Map<String, CompoundTag>> listen = new HashMap<>();
    /** Zählt hoch, wenn sich an den Listen etwas geändert hat. */
    public int stand;

    public PultMenu(int id, Inventory inv, RegistryFriendlyByteBuf b) {
        this(id, inv, null, b.readBlockPos());
    }

    private PultMenu(int id, Inventory inv, @Nullable KommandopultBE be, BlockPos pos) {
        super(ZentralenRegister.PULT_MENU, id);
        this.be = be;
        this.pos = pos;
        this.spieler = inv.player;
        for (int i = 0; i < 36; i++) {
            addSlot(new Slot(inv, (i + 9) % 36, INVENTAR_X + i % 9 * 18, INVENTAR_Y + i / 9 * 18 + (i >= 27 ? 4 : 0)) {
                @Override
                public boolean isActive() {
                    return reiter == VORRAT;
                }
            });
        }
    }

    public static void oeffnen(ServerPlayer p, KommandopultBE be) {
        p.openMenu(new SimpleMenuProvider((id, inv, q) -> new PultMenu(id, inv, be, be.getBlockPos()), be.name()), b -> b.writeBlockPos(be.getBlockPos()));
    }

    @Override
    public boolean stillValid(Player p) {
        return be == null || !be.isRemoved() && p.canInteractWithBlock(pos, 4);
    }

    @Override
    public ItemStack quickMoveStack(Player p, int i) {
        return ItemStack.EMPTY;
    }

    @Override
    public void clicked(int fach, int knopf, ClickType art, Player p) {}

    // ------------------------------------------------------------ Server zum Spieler

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (be != null && spieler instanceof ServerPlayer p && takt++ % 10 == 0) {
            CompoundTag t = daten(p);
            if (!t.equals(gesendet)) {
                // Zeilen stehen nur drin, wenn sie neu sind, darum ist der Vergleich mit dem letzten Paket richtig
                gesendet = t;
                PacketDistributor.sendToPlayer(p, new PultNetz.Lage(containerId, t));
            }
        }
    }

    private CompoundTag daten(ServerPlayer p) {
        CompoundTag t = new CompoundTag();
        HolderLookup.Provider r = p.registryAccess();
        Lagebild b = Lagebild.von(be);
        t.putInt("reiter", reiter);
        if (b != null) {
            b.kopf(t);
        }
        switch (reiter) {
            case UEBERSICHT -> {
                if (b != null) {
                    b.verlauf(t);
                    t.put("liste", b.stoerungen(r, 20));
                    t.put("auftraege", b.auftraege(r, 8));
                }
            }
            case MASCHINEN -> {
                Map<String, CompoundTag> l = new LinkedHashMap<>();
                if (b != null) {
                    b.geraete().forEach(g -> l.put(Lagebild.schluessel(Lagebild.ort(g)), geraet(g, r)));
                }
                neues(t, "geraete", l);
            }
            case VORRAT -> {
                ListTag l = new ListTag();
                Set<AEKey> da = new HashSet<>();
                for (KommandopultBE k : be.pulte()) {
                    k.vorrat.zeigen(r).forEach(e -> {
                        if (da.add(AEKey.fromTagGeneric(r, ((CompoundTag) e).getCompound("was")))) {
                            l.add(e);
                        }
                    });
                }
                t.put("vorrat", l);
                t.putInt("cpus", b == null ? 0 : b.netz().getCraftingService().getCpus().size());
                if (takt % 40 == 1 || !zeilen.containsKey("lager")) {
                    neues(t, "lager", b == null ? Map.of() : lager(b, r));
                }
            }
            case HALLEN -> {
                if (b != null) {
                    t.put("hallen", b.hallen(p.server, t, true));
                    ListTag l = new ListTag();
                    be.pulte().forEach(k -> k.vorrat.zeigen(r).stream().filter(e -> ((CompoundTag) e).getBoolean("einmal")).forEach(l::add));
                    t.put("vorrat", l);
                }
            }
            case ALARM -> {
                if (b != null) {
                    t.put("protokoll", b.protokoll(r));
                }
                t.putBoolean("chat", be.pulte().stream().anyMatch(k -> k.meldungImChat.contains(p.getUUID())));
                t.putBoolean("ton", be.pulte().stream().anyMatch(k -> k.meldungMitTon.contains(p.getUUID())));
            }
            default -> {}
        }
        return t;
    }

    private CompoundTag geraet(WerksBE g, HolderLookup.Provider r) {
        CompoundTag t = new CompoundTag();
        t.putInt("b", BuiltInRegistries.ITEM.getId(g.getBlockState().getBlock().asItem()));
        t.putString("h", Lagebild.gruppe(g));
        t.putInt("s", g.stufe());
        t.putInt("z", g.zustand().ordinal());
        // In Zwanzigsteln, damit nicht jede Zeile jedes Mal neu ist
        t.putInt("f", (int) Math.round(g.fortschritt() * 20));
        t.putString("m", Component.Serializer.toJson(g.meldung(), r));
        t.putBoolean("e", g.eingeschaltet());
        t.putLong("l", g.leistung());
        return t;
    }

    private Map<String, CompoundTag> lager(Lagebild b, HolderLookup.Provider r) {
        Map<String, CompoundTag> l = new LinkedHashMap<>();
        var bestand = b.netz().getStorageService().getCachedInventory();
        var her = b.netz().getCraftingService().getCraftables(k -> k instanceof AEItemKey || k instanceof AEFluidKey);
        Set<AEKey> alle = new HashSet<>(bestand.keySet());
        alle.addAll(her);
        for (AEKey k : alle) {
            if (l.size() >= 4000) {
                break;
            }
            CompoundTag t = new CompoundTag();
            CompoundTag w = marken.computeIfAbsent(k, x -> x.toTagGeneric(r));
            t.put("w", w);
            t.putLong("n", bestand.get(k));
            t.putBoolean("her", her.contains(k));
            l.put(namen.computeIfAbsent(k, x -> w.toString()), t);
        }
        return l;
    }

    private void neues(CompoundTag t, String name, Map<String, CompoundTag> jetzt) {
        Map<String, CompoundTag> alt = zeilen.computeIfAbsent(name, k -> new HashMap<>());
        CompoundTag neu = new CompoundTag();
        jetzt.forEach((k, v) -> {
            if (!v.equals(alt.get(k))) {
                neu.put(k, v);
            }
        });
        ListTag weg = new ListTag();
        alt.keySet().stream().filter(k -> !jetzt.containsKey(k)).forEach(k -> weg.add(StringTag.valueOf(k)));
        if (alt.isEmpty()) {
            t.putBoolean(name + "_alles", true);
        }
        zeilen.put(name, new HashMap<>(jetzt));
        if (!neu.isEmpty()) {
            t.put(name, neu);
        }
        if (!weg.isEmpty()) {
            t.put(name + "_weg", weg);
        }
    }

    // ------------------------------------------------------------ Auf dem Client

    void empfangen(CompoundTag t) {
        for (String name : List.of("geraete", "lager")) {
            Map<String, CompoundTag> l = listen.computeIfAbsent(name, k -> new HashMap<>());
            if (t.getBoolean(name + "_alles")) {
                l.clear();
                stand++;
            }
            if (t.contains(name) || t.contains(name + "_weg")) {
                CompoundTag neu = t.getCompound(name);
                neu.getAllKeys().forEach(k -> l.put(k, neu.getCompound(k)));
                t.getList(name + "_weg", Tag.TAG_STRING).forEach(k -> l.remove(k.getAsString()));
                stand++;
            }
        }
        daten = t;
    }

    // ------------------------------------------------------------ Spieler zum Server

    void befehl(ServerPlayer p, String was, CompoundTag t) {
        switch (was) {
            case "reiter" -> {
                reiter = Math.clamp(t.getInt("n"), 0, ALARM);
                zeilen.clear();
            }
            case "oeffnen" -> {
                WerksBE g = geraet(t.getString("k"));
                if (g != null) {
                    WerksMenu.oeffnen(p, g, true);
                    return;
                }
            }
            case "ein" -> {
                WerksBE g = geraet(t.getString("k"));
                if (g != null) {
                    g.einschalten(!g.eingeschaltet());
                }
            }
            case "halle" -> geraete().stream().filter(g -> t.getString("h").equals(Lagebild.gruppe(g))).forEach(g -> g.einschalten(t.getBoolean("an")));
            case "vorrat" -> {
                AEKey k = AEKey.fromTagGeneric(p.registryAccess(), t.getCompound("was"));
                if (k != null) {
                    be.vorratSetzen(k, Math.clamp(t.getLong("soll"), 0, 1_000_000_000_000L), false);
                }
            }
            case "bestellen" -> bestellen(p, t.getString("h"));
            case "chat", "ton" -> {
                boolean an = t.getBoolean("an");
                UUID u = p.getUUID();
                for (KommandopultBE k : be.pulte()) {
                    Set<UUID> s = was.equals("chat") ? k.meldungImChat : k.meldungMitTon;
                    if (an ? s.add(u) : s.remove(u)) {
                        k.setChanged();
                    }
                }
            }
            default -> {}
        }
        takt = 0;
    }

    private List<WerksBE> geraete() {
        Lagebild b = Lagebild.von(be);
        return b == null ? List.of() : new ArrayList<>(b.geraete());
    }

    @Nullable
    private WerksBE geraet(String schluessel) {
        return geraete().stream().filter(g -> !g.isRemoved() && Lagebild.schluessel(Lagebild.ort(g)).equals(schluessel)).findFirst().orElse(null);
    }

    /** Bestellt alles, was einer Tür fehlt und noch nicht im Lager liegt. */
    private void bestellen(ServerPlayer p, String halle) {
        Lagebild b = Lagebild.von(be);
        if (b == null) {
            return;
        }
        io.github.stanis360.bunkerwerk.welt.Fortschritt.von(p.server).fehlt(halle).forEach((id, n) -> {
            AEItemKey k = AEItemKey.of(BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(id)));
            if (k != null && b.netz().getCraftingService().isCraftable(k) && b.netz().getStorageService().getCachedInventory().get(k) < n) {
                be.vorratSetzen(k, n, true);
            }
        });
    }
}
