package io.github.stanis360.luftschloss.plan;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.world.item.DyeColor;

/** Versteht einen Wunsch über Stichwörter, zum Beispiel "große schwarze Halle mit Rot, 3 Stockwerke". Deutsch und Englisch. */
public final class Wish {
    private static final String END = "(e|er|es|en|em|s|n)?\\b";
    private static final String BY = "\\s*(?:x|×|\\*|mal|by)\\s*";
    private static final Pattern SIZE = Pattern.compile("(\\d{1,3})" + BY + "(\\d{1,3})(?:" + BY + "(\\d{1,3}))?");
    private static final String UNIT = "\\s*(?:blöcken?|blocks?|meter|m)?\\s*";
    private static final Pattern WIDTH = measure("breit|wide", "breite|width");
    private static final Pattern DEPTH = measure("lang|tief|long|deep", "länge|tiefe|length|depth");
    private static final Pattern HEIGHT = measure("hoch|high|tall", "höhe|height");
    private static final Pattern RANDOM = Pattern.compile("überrasch|zufall|zufällig|random|surprise|irgendwas|irgendetwas|egal");
    private static final Pattern WARNING = Pattern.compile("warnstreifen|hazard");
    private static final Pattern FLOORS = Pattern.compile("(\\d{1,2}|ein|eine|einem|zwei|drei|vier|fünf|sechs|sieben|acht|one|two|three|four|five|six)[\\s-]*(?:stöck|stock|etage|geschoss|floor|stor)");
    private static final Map<String, Integer> NUMBERS = Map.ofEntries(Map.entry("ein", 1), Map.entry("eine", 1), Map.entry("einem", 1), Map.entry("one", 1),
            Map.entry("zwei", 2), Map.entry("two", 2), Map.entry("drei", 3), Map.entry("three", 3), Map.entry("vier", 4), Map.entry("four", 4),
            Map.entry("fünf", 5), Map.entry("five", 5), Map.entry("sechs", 6), Map.entry("six", 6), Map.entry("sieben", 7), Map.entry("acht", 8));
    private static final Map<Pattern, BuildKind> KINDS = new LinkedHashMap<>();
    /** Eindeutige Namen der Reinraum-Fabriken. */
    private static final Map<Pattern, BuildKind> CLEAN = new LinkedHashMap<>();
    /** Allgemeine Wörter, die zusammen mit "Reinraum" eine Reinraum-Fabrik meinen. */
    private static final Map<Pattern, BuildKind> CLEAN_ONLY = new LinkedHashMap<>();
    private static final Pattern CLEANROOM = Pattern.compile("reinr[aä]um|leerenwerk|clean ?room");
    private static final Map<Pattern, Style> STYLES = new LinkedHashMap<>();
    private static final Map<Pattern, DyeColor> THEMES = new LinkedHashMap<>();
    private static final Map<Pattern, DyeColor> COLORS = new LinkedHashMap<>();
    private static final Map<Pattern, RoofKind> ROOFS = new LinkedHashMap<>();
    private static final Map<Pattern, Option> OPTIONS = new LinkedHashMap<>();

    static {
        // Reihenfolge zählt: "Hochhaus" und "Gewächshaus" vor "Haus", "Kontrollturm" vor "Turm", "Lagerhalle" vor "Halle"
        put(KINDS, "gewächshaus|glashaus|greenhouse|farm", BuildKind.GREENHOUSE);
        put(KINDS, "kuppelbasis|riesenkuppel|mega dome|dome base", BuildKind.MEGA_DOME);
        put(KINDS, "terrassenbasis|pyramid|terrace base", BuildKind.MEGA_TERRACE);
        put(KINDS, "basis|\\bbase\\b|hauptquartier|headquarter|hauptgebäude|festung|fortress", BuildKind.MEGA_BLOCK);
        put(KINDS, "leuchtturm|lighthouse", BuildKind.LIGHTHOUSE);
        put(KINDS, "kühlturm|cooling", BuildKind.COOLING_TOWER);
        put(KINDS, "kontrollturm|funkturm|leitstelle|control tower", BuildKind.CONTROL_TOWER);
        put(KINDS, "reaktor|reactor|atom|kuppel|dome", BuildKind.REACTOR);
        put(KINDS, "raffinerie|refinery|bohrstation|gerüst", BuildKind.REFINERY);
        put(KINDS, "silo|\\btank|behälter", BuildKind.SILO);
        put(KINDS, "hangar|flugzeug", BuildKind.HANGAR);
        put(KINDS, "labor|\\blab\\b|laborator|chemie", BuildKind.LAB);
        put(KINDS, "rechenzentrum|server|\\bme\\b|\\bae2?\\b|data ?center|autocraft", BuildKind.DATACENTER);
        put(KINDS, "windmühle|mühle|windmill", BuildKind.WINDMILL);
        put(KINDS, "lager|warehouse|storage|logisti", BuildKind.WAREHOUSE);
        put(KINDS, "fabrik|werkstatt|werk\\b|factory|schmelz|smelt|industrie", BuildKind.FACTORY);
        put(KINDS, "halle|garage|hall\\b|maschinen", BuildKind.HALL);
        put(KINDS, "hochhaus|wolkenkratzer|skyscraper|turm\\b|türme|magierturm|tower\\b", BuildKind.TOWER_HOUSE);
        put(KINDS, "burg|schloss|castle", BuildKind.CASTLE);
        put(KINDS, "dorf|siedlung|stadt|village|town", BuildKind.VILLAGE);
        put(KINDS, "villa|herrenhaus|mansion|anwesen", BuildKind.VILLA);
        put(KINDS, "tempel|temple", BuildKind.TEMPLE);
        put(KINDS, "pagode|pagoda", BuildKind.PAGODA);
        put(KINDS, "pavillon|laube|pavilion|gazebo", BuildKind.PAVILION);
        put(KINDS, "brunnen|fountain", BuildKind.FOUNTAIN);
        put(KINDS, "brücke|bridge", BuildKind.BRIDGE);
        put(KINDS, "baum\\b|tree\\b", BuildKind.TREE);
        put(KINDS, "haus|hütte|house|hut\\b|cottage", BuildKind.HOUSE);
        put(KINDS, "insel|island", BuildKind.ISLAND_ONLY);

        put(CLEAN, "weltmaschine|world machine", BuildKind.CLEAN_WORLD);
        put(CLEAN, "komplettwerk|komplettes werk|full complex|complete works", BuildKind.CLEAN_COMPLEX);
        put(CLEAN, "starterhalle|starthalle|starter hall", BuildKind.CLEAN_STARTER);
        put(CLEAN, "erzverarbeitung|erzstraße|erzstrasse|ore processing|ore line", BuildKind.CLEAN_ORE);
        put(CLEAN, "schmelzhalle|smelting hall", BuildKind.CLEAN_SMELTER);
        put(CLEAN, "chemiehalle|chemistry hall", BuildKind.CLEAN_CHEMISTRY);
        put(CLEAN, "elektronik|electronics", BuildKind.CLEAN_ELECTRONICS);
        put(CLEAN, "hochtechnik|high[- ]?tech", BuildKind.CLEAN_LAB);
        put(CLEAN, "kraftwerkshalle|schwungrad|flywheel", BuildKind.CLEAN_POWER);
        put(CLEAN, "rechenzentrum|data ?cent(er|re)", BuildKind.CLEAN_DATACENTER);
        put(CLEAN, "bohrplattform|leerenbohrer|drilling platform|void drill", BuildKind.CLEAN_DRILL);
        put(CLEAN, "wohnmodul|living module", BuildKind.CLEAN_HOME);

        put(CLEAN_ONLY, "chemie|chemi|\\btank", BuildKind.CLEAN_CHEMISTRY);
        put(CLEAN_ONLY, "\\berz|\\bore\\b", BuildKind.CLEAN_ORE);
        put(CLEAN_ONLY, "schmelz|smelt|ofen", BuildKind.CLEAN_SMELTER);
        put(CLEAN_ONLY, "labor|\\blab", BuildKind.CLEAN_LAB);
        put(CLEAN_ONLY, "gewächshaus|greenhouse|farm|leben", BuildKind.CLEAN_BIO);
        put(CLEAN_ONLY, "kraftwerk|strom|energie|power|reaktor", BuildKind.CLEAN_POWER);
        put(CLEAN_ONLY, "autocraft|crafting", BuildKind.CLEAN_CRAFTING);
        put(CLEAN_ONLY, "server|\\bme\\b|\\bae2?\\b|controller", BuildKind.CLEAN_DATACENTER);
        put(CLEAN_ONLY, "lager|storage|warehouse", BuildKind.CLEAN_STORAGE);
        put(CLEAN_ONLY, "bohr|drill", BuildKind.CLEAN_DRILL);
        put(CLEAN_ONLY, "wohn|haus|house|home", BuildKind.CLEAN_HOME);
        put(CLEAN_ONLY, "halle|hall\\b", BuildKind.CLEAN_STARTER);
        put(CLEAN_ONLY, "fabrik|factory|werk\\b", BuildKind.CLEAN_ORE);

        put(STYLES, "bunt|farbenfroh|regenbogen|colorful|rainbow", Style.COLORFUL);
        put(STYLES, "schwarz[\\s-]*(und)?[\\s-]*weiß|modern|futurist", Style.MODERN);
        put(STYLES, "fachwerk|timber", Style.TIMBER);
        put(STYLES, "nordisch|wikinger|nordic|viking", Style.NORDIC);
        put(STYLES, "mittelalter|medieval|ritter", Style.MEDIEVAL);
        put(STYLES, "japan|asia", Style.ASIAN);
        put(STYLES, "kirsch|cherry", Style.CHERRY);
        put(STYLES, "wüste|sandstein|desert", Style.DESERT);
        put(STYLES, "backstein|ziegel|brick|industri", Style.BRICK);
        put(STYLES, "marmor|quarz|marble|antik", Style.MARBLE);
        put(STYLES, "kupfer|steampunk|copper", Style.COPPER);
        put(STYLES, "düster|gruselig|dark\\b|vampir", Style.DARK);
        put(STYLES, "magi|zauber", Style.MAGIC);
        put(STYLES, "beton|concrete", Style.CONCRETE);
        put(STYLES, "schwarz|black", Style.MONO);
        put(STYLES, "grau|gray|grey", Style.CONCRETE);
        put(STYLES, "weiß|white", Style.MODERN);

        put(COLORS, "(dunkelgrün|grün|green)" + END, DyeColor.GREEN);
        put(COLORS, "(hellgrün|limette|lime)" + END, DyeColor.LIME);
        put(COLORS, "(hellblau|light blue)" + END, DyeColor.LIGHT_BLUE);
        put(COLORS, "(türkis|cyan)" + END, DyeColor.CYAN);
        put(COLORS, "(dunkelblau|blau|blue)" + END, DyeColor.BLUE);
        put(COLORS, "\\b(rot|red)" + END, DyeColor.RED);
        put(COLORS, "(orange)" + END, DyeColor.ORANGE);
        put(COLORS, "(gelb|yellow|gold)" + END, DyeColor.YELLOW);
        put(COLORS, "(lila|violett|purple)" + END, DyeColor.PURPLE);
        put(COLORS, "(magenta)" + END, DyeColor.MAGENTA);
        put(COLORS, "(rosa|pink)" + END, DyeColor.PINK);
        put(COLORS, "(braun|brown)" + END, DyeColor.BROWN);

        // Maschinenthemen, wenn keine Farbe genannt ist
        put(THEMES, "strom|energie|power|kraftwerk|reaktor", DyeColor.YELLOW);
        put(THEMES, "lager|\\bme\\b|\\bae2?\\b|storage|speicher", DyeColor.CYAN);
        put(THEMES, "\\berz|\\bore|schmelz|metall", DyeColor.ORANGE);
        put(THEMES, "mekanism|maschinen", DyeColor.LIME);
        put(THEMES, "mob|monster", DyeColor.RED);
        put(THEMES, "magi|zauber", DyeColor.PURPLE);

        put(ROOFS, "flachdach|flat roof", RoofKind.FLAT);
        put(ROOFS, "zinnen|battlement", RoofKind.BATTLEMENT);
        put(ROOFS, "shed|säge|zickzack|sawtooth", RoofKind.SHED);
        put(ROOFS, "tonnen|runddach|rundes dach|gewölbe|barrel", RoofKind.BARREL);
        put(ROOFS, "glasdach|dach aus glas|glass roof", RoofKind.GLASS);
        put(ROOFS, "satteldach|giebel|gable", RoofKind.GABLE);
        put(ROOFS, "walmdach|hip roof", RoofKind.HIP);
        put(ROOFS, "spitzdach|spitzes dach|steiles dach|steep", RoofKind.STEEP);

        put(OPTIONS, "garten|garden|teich|pond", Option.GARDEN);
        put(OPTIONS, "balkon|balcony|terrasse", Option.BALCONY);
        put(OPTIONS, "kamin|schornstein|chimney", Option.CHIMNEY);
        put(OPTIONS, "möbel|eingerichtet|möbliert|furni", Option.FURNITURE);
        put(OPTIONS, "keller|untergeschoss|cellar|basement", Option.CELLAR);
        put(OPTIONS, "schweb|(auf|mit|on|with).{0,12}(insel|island)", Option.ISLAND);
        put(OPTIONS, "(mit|with).{0,14}(turm|tower)", Option.TOWER);
    }

    private static final Map<Pattern, Lamp> LAMPS = new LinkedHashMap<>();
    /** Muster für die Wände, dazu Warnstreifen für den Rahmen. */
    private static final Map<Pattern, Carving> WALLS = new LinkedHashMap<>();

    static {
        put(LAMPS, "(farbig|bunt)\\w* (licht|lampe|leuchte)|colou?red (light|lamp)", Lamp.SIMPLY_COLOR);
        put(LAMPS, "simply ?light|lichtbl[oö]ck|light ?block", Lamp.SIMPLY);
        put(LAMPS, "luminax", Lamp.LUMINAX);
        put(LAMPS, "seelatern|sea ?lantern", Lamp.SEA_LANTERN);
        put(LAMPS, "leuchtstein|glowstone", Lamp.GLOWSTONE);
        put(LAMPS, "pilzlicht|shroomlight", Lamp.SHROOMLIGHT);

        put(WALLS, "\\bglatt|ohne muster|\\bsmooth\\b", Carving.PLAIN);
        put(WALLS, "\\bplatten|große fliesen|large tile", Carving.LARGE_TILE);
        put(WALLS, "fliesen|gefliest|\\btiles?\\b", Carving.TILES_MEDIUM);
        put(WALLS, "paneel|panel", Carving.PANEL);
        put(WALLS, "lamellen|rillen|layered", Carving.LAYER);
        put(WALLS, "gemauert|mauerwerk|masonry", Carving.SOLID_BRICKS);
    }

    private Wish() {}

    private static <V> void put(Map<Pattern, V> map, String regex, V value) {
        map.put(Pattern.compile(regex), value);
    }

    private static <V> V first(Map<Pattern, V> map, String text) {
        for (Map.Entry<Pattern, V> entry : map.entrySet()) {
            if (entry.getKey().matcher(text).find()) {
                return entry.getValue();
            }
        }
        return null;
    }

    /** Findet "30 breit" und auch "Breite 30". */
    private static Pattern measure(String after, String before) {
        return Pattern.compile("(\\d{1,3})" + UNIT + "(?:" + after + ")|(?:" + before + ")\\D{0,6}?(\\d{1,3})");
    }

    /** Ein Plan aus dem Wunsch. {@code known} sagt, ob ein Stichwort dabei war oder alles gewürfelt ist. */
    public record Result(Plan plan, boolean known) {}

    /**
     * Ändert am bisherigen Plan nur, was im Text vorkommt. Kennt die Mod kein Wort davon, würfelt sie aus dem Text ein ganz neues Gebäude.
     * {@code dice} macht bei jedem Versuch etwas anderes daraus.
     */
    public static Result read(String wish, Plan base, int dice) {
        String text = wish.toLowerCase(Locale.ROOT).trim();
        Plan parsed = parse(text, base);
        boolean surprise = RANDOM.matcher(text).find();
        if (parsed != null && !surprise) {
            return new Result(parsed.withSeed(dice), true);
        }
        // Angaben wie "irgendwas mit Keller, 40 breit" gelten auch für das gewürfelte Gebäude
        Plan rolled = random(new Random(text.hashCode() * 31L + dice));
        rolled = rolled.withFinish(rolled.finish().withLamp(base.finish().lamp()));
        Plan wished = parse(text, rolled);
        return new Result(wished == null ? rolled : wished.withSeed(dice), parsed != null);
    }

    /** Irgendein Gebäude für Maschinen, meist in Schwarz, Weiß und Grau, manchmal bunt. */
    public static Plan random(Random random) {
        BuildKind[] kinds = {BuildKind.FACTORY, BuildKind.FACTORY, BuildKind.FACTORY, BuildKind.WAREHOUSE, BuildKind.WAREHOUSE, BuildKind.LAB, BuildKind.DATACENTER,
                BuildKind.REACTOR, BuildKind.SILO, BuildKind.REFINERY, BuildKind.HANGAR, BuildKind.CONTROL_TOWER, BuildKind.COOLING_TOWER, BuildKind.HALL};
        Style[] styles = {Style.MODERN, Style.MODERN, Style.MODERN, Style.MONO, Style.MONO, Style.MONO, Style.CONCRETE, Style.CONCRETE, Style.COLORFUL};
        if (random.nextInt(3) == 0) {
            BuildKind k = BuildKind.values()[BuildKind.CLEAN_STARTER.ordinal() + random.nextInt(BuildKind.CLEAN_HOME.ordinal() - BuildKind.CLEAN_STARTER.ordinal() + 1)];
            return Plan.standard(k, Style.CLEANROOM, random.nextInt(100_000))
                    .withSize(around(random, k.minWidth, k.width, k.maxWidth), around(random, k.minDepth, k.depth, k.maxDepth), around(random, k.minFloors, k.floors, k.maxFloors));
        }
        BuildKind k = kinds[random.nextInt(kinds.length)];
        Style style = styles[random.nextInt(styles.length)];
        int accent = style == Style.COLORFUL && random.nextBoolean() ? Plan.NO_ACCENT : COLORFUL[random.nextInt(COLORFUL.length)].getId();
        Plan plan = Plan.standard(k, style, random.nextInt(100_000)).withAccent(accent)
                .withSize(around(random, k.minWidth, k.width, k.maxWidth), around(random, k.minDepth, k.depth, k.maxDepth), around(random, k.minFloors, k.floors, k.maxFloors));
        RoofKind[] roofs = {RoofKind.AUTO, RoofKind.AUTO, RoofKind.SHED, RoofKind.BARREL, RoofKind.GLASS, RoofKind.GABLE};
        plan = plan.withRoof(roofs[random.nextInt(roofs.length)]).withOptions(random.nextInt(4) == 0 ? Option.CELLAR.bit() : 0);
        return random.nextInt(3) == 0 ? plan.withFinish(plan.finish().with(Finish.Part.WALL, BOLD[random.nextInt(BOLD.length)])) : plan;
    }

    private static final DyeColor[] COLORFUL = {DyeColor.YELLOW, DyeColor.ORANGE, DyeColor.RED, DyeColor.MAGENTA, DyeColor.PURPLE, DyeColor.BLUE, DyeColor.LIGHT_BLUE,
            DyeColor.CYAN, DyeColor.LIME, DyeColor.GREEN};

    private static final Carving[] BOLD = Carving.values();

    /** Meist nahe am üblichen Wert, selten sehr klein oder sehr groß. */
    private static int around(Random random, int min, int usual, int max) {
        double t = (random.nextDouble() + random.nextDouble()) / 2;
        return (int) Math.round(t < 0.5 ? min + (usual - min) * t * 2 : usual + (Math.min(max, usual * 2) - usual) * (t - 0.5) * 2);
    }

    /** Ändert am bisherigen Plan nur, was im Text vorkommt, ohne zu würfeln. Liefert null, wenn kein Wort bekannt ist. */
    public static Plan parse(String wish, Plan base) {
        String text = wish.toLowerCase(Locale.ROOT).trim();
        // "mit Turm" ist ein Extra und nicht das ganze Gebäude
        String subject = text.replaceAll("\\b(mit|with|auf|on)\\b.*?(turm|tower|insel|island|garten|garden)\\b", " ");
        Plan plan = base;
        boolean clean = CLEANROOM.matcher(text).find();
        BuildKind kind = first(CLEAN, subject);
        if (kind == null && clean) {
            kind = first(CLEAN_ONLY, subject);
        }
        if (kind == null) {
            kind = first(KINDS, subject);
        }
        if (kind == null && clean && !plan.kind().clean()) {
            kind = BuildKind.CLEAN_ELECTRONICS;
        }
        if (kind != null) {
            plan = plan.withKind(kind);
        }
        Style style = clean ? Style.CLEANROOM : first(STYLES, text);
        if (style == null && kind != null && kind.clean()) {
            style = Style.CLEANROOM;
        }
        if (style != null) {
            plan = plan.withStyle(style);
        }
        DyeColor color = first(COLORS, text);
        if (color == null && (plan.kind() == BuildKind.HALL || plan.kind().industrial()) && plan.style() != Style.COLORFUL && plan.style() != Style.CLEANROOM) {
            color = first(THEMES, text);
        }
        if (color != null) {
            plan = plan.withAccent(color.getId());
        } else if (style == Style.COLORFUL || style == Style.CLEANROOM) {
            plan = plan.withAccent(Plan.NO_ACCENT);
        }
        RoofKind roof = first(ROOFS, text);
        if (roof != null) {
            plan = plan.withRoof(roof);
        }
        Lamp lamp = first(LAMPS, text);
        if (lamp != null) {
            plan = plan.withFinish(plan.finish().withLamp(lamp));
        }
        Carving walls = first(WALLS, text);
        if (walls != null) {
            plan = plan.withFinish(plan.finish().with(Finish.Part.WALL, walls));
        }
        if (WARNING.matcher(text).find()) {
            plan = plan.withFinish(plan.finish().with(Finish.Part.FRAME, Carving.CHIPPED_HAZARD));
        }
        plan = size(text, plan);
        int options = plan.options();
        for (Map.Entry<Pattern, Option> entry : OPTIONS.entrySet()) {
            Matcher matcher = entry.getKey().matcher(text);
            if (matcher.find()) {
                boolean not = text.substring(0, matcher.start()).matches(".*\\b(ohne|kein|keine|keinen|without|no)\\s*");
                options = not ? options & ~entry.getValue().bit() : options | entry.getValue().bit();
            }
        }
        plan = plan.withOptions(options);
        boolean known = kind != null || style != null || color != null || roof != null || lamp != null || walls != null || !plan.equals(base);
        return known ? plan : null;
    }

    private static Plan size(String text, Plan plan) {
        BuildKind k = plan.kind();
        UnaryOperator<Plan> scale = null;
        if (text.matches(".*\\b(riesig|gigantisch|huge|giant).*")) {
            scale = p -> p.withSize(k.maxWidth, k.maxDepth, Math.max(p.floors(), (k.floors + k.maxFloors + 1) / 2));
        } else if (text.matches(".*\\b(groß|gross|big|large).*")) {
            scale = p -> p.withSize((k.width * 2 + k.maxWidth) / 3, (k.depth * 2 + k.maxDepth) / 3, Math.min(k.maxFloors, k.floors + 1));
        } else if (text.matches(".*\\b(klein|winzig|small|tiny).*")) {
            scale = p -> p.withSize((k.minWidth + k.width) / 2, (k.minDepth + k.depth) / 2, Math.max(k.minFloors, k.floors - 1));
        }
        if (scale != null) {
            plan = scale.apply(plan);
        }
        Matcher size = SIZE.matcher(text);
        if (size.find()) {
            plan = plan.withSize(Integer.parseInt(size.group(1)), Integer.parseInt(size.group(2)), plan.floors());
            if (size.group(3) != null) {
                plan = plan.withSize(plan.width(), plan.depth(), k.floorsFor(Integer.parseInt(size.group(3))));
            }
        }
        int width = number(WIDTH, text);
        int depth = number(DEPTH, text);
        int height = number(HEIGHT, text);
        plan = plan.withSize(width > 0 ? width : plan.width(), depth > 0 ? depth : plan.depth(), height > 0 ? k.floorsFor(height) : plan.floors());
        Matcher floors = FLOORS.matcher(text);
        if (floors.find()) {
            String n = floors.group(1);
            plan = plan.withSize(plan.width(), plan.depth(), NUMBERS.containsKey(n) ? NUMBERS.get(n) : Integer.parseInt(n));
        }
        return plan;
    }

    private static int number(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        return !matcher.find() ? 0 : Integer.parseInt(matcher.group(1) != null ? matcher.group(1) : matcher.group(2));
    }
}
