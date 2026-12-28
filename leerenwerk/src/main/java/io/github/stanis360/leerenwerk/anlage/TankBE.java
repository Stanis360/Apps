package io.github.stanis360.leerenwerk.anlage;

import io.github.stanis360.leerenwerk.maschine.Tanks;
import io.github.stanis360.leerenwerk.maschine.Seite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

/** Ein großer Tank für eine Flüssigkeit. */
public final class TankBE extends AnlagenBE {
    private static final int[] PLATZ = {64_000, 512_000, 4_000_000, 32_000_000, 1_000_000_000};

    /** Nur im Client: Inhalt und Füllstand von 0 bis 1. */
    public FluidStack gezeigt = FluidStack.EMPTY;
    public float gezeigtVoll;

    public TankBE(BlockPos pos, BlockState state) {
        super("tank", pos, state, new Mass(0, 0, 0, 1, 0, false, false));
        insNetz = false;
    }

    @Override
    protected boolean nimmt(Fluid f) {
        return true;
    }

    @Override
    protected int tankPlatz() {
        return PLATZ[stufe() - 1];
    }

    @Override
    protected Tanks ausgangstank() {
        return tankRein;
    }

    @Nullable
    @Override
    public IFluidHandler fluidAussen(@Nullable Direction d) {
        return seiteZu(d) == Seite.ZU ? null : tankRein;
    }

    @Override
    public Betrieb betrieb() {
        return Betrieb.SPEICHER;
    }

    @Override
    protected boolean arbeiten() {
        FluidStack f = tankRein.getFluidInTank(0);
        lage = f.isEmpty() ? "leer" : f.getAmount() >= tankPlatz() ? "tankvoll" : "bereit";
        return !f.isEmpty();
    }

    @Override
    protected int signal() {
        FluidStack f = tankRein.getFluidInTank(0);
        return f.isEmpty() ? 0 : 1 + (int) (14.0 * f.getAmount() / tankPlatz());
    }

    @Override
    public void faecher(AnlagenMenu m) {}

    @Override
    protected void bild(CompoundTag t) {
        FluidStack f = tankRein.getFluidInTank(0);
        if (!f.isEmpty() && level != null) {
            t.put("inhalt", f.copyWithAmount(1).save(level.registryAccess()));
            t.putFloat("voll", (float) (Math.ceil(100.0 * f.getAmount() / tankPlatz()) / 100));
        }
    }

    @Override
    protected void bildLesen(CompoundTag t) {
        gezeigt = level == null ? FluidStack.EMPTY : FluidStack.parseOptional(level.registryAccess(), t.getCompound("inhalt"));
        gezeigtVoll = t.getFloat("voll");
    }
}
