package io.github.stanis360.bunkerwerk.welt;

import com.mojang.brigadier.arguments.StringArgumentType;
import io.github.stanis360.bunkerwerk.Bunkerwerk;
import io.github.stanis360.bunkerwerk.Inhalt;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Bau beim ersten Start, sicherer Einstieg, Sperre gegen Teleport und der Befehl für Spielleiter. */
@EventBusSubscriber(modid = Bunkerwerk.ID)
public final class WeltEreignisse {
    static final ResourceKey<Biome> TIEFE = ResourceKey.create(Registries.BIOME, Bunkerwerk.id("tiefe"));

    private WeltEreignisse() {}

    /** Nur in der Steinwelt gibt es den Bunker, nicht in flachen oder fremden Welten. */
    private static boolean steinwelt(ServerLevel l) {
        return l.dimension() == Level.OVERWORLD && l.getChunkSource().getGenerator().getBiomeSource().possibleBiomes().stream().anyMatch(b -> b.is(TIEFE));
    }

    @SubscribeEvent
    static void einstieg(LevelEvent.CreateSpawnPosition e) {
        if (e.getLevel() instanceof ServerLevel l && steinwelt(l)) {
            e.getSettings().setSpawn(Bunker.ORT.offset(Bunkerbau.EINSTIEG), Bunkerbau.BLICK);
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void gestartet(ServerStartedEvent e) {
        MinecraftServer s = e.getServer();
        ServerLevel l = s.overworld();
        Fortschritt f = Fortschritt.von(s);
        if (f.ursprung() == null && steinwelt(l)) {
            for (var r : List.of(GameRules.RULE_DOINSOMNIA, GameRules.RULE_DO_PATROL_SPAWNING, GameRules.RULE_DO_TRADER_SPAWNING)) {
                l.getGameRules().getRule(r).set(false, s);
            }
            Bunkerbau.bauen(l, Bunker.ORT);
            f.ursprung = Bunker.ORT;
            f.setDirty();
            l.setDefaultSpawnPos(Bunker.ORT.offset(Bunkerbau.EINSTIEG), Bunkerbau.BLICK);
        }
        Bunker.umbauFortsetzen(s);
    }

    @SubscribeEvent
    static void beendet(net.neoforged.neoforge.event.server.ServerStoppedEvent e) {
        io.github.stanis360.bunkerwerk.me.Werksnetz.vergessen();
        io.github.stanis360.bunkerwerk.zentrale.Lagebild.vergessen();
        Bunker.umbauVergessen();
    }

    @SubscribeEvent
    static void betreten(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            var a = p.server.getAdvancements().get(Bunkerwerk.id("start"));
            Fortschritt f = Fortschritt.von(p.server);
            if (f.ursprung() == null) {
                return;
            }
            if (a != null && !p.getAdvancements().getOrStartProgress(a).isDone()) {
                BlockPos o = f.ursprung().offset(Bunkerbau.EINSTIEG);
                p.connection.teleport(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, Bunkerbau.BLICK, 5);
            }
            Bunker.nachholen(p);
        }
    }

    @SubscribeEvent
    static void teleport(EntityTeleportEvent e) {
        if (e.getEntity().level() instanceof ServerLevel l && l.dimension() == Level.OVERWORLD && !(e instanceof EntityTeleportEvent.TeleportCommand)
                && Bunker.gesperrt(Fortschritt.von(l.getServer()), BlockPos.containing(e.getTarget())) != null) {
            e.setCanceled(true);
            if (e.getEntity() instanceof ServerPlayer p) {
                p.displayClientMessage(Component.translatable("text.bunkerwerk.gesperrt"), true);
            }
        }
    }

    @SubscribeEvent
    static void tick(ServerTickEvent.Post e) {
        MinecraftServer s = e.getServer();
        Bunker.umbauTick(s);
        if (s.getTickCount() % 10 != 0) {
            return;
        }
        Fortschritt f = Fortschritt.von(s);
        for (ServerPlayer p : s.overworld().players()) {
            if (!p.isCreative() && !p.isSpectator()) {
                String raum = Bunker.gesperrt(f, p.blockPosition());
                if (raum != null) {
                    BlockPos z = Bunker.davor(f.ursprung(), raum);
                    p.stopRiding();
                    p.teleportTo(z.getX() + 0.5, z.getY(), z.getZ() + 0.5);
                    p.displayClientMessage(Component.translatable("text.bunkerwerk.gesperrt"), true);
                }
            }
        }
    }

    @SubscribeEvent
    static void befehle(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("bunkerwerk").requires(q -> q.hasPermission(2)).then(Commands.literal("oeffnen").then(
                Commands.argument("was", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(Stream.concat(Inhalt.HALLEN.stream().map(Inhalt.Halle::id), Stream.of("alle", "tor")), b))
                        .executes(c -> {
                            String was = StringArgumentType.getString(c, "was");
                            MinecraftServer s = c.getSource().getServer();
                            if (was.equals("tor")) {
                                Bunker.torOeffnen(s);
                            } else if (was.equals("alle")) {
                                Inhalt.HALLEN.forEach(h -> Bunker.halleOeffnen(s, h.id()));
                            } else if (Inhalt.halle(was) != null) {
                                Bunker.halleOeffnen(s, was);
                            } else {
                                c.getSource().sendFailure(Component.translatable("text.bunkerwerk.befehl.unbekannt", was));
                                return 0;
                            }
                            c.getSource().sendSuccess(() -> Component.translatable("text.bunkerwerk.befehl.offen", was), true);
                            return 1;
                        }))));
    }
}
