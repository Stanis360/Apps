package io.github.stanis360.stadtimglas.compat;

import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.GridHelper;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IGridNodeListener;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.networking.security.IActionSource;
import appeng.api.implementations.parts.ICablePart;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.IStorageProvider;
import appeng.api.storage.MEStorage;
import appeng.api.util.AECableType;
import appeng.blockentity.networking.ControllerBlockEntity;
import appeng.parts.storagebus.StorageBusPart;
import io.github.stanis360.stadtimglas.ModContent;
import io.github.stanis360.stadtimglas.block.Cities;
import io.github.stanis360.stadtimglas.block.CityBlockEntity;
import io.github.stanis360.stadtimglas.block.CityNetwork;
import io.github.stanis360.stadtimglas.block.DomeShape;
import io.github.stanis360.stadtimglas.craft.Order;
import io.github.stanis360.stadtimglas.craft.RecipeIndex;
import io.github.stanis360.stadtimglas.craft.Stock;
import io.github.stanis360.stadtimglas.logic.BuildingType;
import it.unimi.dsi.fastutil.objects.Object2LongMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Die Stadt als Teil eines ME-Netzes. Sie hat genau einen Knoten, und der sitzt in dem Kuppelteil, an dem das Kabel
 * liegt. So verbindet AE2 ihn wie jeden anderen Block, und zwei getrennte Netze können sich nie über die Kuppel treffen.
 */
final class MeNetwork implements CityNetwork, IInWorldGridNodeHost {
    private static final int LOOK_AGAIN = 100;
    /** So hoch, dass das Netz zuerst aus den anderen Lagern nimmt. */
    private static final int PRIORITY = 1_000_000;
    /** So viele Möglichkeiten je Zutat und so viele Rezepte je Ware bekommt das Netz gezeigt. */
    private static final int CHOICES = 64;
    private static final int RECIPES = 8;
    private static final IGridNodeListener<CityBlockEntity> LISTENER = (city, node) -> {};

    /** Ein Kuppelteil und die Seite, an der draußen ein Kabel liegt. */
    private record Contact(BlockPos part, Direction side) {
        BlockPos outside() {
            return part.relative(side);
        }
    }

    private final CityBlockEntity city;
    private final Storage storage = new Storage();
    private final Goods goods = new Goods();
    private final List<Contact> edge = new ArrayList<>();
    private int edgeTier;
    @Nullable
    private Contact contact;
    @Nullable
    private IManagedGridNode node;
    private int soon = 1;
    /** Ob ein Storage Bus an der Kuppel die bestellte Ware schon ins Netz bringt. Sie zählt dann nicht noch einmal. */
    private boolean bus;

    MeNetwork(CityBlockEntity city) {
        this.city = city;
    }

    private Level level() {
        return Objects.requireNonNull(city.getLevel());
    }

    // ---------------------------------------------------------------- Kabel

    @Override
    public void tick() {
        long time = level().getGameTime() + city.getBlockPos().hashCode();
        if (soon > 0 && --soon == 0 || time % LOOK_AGAIN == 0) {
            look();
        }
        if (node != null && time % 20 == 0) {
            goods.refresh();
        }
    }

    @Override
    public void touch() {
        // Ein frisch gesetztes Kabel hat erst im nächsten Tick einen Knoten.
        soon = 3;
    }

    @Override
    public void close() {
        if (node != null) {
            node.destroy();
            node = null;
        }
        contact = null;
        goods.known = 0;
    }

    private void look() {
        if (edgeTier != city.tier()) {
            findEdge();
        }
        IGridNode there = contact == null || !edge.contains(contact) ? null : cable(contact);
        boolean connected = there != null && node != null && node.getNode() != null && node.getGrid() == there.getGrid();
        if (!connected || !node.isPowered()) {
            Contact best = connected ? contact : null;
            int most = connected ? worth(there.getGrid()) : -1;
            for (Contact candidate : edge) {
                IGridNode cable = cable(candidate);
                int worth = cable == null ? -1 : worth(cable.getGrid());
                if (worth > most) {
                    best = candidate;
                    most = worth;
                }
            }
            if (!connected || !Objects.equals(best, contact)) {
                close();
                if (best != null) {
                    plug(best);
                }
            }
        }
        bus = node != null && hasBus();
    }

    private void findEdge() {
        edge.clear();
        edgeTier = city.tier();
        BlockPos core = city.getBlockPos();
        Set<BlockPos> parts = new HashSet<>(List.of(core));
        DomeShape.parts(edgeTier).forEach(part -> parts.add(core.offset(part.offset())));
        for (BlockPos part : parts) {
            for (Direction side : Direction.values()) {
                if (!parts.contains(part.relative(side))) {
                    edge.add(new Contact(part, side));
                }
            }
        }
    }

    /** Lieber ein Netz mit Strom als eins ohne, und lieber das große. */
    private static int worth(IGrid grid) {
        return (grid.getEnergyService().isNetworkPowered() ? 4_000_000 : 0) + (grid.getMachines(ControllerBlockEntity.class).isEmpty() ? 0 : 2_000_000)
                + Math.min(grid.size(), 1_000_000);
    }

    @Nullable
    private IGridNode cable(Contact at) {
        BlockPos pos = at.outside();
        Level level = level();
        if (!level.isLoaded(pos) || !level.getBlockState(pos).hasBlockEntity()) {
            return null;
        }
        IGridNode found = GridHelper.getExposedNode(level, pos, at.side.getOpposite());
        return found != null && found.getOwner() instanceof ICablePart ? found : null;
    }

    private void plug(Contact at) {
        contact = at;
        node = GridHelper.createManagedNode(city, LISTENER).setInWorldNode(true).setExposedOnSides(Set.of(at.side))
                .setVisualRepresentation(ModContent.CITY.get()).setIdlePowerUsage(4)
                .addService(ICraftingProvider.class, goods).addService(IStorageProvider.class, mounts -> mounts.mount(storage, PRIORITY));
        node.create(level(), at.part);
        goods.refresh();
    }

    boolean isAt(BlockPos pos) {
        return contact != null && contact.part.equals(pos);
    }

    @Nullable
    @Override
    public IGridNode getGridNode(Direction side) {
        return node != null && contact != null && contact.side == side ? node.getNode() : null;
    }

    @Override
    public AECableType getCableConnectionType(Direction side) {
        return AECableType.SMART;
    }

    private boolean hasBus() {
        IGrid grid = node.getGrid();
        if (grid == null) {
            return false;
        }
        for (Class<?> type : grid.getMachineClasses()) {
            if (StorageBusPart.class.isAssignableFrom(type)) {
                for (Object machine : grid.getMachines(type)) {
                    StorageBusPart part = (StorageBusPart) machine;
                    if (part.getSide() != null && part.getBlockEntity().getLevel() == level()
                            && Cities.at(level(), part.getBlockEntity().getBlockPos().relative(part.getSide())) == city) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- Lager

    @Nullable
    private IGrid grid() {
        return node == null || node.getNode() == null ? null : node.getGrid();
    }

    @Override
    public Status status() {
        IGrid grid = grid();
        if (grid == null || grid.size() < 2) {
            return Status.NONE;
        }
        return !node.isPowered() ? Status.NO_POWER : grid.getCraftingService().getCpus().isEmpty() ? Status.NO_CPU : Status.READY;
    }

    /** Alle Städte in diesem Netz, auch diese. */
    private List<MeNetwork> cities(IGrid grid) {
        List<MeNetwork> found = new ArrayList<>();
        for (CityBlockEntity other : grid.getMachines(CityBlockEntity.class)) {
            if (other.network() instanceof MeNetwork network) {
                found.add(network);
            }
        }
        return found;
    }

    @Override
    public Map<Item, Long> goods() {
        IGrid grid = grid();
        Map<Item, Long> found = new HashMap<>();
        if (grid == null) {
            return found;
        }
        KeyCounter own = new KeyCounter();
        cities(grid).forEach(network -> network.shown(own));
        for (Object2LongMap.Entry<AEKey> entry : grid.getStorageService().getCachedInventory()) {
            if (entry.getKey() instanceof AEItemKey key && key.getReadOnlyStack().isComponentsPatchEmpty()) {
                long count = entry.getLongValue() - own.get(key);
                if (count > 0) {
                    found.put(key.getItem(), count);
                }
            }
        }
        return found;
    }

    @Override
    public long count(ItemStack kind) {
        IGrid grid = grid();
        if (grid == null) {
            return 0;
        }
        KeyCounter own = new KeyCounter();
        shown(own);
        AEItemKey key = AEItemKey.of(kind);
        return Math.max(0, grid.getStorageService().getCachedInventory().get(key) - own.get(key));
    }

    @Override
    public int fetch(ItemStack kind, int amount) {
        if (!linked() || amount <= 0) {
            return 0;
        }
        CityBlockEntity.fetching = true;
        try {
            return (int) grid().getStorageService().getInventory().extract(AEItemKey.of(kind), amount, Actionable.MODULATE, IActionSource.empty());
        } finally {
            CityBlockEntity.fetching = false;
        }
    }

    @Override
    public int put(ItemStack stack) {
        return linked() ? (int) grid().getStorageService().getInventory().insert(AEItemKey.of(stack), stack.getCount(), Actionable.MODULATE, IActionSource.empty()) : 0;
    }

    /** Was das Netz von dieser Stadt sieht, sei es über das Kabel oder über einen Storage Bus. */
    private void shown(KeyCounter out) {
        Stock stock = city.stock();
        for (int i = 0; i < Stock.SLOTS; i++) {
            if (stock.count(i) > 0) {
                int n = bus && city.isOrdered(stock.kind(i)) ? stock.count(i) : city.free(i);
                out.add(AEItemKey.of(stock.kind(i)), n);
            }
        }
    }

    /** Das Lager der Stadt. Herausnehmen geht, hineinlegen nicht, sonst füllte das Netz die wenigen Fächer mit Kram. */
    private final class Storage implements MEStorage {
        private int offered(int slot) {
            return bus && city.isOrdered(city.stock().kind(slot)) ? 0 : city.free(slot);
        }

        @Override
        public long extract(AEKey what, long amount, Actionable mode, IActionSource source) {
            if (CityBlockEntity.fetching || !(what instanceof AEItemKey key)) {
                return 0;
            }
            Stock stock = city.stock();
            for (int i = 0; i < Stock.SLOTS; i++) {
                if (stock.count(i) > 0 && key.matches(stock.kind(i))) {
                    return stock.extract(i, (int) Math.min(amount, offered(i)), mode == Actionable.SIMULATE).getCount();
                }
            }
            return 0;
        }

        @Override
        public void getAvailableStacks(KeyCounter out) {
            Stock stock = city.stock();
            for (int i = 0; i < Stock.SLOTS; i++) {
                int n = stock.count(i) > 0 ? offered(i) : 0;
                if (n > 0) {
                    out.add(AEItemKey.of(stock.kind(i)), n);
                }
            }
        }

        @Override
        public Component getDescription() {
            return ModContent.CITY.get().getDescription();
        }
    }

    // ---------------------------------------------------------------- Bestellen

    /**
     * Was man im ME-Terminal bestellen kann: alles, was nur die Stadt herstellt, und alles, was auf ihrer Auftragsliste
     * steht. Sämtliche Rezepte des Packs anzubieten, würde das Terminal unbrauchbar machen.
     */
    private final class Goods implements ICraftingProvider {
        private int known;
        private List<IPatternDetails> patterns = List.of();

        void refresh() {
            boolean workshop = city.stats().count(BuildingType.WORKSHOP) > 0;
            boolean smelter = city.stats().count(BuildingType.SMELTER) > 0;
            RecipeIndex index = RecipeIndex.get(level());
            int now = Objects.hash(city.tier(), workshop, smelter, System.identityHashCode(index),
                    city.orders().stream().map(order -> Objects.hash(ItemStack.hashItemAndComponents(order.target), order.recipe)).toList()) | 1;
            if (now == known) {
                return;
            }
            known = now;
            Map<AEItemKey, IPatternDetails> found = new LinkedHashMap<>();
            for (RecipeIndex.Source source : index.cityOnly()) {
                if (workshop && source.tier() <= city.tier()) {
                    teach(source, found);
                }
            }
            for (Order order : city.orders()) {
                index.of(order.target.getItem()).stream()
                        .filter(source -> source.tier() <= city.tier() && (source.smelting() ? smelter : workshop) && !source.cityOnly())
                        .filter(source -> order.recipe == null || source.holder().id().equals(order.recipe))
                        .filter(source -> ItemStack.isSameItemSameComponents(source.result(), order.target))
                        .limit(RECIPES).forEach(source -> teach(source, found));
            }
            patterns = List.copyOf(found.values());
            ICraftingProvider.requestUpdate(node);
        }

        private void teach(RecipeIndex.Source source, Map<AEItemKey, IPatternDetails> found) {
            try {
                if (source.crafting()) {
                    add(table(source), found);
                } else {
                    process(source, found);
                }
            } catch (RuntimeException e) {
                // Ein Rezept, mit dem AE2 nichts anfangen kann, fehlt dann eben im Terminal.
            }
        }

        private void add(@Nullable ItemStack encoded, Map<AEItemKey, IPatternDetails> found) {
            IPatternDetails pattern = encoded == null ? null : PatternDetailsHelper.decodePattern(encoded, level());
            if (pattern != null) {
                found.putIfAbsent(pattern.getDefinition(), pattern);
            }
        }

        @Nullable
        @SuppressWarnings("unchecked")
        private ItemStack table(RecipeIndex.Source source) {
            NonNullList<ItemStack> grid = NonNullList.withSize(9, ItemStack.EMPTY);
            for (int i = 0; i < source.grid().size(); i++) {
                Ingredient ingredient = source.grid().get(i);
                if (!ingredient.isEmpty()) {
                    if (ingredient.getItems().length == 0) {
                        return null;
                    }
                    grid.set(i / source.width() * 3 + i % source.width(), ingredient.getItems()[0].copyWithCount(1));
                }
            }
            CraftingRecipe recipe = (CraftingRecipe) source.holder().value();
            CraftingInput input = CraftingInput.of(3, 3, grid);
            if (!recipe.matches(input, level())) {
                return null;
            }
            ItemStack result = recipe.assemble(input, level().registryAccess());
            return result.isEmpty() ? null
                    : PatternDetailsHelper.encodeCraftingPattern((RecipeHolder<CraftingRecipe>) source.holder(), grid.toArray(ItemStack[]::new), result, true, false);
        }

        /** Ein Verarbeitungsmuster nennt genau einen Gegenstand je Zutat. Darum gibt es für jede Möglichkeit ein eigenes. */
        private void process(RecipeIndex.Source source, Map<AEItemKey, IPatternDetails> found) {
            Map<Ingredient, Integer> needs = new LinkedHashMap<>();
            source.grid().stream().filter(ingredient -> !ingredient.isEmpty()).forEach(ingredient -> needs.merge(ingredient, 1, Integer::sum));
            List<ItemStack[]> options = new ArrayList<>();
            List<GenericStack> plain = new ArrayList<>();
            for (Map.Entry<Ingredient, Integer> need : needs.entrySet()) {
                ItemStack[] items = need.getKey().getItems();
                if (items.length == 0) {
                    return;
                }
                options.add(items);
                plain.add(new GenericStack(AEItemKey.of(items[0]), need.getValue()));
            }
            List<GenericStack> out = List.of(new GenericStack(AEItemKey.of(source.result()), source.result().getCount()));
            for (int i = 0; i < plain.size(); i++) {
                for (int c = i == 0 ? 0 : 1; c < Math.min(CHOICES, options.get(i).length); c++) {
                    List<GenericStack> in = new ArrayList<>(plain);
                    in.set(i, new GenericStack(AEItemKey.of(options.get(i)[c]), plain.get(i).amount()));
                    add(PatternDetailsHelper.encodeProcessingPattern(in, out), found);
                }
            }
        }

        @Override
        public List<IPatternDetails> getAvailablePatterns() {
            return patterns;
        }

        @Override
        public boolean pushPattern(IPatternDetails pattern, KeyCounter[] inputs) {
            // Der Kern als Absender heißt, dass das Fertige über das Kabel zurückgeht.
            return new Ae2Compat.CityMachine(city, city.getBlockPos(), Direction.UP).pushPattern(pattern, inputs, Direction.UP);
        }

        @Override
        public boolean isBusy() {
            return !city.canTakeJob();
        }
    }
}
