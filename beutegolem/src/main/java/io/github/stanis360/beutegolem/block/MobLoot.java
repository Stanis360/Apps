package io.github.stanis360.beutegolem.block;

import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import io.github.stanis360.beutegolem.logic.GolemMath;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/** Würfelt die echte Beutetabelle eines Mobs aus. Darum funktioniert jeder Mob aus jeder Mod. */
final class MobLoot {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final GameProfile KILLER = new GameProfile(
            UUID.nameUUIDFromBytes("beutegolem".getBytes(StandardCharsets.UTF_8)), "[Beutegolem]");

    private MobLoot() {}

    /** Ein Mob zum Rechnen. Er steht nie in der Welt. */
    @Nullable
    static LivingEntity create(ServerLevel level, EntityType<?> type) {
        try {
            if (type.create(level) instanceof LivingEntity mob) {
                if (mob instanceof MagmaCube cube) {
                    // Die kleinsten Magmawürfel lassen keine Magmacreme fallen.
                    cube.setSize(2, true);
                }
                return mob;
            }
        } catch (RuntimeException e) {
            LOGGER.warn("Mob {} lässt sich nicht erzeugen", EntityType.getKey(type), e);
        }
        return null;
    }

    /** Plünderung und Feuer der Waffe zählen, als hätte ein Spieler damit zugeschlagen. */
    static void roll(ServerLevel level, BlockPos pos, LivingEntity mob, ItemStack weapon, double factor, LootStore bag, LootStore store) {
        FakePlayer killer = FakePlayerFactory.get(level, KILLER);
        killer.setItemSlot(EquipmentSlot.MAINHAND, weapon.copy());
        mob.setPos(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5);
        killer.setPos(mob.position());
        try {
            DamageSource source = level.damageSources().playerAttack(killer);
            LootParams params = new LootParams.Builder(level)
                    .withParameter(LootContextParams.THIS_ENTITY, mob)
                    .withParameter(LootContextParams.ORIGIN, mob.position())
                    .withParameter(LootContextParams.DAMAGE_SOURCE, source)
                    .withParameter(LootContextParams.ATTACKING_ENTITY, killer)
                    .withParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, killer)
                    .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, killer)
                    .create(LootContextParamSets.ENTITY);
            for (ItemStack stack : level.getServer().reloadableRegistries().getLootTable(mob.getLootTable()).getRandomItems(params)) {
                long amount = GolemMath.roundRandomly(stack.getCount() * factor, level.random.nextDouble());
                if (amount > 0 && !stack.isEmpty() && !store.ignores(stack)) {
                    bag.add(stack, amount);
                }
            }
        } finally {
            killer.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
    }
}
