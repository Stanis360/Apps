package io.github.stanis360.bunkerwerk.anlage;

import appeng.api.stacks.AEItemKey;
import io.github.stanis360.bunkerwerk.Register;
import io.github.stanis360.bunkerwerk.maschine.Lager;
import io.github.stanis360.bunkerwerk.me.Zustand;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/** Das Schwungrad verbrennt alles, was im Ofen brennt. Es läuft eine Minute lang an, erst bei voller Drehzahl gibt es volle Leistung. */
public final class SchwungradBE extends ErzeugerBE {
    private static final int ANLAUF = 1200;
    private static final List<String> KOHLE = List.of("koks", "graphit");
    public final Lager brennstoff = new Lager(3, () -> 64 * (1 << stufe() - 1), (i, s) -> brennzeit(s) > 0, this::setChanged);
    private double drehzahl;
    private int glut;
    private int glutVoll = 1;

    /** Von Hand geht alles Brennbare, Leitungen und Trichter bringen nur Kohle. Sonst verfeuert man seine Holzkisten. */
    private final IItemHandler zufuhr = new net.neoforged.neoforge.items.wrapper.ForwardingItemHandler(brennstoff) {
        @Override
        public ItemStack insertItem(int i, ItemStack s, boolean nurProbe) {
            return isItemValid(i, s) ? super.insertItem(i, s, nurProbe) : s;
        }

        @Override
        public boolean isItemValid(int i, ItemStack s) {
            return kohle(s) && super.isItemValid(i, s);
        }

        @Override
        public ItemStack extractItem(int i, int n, boolean nurProbe) {
            return brennzeit(brennstoff.getStackInSlot(i)) > 0 ? ItemStack.EMPTY : super.extractItem(i, n, nurProbe);
        }
    };

    public SchwungradBE(BlockPos pos, BlockState state) {
        super(pos, state, 160);
    }

    private static int brennzeit(ItemStack s) {
        return s.isEmpty() ? 0 : s.getBurnTime(RecipeType.SMELTING);
    }

    private static boolean kohle(ItemStack s) {
        return s.is(net.minecraft.tags.ItemTags.COALS) || s.is(Items.COAL_BLOCK) || KOHLE.stream().anyMatch(k -> Register.ITEM.containsKey(k) && s.is(Register.ITEM.get(k).get()));
    }

    @Override
    protected Lager lager() {
        return brennstoff;
    }

    @Override
    public IItemHandler items() {
        return zufuhr;
    }

    public double drehzahl() {
        return drehzahl;
    }

    @Override
    protected long erzeugen() {
        // Jede Stufe gibt viermal so viel Strom, braucht aber nur doppelt so viel Kohle
        int frisst = 1 << stufe() - 1;
        if (nachladen && level.getGameTime() % 20 == 0) {
            holen();
        }
        while (glut < frisst && einwerfen()) {}
        if (glut < frisst) {
            glut = 0;
            leerlauf();
            zustand = Zustand.FEHLT;
            return 0;
        }
        glut -= frisst;
        drehzahl = Math.min(1, drehzahl + 1.0 / ANLAUF);
        zustand = Zustand.LAEUFT;
        return Math.round(volleLeistung() * (0.25 + 0.75 * drehzahl));
    }

    @Override
    protected void leerlauf() {
        drehzahl = Math.max(0, drehzahl - 0.5 / ANLAUF);
    }

    private boolean einwerfen() {
        for (int i = 0; i < brennstoff.getSlots(); i++) {
            ItemStack s = brennstoff.getStackInSlot(i);
            int n = brennzeit(s);
            if (n > 0) {
                ItemStack rest = s.getCraftingRemainingItem();
                glut += n;
                glutVoll = n;
                brennstoff.nehmen(i, 1);
                if (!rest.isEmpty() && brennstoff.getStackInSlot(i).isEmpty()) {
                    brennstoff.setStackInSlot(i, rest);
                } else if (!rest.isEmpty()) {
                    // Ab Stufe 2 liegen zwei Lavaeimer in einem Fach
                    net.minecraft.world.level.block.Block.popResource(level, worldPosition.above(2), brennstoff.verteilen(rest, false));
                }
                return true;
            }
        }
        return false;
    }

    /** Kohle aus dem ME-Netz, ein Stapel bleibt dort immer liegen. */
    private void holen() {
        if (!verbunden() || java.util.stream.IntStream.range(0, 3).anyMatch(i -> brennstoff.getStackInSlot(i).getCount() >= 8)) {
            return;
        }
        for (Item k : List.of(Items.COAL, Items.CHARCOAL)) {
            AEItemKey key = AEItemKey.of(k);
            int n = (int) Math.min(16, ausNetz(key, 80, true) - 64);
            if (n > 0) {
                ItemStack rest = brennstoff.verteilen(new ItemStack(k, (int) ausNetz(key, n, false)), false);
                insNetz(rest);
                return;
            }
        }
    }

    @Override
    public double fortschritt() {
        return Math.min(1, (double) glut / glutVoll);
    }

    @Override
    protected void anzeigen(Anzeige a) {
        super.anzeigen(a);
        a.balken(Component.translatable("text.bunkerwerk.schwungrad.drehzahl", Math.round(drehzahl * 100)), Math.round(drehzahl * 100), 100, 0xE0AC1C)
                .balken(Component.translatable("text.bunkerwerk.schwungrad.glut"), Math.min(glut, glutVoll), glutVoll, 0xFF8A2A);
    }

    @Override
    protected void behalten(CompoundTag t, HolderLookup.Provider p) {
        super.behalten(t, p);
        if (glut > 0) {
            t.putInt("glut", glut);
            t.putInt("glutVoll", glutVoll);
        }
    }

    @Override
    protected void zurueck(CompoundTag t, HolderLookup.Provider p) {
        super.zurueck(t, p);
        glut = t.getInt("glut");
        glutVoll = Math.max(1, t.getInt("glutVoll"));
        drehzahl = t.getDouble("drehzahl");
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.saveAdditional(t, p);
        t.putDouble("drehzahl", drehzahl);
    }
}
