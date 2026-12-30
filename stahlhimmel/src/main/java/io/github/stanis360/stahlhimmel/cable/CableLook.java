package io.github.stanis360.stahlhimmel.cable;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Form aller Rohre in einem Block, als Quader in Pixeln. Modell, Trefferfläche und Durchleuchten benutzen dieselben Quader.
 *
 * <p>{@code faces[lane]}: an welchen Seiten das Rohr anliegt. {@code arms[lane]}: Bit {@code seite * 6 + richtung}, wohin es auf einer Seite
 * weiterläuft. {@code corners}: dieselben Bits, wenn es dort um eine Außenkante geht. {@code exits}: Richtungen, in denen es an ein Gerät, ein
 * Funkstück oder ein Rohr in der Wand anschließt. {@code ends}: davon die Geräte. {@code modes}: je Richtung zwei Bits, {@link EndConfig.Mode}.
 */
public record CableLook(int[] faces, int inside, long[] arms, long[] corners, int[] exits, int[] ends, int[] modes, int[] tiers) {
    public enum Part { BODY, RING, FLANGE, LIGHT }

    /** {@code skip}: Seiten, die im Inneren liegen und niemand sieht. {@code dir} nur bei Anschlüssen an Geräte. */
    public record Box(float x0, float y0, float z0, float x1, float y1, float z1, Part part, int lane, Direction face, Direction dir, int mode, int skip) {}

    private static final Direction[] DIRECTIONS = Direction.values();
    private static final float HALF = 1.2f;
    private static final float CAP = 1.48f;

    public static CableLook empty() {
        int n = Lane.ALL.length;
        return new CableLook(new int[n], 0, new long[n], new long[n], new int[n], new int[n], new int[n], new int[n]);
    }

    public static long arm(Direction face, Direction to) {
        return 1L << face.ordinal() * 6 + to.ordinal();
    }

    public static int bit(Direction d) {
        return 1 << d.ordinal();
    }

    public static boolean has(int mask, Direction d) {
        return (mask & bit(d)) != 0;
    }

    public int mode(int lane, Direction d) {
        return modes[lane] >> d.ordinal() * 2 & 3;
    }

    public List<Box> boxes() {
        List<Box> out = new ArrayList<>();
        for (int lane = 0; lane < faces.length; lane++) {
            if (faces[lane] != 0) {
                surface(out, lane);
            }
        }
        return out;
    }

    /** Rohre in der Wand, mitten im Block. */
    public List<Box> hidden() {
        List<Box> out = new ArrayList<>();
        for (int lane = 0; lane < faces.length; lane++) {
            if ((inside >> lane & 1) == 0) {
                continue;
            }
            float o = Lane.ALL[lane].offset;
            Span node = new Span();
            for (Axis axis : Axis.values()) {
                node.set(axis, o - HALF, o + HALF);
            }
            node.add(out, Part.BODY, lane, null, null, 0, exits[lane]);
            for (Direction d : DIRECTIONS) {
                if (has(exits[lane], d)) {
                    Span arm = new Span();
                    for (Axis axis : Axis.values()) {
                        arm.set(axis, o - HALF, o + HALF);
                    }
                    arm.toEdge(d, o + sign(d) * HALF, 0);
                    arm.add(out, Part.BODY, lane, null, null, 0, bit(d) | bit(d.getOpposite()));
                    if (has(ends[lane], d)) {
                        Span cap = new Span();
                        for (Axis axis : Axis.values()) {
                            cap.set(axis, o - CAP, o + CAP);
                        }
                        cap.atEdge(d, 0, 1.6f);
                        cap.add(out, Part.LIGHT, lane, null, d, mode(lane, d), 0);
                    }
                }
            }
        }
        return out;
    }

    private void surface(List<Box> out, int lane) {
        float o = Lane.ALL[lane].offset;
        // Jede Farbe liegt einen Hauch höher, damit sich Kreuzungen nicht flimmernd überlagern.
        float height = 2 + lane * 0.04f;
        int mask = faces[lane];
        long arms = this.arms[lane];
        // Anschlüsse laufen über die erste Seite, auf der sie flach liegen können.
        for (Direction d : DIRECTIONS) {
            if (has(exits[lane], d) && !has(mask, d)) {
                Direction via = tangential(mask, d);
                if (via != null) {
                    arms |= arm(via, d);
                }
            }
        }
        for (Direction face : DIRECTIONS) {
            if (!has(mask, face)) {
                continue;
            }
            int around = (int) (arms >> face.ordinal() * 6) & 63;
            Direction top = face.getOpposite();
            Span node = new Span().depth(face, 0, height).across(face, o, HALF);
            node.add(out, Part.BODY, lane, face, null, 0, around | bit(face));
            for (Direction d : DIRECTIONS) {
                if (!has(around, d)) {
                    continue;
                }
                boolean corner = (corners[lane] & arm(face, d)) != 0;
                float beyond = corner ? height : 0;
                int skip = bit(face) | bit(d.getOpposite()) | (corner ? 0 : bit(d));
                Span arm = new Span().depth(face, 0, height).across(face, o, HALF);
                arm.toEdge(d, o + sign(d) * HALF, beyond);
                arm.add(out, Part.BODY, lane, face, null, 0, skip);
                // Jede Stufe über der ersten bekommt einen Ring, immer nur auf einer Seite der Mitte.
                if (d.getAxisDirection() == AxisDirection.NEGATIVE || !has(around, d.getOpposite())) {
                    for (int ring = 1; ring < tiers[lane]; ring++) {
                        Span band = new Span().depth(face, 0, height + 0.22f).across(face, o, HALF + 0.22f);
                        band.atEdge(d, 0.5f + (ring - 1) * 0.8f, 0.95f + (ring - 1) * 0.8f);
                        band.add(out, Part.RING, lane, face, null, 0, bit(face));
                    }
                }
            }
        }
        for (Direction d : DIRECTIONS) {
            boolean exit = has(exits[lane], d);
            Direction back = d.getOpposite();
            Direction via = tangential(mask, d);
            if (exit && !has(mask, d) && via == null || d.getAxisDirection() == AxisDirection.POSITIVE && has(mask, d) && has(mask, back) && via == null) {
                Span riser = new Span();
                riser.across(d, o, HALF);
                riser.depth(back, height, has(mask, d) ? 16 - height : 16);
                riser.add(out, Part.BODY, lane, back, null, 0, bit(d) | bit(back));
            }
            if (!exit || !has(ends[lane], d)) {
                continue;
            }
            int mode = mode(lane, d);
            Direction face = has(mask, d) ? d : via != null ? via : back;
            Span flange = new Span();
            Span light = new Span();
            flange.across(d, o, CAP);
            light.across(d, o, HALF + 0.12f);
            if (via != null && !has(mask, d)) {
                flange.depth(via, 0, height + 0.3f);
                light.depth(via, 0, height + 0.13f);
            }
            flange.atEdge(d, 0, 1);
            light.atEdge(d, 1, 1.6f);
            flange.add(out, Part.FLANGE, lane, face, d, mode, bit(d));
            light.add(out, Part.LIGHT, lane, face, d, mode, bit(d));
        }
    }

    private static Direction tangential(int mask, Direction d) {
        for (Direction face : DIRECTIONS) {
            if (has(mask, face) && face.getAxis() != d.getAxis()) {
                return face;
            }
        }
        return null;
    }

    private static int sign(Direction d) {
        return d.getAxisDirection().getStep();
    }

    public static VoxelShape shape(List<Box> boxes) {
        VoxelShape shape = Shapes.empty();
        for (Box b : boxes) {
            if (b.part == Part.BODY || b.part == Part.FLANGE) {
                shape = Shapes.joinUnoptimized(shape, Shapes.box(clamp(b.x0), clamp(b.y0), clamp(b.z0), clamp(b.x1), clamp(b.y1), clamp(b.z1)),
                        net.minecraft.world.phys.shapes.BooleanOp.OR);
            }
        }
        return shape.optimize();
    }

    private static double clamp(float v) {
        return Math.clamp(v, 0, 16) / 16.0;
    }

    private static final class Span {
        private final float[] lo = new float[3];
        private final float[] hi = new float[3];

        void set(Axis axis, float a, float b) {
            lo[axis.ordinal()] = Math.min(a, b);
            hi[axis.ordinal()] = Math.max(a, b);
        }

        /** Von der Seite {@code face} aus nach innen. */
        Span depth(Direction face, float a, float b) {
            if (face.getAxisDirection() == AxisDirection.POSITIVE) {
                set(face.getAxis(), 16 - a, 16 - b);
            } else {
                set(face.getAxis(), a, b);
            }
            return this;
        }

        Span across(Direction face, float middle, float half) {
            for (Axis axis : Axis.values()) {
                if (axis != face.getAxis()) {
                    set(axis, middle - half, middle + half);
                }
            }
            return this;
        }

        void toEdge(Direction d, float from, float beyond) {
            set(d.getAxis(), from, d.getAxisDirection() == AxisDirection.POSITIVE ? 16 + beyond : -beyond);
        }

        void atEdge(Direction d, float a, float b) {
            depth(d, a, b);
        }

        void add(List<Box> out, Part part, int lane, Direction face, Direction dir, int mode, int skip) {
            out.add(new Box(lo[0], lo[1], lo[2], hi[0], hi[1], hi[2], part, lane, face, dir, mode, skip));
        }
    }
}
