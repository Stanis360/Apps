package io.github.stanis360.lebendeswerkzeug.egg;

import io.github.stanis360.lebendeswerkzeug.Content;
import io.github.stanis360.lebendeswerkzeug.ToolConfig;
import io.github.stanis360.lebendeswerkzeug.tool.Goals;
import io.github.stanis360.lebendeswerkzeug.tool.Life;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

public final class EggBlockEntity extends BlockEntity {
    @Nullable
    UUID owner;
    private int seconds;
    /** Nur im Spielfenster: wie stark und wie lange es schon wackelt. */
    public int age;
    public boolean warm;

    public EggBlockEntity(BlockPos pos, BlockState state) {
        super(Content.EGG_ENTITY.get(), pos, state);
    }

    public boolean isWarm() {
        for (Direction side : Direction.values()) {
            BlockState near = level.getBlockState(worldPosition.relative(side));
            if (near.is(Content.WARM) && (!near.hasProperty(BlockStateProperties.LIT) || near.getValue(BlockStateProperties.LIT))) {
                return true;
            }
        }
        return false;
    }

    int secondsLeft() {
        return Math.max(1, ToolConfig.HATCH_SECONDS.get() - seconds);
    }

    static void clientTick(Level level, BlockPos pos, BlockState state, EggBlockEntity egg) {
        if (egg.age++ % 20 == 0) {
            egg.warm = egg.isWarm();
        }
        if (egg.warm && level.random.nextInt(12) == 0) {
            level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + 0.2 + level.random.nextDouble() * 0.6, pos.getY() + 0.1, pos.getZ() + 0.2 + level.random.nextDouble() * 0.6, 0, 0.02, 0);
        }
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, EggBlockEntity egg) {
        if (level.getGameTime() % 20 != 0 || !egg.isWarm()) {
            return;
        }
        egg.seconds++;
        egg.setChanged();
        int total = ToolConfig.HATCH_SECONDS.get();
        if (egg.seconds >= total) {
            egg.hatch((ServerLevel) level);
            return;
        }
        int cracks = Math.min(3, egg.seconds * 4 / total);
        if (cracks > state.getValue(EggBlock.CRACKS)) {
            level.setBlockAndUpdate(pos, state.setValue(EggBlock.CRACKS, cracks));
            level.playSound(null, pos, SoundEvents.TURTLE_EGG_CRACK, SoundSource.BLOCKS, 1, 0.7f + cracks * 0.1f);
        }
    }

    private void hatch(ServerLevel world) {
        BlockState state = getBlockState();
        double x = worldPosition.getX() + 0.5;
        double y = worldPosition.getY() + 0.3;
        double z = worldPosition.getZ() + 0.5;
        ServerPlayer parent = owner == null ? null : world.getServer().getPlayerList().getPlayer(owner);
        world.removeBlock(worldPosition, false);
        world.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), x, y, z, 60, 0.25, 0.3, 0.25, 0.1);
        world.sendParticles(ParticleTypes.HEART, x, y + 0.8, z, 6, 0.4, 0.3, 0.4, 0);
        world.playSound(null, worldPosition, SoundEvents.TURTLE_EGG_HATCH, SoundSource.BLOCKS, 1, 0.8f);
        world.playSound(null, worldPosition, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.25f, 1.8f);
        ItemStack tool = Content.TOOL.toStack();
        Life.Edit life = Life.NEWBORN.edit();
        life.owner = Optional.ofNullable(owner);
        life.save(tool);
        ItemEntity entity = new ItemEntity(world, x, y, z, tool, 0, 0.25, 0);
        entity.setPickUpDelay(20);
        world.addFreshEntity(entity);
        if (parent != null) {
            Goals.give(parent, "hatched");
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("seconds", seconds);
        if (owner != null) {
            tag.putUUID("owner", owner);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        seconds = tag.getInt("seconds");
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
    }
}
