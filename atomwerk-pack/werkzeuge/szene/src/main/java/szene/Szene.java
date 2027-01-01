package szene;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Drehbuch, eine Anweisung je Zeile:
 * welt flach|normal|skyblockbuilder:skyblock, warte N, /befehl, foto name, nutze x y z seite, klick x y (Menüpunkte), inventar, neuewelt, drueck taste, schirm (aktuelles Menü melden), zu, ende
 */
@Mod(value = "szene", dist = Dist.CLIENT)
public final class Szene {
    private final ArrayDeque<String> lines = new ArrayDeque<>();
    private int wait = 40;
    private boolean loading;

    public Szene() throws Exception {
        String file = System.getProperty("szene", "");
        if (file.isEmpty()) {
            return;
        }
        lines.addAll(Files.readAllLines(Path.of(file)).stream().map(String::strip).filter(l -> !l.isEmpty() && !l.startsWith("#")).toList());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick(Minecraft.getInstance()));
    }

    private void tick(Minecraft mc) {
        if (mc.getOverlay() != null || wait-- > 0) {
            return;
        }
        if (loading) {
            if (mc.player == null || mc.screen != null && !(mc.screen instanceof TitleScreen) && mc.level == null) {
                return;
            }
            loading = false;
            wait = 60;
            return;
        }
        while (!lines.isEmpty() && wait <= 0 && !loading) {
            String line = lines.poll();
            System.out.println("SZENE " + line);
            String[] p = line.split(" ");
            switch (p[0]) {
                case "welt" -> {
                    loading = true;
                    mc.options.pauseOnLostFocus = false;
                    mc.createWorldOpenFlows().createFreshLevel("szene" + System.currentTimeMillis(), new LevelSettings("szene", GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
                            new GameRules(), WorldDataConfiguration.DEFAULT), new WorldOptions(1, false, false),
                            r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(p[1].contains(":") ? net.minecraft.resources.ResourceKey.create(Registries.WORLD_PRESET, net.minecraft.resources.ResourceLocation.parse(p[1])) : p[1].equals("flach") ? WorldPresets.FLAT : WorldPresets.NORMAL).value().createWorldDimensions(), mc.screen);
                }
                case "warte" -> wait = Integer.parseInt(p[1]);
                case "foto" -> {
                    Screenshot.grab(mc.gameDirectory, p[1] + ".png", mc.getMainRenderTarget(), c -> System.out.println("SZENE " + c.getString()));
                    wait = 2;
                }
                case "nutze" -> {
                    BlockPos pos = new BlockPos(Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]));
                    Direction side = Direction.byName(p[4]);
                    mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos).relative(side, 0.5), side, pos, false));
                    wait = 10;
                }
                case "klick" -> {
                    double x = Double.parseDouble(p[1]);
                    double y = Double.parseDouble(p[2]);
                    mc.screen.mouseClicked(x, y, 0);
                    if (mc.screen != null) mc.screen.mouseReleased(x, y, 0);
                    wait = 5;
                }
                case "maus" -> {
                    double s = mc.getWindow().getGuiScale();
// Ohne Fensterverwaltung meldet GLFW keine Mausbewegung, deshalb direkt setzen.
                    try {
                        for (int i = 0; i < 2; i++) {
                            var f = net.minecraft.client.MouseHandler.class.getDeclaredField(i == 0 ? "xpos" : "ypos");
                            f.setAccessible(true);
                            f.setDouble(mc.mouseHandler, Double.parseDouble(p[1 + i]) * s);
                        }
                    } catch (ReflectiveOperationException e) {
                        throw new IllegalStateException(e);
                    }
                    wait = 5;
                }
                case "taste" -> {
                    mc.screen.keyPressed(Integer.parseInt(p[1]), 0, 0);
                    wait = 5;
                }
                case "neuewelt" -> {
                    net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.openFresh(mc, mc.screen);
                    wait = 40;
                }
                case "inventar" -> {
                    mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
                    wait = 10;
                }
                // Wie eine echte Taste, damit auch JEI sie bekommt
                case "drueck" -> {
                    mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), Integer.parseInt(p[1]), 1, 1, 0);
                    mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), Integer.parseInt(p[1]), 1, 0, 0);
                    wait = 20;
                }
                case "schirm" -> System.out.println("SZENE Schirm: " + (mc.screen == null ? "keiner" : mc.screen.getClass() + " " + mc.screen.width + "x" + mc.screen.height));
                case "zu" -> {
                    if (mc.player != null) {
                        mc.player.closeContainer();
                    }
                    mc.setScreen(null);
                }
                case "ende" -> mc.stop();
                default -> {
                    if (line.startsWith("/")) {
                        mc.getSingleplayerServer().execute(() -> mc.getSingleplayerServer().getCommands()
                                .performPrefixedCommand(mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().createCommandSourceStack().withPermission(4), line.substring(1)));
                    }
                }
            }
        }
    }
}
