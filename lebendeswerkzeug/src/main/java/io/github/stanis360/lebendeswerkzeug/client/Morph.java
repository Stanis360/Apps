package io.github.stanis360.lebendeswerkzeug.client;

import io.github.stanis360.lebendeswerkzeug.tool.Digging;
import io.github.stanis360.lebendeswerkzeug.tool.Life;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Das Werkzeug in der Hand nimmt die Form an, die zum Ziel passt: Spitzhacke, Axt, Schaufel oder Schwert. */
final class Morph {
    private static final float SPEED = 0.45f;
    private static float[][] now = copy(Critter.FORMS[Critter.PICKAXE]);
    private static float[][] before = copy(now);
    private static int form = Critter.PICKAXE;
    static int ticks;
    /** Wohin es schaut, von -1 bis 1. Im Menü folgt es der Maus. */
    static float lookX;
    static float lookY;
    private static float wantX;
    private static float wantY;

    private Morph() {}

    private static float[][] copy(float[][] from) {
        float[][] to = new float[from.length][];
        for (int i = 0; i < from.length; i++) {
            to[i] = from[i].clone();
        }
        return to;
    }

    static void tick(Minecraft minecraft) {
        ticks++;
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }
        if (Life.is(minecraft.player.getMainHandItem())) {
            form = target(minecraft, form);
        }
        before = copy(now);
        float[][] goal = Critter.FORMS[form];
        for (int i = 0; i < now.length; i++) {
            for (int k = 0; k < now[i].length; k++) {
                now[i][k] += (goal[i][k] - now[i][k]) * SPEED;
            }
        }
        if (!(minecraft.screen instanceof ToolScreen)) {
            if (minecraft.level.random.nextInt(35) == 0) {
                wantX = minecraft.level.random.nextFloat() * 2 - 1;
                wantY = minecraft.level.random.nextFloat() * 1.2f - 0.6f;
            }
            lookX += (wantX - lookX) * 0.4f;
            lookY += (wantY - lookY) * 0.4f;
        }
    }

    private static int target(Minecraft minecraft, int old) {
        HitResult hit = minecraft.hitResult;
        if (hit instanceof EntityHitResult entity && entity.getEntity() instanceof LivingEntity) {
            return Critter.SWORD;
        }
        if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
            BlockState state = minecraft.level.getBlockState(block.getBlockPos());
            if (state.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
                return Critter.SHOVEL;
            }
            if (state.is(BlockTags.MINEABLE_WITH_AXE) || state.is(BlockTags.LEAVES) || Digging.isRipe(state)) {
                return Critter.AXE;
            }
            if (state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                return Critter.PICKAXE;
            }
        }
        return old;
    }

    static float[][] head(float partial) {
        float[][] out = copy(now);
        for (int i = 0; i < out.length; i++) {
            for (int k = 0; k < out[i].length; k++) {
                out[i][k] = Mth.lerp(partial, before[i][k], now[i][k]);
            }
        }
        return out;
    }
}
