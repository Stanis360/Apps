package io.github.stanis360.leviathan.client;

import io.github.stanis360.leviathan.body.Body;
import io.github.stanis360.leviathan.body.Part;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** Schwimmbewegung: berechnet für jedes Teil, wo es gerade ist. */
final class Motion {
    private Motion() {}

    static Matrix4f[] of(Body body, float t) {
        Matrix4f[] moves = new Matrix4f[body.parts.size()];
        for (int i = 0; i < moves.length; i++) {
            Part part = body.parts.get(i);
            Matrix4f m = part.parent < 0 ? new Matrix4f() : new Matrix4f(moves[part.parent]);
            m.translate(part.pivotX, part.pivotY, part.pivotZ);
            move(m, body, part, t);
            moves[i] = m.translate(-part.pivotX, -part.pivotY, -part.pivotZ);
        }
        return moves;
    }

    private static void move(Matrix4f m, Body body, Part part, float t) {
        float a = part.amount;
        switch (part.move) {
            case STILL -> m.rotateZ(0.03f * Mth.sin(t * 0.5f));
            case SPINE -> {
                float u = part.side;
                float slope = (body.bend(u + 0.02f, t) - body.bend(u - 0.02f, t)) / (0.04f * body.length());
                float angle = (float) Math.atan(slope);
                // Schräge Abschnitte müssen länger sein, sonst klaffen dazwischen Lücken.
                float stretch = Mth.sqrt(1 + slope * slope) * 1.03f;
                if (body.vertical()) {
                    m.translate(0, body.bend(u, t), 0).rotateX(angle).scale(1, 1, stretch);
                } else {
                    m.translate(body.bend(u, t), 0, 0).rotateY(-angle).scale(1, 1, stretch);
                }
            }
            case FLAP -> m.rotateZ(part.side * (a * Mth.sin(t - part.phase) + 0.06f));
            case PADDLE -> m.rotateZ(part.side * a * Mth.sin(t * 0.8f - part.phase)).rotateY(part.side * a * 0.6f * Mth.cos(t * 0.8f - part.phase));
            case SWAY -> m.rotateX(a * Mth.sin(t * 0.9f - part.phase)).rotateZ(a * 0.7f * Mth.cos(t * 0.7f - part.phase * 1.3f));
            case PULSE -> {
                float s = Mth.sin(t);
                m.translate(0, 0.9f * Mth.sin(t - 0.8f), 0).scale(1 + 0.06f * s, 1 - 0.08f * s, 1 + 0.06f * s);
            }
            case NOD -> m.rotateX(a * Mth.sin(t - part.phase));
            case FAN -> m.rotateY(a * Mth.sin(t - 4.2f));
        }
    }
}
