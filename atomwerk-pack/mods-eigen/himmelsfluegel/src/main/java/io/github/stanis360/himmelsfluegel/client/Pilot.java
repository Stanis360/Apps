package io.github.stanis360.himmelsfluegel.client;

import io.github.stanis360.himmelsfluegel.WingConfig;
import io.github.stanis360.himmelsfluegel.logic.Mode;
import io.github.stanis360.himmelsfluegel.logic.Trick;
import io.github.stanis360.himmelsfluegel.logic.WingMath;
import io.github.stanis360.himmelsfluegel.net.WingAction;
import io.github.stanis360.himmelsfluegel.net.WingAction.Op;
import io.github.stanis360.himmelsfluegel.wings.Dash;
import io.github.stanis360.himmelsfluegel.wings.Flight;
import io.github.stanis360.himmelsfluegel.wings.Wearing;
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
    private static final int DOUBLE_TAP = 7;
    private static final int ORDER_TICKS = 5;
    static int ticks;
    /** So lange wird schon die Taste für den Heimflug gehalten. */
    static int homeHeld;
    static double speed;
    static double speedBefore;
    /** Springt beim Dash auf 1 und klingt ab, für Sichtfeld und Tempostreifen. */
    static float kick;
    static float kickBefore;

    private static Vec3 velocity = Vec3.ZERO;
    private static int flaps;
    private static boolean jumped;
    private static boolean both;
    /** Vor, zurück, links, rechts: was gerade gedrückt ist, was zuletzt getippt wurde und wie lange das her ist. */
    private static boolean[] down = new boolean[4];
    private static int tapDown = -1;
    private static int tapAge = 100;
    private static int orderForward;
    private static int orderSide;
    private static int orderUp;
    private static int orderAge = 100;
    private static Vec3 dashWay = Vec3.ZERO;
    /** Nach dem Dash geht es im Schweben weiter. */
    private static boolean hoverAgain;

    private Pilot() {}

    static void reset() {
        velocity = Vec3.ZERO;
        homeHeld = 0;
        speed = speedBefore = 0;
        kick = kickBefore = 0;
        hoverAgain = false;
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
        tapAge++;
        boolean tapped = tapped(input);
        boolean dashKey = false;
        while (HimmelsfluegelClient.DASH.consumeClick()) {
            dashKey = true;
        }

        if (player.getAbilities().flying) {
            if (dashKey) {
                int up = input.jumping == input.shiftKeyDown ? 0 : input.jumping ? 1 : -1;
                order(both(input.up, input.down), both(input.left, input.right), up);
            } else if (tapped && WingConfig.DOUBLE_TAP.get() && flight.mode != Mode.HOVER) {
                // Beim Schweben baut man, da soll kein Doppeltipp einen wegstoßen.
                order(tapDown == 0 ? 1 : tapDown == 1 ? -1 : 0, tapDown == 2 ? 1 : tapDown == 3 ? -1 : 0, 0);
            }
            fly(player, wings, flight, input);
        } else {
            both = false;
            hoverAgain = false;
            orderAge = ORDER_TICKS + 1;
            if (player.mayFly()) {
                enter(flight, Mode.NONE);
            } else {
                glide(player, flight, input, jumpPressed);
            }
        }
    }

    private static int both(boolean plus, boolean minus) {
        return plus == minus ? 0 : plus ? 1 : -1;
    }

    /** Ob gerade eine Bewegungstaste zum zweiten Mal kurz nacheinander gedrückt wurde, {@link #tapDown} sagt welche. */
    private static boolean tapped(Input input) {
        boolean[] now = {input.up, input.down, input.left, input.right};
        boolean twice = false;
        for (int i = 0; i < now.length; i++) {
            if (now[i] && !down[i]) {
                twice = i == tapDown && tapAge <= DOUBLE_TAP;
                tapDown = i;
                // Ein dritter Tipp zählt neu.
                tapAge = twice ? 100 : 0;
            }
        }
        down = now;
        return twice;
    }

    /** Merkt den gewünschten Dash kurz vor, falls der vorige noch läuft. */
    private static void order(int forward, int side, int up) {
        orderForward = forward;
        orderSide = side;
        orderUp = up;
        orderAge = 0;
    }

    private static void startDash(LocalPlayer player, Flight flight) {
        orderAge = ORDER_TICKS + 1;
        hoverAgain = flight.mode == Mode.HOVER;
        dashWay = Dash.way(player.getYRot(), player.getXRot(), orderForward, orderSide, orderUp);
        velocity = player.getDeltaMovement();
        Mode mode = Dash.mode(orderForward, orderSide);
        flight.dash(mode);
        PacketDistributor.sendToServer(new WingAction(Op.MODE, mode.ordinal()));
        Wearing.dashSound(player);
        kick = 1;
    }

    private static void fly(LocalPlayer player, Wings wings, Flight flight, Input input) {
        boolean pressed = input.jumping && input.shiftKeyDown;
        boolean toggled = pressed && !both;
        both = pressed;
        boolean stuck = flight.mode.dashes() && flight.modeTicks > 1 && player.horizontalCollision && player.position().distanceToSqr(player.xo, player.yo, player.zo) < 0.01;
        if (flight.mode.dashes() && (flight.modeTicks > WingMath.DASH_TICKS || stuck)) {
            enter(flight, Mode.NONE);
        }
        if (orderAge <= ORDER_TICKS) {
            orderAge++;
            if (wings.uses(Trick.DASH) && flight.dashCooldown == 0 && flight.dashes >= 1) {
                startDash(player, flight);
            }
        }
        boolean fast = wings.uses(Trick.BOOST) && Minecraft.getInstance().options.keySprint.isDown() && input.forwardImpulse > 0 && flight.windy();
        if (flight.mode.dashes()) {
            // Wer dabei weiter Boost hält, behält sein Tempo, sonst läuft der alte Schwung langsam aus.
            velocity = fast ? velocity.lerp(player.getLookAngle().scale(WingMath.boostSpeed(wings.stage()) / 20), 0.16) : velocity.scale(0.95);
            if (player.horizontalCollision) {
                velocity = new Vec3(velocity.x * 0.3, velocity.y, velocity.z * 0.3);
            }
            player.setDeltaMovement(Dash.step(velocity, dashWay, wings.stage(), flight.modeTicks));
            return;
        }
        if (fast) {
            hoverAgain = false;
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
        boolean hover = flight.mode == Mode.HOVER || hoverAgain;
        hoverAgain = false;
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
        kickBefore = kick;
        kick = kick < 0.02f ? 0 : kick * 0.82f;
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
