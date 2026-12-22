package io.github.stanis360.inselfang.client;

import io.github.stanis360.inselfang.FangConfig;
import io.github.stanis360.inselfang.Inselfang;
import io.github.stanis360.inselfang.ModContent;
import io.github.stanis360.inselfang.block.Candidate;
import io.github.stanis360.inselfang.block.WinchBlockEntity;
import io.github.stanis360.inselfang.block.WinchIndex;
import io.github.stanis360.inselfang.net.HookPayload;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Findet heraus, auf welche treibende Insel der Spieler gerade schaut, und zeigt sie am Fadenkreuz an. */
final class SkyAim {
    static final ResourceLocation LAYER = Inselfang.id("aim");

    record Target(WinchBlockEntity winch, Candidate candidate) {}

    private SkyAim() {}

    /** Winden, deren Himmel gezeichnet wird. */
    static List<WinchBlockEntity> winches(Player player) {
        return WinchIndex.all(player.level()).stream()
                .filter(w -> !w.isRemoved() && w.getBlockPos().closerThan(player.blockPosition(), HookPayload.RANGE * 2))
                .sorted(Comparator.comparingDouble(w -> w.getBlockPos().distSqr(player.blockPosition())))
                .limit(FangConfig.SKY_WINCHES.get()).toList();
    }

    @Nullable
    static Target find(float partialTick) {
        Player player = Minecraft.getInstance().player;
        if (player == null || !player.isHolding(ModContent.HARPOON.get()) || !FangConfig.SHOW_SKY.get()) {
            return null;
        }
        Vec3 eye = player.getEyePosition(partialTick);
        Vec3 look = player.getViewVector(partialTick);
        double time = player.level().getGameTime() + partialTick;
        // Was hinter echten Blöcken liegt, ist nicht im Visier.
        double blocked = player.level().clip(new ClipContext(eye, eye.add(look.scale(200)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                .getLocation().distanceTo(eye);
        Target best = null;
        double bestScore = Double.MAX_VALUE;
        for (WinchBlockEntity winch : winches(player)) {
            if (!winch.getBlockPos().closerThan(player.blockPosition(), HookPayload.RANGE)) {
                continue;
            }
            for (Candidate candidate : winch.candidates()) {
                double radius = candidate.island().radius() * candidate.scale(time);
                Vec3 to = candidate.position(winch.getBlockPos(), winch.facing(), time).subtract(eye);
                double along = to.dot(look);
                if (along <= 0 || blocked < along - radius) {
                    continue;
                }
                // Etwas Spielraum, damit auch winzige Inseln leicht zu treffen sind.
                double miss = to.subtract(look.scale(along)).length() / (radius * 1.05 + along * 0.02);
                if (miss < 1 && miss * along < bestScore) {
                    bestScore = miss * along;
                    best = new Target(winch, candidate);
                }
            }
        }
        return best;
    }

    static void shoot() {
        Target target = find(1);
        Player player = Minecraft.getInstance().player;
        if (target != null) {
            PacketDistributor.sendToServer(new HookPayload(target.winch.getBlockPos(), target.candidate.id(), player != null && player.isShiftKeyDown()));
        } else if (player != null) {
            boolean winch = WinchIndex.nearest(player.level(), player.blockPosition(), HookPayload.RANGE) != null;
            player.displayClientMessage(Component.translatable(winch ? "message.inselfang.no_target" : "message.inselfang.no_winch"), true);
        }
    }

    static Component goalText(WinchBlockEntity winch, Candidate candidate, boolean salvage) {
        if (candidate.island().size() > winch.tier()) {
            return Component.translatable("message.inselfang.too_heavy");
        }
        if (winch.phase() != WinchBlockEntity.Phase.READY) {
            return Component.translatable("message.inselfang.busy");
        }
        return Component.translatable("gui.inselfang.goal." + winch.goalFor(candidate.island(), salvage).name().toLowerCase(Locale.ROOT));
    }

    static void renderHud(GuiGraphics g, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui || minecraft.screen != null || minecraft.player == null) {
            return;
        }
        Target target = find(delta.getGameTimeDeltaPartialTick(true));
        if (target == null) {
            return;
        }
        Font font = minecraft.font;
        Candidate c = target.candidate;
        Component name = c.island().kind().title();
        Component detail = Component.translatable("gui.inselfang.detail", Component.translatable("gui.inselfang.rarity." + c.island().rarity().ordinal()), c.island().size());
        Component goal = goalText(target.winch, c, minecraft.player.isShiftKeyDown());
        int width = Math.max(font.width(name), Math.max(font.width(detail), font.width(goal))) + 14;
        int x = g.guiWidth() / 2 - width / 2;
        int y = g.guiHeight() / 2 + 14;
        int color = 0xFF000000 | c.island().rarity().color;
        g.fill(x, y, x + width, y + 37, 0xC80E1A2A);
        g.fill(x, y, x + 2, y + 37, color);
        g.drawString(font, name, x + 8, y + 4, color, false);
        g.drawString(font, detail, x + 8, y + 14, 0xFFB9C9DA, false);
        g.drawString(font, goal, x + 8, y + 25, 0xFFFFD9A0, false);
        // Ecken um das Fadenkreuz zeigen, dass etwas im Visier ist.
        int cx = g.guiWidth() / 2;
        int cy = g.guiHeight() / 2;
        for (int sx : new int[] {-1, 1}) {
            for (int sy : new int[] {-1, 1}) {
                int px = cx + sx * 9;
                int py = cy + sy * 9;
                g.fill(Math.min(px, px - sx * 4), py, Math.max(px, px - sx * 4), py + 1, color);
                g.fill(px, Math.min(py, py - sy * 4), px + 1, Math.max(py, py - sy * 4) + 1, color);
            }
        }
    }
}
