package io.github.stanis360.himmelszentrale.client;

import io.github.stanis360.himmelszentrale.HubConfig;
import io.github.stanis360.himmelszentrale.net.AlertPayload;
import io.github.stanis360.himmelszentrale.net.BoardPayload;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/** Der letzte Stand vom Server. Alle Bildschirme und das Tablet zeichnen daraus. */
public final class ClientHub {
    private static final BoardPayload EMPTY = new BoardPayload(List.of(), 0, new long[0]);
    /** Danach gilt der Stand als alt, zum Beispiel wenn man gerade erst angekommen ist. */
    private static final long FRESH_MILLIS = 6000;

    private static BoardPayload board = EMPTY;
    private static long receivedAt;

    private ClientHub() {}

    public static void receive(BoardPayload payload) {
        board = payload;
        receivedAt = Util.getMillis();
    }

    public static BoardPayload board() {
        return board;
    }

    static boolean isFresh() {
        return receivedAt != 0 && Util.getMillis() - receivedAt < FRESH_MILLIS;
    }

    static void clear() {
        board = EMPTY;
        receivedAt = 0;
        ClientTerrain.clear();
        Marker.clear();
    }

    public static void openScreen() {
        Minecraft.getInstance().setScreen(new HubScreen());
    }

    public static void alert(AlertPayload payload) {
        if (!HubConfig.ALERTS.get()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        mc.getToasts().addToast(new AlertToast(payload));
        float volume = HubConfig.ALERT_VOLUME.get().floatValue();
        if (volume > 0) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME.value(), 0.7f, volume));
            mc.getSoundManager().playDelayed(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME.value(), 0.53f, volume), 4);
        }
    }
}
