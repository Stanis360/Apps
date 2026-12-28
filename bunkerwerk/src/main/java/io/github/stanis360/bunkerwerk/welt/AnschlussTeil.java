package io.github.stanis360.bunkerwerk.welt;

import appeng.api.networking.IGridNode;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.util.AECableType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** Was ein ME-Kabel an einem einzelnen Block von Tür oder Tor findet. */
record AnschlussTeil(AnnahmeBE be, BlockPos teil) implements IInWorldGridNodeHost {
    @Override
    public IGridNode getGridNode(Direction seite) {
        return be.isRemoved() ? null : be.vonAussen(teil, seite);
    }

    @Override
    public AECableType getCableConnectionType(Direction seite) {
        return AECableType.SMART;
    }
}
