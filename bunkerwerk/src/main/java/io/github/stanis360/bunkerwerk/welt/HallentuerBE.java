package io.github.stanis360.bunkerwerk.welt;

import io.github.stanis360.bunkerwerk.Inhalt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Die Tür einer Halle: frisst den Preis, dann fahren zwei Flügel zur Seite. */
public final class HallentuerBE extends AnnahmeBE {
    /** Ticks bis die Flügel sich lösen, und bis sie ganz offen sind. */
    public static final int LOESEN = 20;
    public static final int DAUER = 90;
    public String halle = "";

    public HallentuerBE(BlockPos pos, BlockState state) {
        super(WeltRegister.HALLENTUER_BE.get(), pos, state);
    }

    public void halle(String id) {
        halle = id;
        geaendert();
    }

    @Override
    List<Posten> liste() {
        Inhalt.Halle h = Inhalt.halle(halle);
        List<Posten> l = new ArrayList<>();
        if (h != null) {
            for (Inhalt.Ware w : h.preis()) {
                l.add(new Posten(w.item(), stand().abgegeben(halle, w.item()), w.anzahl()));
            }
        }
        return l;
    }

    @Nullable
    @Override
    Component sperreJetzt() {
        List<String> davor = stand().davor(halle);
        if (davor.isEmpty()) {
            return null;
        }
        MutableComponent n = Component.empty();
        for (int i = 0; i < davor.size(); i++) {
            n.append(i == 0 ? "" : ", ").append(Component.translatable("halle.bunkerwerk." + davor.get(i)));
        }
        return Component.translatable("text.bunkerwerk.tuer.davor", n);
    }

    @Override
    void verbuchen(String item, long n) {
        stand().abgeben(halle, item, n);
    }

    @Override
    boolean sollOffen() {
        return stand().offen(halle);
    }

    @Override
    void vollstaendig() {
        Bunker.halleOeffnen(level.getServer(), halle);
    }

    @Override
    int laenge() {
        return DAUER + 5;
    }

    @Override
    void bewegung(long t) {
        if (t > DAUER + 5) {
            return;
        }
        if (t == 0 || t == 1) {
            ton(SoundEvents.IRON_TRAPDOOR_OPEN, 1.5f, 0.5f);
            ton(SoundEvents.PISTON_CONTRACT, 1.2f, 0.5f);
        }
        if (t >= 2 && t < LOESEN && t % 5 == 0) {
            staub(ParticleTypes.CLOUD, 2, 0.02);
            ton(SoundEvents.FIRE_EXTINGUISH, 0.25f, 0.6f);
        }
        if (t >= LOESEN && t < DAUER) {
            if ((t - LOESEN) % 9 == 0) {
                ton(SoundEvents.GRINDSTONE_USE, 0.6f, 0.5f);
                ton(SoundEvents.MINECART_INSIDE, 0.35f, 0.5f);
            }
            if (t % 3 == 0) {
                staub(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GRAVEL.defaultBlockState()), 3, 0.05);
            }
            if (t % 7 == 0) {
                staub(ParticleTypes.ELECTRIC_SPARK, 4, 0.15);
            }
        }
        if (t == LOESEN + (DAUER - LOESEN) / 2) {
            block().durchgangFrei(level, worldPosition, vorn());
        }
        if (t == DAUER) {
            ton(SoundEvents.ANVIL_LAND, 0.7f, 0.5f);
            ton(SoundEvents.IRON_DOOR_CLOSE, 1.5f, 0.5f);
        }
        if (t == DAUER + 5) {
            block().durchgangFrei(level, worldPosition, vorn());
        }
    }

    private void ton(SoundEvent e, float laut, float hoch) {
        level.playSound(null, worldPosition.below(2), e, SoundSource.BLOCKS, laut, hoch);
    }

    private void staub(ParticleOptions p, int n, double tempo) {
        BlockPos m = worldPosition.below(2);
        double x = m.getX() + 0.5 + vorn().getStepX() * 0.6;
        double z = m.getZ() + 0.5 + vorn().getStepZ() * 0.6;
        double quer = 1.4;
        ((ServerLevel) level).sendParticles(p, x, m.getY() + 0.5, z, n, vorn().getStepZ() != 0 ? quer : 0.1, 1.2, vorn().getStepX() != 0 ? quer : 0.1, tempo);
    }

    @Override
    public Component name() {
        return halle.isEmpty() ? super.name() : Component.translatable("text.bunkerwerk.tuer.name", Component.translatable("halle.bunkerwerk." + halle));
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.saveAdditional(t, p);
        t.putString("halle", halle);
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.loadAdditional(t, p);
        halle = t.getString("halle");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider p) {
        CompoundTag t = super.getUpdateTag(p);
        t.putString("halle", halle);
        return t;
    }
}
