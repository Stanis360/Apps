package io.github.stanis360.leerenwerk.ausruestung;

import io.github.stanis360.leerenwerk.Leerenwerk;
import io.github.stanis360.leerenwerk.Register;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;

/** Ein Teil des Reinraumanzugs. Schutz und Bewegung hängen nur an Stufe, Strom und Modulen, darum genügen Attribute und kein Zähler je Tick. */
public final class AnzugItem extends ArmorItem implements Geraet {
    /** Rüstungspunkte je Stufe, davor der Grundschutz ohne Strom. */
    private static final int[][] SCHUTZ = {
        {1, 2, 2, 3, 3, 4},
        {3, 6, 7, 8, 9, 10},
        {2, 5, 5, 6, 7, 8},
        {1, 2, 2, 3, 3, 4}};
    private static final double[] ZAEH = {0, 0, 1, 2, 3, 4};

    private final Modul.Teil teil;

    AnzugItem(Modul.Teil teil, Holder<net.minecraft.world.item.ArmorMaterial> stoff, Type art) {
        super(stoff, art, new Properties().stacksTo(1).fireResistant());
        this.teil = teil;
    }

    @Override
    public Modul.Teil teil() {
        return teil;
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack s) {
        int stufe = Geraet.strom(s) > 0 ? Geraet.stufe(s) : 0;
        ItemAttributeModifiers.Builder b = ItemAttributeModifiers.builder();
        dazu(b, Attributes.ARMOR, "schutz", SCHUTZ[teil.ordinal()][stufe], Operation.ADD_VALUE);
        if (ZAEH[stufe] > 0) {
            dazu(b, Attributes.ARMOR_TOUGHNESS, "zaeh", ZAEH[stufe], Operation.ADD_VALUE);
        }
        if (Geraet.wirkt(s, Modul.TEMPO)) {
            dazu(b, Attributes.MOVEMENT_SPEED, "tempo", 0.2 + 0.1 * stufe, Operation.ADD_MULTIPLIED_BASE);
        }
        if (Geraet.wirkt(s, Modul.REICHWEITE)) {
            dazu(b, Attributes.BLOCK_INTERACTION_RANGE, "reichweite", 1 + stufe, Operation.ADD_VALUE);
        }
        if (Geraet.wirkt(s, Modul.STUFENSTEIGER)) {
            dazu(b, Attributes.STEP_HEIGHT, "stufensteiger", stufe < 4 ? 0.5 : 1, Operation.ADD_VALUE);
        }
        if (Geraet.wirkt(s, Modul.SPRUNG)) {
            dazu(b, Attributes.JUMP_STRENGTH, "sprung", 0.08 + 0.04 * stufe, Operation.ADD_VALUE);
            dazu(b, Attributes.SAFE_FALL_DISTANCE, "sprung", 1 + stufe, Operation.ADD_VALUE);
        }
        return b.build();
    }

    private void dazu(ItemAttributeModifiers.Builder b, Holder<Attribute> was, String name, double wert, Operation wie) {
        ResourceLocation id = Leerenwerk.id("anzug_" + getType().getName() + "_" + name);
        b.add(was, new AttributeModifier(id, wert, wie), EquipmentSlotGroup.bySlot(getEquipmentSlot()));
    }

    /** Trägt der Spieler hier eines unserer Teile? */
    static boolean getragen(Player p, EquipmentSlot platz) {
        return p.getItemBySlot(platz).getItem() instanceof AnzugItem a && a.getEquipmentSlot() == platz;
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack s, UseOnContext ctx) {
        return Geraet.laden(s, ctx);
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack s, ItemStack zeiger, Slot fach, ClickAction art, Player p, SlotAccess hand) {
        return Geraet.klick(s, zeiger, fach, art, p, hand);
    }

    @Override
    public boolean isBarVisible(ItemStack s) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack s) {
        return Geraet.balken(s);
    }

    @Override
    public int getBarColor(ItemStack s) {
        return Geraet.balkenfarbe(s);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> text, TooltipFlag flag) {
        Geraet.text(s, text);
        if (Geraet.strom(s) == 0) {
            text.add(Component.translatable("leerenwerk.ausruestung.leer").withStyle(ChatFormatting.RED));
        }
        Geraet.hinweise(s, text);
    }
}
