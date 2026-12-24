package io.github.stanis360.luftschloss.job;

import io.github.stanis360.luftschloss.Luftschloss;
import io.github.stanis360.luftschloss.build.Model;
import io.github.stanis360.luftschloss.plan.Plan;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

/** Alle laufenden Baustellen und die letzten fertigen Gebäude je Spieler. */
public final class Sites extends SavedData {
    private static final int HISTORY = 5;
    private static final int ACTIVE = 4;

    private final List<Site> active = new ArrayList<>();
    private final List<Site> done = new ArrayList<>();

    public static Sites of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(Sites::new, Sites::load), Luftschloss.ID);
    }

    /** Startet ein Gebäude. Liefert die Fehlermeldung oder null. */
    @Nullable
    public Component start(ServerPlayer player, Plan plan, BlockPos pos, Rotation rotation, @Nullable GlobalPos link) {
        ServerLevel level = player.serverLevel();
        Model model = Model.of(plan);
        if (model.solid == 0) {
            return Component.translatable("luftschloss.error.empty");
        }
        if (active.stream().filter(site -> site.owner.equals(player.getUUID())).count() >= ACTIVE) {
            return Component.translatable("luftschloss.error.busy");
        }
        if (pos.getY() + model.max.getY() >= level.getMaxBuildHeight() || pos.getY() + model.min.getY() < level.getMinBuildHeight()) {
            return Component.translatable("luftschloss.error.height");
        }
        boolean paid = !Luftschloss.FREE.get() && !player.hasInfiniteMaterials();
        active.add(new Site(player.getUUID(), GlobalPos.of(level.dimension(), pos), rotation, plan, paid, link, Site.foundation(level, pos, rotation, plan)));
        setDirty();
        return null;
    }

    /** Macht das neueste Gebäude dieses Spielers rückgängig, auch wenn es noch im Bau ist. */
    public boolean undo(ServerPlayer player) {
        for (int i = active.size() - 1; i >= 0; i--) {
            Site site = active.get(i);
            if (site.owner.equals(player.getUUID()) && !site.undoing()) {
                site.undo();
                setDirty();
                return true;
            }
        }
        for (int i = done.size() - 1; i >= 0; i--) {
            Site site = done.get(i);
            if (site.owner.equals(player.getUUID())) {
                done.remove(i);
                site.undo();
                active.add(site);
                setDirty();
                return true;
            }
        }
        return false;
    }

    public boolean busy(ServerPlayer player) {
        return active.stream().anyMatch(site -> site.owner.equals(player.getUUID()));
    }

    public void tick(MinecraftServer server) {
        if (active.isEmpty()) {
            return;
        }
        setDirty();
        for (Iterator<Site> it = active.iterator(); it.hasNext(); ) {
            Site site = it.next();
            ServerPlayer player = server.getPlayerList().getPlayer(site.owner);
            // Ohne den Besitzer ruht die Baustelle, denn sein Inventar bezahlt sie
            if (player == null || !player.isAlive() || player.level().dimension() != site.origin.dimension() || !site.tick(player, player.serverLevel())) {
                continue;
            }
            it.remove();
            finish(player, site);
        }
    }

    private void finish(ServerPlayer player, Site site) {
        player.displayClientMessage(Component.translatable(site.undoing() ? "luftschloss.undone" : "luftschloss.done"), true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.6f, site.undoing() ? 0.8f : 1.2f);
        if (site.undoing()) {
            return;
        }
        done.add(site);
        List<Site> own = done.stream().filter(other -> other.owner.equals(site.owner)).toList();
        if (own.size() > HISTORY) {
            done.remove(own.getFirst());
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag running = new ListTag();
        active.forEach(site -> running.add(site.save()));
        tag.put("active", running);
        ListTag finished = new ListTag();
        done.forEach(site -> finished.add(site.save()));
        tag.put("done", finished);
        return tag;
    }

    private static Sites load(CompoundTag tag, HolderLookup.Provider registries) {
        Sites sites = new Sites();
        for (String key : new String[] {"active", "done"}) {
            for (Tag entry : tag.getList(key, Tag.TAG_COMPOUND)) {
                Site site = Site.load((CompoundTag) entry, registries.lookupOrThrow(Registries.BLOCK));
                if (site != null) {
                    (key.equals("active") ? sites.active : sites.done).add(site);
                }
            }
        }
        return sites;
    }
}
