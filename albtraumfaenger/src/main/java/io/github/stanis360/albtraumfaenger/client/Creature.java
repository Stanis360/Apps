package io.github.stanis360.albtraumfaenger.client;

import io.github.stanis360.albtraumfaenger.logic.Fear;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * Zeichnet einen Albtraum. Die erste Angst gibt den Körper, jede weitere hängt ihre Merkmale daran, darum sieht jede
 * Mischung anders aus. Maße in Sechzehnteln, der Körper passt in einen Würfel mit Kante 16 um den Nullpunkt, vorn ist +Z.
 */
final class Creature {
    enum Mood {
        ANGRY, WORN, TAME
    }

    private static final int BONE = 0xF4E9D8;
    private static final int BLACK = 0x0B0712;
    private static final String SKIN = "skin";
    private static final String PLAIN = "plain";

    private final Pen pen;
    private final List<Fear> fears;
    private final Mood mood;
    private final float time;

    private Creature(Pen pen, List<Fear> fears, Mood mood, float time) {
        this.pen = pen;
        this.fears = fears;
        this.mood = mood;
        this.time = time;
    }

    /** @param size Kantenlänge des Körpers in Blöcken */
    static void draw(Pen pen, List<Fear> fears, Mood mood, float time, float size) {
        if (fears.isEmpty()) {
            return;
        }
        float texels = pen.texels;
        pen.push();
        pen.pose.scale(size / 16, size / 16, size / 16);
        pen.texels = 1;
        new Creature(pen, fears, mood, time).draw();
        pen.texels = texels;
        pen.pop();
    }

    private void draw() {
        float breath = 1 + 0.025f * Mth.sin(time * (mood == Mood.ANGRY ? 0.16f : 0.07f));
        pen.pose.scale(breath, 2 - breath, breath);
        switch (fears.getFirst()) {
            case DARK -> dark();
            case DEEP -> deep();
            case FIRE -> fire();
            case HEIGHT -> height();
            case SILENCE -> silence();
            case HUNGER -> hunger();
        }
        for (Fear fear : fears) {
            switch (fear) {
                case DARK -> tentacles();
                case DEEP -> lantern();
                case FIRE -> flames();
                case HEIGHT -> wings();
                case SILENCE -> antlers();
                case HUNGER -> arms();
            }
        }
        if (mood == Mood.TAME) {
            nightcap();
        }
        // Zuletzt, damit das Licht über allem liegt.
        Fear main = fears.getFirst();
        pen.halo(0, 0, 0, 22, main.color, mood == Mood.WORN ? 0.1f : 0.28f);
        if (mood == Mood.ANGRY) {
            pen.halo(0, 1.5f, 7, 9, main.glow, 0.35f + 0.1f * Mth.sin(time * 0.2f));
        }
    }

    // ---------------------------------------------------------------- Bausteine

    private float wave(float speed, float offset) {
        return Mth.sin(time * speed + offset);
    }

    /** Kette aus immer kleineren Gliedern, die sich schlängelt. Gezeichnet wird entlang +Y. */
    private void chain(String texture, int parts, float length, float thick, float thin, float bendX, float bendZ, float swing, float phase, int from, int to, boolean glowing) {
        pen.push();
        for (int i = 0; i < parts; i++) {
            float t = i / (float) (parts - 1);
            float width = Mth.lerp(t, thick, thin);
            pen.turnX(bendX + swing * wave(0.09f, phase - i * 0.7f));
            pen.turnZ(bendZ + swing * 0.7f * wave(0.07f, phase * 1.7f - i * 0.6f));
            if (glowing) {
                pen.glow(texture, 0, length / 2, 0, width, length * 1.12f, width, Pen.mix(from, to, t));
            } else {
                pen.box(texture, 0, length / 2, 0, width, length * 1.12f, width, Pen.mix(from, to, t));
            }
            pen.move(0, length, 0);
        }
        pen.pop();
    }

    /** Ein Auge. Wütend sind sie schräg, zahm rund mit Glanzpunkt, erschöpft geschlossen. */
    private void eye(float x, float y, float z, float size, int rgb) {
        float side = Math.signum(x);
        boolean blink = mood == Mood.TAME && Mth.frac(time / 90 + 0.1f) < 0.04f;
        if (mood == Mood.WORN || blink) {
            pen.glow(PLAIN, x, y - size * 0.2f, z, size, size * 0.18f, 0.6f, Pen.mix(rgb, 0, 0.35f));
            pen.glow(PLAIN, x - size * 0.45f * side, y - size * 0.05f, z, size * 0.18f, size * 0.25f, 0.6f, Pen.mix(rgb, 0, 0.35f));
            return;
        }
        if (mood == Mood.TAME) {
            pen.glow(PLAIN, x, y, z, size, size * 1.1f, 0.6f, Pen.mix(rgb, 0xFFFFFF, 0.25f));
            pen.box(PLAIN, x, y - size * 0.05f, z + 0.25f, size * 0.55f, size * 0.75f, 0.6f, BLACK);
            pen.glow(PLAIN, x - size * 0.12f, y + size * 0.2f, z + 0.5f, size * 0.24f, size * 0.26f, 0.5f, 0xFFFFFF);
            return;
        }
        pen.glow("eye", x, y, z, size, size * 0.75f, 0.6f, rgb);
        pen.glow("eye", x + side * size * 0.3f, y + size * 0.5f, z, size * 0.4f, size * 0.4f, 0.6f, rgb);
        pen.glow(PLAIN, x - side * size * 0.15f, y - size * 0.05f, z + 0.3f, size * 0.25f, size * 0.4f, 0.4f, 0xFFFFFF);
    }

    /** Zackige Zahnreihe, oben und unten versetzt. */
    private void teeth(float y, float z, float width, int count, float length) {
        float step = width / count;
        for (int i = 0; i < count; i++) {
            float x = -width / 2 + step * (i + 0.5f);
            boolean up = i % 2 == 0;
            pen.glow(PLAIN, x, up ? y + length * 0.35f : y - length * 0.35f, z, step * 0.85f, length, 0.8f, up ? BONE : 0xDCCDBD);
        }
    }

    private void smile(float y, float z, int rgb) {
        pen.glow(PLAIN, 0, y - 0.7f, z, 2.6f, 0.7f, 0.5f, rgb);
        pen.glow(PLAIN, -1.6f, y, z, 0.7f, 0.8f, 0.5f, rgb);
        pen.glow(PLAIN, 1.6f, y, z, 0.7f, 0.8f, 0.5f, rgb);
    }

    // ---------------------------------------------------------------- Körper

    /** Schattenfratze: ein Klumpen Finsternis mit schrägen Augen. */
    private void dark() {
        pen.box(SKIN, 0, 0, 0, 13, 12, 11, 0x2A1B4A);
        RandomSource random = RandomSource.create(7);
        for (int i = 0; i < 16; i++) {
            float x = (random.nextFloat() - 0.5f) * 13;
            float y = (random.nextFloat() - 0.5f) * 12;
            float z = -random.nextFloat() * 6 + (i % 4 == 0 ? 3 : 0);
            float size = 3 + random.nextFloat() * 3.5f;
            float pulse = 1 + 0.08f * wave(0.1f, i);
            int color = Pen.mix(0x1C1138, 0x4A2F86, random.nextFloat());
            pen.box(SKIN, x + Math.signum(x) * 1.6f, y + Math.signum(y) * 1.2f, z, size * pulse, size * pulse, size, color);
        }
        eye(-3.4f, 1.8f, 5.9f, 4.2f, Fear.DARK.glow);
        eye(3.4f, 1.8f, 5.9f, 4.2f, Fear.DARK.glow);
        if (mood == Mood.TAME) {
            smile(-2.6f, 5.8f, Fear.DARK.glow);
        } else {
            pen.box(PLAIN, 0, -3, 5.4f, 9, 3.6f, 1, BLACK);
            teeth(-3, 5.9f, 8.4f, 7, 1.9f);
        }
    }

    /** Tiefenschlund: ein Anglerfisch mit klappendem Kiefer. */
    private void deep() {
        float jaw = mood == Mood.ANGRY ? 16 + 10 * wave(0.12f, 0) : 4 + 2 * wave(0.05f, 0);
        pen.box(SKIN, 0, 1.2f, -1, 13, 9.5f, 13, 0x1B5C6C);
        pen.box(SKIN, 0, 6, -2.5f, 9, 2.4f, 9, 0x174E5E);
        pen.box(SKIN, 0, 0.8f, -8.5f, 9, 7, 4, 0x174E5E);
        for (int i = 0; i < 4; i++) {
            pen.glow(PLAIN, 6.6f, 2.5f - i * 0.4f, 3 - i * 2.8f, 0.3f, 0.9f, 0.9f, Fear.DEEP.glow);
            pen.glow(PLAIN, -6.6f, 2.5f - i * 0.4f, 3 - i * 2.8f, 0.3f, 0.9f, 0.9f, Fear.DEEP.glow);
        }
        // Maul
        pen.box(PLAIN, 0, -2.6f, 0.6f, 11, 2, 10, 0x4B1430);
        for (int i = 0; i < 6; i++) {
            pen.glow(PLAIN, -5 + i * 2, -3.6f - (i % 2) * 0.5f, 5.3f, 0.7f, 2.4f + (i % 2), 0.7f, BONE);
        }
        pen.push();
        pen.move(0, -3.4f, -5);
        pen.turnX(jaw);
        pen.box(SKIN, 0, -1.6f, 6, 13, 3, 12.5f, 0x267C8A);
        for (int i = 0; i < 7; i++) {
            float x = -5.7f + i * 1.9f;
            pen.glow(PLAIN, x, 1.2f + (i % 2) * 0.6f, 11.6f, 0.7f, 2.6f + (i % 2) * 1.2f, 0.7f, BONE);
        }
        pen.pop();
        eye(-4.6f, 3, 5.7f, 3.6f, 0xC9FFF4);
        eye(4.6f, 3, 5.7f, 3.6f, 0xC9FFF4);
        // Rückenflosse und Schwanz
        for (int i = 0; i < 4; i++) {
            pen.box("fin", 0, 8 - i * 0.5f, 0.5f - i * 2.6f, 0.8f, 4 - i * 0.6f, 2.2f, 0x2FA3AE);
        }
        pen.push();
        pen.move(0, 1, -10);
        pen.turnY(22 * wave(0.13f, 1));
        pen.box(SKIN, 0, 0, -1.6f, 4, 4, 4, 0x174E5E);
        pen.turnY(18 * wave(0.13f, 0.2f));
        pen.box("fin", 0, 1.6f, -5, 0.8f, 7, 4, 0x2FA3AE);
        pen.box("fin", 0, -2.4f, -4.6f, 0.8f, 4, 3.4f, 0x2FA3AE);
        pen.pop();
    }

    /** Glutschädel: Schlacke, durch deren Risse es glüht. */
    private void fire() {
        pen.box("slag", 0, 1.5f, 0, 13, 9.5f, 12, 0xFFFFFF);
        pen.glow("cracks", 0, 1.5f, 0, 13.15f, 9.65f, 12.15f, 0xFFFFFF);
        pen.box("slag", 0, 6.8f, -0.5f, 10, 1.6f, 9, 0xD8C8C8);
        pen.box("slag", 0, 3.9f, 6, 11.4f, 1.6f, 1.6f, 0xB0A0A0);
        // Innen brennt es.
        pen.glow("ember", 0, -3.4f, 0.8f, 9.6f, 2.6f, 9.4f, 0xFFFFFF);
        float jaw = mood == Mood.ANGRY ? 1.3f + 0.7f * wave(0.14f, 0) : 0.4f;
        pen.box("slag", 0, -5.6f - jaw, 0.6f, 10.6f, 2.8f, 10.6f, 0xD8C8C8);
        for (int i = 0; i < 5; i++) {
            pen.box(PLAIN, -4 + i * 2, -3.7f, 5.8f, 1.2f, 1.8f, 0.8f, BONE);
            pen.box(PLAIN, -4 + i * 2, -4.4f - jaw, 5.9f, 1.2f, 1.6f, 0.8f, 0xD9C6B0);
        }
        pen.box(PLAIN, -3.2f, 1.4f, 5.9f, 4.4f, 3.6f, 0.4f, 0x1A0808);
        pen.box(PLAIN, 3.2f, 1.4f, 5.9f, 4.4f, 3.6f, 0.4f, 0x1A0808);
        eye(-3.2f, 1.2f, 6.2f, 3, Fear.FIRE.glow);
        eye(3.2f, 1.2f, 6.2f, 3, Fear.FIRE.glow);
        pen.box(PLAIN, 0, -1, 6, 1.4f, 1.6f, 0.5f, 0x1A0808);
    }

    /** Sturzauge: ein großes Auge, das nie blinzelt, außer es wird gezähmt. */
    private void height() {
        int white = 0xEAF2FF;
        pen.box(SKIN, 0, 0, 0, 13, 9.5f, 9.5f, white);
        pen.box(SKIN, 0, 0, 0, 9.5f, 13, 9.5f, white);
        pen.box(SKIN, 0, 0, 0, 9.5f, 9.5f, 12.5f, white);
        pen.box(SKIN, 0, 0, 0, 11.6f, 11.6f, 11, 0xDCE8FA);
        for (int i = 0; i < 6; i++) {
            float a = i * 1.05f + 0.4f;
            pen.box(PLAIN, Mth.cos(a) * 5, Mth.sin(a) * 5, 5.6f, 0.6f, 0.6f, 0.6f, 0xE58A9A);
            pen.box(PLAIN, Mth.cos(a) * 5.7f, Mth.sin(a) * 5.7f, 4.9f, 0.6f, 1.4f, 0.8f, 0xE58A9A);
        }
        float lookX = 0.9f * wave(0.05f, 0);
        float lookY = 0.6f * wave(0.037f, 1);
        boolean blink = mood == Mood.TAME && Mth.frac(time / 90) < 0.04f;
        if (mood != Mood.WORN && !blink) {
            pen.glow("iris", lookX, lookY, 6.3f, 7.4f, 7.4f, 0.8f, 0xFFFFFF);
            float narrow = mood == Mood.TAME ? 3.8f : 1.8f + 0.5f * wave(0.2f, 0);
            pen.box(PLAIN, lookX, lookY, 6.7f, narrow, mood == Mood.TAME ? 3.8f : 5.4f, 0.6f, BLACK);
            pen.glow(PLAIN, lookX - 1.4f, lookY + 1.6f, 7, 1.4f, 1.4f, 0.5f, 0xFFFFFF);
        }
        // Lider: erschöpft ganz zu, wütend tief gezogen.
        float lid = mood == Mood.WORN || blink ? 6.6f : mood == Mood.ANGRY ? 3.2f : 1.6f;
        pen.box(SKIN, 0, 6.2f - lid / 2, 1.2f, 11.9f, lid, 12.6f, 0x7E9CCB);
        pen.box(SKIN, 0, -6.2f + lid * 0.35f, 1.2f, 11.9f, lid * 0.7f, 12.6f, 0x7E9CCB);
        if (mood == Mood.WORN || blink) {
            pen.box(PLAIN, 0, -0.9f, 7.4f, 11, 0.7f, 0.6f, 0x3B4F78);
        }
    }

    /** Lauscher: kein Gesicht, nur zugenähtes Schweigen und ein Herz, das man schlagen sieht. */
    private void silence() {
        int hide = 0x1C4A50;
        pen.box("sculk", 0, 3.6f, 0, 11, 9, 9.5f, 0xFFFFFF);
        pen.box("sculk", 0, 8.4f, -0.3f, 8, 1.6f, 7, 0xFFFFFF);
        float beat = Math.max(0, Mth.sin(time * (mood == Mood.ANGRY ? 0.3f : 0.14f)));
        int soul = Pen.mix(0x0F5B52, Fear.SILENCE.glow, 0.35f + 0.65f * beat);
        // Brustkorb
        pen.glow(PLAIN, 0, -4, 0, 3.4f + beat, 3.4f + beat, 3.4f + beat, soul);
        for (int i = 0; i < 3; i++) {
            float y = -2 - i * 2.1f;
            float width = 9 - i * 1.3f;
            pen.box(PLAIN, -width / 2, y, 0, 0.9f, 1, 6, 0xB9D8C8);
            pen.box(PLAIN, width / 2, y, 0, 0.9f, 1, 6, 0xB9D8C8);
            pen.box(PLAIN, -width / 4 - 0.6f, y, 3.2f, width / 2 - 1.6f, 1, 0.9f, 0xB9D8C8);
            pen.box(PLAIN, width / 4 + 0.6f, y, 3.2f, width / 2 - 1.6f, 1, 0.9f, 0xB9D8C8);
        }
        pen.box("sculk", 0, -4, -3.2f, 6, 7, 2, 0xFFFFFF);
        if (mood == Mood.TAME) {
            eye(-2.6f, 4.6f, 5, 2.6f, Fear.SILENCE.glow);
            eye(2.6f, 4.6f, 5, 2.6f, Fear.SILENCE.glow);
            smile(1.8f, 5, Fear.SILENCE.glow);
        } else {
            // Vernähter Mund und leere, dunkle Mulden statt Augen
            pen.box(PLAIN, -2.8f, 4.8f, 4.7f, 3, 2.4f, 0.5f, 0x04191C);
            pen.box(PLAIN, 2.8f, 4.8f, 4.7f, 3, 2.4f, 0.5f, 0x04191C);
            pen.glow(PLAIN, 0, 1.5f, 4.8f, 7.6f, 0.6f, 0.5f, soul);
            for (int i = 0; i < 5; i++) {
                pen.box(PLAIN, -3 + i * 1.5f, 1.5f, 5, 0.5f, 2.2f, 0.5f, 0xD6E8DC);
            }
        }
        for (int i = 0; i < 7; i++) {
            pen.push();
            pen.move(-4.8f + i * 1.6f, -0.5f, -3.6f);
            pen.turnZ(180);
            chain("sculk", 5, 2.1f, 1.7f, 0.6f, -3, 0, 7, i * 1.3f, 0xFFFFFF, Pen.mix(hide, 0xFFFFFF, 0.3f), false);
            pen.pop();
        }
    }

    /** Vielfraß: fast nur Maul. */
    private void hunger() {
        float open = mood == Mood.ANGRY ? 26 + 14 * wave(0.15f, 0) : mood == Mood.WORN ? 5 : 9 + 5 * wave(0.06f, 0);
        int hide = 0xA8354C;
        pen.box("flesh", 0, -0.4f, -4.6f, 12, 7, 4, 0xC46A72);
        pen.push();
        pen.move(0, 0, -5.4f);
        pen.turnX(-open * 0.6f);
        pen.box(SKIN, 0, 3.6f, 5.8f, 14.5f, 6.4f, 13.5f, hide);
        pen.box(SKIN, 0, 7, 5, 11, 1.6f, 10, 0x8C2A40);
        pen.box("flesh", 0, 0.5f, 5.8f, 12.4f, 0.6f, 11.4f, 0xE07A80);
        jawTeeth(-0.5f, -1);
        eye(-4, 5.4f, 12.8f, 2.6f, 0xFFE9A8);
        eye(4, 5.4f, 12.8f, 2.6f, 0xFFE9A8);
        eye(-1.5f, 6.5f, 12.8f, 1.4f, 0xFFE9A8);
        eye(1.5f, 6.5f, 12.8f, 1.4f, 0xFFE9A8);
        pen.pop();
        pen.push();
        pen.move(0, 0, -5.4f);
        pen.turnX(open * 0.5f);
        pen.box(SKIN, 0, -3.6f, 5.8f, 14.5f, 5.8f, 13.5f, hide);
        pen.box("flesh", 0, -0.8f, 5.8f, 12.4f, 0.6f, 11.4f, 0xE07A80);
        jawTeeth(0.4f, 1);
        pen.move(0, 0, 3);
        pen.turnX(84);
        chain("flesh", 6, 2.4f, 5, 2.6f, mood == Mood.ANGRY ? -5 : 5, 0, 6, 0, 0xFF8A94, 0xFFA0A8, false);
        pen.pop();
    }

    private void jawTeeth(float y, float up) {
        for (int i = 0; i < 6; i++) {
            float length = i % 2 == 0 ? 2.8f : 1.9f;
            pen.box(PLAIN, -5.5f + i * 2.2f, y + up * length / 2, 11.8f, 1.3f, length, 1.1f, BONE);
        }
        for (int i = 0; i < 4; i++) {
            pen.box(PLAIN, -6.3f, y + up * 0.8f, 2 + i * 2.5f, 1, 1.7f, 1.2f, BONE);
            pen.box(PLAIN, 6.3f, y + up * 0.8f, 2 + i * 2.5f, 1, 1.7f, 1.2f, BONE);
        }
    }

    // ---------------------------------------------------------------- Merkmale

    private void tentacles() {
        boolean own = fears.getFirst() == Fear.DARK;
        int count = own ? 8 : 6;
        for (int i = 0; i < count; i++) {
            float angle = 360f * (i + 0.5f) / count;
            pen.push();
            pen.turnZ(angle);
            pen.move(0, 5, -2);
            chain(SKIN, mood == Mood.TAME ? 5 : 8, 2.5f, 2.9f, 0.7f, mood == Mood.WORN ? 9 : -3, i % 2 == 0 ? 5 : -5, 11, i * 1.9f, 0x2A1B4A, 0x6A45C0, false);
            pen.pop();
        }
    }

    private void lantern() {
        pen.push();
        pen.move(0, 7, 2);
        pen.turnX(8);
        pen.push();
        int parts = 6;
        for (int i = 0; i < parts; i++) {
            pen.turnX(17 + 2.5f * wave(0.08f, -i * 0.5f));
            pen.turnZ(3 * wave(0.06f, i));
            pen.box(PLAIN, 0, 1.2f, 0, 0.9f, 2.6f, 0.9f, 0x3C8E98);
            pen.move(0, 2.3f, 0);
        }
        float shine = 0.75f + 0.25f * wave(0.17f, 0);
        pen.glow("eye", 0, 1.2f, 0, 2.6f, 2.6f, 2.6f, Pen.mix(Fear.DEEP.color, Fear.DEEP.glow, shine));
        pen.halo(0, 1.2f, 0, 8, Fear.DEEP.glow, 0.7f * shine);
        pen.pop();
        pen.pop();
        for (int side = -1; side <= 1; side += 2) {
            pen.push();
            pen.move(side * 6.4f, -1, 0);
            pen.turnZ(side * (-62 + 16 * wave(0.12f, 0)));
            for (int i = 0; i < 3; i++) {
                pen.box("fin", 0, 3 - i * 0.6f, 1.8f - i * 2.3f, 0.7f, 6 - i * 1.2f, 2, 0x2FA3AE);
            }
            pen.pop();
        }
    }

    private void flames() {
        for (int side = -1; side <= 1; side += 2) {
            pen.push();
            pen.move(side * 5.4f, 5.2f, 1);
            pen.turnZ(side * -58);
            chain("slag", 5, 2.3f, 3.2f, 0.9f, -4, side * 17, 0, 0, 0xFFFFFF, 0xE8B48A, false);
            pen.pop();
        }
        if (mood == Mood.WORN) {
            return;
        }
        float strength = mood == Mood.ANGRY ? 1 : 0.55f;
        for (int i = 0; i < 13; i++) {
            float angle = i * 2.4f;
            float far = 0.6f + (i % 4) * 1.15f;
            float lick = 0.65f + 0.35f * Mth.sin(time * (0.28f + i % 3 * 0.07f) + i * 2.1f);
            float height = (9.5f - far * 1.6f) * lick * strength;
            float x = Mth.cos(angle) * far;
            float z = Mth.sin(angle) * far - 0.5f;
            pen.glow("ember", x, 7 + height * 0.25f, z, 2.3f, height * 0.5f, 2.3f, 0xFFE9A0);
            pen.glow("ember", x, 7 + height * 0.65f, z, 1.7f, height * 0.4f, 1.7f, 0xFFB347);
            pen.glow("ember", x, 7 + height * 0.98f, z, 0.9f, height * 0.3f, 0.9f, 0xF2602A);
        }
        for (int i = 0; i < 7; i++) {
            float t = Mth.frac(time * 0.018f + i * 0.31f);
            pen.glow("ember", Mth.sin(i * 2.4f + t * 4) * 6, 7 + t * 14 * strength, Mth.cos(i * 1.7f + t * 3) * 5, 0.9f * (1 - t), 0.9f * (1 - t), 0.9f * (1 - t), 0xFFC247);
        }
        pen.halo(0, 11, 0, 13, 0xFF7A2A, 0.5f * strength);
    }

    private void wings() {
        float flap = mood == Mood.WORN ? -38 : 14 * wave(mood == Mood.ANGRY ? 0.22f : 0.13f, 0);
        for (int side = -1; side <= 1; side += 2) {
            for (int pair = 0; pair < 2; pair++) {
                pen.push();
                pen.move(side * 5.4f, 2.2f - pair * 4.4f, -3.4f);
                pen.turnY(side * -16);
                pen.turnZ(side * (-(pair == 0 ? 52 : 104) - flap * (pair == 0 ? 1 : -0.6f)));
                pen.box(SKIN, 0, 4, 0, 1.8f, 9, 1.4f, 0xB9CDEE);
                for (int i = 0; i < 6; i++) {
                    pen.push();
                    pen.move(side * 0.3f, 1.6f + i * 1.45f, -0.3f - i * 0.12f);
                    pen.turnZ(side * (-96 + i * 15));
                    float length = (pair == 0 ? 6.5f : 4.6f) + i * 0.9f;
                    pen.box("plume", 0, length / 2, 0, 1.9f, length, 0.5f, i % 2 == 0 ? 0xF4F8FF : 0xD3E1F7);
                    pen.pop();
                }
                pen.pop();
            }
        }
        // Lose Steine kreisen, als hätten sie den Boden verloren.
        for (int i = 0; i < 7; i++) {
            float angle = time * 0.03f + i * 0.9f;
            float size = 1.3f + i % 3 * 0.6f;
            pen.push();
            pen.move(Mth.cos(angle) * 14, -5 + 2.2f * wave(0.05f, i * 1.4f), Mth.sin(angle) * 11);
            pen.turnY(time * 3 + i * 40);
            pen.turnX(time * 2);
            pen.box(SKIN, 0, 0, 0, size, size, size, 0x8D97AB);
            pen.pop();
        }
    }

    private void antlers() {
        for (int side = -1; side <= 1; side += 2) {
            pen.push();
            pen.move(side * 4, 7, -1);
            pen.turnZ(side * -34);
            float twitch = mood == Mood.WORN ? 0 : 3 * wave(0.3f, side) * Math.max(0, wave(0.045f, 0));
            for (int i = 0; i < 5; i++) {
                pen.turnZ(side * 7 + twitch * 0.5f);
                pen.box("sculk", 0, 1.4f, 0, 1.9f - i * 0.25f, 3, 1.5f - i * 0.18f, 0xFFFFFF);
                float pulse = 0.4f + 0.6f * Math.max(0, Mth.sin(time * 0.2f - i * 0.9f));
                pen.glow(PLAIN, 0, 1.4f, 0.8f - i * 0.08f, 0.8f - i * 0.1f, 2.4f, 0.3f, Pen.mix(0x0F5B52, Fear.SILENCE.glow, pulse));
                pen.push();
                pen.turnZ(side * (i % 2 == 0 ? -62 : 50));
                pen.box("sculk", 0, 2.1f, 0, 1.1f, 3.4f - i * 0.3f, 1, 0xFFFFFF);
                pen.glow(PLAIN, 0, 3.8f - i * 0.3f, 0, 1.2f, 0.9f, 1.1f, Pen.mix(0x0F5B52, Fear.SILENCE.glow, pulse));
                pen.pop();
                pen.move(0, 2.7f, 0);
            }
            pen.halo(0, 0, 0, 5, Fear.SILENCE.glow, 0.3f);
            pen.pop();
        }
    }

    private void arms() {
        for (int side = -1; side <= 1; side += 2) {
            pen.push();
            pen.move(side * 7, -1.5f, 1);
            pen.turnZ(side * (mood == Mood.WORN ? -150 : -112 + 12 * wave(0.11f, side)));
            pen.turnX(mood == Mood.WORN ? 0 : 20);
            chain(SKIN, 4, 2.4f, 3.4f, 2.6f, 8, side * 9, 4, side, 0xA8354C, 0xC24A5E, false);
            pen.pop();
        }
        if (fears.getFirst() == Fear.HUNGER) {
            return;
        }
        // Bei anderen Wesen klafft ein zweites Maul am Bauch.
        float open = 1.5f + 0.8f * wave(0.15f, 0);
        pen.box(PLAIN, 0, -7.4f, 3.5f, 10, 1.4f + open, 5, 0x5B1526);
        for (int i = 0; i < 6; i++) {
            pen.box(PLAIN, -4.2f + i * 1.7f, -6.9f + open / 2, 6.1f, 1, 1.6f, 0.8f, BONE);
            pen.box(PLAIN, -4.2f + i * 1.7f, -7.9f - open / 2, 6.1f, 1, 1.6f, 0.8f, 0xD9C6B0);
        }
    }

    /** Gezähmte tragen Schlafmütze. */
    private void nightcap() {
        float top = switch (fears.getFirst()) {
            case DARK -> 6.8f;
            case DEEP -> 7;
            case FIRE -> 7.2f;
            case HEIGHT -> 6.3f;
            case SILENCE -> 9;
            case HUNGER -> 8.6f;
        };
        pen.push();
        pen.move(-1.4f, top, fears.getFirst() == Fear.HUNGER ? -1 : 0.6f);
        pen.turnZ(9);
        pen.box("cap_band", 0, 0.6f, 0, 8.6f, 2, 8.6f, 0xFFFFFF);
        pen.move(0, 1.4f, 0);
        float[] widths = {7.6f, 6, 4.6f, 3.2f, 2};
        for (int i = 0; i < widths.length; i++) {
            pen.box("cap", 0, 1.1f, 0, widths[i], 2.6f, widths[i], 0xFFFFFF);
            pen.move(0, 2, 0);
            pen.turnZ(i == 0 ? 10 : 26 + 3 * wave(0.08f, -i * 0.6f));
        }
        pen.box("cap_band", 0, 1, 0, 2.8f, 2.8f, 2.8f, 0xFFFFFF);
        pen.pop();
    }
}
