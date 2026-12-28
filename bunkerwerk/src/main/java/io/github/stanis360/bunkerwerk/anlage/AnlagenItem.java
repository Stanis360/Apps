package io.github.stanis360.bunkerwerk.anlage;

import io.github.stanis360.bunkerwerk.item.WerksBlockItem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Setzt große Anlagen als Ganzes und rückt sie so zurecht, dass sie an der angeklickten Stelle Platz finden. */
public final class AnlagenItem extends WerksBlockItem {
    /** Wo eine Anlage hinkäme. Ohne {@code fehler} passt sie. */
    public record Platz(BlockPos kern, Direction vorn, @Nullable String fehler) {}

    public AnlagenItem(Block b, Properties p) {
        super(b, p);
    }

    public AnlagenBlock anlage() {
        return (AnlagenBlock) getBlock();
    }

    public static Platz platz(AnlagenBlock b, BlockPlaceContext c) {
        BlockPos wo = c.getClickedPos();
        Direction blick = c.getHorizontalDirection();
        // Der Bohrer schaut vom Spieler weg in den Stein, alles andere zum Spieler hin
        boolean bohrer = b.id.equals("tunnelbohrer");
        List<Direction> richtungen = bohrer ? List.of(blick, blick.getClockWise(), blick.getCounterClockWise(), blick.getOpposite()) : List.of(blick.getOpposite());
        BlockPos ideal = wo.relative(blick).above(c.getClickedFace() == Direction.DOWN ? -1 : 1);
        List<BlockPos> stellen = new ArrayList<>();
        BlockPos.betweenClosed(wo.offset(-1, -1, -1), wo.offset(1, 1, 1)).forEach(p -> stellen.add(p.immutable()));
        stellen.sort(Comparator.comparingDouble(p -> p.distSqr(ideal)));
        boolean raum = false;
        for (Direction d : richtungen) {
            for (BlockPos k : stellen) {
                if (frei(c.getLevel(), k)) {
                    raum = true;
                    if (!bohrer || BohrerBE.steinDavor(c.getLevel(), k, d)) {
                        return new Platz(k, d, null);
                    }
                }
            }
        }
        return new Platz(ideal, richtungen.getFirst(), raum ? "text.bunkerwerk.anlage.kein_stein" : "text.bunkerwerk.anlage.kein_platz");
    }

    private static boolean frei(Level l, BlockPos kern) {
        for (BlockPos p : BlockPos.betweenClosed(kern.offset(-1, -1, -1), kern.offset(1, 1, 1))) {
            if (!l.isInWorldBounds(p) || !l.getBlockState(p).canBeReplaced()) {
                return false;
            }
        }
        return l.isUnobstructed(null, net.minecraft.world.phys.shapes.Shapes.create(net.minecraft.world.phys.AABB.encapsulatingFullBlocks(kern.offset(-1, -1, -1), kern.offset(1, 1, 1))));
    }

    @Override
    public InteractionResult place(BlockPlaceContext c) {
        if (!anlage().gross) {
            return super.place(c);
        }
        Platz z = platz(anlage(), c);
        Player p = c.getPlayer();
        if (z.fehler != null) {
            if (p != null) {
                p.displayClientMessage(Component.translatable(z.fehler).withStyle(ChatFormatting.GOLD), true);
            }
            return InteractionResult.FAIL;
        }
        return super.place(new Verschoben(c, z));
    }

    /** Dieselbe Handlung, aber auf den Kern gezielt. */
    private static final class Verschoben extends BlockPlaceContext {
        private final Platz platz;

        Verschoben(BlockPlaceContext c, Platz z) {
            super(c.getLevel(), c.getPlayer(), c.getHand(), c.getItemInHand(), new net.minecraft.world.phys.BlockHitResult(c.getClickLocation(), c.getClickedFace(), c.getClickedPos(), c.isInside()));
            platz = z;
        }

        @Override
        public BlockPos getClickedPos() {
            return platz == null ? super.getClickedPos() : platz.kern;
        }

        @Override
        public boolean canPlace() {
            return true;
        }
    }

    @Nullable
    @Override
    protected BlockState getPlacementState(BlockPlaceContext c) {
        return c instanceof Verschoben v ? anlage().defaultBlockState().setValue(AnlagenBlock.SEITE, v.platz.vorn) : super.getPlacementState(c);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) {
        super.appendHoverText(s, c, l, f);
        if (anlage().gross) {
            l.add(Component.translatable("text.bunkerwerk.anlage.gross").withStyle(ChatFormatting.DARK_GRAY));
        }
        CustomData d = s.get(DataComponents.CUSTOM_DATA);
        if (d != null && c.registries() != null) {
            CompoundTag t = d.copyTag();
            if (t.getLong("strom") > 0) {
                l.add(Component.translatable("text.bunkerwerk.strom", Zahl.kurz(t.getLong("strom"))).withStyle(ChatFormatting.AQUA));
            }
            for (var e : t.getList("tanks", 10)) {
                var fl = net.neoforged.neoforge.fluids.FluidStack.parseOptional(c.registries(), (CompoundTag) e);
                if (!fl.isEmpty()) {
                    l.add(Component.translatable("text.bunkerwerk.fluid", fl.getHoverName(), Zahl.eimer(fl.getAmount())).withStyle(ChatFormatting.AQUA));
                }
            }
            if (t.getDouble("tunnel") >= 1) {
                l.add(Component.translatable("text.bunkerwerk.bohrer.tiefe", (int) t.getDouble("tunnel")).withStyle(ChatFormatting.AQUA));
            }
        }
    }
}
