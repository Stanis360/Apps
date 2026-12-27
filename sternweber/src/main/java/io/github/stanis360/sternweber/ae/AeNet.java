package io.github.stanis360.sternweber.ae;

import appeng.api.AECapabilities;
import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.GridHelper;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IGridNodeListener;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.crafting.CalculationStrategy;
import appeng.api.networking.crafting.CraftingSubmitErrorCode;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.networking.crafting.ICraftingService;
import appeng.api.networking.crafting.ICraftingSimulationRequester;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import io.github.stanis360.sternweber.ModContent;
import io.github.stanis360.sternweber.block.LoomBlockEntity;
import io.github.stanis360.sternweber.logic.Constellation;
import io.github.stanis360.sternweber.logic.Shape;
import io.github.stanis360.sternweber.logic.StarColor;
import io.github.stanis360.sternweber.magic.Net;
import io.github.stanis360.sternweber.magic.Weaving;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.jetbrains.annotations.Nullable;

/** Der Webstuhl als Gerät im ME-Netz: lagert Licht, bietet seine Verwandlungen an und bestellt für die Eule. */
public final class AeNet implements Net, IInWorldGridNodeHost, ICraftingProvider, ICraftingSimulationRequester {
    private static final IGridNodeListener<LoomBlockEntity> LISTENER = (loom, node) -> loom.setChanged();
    private static final int LOOK_AGAIN = 20;
    /** So viele Zutaten kann ein Rezept zur Auswahl haben, bevor der Rest wegfällt. */
    private static final int CHOICES = 64;
    private static final int TRY_AGAIN = 200;
    private static final int ASKS = 4;

    private record Offer(StarColor color, ItemStack input, Weaving.Result result) {}

    /** Eine Bestellung der Eule, bis AE2 fertig gerechnet hat. */
    private static final class Ask {
        @Nullable
        private Future<ICraftingPlan> plan;
        private Order state = Order.ORDERED;
        private long until;
    }

    private final LoomBlockEntity loom;
    private final Map<AEItemKey, Offer> offers = new LinkedHashMap<>();
    private final Map<AEItemKey, Ask> asks = new HashMap<>();
    private List<IPatternDetails> patterns = List.of();
    private Map<StarColor, Integer> known = Map.of();
    @Nullable
    private IManagedGridNode node;

    private AeNet(LoomBlockEntity loom) {
        this.loom = loom;
    }

    /** Einmal beim Start der Mod, nur wenn AE2 da ist. */
    public static void register(IEventBus modBus) {
        Access.loom = AeNet::new;
        Access.block = AeNet::items;
        modBus.addListener((RegisterCapabilitiesEvent event) -> event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST,
                ModContent.LOOM_ENTITY.get(), (loom, context) -> loom.net() instanceof AeNet net ? net : null));
    }

    private static AEFluidKey lightKey() {
        return AEFluidKey.of(ModContent.STARLIGHT.get());
    }

    @Nullable
    private static Items items(ServerLevel level, BlockPos pos) {
        if (GridHelper.getNodeHost(level, pos) == null) {
            return null;
        }
        for (Direction side : Direction.values()) {
            IGridNode node = GridHelper.getExposedNode(level, pos, side);
            if (node != null && node.isPowered()) {
                return new AeItems(node.getGrid());
            }
        }
        // Terminals und Busse sitzen am Kabel, das nicht nach jeder Seite offen ist.
        return level.getBlockEntity(pos) instanceof appeng.api.parts.IPartHost host && host.getPart((Direction) null) != null
                && host.getPart((Direction) null).getGridNode() != null ? new AeItems(host.getPart((Direction) null).getGridNode().getGrid()) : null;
    }

    // ---- Netzknoten

    @Override
    public void tick(ServerLevel level) {
        if (node == null) {
            node = GridHelper.createManagedNode(loom, LISTENER).setInWorldNode(true).setVisualRepresentation(ModContent.LOOM.get())
                    .setTagName("net").setIdlePowerUsage(1).addService(ICraftingProvider.class, this);
            node.create(level, loom.getBlockPos());
        }
        if ((level.getGameTime() + loom.getBlockPos().asLong()) % LOOK_AGAIN == 0) {
            learn(level);
        }
        asks.forEach((key, ask) -> follow(level, key, ask));
        asks.values().removeIf(ask -> ask.plan == null && level.getGameTime() > ask.until);
    }

    @Override
    public void close() {
        if (node != null) {
            node.destroy();
            node = null;
        }
        asks.values().forEach(ask -> {
            if (ask.plan != null) {
                ask.plan.cancel(true);
            }
        });
        asks.clear();
    }

    @Nullable
    @Override
    public IGridNode getGridNode(@Nullable Direction side) {
        return getGridNode();
    }

    @Nullable
    @Override
    public IGridNode getGridNode() {
        return node == null ? null : node.getNode();
    }

    @Override
    public IActionSource getActionSource() {
        return IActionSource.empty();
    }

    @Nullable
    private IGrid grid() {
        return linked() ? node.getGrid() : null;
    }

    @Override
    public boolean linked() {
        return node != null && node.getNode() != null && node.isPowered() && node.getGrid().size() > 1;
    }

    @Nullable
    @Override
    public Items items() {
        IGrid grid = grid();
        return grid == null ? null : new AeItems(grid);
    }

    // ---- Sternenlicht

    @Override
    public long putLight(long amount) {
        IGrid grid = grid();
        return grid == null || amount <= 0 ? 0 : grid.getStorageService().getInventory().insert(lightKey(), amount, Actionable.MODULATE, IActionSource.empty());
    }

    @Override
    public long takeLight(long amount) {
        IGrid grid = grid();
        return grid == null || amount <= 0 ? 0 : grid.getStorageService().getInventory().extract(lightKey(), amount, Actionable.MODULATE, IActionSource.empty());
    }

    @Override
    public long light() {
        IGrid grid = grid();
        return grid == null ? 0 : grid.getStorageService().getCachedInventory().get(lightKey());
    }

    // ---- Verwandlungen für das Netz

    /** Neue Ringe und höhere Stufen bringen neue Muster. */
    private void learn(ServerLevel level) {
        Map<StarColor, Integer> rings = new EnumMap<>(StarColor.class);
        for (Constellation c : loom.sky().constellations()) {
            if (c.shape() == Shape.RING && c.enabled()) {
                rings.merge(c.color(), loom.level(c), Math::max);
            }
        }
        if (rings.equals(known) || !linked()) {
            return;
        }
        known = rings;
        offers.clear();
        List<IPatternDetails> found = new ArrayList<>();
        rings.forEach((color, most) -> {
            Map<net.minecraft.world.item.Item, Weaving.Result> ways = new LinkedHashMap<>();
            for (var holder : level.getRecipeManager().getAllRecipesFor(ModContent.WEAVING.get())) {
                var recipe = holder.value();
                if (recipe.color() == color && recipe.level() <= most) {
                    ways(ways, recipe.ingredient(), new Weaving.Result(recipe.count(), recipe.result(), recipe.effort()));
                }
            }
            if (color == StarColor.RED) {
                for (RecipeHolder<?> holder : level.getRecipeManager().getAllRecipesFor(RecipeType.SMELTING)) {
                    ways(ways, holder.value().getIngredients().getFirst(), new Weaving.Result(1, holder.value().getResultItem(level.registryAccess()), 1));
                }
            }
            ways.forEach((item, result) -> {
                ItemStack input = item.getDefaultInstance();
                ItemStack made = result.stack();
                if (made.isEmpty() || made.is(item)) {
                    return;
                }
                IPatternDetails pattern = PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(
                        List.of(new GenericStack(AEItemKey.of(input), result.count())), List.of(new GenericStack(AEItemKey.of(made), made.getCount()))), level);
                if (pattern != null && offers.putIfAbsent(pattern.getDefinition(), new Offer(color, input, result)) == null) {
                    found.add(pattern);
                }
            });
        });
        patterns = List.copyOf(found);
        ICraftingProvider.requestUpdate(node);
    }

    private static void ways(Map<net.minecraft.world.item.Item, Weaving.Result> ways, Ingredient ingredient, Weaving.Result result) {
        ItemStack[] choices = ingredient.getItems();
        for (int i = 0; i < Math.min(CHOICES, choices.length); i++) {
            ways.putIfAbsent(choices[i].getItem(), result);
        }
    }

    @Override
    public List<IPatternDetails> getAvailablePatterns() {
        return patterns;
    }

    @Override
    public boolean pushPattern(IPatternDetails pattern, KeyCounter[] inputs) {
        Offer offer = offers.get(pattern.getDefinition());
        if (offer == null || isBusy()) {
            return false;
        }
        loom.orders().add(offer.color, offer.input, offer.result);
        loom.setChanged();
        return true;
    }

    @Override
    public boolean isBusy() {
        return loom.orders().busy();
    }

    // ---- Bestellungen der Eule

    @Override
    public Order order(ServerLevel level, ItemStack stack, int count) {
        IGrid grid = grid();
        AEItemKey key = AEItemKey.of(stack);
        if (grid == null) {
            return Order.NO_PATTERN;
        }
        ICraftingService crafting = grid.getCraftingService();
        if (crafting.isRequesting(key)) {
            return Order.ORDERED;
        }
        Ask ask = asks.get(key);
        if (ask != null) {
            return ask.state;
        }
        if (!crafting.isCraftable(key)) {
            return Order.NO_PATTERN;
        }
        if (asks.values().stream().filter(a -> a.plan != null).count() < ASKS) {
            ask = new Ask();
            ask.plan = crafting.beginCraftingCalculation(level, this, key, count, CalculationStrategy.CRAFT_LESS);
            asks.put(key, ask);
        }
        return Order.ORDERED;
    }

    private void follow(ServerLevel level, AEItemKey key, Ask ask) {
        if (ask.plan == null || !ask.plan.isDone()) {
            return;
        }
        Future<ICraftingPlan> done = ask.plan;
        ask.plan = null;
        ask.until = level.getGameTime() + TRY_AGAIN;
        IGrid grid = grid();
        try {
            ICraftingPlan plan = done.get();
            if (grid == null || plan.simulation() || !plan.missingItems().isEmpty()) {
                ask.state = Order.NO_INGREDIENTS;
                return;
            }
            var result = grid.getCraftingService().submitJob(plan, null, null, false, IActionSource.empty());
            ask.state = result.successful() ? Order.ORDERED
                    : result.errorCode() == CraftingSubmitErrorCode.MISSING_INGREDIENT ? Order.NO_INGREDIENTS : Order.NO_CPU;
            if (result.successful()) {
                // Ab jetzt meldet das Netz selbst, dass es daran arbeitet.
                ask.until = level.getGameTime() + LOOK_AGAIN;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | java.util.concurrent.CancellationException e) {
            ask.state = Order.NO_INGREDIENTS;
        }
    }
}
