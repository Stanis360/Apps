package io.github.stanis360.leviathan.block;

import io.github.stanis360.leviathan.ModContent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;

public final class TowerBlock extends MachineBlock {
    public final int mark;

    public TowerBlock(int mark, Properties properties) {
        super(properties, ModContent.TOWER_ENTITY, Shapes.or(Block.box(1, 0, 1, 15, 6, 15), Block.box(4, 6, 4, 12, 18, 12)));
        this.mark = mark;
    }

    @Override
    protected void use(MachineEntity machine, Player player) {
        player.displayClientMessage(((TowerEntity) machine).status(), true);
    }
}
