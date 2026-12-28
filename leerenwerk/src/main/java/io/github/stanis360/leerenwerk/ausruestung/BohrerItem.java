package io.github.stanis360.leerenwerk.ausruestung;

import io.github.stanis360.leerenwerk.Leerenwerk;
import io.github.stanis360.leerenwerk.Register;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/** Spitzhacke, Axt und Schaufel in einem, mit Strom statt Haltbarkeit. */
public final class BohrerItem extends Item implements Geraet {
    private static final float[] TEMPO = {9, 14, 22, 36, 60};
    private static final List<TagKey<Block>> ZU_HART = List.of(BlockTags.INCORRECT_FOR_IRON_TOOL, BlockTags.INCORRECT_FOR_DIAMOND_TOOL, BlockTags.INCORRECT_FOR_NETHERITE_TOOL);
    /** Während die Fläche abgebaut wird, darf jeder Block darin nicht wieder eine Fläche auslösen. */
    private static boolean flaecheLaeuft;

    BohrerItem(Properties p) {
        super(p.stacksTo(1).fireResistant());
    }

    @Override
    public Modul.Teil teil() {
        return Modul.Teil.BOHRER;
    }

    // ------------------------------------------------------------ Abbauen

    public static boolean unserBlock(BlockState b) {
        return BuiltInRegistries.BLOCK.getKey(b.getBlock()).getNamespace().equals(Leerenwerk.ID);
    }

    @Override
    public float getDestroySpeed(ItemStack s, BlockState b) {
        if (Geraet.strom(s) == 0) {
            return 1;
        }
        float t = TEMPO[Geraet.stufe(s) - 1];
        // Beim Umbauen der Fabrik soll eine Maschine nicht länger dauern als eine Wand.
        return unserBlock(b) ? Math.max(t, 50) : t;
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack s, BlockState b) {
        return Geraet.strom(s) > 0 && !b.is(ZU_HART.get(Math.min(Geraet.stufe(s), ZU_HART.size()) - 1))
                && (b.is(BlockTags.MINEABLE_WITH_PICKAXE) || b.is(BlockTags.MINEABLE_WITH_AXE) || b.is(BlockTags.MINEABLE_WITH_SHOVEL) || b.is(BlockTags.MINEABLE_WITH_HOE) || unserBlock(b));
    }

    @Override
    public boolean canPerformAction(ItemStack s, ItemAbility a) {
        return Geraet.strom(s) > 0 && (a == ItemAbilities.PICKAXE_DIG || a == ItemAbilities.AXE_DIG || a == ItemAbilities.SHOVEL_DIG);
    }

    private static int blockkosten(ItemStack s, float haerte) {
        return Geraet.kosten(s, 40 + 20 * Math.min(50, haerte));
    }

    @Override
    public boolean mineBlock(ItemStack s, Level level, BlockState b, BlockPos pos, LivingEntity wer) {
        float haerte = b.getDestroySpeed(level, pos);
        if (level.isClientSide || haerte == 0) {
            return true;
        }
        Geraet.verbrauche(s, blockkosten(s, haerte));
        if (wer instanceof ServerPlayer p && !flaecheLaeuft && flaeche(s) > 0 && p.getMainHandItem() == s && !ultimine()) {
            flaecheLaeuft = true;
            try {
                for (BlockPos q : flaeche(p, s, pos, b)) {
                    if (Geraet.strom(s) == 0) {
                        break;
                    }
                    // Der gewöhnliche Weg eines Spielers: fragt BreakEvent, Rechte und Beute wie bei jedem anderen Block.
                    p.gameMode.destroyBlock(q);
                }
            } finally {
                flaecheLaeuft = false;
            }
        }
        return true;
    }

    /** FTB Ultimine baut seine Blöcke einzeln über den Spieler ab. Mit unserer Fläche an jedem davon würde aus einer Ader ein Krater. */
    private static boolean ultimine() {
        return StackWalker.getInstance().walk(f -> f.anyMatch(r -> r.getClassName().startsWith("dev.ftb.mods.ftbultimine")));
    }

    // ------------------------------------------------------------ Fläche

    /** 0 ist ein Block, 1 sind 3 mal 3, 2 sind 5 mal 5. */
    public static int flaeche(ItemStack s) {
        return Math.min(s.getOrDefault(Ausruestung.FLAECHE.get(), 0), groessteFlaeche(s));
    }

    public static int groessteFlaeche(ItemStack s) {
        return Geraet.stufe(s) / 2;
    }

    static void flaecheWeiter(ItemStack s, int schritt, Player p) {
        int zahl = groessteFlaeche(s) + 1;
        if (zahl == 1) {
            p.displayClientMessage(Component.translatable("leerenwerk.bohrer.flaeche.spaeter"), true);
            return;
        }
        int neu = Math.floorMod(flaeche(s) + schritt, zahl);
        s.set(Ausruestung.FLAECHE.get(), neu);
        p.displayClientMessage(Component.translatable("leerenwerk.bohrer.flaeche", 2 * neu + 1, 2 * neu + 1), true);
        p.level().playSound(null, p.blockPosition(), SoundEvents.COPPER_BULB_TURN_ON, p.getSoundSource(), 0.6f, 1 + neu * 0.2f);
    }

    /** Die Nachbarn, die mit abgebaut werden, ohne den getroffenen Block selbst. */
    public static List<BlockPos> flaeche(Player p, ItemStack s, BlockPos mitte, BlockState getroffen) {
        int r = flaeche(s);
        Level level = p.level();
        if (r == 0 || !getroffen.canHarvestBlock(level, mitte, p)) {
            return List.of();
        }
        HitResult blick = p.pick(p.blockInteractionRange() + 1, 1, false);
        Direction.Axis achse = blick instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK && h.getBlockPos().equals(mitte) ? h.getDirection().getAxis()
                : Direction.orderedByNearest(p)[0].getAxis();
        float grenze = 3 * Math.max(1, getroffen.getDestroySpeed(level, mitte));
        List<BlockPos> aus = new ArrayList<>();
        for (int a = -r; a <= r; a++) {
            for (int b = -r; b <= r; b++) {
                BlockPos q = switch (achse) {
                    case X -> mitte.offset(0, b, a);
                    case Y -> mitte.offset(a, 0, b);
                    case Z -> mitte.offset(a, b, 0);
                };
                BlockState hier = level.getBlockState(q);
                float haerte = hier.getDestroySpeed(level, q);
                // Kisten und Maschinen nimmt nur ein gezielter Klick mit.
                if (!q.equals(mitte) && !hier.isAir() && haerte >= 0 && haerte <= grenze && !hier.hasBlockEntity() && hier.getFluidState().isEmpty() && hier.canHarvestBlock(level, q, p)) {
                    aus.add(q);
                }
            }
        }
        return aus;
    }

    // ------------------------------------------------------------ Module

    @Override
    public int getEnchantmentLevel(ItemStack s, Holder<Enchantment> e) {
        return Math.max(super.getEnchantmentLevel(s, e), vomModul(s, e));
    }

    private static int vomModul(ItemStack s, Holder<Enchantment> e) {
        return e.is(Enchantments.FORTUNE) && Geraet.wirkt(s, Modul.GLUECK) ? Geraet.stufe(s) : e.is(Enchantments.SILK_TOUCH) && Geraet.wirkt(s, Modul.BEHUTSAM) ? 1 : 0;
    }

    @Override
    public ItemEnchantments getAllEnchantments(ItemStack s, RegistryLookup<Enchantment> alle) {
        ItemEnchantments e = super.getAllEnchantments(s, alle);
        if (!Geraet.wirkt(s, Modul.GLUECK) && !Geraet.wirkt(s, Modul.BEHUTSAM)) {
            return e;
        }
        ItemEnchantments.Mutable m = new ItemEnchantments.Mutable(e);
        for (var k : List.of(Enchantments.FORTUNE, Enchantments.SILK_TOUCH)) {
            alle.get(k).ifPresent(h -> m.upgrade(h, vomModul(s, h)));
        }
        return m.toImmutable();
    }

    // ------------------------------------------------------------ Klicks

    @Override
    public InteractionResult onItemUseFirst(ItemStack s, UseOnContext ctx) {
        if (ctx.getPlayer() != null && ctx.isSecondaryUseActive() && Geraet.einbau(s).zahl(Modul.ME_SENDER) > 0 && Sender.amNetz(ctx.getLevel(), ctx.getClickedPos())) {
            if (!ctx.getLevel().isClientSide) {
                s.set(Ausruestung.NETZ.get(), GlobalPos.of(ctx.getLevel().dimension(), ctx.getClickedPos()));
                ctx.getPlayer().displayClientMessage(Component.translatable("leerenwerk.bohrer.verknuepft", ctx.getLevel().getBlockState(ctx.getClickedPos()).getBlock().getName()), true);
                ctx.getLevel().playSound(null, ctx.getClickedPos(), SoundEvents.BEACON_ACTIVATE, ctx.getPlayer().getSoundSource(), 0.5f, 1.6f);
            }
            return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
        }
        return ctx.isSecondaryUseActive() ? InteractionResult.PASS : Geraet.laden(s, ctx);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (!p.isSecondaryUseActive()) {
            return InteractionResultHolder.pass(s);
        }
        if (!level.isClientSide) {
            flaecheWeiter(s, 1, p);
        }
        return InteractionResultHolder.success(s);
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack s, ItemStack zeiger, Slot fach, ClickAction art, Player p, SlotAccess hand) {
        return Geraet.klick(s, zeiger, fach, art, p, hand);
    }

    // ------------------------------------------------------------ Darstellung

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack s) {
        double schaden = Geraet.strom(s) == 0 ? 0 : 3 + 1.5 * Geraet.stufe(s);
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, schaden, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, -2.8, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND).build();
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack alt, ItemStack neu, boolean fachNeu) {
        return fachNeu || alt.getItem() != neu.getItem();
    }

    /** Der Strom sinkt auch mitten im Abbau, zum Beispiel durch ein Menü. Das darf den Fortschritt nicht zurücksetzen. */
    @Override
    public boolean shouldCauseBlockBreakReset(ItemStack alt, ItemStack neu) {
        return alt.getItem() != neu.getItem();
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
        int f = 2 * flaeche(s) + 1;
        text.add(Component.translatable("leerenwerk.bohrer.flaeche", f, f).withStyle(ChatFormatting.GRAY));
        if (Geraet.einbau(s).zahl(Modul.ME_SENDER) > 0) {
            GlobalPos n = s.get(Ausruestung.NETZ.get());
            text.add((n == null ? Component.translatable("leerenwerk.bohrer.netz.ohne").withStyle(ChatFormatting.RED)
                    : Component.translatable("leerenwerk.bohrer.netz", n.pos().getX(), n.pos().getY(), n.pos().getZ()).withStyle(ChatFormatting.AQUA)));
        }
        if (Geraet.strom(s) == 0) {
            text.add(Component.translatable("leerenwerk.bohrer.leer").withStyle(ChatFormatting.RED));
        }
        if (groessteFlaeche(s) > 0) {
            text.add(Component.translatable("leerenwerk.bohrer.hinweis.flaeche").withStyle(ChatFormatting.DARK_GRAY));
        }
        Geraet.hinweise(s, text);
    }
}
