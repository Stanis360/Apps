"""Erzeugt Texturen, Modelle, Rezepte, Tags, Fortschritte und Texte. Aufruf aus dem Mod-Ordner: python3 tools/assets.py"""
import json
from pathlib import Path

from PIL import Image

RES = Path(__file__).resolve().parent.parent / "src/main/resources"
A, D = RES / "assets/flickwerk", RES / "data/flickwerk"


def schreib(pfad, inhalt):
    pfad.parent.mkdir(parents=True, exist_ok=True)
    pfad.write_text(json.dumps(inhalt, ensure_ascii=False, indent=2) + "\n")


# --- Texturen --------------------------------------------------------------
# k Kordel, o Umriss, d/m/h Fassung dunkel/mittel/hell, s/g/w Stein dunkel/mittel/hell, n Naht, p Perle, z Zacke
BILD = {
    "small_talisman": """
................
.....kkkkk......
....k.....k.....
...k.......k....
...k.......k....
....k.....k.....
.....k.o.k......
......ooo.......
....oohmmoo.....
...ohmssgmdo....
...ohsgnwgdo....
..oomnnnnndoo...
...omsgngsdo....
...odmsgsmdo....
....oodddoo.....
......ooo.......""",
    "talisman": """
....kkkkkkk.....
...k.......k....
..k.........k...
..k.........k...
...k.......k....
....p..o..p.....
.....pohop......
....oohmmoo.....
...ohmssgmmo....
..ohmsgnwgmdo...
.ozhsgwnwggdzo..
.omhnnnnnnndmo..
.ozmsggnggsdzo..
..odmsgngsmdo...
...oddmsmddo....
....ooooooo.....""",
    "large_talisman": """
...kkkkkkkkk....
..k.........k...
..k....o....k...
...p..ozo..p....
....p.ohz.p.....
...ooohmhooo....
..ohhmssgmmdo...
..ohmsgnwgmdo...
.ohmsgwnwwgmdo..
ozhmnnnnnnnmdzo.
.odmsggnwggmdo..
..odmsgnggmdo...
..oddmsggmddo...
...ooodmdooo....
......ozo.......
.......o........""",
}
FARBEN = {
    "small_talisman": dict(k="8a6a4b", o="4a2618", d="9c4a31", m="c96f4b", h="f0a381", s="26409c", g="3f66d1", w="8fb0ff", n="f7e7c6", p="c96f4b", z="f0a381"),
    "talisman": dict(k="6b4a34", o="5b3a10", d="b87a1e", m="f0bf3a", h="fff2a0", s="1c8a8c", g="3fd8d0", w="c8fff6", n="fffdf0", p="4be0d8", z="fff2a0"),
    "large_talisman": dict(k="b9a8e8", o="17131f", d="3b3344", m="5d5266", h="93859e", s="4a1c8f", g="9a46e8", w="f0b8ff", n="fff6c8", p="ffd86b", z="ffd86b"),
}
for name, bild in BILD.items():
    zeilen = bild.strip("\n").split("\n")
    assert len(zeilen) == 16 and all(len(z) == 16 for z in zeilen), (name, [len(z) for z in zeilen])
    img = Image.new("RGBA", (16, 16))
    for y, zeile in enumerate(zeilen):
        for x, c in enumerate(zeile):
            if c != ".":
                img.putpixel((x, y), tuple(bytes.fromhex(FARBEN[name][c])) + (255,))
    ziel = A / f"textures/item/{name}.png"
    ziel.parent.mkdir(parents=True, exist_ok=True)
    img.save(ziel)
    schreib(A / f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"flickwerk:item/{name}"}})


# --- Rezepte ---------------------------------------------------------------
def tag(t):
    return {"tag": t}


def ding(i):
    return {"item": i}


def rezept(name, muster, zutaten):
    schreib(D / f"recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": "equipment", "pattern": muster, "key": zutaten,
                                       "result": {"id": f"flickwerk:{name}", "count": 1}})


rezept("small_talisman", [" F ", "KLK", " K "], {"F": tag("c:strings"), "K": tag("c:ingots/copper"), "L": tag("c:gems/lapis")})
rezept("talisman", ["GDG", "DTD", "GDG"], {"G": tag("c:ingots/gold"), "D": tag("c:gems/diamond"), "T": ding("flickwerk:small_talisman")})
rezept("large_talisman", ["NAN", "ATA", "NSN"], {"N": tag("c:ingots/netherite"), "A": ding("minecraft:amethyst_block"),
                                                   "S": tag("c:nether_stars"), "T": ding("flickwerk:talisman")})
schreib(D / "recipe/patch.json", {"type": "flickwerk:patch", "category": "equipment"})

# --- Material für alles ohne Amboss-Material --------------------------------
material = {"minecraft:shears": tag("c:ingots/iron"), "minecraft:bow": tag("c:strings"),
            "minecraft:crossbow": tag("c:strings"), "minecraft:fishing_rod": tag("c:strings"), "minecraft:flint_and_steel": ding("minecraft:flint"),
            "minecraft:brush": tag("c:ingots/copper"), "minecraft:trident": ding("minecraft:prismarine_shard"),
            "minecraft:carrot_on_a_stick": ding("minecraft:carrot"), "minecraft:warped_fungus_on_a_stick": ding("minecraft:warped_fungus")}
schreib(D / "data_maps/item/repair_material.json", {"values": material})

# --- Tags und Curios -------------------------------------------------------
schreib(D / "tags/item/not_repaired.json", {"values": []})
schreib(RES / "data/curios/tags/item/charm.json", {"values": ["flickwerk:small_talisman", "flickwerk:talisman", "flickwerk:large_talisman"]})
schreib(D / "curios/slots/charm.json", {"size": 1, "operation": "ADD"})
schreib(D / "curios/entities/player.json", {"entities": ["minecraft:player"], "slots": ["charm"]})


# --- Fortschritte ----------------------------------------------------------
def fortschritt(name, symbol, bedingung, eltern=None):
    zeigen = {"icon": {"id": symbol}, "title": {"translate": f"advancement.flickwerk.{name}"},
              "description": {"translate": f"advancement.flickwerk.{name}.text"}}
    if not eltern:
        zeigen["background"] = "minecraft:textures/block/smithing_table_top.png"
    schreib(D / f"advancement/{name}.json", ({"parent": f"flickwerk:{eltern}"} if eltern else {}) | {"display": zeigen, "criteria": {"done": bedingung}})


def besitzt(item):
    return {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": item}]}}


fortschritt("root", "flickwerk:small_talisman", besitzt("flickwerk:small_talisman"))
fortschritt("patched", "minecraft:crafting_table", {"trigger": "minecraft:impossible"}, "root")
fortschritt("large", "flickwerk:large_talisman", besitzt("flickwerk:large_talisman"), "root")

# --- Texte -----------------------------------------------------------------
DE = {
    "item.flickwerk.small_talisman": "Kleiner Reparatur-Talisman",
    "item.flickwerk.talisman": "Reparatur-Talisman",
    "item.flickwerk.large_talisman": "Großer Reparatur-Talisman",
    "tooltip.flickwerk.talisman": "Repariert von selbst alles, was du dabeihast. Es reicht, ihn im Inventar zu haben.",
    "tooltip.flickwerk.rate": "Haltbarkeit pro Sekunde: %s je Gegenstand",
    "jei.flickwerk.talisman": "Im Inventar oder im Anhänger-Platz repariert er Werkzeug, Waffen und Rüstung von selbst. Mehrere zählen nicht zusammen, der beste gilt.\n\n"
                              "Was du gerade in der Hand hältst, ist dran, sobald du kurz pausierst.\n\n"
                              "Schneller geht es von Hand: Leg das beschädigte Teil mit seinem Material in irgendein Crafting-Feld, zum Beispiel Diamantspitzhacke und Diamanten. "
                              "Jedes Stück repariert ein Drittel, und Verzauberungen bleiben.",
    "advancement.flickwerk.root": "Wie neu",
    "advancement.flickwerk.root.text": "Bau einen Reparatur-Talisman",
    "advancement.flickwerk.patched": "Selbst geflickt",
    "advancement.flickwerk.patched.text": "Reparier etwas im Crafting-Feld mit seinem Material",
    "advancement.flickwerk.large": "Für die Ewigkeit",
    "advancement.flickwerk.large.text": "Bau den großen Reparatur-Talisman",
    "flickwerk.configuration.title": "Flickwerk",
    "flickwerk.configuration.small_per_second": "Kleiner Talisman, Haltbarkeit pro Sekunde",
    "flickwerk.configuration.medium_per_second": "Mittlerer Talisman, Haltbarkeit pro Sekunde",
    "flickwerk.configuration.large_per_second": "Großer Talisman, Haltbarkeit pro Sekunde",
    "flickwerk.configuration.per_material": "Reparatur je Material",
}
EN = {
    "item.flickwerk.small_talisman": "Small Repair Talisman",
    "item.flickwerk.talisman": "Repair Talisman",
    "item.flickwerk.large_talisman": "Large Repair Talisman",
    "tooltip.flickwerk.talisman": "Repairs everything you carry by itself. Having it in your inventory is enough.",
    "tooltip.flickwerk.rate": "Durability per second: %s for each item",
    "jei.flickwerk.talisman": "In your inventory or the charm slot it repairs tools, weapons and armor by itself. Several don't add up, the best one counts.\n\n"
                              "The item in your hand gets its turn as soon as you pause for a moment.\n\n"
                              "Doing it by hand is faster: put the damaged item and its material into any crafting grid, for example a diamond pickaxe and diamonds. "
                              "Each piece repairs a third, and enchantments stay.",
    "advancement.flickwerk.root": "Good as New",
    "advancement.flickwerk.root.text": "Craft a repair talisman",
    "advancement.flickwerk.patched": "Patched Up",
    "advancement.flickwerk.patched.text": "Repair something with its material in a crafting grid",
    "advancement.flickwerk.large": "Built to Last",
    "advancement.flickwerk.large.text": "Craft the large repair talisman",
    "flickwerk.configuration.title": "Flickwerk",
    "flickwerk.configuration.small_per_second": "Small talisman, durability per second",
    "flickwerk.configuration.medium_per_second": "Medium talisman, durability per second",
    "flickwerk.configuration.large_per_second": "Large talisman, durability per second",
    "flickwerk.configuration.per_material": "Repair per material",
}
assert DE.keys() == EN.keys()
for code in ("de_de", "de_at", "de_ch"):
    schreib(A / f"lang/{code}.json", DE if code != "de_ch" else {k: v.replace("ß", "ss") for k, v in DE.items()})
schreib(A / "lang/en_us.json", EN)
