"""Bunkerblöcke. id | art | licht | farbe | grundblock | deutsch | englisch"""
from .hallen import HALLEN
from .metalle import ALLE, VANILLA

TEXT = """
werkbeton | voll | 0 | #9A9A96 | | Werkbeton | Bunker Concrete
werkbeton_glatt | voll | 0 | #A6A6A2 | | Glatter Werkbeton | Smooth Bunker Concrete
werkbeton_ziegel | voll | 0 | #92928E | | Werkbetonziegel | Bunker Concrete Bricks
werkbeton_fliese | voll | 0 | #A0A09C | | Werkbetonfliese | Bunker Concrete Tiles
werkbeton_dunkel | voll | 0 | #55565A | | Dunkler Werkbeton | Dark Bunker Concrete
werkbeton_saeule | saeule | 0 | #9A9A96 | | Werkbetonsäule | Bunker Concrete Pillar
werkbeton_treppe | treppe | 0 | #9A9A96 | werkbeton | Werkbetontreppe | Bunker Concrete Stairs
werkbeton_stufe | stufe | 0 | #9A9A96 | werkbeton | Werkbetonstufe | Bunker Concrete Slab
werkbeton_ziegel_treppe | treppe | 0 | #92928E | werkbeton_ziegel | Werkbetonziegeltreppe | Bunker Concrete Brick Stairs
werkbeton_ziegel_stufe | stufe | 0 | #92928E | werkbeton_ziegel | Werkbetonziegelstufe | Bunker Concrete Brick Slab
werkbeton_dunkel_treppe | treppe | 0 | #55565A | werkbeton_dunkel | Dunkle Werkbetontreppe | Dark Bunker Concrete Stairs
werkbeton_dunkel_stufe | stufe | 0 | #55565A | werkbeton_dunkel | Dunkle Werkbetonstufe | Dark Bunker Concrete Slab
warnstreifen | voll | 0 | #E8B818 | | Warnstreifen gelb | Yellow Hazard Stripes
warnstreifen_rot | voll | 0 | #C83028 | | Warnstreifen rot | Red Hazard Stripes
stahlboden | voll | 0 | #6C7780 | | Stahlboden | Steel Floor
stahlboden_treppe | treppe | 0 | #6C7780 | stahlboden | Stahltreppe | Steel Stairs
stahlboden_stufe | stufe | 0 | #6C7780 | stahlboden | Stahlstufe | Steel Slab
riffelblech | voll | 0 | #868E94 | | Riffelblech | Tread Plate
gitterrost | gitter | 0 | #5E666C | | Gitterrost | Steel Grating
lueftungsgitter | gitter | 0 | #7C848A | | Lüftungsgitter | Vent Grille
stahltraeger | saeule | 0 | #7A3A30 | | Stahlträger | Steel Girder
stahlwand | voll | 0 | #727C84 | | Stahlwand | Steel Wall
rostblech | voll | 0 | #8C5434 | | Rostblech | Rusty Sheet Metal
wellblech | voll | 0 | #A2AAB0 | | Wellblech | Corrugated Metal
kabelschacht | voll | 0 | #4A4E54 | | Kabelschacht | Cable Duct
rohrwand | voll | 0 | #8A5A40 | | Rohrwand | Pipe Wall
bleiwand | voll | 0 | #5C6078 | | Bleiwand | Lead Wall
werkglas | glas | 0 | #B8D0D4 | | Werkglas | Bunker Glass
werkglas_gerahmt | glas | 0 | #7A8A90 | | Gerahmtes Werkglas | Framed Bunker Glass
reinraumglas | glas | 0 | #D0F0FA | | Reinraumglas | Cleanroom Glass
reinraumwand | voll | 0 | #ECF0F2 | | Reinraumwand | Cleanroom Wall
fliese_weiss | voll | 0 | #E6E6E0 | | Weiße Fliesen | White Tiles
fliese_schwarz | voll | 0 | #2C2C30 | | Schwarze Fliesen | Black Tiles
fliese_schach | voll | 0 | #8A8A88 | | Schachbrettfliesen | Checkered Tiles
gummiboden | voll | 0 | #38383C | | Gummiboden | Rubber Floor
wandpaneel | voll | 0 | #7A5A44 | | Wandpaneel | Wall Panel
akustikpaneel | voll | 0 | #5A5E6A | | Akustikpaneel | Acoustic Panel
schrottwand | voll | 0 | #7C6A58 | | Schrottwand | Scrap Wall
kristallblock | voll | 10 | #38C6B4 | | Tiefenkristallblock | Deep Crystal Block
"""
LEUCHTEN = {"zerlegen": ("Orange", "Orange"), "schmelzen": ("Rostrote", "Rust Red"), "mechanik": ("Gelbe", "Yellow"),
            "chemie": ("Violette", "Purple"), "leben": ("Grüne", "Green"), "baustoffe": ("Ziegelrote", "Brick Red"),
            "recycling": ("Türkise", "Teal"), "elektronik": ("Blaue", "Blue"), "hochtechnik": ("Lavendelfarbene", "Lavender")}


def alle():
    """Liste von (id, form, art, licht, farbe, von, de, en). form 'metallblock' steht für Vorratsblöcke."""
    out = []
    for z in TEXT.strip().splitlines():
        i, art, l, f, von, de, en = [t.strip() for t in z.split("|")]
        out.append((i, i, art, int(l), f, von or None, de, en))
    for h, (de, en) in LEUCHTEN.items():
        out.append((f"leuchte_{h}", "leuchte", "lampe", 15, HALLEN[h][1], None, f"{de} Bunkerleuchte", f"{en} Bunker Light"))
    for m, (_, de, en, f) in ALLE.items():
        if m not in VANILLA:
            out.append((f"block_{m}", "metallblock", "voll", 0, f, None, f"{de}block", f"Block of {en}"))
    return out
