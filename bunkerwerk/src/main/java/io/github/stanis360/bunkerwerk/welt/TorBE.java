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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Das große Tor: neun Riegel, jeder löst sich mit dem Meisterstück seiner Halle. Danach dreht sich die Scheibe, weicht zurück und rollt zur Seite. */
public final class TorBE extends AnnahmeBE {
    /** Abschnitte der Öffnung in Ticks: Riegel fahren ganz ein, Drehen, Zurückweichen, Rollen. */
    public static final int RIEGEL = 30;
    public static final int DREHEN = 90;
    public static final int ZURUECK = 125;
    public static final int ROLLEN = 215;
    /** Wann welcher Riegel aufging, nach der Reihenfolge der Hallen. -1: zu. */
    public final long[] riegelSeit = new long[Inhalt.HALLEN.size()];

    public TorBE(BlockPos pos, BlockState state) {
        super(WeltRegister.TOR_BE.get(), pos, state);
        java.util.Arrays.fill(riegelSeit, -1);
    }

    @Override
    List<Posten> liste() {
        List<Posten> l = new ArrayList<>();
        for (Inhalt.Halle h : Inhalt.HALLEN) {
            l.add(new Posten("bunkerwerk:meister_" + h.id(), stand().riegelDa().contains(h.id()) ? 1 : 0, 1));
        }
        return l;
    }

    @Nullable
    @Override
    Component sperreJetzt() {
        return null;
    }

    @Override
    void verbuchen(String item, long n) {
        String h = item.substring(item.indexOf("meister_") + 8);
        if (stand().merkeRiegel(h)) {
            ton(SoundEvents.VAULT_INSERT_ITEM, 1.5f, 0.6f);
            ton(SoundEvents.PISTON_CONTRACT, 2, 0.5f);
            ton(SoundEvents.BEACON_POWER_SELECT, 1, 0.8f);
            Bunker.sagen(level.getServer(), Component.translatable("text.bunkerwerk.tor.riegel", Component.translatable("halle.bunkerwerk." + h).withColor(Inhalt.halle(h).farbe()),
                    stand().riegel(), Inhalt.HALLEN.size()));
        }
        riegelAbgleichen();
    }

    private void riegelAbgleichen() {
        boolean neu = false;
        for (int i = 0; i < riegelSeit.length; i++) {
            boolean da = stand().torOffen() || stand().riegelDa().contains(Inhalt.HALLEN.get(i).id());
            if (da && riegelSeit[i] < 0) {
                riegelSeit[i] = level.getGameTime();
                neu = true;
            }
        }
        if (neu) {
            geaendert();
        }
    }

    @Override
    boolean sollOffen() {
        return stand().torOffen();
    }

    @Override
    void vollstaendig() {
        Bunker.torOeffnen(level.getServer());
    }

    @Override
    int laenge() {
        return ROLLEN + 5;
    }

    @Override
    void bewegung(long t) {
        if (t <= 1) {
            riegelAbgleichen();
        }
        if (t > ROLLEN + 5) {
            return;
        }
        if (t == 1) {
            ton(SoundEvents.BEACON_ACTIVATE, 3, 0.5f);
            ton(SoundEvents.PISTON_CONTRACT, 3, 0.5f);
        }
        if (t == RIEGEL) {
            ton(SoundEvents.ANVIL_LAND, 2, 0.5f);
        }
        if (t > RIEGEL && t < DREHEN && t % 8 == 0) {
            ton(SoundEvents.COPPER_TRAPDOOR_OPEN, 2, 0.5f);
            ton(SoundEvents.GRINDSTONE_USE, 1.2f, 0.5f);
        }
        if (t == DREHEN) {
            ton(SoundEvents.IRON_GOLEM_DAMAGE, 3, 0.5f);
            ton(SoundEvents.GENERIC_EXPLODE.value(), 1.2f, 0.5f);
        }
        if (t >= DREHEN && t < ZURUECK) {
            wolke(ParticleTypes.CLOUD, 6, 4.4, 0.06);
            wolke(ParticleTypes.CAMPFIRE_COSY_SMOKE, 1, 4.2, 0.02);
            if (t % 6 == 0) {
                ton(SoundEvents.FIRE_EXTINGUISH, 0.7f, 0.5f);
            }
        }
        if (t >= ZURUECK && t < ROLLEN) {
            if (t % 7 == 0) {
                ton(SoundEvents.GRINDSTONE_USE, 2, 0.5f);
                ton(SoundEvents.RAVAGER_STEP, 2, 0.5f);
            }
            if (t % 2 == 0) {
                BlockPos u = mitte().below(4);
                ((ServerLevel) level).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE.defaultBlockState()), u.getX() + 0.5 - vorn().getStepX() * 1.5, u.getY() + 0.1,
                        u.getZ() + 0.5 - vorn().getStepZ() * 1.5, 10, 2, 0.1, 2, 0.1);
                wolke(ParticleTypes.ELECTRIC_SPARK, 5, 4.4, 0.3);
            }
        }
        if (t == ZURUECK + 30 || t == ROLLEN + 5) {
            block().durchgangFrei(level, worldPosition, vorn());
        }
        if (t == ROLLEN) {
            ton(SoundEvents.ANVIL_LAND, 3, 0.5f);
            ton(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.5f, 1);
        }
    }

    public BlockPos mitte() {
        return worldPosition.below(5);
    }

    private void ton(SoundEvent e, float laut, float hoch) {
        level.playSound(null, mitte(), e, SoundSource.BLOCKS, laut, hoch);
    }

    /** Teilchen auf einem Ring um die Scheibe. */
    private void wolke(ParticleOptions p, int n, double r, double tempo) {
        BlockPos m = mitte();
        for (int i = 0; i < n; i++) {
            double w = level.random.nextDouble() * Math.PI * 2;
            double quer = Math.cos(w) * r;
            ((ServerLevel) level).sendParticles(p, m.getX() + 0.5 + vorn().getStepX() * 0.7 + (vorn().getStepZ() != 0 ? quer : 0), m.getY() + 0.5 + Math.sin(w) * r,
                    m.getZ() + 0.5 + vorn().getStepZ() * 0.7 + (vorn().getStepX() != 0 ? quer : 0), 1, 0.1, 0.1, 0.1, tempo);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.loadAdditional(t, p);
        long[] r = t.getLongArray("riegel");
        for (int i = 0; i < riegelSeit.length; i++) {
            riegelSeit[i] = i < r.length ? r[i] : -1;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.saveAdditional(t, p);
        t.putLongArray("riegel", riegelSeit);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider p) {
        CompoundTag t = super.getUpdateTag(p);
        t.putLongArray("riegel", riegelSeit);
        return t;
    }
}
