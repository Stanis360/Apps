package io.github.stanis360.sternweber.beast;

import io.github.stanis360.sternweber.block.LoomBlockEntity;
import io.github.stanis360.sternweber.logic.BeastKind;
import io.github.stanis360.sternweber.logic.BeastMath;
import io.github.stanis360.sternweber.logic.StarMath;
import io.github.stanis360.sternweber.net.FxPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

/** Alle Sternentiere eines Webstuhls. */
public final class Beasts {
    public static final int MAX = 24;
    private static final String TAG = "beasts";

    private final LoomBlockEntity loom;
    private final List<Beast> all = new ArrayList<>();
    private int nextId = 1;

    public Beasts(LoomBlockEntity loom) {
        this.loom = loom;
    }

    public List<Beast> all() {
        return all;
    }

    @Nullable
    public Beast get(int id) {
        return all.stream().filter(beast -> beast.id() == id).findAny().orElse(null);
    }

    public void tick(ServerLevel level) {
        for (int i = 0; i < all.size(); i++) {
            all.get(i).tick(level, loom, i);
        }
        if (!all.isEmpty() && level.getGameTime() % 20 == 0) {
            loom.setChanged();
        }
    }

    public void hide() {
        all.forEach(Beast::hide);
    }

    /** Der kleinste Stern, der zum Rufen reicht, 0 wenn keiner im Beutel ist. */
    public int callStar(BeastKind kind) {
        for (int size = BeastMath.CALL_SIZE; size <= StarMath.MAX_SIZE; size++) {
            if (loom.pouch().count(kind.color, size) > 0) {
                return size;
            }
        }
        return 0;
    }

    @Nullable
    public Beast call(BeastKind kind, Player player) {
        boolean free = player.hasInfiniteMaterials();
        int size = callStar(kind);
        if (all.size() >= MAX || !free && (size == 0 || !loom.spendLight(BeastMath.CALL_LIGHT))) {
            return null;
        }
        if (size > 0) {
            loom.pouch().take(kind.color, size);
        }
        Beast beast = Beast.create(kind);
        beast.setId(nextId++);
        beast.setOwner(player.getUUID());
        beast.feed(StarMath.starPower(Math.max(size, BeastMath.CALL_SIZE)));
        all.add(beast);
        if (loom.getLevel() instanceof ServerLevel level) {
            Vec3 center = Vec3.atCenterOf(loom.getBlockPos());
            FxPayload.send(level, FxPayload.Kind.NOVA, kind.color, center, center.add(0, 0.3, 0), 30);
        }
        loom.setChanged();
        return beast;
    }

    /** Füttert den größten Stern der passenden Farbe, der noch nicht am Himmel hängt. */
    public boolean feed(Beast beast) {
        int size = loom.pouch().best(beast.kind().color);
        if (size == 0 || beast.level() >= BeastMath.MAX_LEVEL || !loom.pouch().take(beast.kind().color, size)) {
            return false;
        }
        beast.feed(StarMath.starPower(size));
        loom.setChanged();
        return true;
    }

    public void rest(Beast beast) {
        beast.toggleRest();
        loom.setChanged();
    }

    /** Verabschiedet ein Tier. Was es trägt, bekommt der Spieler. */
    public void release(Beast beast, Player player) {
        beast.hide();
        all.remove(beast);
        for (ItemStack stack : beast.cargo()) {
            while (!stack.isEmpty()) {
                ItemHandlerHelper.giveItemToPlayer(player, stack.split(stack.getMaxStackSize()));
            }
        }
        loom.setChanged();
    }

    public void wish(Beast beast, int slot, ItemStack stack, int count, boolean hold) {
        beast.wish(slot, stack, count, hold);
        loom.setChanged();
    }

    /** @return Name der Meldung, null wenn es das Tier nicht mehr gibt */
    @Nullable
    public String show(ServerLevel level, int id, BlockPos pos, Direction side) {
        Beast beast = get(id);
        loom.setChanged();
        return beast == null ? null : beast.show(level, loom, pos, side);
    }

    public ListTag save(HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        all.forEach(beast -> list.add(beast.save(registries)));
        return list;
    }

    public void save(CompoundTag tag, HolderLookup.Provider registries) {
        if (!all.isEmpty()) {
            tag.put(TAG, save(registries));
            tag.putInt("next_beast", nextId);
        }
    }

    /** Liest nur, was gespeichert wurde. Das Update zum Client enthält keine Tiere. */
    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        hide();
        all.clear();
        for (Tag entry : tag.getList(TAG, Tag.TAG_COMPOUND)) {
            all.add(Beast.load((CompoundTag) entry, registries));
        }
        nextId = Math.max(1, tag.getInt("next_beast"));
    }
}
