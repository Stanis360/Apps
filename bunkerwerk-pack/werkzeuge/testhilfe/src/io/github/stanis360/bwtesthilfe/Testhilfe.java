package io.github.stanis360.bwtesthilfe;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

/**
 * Fernsteuerung für automatische Tests: nimmt auf Port 25590 (nur dieser Rechner) je Verbindung eine Zeile an,
 * führt sie im Spiel aus und antwortet mit Text. Die Befehle stehen in testclient.sh.
 */
@Mod(value = "bwtesthilfe", dist = Dist.CLIENT)
public final class Testhilfe {
    private record Warten(long bis, CompletableFuture<String> fertig) { }

    private final Minecraft mc = Minecraft.getInstance();
    private final List<Warten> wartende = new ArrayList<>();
    private final ArrayDeque<String> chat = new ArrayDeque<>();
    private long takt;

    public Testhilfe() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            takt++;
            // Erst herausnehmen, dann melden: die Antwort darf selbst wieder Wartende anlegen.
            List<Warten> faellig = wartende.stream().filter(w -> w.bis <= takt).toList();
            wartende.removeAll(faellig);
            faellig.forEach(w -> w.fertig.complete("ok"));
        });
        NeoForge.EVENT_BUS.addListener((ClientChatReceivedEvent e) -> {
            chat.add(e.getMessage().getString());
            if (chat.size() > 100) chat.poll();
        });
        Thread faden = new Thread(this::lausche, "bw-testhilfe");
        faden.setDaemon(true);
        faden.start();
    }

    private void lausche() {
        try (ServerSocket tuer = new ServerSocket(Integer.getInteger("bw.test.port", 25590), 5, InetAddress.getLoopbackAddress())) {
            while (true) {
                try (Socket gast = tuer.accept();
                     BufferedReader ein = new BufferedReader(new InputStreamReader(gast.getInputStream(), StandardCharsets.UTF_8));
                     PrintWriter aus = new PrintWriter(gast.getOutputStream(), true, StandardCharsets.UTF_8)) {
                    String zeile = ein.readLine();
                    if (zeile == null) continue;
                    CompletableFuture<String> antwort = new CompletableFuture<>();
                    mc.execute(() -> {
                        try {
                            fuehreAus(zeile.strip(), antwort);
                        } catch (Throwable fehler) {
                            fehler.printStackTrace();
                            antwort.complete("FEHLER " + fehler);
                        }
                    });
                    try {
                        aus.println(antwort.get(120, TimeUnit.SECONDS));
                    } catch (Exception fehler) {
                        aus.println("FEHLER keine Antwort: " + fehler);
                    }
                } catch (Exception fehler) {
                    fehler.printStackTrace();
                }
            }
        } catch (Exception fehler) {
            fehler.printStackTrace();
        }
    }

    private void fuehreAus(String zeile, CompletableFuture<String> antwort) {
        String[] teile = zeile.split(" ", 2);
        String rest = teile.length > 1 ? teile[1].strip() : "";
        String[] w = rest.isEmpty() ? new String[0] : rest.split(" +");
        switch (teile[0]) {
            case "stand" -> antwort.complete(stand());
            case "welt" -> antwort.complete(welt(w));
            case "befehl" -> { mc.player.connection.sendCommand(rest.startsWith("/") ? rest.substring(1) : rest); chatNach(antwort); }
            case "sag" -> { mc.player.connection.sendChat(rest); chatNach(antwort); }
            case "chat" -> antwort.complete(String.join("\n", chat));
            case "warte" -> wartende.add(new Warten(takt + Integer.parseInt(w[0]), antwort));
            case "foto" -> foto(w, antwort);
            case "liste" -> antwort.complete(liste());
            case "knopf" -> antwort.complete(knopf(rest));
            case "klick" -> antwort.complete(klick(w));
            case "maus" -> { maus(Double.parseDouble(w[0]), Double.parseDouble(w[1])); antwort.complete("ok"); }
            case "platz" -> antwort.complete(platz(w));
            case "rad" -> antwort.complete("" + mc.screen.mouseScrolled(mausX(), mausY(), 0, Double.parseDouble(w[0])));
            case "text" -> { for (char c : rest.toCharArray()) mc.screen.charTyped(c, 0); antwort.complete("ok"); }
            case "taste" -> antwort.complete(taste(w));
            case "tasten" -> antwort.complete(tasten());
            case "halte" -> { belegung(w[0]).setDown(w.length < 2 || !w[1].equals("aus")); antwort.complete("ok"); }
            case "blick" -> {
                mc.player.setYRot(Float.parseFloat(w[0]));
                mc.player.setXRot(Float.parseFloat(w[1]));
                mc.player.yRotO = mc.player.getYRot();
                mc.player.xRotO = mc.player.getXRot();
                antwort.complete("ok");
            }
            case "benutze" -> { KeyMapping.click(mc.options.keyUse.getKey()); antwort.complete("ok"); }
            case "schlage" -> { KeyMapping.click(mc.options.keyAttack.getKey()); antwort.complete("ok"); }
            case "hud" -> { mc.options.hideGui = w[0].equals("aus"); antwort.complete("ok"); }
            case "sicht" -> { mc.options.setCameraType(net.minecraft.client.CameraType.values()[Integer.parseInt(w[0])]); antwort.complete("ok"); }
            case "fov" -> { mc.options.fov().set(Integer.parseInt(w[0])); mc.options.fovEffectScale().set(0.0); antwort.complete("ok"); }
            case "gui" -> { mc.options.guiScale().set(Integer.parseInt(w[0])); mc.resizeDisplay(); antwort.complete("ok"); }
            case "fenster" -> { mc.getWindow().setWindowed(Integer.parseInt(w[0]), Integer.parseInt(w[1])); antwort.complete("ok"); }
            case "sprache" -> {
                mc.getLanguageManager().setSelected(w[0]);
                mc.options.languageCode = w[0];
                mc.reloadResourcePacks().thenRun(() -> antwort.complete("ok"));
            }
            case "neuladen" -> mc.reloadResourcePacks().thenRun(() -> antwort.complete("ok"));
            case "zu" -> { if (mc.screen != null) mc.screen.onClose(); antwort.complete(stand()); }
            case "hauptmenue" -> {
                if (mc.level != null) {
                    mc.level.disconnect();
                    mc.disconnect(new GenericMessageScreen(Component.literal("Test")));
                }
                mc.setScreen(new TitleScreen());
                antwort.complete("ok");
            }
            case "ende" -> { antwort.complete("ok"); mc.stop(); }
            default -> antwort.complete("FEHLER unbekannt: " + teile[0]);
        }
    }

    /** Antwortet nach einer halben Sekunde mit allem, was seit dem Befehl im Chat ankam. */
    private void chatNach(CompletableFuture<String> antwort) {
        chat.clear();
        CompletableFuture<String> pause = new CompletableFuture<>();
        pause.thenRun(() -> antwort.complete(chat.isEmpty() ? "ok" : String.join("\n", chat)));
        wartende.add(new Warten(takt + 10, pause));
    }

    private String stand() {
        StringBuilder s = new StringBuilder("bild=" + (mc.screen == null ? "-" : mc.screen.getClass().getName() + " „" + mc.screen.getTitle().getString() + "“"));
        s.append(" laden=").append(mc.getOverlay() != null).append(" fps=").append(mc.getFps());
        if (mc.player != null && mc.level != null) {
            s.append(String.format(Locale.ROOT, " welt=%s ort=%.2f,%.2f,%.2f blick=%.1f,%.1f leben=%.0f", mc.level.dimension().location(),
                    mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.getYRot(), mc.player.getXRot(), mc.player.getHealth()));
            s.append(" hand=").append(mc.player.getMainHandItem());
            if (mc.hitResult instanceof BlockHitResult treffer) {
                s.append(" ziel=").append(BuiltInRegistries.BLOCK.getKey(mc.level.getBlockState(treffer.getBlockPos()).getBlock()))
                        .append('@').append(treffer.getBlockPos().toShortString().replace(" ", ""));
            }
        }
        return s.toString();
    }

    /** welt name [kreativ|ueberleben] [seed]: öffnet die Welt, oder legt sie mit erlaubten Befehlen neu an. */
    private String welt(String[] w) {
        if (mc.level != null) return "FEHLER erst „hauptmenue“";
        if (mc.getLevelSource().levelExists(w[0])) {
            mc.createWorldOpenFlows().openWorld(w[0], () -> mc.setScreen(new TitleScreen()));
            return "öffnet";
        }
        GameType art = w.length > 1 && w[1].equals("ueberleben") ? GameType.SURVIVAL : GameType.CREATIVE;
        long seed = w.length > 2 ? Long.parseLong(w[2]) : 1;
        mc.createWorldOpenFlows().createFreshLevel(w[0],
                new LevelSettings(w[0], art, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                new WorldOptions(seed, true, false),
                reg -> reg.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.NORMAL).value().createWorldDimensions(),
                mc.screen);
        return "legt an";
    }

    /** foto datei.png [ohne]: ganzes Fenster, mit „ohne“ ohne Anzeigen und Hand. */
    private void foto(String[] w, CompletableFuture<String> antwort) {
        boolean vorher = mc.options.hideGui;
        if (w.length > 1 && w[1].equals("ohne")) mc.options.hideGui = true;
        CompletableFuture<String> pause = new CompletableFuture<>();
        pause.thenRun(() -> {
            try (NativeImage bild = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                File ziel = new File(w[0]);
                if (ziel.getParentFile() != null) ziel.getParentFile().mkdirs();
                bild.writeToFile(ziel);
                antwort.complete(ziel.getAbsolutePath() + " " + bild.getWidth() + "x" + bild.getHeight());
            } catch (Exception fehler) {
                antwort.complete("FEHLER " + fehler);
            } finally {
                mc.options.hideGui = vorher;
            }
        });
        // Ein paar Takte, damit das Bild nach dem letzten Befehl sicher neu gezeichnet ist.
        wartende.add(new Warten(takt + 4, pause));
    }

    private List<AbstractWidget> knoepfe() {
        List<AbstractWidget> alle = new ArrayList<>();
        if (mc.screen != null) sammle(mc.screen, alle);
        return alle;
    }

    private static void sammle(ContainerEventHandler kasten, List<AbstractWidget> alle) {
        for (GuiEventListener kind : kasten.children()) {
            if (kind instanceof AbstractWidget knopf && knopf.visible) alle.add(knopf);
            if (kind instanceof ContainerEventHandler innen) sammle(innen, alle);
        }
    }

    private String liste() {
        StringBuilder s = new StringBuilder(stand());
        s.append("\nFläche ").append(mc.getWindow().getGuiScaledWidth()).append('x').append(mc.getWindow().getGuiScaledHeight());
        for (AbstractWidget k : knoepfe()) {
            s.append(String.format("%n%d,%d %dx%d %s „%s“%s", k.getX(), k.getY(), k.getWidth(), k.getHeight(),
                    k.getClass().getSimpleName(), k.getMessage().getString(), k.active ? "" : " (aus)"));
        }
        if (mc.screen instanceof AbstractContainerScreen<?> kiste) {
            for (var platz : kiste.getMenu().slots) {
                if (platz.hasItem()) s.append(String.format("%nPlatz %d: %s", platz.index, platz.getItem()));
            }
        }
        return s.toString();
    }

    private String knopf(String text) {
        for (AbstractWidget k : knoepfe()) {
            String name = k.getMessage().getString();
            if (k.active && name.toLowerCase(Locale.ROOT).contains(text.toLowerCase(Locale.ROOT))) {
                double x = k.getX() + k.getWidth() / 2.0, y = k.getY() + k.getHeight() / 2.0;
                maus(x, y);
                mc.screen.mouseClicked(x, y, 0);
                if (mc.screen != null) mc.screen.mouseReleased(x, y, 0);
                return "ok „" + name + "“";
            }
        }
        return "FEHLER kein Knopf „" + text + "“\n" + liste();
    }

    /** klick x y [rechts]: Koordinaten wie in „liste“ (GUI-Punkte, nicht Bildpunkte). */
    private String klick(String[] w) {
        double x = Double.parseDouble(w[0]), y = Double.parseDouble(w[1]);
        int knopf = w.length > 2 && w[2].equals("rechts") ? 1 : 0;
        maus(x, y);
        mc.screen.mouseMoved(x, y);
        boolean getroffen = mc.screen.mouseClicked(x, y, knopf);
        if (mc.screen != null) mc.screen.mouseReleased(x, y, knopf);
        return "" + getroffen;
    }

    /** platz nummer [klick|rechts|alles]: Maus auf einen Inventarplatz (zeigt den Tooltip), auf Wunsch mit Klick. */
    private String platz(String[] w) {
        if (!(mc.screen instanceof AbstractContainerScreen<?> kiste)) return "FEHLER kein Inventar offen";
        var platz = kiste.getMenu().slots.get(Integer.parseInt(w[0]));
        maus(kiste.getGuiLeft() + platz.x + 8, kiste.getGuiTop() + platz.y + 8);
        String inhalt = platz.getItem().toString();
        if (w.length > 1) {
            mc.gameMode.handleInventoryMouseClick(kiste.getMenu().containerId, platz.index, w[1].equals("rechts") ? 1 : 0,
                    w[1].equals("alles") ? ClickType.QUICK_MOVE : ClickType.PICKUP, mc.player);
        }
        return inhalt;
    }

    private double mausX() {
        return mc.mouseHandler.xpos() * mc.getWindow().getGuiScaledWidth() / mc.getWindow().getScreenWidth();
    }

    private double mausY() {
        return mc.mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / mc.getWindow().getScreenHeight();
    }

    private void maus(double x, double y) {
        GLFW.glfwSetCursorPos(mc.getWindow().getWindow(), x * mc.getWindow().getScreenWidth() / mc.getWindow().getGuiScaledWidth(),
                y * mc.getWindow().getScreenHeight() / mc.getWindow().getGuiScaledHeight());
    }

    private KeyMapping belegung(String name) {
        for (KeyMapping k : mc.options.keyMappings) if (k.getName().equals(name)) return k;
        throw new IllegalArgumentException("keine Tastenbelegung " + name);
    }

    /** Alle belegten Tasten, gleiche Tasten untereinander. „!“ steht vor Paaren, die sich wirklich in die Quere kommen. */
    private String tasten() {
        List<String> zeilen = new ArrayList<>();
        for (KeyMapping k : mc.options.keyMappings) {
            if (k.isUnbound()) continue;
            List<String> gegner = new ArrayList<>();
            for (KeyMapping a : mc.options.keyMappings) if (a != k && !a.isUnbound() && a.same(k)) gegner.add(a.getName());
            zeilen.add(k.getKeyModifier() + "+" + k.getKey().getName().replace("key.", "") + "\t" + (gegner.isEmpty() ? " " : "!") + k.getName()
                    + "\t" + k.getKeyConflictContext() + (gegner.isEmpty() ? "" : "\tgegen " + gegner));
        }
        zeilen.sort(null);
        return String.join("\n", zeilen);
    }

    /** taste e | taste escape | taste key.inventory: drückt eine Taste, im Menü oder im Spiel. */
    private String taste(String[] w) {
        InputConstants.Key t = w[0].startsWith("key.") ? belegung(w[0]).getKey()
                : InputConstants.getKey("key.keyboard." + w[0].toLowerCase(Locale.ROOT));
        int code = GLFW.glfwGetKeyScancode(t.getValue());
        mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), t.getValue(), code, 1, 0);
        mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), t.getValue(), code, 0, 0);
        return "ok " + t.getName();
    }
}
