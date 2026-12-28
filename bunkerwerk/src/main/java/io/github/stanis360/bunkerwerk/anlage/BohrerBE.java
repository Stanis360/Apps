package io.github.stanis360.bunkerwerk.anlage;

import io.github.stanis360.bunkerwerk.Inhalt;
import io.github.stanis360.bunkerwerk.me.Zustand;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;

/**
 * Der Tunnelbohrer. Der Tunnel ist nur gedacht, die Welt bleibt ganz: gezählt wird seine Länge. Sie entscheidet, welche Schichten offen sind.
 * Vorn gräbt er weiter, in einer früheren Schicht holt er gezielt deren Funde, dann wächst der Tunnel nicht.
 */
public final class BohrerBE extends FoerderBE {
    /** Ein Block Tunnel dauert auf Stufe 1 so lange, jede Stufe halbiert es. */
    private static final int TICKS_JE_BLOCK = 300;
    private double tunnel;
    /** -1 heißt ganz vorn. */
    private int schicht = -1;
    private boolean stein = true;

    public BohrerBE(BlockPos pos, BlockState state) {
        super(pos, state, 40);
    }

    public int laenge() {
        return (int) tunnel;
    }

    /** Die tiefste erreichte Schicht. */
    public int offen() {
        int n = 0;
        while (n + 1 < Inhalt.BOHRER.size() && Inhalt.BOHRER.get(n + 1).ab() <= tunnel) {
            n++;
        }
        return n;
    }

    public int schicht() {
        return schicht < 0 ? offen() : Math.min(schicht, offen());
    }

    @Override
    public List<Inhalt.Fund> funde() {
        return Inhalt.BOHRER.get(schicht()).funde();
    }

    /** Vor dem Bohrkopf muss gewachsener Stein sein, mindestens fünf der neun Blöcke. */
    public static boolean steinDavor(Level l, BlockPos kern, Direction vorn) {
        int n = 0;
        BlockPos m = kern.relative(vorn, 2);
        Direction quer = vorn.getClockWise();
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                BlockPos p = m.relative(quer, a).above(b);
                if (!l.isLoaded(p)) {
                    return true;
                }
                BlockState s = l.getBlockState(p);
                n += s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.BASE_STONE_NETHER) || s.is(Tags.Blocks.STONES) || s.is(Tags.Blocks.COBBLESTONES) || s.is(Tags.Blocks.ORES) ? 1 : 0;
            }
        }
        return n >= 5;
    }

    @Override
    protected Zustand schritt() {
        if (level.getGameTime() % 40 == 0) {
            stein = steinDavor(level, worldPosition, vorn());
        }
        if (!stein) {
            fluss = 0;
            return Zustand.FEHLT;
        }
        return super.schritt();
    }

    @Override
    protected void gearbeitet() {
        if (schicht >= 0 && schicht < offen()) {
            return;
        }
        int vorher = offen();
        tunnel += (1 << stufe() - 1) / (double) TICKS_JE_BLOCK;
        if (offen() > vorher) {
            melden(offen());
        }
    }

    private static Component namen(int k) {
        MutableComponent c = Component.translatable("text.bunkerwerk.bohrer.schicht", k + 1);
        Inhalt.BOHRER.get(k).funde().forEach(f -> c.append(c.getSiblings().isEmpty() ? " " : ", ").append(item(f).getDescription()));
        return c;
    }

    /** Sagt allen in der Nähe, was es jetzt Neues gibt. */
    private void melden(int n) {
        List<String> alt = Inhalt.BOHRER.get(n - 1).funde().stream().map(Inhalt.Fund::item).toList();
        MutableComponent neu = Component.empty();
        Inhalt.BOHRER.get(n).funde().stream().filter(f -> !alt.contains(f.item())).forEach(f -> {
            if (!neu.getSiblings().isEmpty()) {
                neu.append(", ");
            }
            neu.append(item(f).getDescription());
        });
        Component text = Component.translatable("text.bunkerwerk.bohrer.neu", n + 1, neu).withStyle(net.minecraft.ChatFormatting.GOLD);
        for (ServerPlayer p : ((ServerLevel) level).players()) {
            if (p.distanceToSqr(worldPosition.getCenter()) < 128 * 128) {
                p.sendSystemMessage(text);
            }
        }
        level.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 2, 0.8f);
        setChanged();
    }

    @Override
    public Component meldung() {
        return switch (zustand) {
            case LAEUFT -> Component.translatable("text.bunkerwerk.bohrer.laeuft", schicht() + 1, laenge());
            case FEHLT -> Component.translatable("text.bunkerwerk.bohrer.kein_stein");
            default -> super.meldung();
        };
    }

    @Override
    protected void anzeigen(Anzeige a) {
        a.strom(strom);
        int n = offen();
        if (n + 1 < Inhalt.BOHRER.size()) {
            int von = Inhalt.BOHRER.get(n).ab();
            int bis = Inhalt.BOHRER.get(n + 1).ab();
            a.balken(Component.translatable("text.bunkerwerk.bohrer.naechste", n + 2, laenge(), bis), laenge() - von, bis - von, 0xC9641A);
        } else {
            a.zeile("bohrer.tiefe", laenge());
        }
        double summe = funde().stream().mapToDouble(Inhalt.Fund::gewicht).sum();
        MutableComponent zeile = Component.empty();
        int i = 0;
        for (Inhalt.Fund f : funde().stream().sorted(java.util.Comparator.comparingDouble(f -> -f.gewicht())).limit(6).toList()) {
            zeile.append(item(f).getDescription()).append(" " + Math.round(100 * f.gewicht() / summe) + " %");
            if (++i % 2 == 0) {
                a.zeile("roh", zeile);
                zeile = Component.empty();
            } else {
                zeile.append(", ");
            }
        }
        a.knopf("vorn", Component.translatable("text.bunkerwerk.bohrer.vorn"), schicht < 0, Component.translatable("text.bunkerwerk.bohrer.vorn.hilfe"));
        for (int k = 0; k <= n; k++) {
            a.knopf("schicht" + k, Component.literal(" " + (k + 1) + " "), schicht == k, namen(k));
        }
    }

    @Override
    public void aktion(ServerPlayer p, String was, CompoundTag t) {
        if (was.equals("vorn")) {
            waehlen(-1);
        } else if (was.startsWith("schicht") && was.length() == 8) {
            waehlen(was.charAt(7) - '0');
        } else {
            super.aktion(p, was, t);
        }
    }

    public void waehlen(int n) {
        schicht = n < 0 || n > offen() ? -1 : n;
        setChanged();
    }

    @Override
    protected void behalten(CompoundTag t, HolderLookup.Provider p) {
        super.behalten(t, p);
        if (tunnel > 0) {
            t.putDouble("tunnel", tunnel);
        }
        if (schicht >= 0) {
            t.putInt("schicht", schicht + 1);
        }
    }

    @Override
    protected void zurueck(CompoundTag t, HolderLookup.Provider p) {
        super.zurueck(t, p);
        tunnel = t.getDouble("tunnel");
        schicht = t.getInt("schicht") - 1;
    }
}
