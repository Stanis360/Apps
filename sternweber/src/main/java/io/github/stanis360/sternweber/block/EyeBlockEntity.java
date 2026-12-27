package io.github.stanis360.sternweber.block;

import com.mojang.authlib.GameProfile;
import io.github.stanis360.sternweber.ModContent;
import io.github.stanis360.sternweber.item.OwnSpells;
import io.github.stanis360.sternweber.logic.OwnSpell;
import io.github.stanis360.sternweber.logic.Shape;
import io.github.stanis360.sternweber.magic.OwnCasting;
import io.github.stanis360.sternweber.magic.Storage;
import io.github.stanis360.sternweber.net.SpellText;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** Hält den Zauber eines Sternenauges und wirkt ihn mit dem Licht des verbundenen Webstuhls. */
public final class EyeBlockEntity extends BlockEntity {
    /** Pausen in Ticks. 0 heißt: nur bei einem neuen Redstone-Signal. */
    private static final int[] PACES = {20, 40, 100, 200, 600, 0};
    private static final int TRAP_PACE = 600;
    private static final UUID NOBODY = UUID.fromString("5b0f0c7e-77a5-4b52-9d53-51e2a6c0a7e1");

    private OwnSpell spell = OwnSpell.EMPTY;
    @Nullable
    private GlobalPos loom;
    @Nullable
    private GlobalPos storage;
    private UUID owner = NOBODY;
    private String ownerName = "Sternenauge";
    private int pace = 1;
    private int timer;
    private boolean powered;
    private String problem = "";

    public EyeBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.EYE_ENTITY.get(), pos, state);
    }

    public OwnSpell spell() {
        return spell;
    }

    public String problem() {
        return problem;
    }

    public void setOwner(Player player) {
        owner = player.getUUID();
        ownerName = player.getGameProfile().getName();
        setChanged();
    }

    public void teach(OwnSpell newSpell, GlobalPos newLoom, Optional<GlobalPos> newStorage) {
        spell = newSpell;
        loom = newLoom;
        storage = newStorage.orElse(null);
        timer = 0;
        problem = "";
        sync();
    }

    public void nextPace() {
        pace = (pace + 1) % PACES.length;
        timer = 0;
        sync();
    }

    private int interval() {
        return spell.shape() == Shape.HOURGLASS && PACES[pace] > 0 ? Math.max(TRAP_PACE, PACES[pace]) : PACES[pace];
    }

    public Component describe() {
        if (spell.isEmpty()) {
            return Component.translatable("message.sternweber.eye_empty").withStyle(ChatFormatting.GOLD);
        }
        Component when = interval() == 0 ? Component.translatable("message.sternweber.eye_redstone")
                : Component.translatable("message.sternweber.eye_every", interval() / 20);
        var line = Component.translatable("message.sternweber.eye", SpellText.name(spell), when).withStyle(ChatFormatting.LIGHT_PURPLE);
        return problem.isEmpty() ? line : line.append(Component.literal(" ")).append(Component.translatable("message.sternweber." + problem).withStyle(ChatFormatting.GOLD));
    }

    private void sync() {
        setChanged();
        if (level instanceof ServerLevel server) {
            server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public void serverTick() {
        ServerLevel server = (ServerLevel) level;
        boolean signal = server.hasNeighborSignal(worldPosition);
        boolean rising = signal && !powered;
        powered = signal;
        if (spell.isEmpty()) {
            return;
        }
        int interval = interval();
        // Mit Zeittakt hält ein Redstone-Signal das Auge an.
        if (interval == 0 ? !rising : signal || ++timer < interval) {
            return;
        }
        timer = 0;
        String result = cast(server);
        String now = result == null || result.equals("nothing_happened") || result.equals("no_target") ? "" : result;
        if (!now.equals(problem)) {
            problem = now;
            setChanged();
        }
    }

    @Nullable
    public String cast(ServerLevel server) {
        ServerLevel home = loom == null ? null : server.getServer().getLevel(loom.dimension());
        if (home == null || !home.isLoaded(loom.pos()) || !(home.getBlockEntity(loom.pos()) instanceof LoomBlockEntity found)) {
            return "loom_gone";
        }
        if (!found.hasLight(spell.cost())) {
            return "no_light";
        }
        Direction facing = getBlockState().getValue(EyeBlock.FACING);
        FakePlayer player = FakePlayerFactory.get(server, new GameProfile(owner, ownerName));
        Vec3 center = Vec3.atCenterOf(worldPosition).add(0, 0.2, 0);
        Vec3 look = Vec3.atLowerCornerOf(facing.getNormal());
        boolean area = spell.harvestsOnly() || spell.shape() == Shape.TRIANGLE;
        Vec3 origin = area ? center : center.add(look.scale(0.6));
        player.setPos(origin.x, origin.y - player.getEyeHeight(), origin.z);
        player.setYRot(facing.getAxis().isHorizontal() ? facing.toYRot() : 0);
        player.setXRot(facing == Direction.UP ? -90 : facing == Direction.DOWN ? 90 : 0);
        String result = OwnCasting.cast(new OwnCasting.Caster(server, player, true, origin, look, found, () -> storage(server, found)), spell);
        if (result == null) {
            found.spendLight(spell.cost());
        }
        return result;
    }

    /** Die mit dem Stab gewählte Kiste, sonst eine direkt daneben, sonst das ME-Netz am Webstuhl. */
    @Nullable
    private IItemHandler storage(ServerLevel server, LoomBlockEntity found) {
        if (storage != null) {
            return Storage.at(server.getServer(), storage);
        }
        for (Direction side : Direction.values()) {
            BlockPos next = worldPosition.relative(side);
            if (server.isLoaded(next) && Storage.at(server, next) != null) {
                return Storage.at(server, next);
            }
        }
        return found.netItems();
    }

    private void write(CompoundTag tag) {
        OwnSpells.SPELL_CODEC.encodeStart(NbtOps.INSTANCE, spell).ifSuccess(t -> tag.put("spell", t));
        tag.putInt("pace", pace);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        write(tag);
        if (loom != null) {
            GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, loom).ifSuccess(t -> tag.put("loom", t));
        }
        if (storage != null) {
            GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, storage).ifSuccess(t -> tag.put("storage", t));
        }
        tag.putUUID("owner", owner);
        tag.putString("owner_name", ownerName);
        tag.putBoolean("powered", powered);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        spell = OwnSpells.SPELL_CODEC.parse(NbtOps.INSTANCE, tag.get("spell")).result().orElse(OwnSpell.EMPTY);
        pace = Math.floorMod(tag.getInt("pace"), PACES.length);
        loom = tag.contains("loom") ? GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get("loom")).result().orElse(null) : null;
        storage = tag.contains("storage") ? GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get("storage")).result().orElse(null) : null;
        if (tag.hasUUID("owner")) {
            owner = tag.getUUID("owner");
            ownerName = tag.getString("owner_name");
        }
        powered = tag.getBoolean("powered");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        write(tag);
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
