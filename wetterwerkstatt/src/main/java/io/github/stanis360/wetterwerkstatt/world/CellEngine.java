package io.github.stanis360.wetterwerkstatt.world;

import io.github.stanis360.wetterwerkstatt.ModContent;
import io.github.stanis360.wetterwerkstatt.WeatherConfig;
import io.github.stanis360.wetterwerkstatt.logic.Weather;
import io.github.stanis360.wetterwerkstatt.logic.WeatherMath;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** Lässt ein einzelnes Wetter wirken. Merkt sich nur, was sich jederzeit neu suchen lässt. */
final class CellEngine {
    private static final int VANILLA_RANDOM_TICKS = 3;
    private static final int EFFECT_TICKS = 60;

    private final Machines machines = new Machines();
    private final Meteors meteors = new Meteors();

    int machines() {
        return machines.count();
    }

    void tick(ServerLevel level, WeatherCell cell) {
        Weather weather = cell.weather();
        machines.tick(level, cell);
        if (weather.contains(Weather.RAIN)) {
            grow(level, cell);
        }
        if (weather.contains(Weather.METEOR)) {
            meteors.tick(level, cell, machines.trays());
        }
        long time = level.getGameTime() + cell.id() * 7L;
        if (weather.contains(Weather.THUNDER)) {
            charge(level, cell);
        }
        if (time % WeatherMath.SECOND == 0) {
            long second = time / WeatherMath.SECOND;
            players(level, cell, second);
            creatures(level, cell, second);
        }
    }

    // ---------------------------------------------------------------- Pflanzen

    /** Wie die zufälligen Ticks des Spiels, nur öfter und nur für Pflanzen. */
    private static void grow(ServerLevel level, WeatherCell cell) {
        double wanted = VANILLA_RANDOM_TICKS * WeatherMath.growth(cell.weather().tier(), cell.grade()) * WeatherConfig.GROWTH.get();
        RandomSource random = level.random;
        int picks = (int) wanted + (random.nextDouble() < wanted - (int) wanted ? 1 : 0);
        boolean harvest = cell.weather().contains(Weather.MONSOON);
        BlockPos center = cell.center();
        int radius = cell.radius();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = (center.getX() - radius) >> 4; x <= (center.getX() + radius) >> 4; x++) {
            for (int z = (center.getZ() - radius) >> 4; z <= (center.getZ() + radius) >> 4; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null || !level.shouldTickBlocksAt(chunk.getPos().toLong())) {
                    continue;
                }
                LevelChunkSection[] sections = chunk.getSections();
                for (int s = 0; s < sections.length; s++) {
                    if (!sections[s].isRandomlyTickingBlocks() && !(harvest && sections[s].maybeHas(CellEngine::crop))) {
                        continue;
                    }
                    int bottom = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(s));
                    for (int i = 0; i < picks; i++) {
                        pos.set((x << 4) + random.nextInt(16), bottom + random.nextInt(16), (z << 4) + random.nextInt(16));
                        BlockState state = sections[s].getBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
                        if (state.isAir() || !cell.equals(Weathers.at(level, pos))) {
                            continue;
                        }
                        if (harvest && ripe(state)) {
                            harvest(level, pos.immutable(), state);
                        } else if (state.isRandomlyTicking() && state.is(ModContent.GROWS)) {
                            state.randomTick(level, pos.immutable(), random);
                        }
                    }
                }
            }
        }
    }

    private static boolean crop(BlockState state) {
        return state.getBlock() instanceof CropBlock || state.getBlock() instanceof NetherWartBlock;
    }

    private static boolean ripe(BlockState state) {
        return state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)
                || state.getBlock() instanceof NetherWartBlock && state.getValue(NetherWartBlock.AGE) == NetherWartBlock.MAX_AGE;
    }

    /** Der Monsun erntet reife Felder und sät gleich wieder nach. */
    private static void harvest(ServerLevel level, BlockPos pos, BlockState state) {
        List<ItemStack> drops = Block.getDrops(state, level, pos, null);
        ItemStack seed = state.getBlock().getCloneItemStack(level, pos, state);
        boolean sown = false;
        for (ItemStack drop : drops) {
            if (!sown && drop.is(seed.getItem())) {
                drop.shrink(1);
                sown = true;
            }
        }
        BlockState young = state.getBlock() instanceof CropBlock crop ? crop.getStateForAge(0) : state.setValue(NetherWartBlock.AGE, 0);
        level.setBlock(pos, sown ? young : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        drops.forEach(drop -> Block.popResource(level, pos, drop));
    }

    // ---------------------------------------------------------------- Spieler

    private static void players(ServerLevel level, WeatherCell cell, long second) {
        Weather weather = cell.weather();
        int grade = cell.grade();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !cell.equals(Weathers.at(level, player.blockPosition()))) {
                continue;
            }
            if (weather.contains(Weather.WIND)) {
                effect(player, MobEffects.MOVEMENT_SPEED, grade - 1);
                effect(player, MobEffects.JUMP, grade - 1);
            }
            if (weather.contains(Weather.SNOW)) {
                player.clearFire();
                effect(player, MobEffects.FIRE_RESISTANCE, 0);
            }
            if (weather.contains(Weather.AURORA)) {
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, true, false, true));
                if (second % 5 == 0) {
                    player.giveExperiencePoints((int) Math.round(3 * grade * WeatherConfig.EXPERIENCE.get()));
                }
            }
            if (weather.contains(Weather.GOLD)) {
                if (second % 2 == 0) {
                    repair(player, 4 * grade);
                }
                if (second % 10 == 0) {
                    player.getFoodData().eat(1, 0.5f);
                }
            }
        }
    }

    private static void effect(ServerPlayer player, net.minecraft.core.Holder<MobEffect> effect, int amplifier) {
        player.addEffect(new MobEffectInstance(effect, EFFECT_TICKS, amplifier, true, false, true));
    }

    private static void repair(ServerPlayer player, int amount) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.isDamaged() && stack.isRepairable()) {
                stack.setDamageValue(Math.max(0, stack.getDamageValue() - amount));
            }
        }
    }

    private static void charge(ServerLevel level, WeatherCell cell) {
        int amount = chargePerTick(cell);
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !cell.equals(Weathers.at(level, player.blockPosition()))) {
                continue;
            }
            int left = amount;
            for (int slot = 0; slot < player.getInventory().getContainerSize() && left > 0; slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                IEnergyStorage energy = stack.isEmpty() ? null : stack.getCapability(Capabilities.EnergyStorage.ITEM);
                if (energy != null && energy.canReceive()) {
                    left -= energy.receiveEnergy(left, false);
                }
            }
        }
    }

    static int chargePerTick(WeatherCell cell) {
        return (int) Math.min(Integer.MAX_VALUE, WeatherMath.charge(cell.weather().contains(Weather.SOLAR), cell.grade()) * WeatherConfig.CHARGE.get());
    }

    // ---------------------------------------------------------------- Tiere und Monster

    private static void creatures(ServerLevel level, WeatherCell cell, long second) {
        Weather weather = cell.weather();
        boolean sun = weather.contains(Weather.SUN);
        boolean blizzard = weather.contains(Weather.BLIZZARD);
        boolean bolt = weather.contains(Weather.THUNDER) && second % 5 == 0;
        boolean fog = weather.contains(Weather.FOG);
        if (!sun && !blizzard && !bolt && !fog) {
            return;
        }
        int power = cell.grade() * weather.tier();
        int r = cell.radius();
        AABB area = new AABB(cell.center().getX() - r, level.getMinBuildHeight(), cell.center().getZ() - r,
                cell.center().getX() + r + 1, level.getMaxBuildHeight(), cell.center().getZ() + r + 1);
        Mob victim = null;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, area, m -> m.isAlive() && cell.equals(Weathers.at(level, m.blockPosition())))) {
            if (sun && mob instanceof AgeableMob animal) {
                // Eine Sekunde ist ohnehin schon vergangen, deshalb nur das Zusätzliche.
                int extra = WeatherMath.SECOND * power;
                int age = animal.getAge();
                if (age != 0) {
                    animal.setAge(age < 0 ? Math.min(0, age + extra) : Math.max(0, age - extra));
                }
            }
            if (!(mob instanceof Enemy) || mob.getType().is(Tags.EntityTypes.BOSSES)) {
                continue;
            }
            if (fog && mob.getTarget() instanceof ServerPlayer player && mob.getLastHurtByMob() != player) {
                mob.setTarget(null);
            }
            if (blizzard) {
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3, true, false));
                mob.setTicksFrozen(mob.getTicksRequiredToFreeze() + 40);
                mob.hurt(level.damageSources().freeze(), cell.grade());
            }
            if (bolt && mob.isAlive() && level.canSeeSky(mob.blockPosition()) && (victim == null || level.random.nextInt(3) == 0)) {
                victim = mob;
            }
        }
        if (bolt) {
            strike(level, cell, victim, power, second);
        }
    }

    /** Blitze treffen nur Monster. Sie zünden nichts an und verwandeln keine Dorfbewohner. */
    private static void strike(ServerLevel level, WeatherCell cell, Mob victim, int power, long second) {
        Vec3 at;
        if (victim != null) {
            at = victim.position();
            DamageSource source = level.damageSources().lightningBolt();
            victim.hurt(source, 5 * power);
        } else if (second % 15 == 0) {
            BlockPos ground = ground(level, cell, 6);
            if (ground == null) {
                return;
            }
            at = Vec3.atBottomCenterOf(ground);
        } else {
            return;
        }
        LightningBolt bolt = WeatherConfig.LIGHTNING.get() ? EntityType.LIGHTNING_BOLT.create(level) : null;
        if (bolt != null) {
            bolt.moveTo(at);
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
    }

    /** Eine zufällige Stelle mit Boden. Auf einer kleinen Insel braucht das ein paar Versuche. */
    static BlockPos ground(ServerLevel level, WeatherCell cell, int tries) {
        for (int i = 0; i < tries; i++) {
            double angle = level.random.nextDouble() * Math.PI * 2;
            double distance = cell.radius() * Math.sqrt(level.random.nextDouble());
            int x = cell.center().getX() + (int) Math.round(Math.cos(angle) * distance);
            int z = cell.center().getZ() + (int) Math.round(Math.sin(angle) * distance);
            if (!level.hasChunk(x >> 4, z >> 4)) {
                continue;
            }
            BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(x, 0, z));
            if (pos.getY() > level.getMinBuildHeight() && level.shouldTickBlocksAt(pos)) {
                return pos;
            }
        }
        return null;
    }
}
