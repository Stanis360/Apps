package io.github.stanis360.leerenwerk.ausruestung;

import appeng.api.config.AccessRestriction;
import appeng.api.config.Actionable;
import appeng.api.implementations.items.IAEItemPowerStorage;
import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.Stufe;
import io.github.stanis360.leerenwerk.anlage.AnlagenBE;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

/** Gemeinsames von Anzugteilen und Bohrer: Strom, Stufe und Module, alles als Datenkomponenten am Gegenstand. */
public interface Geraet extends IAEItemPowerStorage {
    /** So viel fasst das Teil je Stufe ohne Zusatzakkus. */
    int[] SPEICHER = {100_000, 400_000, 2_000_000, 10_000_000, 50_000_000};

    Modul.Teil teil();

    static int stufe(ItemStack s) {
        return s.getOrDefault(Register.STUFE.get(), 1);
    }

    static Einbau einbau(ItemStack s) {
        return s.getOrDefault(Ausruestung.EINBAU.get(), Einbau.LEER);
    }

    static int plaetze(ItemStack s) {
        return stufe(s);
    }

    /** Eingebaut und eingeschaltet, mit oder ohne Strom. */
    static boolean an(ItemStack s, Modul m) {
        return s.getItem() instanceof Geraet && einbau(s).an(m);
    }

    /** Eingeschaltet und nicht leer. */
    static boolean wirkt(ItemStack s, Modul m) {
        return strom(s) > 0 && an(s, m);
    }

    // ------------------------------------------------------------ Strom

    static int strom(ItemStack s) {
        return einbau(s).zahl(Modul.STERNAKKU) > 0 ? speicher(s) : s.getOrDefault(Ausruestung.STROM.get(), 0);
    }

    static int speicher(ItemStack s) {
        return SPEICHER[stufe(s) - 1] * (1 + einbau(s).zahl(Modul.ZUSATZAKKU));
    }

    static void setzen(ItemStack s, int menge) {
        if (einbau(s).zahl(Modul.STERNAKKU) > 0) {
            return;
        }
        if (menge <= 0) {
            s.remove(Ausruestung.STROM.get());
        } else {
            s.set(Ausruestung.STROM.get(), Math.min(menge, speicher(s)));
        }
    }

    /** Nimmt den Strom nur, wenn er ganz reicht. */
    static boolean zahle(ItemStack s, int kosten) {
        int da = strom(s);
        if (da < kosten || da == 0) {
            return false;
        }
        setzen(s, da - kosten);
        return true;
    }

    /** Nimmt, was da ist. */
    static void verbrauche(ItemStack s, int kosten) {
        if (kosten > 0 && strom(s) > 0) {
            setzen(s, strom(s) - kosten);
        }
    }

    /** Was ein Vorgang auf dieser Stufe kostet. */
    static int kosten(ItemStack s, double fe) {
        return Math.max(1, (int) Math.round(fe * Stufe.verbrauch(stufe(s))));
    }

    /** Der Speicher für Flux Networks, Rückenlader und alle anderen. Herausziehen darf niemand. */
    record Zelle(ItemStack s) implements IEnergyStorage {
        @Override
        public int receiveEnergy(int menge, boolean probe) {
            int n = Math.clamp(speicher(s) - strom(s), 0, Math.max(0, menge));
            if (!probe && n > 0) {
                setzen(s, strom(s) + n);
            }
            return n;
        }

        @Override
        public int extractEnergy(int menge, boolean probe) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            return strom(s);
        }

        @Override
        public int getMaxEnergyStored() {
            return speicher(s);
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    }

    // ------------------------------------------------------------ AE2-Ladestation, 1 AE sind 2 FE

    @Override
    default double injectAEPower(ItemStack s, double ae, Actionable modus) {
        // Der Rest unter 1 FE geht zurück, sonst verschwände er.
        int n = new Zelle(s).receiveEnergy((int) Math.min(Integer.MAX_VALUE, ae * 2), modus == Actionable.SIMULATE);
        return Math.max(0, ae - n / 2.0);
    }

    @Override
    default double extractAEPower(ItemStack s, double ae, Actionable modus) {
        return 0;
    }

    @Override
    default double getAEMaxPower(ItemStack s) {
        return speicher(s) / 2.0;
    }

    @Override
    default double getAECurrentPower(ItemStack s) {
        return strom(s) / 2.0;
    }

    @Override
    default AccessRestriction getPowerFlow(ItemStack s) {
        return AccessRestriction.WRITE;
    }

    /** Leer bis voll dauert in der Ladestation auf jeder Stufe gleich lang. */
    @Override
    default double getChargeRate(ItemStack s) {
        return SPEICHER[stufe(s) - 1] / 2.0 / 200;
    }

    // ------------------------------------------------------------ Module und Ausbau

    /** Warum das Modul nicht passt, oder null. */
    @Nullable
    static Component hindernis(ItemStack s, Modul m) {
        Modul.Teil teil = ((Geraet) s.getItem()).teil();
        if (!m.teile().contains(teil)) {
            return Component.translatable("leerenwerk.modul.falsch", s.getHoverName());
        }
        if (!m.mehrfach() && einbau(s).zahl(m) > 0) {
            return Component.translatable("leerenwerk.modul.schon");
        }
        if (m == Modul.GLUECK && einbau(s).zahl(Modul.BEHUTSAM) > 0 || m == Modul.BEHUTSAM && einbau(s).zahl(Modul.GLUECK) > 0) {
            return Component.translatable("leerenwerk.modul.entweder");
        }
        return einbau(s).plaetze().size() >= plaetze(s) ? Component.translatable("leerenwerk.modul.kein_platz") : null;
    }

    static boolean einbauen(ItemStack s, Modul m) {
        if (hindernis(s, m) != null) {
            return false;
        }
        s.set(Ausruestung.EINBAU.get(), einbau(s).mit(m));
        return true;
    }

    /** Nimmt das zuletzt eingebaute Modul heraus. */
    static ItemStack ausbauen(ItemStack s) {
        List<Einbau.Platz> l = einbau(s).plaetze();
        if (l.isEmpty()) {
            return ItemStack.EMPTY;
        }
        Modul m = Modul.von(l.getLast().modul());
        Einbau neu = einbau(s).ohneLetztes();
        if (neu.plaetze().isEmpty()) {
            s.remove(Ausruestung.EINBAU.get());
        } else {
            s.set(Ausruestung.EINBAU.get(), neu);
        }
        setzen(s, strom(s));
        return m == null ? ItemStack.EMPTY : new ItemStack(Register.item(m.id()));
    }

    static boolean aufwerten(ItemStack s, ItemStack satz) {
        int n = stufe(s) + 1;
        if (n > Stufe.HOECHSTE || !satz.is(Register.item("ausbau_" + n))) {
            return false;
        }
        s.set(Register.STUFE.get(), n);
        return true;
    }

    /** Klick im Inventar mit etwas am Zeiger auf das Teil, so wie beim Bündel. */
    static boolean klick(ItemStack s, ItemStack zeiger, Slot fach, ClickAction art, Player p, SlotAccess hand) {
        if (!fach.allowModification(p) || s.getCount() != 1) {
            return false;
        }
        if (zeiger.isEmpty()) {
            if (art != ClickAction.SECONDARY || einbau(s).plaetze().isEmpty()) {
                return false;
            }
            hand.set(ausbauen(s));
            ton(p, SoundEvents.ITEM_FRAME_REMOVE_ITEM, 1.2f);
        } else if (zeiger.getItem() instanceof ModulItem m) {
            Component grund = hindernis(s, m.modul());
            if (grund != null) {
                melde(p, grund);
                return true;
            }
            einbauen(s, m.modul());
            zeiger.shrink(1);
            ton(p, SoundEvents.ITEM_FRAME_ADD_ITEM, 1.2f);
        } else if (aufwerten(s, zeiger)) {
            zeiger.shrink(1);
            ton(p, SoundEvents.SMITHING_TABLE_USE, 1.2f);
        } else {
            return false;
        }
        fach.setChanged();
        return true;
    }

    private static void ton(Player p, SoundEvent e, float hoehe) {
        p.playSound(e, 0.8f, hoehe);
    }

    /** Im offenen Inventar sieht man die Zeile über der Leiste nicht gut, darum der Ton dazu. */
    private static void melde(Player p, Component text) {
        if (p.level().isClientSide) {
            p.displayClientMessage(text.copy().withStyle(ChatFormatting.RED), true);
            ton(p, SoundEvents.VILLAGER_NO, 1);
        }
    }

    // ------------------------------------------------------------ Laden an Akku und Kraftwerk

    /** Rechtsklick auf unseren Akku oder ein Kraftwerk lädt sofort. Ist das Gerät voll, öffnet der Klick wie sonst das Menü. */
    static InteractionResult laden(ItemStack s, UseOnContext ctx) {
        if (!(ctx.getLevel().getBlockEntity(ctx.getClickedPos()) instanceof AnlagenBE) || strom(s) >= speicher(s)) {
            return InteractionResult.PASS;
        }
        IEnergyStorage quelle = ctx.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, ctx.getClickedPos(), null);
        if (quelle == null || !quelle.canExtract()) {
            return InteractionResult.PASS;
        }
        if (ctx.getLevel().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        int n = quelle.extractEnergy(speicher(s) - strom(s), false);
        if (n > 0) {
            setzen(s, strom(s) + n);
            ctx.getLevel().playSound(null, ctx.getClickedPos(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 0.4f, 1.8f);
        }
        if (ctx.getPlayer() != null) {
            ctx.getPlayer().displayClientMessage(n > 0 ? Component.translatable("leerenwerk.ausruestung.geladen", zahl(strom(s)), zahl(speicher(s))) : Component.translatable("leerenwerk.ausruestung.quelle_leer"), true);
        }
        return InteractionResult.SUCCESS;
    }

    // ------------------------------------------------------------ Anzeige

    static String zahl(int n) {
        return String.format(java.util.Locale.GERMAN, "%,d", n);
    }

    static int balken(ItemStack s) {
        return Mth.clamp(Math.round(13f * ((float) strom(s) / speicher(s))), 0, 13);
    }

    static int balkenfarbe(ItemStack s) {
        return strom(s) * 5L < speicher(s) ? 0xD6453F : 0xE58A1F;
    }

    static void text(ItemStack s, List<Component> text) {
        text.add(Component.translatable("leerenwerk.anlage.stufe", stufe(s)).withStyle(ChatFormatting.AQUA));
        text.add(Component.translatable("leerenwerk.strom", zahl(strom(s)), zahl(speicher(s))).withStyle(strom(s) > 0 ? ChatFormatting.GOLD : ChatFormatting.RED));
        Einbau e = einbau(s);
        text.add(Component.translatable("leerenwerk.ausruestung.module", e.plaetze().size(), plaetze(s)).withStyle(ChatFormatting.GRAY));
        for (Einbau.Platz p : e.plaetze()) {
            MutableComponent zeile = Component.literal(p.an() ? " ● " : " ○ ").append(Component.translatable("item.leerenwerk." + p.modul()));
            text.add(zeile.withStyle(p.an() ? ChatFormatting.DARK_AQUA : ChatFormatting.DARK_GRAY));
        }
    }

    static void hinweise(ItemStack s, List<Component> text) {
        text.add(Component.translatable("leerenwerk.ausruestung.hinweis.module").withStyle(ChatFormatting.DARK_GRAY));
        if (stufe(s) < Stufe.HOECHSTE) {
            text.add(Component.translatable("leerenwerk.ausruestung.hinweis.ausbau", Component.translatable("item.leerenwerk.ausbau_" + (stufe(s) + 1))).withStyle(ChatFormatting.DARK_GRAY));
        }
        text.add(Component.translatable("leerenwerk.ausruestung.hinweis.menue", Component.keybind("key.leerenwerk.ausruestung")).withStyle(ChatFormatting.DARK_GRAY));
    }
}
