package io.github.stanis360.himmelsfluegel.client;

import io.github.stanis360.himmelsfluegel.logic.Mode;
import io.github.stanis360.himmelsfluegel.logic.Trick;
import io.github.stanis360.himmelsfluegel.logic.WingMath;
import io.github.stanis360.himmelsfluegel.net.WingAction;
import io.github.stanis360.himmelsfluegel.net.WingAction.Op;
import io.github.stanis360.himmelsfluegel.wings.Flight;
import io.github.stanis360.himmelsfluegel.wings.Wings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Steuert den eigenen Spieler. Bewegung berechnet in Minecraft immer der Client, der Server prüft nur. */
final class Pilot {
    private static final double HOVER_SPEED = 0.2;
    private static final double DIVE_SPEED = 3.2;
    private static final double ROLL_SPEED = 1.35;
    private static final int DOUBLE_TAP = 7;
    static int ticks;
    /** So lange wird schon die Taste für den Heimflug gehalten. */
    static int homeHeld;
    static double speed;
    static double speedBefore;

    private static Vec3 velocity = Vec3.ZERO;
    private static int flaps;
    private static boolean jumped;
    private static boolean both;
    private static int lastSide;
    private static int tapSide;
    private static int tapAge = 100;
    private static Vec3 rollWay = Vec3.ZERO;

    private Pilot() {}

    static void reset() {
        velocity = Vec3.ZERO;
        homeHeld = 0;
        speed = speedBefore = 0;
    }

    private static void enter(Flight flight, Mode mode) {
        if (flight.mode != mode) {
            flight.change(mode);
            PacketDistributor.sendToServer(new WingAction(Op.MODE, mode.ordinal()));
        }
    }

    /** Vor der Bewegung dieses Ticks. */
    static void steer(LocalPlayer player) {
        Wings wings = Wings.of(player);
        Flight flight = Flight.of(player);
        if (!wings.worn() || player.isSpectator() || player.isPassenger()) {
            if (flight.mode != Mode.NONE) {
                enter(flight, Mode.NONE);
            }
            return;
        }
        flight.tick(player, wings);
        Input input = player.input;
        boolean jumpPressed = input.jumping && !jumped;
        jumped = input.jumping;
        int side = input.leftImpulse > 0.1f ? 1 : input.leftImpulse < -0.1f ? -1 : 0;
        boolean tapped = false;
        tapAge++;
        if (side != lastSide && side != 0) {
            tapped = side == tapSide && tapAge <= DOUBLE_TAP;
            tapSide = side;
            tapAge = 0;
        }
        lastSide = side;

        if (player.getAbilities().flying) {
            fly(player, wings, flight, input, tapped ? side : 0);
        } else {
            both = false;
            if (player.mayFly()) {
                enter(flight, Mode.NONE);
            } else {
                glide(player, flight, input, jumpPressed);
            }
        }
    }

    private static void fly(LocalPlayer player, Wings wings, Flight flight, Input input, int roll) {
        boolean pressed = input.jumping && input.shiftKeyDown;
        boolean toggled = pressed && !both;
        both = pressed;
        if (flight.mode.rolls()) {
            if (flight.modeTicks <= WingMath.ROLL_TICKS) {
                double fade = 1 - (double) flight.modeTicks / (WingMath.ROLL_TICKS + 2);
                player.setDeltaMovement(velocity.scale(0.6).add(rollWay.scale(ROLL_SPEED * fade)));
                return;
            }
            enter(flight, Mode.NONE);
        }
        if (roll != 0 && wings.uses(Trick.ROLL) && flight.rollCooldown == 0) {
            float yaw = player.getYRot() * Mth.DEG_TO_RAD;
            rollWay = new Vec3(Mth.cos(yaw) * roll, 0, Mth.sin(yaw) * roll);
            velocity = player.getDeltaMovement();
            flight.rollCooldown = WingMath.ROLL_COOLDOWN;
            enter(flight, roll > 0 ? Mode.ROLL_LEFT : Mode.ROLL_RIGHT);
            return;
        }
        boolean fast = wings.uses(Trick.BOOST) && Minecraft.getInstance().options.keySprint.isDown() && input.forwardImpulse > 0 && flight.windy();
        if (fast) {
            boolean dive = wings.uses(Trick.DIVE) && input.shiftKeyDown && !input.jumping;
            if (!flight.mode.usesWind()) {
                velocity = player.getDeltaMovement();
            }
            enter(flight, dive ? Mode.DIVE : Mode.BOOST);
            Vec3 look = player.getLookAngle();
            Vec3 wanted = dive ? new Vec3(look.x * 0.8, -DIVE_SPEED, look.z * 0.8) : look.scale(WingMath.boostSpeed(wings.stage()) / 20);
            if (player.horizontalCollision) {
                velocity = new Vec3(velocity.x * 0.3, velocity.y, velocity.z * 0.3);
            }
            velocity = velocity.lerp(wanted, dive ? 0.3 : 0.16);
            player.setDeltaMovement(velocity);
            return;
        }
        boolean hover = flight.mode == Mode.HOVER;
        if (toggled && wings.uses(Trick.HOVER)) {
            hover = !hover;
        }
        if (hover) {
            enter(flight, Mode.HOVER);
            float yaw = player.getYRot() * Mth.DEG_TO_RAD;
            double x = input.leftImpulse * Mth.cos(yaw) - input.forwardImpulse * Mth.sin(yaw);
            double z = input.forwardImpulse * Mth.cos(yaw) + input.leftImpulse * Mth.sin(yaw);
            double y = pressed || input.jumping == input.shiftKeyDown ? 0 : input.jumping ? 1 : -1;
            // Die eigene Bewegung von Minecraft kommt gleich noch dazu, deshalb hier etwas weniger.
            player.setDeltaMovement(new Vec3(x, 0, z).normalize().scale(HOVER_SPEED).add(0, y * HOVER_SPEED * 0.5, 0));
            return;
        }
        enter(flight, Mode.NONE);
    }

    /** Stufe 1, oder wenn das freie Fliegen ausgeschaltet ist: flattern und gleiten. */
    private static void glide(LocalPlayer player, Flight flight, Input input, boolean jumpPressed) {
        if (player.onGround() || player.isInWater() || player.isInLava() || player.onClimbable() || player.isFallFlying()) {
            flaps = WingMath.FLAPS;
            enter(flight, Mode.NONE);
            return;
        }
        Vec3 move = player.getDeltaMovement();
        Vec3 look = player.getLookAngle();
        Vec3 ahead = new Vec3(look.x, 0, look.z).normalize();
        if (jumpPressed && flaps > 0) {
            flaps--;
            player.setDeltaMovement(move.x + ahead.x * 0.15, 0.55, move.z + ahead.z * 0.15);
            player.playSound(net.minecraft.sounds.SoundEvents.PHANTOM_FLAP, 0.6f, 1.4f);
            enter(flight, Mode.GLIDE);
            return;
        }
        if (input.jumping && move.y < 0) {
            Vec3 flat = new Vec3(move.x, 0, move.z).lerp(ahead.scale(input.forwardImpulse < 0 ? 0 : 0.46), 0.12);
            player.setDeltaMovement(flat.x, Math.max(move.y, -0.12), flat.z);
            enter(flight, Mode.GLIDE);
        } else if (flight.mode == Mode.GLIDE && !input.jumping && move.y < 0) {
            enter(flight, Mode.NONE);
        }
    }

    /** Nach der Bewegung: Tempo messen und den Heimflug zählen. */
    static void after(LocalPlayer player, boolean homeDown) {
        ticks++;
        speedBefore = speed;
        double now = player.position().distanceTo(new Vec3(player.xo, player.yo, player.zo)) * 20;
        speed += ((now > 200 ? 0 : now) - speed) * 0.3;
        Wings wings = Wings.of(player);
        if (homeDown && wings.uses(Trick.HOME) && Flight.of(player).homeCooldown == 0 && !player.isPassenger()) {
            if (++homeHeld >= WingMath.HOME_HOLD_TICKS) {
                homeHeld = 0;
                Flight.of(player).homeCooldown = WingMath.HOME_COOLDOWN;
                PacketDistributor.sendToServer(new WingAction(Op.FLY_HOME, 0));
            }
        } else {
            homeHeld = 0;
        }
    }
}
