package io.github.stanis360.schwarzesloch.block;

import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import io.github.stanis360.schwarzesloch.SchwarzesLoch;
import io.github.stanis360.schwarzesloch.logic.HoleMath;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.function.ObjLongConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/** Würfelt die echte Beutetabelle eines Mobs aus. Darum funktioniert jeder Mob aus jeder Mod ohne eigene Liste. */
public final class MobLoot {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Öfter wird nie gewürfelt. Bei mehr Mobs zählt jeder Wurf entsprechend mehrfach, das hält den Server schnell. */
    private static final int MAX_ROLLS = 32;
    private static final GameProfile KILLER = new GameProfile(
            UUID.nameUUIDFromBytes("schwarzesloch".getBytes(StandardCharsets.UTF_8)), "[SchwarzesLoch]");

    private MobLoot() {}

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

    /** Beute, die im Spiel nicht in der Beutetabelle steht, zum Beispiel der Netherstern des Withers. */
    private static LootTable extra(ServerLevel level, EntityType<?> type) {
        ResourceLocation mob = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        return table(level, ResourceKey.create(Registries.LOOT_TABLE, SchwarzesLoch.id("extra/" + mob.getNamespace() + "/" + mob.getPath())));
    }

    private static LootTable table(ServerLevel level, ResourceKey<LootTable> key) {
        return level.getServer().reloadableRegistries().getLootTable(key);
    }

    public static boolean hasLoot(ServerLevel level, EntityType<?> type) {
        LivingEntity mob = create(level, type);
        return mob != null && (table(level, mob.getLootTable()) != LootTable.EMPTY || extra(level, type) != LootTable.EMPTY);
    }

    static void roll(ServerLevel level, BlockPos pos, LivingEntity mob, long kills, double factor, int looting, int luck, ObjLongConsumer<ItemStack> out) {
        int rolls = (int) Math.min(MAX_ROLLS, kills);
        double weight = factor * kills / rolls;
        FakePlayer killer = FakePlayerFactory.get(level, KILLER);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        if (looting > 0) {
            // Glück drückt auch die Zufallszahl des Plünderungsbonus, im Schnitt von 1/2 auf 1/(Hochzahl + 1). Mehr Stufen gleichen das aus.
            int boosted = (int) Math.round(looting * (HoleMath.luckExponent(luck) + 1) / 2);
            sword.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.LOOTING), boosted);
        }
        killer.setItemSlot(EquipmentSlot.MAINHAND, sword);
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
            LootTable[] tables = {table(level, mob.getLootTable()), extra(level, mob.getType())};
            RandomSource random = luck > 0 ? new LuckyRandom(level.random, HoleMath.luckExponent(luck)) : level.random;
            for (LootTable table : tables) {
                if (table == LootTable.EMPTY) {
                    continue;
                }
                for (int i = 0; i < rolls; i++) {
                    for (ItemStack stack : table.getRandomItems(params, random)) {
                        double amount = stack.getCount() * weight;
                        long whole = (long) amount;
                        if (level.random.nextDouble() < amount - whole) {
                            whole++;
                        }
                        if (whole > 0 && !stack.isEmpty()) {
                            out.accept(stack, whole);
                        }
                    }
                }
            }
        } finally {
            killer.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
    }

    /**
     * Beutetabellen prüfen ihre Chance mit {@code nextFloat() < chance}. Kleinere Zahlen lassen seltene Beute darum öfter fallen.
     * Die Mengen der normalen Beute laufen über {@code nextInt} und bleiben gleich, nur der Plünderungsbonus braucht einen Ausgleich.
     */
    private record LuckyRandom(RandomSource inner, double exponent) implements RandomSource {
        @Override
        public RandomSource fork() {
            return new LuckyRandom(inner.fork(), exponent);
        }

        @Override
        public PositionalRandomFactory forkPositional() {
            return inner.forkPositional();
        }

        @Override
        public void setSeed(long seed) {
            inner.setSeed(seed);
        }

        @Override
        public int nextInt() {
            return inner.nextInt();
        }

        @Override
        public int nextInt(int bound) {
            return inner.nextInt(bound);
        }

        @Override
        public long nextLong() {
            return inner.nextLong();
        }

        @Override
        public boolean nextBoolean() {
            return inner.nextBoolean();
        }

        @Override
        public float nextFloat() {
            return (float) Math.pow(inner.nextFloat(), exponent);
        }

        @Override
        public double nextDouble() {
            return inner.nextDouble();
        }

        @Override
        public double nextGaussian() {
            return inner.nextGaussian();
        }
    }
}
