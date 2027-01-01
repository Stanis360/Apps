"""Schreibt Rezepte, Modelle, Texturen, Texte und Tags der Mod.

Aufruf: python3 werkzeuge/inhalt.py
Alles unter src/main/resources/assets und data entsteht hier, nichts davon von Hand ändern.
"""
import json
import math
import random
import shutil
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

WURZEL = Path(__file__).parent.parent / "src/main/resources"
A, D = WURZEL / "assets/atomwerk", WURZEL / "data"
for alt in (WURZEL / "assets", D):
    shutil.rmtree(alt, ignore_errors=True)


def schreibe(pfad, inhalt):
    pfad.parent.mkdir(parents=True, exist_ok=True)
    pfad.write_text(json.dumps(inhalt, indent=2, ensure_ascii=False) + "\n")


def rezept(name, inhalt, *mods):
    if mods:
        inhalt = {"neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": m} for m in mods], **inhalt}
    schreibe(D / f"atomwerk/recipe/{name}.json", inhalt)


def mods_von(*ids):
    return sorted({i.split(":")[0] for i in ids} - {"minecraft", "atomwerk"})


# ---------------------------------------------------------------- Rezepte

# Anteile je Vorstufe. Jede Stufe bringt von allem mehr und neue Elemente dazu, O füllt auf die runde Summe auf.
STUFEN = {
    "bruchstein": ({"tag": "c:cobblestones"}, 1000, dict(si=240, fe=130, al=90, ca=60, c=70, cu=50, sn=30, os=30)),
    "kies": ({"tag": "c:gravels"}, 1600, dict(si=340, fe=230, al=130, ca=80, c=120, cu=90, sn=50, os=60, s=60, p=40)),
    "konzentrat": ({"item": "atomwerk:konzentrat"}, 2600, dict(si=460, fe=400, al=210, ca=110, c=220, cu=170, sn=90, os=110, s=110, p=80, pb=60, au=60)),
    "reinkonzentrat": ({"item": "atomwerk:reinkonzentrat"}, 4200,
                       dict(si=640, fe=680, al=340, ca=160, c=380, cu=300, sn=160, os=200, s=170, p=130, pb=120, au=120, u=60, yl=100)),
    "kristallkonzentrat": ({"item": "atomwerk:kristallkonzentrat"}, 7000,
                           dict(si=900, fe=1150, al=560, ca=240, c=680, cu=540, sn=290, os=370, s=270, p=220, pb=230, au=260, u=140, yl=220, li=30)),
}
for name, (rein, summe, atome) in STUFEN.items():
    atome = {**atome, "o": summe - sum(atome.values())}
    assert atome["o"] > 0
    rezept(f"spalten/{name}", {"type": "atomwerk:spalten", "input": rein, "atoms": atome, "time": 40})

# Element, Menge im Fänger, Bruchsteine im Handspalter, Ergebnis
FANG = [
    ("fe", 250, 4, "minecraft:iron_ingot"), ("cu", 250, 4, "minecraft:copper_ingot"), ("al", 250, 4, "atomwerk:aluminium"), ("c", 250, 3, "minecraft:coal"),
    ("sn", 250, 4, "mekanism:ingot_tin"), ("os", 250, 4, "mekanism:ingot_osmium"), ("au", 250, 0, "minecraft:gold_ingot"), ("pb", 250, 0, "mekanism:ingot_lead"),
    ("u", 250, 0, "mekanism:ingot_uranium"), ("yl", 250, 0, "bigreactors:yellorium_ingot"), ("si", 250, 0, "ae2:silicon"), ("s", 250, 0, "mekanism:dust_sulfur"),
    ("li", 250, 0, "mekanism:dust_lithium"), ("f", 250, 0, "mekanism:fluorite_gem"), ("ca", 250, 0, "minecraft:calcite"),
]
for element, menge, hand, raus in FANG:
    rezept(f"fangen/{element}", {"type": "atomwerk:fangen", "element": element, "amount": menge, "hand": hand, "result": {"id": raus}}, *mods_von(raus))
rezept("fangen/si_hand", {"type": "atomwerk:fangen", "element": "si", "amount": 0, "hand": 2, "result": {"id": "minecraft:sand"}})

FORMELN = {
    "minecraft:redstone": (2, dict(fe=100, cu=50, al=50, o=100)), "minecraft:quartz": (2, dict(si=120, o=240)),
    "ae2:certus_quartz_crystal": (1, dict(si=150, o=250, al=50)), "minecraft:glowstone_dust": (2, dict(al=60, o=80, p=60, s=40)),
    "minecraft:lapis_lazuli": (2, dict(na=60, al=80, si=80, o=100, s=40)), "minecraft:clay_ball": (4, dict(al=80, si=80, o=120, h=40)),
    "minecraft:sand": (4, dict(si=80, o=160)), "minecraft:obsidian": (1, dict(si=200, o=250, fe=50, al=50)),
    "minecraft:netherrack": (4, dict(fe=60, si=100, o=120, s=30)), "minecraft:end_stone": (4, dict(ca=100, si=120, o=150)),
    "ae2:sky_stone_block": (4, dict(si=120, fe=80, os=40, o=100)), "minecraft:diamond": (1, dict(c=2500)),
    "minecraft:emerald": (1, dict(al=300, si=500, o=600, cu=100)), "minecraft:amethyst_shard": (2, dict(si=150, o=250, fe=20)),
    "minecraft:prismarine_shard": (2, dict(cu=60, si=80, o=120)), "minecraft:prismarine_crystals": (2, dict(cu=60, si=80, o=120, p=30)),
    "minecraft:bone": (1, dict(ca=150, p=100, o=150)), "minecraft:leather": (1, dict(c=150, h=150, n=60, o=80)),
    "minecraft:string": (2, dict(c=60, h=60, n=30, o=30)), "minecraft:feather": (2, dict(c=60, h=60, n=40, s=10)),
    "minecraft:gunpowder": (2, dict(n=80, o=120, s=60, c=80)), "minecraft:slime_ball": (1, dict(c=80, h=160, o=80)),
    "minecraft:ink_sac": (2, dict(c=100, h=40)), "minecraft:ice": (2, dict(h=160, o=80)), "minecraft:dirt": (4, dict(si=80, o=80, c=40, n=20, h=20)),
    "minecraft:ender_pearl": (1, dict(si=150, cu=100, p=80, cl=60)), "minecraft:blaze_rod": (1, dict(s=120, p=80, cu=60, c=100)),
    "minecraft:ghast_tear": (1, dict(na=80, cl=80, h=100, o=100)), "minecraft:netherite_scrap": (1, dict(au=500, os=600, pb=300, c=400)),
    "minecraft:shulker_shell": (1, dict(ca=300, c=200, n=100, cu=100)), "minecraft:phantom_membrane": (1, dict(c=100, h=150, n=80, o=60)),
    "minecraft:nautilus_shell": (1, dict(ca=400, c=100, o=300)), "minecraft:echo_shard": (1, dict(si=300, os=150, s=100, o=200)),
    "minecraft:wither_skeleton_skull": (1, dict(c=1500, ca=600, p=400)), "minecraft:nether_star": (1, dict(au=1000, os=2000, u=1000, p=1000, cl=1000)),
    "minecraft:dragon_breath": (1, dict(h=200, o=100, cl=100, f=60)), "minecraft:heart_of_the_sea": (1, dict(cu=800, si=800, cl=400, na=400, o=1200)),
    "minecraft:wet_sponge": (1, dict(c=300, h=400, s=60, o=300)), "mekanism:salt": (4, dict(na=60, cl=60)),
    "bigreactors:anglesite_crystal": (1, dict(pb=250, s=80, o=320)), "bigreactors:benitoite_crystal": (1, dict(si=300, o=450, ca=100, li=30)),
    # Eisen für den Eimer, Gestein, und so viel Kohlenstoff, wie Lava beim Verbrennen wieder hergibt (zwei Kohle).
    "minecraft:lava_bucket": (1, dict(fe=800, si=300, al=100, ca=60, o=400, c=500)),
}
for platz, (ergebnis, (zahl, atome)) in enumerate(FORMELN.items()):
    zeit = 20 if sum(atome.values()) < 500 else 60 if sum(atome.values()) < 2000 else 200
    rezept("fuegen/" + ergebnis.split(":")[1], {"type": "atomwerk:fuegen", "atoms": atome, "result": {"id": ergebnis, "count": zahl}, "time": zeit, "order": platz}, *mods_von(ergebnis))


def form(ergebnis, zahl, muster, **zutaten):
    rezept(ergebnis, {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": muster,
                      "key": {k: {"tag": v[1:]} if v[0] == "#" else {"item": v} for k, v in zutaten.items()}, "result": {"id": "atomwerk:" + ergebnis, "count": zahl}},
           *mods_von(*(v for v in zutaten.values() if v[0] != "#")))


# Kernschmiede: Kerne verschmelzen. Die Ordnungszahlen der Zutaten ergeben zusammen die des neuen Elements.
ZAHL = dict(h=1, li=3, c=6, n=7, o=8, f=9, na=11, al=13, si=14, p=15, s=16, cl=17, ca=20, fe=26, cu=29, sn=50, os=76, au=79, pb=82, u=92)
KERNE = {
    "he": (2, dict(h=2)), "be": (4, dict(li=1, h=1)), "b": (5, dict(li=1, h=2)), "ne": (10, dict(f=1, h=1)), "mg": (12, dict(c=2)), "ar": (18, dict(cl=1, h=1)),
    "k": (19, dict(f=2, h=1)), "ti": (22, dict(al=1, f=1)), "cr": (24, dict(o=3)), "mn": (25, dict(o=1, cl=1)), "co": (27, dict(fe=1, h=1)), "ni": (28, dict(si=2)),
    "zn": (30, dict(p=2)), "mo": (42, dict(cu=1, al=1)), "ag": (47, dict(cu=1, f=2)), "nd": (60, dict(sn=1, f=1, h=1)), "w": (74, dict(sn=1, o=3)),
    "ir": (77, dict(os=1, h=1)), "pt": (78, dict(os=1, h=2)), "pu": (94, dict(u=1, h=2)),
}
ZAHL.update({e: z for e, (z, _) in KERNE.items()})
for platz, (e, (zahl, teile)) in enumerate(KERNE.items()):
    assert zahl == sum(ZAHL[z] * n for z, n in teile.items()), e
    rezept("schmieden/" + e, {"type": "atomwerk:fuegen", "atoms": {z: 500 * n for z, n in teile.items()}, "result": {"id": "atomwerk:probe_" + e}, "time": 400, "order": platz, "core": True})

AL, FE, CU = "#c:ingots/aluminum", "#c:ingots/iron", "#c:ingots/copper"
GLAS = "#c:glass_blocks/cheap"
form("handspalter", 1, ["BSB", "CHC", "CCC"], B="#minecraft:planks", S="minecraft:stick", C="#c:cobblestones", H="#minecraft:logs")
form("atomrohr", 8, ["GGG", "A A", "GGG"], G=GLAS, A=AL)
form("spalter", 1, ["FGF", "CHC", "FOF"], F=FE, G=GLAS, C=CU, H="atomwerk:handspalter", O="minecraft:furnace")
form("faenger", 1, ["AGA", "GCG", "AKA"], A=AL, G=GLAS, C=CU, K="#c:chests/wooden")
form("fuegekammer", 1, ["AGA", "CWC", "FOF"], A=AL, G=GLAS, C=CU, W="minecraft:crafting_table", F=FE, O="minecraft:furnace")
form("luftsammler", 1, ["AIA", "GRG", "AFA"], A=AL, I="minecraft:iron_bars", G=GLAS, R="#c:dusts/redstone", F=FE)
form("solepumpe", 1, ["ARA", "GBG", "CCC"], A=AL, R="#c:dusts/redstone", G=GLAS, B="minecraft:bucket", C=CU)
form("beschleuniger", 1, ["RQR", "QAQ", "RQR"], R="#c:dusts/redstone", Q="minecraft:quartz", A=AL)

form("periodensystem", 1, ["GGG", "RQR", "AAA"], G=GLAS, R="#c:dusts/redstone", Q="minecraft:quartz", A=AL)
form("leitstand", 1, ["GGG", "AQA", "ARA"], G=GLAS, Q="minecraft:quartz", A=AL, R="#c:dusts/redstone")
form("anzeigewand", 1, ["GGG", "RQR", "ARA"], G=GLAS, Q="minecraft:quartz", A=AL, R="#c:dusts/redstone")
form("kernschmiede", 1, ["DOD", "CFC", "ASA"], D="minecraft:diamond", O="#c:ingots/osmium", C="#c:circuits/advanced", F="atomwerk:fuegekammer", A=AL, S="mekanism:steel_casing")
form("magnet", 4, ["SOS", "NCN", "SOS"], S="#c:ingots/steel", O="#c:ingots/refined_obsidian", N="atomwerk:probe_nd", C="#c:circuits/elite")
form("urknall", 1, ["PSI", "OKO", "WSL"], P="atomwerk:probe_pu", I="atomwerk:probe_ir", W="atomwerk:probe_w", L="atomwerk:probe_pt", S="minecraft:nether_star", O="#c:ingots/refined_obsidian",
     K="atomwerk:kernschmiede")
for name in ("tafel_erstes", "tafel_zehn", "tafel_ring", "tafel_voll", "urknall"):
    schreibe(D / f"atomwerk/advancement/{name}.json", {"criteria": {"code": {"trigger": "minecraft:impossible"}}})

MEK = "mekanism"
rezept("mekanism/konzentrat", {"type": "mekanism:enriching", "input": {"count": 1, "tag": "c:sands"}, "output": {"count": 1, "id": "atomwerk:konzentrat"}}, MEK)
# Menge je Stück, nicht je Tick: Ein Feuerstein (10) reicht für zwei, ein Salz (2) für eins. So geht es auch ohne Gasleitung.
for art, gas, menge, rein, raus in (("purifying", "oxygen", 5, "konzentrat", "reinkonzentrat"), ("injecting", "hydrogen_chloride", 2, "reinkonzentrat", "kristallkonzentrat")):
    rezept(f"mekanism/{raus}", {"type": f"mekanism:{art}", "chemical_input": {"amount": menge, "chemical": f"mekanism:{gas}"},
                               "item_input": {"count": 1, "item": f"atomwerk:{rein}"}, "output": {"count": 1, "id": f"atomwerk:{raus}"}, "per_tick_usage": False}, MEK)
# Mekanism macht aus Sand wieder Kies. Das braucht niemand, und es stünde dem Konzentrat im Weg.
schreibe(D / "mekanism/recipe/enriching/conversion/sand_to_gravel.json", {"neoforge:conditions": [{"type": "neoforge:false"}], "type": "mekanism:enriching",
         "input": {"count": 1, "tag": "c:sands"}, "output": {"count": 1, "id": "minecraft:gravel"}})

MASCHINEN = ["handspalter", "spalter", "faenger", "fuegekammer", "luftsammler", "solepumpe", "kernschmiede", "leitstand", "urknall"]
WAENDE = ["periodensystem", "anzeigewand"]
BLOECKE = ["atomrohr", "magnet"] + WAENDE + MASCHINEN
for b in BLOECKE:
    schreibe(D / f"atomwerk/loot_table/blocks/{b}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"atomwerk:{b}"}],
             "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
schreibe(D / "minecraft/tags/block/mineable/pickaxe.json", {"values": [f"atomwerk:{b}" for b in BLOECKE]})
schreibe(D / "c/tags/item/ingots/aluminum.json", {"values": ["atomwerk:aluminium"]})
schreibe(D / "c/tags/item/ingots.json", {"values": ["#c:ingots/aluminum"]})
schreibe(D / "atomwerk/tags/item/handspalter.json", {"values": ["#c:cobblestones"]})

# ---------------------------------------------------------------- Texturen

HELL, MITTEL, KANTE, DUNKEL = (229, 236, 240), (205, 215, 222), (168, 182, 192), (34, 42, 52)
TUERKIS, ORANGE = (38, 190, 180), (240, 150, 60)
G = 32


def bild(farbe, seed=1, streuung=4):
    zufall = random.Random(seed)
    b = Image.new("RGBA", (G, G))
    for y in range(G):
        for x in range(G):
            d = zufall.randint(-streuung, streuung)
            b.putpixel((x, y), tuple(max(0, min(255, c + d)) for c in farbe) + (255,))
    return b, ImageDraw.Draw(b)


def speichere(b, name):
    pfad = A / f"textures/{name}.png"
    pfad.parent.mkdir(parents=True, exist_ok=True)
    b.save(pfad)


def platte(seed=1, farbe=HELL):
    b, d = bild(farbe, seed)
    d.rectangle((0, 0, 31, 31), outline=KANTE)
    d.line((1, 1, 30, 1), fill=(248, 251, 253))
    d.line((1, 1, 1, 30), fill=(248, 251, 253))
    d.line((1, 30, 30, 30), fill=MITTEL)
    d.line((30, 1, 30, 30), fill=MITTEL)
    for x, y in ((3, 3), (27, 3), (3, 27), (27, 27)):
        d.rectangle((x, y, x + 1, y + 1), fill=(140, 154, 165))
    return b, d


def ring(d, farbe, r=9):
    d.ellipse((16 - r, 16 - r, 15 + r, 15 + r), fill=(120, 134, 145))
    d.ellipse((17 - r, 17 - r, 14 + r, 14 + r), fill=farbe)
    d.ellipse((19 - r, 19 - r, 12 + r, 12 + r), fill=DUNKEL)


b, d = platte(1)
d.line((8, 8, 23, 8), fill=MITTEL)
d.line((8, 23, 23, 23), fill=MITTEL)
speichere(b, "block/wand")
b, d = platte(2)
for y in range(8, 25, 4):
    d.rectangle((8, y, 23, y + 1), fill=(96, 110, 122))
speichere(b, "block/luefter")
b, d = platte(3, (150, 162, 172))
speichere(b, "block/boden")
b, d = bild(DUNKEL, 4, 3)
for i in range(0, 32, 8):
    d.line((i, 0, i, 31), fill=(44, 56, 68))
    d.line((0, i, 31, i), fill=(44, 56, 68))
speichere(b, "block/hohl")
for name, farbe in (("aus", TUERKIS), ("ein", ORANGE)):
    b, d = platte(5)
    ring(d, farbe)
    # Pfeile zeigen, wo die Atome herauskommen und wo sie zurücklaufen
    for s in (4, 26):
        d.polygon([(s, 16), (s + 2, 14), (s + 2, 18)] if (name == "aus") == (s == 4) else [(s + 2, 16), (s, 14), (s, 18)], fill=farbe)
    speichere(b, f"block/anschluss_{name}")
b, d = platte(6)
ring(d, TUERKIS)
speichere(b, "block/anschluss")
for name, farbe in (("spalter", TUERKIS), ("fuegekammer", (150, 120, 235))):
    b, d = platte(7)
    d.rectangle((6, 2, 25, 3), fill=farbe)
    d.rectangle((6, 28, 15, 29), fill=farbe)
    d.rectangle((18, 28, 19, 29), fill=(90, 210, 120))
    d.rectangle((21, 28, 22, 29), fill=(240, 200, 80))
    speichere(b, f"block/{name}_front")
b, d = platte(8)
d.rectangle((6, 6, 25, 25), fill=(120, 134, 145))
d.rectangle((7, 7, 24, 24), fill=DUNKEL)
for p in ((7, 7), (22, 7), (7, 22), (22, 22)):
    d.rectangle((p[0], p[1], p[0] + 2, p[1] + 2), fill=TUERKIS)
speichere(b, "block/faenger_seite")
b, d = platte(9, (150, 162, 172))
d.rectangle((7, 7, 24, 24), fill=(90, 102, 112))
d.rectangle((10, 10, 21, 21), fill=(60, 70, 80))
d.rectangle((13, 13, 18, 18), fill=(18, 22, 28))
speichere(b, "block/auslass")
b, d = platte(10)
d.rectangle((5, 5, 26, 26), fill=(96, 110, 122))
for i in range(6, 26, 3):
    d.line((i, 6, i, 25), fill=(40, 50, 60))
d.rectangle((6, 2, 25, 3), fill=(120, 180, 245))
speichere(b, "block/luft_seite")
b, d = platte(11)
d.rectangle((9, 5, 22, 26), fill=(70, 84, 96))
d.rectangle((11, 7, 20, 24), fill=(58, 130, 210))
for y in (11, 16, 20):
    d.line((11, y, 20, y), fill=(120, 180, 245))
d.rectangle((6, 2, 25, 3), fill=(58, 130, 210))
speichere(b, "block/sole_seite")
# Glas: fast klar, mit hellen Kanten
b = Image.new("RGBA", (G, G), (190, 236, 240, 46))
d = ImageDraw.Draw(b)
for i in (10, 21):
    d.line((i, 0, i, 31), fill=(215, 250, 252, 200))
    d.line((0, i, 31, i), fill=(215, 250, 252, 200))
for i in range(4):
    d.point((13 + i, 17 - i), fill=(255, 255, 255, 190))
speichere(b, "block/glas")
b, d = bild((176, 190, 200), 12)
d.rectangle((9, 9, 22, 22), outline=TUERKIS)
speichere(b, "block/muffe")
speichere(Image.new("RGBA", (4, 4), (255, 255, 255, 255)), "entity/weiss")
b, d = bild((26, 34, 43), 13, 2)
d.rectangle((0, 0, 31, 31), outline=(40, 52, 63))
d.line((1, 1, 30, 1), fill=(52, 66, 79))
d.line((1, 30, 30, 30), fill=(17, 23, 30))
speichere(b, "block/tafel")


def dunkle_platte(seed):
    b, d = bild((58, 68, 80), seed, 3)
    d.rectangle((0, 0, 31, 31), outline=(34, 42, 52))
    d.line((1, 1, 30, 1), fill=(88, 100, 114))
    d.line((1, 1, 1, 30), fill=(88, 100, 114))
    for x, y in ((3, 3), (27, 3), (3, 27), (27, 27)):
        d.rectangle((x, y, x + 1, y + 1), fill=(120, 134, 146))
    return b, d


GLUT = (255, 120, 60)
b, d = dunkle_platte(14)
ring(d, GLUT)
speichere(b, "block/schmiede_anschluss")
b, d = dunkle_platte(15)
d.rectangle((6, 2, 25, 3), fill=GLUT)
d.rectangle((6, 28, 25, 29), fill=GLUT)
speichere(b, "block/schmiede_front")
b, d = dunkle_platte(16)
d.line((6, 16, 25, 16), fill=(88, 100, 114))
speichere(b, "block/dunkel")
# Leitstand: Pult mit Tasten, Bildschirm mit Balken
b, d = bild((34, 42, 52), 17, 2)
zufall = random.Random(3)
for y in range(4, 28, 5):
    for x in range(3, 28, 5):
        d.rectangle((x, y, x + 3, y + 2), fill=zufall.choice([(96, 110, 122), (96, 110, 122), (70, 82, 94), TUERKIS, (90, 210, 120), (240, 200, 80)]))
speichere(b, "block/pult")
b, d = bild((14, 22, 29), 18, 1)
d.rectangle((0, 0, 31, 31), outline=(96, 110, 122))
d.rectangle((3, 3, 28, 5), fill=(38, 120, 120))
for i, h in enumerate((9, 14, 6, 17, 11, 15, 8)):
    d.rectangle((3 + i * 2, 28 - h, 3 + i * 2, 28), fill=TUERKIS if i % 3 else ORANGE)
for i, f in enumerate(((90, 210, 120), (90, 210, 120), (240, 150, 60), (90, 210, 120), (90, 210, 120))):
    d.rectangle((19, 9 + i * 4, 20, 10 + i * 4), fill=f)
    d.line((22, 10 + i * 4, 28, 10 + i * 4), fill=(110, 130, 142))
speichere(b, "block/bildschirm")
# Magnet: Kupferspulen außen, leuchtende Bahn oben
b, d = bild((196, 116, 74), 19, 6)
for y in range(0, 32, 4):
    d.line((0, y, 31, y), fill=(128, 70, 44))
    d.line((0, y + 1, 31, y + 1), fill=(232, 160, 116))
for x in (0, 13, 28):
    d.rectangle((x, 0, x + 3 + (x == 13) * 2, 31), fill=(70, 82, 94))
speichere(b, "block/spule")
b, d = dunkle_platte(20)
d.rectangle((9, 9, 22, 22), fill=(18, 26, 34))
d.rectangle((12, 12, 19, 19), fill=(190, 250, 250))
d.rectangle((11, 11, 20, 20), outline=TUERKIS)
speichere(b, "block/bahn")
b, d = dunkle_platte(21)
d.ellipse((6, 6, 25, 25), fill=(20, 28, 36))
d.ellipse((8, 8, 23, 23), outline=(255, 226, 122))
d.ellipse((12, 12, 19, 19), fill=(255, 246, 216))
speichere(b, "block/kern_oben")


def gegenstand(name, zeichne):
    b = Image.new("RGBA", (16, 16))
    zeichne(ImageDraw.Draw(b), b)
    speichere(b, "item/" + name)


def barren(d, b):
    d.polygon([(1, 11), (4, 5), (14, 3), (14, 7), (11, 12), (2, 13)], fill=(92, 108, 120))
    d.polygon([(2, 10), (5, 6), (13, 4), (10, 9)], fill=(226, 236, 243))
    d.polygon([(2, 11), (10, 10), (10, 11), (3, 12)], fill=(176, 192, 204))
    d.polygon([(11, 10), (13, 6), (13, 7), (11, 11)], fill=(140, 156, 170))
    d.line((5, 7, 11, 5), fill=(250, 253, 255))


def haufen(farbe, glanz, seed):
    def zeichne(d, b):
        zufall = random.Random(seed)
        for y in range(4, 14):
            breite = (y - 2) * 0.62
            for x in range(16):
                if abs(x - 7.5) < breite:
                    h = zufall.choice((-26, -10, 0, 12, 24)) + (20 if x < 8 else -14)
                    f = glanz if zufall.random() < 0.16 else farbe
                    rand = abs(x - 7.5) > breite - 1 or y == 13
                    b.putpixel((x, y), tuple(max(0, min(255, int((c + h) * (0.62 if rand else 1)))) for c in f) + (255,))
    return zeichne


def karte(d, b):
    d.rectangle((2, 1, 13, 14), fill=(96, 110, 122))
    d.rectangle((3, 2, 12, 13), fill=(229, 236, 240))
    for y in (4, 8):
        d.line([(5, y + 3), (7, y), (8, y), (10, y + 3)], fill=TUERKIS, width=1)
        d.line([(5, y + 4), (7, y + 1), (8, y + 1), (10, y + 4)], fill=(20, 130, 124), width=1)
    for x in (4, 6, 8, 10):
        d.point((x, 13), fill=(240, 190, 70))


# ---------------- Proben: ein Feld wie an der Tafel
SYMBOLE = {e: e.capitalize() for e in KERNE}
GRUPPE = {"be": 1, "mg": 1, "k": 0, "b": 3, "he": 5, "ne": 5, "ar": 5, "nd": 6, "pu": 6}
FARBEN = [(232, 150, 42), (221, 187, 50), (75, 144, 218), (47, 174, 151), (128, 184, 42), (162, 79, 210), (224, 96, 122)]
for e in KERNE:
    farbe = FARBEN[GRUPPE.get(e, 2)]
    b = Image.new("RGBA", (32, 32))
    d = ImageDraw.Draw(b)
    d.rounded_rectangle((2, 2, 29, 29), 3, fill=tuple(c // 3 for c in farbe))
    d.rounded_rectangle((3, 3, 28, 28), 2, fill=tuple((c + 255 * 2) // 3 for c in farbe))
    d.rectangle((5, 5, 26, 26), fill=farbe)
    d.line((5, 5, 26, 5), fill=tuple((c + 255) // 2 for c in farbe))
    d.fontmode = "1"
    d.text((16, 16), SYMBOLE[e], font=ImageFont.load_default(15), fill=(255, 255, 255), anchor="mm", stroke_width=1, stroke_fill=tuple(c // 3 for c in farbe))
    speichere(b, "item/probe_" + e)
b = Image.new("RGBA", (32, 32))
d = ImageDraw.Draw(b)
d.rectangle((1, 6, 30, 25), fill=(26, 34, 43), outline=(96, 110, 122))
for x in range(18):
    for y in range(7):
        if x in (0, 17) or x < 2 and y > 0 or x > 11 and y in (1, 2) or 3 <= y <= 5:
            b.putpixel((7 + x, 9 + y), FARBEN[0 if x == 0 else 1 if x == 1 else 2 if x < 12 else 3 if x < 16 else 4 if x == 16 else 5] + (255,))
for x in range(2, 16):
    for y in (18, 20):
        b.putpixel((7 + x, y), FARBEN[6] + (255,))
speichere(b, "item/periodensystem")
b = Image.new("RGBA", (32, 32))
d = ImageDraw.Draw(b)
d.rectangle((1, 6, 30, 25), fill=(14, 22, 29), outline=TUERKIS)
d.rectangle((3, 8, 28, 10), fill=(36, 60, 70))
for i, h in enumerate((5, 9, 4, 11, 7, 10)):
    d.rectangle((3 + i * 2, 23 - h, 3 + i * 2, 23), fill=TUERKIS if i % 2 else ORANGE)
for i, f in enumerate(((90, 210, 120), (240, 150, 60), (90, 210, 120), (90, 210, 120))):
    d.rectangle((17, 12 + i * 3, 18, 13 + i * 3), fill=f)
    d.line((20, 13 + i * 3, 28, 13 + i * 3), fill=(150, 168, 180))
speichere(b, "item/anzeigewand")

gegenstand("aluminium", barren)
gegenstand("konzentrat", haufen((150, 140, 132), (232, 176, 96), 3))
gegenstand("reinkonzentrat", haufen((128, 150, 172), (196, 236, 250), 4))
gegenstand("kristallkonzentrat", haufen((70, 176, 178), (226, 255, 248), 5))
gegenstand("beschleuniger", karte)

# ---------------------------------------------------------------- Modelle


def kasten(von, bis, **seiten):
    alle = seiten.pop("alle", None)
    flaechen = {s: {"texture": "#" + alle} for s in ("north", "south", "east", "west", "up", "down")} if alle else {}
    flaechen.update({s: {"texture": "#" + t} for s, t in seiten.items()})
    for s, f in flaechen.items():
        achse, wert = {"west": (0, 0), "east": (0, 16), "down": (1, 0), "up": (1, 16), "north": (2, 0), "south": (2, 16)}[s]
        if (von if wert == 0 else bis)[achse] == wert:
            f["cullface"] = s
    return {"from": von, "to": bis, "faces": flaechen}


def modell(name, texturen, teile, **mehr):
    schreibe(A / f"models/block/{name}.json", {"parent": "minecraft:block/block", **mehr,
             "textures": {k: v if ":" in v else "atomwerk:block/" + v for k, v in texturen.items()}, "elements": teile})


def mit_fenster(name, front):
    modell(name, dict(particle="wand", w="wand", o="luefter", u="boden", f=front, h="hohl", r="anschluss_aus", l="anschluss_ein"), [
        kasten([0, 0, 6], [16, 16, 16], south="w", east="l", west="r", up="o", down="u", north="h"),
        kasten([0, 0, 0], [16, 4, 6], north="f", up="h", down="u", east="l", west="r"),
        kasten([0, 12, 0], [16, 16, 6], north="f", down="h", up="o", east="l", west="r"),
        kasten([0, 4, 0], [3, 12, 6], north="f", east="h", west="r"),
        kasten([13, 4, 0], [16, 12, 6], north="f", west="h", east="l")])


mit_fenster("spalter", "spalter_front")
m = json.loads((A / "models/block/spalter.json").read_text())
m["textures"].update(f="atomwerk:block/fuegekammer_front", r="atomwerk:block/anschluss", l="atomwerk:block/anschluss", w="atomwerk:block/anschluss", o="atomwerk:block/anschluss",
                     u="atomwerk:block/auslass")
schreibe(A / "models/block/fuegekammer.json", m)
m["textures"].update(f="atomwerk:block/schmiede_front", h="atomwerk:block/hohl", particle="atomwerk:block/dunkel", **{k: "atomwerk:block/schmiede_anschluss" for k in "rlwo"})
schreibe(A / "models/block/kernschmiede.json", m)
for w in WAENDE:
    schreibe(A / f"models/block/{w}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "atomwerk:block/tafel"}})
schraeg = {"origin": [8, 10, 11], "axis": "x", "angle": -22.5}
modell("leitstand", dict(particle="dunkel", d="dunkel", p="pult", b="bildschirm", w="wand"), [
    kasten([1, 0, 4], [15, 8, 15], alle="d"), kasten([0, 8, 1], [16, 10, 16], north="w", south="w", east="w", west="w", down="w", up="p"),
    {**kasten([1, 9.5, 11], [15, 19, 12.5], alle="d", north="b"), "rotation": schraeg}])
modell("magnet", dict(particle="dunkel", s="spule", b="bahn", u="dunkel"), [
    kasten([0, 0, 0], [16, 3, 16], alle="u"), kasten([1, 3, 1], [15, 8, 15], north="s", south="s", east="s", west="s"), kasten([0, 8, 0], [16, 10, 16], alle="u", up="b")])
modell("urknall", dict(particle="dunkel", d="dunkel", k="kern_oben", s="spule", a="schmiede_anschluss"), [
    kasten([0, 0, 0], [16, 4, 16], alle="d"), kasten([2, 4, 2], [14, 12, 14], north="s", south="s", east="s", west="s"), kasten([0, 12, 0], [16, 16, 16], alle="d", up="k")])
modell("faenger", dict(particle="wand", s="faenger_seite", o="anschluss", u="auslass"), [
    kasten([0, 3, 0], [16, 16, 16], north="s", south="s", east="s", west="s", up="o", down="u"),
    kasten([3, 0, 3], [13, 3, 13], north="u", south="u", east="u", west="u", down="u")])
modell("luftsammler", dict(particle="wand", s="luft_seite", o="luefter", u="boden"), [
    kasten([0, 0, 0], [16, 13, 16], north="s", south="s", east="s", west="s", up="o", down="u"),
    kasten([3, 13, 3], [13, 16, 13], north="s", south="s", east="s", west="s", up="o")])
modell("solepumpe", dict(particle="wand", s="sole_seite", o="anschluss", u="auslass"), [
    kasten([0, 3, 0], [16, 16, 16], north="s", south="s", east="s", west="s", up="o", down="u"),
    kasten([5, 0, 5], [11, 3, 11], north="u", south="u", east="u", west="u", down="u")])
modell("handspalter", dict(particle="minecraft:block/smooth_stone", s="minecraft:block/smooth_stone", k="minecraft:block/cut_copper", t="minecraft:block/stripped_oak_log"), [
    kasten([1, 0, 1], [15, 3, 15], alle="s"), kasten([3, 3, 3], [13, 8, 13], north="t", south="t", east="t", west="t"),
    kasten([1, 8, 1], [15, 11, 15], alle="s"), kasten([4, 11, 4], [12, 12, 12], north="k", south="k", east="k", west="k", up="k")])
modell("rohr_arm", dict(particle="glas", g="glas", m="muffe"), [
    kasten([5, 5, 0], [11, 11, 5], east="g", west="g", up="g", down="g"),
    *[kasten(v, b2, alle="m") for v, b2 in (([4, 4, 0], [12, 5, 1]), ([4, 11, 0], [12, 12, 1]), ([4, 5, 0], [5, 11, 1]), ([11, 5, 0], [12, 11, 1]))]],
       render_type="minecraft:translucent", ambientocclusion=False)
modell("rohr_deckel", dict(particle="glas", g="glas"), [{"from": [5, 5, 5], "to": [11, 11, 11], "faces": {"north": {"texture": "#g"}}}],
       render_type="minecraft:translucent", ambientocclusion=False)
arme = json.loads((A / "models/block/rohr_arm.json").read_text())["elements"]
zurueck = [{"from": [e["from"][0], e["from"][1], 16 - e["to"][2]], "to": [e["to"][0], e["to"][1], 16 - e["from"][2]],
            "faces": {s: {"texture": f["texture"]} for s, f in e["faces"].items()}} for e in arme]
modell("rohr_gerade", dict(particle="glas", g="glas", m="muffe"),
       [*arme, *zurueck, kasten([5, 5, 5], [11, 11, 11], east="g", west="g", up="g", down="g")], render_type="minecraft:translucent")

DREHUNG = {"north": {}, "east": {"y": 90}, "south": {"y": 180}, "west": {"y": 270}, "up": {"x": 270}, "down": {"x": 90}}
schreibe(A / "blockstates/atomrohr.json", {"multipart": [
    {"when": {s: wert}, "apply": {"model": "atomwerk:block/" + teil, **DREHUNG[s]}} for s in DREHUNG for wert, teil in (("true", "rohr_arm"), ("false", "rohr_deckel"))]})
for m in MASCHINEN:
    schreibe(A / f"blockstates/{m}.json", {"variants": {f"facing={s}": {"model": f"atomwerk:block/{m}", **DREHUNG[s]} for s in ("north", "east", "south", "west")}})
    schreibe(A / f"models/item/{m}.json", {"parent": f"atomwerk:block/{m}"})
for w in WAENDE:
    schreibe(A / f"blockstates/{w}.json", {"multipart": [{"apply": {"model": f"atomwerk:block/{w}"}}]})
schreibe(A / "blockstates/magnet.json", {"variants": {"": {"model": "atomwerk:block/magnet"}}})
schreibe(A / "models/item/magnet.json", {"parent": "atomwerk:block/magnet"})
schreibe(A / "models/item/atomrohr.json", {"parent": "atomwerk:block/rohr_gerade"})
for i in ("aluminium", "konzentrat", "reinkonzentrat", "kristallkonzentrat", "beschleuniger", *WAENDE, *("probe_" + e for e in KERNE)):
    schreibe(A / f"models/item/{i}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"atomwerk:item/{i}"}})

# ---------------------------------------------------------------- Texte

NAMEN = {
    "itemGroup.atomwerk": ("Atomwerk", "Atomwerk"),
    "block.atomwerk.handspalter": ("Handspalter", "Hand Splitter"), "block.atomwerk.spalter": ("Atomspalter", "Atom Splitter"),
    "block.atomwerk.atomrohr": ("Atomrohr", "Atom Tube"), "block.atomwerk.faenger": ("Atomfänger", "Atom Catcher"),
    "block.atomwerk.fuegekammer": ("Fügekammer", "Fusing Chamber"), "block.atomwerk.luftsammler": ("Luftsammler", "Air Collector"),
    "block.atomwerk.solepumpe": ("Solepumpe", "Brine Pump"),
    "item.atomwerk.aluminium": ("Aluminiumbarren", "Aluminium Ingot"), "item.atomwerk.konzentrat": ("Gesteinskonzentrat", "Rock Concentrate"),
    "item.atomwerk.reinkonzentrat": ("Reinkonzentrat", "Pure Concentrate"), "item.atomwerk.kristallkonzentrat": ("Kristallkonzentrat", "Crystal Concentrate"),
    "item.atomwerk.beschleuniger": ("Beschleuniger", "Accelerator"),
    "tooltip.atomwerk.handspalter": ("Leere Hand wählt das Element. Mit Bruchstein in der Hand klicken und halten.", "Empty hand picks the element. Hold cobblestone and keep clicking."),
    "tooltip.atomwerk.spalter": ("Gestein hinein, rechts kommen die Atome heraus. Links läuft zurück, was niemand braucht.", "Rock goes in, atoms leave on the right. What nobody needs returns on the left."),
    "tooltip.atomwerk.faenger": ("Sitzt im Ring und holt ein Element heraus. Gibt nach unten aus.", "Sits in the ring and takes out one element. Outputs downwards."),
    "tooltip.atomwerk.fuegekammer": ("Nimmt Atome aus dem Ring und baut daraus Stoffe nach Formel. Gibt nach unten aus.", "Takes atoms from the ring and builds goods by formula. Outputs downwards."),
    "tooltip.atomwerk.luftsammler": ("Gibt Stickstoff, Sauerstoff und Wasserstoff in den Ring, wenn sie gebraucht werden.", "Feeds nitrogen, oxygen and hydrogen into the ring when needed."),
    "tooltip.atomwerk.solepumpe": ("Steht auf Wasser. Gibt Wasserstoff, Natrium, Chlor, Lithium und Fluor in den Ring, wenn sie gebraucht werden.",
                                   "Stands on water. Feeds hydrogen, sodium, chlorine, lithium and fluorine into the ring when needed."),
    "message.atomwerk.shut": ("Seite geschlossen", "Side closed"), "message.atomwerk.open": ("Seite offen", "Side open"),
    "message.atomwerk.hand_set": ("Eingestellt: %s, ergibt %s", "Set to %s, yields %s"), "message.atomwerk.hand": ("%s: %s von %s", "%s: %s of %s"),
    "status.atomwerk.runs": ("Läuft", "Running"), "status.atomwerk.no_ring": ("Kein Atomrohr angeschlossen", "No atom tube connected"),
    "status.atomwerk.open_ring": ("Ring ist voll und offen: Rohr links am Spalter schließen", "Ring is full and open: connect the tube to the left side"),
    "status.atomwerk.ring_small": ("Ring zu klein: mehr Rohre bauen", "Ring too small: add more tubes"), "status.atomwerk.no_input": ("Kein Gestein", "No rock"),
    "status.atomwerk.no_power": ("Zu wenig Strom", "Not enough power"), "status.atomwerk.nobody": ("Pause: Gerade braucht niemand etwas", "Paused: nothing is needed right now"),
    "status.atomwerk.full": ("Ausgabe voll", "Output full"), "status.atomwerk.limit": ("Vorrat erreicht", "Stock limit reached"),
    "status.atomwerk.no_choice": ("Noch nichts ausgewählt", "Nothing selected yet"), "status.atomwerk.waits": ("Wartet auf Atome", "Waiting for atoms"),
    "status.atomwerk.no_water": ("Braucht Wasser darunter", "Needs water below"),
    "gui.atomwerk.ring": ("Im Ring", "In the ring"), "gui.atomwerk.recycle": ("Teilt Überschuss neu auf", "Re-splitting surplus"),
    "gui.atomwerk.wanted": ("Wird gefangen", "Being caught"), "gui.atomwerk.returns": ("Läuft zurück", "Returns"), "gui.atomwerk.power": ("%s / %s FE, braucht %s FE/t", "%s / %s FE, uses %s FE/t"),
    "gui.atomwerk.limit": ("Halt bei", "Stop at"), "gui.atomwerk.limit.none": ("nie", "never"), "gui.atomwerk.stored": ("Vorrat: %s", "In stock: %s"),
    "gui.atomwerk.no_container": ("Kein Behälter darunter", "No container below"), "gui.atomwerk.speed": ("Beschleuniger: bis zu 8", "Accelerators: up to 8"),
    "gui.atomwerk.choose": ("Element wählen", "Choose an element"), "gui.atomwerk.choose_fuse": ("Stoff wählen", "Choose a product"),
    "gui.atomwerk.amount": ("%s von %s", "%s of %s"), "gui.atomwerk.limit.hint": ("Zählt, was im Behälter darunter oder im ME-Netz liegt", "Counts the container below or the ME network"),
    "jei.atomwerk.spalten": ("Atome spalten", "Splitting"), "jei.atomwerk.fangen": ("Atome fangen", "Catching"), "jei.atomwerk.fuegen": ("Atome fügen", "Fusing"),
    "jei.atomwerk.hand": ("Handspalter: %s Bruchsteine", "Hand Splitter: %s cobblestone"), "jei.atomwerk.element": ("Element %s, Ordnungszahl %s", "Element %s, atomic number %s"),
    "jei.atomwerk.air": ("Aus der Luft", "From the air"), "jei.atomwerk.brine": ("Aus Wasser", "From water"),
    "block.atomwerk.kernschmiede": ("Kernschmiede", "Core Forge"), "block.atomwerk.leitstand": ("Leitstand", "Control Desk"), "block.atomwerk.urknall": ("Urknall-Kern", "Big Bang Core"),
    "block.atomwerk.periodensystem": ("Periodensystem", "Periodic Table"), "block.atomwerk.anzeigewand": ("Anzeigewand", "Status Wall"), "block.atomwerk.magnet": ("Supermagnet", "Supermagnet"),
    "item.atomwerk.probe": ("Probe: %s", "Sample: %s"),
    "tooltip.atomwerk.kernschmiede": ("Verschmilzt Atomkerne zu Elementen, die in keinem Gestein stecken. Nimmt Atome aus dem Ring, gibt nach unten aus.",
                                      "Fuses atomic nuclei into elements found in no rock. Takes atoms from the ring, outputs downwards."),
    "tooltip.atomwerk.leitstand": ("Zeigt alle Atom-Maschinen und schaltet sie aus der Ferne. Braucht keine Kabel.", "Shows every atom machine and switches it remotely. Needs no cables."),
    "tooltip.atomwerk.urknall": ("Das große Ziel. Setz den Kern frei hin, der Kreis aus Supermagneten ist 13 Blöcke breit.", "The big goal. Place the core in the open, the circle of supermagnets is 13 blocks wide."),
    "tooltip.atomwerk.periodensystem": ("Jedes Element leuchtet auf, sobald es einmal da war, und gibt einen dauerhaften Bonus. Atomrohr unten in der Mitte von hinten, unten oder der Seite anschließen.",
                                        "Every element lights up once it has been delivered and grants a permanent bonus. Connect an atom tube to the bottom centre from behind or below."),
    "tooltip.atomwerk.anzeigewand": ("Zeigt groß, was im Ring ist und welche Maschine steht.", "Shows in large what is in the ring and which machine has stopped."),
    "tooltip.atomwerk.wall": ("Ein Gegenstand, ganze Wand: %s breit, %s hoch.", "One item, whole wall: %s wide, %s high."),
    "tooltip.atomwerk.probe": ("Am Periodensystem: %s", "On the periodic table: %s"),
    "tooltip.atomwerk.magnet": ("%s Stück bilden den Kreis um den Urknall-Kern. Klick damit auf den Kern, dann setzen sie sich von selbst.", "%s of them form the circle around the Big Bang Core. Use them on the core to place them automatically."),
    "message.atomwerk.no_room": ("Die Wand braucht %s x %s freie Blöcke. Im Weg: %s, %s, %s", "The wall needs %s x %s free blocks. In the way: %s, %s, %s"),
    "message.atomwerk.lit": ("%s leuchtet: %s (%s von %s)", "%s lights up: %s (%s of %s)"),
    "message.atomwerk.magnets": ("Supermagnete: %s von %s", "Supermagnets: %s of %s"), "message.atomwerk.blocked": ("Hier ist etwas im Weg: %s, %s, %s", "Something is in the way: %s, %s, %s"),
    "message.atomwerk.countdown": ("Urknall in %s", "Big Bang in %s"), "message.atomwerk.born": ("Ein neues Universum ist da", "A new universe is born"),
    "status.atomwerk.off": ("Ausgeschaltet", "Switched off"),
    "gui.atomwerk.control": ("Leitzentrale", "Control Centre"), "gui.atomwerk.control.empty": ("Noch keine Maschinen", "No machines yet"),
    "gui.atomwerk.control.fine": ("Alles in Ordnung, %s Maschinen", "All fine, %s machines"), "gui.atomwerk.control.stands": ("%s von %s Maschinen stehen", "%s of %s machines stopped"),
    "gui.atomwerk.control.all_on": ("Alle an", "All on"), "gui.atomwerk.control.all_off": ("Alle aus", "All off"), "gui.atomwerk.control.on": ("An", "On"), "gui.atomwerk.control.off": ("Aus", "Off"),
    "gui.atomwerk.control.toggle": ("Klick schaltet um", "Click to switch"), "gui.atomwerk.control.use": ("Strom: %s FE/t", "Power: %s FE/t"),
    "gui.atomwerk.control.table": ("Elemente: %s/%s", "Elements: %s/%s"), "gui.atomwerk.control.place": ("Steht bei %s, %s, %s", "Located at %s, %s, %s"),
    "gui.atomwerk.control.show": ("Klick zeigt sie dir durch alle Wände", "Click to see it through walls"), "gui.atomwerk.control.elsewhere": ("In einer anderen Welt: %s", "In another dimension: %s"),
    "gui.atomwerk.table.count": ("%s von %s leuchten", "%s of %s lit"), "gui.atomwerk.table.forge": ("Kommt aus der Kernschmiede. Probe hier anklicken oder einlegen.", "Made in the Core Forge. Use the sample on the wall."),
    "gui.atomwerk.table.ring": ("Kommt aus dem Atomrohr: %s von %s", "Comes through the atom tube: %s of %s"), "gui.atomwerk.table.sum": ("Deine Boni", "Your bonuses"),
    "gui.atomwerk.core.magnets": ("Supermagnete im Kreis: %s von %s", "Supermagnets in the circle: %s of %s"),
    "gui.atomwerk.core.magnets.hint": ("Klick mit Supermagneten auf den Kern, dann setzen sie sich von selbst", "Use supermagnets on the core to place them automatically"),
    "gui.atomwerk.core.table": ("Periodensystem: %s von %s leuchten", "Periodic table: %s of %s lit"), "gui.atomwerk.core.energy": ("Strom: %s von %s FE", "Power: %s of %s FE"),
    "gui.atomwerk.core.atoms": ("Atome aus dem Ring", "Atoms from the ring"), "gui.atomwerk.core.samples": ("Proben aus der Kernschmiede", "Samples from the Core Forge"),
    "gui.atomwerk.core.there": ("Ist drin", "Inserted"), "gui.atomwerk.core.insert": ("Fehlt noch: auf den Kern klicken oder einlegen", "Missing: use it on the core or pipe it in"),
    "gui.atomwerk.core.ignite": ("Zünden", "Ignite"), "gui.atomwerk.core.running": ("Läuft", "Running"), "gui.atomwerk.core.not_yet": ("Erst muss alles oben grün sein", "Everything above must be green first"),
    "gui.atomwerk.core.born1": ("Du hast ein Universum gebaut.", "You have built a universe."),
    "gui.atomwerk.core.born2": ("Häng den Kern an einen Ring: Er liefert jedes Element, das dort gebraucht wird, so viel du willst.", "Connect the core to a ring: it delivers every element needed there, as much as you like."),
    "gui.atomwerk.core.born3": ("An jeder Seite gibt er bis zu 2 Millionen FE je Tick ab. Ein Flux Stecker daneben genügt.", "Each side gives up to 2 million FE per tick. One Flux Plug next to it is enough."),
    "gui.atomwerk.core.born4": ("Du darfst ihn abbauen und woanders neu hinstellen. Er braucht dort nur wieder den Kreis aus Supermagneten.", "You may move it anywhere. It only needs its circle of supermagnets again."),
    "bonus.atomwerk.tempo": ("Maschinentempo +%s %%", "Machine speed +%s%%"), "bonus.atomwerk.sparen": ("Stromverbrauch -%s %%", "Power use -%s%%"), "bonus.atomwerk.ausbeute": ("Ausbeute +%s %%", "Yield +%s%%"),
    "bonus.atomwerk.laufen": ("Lauftempo +%s %%", "Walking speed +%s%%"), "bonus.atomwerk.leben": ("Herzen +%s", "Hearts +%s"), "bonus.atomwerk.abbau": ("Abbautempo +%s %%", "Mining speed +%s%%"),
    "bonus.atomwerk.fall": ("Sturzhöhe +%s Blöcke", "Safe fall +%s blocks"), "bonus.atomwerk.reichweite": ("Reichweite +%s", "Reach +%s"), "bonus.atomwerk.atem": ("Luft unter Wasser +%s", "Air under water +%s"),
    "jei.atomwerk.schmieden": ("Kerne verschmelzen", "Fusing Nuclei"),
    "config.jade.plugin_atomwerk.status": ("Atomwerk: Status", "Atomwerk: status"),
}
ELEMENTE = dict(h=("Wasserstoff", "Hydrogen"), li=("Lithium", "Lithium"), c=("Kohlenstoff", "Carbon"), n=("Stickstoff", "Nitrogen"), o=("Sauerstoff", "Oxygen"), f=("Fluor", "Fluorine"),
                na=("Natrium", "Sodium"), al=("Aluminium", "Aluminium"), si=("Silizium", "Silicon"), p=("Phosphor", "Phosphorus"), s=("Schwefel", "Sulfur"), cl=("Chlor", "Chlorine"),
                ca=("Kalzium", "Calcium"), fe=("Eisen", "Iron"), cu=("Kupfer", "Copper"), sn=("Zinn", "Tin"), os=("Osmium", "Osmium"), au=("Gold", "Gold"), pb=("Blei", "Lead"),
                u=("Uran", "Uranium"), yl=("Yellorium", "Yellorium"),
                he=("Helium", "Helium"), be=("Beryllium", "Beryllium"), b=("Bor", "Boron"), ne=("Neon", "Neon"), mg=("Magnesium", "Magnesium"), ar=("Argon", "Argon"), k=("Kalium", "Potassium"),
                ti=("Titan", "Titanium"), cr=("Chrom", "Chromium"), mn=("Mangan", "Manganese"), co=("Kobalt", "Cobalt"), ni=("Nickel", "Nickel"), zn=("Zink", "Zinc"), mo=("Molybdän", "Molybdenum"),
                ag=("Silber", "Silver"), nd=("Neodym", "Neodymium"), w=("Wolfram", "Tungsten"), ir=("Iridium", "Iridium"), pt=("Platin", "Platinum"), pu=("Plutonium", "Plutonium"))
for e, namen in ELEMENTE.items():
    NAMEN["element.atomwerk." + e] = namen
for i, sprache in enumerate(("de_de", "en_us")):
    schreibe(A / f"lang/{sprache}.json", {k: v[i] for k, v in NAMEN.items()})
print("fertig:", sum(1 for _ in WURZEL.rglob("*.json")), "Dateien")

# ---------------------------------------------------------------- leerer Raum für die GameTests
import gzip
import struct


def nbt(art, wert):
    if art == 3:
        return struct.pack(">i", wert)
    if art == 8:
        return struct.pack(">H", len(wert)) + wert.encode()
    if art == 9:
        innen, werte = wert
        return struct.pack(">bi", innen, len(werte)) + b"".join(nbt(innen, w) for w in werte)
    return b"".join(struct.pack(">b", a) + nbt(8, n) + nbt(a, w) for n, a, w in wert) + b"\0"


for name, (breit, hoch, tief) in {"raum": (10, 6, 7), "halle": (21, 13, 21)}.items():
    felder = [[("pos", 9, (3, [x, 0, z])), ("state", 3, 0)] for x in range(breit) for z in range(tief)]
    raum = [("DataVersion", 3, 3955), ("size", 9, (3, [breit, hoch, tief])), ("palette", 9, (10, [[("Name", 8, "minecraft:smooth_stone")]])), ("blocks", 9, (10, felder)), ("entities", 9, (10, []))]
    pfad = D / f"atomwerk/structure/{name}.nbt"
    pfad.parent.mkdir(parents=True, exist_ok=True)
    pfad.write_bytes(gzip.compress(b"\x0a\0\0" + nbt(10, raum), mtime=0))
