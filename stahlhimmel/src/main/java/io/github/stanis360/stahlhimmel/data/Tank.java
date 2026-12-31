package io.github.stanis360.stahlhimmel.data;

import net.neoforged.neoforge.fluids.FluidStack;

/** Ein Tank in einer Maschine. */
public final class Tank {
    public final int size;
    private FluidStack fluid = FluidStack.EMPTY;

    public Tank(int size) {
        this.size = size;
    }

    public FluidStack fluid() {
        return fluid;
    }

    public void set(FluidStack fluid) {
        this.fluid = fluid.getAmount() > size ? fluid.copyWithAmount(size) : fluid;
    }

    public int room(FluidStack other) {
        return fluid.isEmpty() || FluidStack.isSameFluidSameComponents(fluid, other) ? size - fluid.getAmount() : 0;
    }

    public int add(FluidStack other) {
        int fits = Math.min(room(other), other.getAmount());
        if (fits > 0) {
            fluid = other.copyWithAmount(fluid.getAmount() + fits);
        }
        return fits;
    }

    public int take(int amount) {
        int taken = Math.min(amount, fluid.getAmount());
        fluid = taken >= fluid.getAmount() ? FluidStack.EMPTY : fluid.copyWithAmount(fluid.getAmount() - taken);
        return taken;
    }
}
