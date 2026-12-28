package io.github.stanis360.leerenwerk.ausruestung;

import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Was der getragene Anzug tut. Einmal je Sekunde und bei Schaden, nie jeden Tick. */
public final class Anzug {
    static final EquipmentSlot[] PLAETZE = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    /** So viel Schaden fängt der Schild je Stufe ab. */
    private static final double[] SCHILD = {0.5, 0.6, 0.7, 0.8, 0.9};
    private static final int FE_JE_SCHADEN = 400;
    private static final int FE_JE_HUNGER = 2000;
    private static final int[] LADELEISTUNG = {20_000, 80_000, 400_000, 2_000_000, 10_000_000};
    private static final String NACHT = "leerenwerk_nachtsicht";
    private static final String LEER = "leerenwerk_anzug_leer";

    private Anzug() {}

    /** Das getragene Teil, in dem das Modul eingeschaltet ist und das noch so viel Strom hat. */
    @Nullable
    public static ItemStack mit(Player p, Modul m, int mindestens) {
        for (EquipmentSlot e : PLAETZE) {
            if (AnzugItem.getragen(p, e)) {
                ItemStack s = p.getItemBySlot(e);
                if (Geraet.wirkt(s, m) && Geraet.strom(s) >= mindestens) {
                    return s;
                }
            }
        }
        return null;
    }

    static void tick(PlayerTickEvent.Post e) {
        if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 20 == 0) {
            sekunde(p);
        }
    }

    /** Nach dem Umschalten im Menü soll man nicht auf die nächste Sekunde warten. */
    static void umgeschaltet(ServerPlayer p) {
        nachtsicht(p);
        PacketDistributor.sendToPlayer(p, new Werkstattblick.Liste(mit(p, Modul.WERKSTATTBLICK, 1) == null ? List.of() : Werkstattblick.suche(p)));
    }

    public static void sekunde(ServerPlayer p) {
        nachtsicht(p);
        ItemStack s;
        if (p.getAirSupply() < p.getMaxAirSupply() && (s = mit(p, Modul.ATMUNG, 1)) != null && Geraet.zahle(s, Geraet.kosten(s, 100))) {
            p.setAirSupply(p.getMaxAirSupply());
        }
        if (p.isSprinting() && (s = mit(p, Modul.TEMPO, 1)) != null) {
            Geraet.verbrauche(s, Geraet.kosten(s, 100));
        }
        if (p.isOnFire() && (s = mit(p, Modul.HITZESCHUTZ, 1)) != null && Geraet.zahle(s, Geraet.kosten(s, 200))) {
            p.clearFire();
        }
        if ((s = mit(p, Modul.VERSORGER, 1)) != null) {
            versorgen(p, s);
        }
        if ((s = mit(p, Modul.RUECKENLADER, 1)) != null) {
            laden(p, s);
        }
        // Alle zwei Sekunden genügt, eine Maschine bleibt selten kürzer stehen.
        if (p.tickCount / 20 % 2 == 0 && (s = mit(p, Modul.WERKSTATTBLICK, 1)) != null) {
            Geraet.verbrauche(s, Geraet.kosten(s, 200));
            Werkstattblick.senden(p);
        }
        leere(p);
    }

    /** Sagt einmal Bescheid, wenn einem Teil der Strom ausgeht. */
    private static void leere(ServerPlayer p) {
        int vorher = p.getPersistentData().getInt(LEER);
        int jetzt = 0;
        for (int i = 0; i < PLAETZE.length; i++) {
            if (AnzugItem.getragen(p, PLAETZE[i]) && Geraet.strom(p.getItemBySlot(PLAETZE[i])) == 0) {
                jetzt |= 1 << i;
                if ((vorher & 1 << i) == 0) {
                    p.displayClientMessage(Component.translatable("leerenwerk.ausruestung.geht_aus", p.getItemBySlot(PLAETZE[i]).getHoverName()), true);
                }
            }
        }
        if (jetzt != vorher) {
            p.getPersistentData().putInt(LEER, jetzt);
        }
    }

    private static void nachtsicht(ServerPlayer p) {
        ItemStack s = mit(p, Modul.NACHTSICHT, 1);
        boolean war = p.getPersistentData().getBoolean(NACHT);
        if (s != null) {
            Geraet.verbrauche(s, Geraet.kosten(s, 40));
            // Unter zehn Sekunden Rest fängt das Bild an zu flackern.
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, false));
            p.getPersistentData().putBoolean(NACHT, true);
        } else if (war) {
            p.getPersistentData().remove(NACHT);
            MobEffectInstance da = p.getEffect(MobEffects.NIGHT_VISION);
            // Ein Trank des Spielers bleibt, er läuft länger als unser Rest.
            if (da != null && da.getDuration() <= 260) {
                p.removeEffect(MobEffects.NIGHT_VISION);
            }
        }
    }

    private static void versorgen(ServerPlayer p, ItemStack s) {
        while (p.getFoodData().needsFood() && Geraet.zahle(s, Geraet.kosten(s, FE_JE_HUNGER))) {
            p.getFoodData().eat(1, 0.5f);
        }
    }

    /** Lädt alles andere im Inventar aus der Jacke, zuerst, was in der Hand liegt. */
    static void laden(ServerPlayer p, ItemStack jacke) {
        int offen = Math.min(LADELEISTUNG[Geraet.stufe(jacke) - 1], Geraet.strom(jacke));
        int start = p.getInventory().selected;
        int zahl = p.getInventory().getContainerSize();
        int weg = 0;
        for (int i = 0; i < zahl && weg < offen; i++) {
            ItemStack s = p.getInventory().getItem((start + i) % zahl);
            if (s.isEmpty() || s == jacke || s.getCount() != 1) {
                continue;
            }
            IEnergyStorage z = s.getCapability(Capabilities.EnergyStorage.ITEM);
            if (z != null && z.canReceive()) {
                weg += z.receiveEnergy(offen - weg, false);
            }
        }
        Geraet.verbrauche(jacke, weg);
    }

    // ------------------------------------------------------------ Schaden

    static void schadenKommt(LivingIncomingDamageEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && e.getSource().is(DamageTypeTags.IS_FIRE)) {
            ItemStack s = mit(p, Modul.HITZESCHUTZ, 1);
            if (s != null && Geraet.zahle(s, Geraet.kosten(s, 200))) {
                p.clearFire();
                e.setCanceled(true);
            }
        }
    }

    static void schaden(LivingDamageEvent.Pre e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || e.getNewDamage() <= 0) {
            return;
        }
        for (EquipmentSlot platz : PLAETZE) {
            if (AnzugItem.getragen(p, platz)) {
                ItemStack s = p.getItemBySlot(platz);
                float davor = e.getNewDamage();
                if (Geraet.wirkt(s, Modul.KRAFTSCHILD)) {
                    int preis = Geraet.kosten(s, FE_JE_SCHADEN);
                    float faengt = (float) Math.min(davor * SCHILD[Geraet.stufe(s) - 1], (double) Geraet.strom(s) / preis);
                    Geraet.verbrauche(s, Math.round(faengt * preis));
                    e.setNewDamage(davor - faengt);
                    leuchten(p, e.getSource());
                }
                // Der Schutz selbst kostet auch etwas, so wie andere Rüstung sich abnutzt.
                Geraet.verbrauche(s, Geraet.kosten(s, 20 * Math.min(50, davor)));
            }
        }
    }

    private static void leuchten(ServerPlayer p, DamageSource quelle) {
        if (quelle.getEntity() != null || quelle.is(DamageTypeTags.IS_EXPLOSION)) {
            p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.7f, 1.6f);
            ((ServerLevel) p.level()).sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY(0.6), p.getZ(), 14, 0.4, 0.6, 0.4, 0.15);
        }
    }

    static void fall(LivingFallEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && e.getDistance() > 3) {
            ItemStack s = mit(p, Modul.DAEMPFER, 1);
            if (s != null && Geraet.zahle(s, Geraet.kosten(s, 30 * Math.min(200, e.getDistance())))) {
                e.setDamageMultiplier(0);
            }
        }
    }

    static void sprung(LivingEvent.LivingJumpEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            ItemStack s = mit(p, Modul.SPRUNG, 1);
            if (s != null) {
                Geraet.verbrauche(s, Geraet.kosten(s, 60));
            }
        }
    }

    /** In der Luft baut man sonst fünfmal langsamer ab. Wer mit Flügeln baut, soll davon nichts merken. */
    static void tempo(PlayerEvent.BreakSpeed e) {
        ItemStack s = e.getEntity().getMainHandItem();
        if (s.getItem() instanceof BohrerItem && Geraet.strom(s) > 0 && !e.getEntity().onGround()) {
            e.setNewSpeed(e.getNewSpeed() * 5);
        }
    }
}
