package io.github.stanis360.luftschloss.plan;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.world.item.DyeColor;

/** Versteht einen Wunsch über Stichwörter, zum Beispiel "große schwarze Halle mit Rot, 3 Stockwerke". Deutsch und Englisch. */
public final class Wish {
    private static final String END = "(e|er|es|en|em|s|n)?\\b";
    private static final Pattern SIZE = Pattern.compile("(\\d{1,2})\\s*(?:x|×|\\*|mal|by)\\s*(\\d{1,2})");
    private static final Pattern FLOORS = Pattern.compile("(\\d{1,2}|ein|eine|einem|zwei|drei|vier|fünf|sechs|sieben|acht|one|two|three|four|five|six)[\\s-]*(?:stöck|stock|etage|geschoss|floor|stor)");
    private static final Map<String, Integer> NUMBERS = Map.ofEntries(Map.entry("ein", 1), Map.entry("eine", 1), Map.entry("einem", 1), Map.entry("one", 1),
            Map.entry("zwei", 2), Map.entry("two", 2), Map.entry("drei", 3), Map.entry("three", 3), Map.entry("vier", 4), Map.entry("four", 4),
            Map.entry("fünf", 5), Map.entry("five", 5), Map.entry("sechs", 6), Map.entry("six", 6), Map.entry("sieben", 7), Map.entry("acht", 8));
    private static final Map<Pattern, BuildKind> KINDS = new LinkedHashMap<>();
    private static final Map<Pattern, Style> STYLES = new LinkedHashMap<>();
    private static final Map<Pattern, DyeColor> THEMES = new LinkedHashMap<>();
    private static final Map<Pattern, DyeColor> COLORS = new LinkedHashMap<>();
    private static final Map<Pattern, RoofKind> ROOFS = new LinkedHashMap<>();
    private static final Map<Pattern, Option> OPTIONS = new LinkedHashMap<>();

    static {
        // Reihenfolge zählt: "Hochhaus" und "Gewächshaus" vor "Haus"
        put(KINDS, "gewächshaus|glashaus|greenhouse|farm", BuildKind.GREENHOUSE);
        put(KINDS, "leuchtturm|lighthouse", BuildKind.LIGHTHOUSE);
        put(KINDS, "windmühle|mühle|windmill", BuildKind.WINDMILL);
        put(KINDS, "hochhaus|wolkenkratzer|skyscraper|turm\\b|türme|magierturm|tower\\b", BuildKind.TOWER_HOUSE);
        put(KINDS, "halle|lager|fabrik|werkstatt|werk\\b|garage|hangar|hall\\b|factory|warehouse|maschinen", BuildKind.HALL);
        put(KINDS, "burg|schloss|festung|castle|fortress", BuildKind.CASTLE);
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
        put(ROOFS, "satteldach|giebel|gable", RoofKind.GABLE);
        put(ROOFS, "walmdach|hip roof", RoofKind.HIP);
        put(ROOFS, "spitzdach|spitzes dach|steiles dach|steep", RoofKind.STEEP);

        put(OPTIONS, "garten|garden|teich|pond", Option.GARDEN);
        put(OPTIONS, "balkon|balcony|terrasse", Option.BALCONY);
        put(OPTIONS, "kamin|schornstein|chimney", Option.CHIMNEY);
        put(OPTIONS, "möbel|eingerichtet|möbliert|furni", Option.FURNITURE);
        put(OPTIONS, "schweb|(auf|mit|on|with).{0,12}(insel|island)", Option.ISLAND);
        put(OPTIONS, "(mit|with).{0,14}(turm|tower)", Option.TOWER);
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

    /** Ändert am bisherigen Plan nur, was im Text vorkommt. Liefert null, wenn kein Wort bekannt ist. */
    public static Plan parse(String wish, Plan base) {
        String text = wish.toLowerCase(Locale.ROOT).trim();
        // "mit Turm" ist ein Extra und nicht das ganze Gebäude
        String subject = text.replaceAll("\\b(mit|with|auf|on)\\b.*?(turm|tower|insel|island|garten|garden)\\b", " ");
        Plan plan = base;
        BuildKind kind = first(KINDS, subject);
        if (kind != null) {
            plan = plan.withKind(kind);
        }
        Style style = first(STYLES, text);
        if (style != null) {
            plan = plan.withStyle(style);
        }
        DyeColor color = first(COLORS, text);
        if (color == null && plan.kind() == BuildKind.HALL && plan.style() != Style.COLORFUL) {
            color = first(THEMES, text);
        }
        if (color != null) {
            plan = plan.withAccent(color.getId());
        } else if (style == Style.COLORFUL) {
            plan = plan.withAccent(Plan.NO_ACCENT);
        }
        RoofKind roof = first(ROOFS, text);
        if (roof != null) {
            plan = plan.withRoof(roof);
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
        boolean known = kind != null || style != null || color != null || roof != null || !plan.equals(base);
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
        }
        Matcher floors = FLOORS.matcher(text);
        if (floors.find()) {
            String n = floors.group(1);
            plan = plan.withSize(plan.width(), plan.depth(), NUMBERS.containsKey(n) ? NUMBERS.get(n) : Integer.parseInt(n));
        }
        return plan;
    }
}
