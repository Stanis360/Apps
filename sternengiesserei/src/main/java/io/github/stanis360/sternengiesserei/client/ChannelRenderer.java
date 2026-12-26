package io.github.stanis360.sternengiesserei.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.stanis360.sternengiesserei.block.ChannelBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;

/** Was gerade durch eine Rinne fließt. */
final class ChannelRenderer implements BlockEntityRenderer<ChannelBlockEntity> {
    private static final float LOW = 4.5f / 16;
    private static final float HIGH = 11.5f / 16;
    private static final float LEVEL = 13.2f / 16;

    @Override
    public void render(ChannelBlockEntity channel, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (channel.getLevel() == null || channel.fluid() == Fluids.EMPTY) {
            return;
        }
        int color = Paint.color(channel.fluid());
        Direction flow = channel.direction();
        Paint.surface(pose.last(), buffers, color, LOW, LOW, HIGH, HIGH, LEVEL, flow == null ? -1 : turns(flow));
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (!channel.getBlockState().getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side))) {
                continue;
            }
            // Auf der Seite, von der es kommt, fließt es herein, auf allen anderen hinaus.
            int turns = turns(flow != null && side == flow.getOpposite() ? flow : side);
            switch (side) {
                case NORTH -> Paint.surface(pose.last(), buffers, color, LOW, 0, HIGH, LOW, LEVEL, turns);
                case SOUTH -> Paint.surface(pose.last(), buffers, color, LOW, HIGH, HIGH, 1, LEVEL, turns);
                case WEST -> Paint.surface(pose.last(), buffers, color, 0, LOW, LOW, HIGH, LEVEL, turns);
                default -> Paint.surface(pose.last(), buffers, color, HIGH, LOW, 1, HIGH, LEVEL, turns);
            }
        }
        if (channel.drop() > 0) {
            float bottom = -channel.drop() + Paint.landing(channel.getLevel(), channel.getBlockPos().below(channel.drop()));
            Paint.stream(pose.last(), buffers, color, 0.5f, 0.5f, 11 / 16f, bottom, 3 / 16f);
        }
    }

    /** Die Fließtextur läuft von sich aus nach Süden. */
    static int turns(Direction flow) {
        return switch (flow) {
            case SOUTH -> 0;
            case WEST -> 1;
            case NORTH -> 2;
            default -> 3;
        };
    }

    @Override
    public AABB getRenderBoundingBox(ChannelBlockEntity channel) {
        return new AABB(channel.getBlockPos()).expandTowards(0, -channel.drop(), 0);
    }
}
