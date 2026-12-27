package io.github.stanis360.sternweber.block;

import io.github.stanis360.sternweber.ModContent;
import io.github.stanis360.sternweber.beast.StarBeast;
import io.github.stanis360.sternweber.logic.StarColor;
import io.github.stanis360.sternweber.magic.Progress;
import io.github.stanis360.sternweber.magic.Zap;
import io.github.stanis360.sternweber.net.FxPayload;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Merkt sich das andere Tor und schickt hindurch, wer in den Ring tritt. */
public final class GateBlockEntity extends BlockEntity {
    /** Mitte und Halbmesser der Öffnung in Blöcken. */
    public static final double CENTER = 2.45;
    public static final double RADIUS = 2.12;
    private static final double HALF_DEPTH = 0.5;
    private static final String LINK = "link";
    /** Alle geladenen Tore, damit ein Sternentier einen Weg findet. */
    private static final Map<ResourceKey<Level>, Set<GateBlockEntity>> LOADED = new HashMap<>();

    @Nullable
    private GlobalPos link;
    /** Wer gerade angekommen ist, muss erst heraustreten, bevor es zurückgeht. */
    private final Set<UUID> guests = new HashSet<>();

    public GateBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.GATE_ENTITY.get(), pos, state);
    }

    public static void clear() {
        LOADED.clear();
    }

    /** Geladene Tore in dieser Welt, die höchstens so weit entfernt sind. */
    public static List<GateBlockEntity> near(ServerLevel level, BlockPos pos, double reach) {
        List<GateBlockEntity> near = new ArrayList<>();
        for (GateBlockEntity gate : LOADED.getOrDefault(level.dimension(), Set.of())) {
            if (gate.level == level && gate.link != null && gate.worldPosition.closerThan(pos, reach)) {
                near.add(gate);
            }
        }
        return near;
    }

    @Nullable
    public GlobalPos link() {
        return link;
    }

    /** Die Farbe zeigt, in welche Welt das Tor führt. */
    @Nullable
    public StarColor color() {
        return link == null ? null : link.dimension() == Level.NETHER ? StarColor.RED : link.dimension() == Level.END ? StarColor.VIOLET
                : link.dimension() == Level.OVERWORLD ? StarColor.GREEN : StarColor.BLUE;
    }

    public Direction facing() {
        return getBlockState().getValue(GateBlock.FACING);
    }

    /** Die Öffnung im Ring. */
    private AABB opening() {
        boolean wide = facing().getAxis() == Direction.Axis.Z;
        double side = RADIUS - 0.2;
        Vec3 center = Vec3.atBottomCenterOf(worldPosition).add(0, CENTER, 0);
        return new AABB(center, center).inflate(wide ? side : HALF_DEPTH, RADIUS, wide ? HALF_DEPTH : side);
    }

    /** Platz vor dem Ring, notfalls dahinter oder auf dem Fuß des Tors, damit niemand ins Leere fällt. */
    private Vec3 exit(ServerLevel at, Entity entity) {
        for (Direction side : new Direction[] {facing(), facing().getOpposite()}) {
            for (int down = 0; down <= 1; down++) {
                BlockPos pos = worldPosition.relative(side).below(down);
                Vec3 to = Vec3.atBottomCenterOf(pos).add(Vec3.atLowerCornerOf(side.getNormal()).scale(0.2));
                boolean floor = !at.getBlockState(pos.below()).getCollisionShape(at, pos.below()).isEmpty();
                if (floor && at.noCollision(entity, entity.getDimensions(entity.getPose()).makeBoundingBox(to).deflate(0.01))) {
                    return to;
                }
            }
        }
        return Vec3.atBottomCenterOf(worldPosition).add(0, 5 / 16.0, 0);
    }

    /** Wo ein Sternentier das Tor betritt und verlässt. */
    public Vec3 step() {
        return Vec3.atBottomCenterOf(worldPosition).add(0, 5 / 16.0, 0);
    }

    // ---- Verbinden

    @Nullable
    public static GateBlockEntity at(MinecraftServer server, @Nullable GlobalPos pos) {
        ServerLevel level = pos == null ? null : server.getLevel(pos.dimension());
        return level != null && level.getBlockEntity(pos.pos()) instanceof GateBlockEntity gate ? gate : null;
    }

    private GlobalPos here() {
        return GlobalPos.of(level.dimension(), worldPosition);
    }

    public void linkWith(ServerLevel server, GateBlockEntity other) {
        unlink(server);
        other.unlink(server);
        setLink(other.here());
        other.setLink(here());
        for (GateBlockEntity gate : List.of(this, other)) {
            Vec3 center = Vec3.atBottomCenterOf(gate.worldPosition).add(0, CENTER, 0);
            FxPayload.send((ServerLevel) gate.level, FxPayload.Kind.NOVA, gate.color(), center, center.add(0, 0.3, 0), 40);
        }
    }

    public void unlink(ServerLevel server) {
        GateBlockEntity other = at(server.getServer(), link);
        if (other != null && here().equals(other.link)) {
            other.setLink(null);
        }
        setLink(null);
    }

    private void setLink(@Nullable GlobalPos to) {
        link = to;
        setChanged();
        if (level instanceof ServerLevel server) {
            server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public Component describe() {
        if (link == null) {
            return Component.translatable("message.sternweber.gate.open").withStyle(ChatFormatting.GOLD);
        }
        return Component.translatable("message.sternweber.gate.leads", world(link), link.pos().getX(), link.pos().getY(), link.pos().getZ())
                .withStyle(ChatFormatting.LIGHT_PURPLE);
    }

    private static Component world(GlobalPos pos) {
        var id = pos.dimension().location();
        return Component.translatableWithFallback("dimension.sternweber." + id.getPath(), id.getPath());
    }

    // ---- Reisen

    public void serverTick(ServerLevel server) {
        if (link == null) {
            guests.clear();
            return;
        }
        List<Entity> inside = server.getEntitiesOfClass(Entity.class, opening(), GateBlockEntity::mayTravel);
        guests.retainAll(inside.stream().map(Entity::getUUID).collect(Collectors.toSet()));
        for (Entity entity : inside) {
            if (!guests.contains(entity.getUUID()) && !travel(server, entity)) {
                return;
            }
        }
    }

    /** Monster bleiben draußen, sonst käme der halbe Nether auf die Insel. */
    private static boolean mayTravel(Entity entity) {
        return entity.isAlive() && !entity.isSpectator() && !entity.isPassenger() && !(entity instanceof StarBeast)
                && !(entity instanceof LivingEntity living && Zap.isEnemy(living)) && entity.canUsePortal(true);
    }

    private boolean travel(ServerLevel from, Entity entity) {
        GateBlockEntity other = at(from.getServer(), link);
        if (other == null || !here().equals(other.link)) {
            setLink(null);
            return false;
        }
        ServerLevel to = (ServerLevel) other.level;
        Vec3 exit = other.exit(to, entity);
        Vec3 start = entity.position();
        StarColor there = color();
        other.guests.add(entity.getUUID());
        Entity moved = entity.changeDimension(new DimensionTransition(to, exit, Vec3.ZERO, other.facing().toYRot(), entity.getXRot(),
                DimensionTransition.PLACE_PORTAL_TICKET));
        if (moved != null) {
            moved.resetFallDistance();
            if (moved instanceof ServerPlayer player) {
                Progress.award(player, "gate");
            }
            flash(from, start, there);
            flash(to, exit, other.color());
        }
        return true;
    }

    static void flash(ServerLevel level, Vec3 at, @Nullable StarColor color) {
        FxPayload.send(level, FxPayload.Kind.NOVA, color == null ? StarColor.WHITE : color, at.add(0, 0.8, 0), at.add(0, 1, 0), 14);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_TELEPORT, SoundSource.BLOCKS, 0.6f, 1.3f);
    }

    /** Für ein Sternentier, das mit seiner Ladung hindurchläuft. */
    public static void flash(Collection<GateBlockEntity> gates) {
        gates.forEach(gate -> flash((ServerLevel) gate.level, gate.step(), gate.color()));
    }

    // ---- Laden und Speichern

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel) {
            LOADED.computeIfAbsent(level.dimension(), d -> new HashSet<>()).add(this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        forget();
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        forget();
    }

    private void forget() {
        if (level instanceof ServerLevel) {
            LOADED.getOrDefault(level.dimension(), new HashSet<>()).remove(this);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (link != null) {
            GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, link).ifSuccess(saved -> tag.put(LINK, saved));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        link = tag.contains(LINK) ? GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get(LINK)).result().orElse(null) : null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
