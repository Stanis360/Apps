package io.github.stanis360.albtraumfaenger.entity;

import io.github.stanis360.albtraumfaenger.ModContent;
import io.github.stanis360.albtraumfaenger.block.CatcherBlockEntity;
import io.github.stanis360.albtraumfaenger.logic.DreamMath;
import io.github.stanis360.albtraumfaenger.logic.Fear;
import io.github.stanis360.albtraumfaenger.logic.Nightmare;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Der Albtraum. Er hängt im Netz, kämpft oder liegt erschöpft am Boden.
 *
 * <p>Der Kampf kostet Mut statt Leben: Rüstung und Waffen spielen keine Rolle, nur Bewegung und Zielen. Verletzt wird der
 * Albtraum allein durch seine eigenen Schatten, wenn man sie zurückschlägt.
 */
public final class NightmareEntity extends Entity {
    public enum State {
        HANGING, AWAKE, BEATEN, LEAVING
    }

    /** Was der Albtraum gerade ankündigt. */
    public enum Cue {
        NONE, HUSH, LISTEN, PULL
    }

    private static final EntityDataAccessor<Integer> FEARS = SynchedEntityData.defineId(NightmareEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DEPTH = SynchedEntityData.defineId(NightmareEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(NightmareEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CUE = SynchedEntityData.defineId(NightmareEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HEALTH = SynchedEntityData.defineId(NightmareEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COURAGE = SynchedEntityData.defineId(NightmareEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MAX_COURAGE = SynchedEntityData.defineId(NightmareEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DREAMER = SynchedEntityData.defineId(NightmareEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(NightmareEntity.class, EntityDataSerializers.FLOAT);

    private static final int NOBODY = -1;
    /** So weit darf sich der Träumer entfernen. */
    private static final double ARENA = 20;
    /** Wer sich so weit weg zaubert, hat den Kampf verlassen und wird nicht zurückgeholt. */
    private static final double FAR_AWAY = 80;
    private static final int GIVE_UP_TICKS = 100;
    private static final int LEAVING_TICKS = 30;
    private static final int SAFE_TICKS = 25;
    private static final int FIRST_PAUSE = 50;
    private static final int HUSH_TICKS = 26;
    private static final int LISTEN_TICKS = 40;
    private static final double TREMBLE = 0.12;
    private static final int PULL_TICKS = 70;
    private static final float PULL_RADIUS = 2;

    @Nullable
    private CatcherBlockEntity catcher;
    @Nullable
    private UUID dreamer;
    private int alone;
    private int pause;
    private int turn;
    private int cueTicks;
    private int spared;
    private int leaving;
    private Vec3 stand = Vec3.ZERO;
    private Vec3 still = Vec3.ZERO;

    /** Nur zum Zeichnen: Ticks seit dem letzten Treffer. */
    public int hitTime = 100;
    private int lastHealth = -1;

    public NightmareEntity(EntityType<? extends NightmareEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public static NightmareEntity hang(ServerLevel level, CatcherBlockEntity catcher, Nightmare dream, boolean beaten) {
        NightmareEntity entity = new NightmareEntity(ModContent.NIGHTMARE_ENTITY.get(), level);
        entity.catcher = catcher;
        entity.entityData.set(FEARS, Fear.pack(dream.fears()));
        entity.entityData.set(DEPTH, dream.depth());
        entity.entityData.set(SIZE, bodySize(catcher.tier()));
        entity.entityData.set(HEALTH, DreamMath.health(dream.depth(), dream.fears().size()));
        entity.setYRot(catcher.facing().toYRot());
        entity.setPos(entity.netPosition());
        if (beaten) {
            entity.setState(State.BEATEN);
            entity.setPos(entity.restPosition());
        }
        level.addFreshEntity(entity);
        return entity;
    }

    /** Größere Fänger fangen größere Albträume. */
    private static float bodySize(int tier) {
        return 0.85f + DreamMath.ringRadius(tier) * 0.33f;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FEARS, 0).define(DEPTH, 1).define(STATE, 0).define(CUE, 0).define(HEALTH, 1)
                .define(COURAGE, 0).define(MAX_COURAGE, 0).define(DREAMER, NOBODY).define(SIZE, 1f);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SIZE.equals(key)) {
            refreshDimensions();
        }
        if (HEALTH.equals(key)) {
            if (lastHealth > health()) {
                hitTime = 0;
            }
            lastHealth = health();
        }
    }

    // ---------------------------------------------------------------- Zustand

    public List<Fear> fears() {
        return Fear.unpack(entityData.get(FEARS));
    }

    public int depth() {
        return entityData.get(DEPTH);
    }

    public State state() {
        return State.values()[entityData.get(STATE)];
    }

    private void setState(State state) {
        entityData.set(STATE, state.ordinal());
    }

    public Cue cue() {
        return Cue.values()[entityData.get(CUE)];
    }

    private void setCue(Cue cue, int ticks) {
        entityData.set(CUE, cue.ordinal());
        cueTicks = ticks;
    }

    public int health() {
        return entityData.get(HEALTH);
    }

    public int maxHealth() {
        return DreamMath.health(depth(), Math.max(1, fears().size()));
    }

    public int courage() {
        return entityData.get(COURAGE);
    }

    public int maxCourage() {
        return entityData.get(MAX_COURAGE);
    }

    public float size() {
        return entityData.get(SIZE);
    }

    public boolean isDreamer(Player player) {
        return entityData.get(DREAMER) == player.getId();
    }

    public Component title() {
        List<Fear> fears = fears();
        return fears.isEmpty() ? getName() : new Nightmare(fears, depth()).title();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return super.getDimensions(pose).scale(size());
    }

    private Vec3 front() {
        return Vec3.atLowerCornerOf(catcher.facing().getNormal());
    }

    private Vec3 netPosition() {
        return catcher.ringCenter().add(front().scale(0.15)).subtract(0, getBbHeight() / 2, 0);
    }

    /** Hier liegt er erschöpft, vor dem Nachttisch. */
    private Vec3 restPosition() {
        Vec3 spot = Vec3.atBottomCenterOf(catcher.getBlockPos()).add(front().scale(1.4 + size() * 0.6));
        double ground = Arena.ground(level(), spot.x, spot.y, spot.z);
        return new Vec3(spot.x, Double.isNaN(ground) ? spot.y : ground, spot.z);
    }

    private Vec3 heart() {
        return position().add(0, getBbHeight() / 2, 0);
    }

    // ---------------------------------------------------------------- Ablauf

    @Override
    public void tick() {
        super.tick();
        hitTime++;
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (state() == State.LEAVING) {
            setPos(position().add(0, 0.05, 0));
            if (++leaving > LEAVING_TICKS) {
                discard();
            }
            return;
        }
        if (catcher == null || catcher.isRemoved()) {
            discard();
            return;
        }
        switch (state()) {
            case HANGING -> glideTo(netPosition(), 0.2);
            case AWAKE -> fight(level);
            case BEATEN -> glideTo(restPosition(), 0.12);
            default -> { }
        }
    }

    private void glideTo(Vec3 goal, double share) {
        setPos(position().lerp(goal, share));
    }

    public void startFight(ServerPlayer player, int courage) {
        if (state() != State.HANGING) {
            return;
        }
        dreamer = player.getUUID();
        entityData.set(DREAMER, player.getId());
        entityData.set(COURAGE, courage);
        entityData.set(MAX_COURAGE, courage);
        entityData.set(HEALTH, maxHealth());
        setState(State.AWAKE);
        stand = player.onGround() ? player.position() : restPosition().add(front().scale(3));
        pause = FIRST_PAUSE;
        turn = 0;
        spared = 0;
        alone = 0;
        sound(voice(), 1.5f, 0.7f);
    }

    private void fight(ServerLevel level) {
        ServerPlayer player = dreamer == null ? null : level.getServer().getPlayerList().getPlayer(dreamer);
        if (player == null || !player.isAlive() || player.level() != level || player.distanceTo(this) > FAR_AWAY) {
            // Er wartet kurz, dann schläft er im Netz wieder ein. Der Kampf lässt sich neu beginnen.
            if (++alone > GIVE_UP_TICKS) {
                calmDown();
            }
            return;
        }
        alone = 0;
        spared = Math.max(0, spared - 1);
        // Er löst sich vom Netz und schwebt davor hin und her, auf Augenhöhe des Träumers.
        Vec3 side = new Vec3(-front().z, 0, front().x);
        double sway = Math.sin(tickCount * 0.035) * (1.2 + size());
        double height = 1.1 + size() * 0.25 + Math.sin(tickCount * 0.08) * 0.3;
        Vec3 goal = restPosition().add(front().scale(0.4)).add(side.scale(sway)).add(0, height, 0);
        glideTo(goal, 0.12);
        Vec3 look = player.position().subtract(position());
        setYRot(Mth.rotLerp(0.3f, getYRot(), (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90));
        if (keepInArena(player) || cue(player)) {
            return;
        }
        if (--pause <= 0) {
            pause = DreamMath.pause(depth()) + (turn++ % 2 == 0 ? volley(player) : special(level, player));
        }
    }

    private void calmDown() {
        clearAttacks();
        setCue(Cue.NONE, 0);
        entityData.set(DREAMER, NOBODY);
        entityData.set(HEALTH, maxHealth());
        setState(State.HANGING);
        dreamer = null;
    }

    /** Wer flieht oder ins Nichts stürzt, den zieht der Fänger zurück. Das kostet Mut, aber nie Sachen. */
    private boolean keepInArena(ServerPlayer player) {
        Vec3 center = Vec3.atBottomCenterOf(catcher.getBlockPos());
        if (player.position().subtract(center).horizontalDistance() < ARENA && player.getY() > center.y - 10) {
            if (player.onGround()) {
                stand = player.position();
            }
            return false;
        }
        boolean firm = stand.distanceTo(center) < ARENA && !Double.isNaN(Arena.ground(level(), stand.x, stand.y, stand.z));
        Vec3 back = firm ? stand : restPosition().add(0, 0.1, 0);
        player.teleportTo(back.x, back.y, back.z);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();
        scare(player);
        return true;
    }

    // ---------------------------------------------------------------- Angriffe

    /** Schatten, die auf den Träumer zufliegen. Zurückgeschlagen verletzen sie den Albtraum. */
    private int volley(ServerPlayer player) {
        int count = DreamMath.volley(depth());
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * (i + 0.5) / count;
            Vec3 side = new Vec3(-front().z, 0, front().x).scale(Math.cos(angle) * size() * 1.4);
            shoot(player, heart().add(side).add(0, Math.sin(angle) * size() * 0.9, 0), 14 + i * 12, 1);
        }
        sound(SoundEvents.ILLUSIONER_CAST_SPELL, 1, 0.6f);
        return 30 + count * 12;
    }

    private void shoot(ServerPlayer player, Vec3 from, int delay, double speed) {
        OrbEntity orb = new OrbEntity(ModContent.ORB_ENTITY.get(), level());
        orb.prepare(this, player, from, delay, DreamMath.orbSpeed(depth()) * speed, fears().get(random.nextInt(fears().size())));
        level().addFreshEntity(orb);
    }

    private int special(ServerLevel level, ServerPlayer player) {
        List<Fear> fears = fears();
        int depth = depth();
        sound(voice(), 1.2f, 0.8f + random.nextFloat() * 0.3f);
        switch (fears.get(random.nextInt(fears.size()))) {
            case DARK -> {
                int count = 4 + depth / 20;
                double start = random.nextDouble() * Math.PI * 2;
                for (int i = 0; i < count; i++) {
                    double angle = start + Math.PI * 2 * i / count;
                    shoot(player, player.getEyePosition().add(Math.cos(angle) * 6, 0.4, Math.sin(angle) * 6), 24 + i * 13, 0.75);
                }
                return 40 + count * 13;
            }
            case DEEP -> {
                int count = 1 + depth / 25;
                Vec3 center = restPosition();
                for (int i = 0; i < count; i++) {
                    omen(player, OmenEntity.Kind.WAVE, center, 22, 14 + i * 26);
                }
                return 40 + count * 26;
            }
            case FIRE -> {
                int count = 3 + depth / 12;
                for (int i = 0; i < count; i++) {
                    // Die erste Glut zielt genau, die übrigen streuen um den Träumer.
                    double angle = random.nextDouble() * Math.PI * 2;
                    double far = i == 0 ? 0 : 1 + random.nextDouble() * 3.5;
                    omen(player, OmenEntity.Kind.EMBER, player.position().add(Math.cos(angle) * far, 0, Math.sin(angle) * far), 1.7f, 28 + i * 7);
                }
                return 30 + count * 7;
            }
            case HEIGHT -> {
                int fuse = Math.max(32, 56 - depth / 4);
                omen(player, OmenEntity.Kind.REFUGE, refuge(player), 1.8f, fuse);
                return fuse + 10;
            }
            case SILENCE -> {
                setCue(Cue.HUSH, HUSH_TICKS);
                sound(SoundEvents.SCULK_SHRIEKER_SHRIEK, 0.7f, 1.4f);
                return 10;
            }
            default -> {
                setCue(Cue.PULL, PULL_TICKS);
                omen(player, OmenEntity.Kind.MAW, restPosition().add(front().scale(1.5)), PULL_RADIUS, PULL_TICKS);
                return 10;
            }
        }
    }

    /** Eine Stelle mit festem Boden, die man rechtzeitig erreichen kann. */
    private Vec3 refuge(ServerPlayer player) {
        Vec3 center = Vec3.atBottomCenterOf(catcher.getBlockPos());
        for (int attempt = 0; attempt < 24; attempt++) {
            // Zuerst im Blickfeld suchen, damit man sie auch sieht.
            double spread = attempt < 12 ? 1.3 : Math.PI;
            double angle = Math.toRadians(player.getYRot() + 90) + (random.nextDouble() * 2 - 1) * spread;
            double far = 3 + random.nextDouble() * 3;
            Vec3 spot = player.position().add(Math.cos(angle) * far, 0, Math.sin(angle) * far);
            double ground = Arena.ground(level(), spot.x, spot.y, spot.z);
            if (!Double.isNaN(ground) && Math.abs(ground - player.getY()) <= 1.1 && spot.subtract(center).horizontalDistance() < ARENA - 3) {
                return new Vec3(spot.x, ground, spot.z);
            }
        }
        return player.position();
    }

    private void omen(ServerPlayer player, OmenEntity.Kind kind, Vec3 where, float radius, int fuse) {
        double ground = Arena.ground(level(), where.x, where.y, where.z);
        OmenEntity omen = new OmenEntity(ModContent.OMEN_ENTITY.get(), level());
        omen.prepare(this, player, kind, new Vec3(where.x, Double.isNaN(ground) ? player.getY() : ground, where.z), radius, fuse);
        level().addFreshEntity(omen);
    }

    /** Laufende Ankündigung. Solange sie läuft, greift er nicht anders an. */
    private boolean cue(ServerPlayer player) {
        if (cue() == Cue.NONE) {
            return false;
        }
        if (cue() == Cue.LISTEN && player.position().subtract(still).horizontalDistance() > TREMBLE) {
            sound(SoundEvents.WARDEN_SONIC_BOOM, 0.8f, 1.3f);
            setCue(Cue.NONE, 0);
            scare(player);
            return true;
        }
        if (--cueTicks <= 0) {
            if (cue() == Cue.HUSH) {
                still = player.position();
                setCue(Cue.LISTEN, LISTEN_TICKS);
                sound(SoundEvents.WARDEN_LISTENING, 1.5f, 1);
            } else {
                setCue(Cue.NONE, 0);
            }
        }
        return true;
    }

    // ---------------------------------------------------------------- Treffer

    /** Der Träumer verliert Mut. */
    public void scare(ServerPlayer player) {
        if (state() != State.AWAKE || spared > 0 || !player.getUUID().equals(dreamer)) {
            return;
        }
        spared = SAFE_TICKS;
        entityData.set(COURAGE, courage() - 1);
        player.playNotifySound(SoundEvents.PHANTOM_BITE, SoundSource.HOSTILE, 1, 0.8f);
        if (courage() > 0) {
            return;
        }
        clearAttacks();
        sound(voice(), 2, 1.3f);
        player.displayClientMessage(Component.translatable("message.albtraumfaenger.lost"), true);
        if (catcher != null) {
            catcher.fightLost(player);
        }
        farewell(false);
    }

    /** Ein zurückgeschlagener Schatten hat getroffen. */
    public void crack() {
        if (state() != State.AWAKE) {
            return;
        }
        entityData.set(HEALTH, health() - 1);
        sound(SoundEvents.AMETHYST_CLUSTER_BREAK, 1.5f, 0.7f);
        sound(SoundEvents.PHANTOM_HURT, 1.2f, 0.6f);
        if (level() instanceof ServerLevel level) {
            Vec3 heart = heart();
            level.sendParticles(ParticleTypes.WITCH, heart.x, heart.y, heart.z, 24, size() * 0.4, size() * 0.4, size() * 0.4, 0.2);
        }
        if (health() > 0) {
            return;
        }
        setBeaten();
        if (catcher != null && dreamer != null && level().getPlayerByUUID(dreamer) instanceof ServerPlayer player) {
            player.displayClientMessage(Component.translatable("message.albtraumfaenger.beaten"), true);
            catcher.fightWon(player);
        }
    }

    public void setBeaten() {
        clearAttacks();
        setCue(Cue.NONE, 0);
        setState(State.BEATEN);
        sound(SoundEvents.PHANTOM_DEATH, 1.5f, 0.6f);
    }

    /** Er löst sich auf, mit Splittern oder mit Herzen. */
    public void farewell(boolean friendly) {
        setCue(Cue.NONE, 0);
        setState(State.LEAVING);
        if (level() instanceof ServerLevel level) {
            Vec3 heart = heart();
            level.sendParticles(friendly ? ParticleTypes.HEART : ParticleTypes.END_ROD, heart.x, heart.y, heart.z, friendly ? 12 : 40,
                    size() * 0.5, size() * 0.5, size() * 0.5, friendly ? 0 : 0.12);
        }
        sound(friendly ? SoundEvents.ALLAY_AMBIENT_WITH_ITEM : SoundEvents.AMETHYST_BLOCK_BREAK, 1.2f, 0.9f);
    }

    private void clearAttacks() {
        for (Entity entity : level().getEntities(this, getBoundingBox().inflate(48), e -> e instanceof OrbEntity || e instanceof OmenEntity)) {
            if (entity instanceof OrbEntity orb && orb.belongsTo(this) || entity instanceof OmenEntity omen && omen.belongsTo(this)) {
                entity.discard();
            }
        }
    }

    private SoundEvent voice() {
        return switch (fears().getFirst()) {
            case DARK -> SoundEvents.PHANTOM_AMBIENT;
            case DEEP -> SoundEvents.ELDER_GUARDIAN_AMBIENT_LAND;
            case FIRE -> SoundEvents.BLAZE_AMBIENT;
            case HEIGHT -> SoundEvents.PHANTOM_SWOOP;
            case SILENCE -> SoundEvents.WARDEN_NEARBY_CLOSER;
            case HUNGER -> SoundEvents.HOGLIN_ANGRY;
        };
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.HOSTILE, volume, pitch);
    }

    // ---------------------------------------------------------------- Anklicken

    @Override
    public boolean isPickable() {
        return state() == State.HANGING || state() == State.BEATEN;
    }

    /** Linksklick: im Netz wecken, erschöpft auflösen. */
    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        if (attacker instanceof ServerPlayer player && catcher != null) {
            if (state() == State.BEATEN) {
                catcher.claim(player, false);
            } else if (state() == State.HANGING) {
                catcher.wake(player);
            }
        }
        return true;
    }

    /** Rechtsklick: zähmen. */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !isPickable()) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer server && catcher != null) {
            if (state() == State.BEATEN) {
                catcher.claim(server, true);
            } else {
                catcher.wake(server);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96 * 96;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    public BlockPos home() {
        return catcher == null ? blockPosition() : catcher.getBlockPos();
    }
}
