"""Was es gibt und wie man es herstellt: Metalle, Mineralien, Bauteile und alle Rezepte.

Alles Weitere (Bilder, Texte, Dateien) leitet assets.py daraus ab.
"""

M = "stahlhimmel:"
STUFEN = {1: ("Dampf", "Steam"), 2: ("Niederspannung", "Low Voltage"), 3: ("Mittelspannung", "Medium Voltage"),
          4: ("Hochspannung", "High Voltage"), 5: ("Höchstspannung", "Extreme Voltage")}

# Ab welcher Stufe es eine Maschine gibt, und welche Maschinen die Rezepte einer anderen mit erledigen
STUFE_AB = {"centrifuge": 2, "magnet": 2, "roller": 2, "wire_drawer": 2, "assembler": 2, "acid_bath": 3, "electrolyzer": 3, "grand_crusher": 3, "acid_plant": 3, "electrolysis_hall": 3,
            "washing_plant": 3, "separation_hall": 3, "arc_furnace": 4, "processor_factory": 4, "circuit_factory": 4, "plate_works": 4, "wire_works": 4, "assembly_hall": 4,
            "world_machine": 5, "star_core": 5}
KANN = {"crusher": ["crusher", "grand_crusher"], "washer": ["washer", "washing_plant"], "centrifuge": ["centrifuge", "separation_hall"], "magnet": ["magnet", "separation_hall"],
        "acid_bath": ["acid_bath", "acid_plant"], "electrolyzer": ["electrolyzer", "electrolysis_hall"], "furnace": ["furnace", "arc_furnace"], "roller": ["roller", "plate_works"],
        "wire_drawer": ["wire_drawer", "wire_works"], "assembler": ["assembler", "assembly_hall"]}

# --- Metalle: Name, Farbe von dunkel nach hell, Stufe ------------------------

METALLE = {
    "iron": ("Eisen", "Iron", ["#4a4a4e", "#8a8a90", "#c4c4c8", "#ececee", "#ffffff"], 1),
    "copper": ("Kupfer", "Copper", ["#5e2a16", "#a4502c", "#e07b42", "#ffab78", "#ffe0c4"], 1),
    "tin": ("Zinn", "Tin", ["#3c4a5a", "#6f8398", "#a8bccc", "#d4e2ec", "#ffffff"], 1),
    "gold": ("Gold", "Gold", ["#6e4408", "#b87a14", "#ffc93a", "#ffe68a", "#fffbd0"], 2),
    "nickel": ("Nickel", "Nickel", ["#4c4a34", "#8a8460", "#c8c29a", "#e8e4c4", "#ffffee"], 3),
    "chromium": ("Chrom", "Chromium", ["#3c3a56", "#7a78a8", "#b4b4e0", "#dcdcf8", "#ffffff"], 3),
    "titanium": ("Titan", "Titanium", ["#3a2c58", "#6e58a0", "#a890d8", "#d4c4f4", "#f8f2ff"], 4),
    "tungsten": ("Wolfram", "Tungsten", ["#12181e", "#2c3a44", "#4e6470", "#82a0ac", "#c4dce4"], 4),
    "iridium": ("Iridium", "Iridium", ["#1c4a4c", "#4c9c98", "#a0e8dc", "#d8fff4", "#ffffff"], 5),
}
LEGIERUNGEN = {
    "bronze": ("Bronze", "Bronze", ["#4e2a0c", "#94581e", "#d08a3c", "#f0b86c", "#ffe4b0"]),
    "steel": ("Stahl", "Steel", ["#22262e", "#454c58", "#6e7888", "#9ca8b8", "#d4dce8"]),
    "stainless": ("Edelstahl", "Stainless Steel", ["#3a4650", "#74848e", "#b0c0c8", "#dce8ec", "#ffffff"]),
    "hardmetal": ("Hartmetall", "Hardmetal", ["#101014", "#2a2a34", "#4a4658", "#7c7490", "#bcb0d0"]),
}
VANILLA = {"iron", "copper", "gold"}
# Mineralien: Name, Farben, Stufe, was am Ende herauskommt, braucht AE2
MINERALIEN = {
    "coal": ("Kohle", "Coal", ["#0c0c10", "#1e1e24", "#34343c", "#54545e", "#8c8c98"], 1, "minecraft:coal"),
    "redstone": ("Redstone", "Redstone", ["#3c0404", "#7c0a0a", "#c81818", "#ff4a3a", "#ffa090"], 1, "minecraft:redstone"),
    "quartz": ("Quarz", "Quartz", ["#7a6a60", "#b8a898", "#e4dace", "#f8f2ea", "#ffffff"], 2, "minecraft:quartz"),
    "lapis": ("Lapis", "Lapis", ["#0c1c50", "#1c3c94", "#3464d0", "#6c98f0", "#c0d8ff"], 2, "minecraft:lapis_lazuli"),
    "certus": ("Certusquarz", "Certus Quartz", ["#3a5a78", "#6c98b8", "#a4d0e8", "#d4f0ff", "#ffffff"], 2, "ae2:certus_quartz_crystal"),
    "sulfur": ("Schwefel", "Sulfur", ["#5c5004", "#a8940c", "#ecd828", "#fff47c", "#fffcd0"], 2, M + "sulfur"),
    "salt": ("Salz", "Salt", ["#807a80", "#b8b0b8", "#e4dee4", "#f8f4f8", "#ffffff"], 2, M + "salt"),
    "glowstone": ("Leuchtstein", "Glowstone", ["#6c4a0c", "#b8882c", "#f4cc5c", "#ffec9c", "#ffffe0"], 2, "minecraft:glowstone_dust"),
    "diamond": ("Diamant", "Diamond", ["#0c4c4c", "#1c9490", "#44dcd0", "#9cfff0", "#e8fffc"], 2, "minecraft:diamond"),
    "emerald": ("Smaragd", "Emerald", ["#04401c", "#0c8840", "#24d068", "#80f8a8", "#e0ffe8"], 3, "minecraft:emerald"),
}
AE2 = {"certus"}
KETTE4 = ["nickel", "chromium", "titanium", "tungsten", "iridium"]

ERZTEILE = {"crushed": ("Gebrochenes %s", "Crushed %s"), "washed": ("Gewaschenes %s", "Washed %s"), "concentrate": ("%skonzentrat", "%s Concentrate"),
            "separated": ("Magnetisch getrenntes %s", "Separated %s"), "salt": ("%ssalz", "%s Salt"), "pure_salt": ("Reines %ssalz", "Pure %s Salt")}
FORMEN = {"dust": ("%sstaub", "%s Dust"), "ingot": ("%sbarren", "%s Ingot"), "plate": ("%splatte", "%s Plate"), "wire": ("%sdraht", "%s Wire"), "gear": ("%szahnrad", "%s Gear")}
DRAHT = ["copper", "tin", "gold", "nickel", "chromium", "titanium", "tungsten", "iridium"]
ZAHNRAD = ["iron", "bronze", "steel", "stainless", "titanium", "hardmetal"]


def teile(metall):
    """Welche Zwischenstufen ein Erz hat."""
    if metall in ("iron", "copper", "tin", "gold"):
        return ["crushed", "washed"]
    return {"nickel": ["crushed", "washed", "concentrate", "salt"], "chromium": ["crushed", "washed", "concentrate"],
            "titanium": ["crushed", "washed", "concentrate", "salt", "pure_salt"]}.get(metall, ["crushed", "washed", "concentrate", "separated", "salt", "pure_salt"])


def item(metall, form):
    """Kennung einer Form eines Metalls, bei Eisen, Kupfer und Gold die aus Minecraft."""
    if form == "raw":
        return f"minecraft:raw_{metall}" if metall in VANILLA else f"{M}raw_{metall}"
    if form == "ingot" and metall in VANILLA:
        return f"minecraft:{metall}_ingot"
    if form == "block" and metall in VANILLA:
        return f"minecraft:{metall}_block"
    if form in ("crushed", "washed", "separated", "raw"):
        return f"{M}{form}_{metall}"
    if form == "pure_salt":
        return f"{M}pure_{metall}_salt"
    return f"{M}{metall}_{form}"


SCHILD = {"ingot": "ingots", "dust": "dusts", "plate": "plates", "wire": "wires", "gear": "gears", "block": "storage_blocks", "raw": "raw_materials"}


def tag(metall, form):
    return f"#c:{SCHILD[form]}/{metall}"


# --- Einfache Gegenstände: Kennung -> (deutsch, englisch, Art, Farben) --------
GEGENSTAENDE = {}
BLOECKE = {}
ERKLAERT = {}


def neu(name, de, en, art, farben, selten="COMMON", hinweis=None, einzeln=False):
    GEGENSTAENDE[name] = (de, en, art, farben, selten, einzeln)
    if hinweis:
        ERKLAERT[name] = hinweis


for n, (de, en, f, stufe) in METALLE.items():
    if n not in VANILLA:
        neu(f"raw_{n}", f"Rohes {de}erz" if n != "chromium" else "Rohes Chromerz", f"Raw {en} Ore", "chunk", f)
    for t in teile(n):
        d, e = ERZTEILE[t]
        neu(item(n, t).split(":")[1], d % (de + "erz" if t in ("crushed", "washed", "separated") else de), e % (en + " Ore" if t in ("crushed", "washed", "separated") else en), t, f)
    for t in FORMEN:
        if t == "wire" and n not in DRAHT or t == "gear" and n not in ZAHNRAD or item(n, t).startswith("minecraft"):
            continue
        neu(f"{n}_{t}", FORMEN[t][0] % de, FORMEN[t][1] % en, t, f)
    if n not in VANILLA:
        BLOECKE[f"{n}_block"] = (f"{de}block", f"Block of {en}", f)
for n, (de, en, f) in LEGIERUNGEN.items():
    for t in ("dust", "ingot", "plate", "gear"):
        if t == "dust" or t == "gear" and n not in ZAHNRAD:
            continue
        neu(f"{n}_{t}", FORMEN[t][0] % de, FORMEN[t][1] % en, t, f)
    BLOECKE[f"{n}_block"] = (f"{de}block", f"Block of {en}", f)
for n, (de, en, f, stufe, ziel) in MINERALIEN.items():
    neu(f"{n}_chunk", f"{de}brocken", f"{en} Chunk", "chunk", f)
    neu(f"crushed_{n}", f"Gebrochener {de}brocken", f"Crushed {en} Chunk", "crushed", f)
neu("sulfur", "Schwefel", "Sulfur", "dust", MINERALIEN["sulfur"][2])
neu("salt", "Salz", "Salt", "dust", MINERALIEN["salt"][2])
neu("silicon", "Silizium", "Silicon", "plate", ["#1c1c28", "#3c3c54", "#606084", "#9090b8", "#d0d0f0"])
neu("plastic", "Kunststoff", "Plastic", "plate", ["#4c5458", "#8c989c", "#c8d4d8", "#e8f0f4", "#ffffff"], hinweis=("Entsteht im Säurewerk aus Gas und Kohle", "Made in the acid plant from gas and coal"))
neu("board", "Leere Platine", "Blank Board", "board", ["#0c3c20", "#147038", "#28a454", "#70dc90", "#e0b44c"])
STUFENFARBE = {1: ["#5e2a16", "#a4502c", "#e07b42", "#ffab78", "#ffe0c4"], 2: ["#6e4408", "#b87a14", "#ffc93a", "#ffe68a", "#fffbd0"],
               3: ["#0c4c4c", "#1c9490", "#44dcd0", "#9cfff0", "#e8fffc"], 4: ["#3a2c58", "#7e50c0", "#b884ff", "#dcc0ff", "#f8f2ff"],
               5: ["#5c0c30", "#b81c58", "#ff4c88", "#ffa0c0", "#fff0f4"]}
RARITAET = {1: "COMMON", 2: "COMMON", 3: "UNCOMMON", 4: "RARE", 5: "EPIC"}
for t in range(1, 6):
    s, se = STUFEN[t]
    neu(f"circuit_{t}", f"Schaltkreis Stufe {t}", f"Tier {t} Circuit", "circuit", STUFENFARBE[t], RARITAET[t], (f"Bauteil für {s}", f"Part for {se}"))
    neu(f"motor_{t}", f"Motor Stufe {t}", f"Tier {t} Motor", "motor", STUFENFARBE[t], RARITAET[t], (f"Bauteil für {s}", f"Part for {se}"))
    neu(f"casing_{t}", f"Maschinengehäuse Stufe {t}", f"Tier {t} Casing", "casing", STUFENFARBE[t], RARITAET[t], (f"Bauteil für {s}", f"Part for {se}"))
KOPF = {1: ("Eisen", "Iron", METALLE["iron"][2]), 2: ("Bronze", "Bronze", LEGIERUNGEN["bronze"][2]), 3: ("Stahl", "Steel", LEGIERUNGEN["steel"][2]),
        4: ("Edelstahl", "Stainless", LEGIERUNGEN["stainless"][2]), 5: ("Hartmetall", "Hardmetal", LEGIERUNGEN["hardmetal"][2])}
for t, (de, en, f) in KOPF.items():
    neu(f"drill_head_{t}", f"Bohrkopf aus {de}", f"{en} Drill Head", "head", f, RARITAET[t], ("Kommt in den Bohrturm und nutzt sich nicht ab. Bessere Köpfe holen tiefere Erze.", "Goes into the drill and never wears out. Better heads reach deeper ores."), True)
KERNE = {"furnace": ("Glutkern", "Ember Core", "#ffb14e"), "copper": ("Leiterkern", "Conductor Core", "#e07b42"), "power": ("Stromkern", "Power Core", "#ffd23f"),
         "acid": ("Säurekern", "Acid Core", "#8ade2e"), "circuit": ("Rechenkern", "Logic Core", "#4fe0b4"), "titanium": ("Titankern", "Titanium Core", "#a890d8"),
         "tungsten": ("Wolframkern", "Tungsten Core", "#6f8fa0"), "iridium": ("Iridiumkern", "Iridium Core", "#a0e8dc")}
for n, (de, en, f) in KERNE.items():
    neu(f"core_{n}", de, en, "core", f, "EPIC", ("Einer von acht Kernen für die Weltmaschine", "One of eight cores for the World Machine"), True)

neu("armor_segment", "Panzersegment", "Armor Segment", "casing", STUFENFARBE[5], "EPIC", ("Großbauteil für die Kerne der Weltmaschine", "Large part for the cores of the World Machine"))
neu("great_drive", "Großantrieb", "Great Drive", "motor", ["#5c3a04", "#c07c14", "#ffc94a", "#fff0a0", "#ffffff"], "EPIC", ("Großbauteil für die Kerne der Weltmaschine", "Large part for the cores of the World Machine"))
neu("mainframe", "Zentralrechner", "Mainframe", "board", ["#0c1c50", "#1c3c94", "#3464d0", "#6c98f0", "#e0b44c"], "EPIC", ("Großbauteil für die Kerne der Weltmaschine", "Large part for the cores of the World Machine"))
neu("flight_belt", "Fluggurt", "Flight Belt", "belt", STUFENFARBE[3], "RARE", ("Lass ihn im Inventar, dann kannst du fliegen: zweimal springen", "Keep it in your inventory and you can fly: jump twice"), True)
neu("world_shard", "Weltsplitter", "World Shard", "shard", ["#5c3a04", "#c07c14", "#ffc94a", "#fff0a0", "#ffffff"], "EPIC", ("Kommt aus der laufenden Weltmaschine. Wähl ihn dort im Menü", "Comes from the running World Machine. Pick it in its menu"))
neu("world_chip", "Weltchip", "World Chip", "circuit", ["#5c3a04", "#c07c14", "#ffc94a", "#fff0a0", "#ffffff"], "EPIC", ("Rechtsklick auf eine Maschine: Sie arbeitet für immer viermal so schnell, ohne mehr Strom", "Right-click a machine: it works four times as fast forever, without extra power"))
# Nur zum Bauen und Anschauen: Name -> (deutsch, englisch)
DEKO = {"belt": ("Förderband", "Conveyor Belt"), "chimney": ("Schornstein", "Chimney"), "grating": ("Gitterrost", "Grating"), "hazard": ("Warnstreifen", "Hazard Stripes"),
        "factory_brick": ("Fabrikziegel", "Factory Bricks"), "factory_floor": ("Hallenboden", "Hall Floor"), "factory_glass": ("Hallenfenster", "Hall Window"), "vent": ("Lüftung", "Vent"),
        "rusty_plate": ("Rostige Platte", "Rusty Plate"), "warning_lamp": ("Warnleuchte", "Warning Light"), "girder": ("Stahlträger", "Steel Girder")}

# --- Rezepte ------------------------------------------------------------------
REZEPTE = {}
WERK = {}


def mach(maschine, name, rein, raus, zeit, stufe, fluessig=(), heraus=(), werkzeug=None, ae2=False):
    """rein und raus: Listen aus (Kennung oder #Schild, Zahl); Flüssiges als (Kennung, mB)."""
    schluessel = f"{maschine}/{name}"
    assert schluessel not in REZEPTE, schluessel
    REZEPTE[schluessel] = dict(machine=maschine, items=list(rein), results=list(raus), time=zeit, tier=stufe, fluids=list(fluessig), fluid_results=list(heraus), tool=werkzeug,
                               ae2=ae2 or any(str(k).startswith("ae2:") for k, _ in list(rein) + list(raus)))


def f(name):
    return name if ":" in name else M + name


SCHWEFELSAEURE, SALZSAEURE, KOENIGSWASSER, SOLE, CHLOR, GAS = map(f, ("sulfuric_acid", "hydrochloric_acid", "aqua_regia", "brine", "chlorine", "gas"))
WASSER = "minecraft:water"

# Erze: kurzer und bester Weg
for n in METALLE:
    st = METALLE[n][3]
    mach("crusher", n, [(tag(n, "raw"), 1)], [(item(n, "crushed"), 1)], 100, st)
    mach("washer", n, [(item(n, "crushed"), 1)], [(item(n, "washed"), 2)], 120, st, [(WASSER, 250)])
    if n not in ("nickel", "chromium", "titanium", "tungsten", "iridium"):
        mach("centrifuge", n, [(item(n, "washed"), 2)], [(item(n, "dust"), 3)], 160, max(2, st))
        mach("furnace", f"{n}_crushed", [(item(n, "crushed"), 1)], [(item(n, "ingot"), 1)], 140, st)
        mach("furnace", f"{n}_washed", [(item(n, "washed"), 1)], [(item(n, "ingot"), 1)], 140, st)
    if n in ("titanium", "tungsten", "iridium"):
        mach("arc_furnace", n, [(tag(n, "dust"), 1)], [(item(n, "ingot"), 1)], 200, max(4, st))
    else:
        mach("furnace", f"{n}_dust", [(tag(n, "dust"), 1)], [(item(n, "ingot"), 1)], 120, st)
    # Barren wieder zu Staub, für Legierungen
    mach("crusher", f"{n}_ingot", [(tag(n, "ingot"), 1)], [(item(n, "dust"), 1)], 80, st)

NEBENGAS = [(GAS, 50)]
mach("acid_bath", "nickel_short", [(item("nickel", "crushed"), 1)], [(item("nickel", "dust"), 1)], 300, 3, [(SCHWEFELSAEURE, 250)], NEBENGAS)
mach("magnet", "nickel", [(item("nickel", "washed"), 2)], [(item("nickel", "concentrate"), 3)], 160, 3)
mach("acid_bath", "nickel", [(item("nickel", "concentrate"), 3)], [(item("nickel", "salt"), 4)], 300, 3, [(SCHWEFELSAEURE, 250)], NEBENGAS)
mach("electrolyzer", "nickel", [(item("nickel", "salt"), 1)], [(item("nickel", "dust"), 1)], 160, 3)

mach("acid_bath", "chromium_short", [(item("chromium", "crushed"), 1)], [(item("chromium", "dust"), 1)], 300, 3, [(SCHWEFELSAEURE, 250)], NEBENGAS)
mach("centrifuge", "chromium", [(item("chromium", "washed"), 2)], [(item("chromium", "concentrate"), 3)], 160, 3)
mach("acid_bath", "chromium", [(item("chromium", "concentrate"), 3)], [(item("chromium", "dust"), 4)], 300, 3, [(SCHWEFELSAEURE, 250)], NEBENGAS)

mach("acid_bath", "titanium_short", [(item("titanium", "crushed"), 1)], [(item("titanium", "salt"), 1)], 300, 4, [(SCHWEFELSAEURE, 500)], NEBENGAS)
mach("magnet", "titanium", [(item("titanium", "washed"), 2)], [(item("titanium", "concentrate"), 3)], 160, 4)
mach("acid_bath", "titanium", [(item("titanium", "concentrate"), 1)], [(item("titanium", "salt"), 1)], 200, 4, [(SCHWEFELSAEURE, 250)], NEBENGAS)
mach("centrifuge", "titanium", [(item("titanium", "salt"), 3)], [(item("titanium", "pure_salt"), 4)], 200, 4)
mach("electrolyzer", "titanium_short", [(item("titanium", "salt"), 1)], [(item("titanium", "dust"), 1)], 200, 4)
mach("electrolyzer", "titanium", [(item("titanium", "pure_salt"), 1)], [(item("titanium", "dust"), 1)], 160, 4)

for n, saeure, st in (("tungsten", SALZSAEURE, 4), ("iridium", KOENIGSWASSER, 5)):
    mach("acid_bath", f"{n}_short", [(item(n, "crushed"), 1)], [(item(n, "salt"), 1)], 400, st, [(saeure, 500)], NEBENGAS)
    mach("centrifuge", f"{n}_washed", [(item(n, "washed"), 2)], [(item(n, "concentrate"), 3)], 200, st)
    mach("magnet", n, [(item(n, "concentrate"), 3)], [(item(n, "separated"), 4)], 200, st)
    mach("acid_bath", n, [(item(n, "separated"), 4)], [(item(n, "salt"), 5)], 400, st, [(saeure, 500)], NEBENGAS)
    mach("centrifuge", f"{n}_salt", [(item(n, "salt"), 5)], [(item(n, "pure_salt"), 6)], 240, st)
    mach("electrolyzer", f"{n}_short", [(item(n, "salt"), 1)], [(item(n, "dust"), 1)], 240, st)
    mach("electrolyzer", n, [(item(n, "pure_salt"), 1)], [(item(n, "dust"), 1)], 200, st)

for n, (_, _, _, st, ziel) in MINERALIEN.items():
    zusatz = dict(ae2=n in AE2)
    mach("crusher", n, [(f(f"{n}_chunk"), 1)], [(f(f"crushed_{n}"), 1)], 100, st, **zusatz)
    if st < 3 and n != "diamond":  # Diamanten braucht AE2 schon früh, sie bleiben aber mühsam
        mach("washer", n, [(f(f"crushed_{n}"), 1)], [(ziel, 2)], 120, st, [(WASSER, 250)], **zusatz)
        mach("centrifuge", n, [(f(f"crushed_{n}"), 1)], [(ziel, 3)], 200, 2, **zusatz)
    else:
        mach("washer", n, [(f(f"crushed_{n}"), 1)], [(ziel, 1)], 160, st, [(WASSER, 500)], **zusatz)
        mach("centrifuge", n, [(f(f"crushed_{n}"), 1)], [(ziel, 2)], 240, st, **zusatz)
        mach("acid_bath", n, [(f(f"crushed_{n}"), 1)], [(ziel, 3)], 300, 4, [(SALZSAEURE, 250)], NEBENGAS, **zusatz)

# Stein, Sand und anderes, das man auf einer Insel nicht bekommt
mach("crusher", "gravel", [("#c:cobblestones/normal", 1)], [("minecraft:gravel", 1)], 60, 1)
mach("crusher", "sand", [("minecraft:gravel", 1)], [("minecraft:sand", 1)], 60, 1)
mach("washer", "flint", [("minecraft:gravel", 2)], [("minecraft:flint", 1), ("minecraft:clay_ball", 1)], 100, 1, [(WASSER, 250)])
mach("washer", "clay", [("minecraft:dirt", 1)], [("minecraft:clay_ball", 2)], 100, 1, [(WASSER, 250)])
mach("crusher", "bone", [("minecraft:bone", 1)], [("minecraft:bone_meal", 5)], 60, 1)
mach("crusher", "blaze", [("minecraft:blaze_rod", 1)], [("minecraft:blaze_powder", 4)], 80, 2)
mach("crusher", "wool", [("#minecraft:wool", 1)], [("minecraft:string", 4)], 60, 1)
mach("crusher", "netherrack", [("minecraft:magma_block", 1)], [("minecraft:netherrack", 4)], 80, 2)
# Ein Eimer Lava dauert so lange wie Kohle für gleich viel Strom, sonst wäre Kies der beste Brennstoff
mach("furnace", "lava", [("minecraft:gravel", 4)], [], 600, 1, heraus=[("minecraft:lava", 250)])
mach("furnace", "magma", [("minecraft:cobblestone", 4), ("minecraft:redstone", 1)], [("minecraft:magma_block", 1)], 200, 2)

# Legierungen
for form in ("dust", "ingot"):
    mach("furnace", f"bronze_{form}", [(tag("copper", form), 3), (tag("tin", form), 1)], [(item("bronze", "ingot"), 4)], 300, 1)
    mach("furnace", f"steel_{form}", [(tag("iron", form), 1), ("minecraft:coal", 2)], [(item("steel", "ingot"), 1)], 400, 2)
    mach("furnace", f"stainless_{form}", [(tag("steel", "ingot"), 4), (tag("chromium", form), 1), (tag("nickel", form), 1)], [(item("stainless", "ingot"), 6)], 600, 3)
    mach("arc_furnace", f"hardmetal_{form}", [(tag("tungsten", form), 2), (tag("nickel", form), 1), ("minecraft:coal", 4)], [(item("hardmetal", "ingot"), 3)], 600, 4)
mach("furnace", "silicon", [("minecraft:quartz", 1), ("minecraft:coal", 1)], [(f("silicon"), 2)], 240, 2)

# Walzen, Drähte, Zahnräder
STUFE_METALL = {**{n: v[3] for n, v in METALLE.items()}, "bronze": 1, "steel": 2, "stainless": 3, "hardmetal": 4}
for n, st in STUFE_METALL.items():
    mach("roller", n, [(tag(n, "ingot"), 1)], [(item(n, "plate"), 1)], 100, max(2, st))
    if n in METALLE:
        mach("plate_works", f"{n}_dust", [(tag(n, "dust"), 1)], [(item(n, "plate"), 1)], 160, max(4, st))
for n in DRAHT:
    st = STUFE_METALL[n]
    mach("wire_drawer", n, [(tag(n, "ingot"), 1)], [(item(n, "wire"), 2)], 100, max(2, st))
for n in ZAHNRAD:
    mach("assembler", f"{n}_gear", [(tag(n, "plate"), 3)], [(item(n, "gear"), 1)], 100, max(2, STUFE_METALL[n]))

# Flüssiges
mach("acid_plant", "sulfuric_acid", [(f("sulfur"), 1)], [], 200, 3, [(WASSER, 1000)], [(SCHWEFELSAEURE, 1000)])
mach("acid_plant", "brine", [(f("salt"), 2)], [], 120, 3, [(WASSER, 1000)], [(SOLE, 1000)])
mach("acid_plant", "hydrochloric_acid", [], [], 200, 3, [(CHLOR, 500), (GAS, 500)], [(SALZSAEURE, 1000)])
mach("acid_plant", "aqua_regia", [], [], 300, 4, [(SALZSAEURE, 750), (SCHWEFELSAEURE, 250)], [(KOENIGSWASSER, 1000)])
mach("acid_plant", "plastic", [("minecraft:coal", 1)], [(f("plastic"), 2)], 200, 3, [(GAS, 500)])
mach("electrolyzer", "brine", [], [], 200, 3, [(SOLE, 1000)], [(CHLOR, 500), (GAS, 500)])
mach("electrolyzer", "water", [], [], 200, 3, [(WASSER, 1000)], [(GAS, 500)])

# Bauteile. Regel: Teile der nächsten Stufe entstehen nur aus Stoffen der jetzigen.
B = lambda n, z=1: (f(n), z)
RED = "#c:dusts/redstone"
mach("assembler", "board", [("#minecraft:planks", 1), (tag("copper", "plate"), 1)], [B("board", 2)], 80, 2)
mach("assembler", "circuit_1", [B("board"), (tag("copper", "wire"), 2), (RED, 1)], [B("circuit_1", 2)], 100, 2)
mach("assembler", "circuit_2", [B("circuit_1"), (tag("tin", "wire"), 2), (RED, 2)], [B("circuit_2")], 120, 2)
mach("assembler", "circuit_3", [B("circuit_2", 3), (tag("gold", "wire"), 8), B("silicon", 4), ("minecraft:quartz", 2)], [B("circuit_3")], 200, 2)
mach("assembler", "circuit_4", [B("circuit_3", 3), (tag("nickel", "wire"), 16), B("silicon", 16), B("plastic", 8), ("minecraft:diamond", 2)], [B("circuit_4")], 300, 3, [(SALZSAEURE, 250)])
mach("assembler", "circuit_5", [B("circuit_4", 3), (tag("titanium", "wire"), 24), (tag("tungsten", "wire"), 24), B("plastic", 16), ("minecraft:emerald", 4)], [B("circuit_5")], 400, 4, [(KOENIGSWASSER, 250)])
mach("assembler", "motor_1", [(tag("iron", "plate"), 1), (tag("copper", "wire"), 2), (RED, 1)], [B("motor_1")], 100, 2)
mach("assembler", "motor_2", [B("motor_1"), (tag("bronze", "gear"), 1), (tag("copper", "wire"), 4)], [B("motor_2")], 120, 2)
mach("assembler", "motor_3", [B("motor_2", 2), (tag("steel", "gear"), 4), (tag("gold", "wire"), 8)], [B("motor_3")], 200, 2)
mach("assembler", "motor_4", [B("motor_3", 3), (tag("stainless", "gear"), 6), (tag("nickel", "wire"), 16)], [B("motor_4")], 300, 3)
mach("assembler", "motor_5", [B("motor_4", 3), (tag("hardmetal", "gear"), 6), (tag("titanium", "wire"), 32)], [B("motor_5")], 400, 4)
mach("assembler", "casing_2", [B("casing_1"), (tag("bronze", "plate"), 4)], [B("casing_2")], 120, 2)
mach("assembler", "casing_3", [B("casing_2"), (tag("steel", "plate"), 12), (tag("gold", "plate"), 2)], [B("casing_3")], 200, 2)
mach("assembler", "casing_4", [B("casing_3", 2), (tag("stainless", "plate"), 24), B("plastic", 8)], [B("casing_4")], 300, 3)
mach("assembler", "casing_5", [B("casing_4", 2), (tag("titanium", "plate"), 32), (tag("hardmetal", "plate"), 24)], [B("casing_5")], 400, 4)
mach("assembler", "drill_head_3", [B("drill_head_2"), (tag("steel", "plate"), 6), (tag("gold", "ingot"), 2)], [B("drill_head_3")], 300, 2)
mach("assembler", "drill_head_4", [B("drill_head_3"), (tag("stainless", "plate"), 6), ("minecraft:diamond", 4)], [B("drill_head_4")], 400, 3)
mach("assembler", "drill_head_5", [B("drill_head_4"), (tag("hardmetal", "plate"), 6), ("minecraft:emerald", 4)], [B("drill_head_5")], 600, 4)

# Schaltkreisfabrik: dieselben Schaltkreise mit weniger Zwischenschritten
mach("circuit_factory", "circuit_2", [B("board"), (tag("copper", "ingot"), 1), (tag("tin", "ingot"), 1), (RED, 2)], [B("circuit_2", 2)], 120, 4)
mach("circuit_factory", "circuit_3", [B("board"), (tag("gold", "ingot"), 3), B("silicon", 4), (RED, 4)], [B("circuit_3")], 160, 4)
mach("circuit_factory", "circuit_4", [B("board", 2), (tag("nickel", "ingot"), 6), (tag("gold", "ingot"), 4), B("silicon", 16), B("plastic", 6), ("minecraft:diamond", 1)], [B("circuit_4")], 240, 4, [(SALZSAEURE, 250)])
mach("circuit_factory", "circuit_5", [B("board", 4), (tag("titanium", "ingot"), 10), (tag("tungsten", "ingot"), 10), (tag("nickel", "ingot"), 8), B("silicon", 32), B("plastic", 16), ("minecraft:emerald", 2)], [B("circuit_5")], 320, 5, [(KOENIGSWASSER, 250)])

# Kabel
KABEL = {"power": {1: ["copper"], 2: ["copper", "tin"], 3: ["gold", "tin"], 4: ["nickel", "chromium"], 5: ["titanium", "tungsten"]}}
for t, metalle in KABEL["power"].items():
    mach("wire_drawer", f"power_cable_{t}", [(tag(m, "wire"), 2 if len(metalle) > 1 else 3) for m in metalle] + [("minecraft:clay_ball" if t < 4 else f("plastic"), 1)],
         [B(f"power_cable_{t}", 8)], 100, max(2, t - 1))
HUELLE = {1: "copper", 2: "bronze", 3: "steel", 4: "stainless", 5: "hardmetal"}
for t, metall in HUELLE.items():
    st = max(2, t - 1)
    mach("assembler", f"item_cable_{t}", [(tag(metall, "plate"), 2), ("minecraft:redstone", 2), (tag("copper", "ingot"), 1)], [B(f"item_cable_{t}", 8)], 100, st)
    mach("assembler", f"fluid_cable_{t}", [(tag(metall, "plate"), 2), ("#c:glass_blocks", 2), ("minecraft:lapis_lazuli", 1)], [B(f"fluid_cable_{t}", 8)], 100, st)

# Kerne der Weltmaschine. Jeder braucht dieselben drei Großbauteile und dazu Unmengen von dem, wofür er steht.
mach("assembly_hall", "armor_segment", [B("casing_5"), (tag("titanium", "block"), 8), (tag("stainless", "block"), 16), (tag("hardmetal", "block"), 4), (tag("iridium", "plate"), 12)], [B("armor_segment")], 600, 5)
mach("assembly_hall", "great_drive", [B("motor_5", 4), (tag("titanium", "gear"), 16), (tag("steel", "block"), 32), (tag("copper", "block"), 16)], [B("great_drive")], 600, 5)
mach("assembly_hall", "mainframe", [B("circuit_5", 8), B("circuit_4", 16), B("silicon", 64), (tag("gold", "block"), 8)], [B("mainframe")], 600, 5)
GROSS = [B("armor_segment", 16), B("great_drive", 8), B("mainframe", 8)]
mach("assembly_hall", "core_furnace", GROSS + [(tag("steel", "block"), 64), (tag("stainless", "block"), 64), ("minecraft:magma_block", 64), ("minecraft:coal_block", 64)], [B("core_furnace")], 1200, 5)
mach("assembly_hall", "core_copper", GROSS + [(tag("copper", "block"), 64), (tag("tin", "block"), 64), (tag("gold", "block"), 64), (tag("bronze", "block"), 64)], [B("core_copper")], 1200, 5)
mach("assembly_hall", "core_power", GROSS + [B("motor_5", 32), B("power_cable_5", 64), ("minecraft:redstone_block", 64), ("minecraft:glowstone", 64)], [B("core_power")], 1200, 5)
mach("assembly_hall", "core_acid", GROSS + [B("plastic", 64), (tag("chromium", "block"), 64), (tag("nickel", "block"), 64), B("sulfur", 64)], [B("core_acid")], 1200, 5, [(KOENIGSWASSER, 16000)])
mach("assembly_hall", "core_circuit", GROSS + [B("circuit_5", 64), B("circuit_4", 64), B("silicon", 64), ("minecraft:quartz_block", 64)], [B("core_circuit")], 1200, 5)
mach("assembly_hall", "core_titanium", GROSS + [(tag("titanium", "block"), 64), (tag("titanium", "gear"), 64), (tag("titanium", "wire"), 64), (tag("stainless", "block"), 64)], [B("core_titanium")], 1200, 5)
mach("assembly_hall", "core_tungsten", GROSS + [(tag("tungsten", "block"), 64), (tag("hardmetal", "block"), 64), (tag("tungsten", "wire"), 64), ("minecraft:diamond_block", 16)], [B("core_tungsten")], 1200, 5)
mach("assembly_hall", "core_iridium", GROSS + [(tag("iridium", "block"), 64), (tag("iridium", "plate"), 64), (tag("iridium", "wire"), 64), ("minecraft:emerald_block", 16), ("minecraft:netherite_ingot", 16)], [B("core_iridium")], 1200, 5)

# Nach dem Ende
mach("assembler", "world_chip", [B("world_shard", 4), B("circuit_5", 4), (tag("iridium", "plate"), 4)], [B("world_chip")], 600, 5)
mach("assembly_hall", "star_core", [B("world_shard", 32), B("casing_5", 4), (tag("hardmetal", "block"), 8), (tag("iridium", "block"), 4), ("minecraft:netherite_ingot", 4)], [B("star_core")], 2400, 5)
mach("assembler", "flight_belt", [B("motor_3", 4), B("circuit_3", 4), (tag("stainless", "plate"), 8), ("minecraft:string", 16), (tag("gold", "plate"), 4)], [B("flight_belt")], 600, 3)

# AE2: Prozessoren in Mengen, dazu das, was es auf einer Insel nicht gibt
SI = "#c:silicon"
mach("processor_factory", "logic", [("#c:ingots/gold", 1), (RED, 1), (SI, 1)], [("ae2:logic_processor", 1)], 80, 4)
mach("processor_factory", "calculation", [("ae2:certus_quartz_crystal", 1), (RED, 1), (SI, 1)], [("ae2:calculation_processor", 1)], 80, 4)
mach("processor_factory", "engineering", [("minecraft:diamond", 1), (RED, 1), (SI, 1)], [("ae2:engineering_processor", 1)], 80, 4)
mach("processor_factory", "fluix", [("ae2:certus_quartz_crystal", 1), ("minecraft:quartz", 1), ("minecraft:redstone", 1)], [("ae2:fluix_crystal", 2)], 80, 4)
mach("crusher", "sky_stone", [("ae2:sky_stone_block", 1)], [("ae2:sky_dust", 1)], 80, 2)
mach("crusher", "certus_dust", [("ae2:certus_quartz_crystal", 1)], [("ae2:certus_quartz_dust", 1)], 60, 2)
mach("crusher", "fluix_dust", [("ae2:fluix_crystal", 1)], [("ae2:fluix_dust", 1)], 60, 2)
for p in ("calculation", "engineering", "logic", "silicon"):
    stoff = {"calculation": "ae2:certus_quartz_crystal", "engineering": "minecraft:gold_ingot", "logic": "minecraft:redstone", "silicon": f("silicon")}[p]
    mach("assembler", f"{p}_press", [("#c:storage_blocks/iron", 1), (stoff, 4), ("ae2:sky_stone_block", 1)], [(f"ae2:{p}_processor_press" if p != "silicon" else "ae2:silicon_press", 1)], 300, 2)

# Rohstoffe: Bohrturm, Schrottplatz, Solebecken. Jeder Weg reicht bis zum Ende.
BOHREN = {1: [*["iron", "copper", "tin"], "coal", "redstone"], 2: ["gold", "quartz", "lapis", "certus", "sulfur", "salt", "diamond", "glowstone"], 3: ["nickel", "chromium", "emerald"],
          4: ["titanium", "tungsten"], 5: ["iridium"]}
for st, liste in BOHREN.items():
    for n in liste:
        metall = n in METALLE
        ae = n in AE2
        zeit = {"diamond": 400, "emerald": 600, "iridium": 800}.get(n, {3: 300, 4: 400}.get(st, 200))
        mach("drill", n, [("#c:cobblestones/normal", 4)], [(item(n, "raw") if metall else f(f"{n}_chunk"), 1)], zeit, st, werkzeug=f"#stahlhimmel:drill_heads/{st}", ae2=ae)
        mach("scrapyard", n, [], [(item(n, "crushed") if metall else f(f"crushed_{n}"), 1)], zeit * 8 // 5, st, ae2=ae)
        ziel = (item(n, "washed"), 1) if metall and st < 3 else (item(n, "concentrate"), 1) if n == "chromium" else (item(n, "salt"), 1) if metall else (MINERALIEN[n][4], 1)
        mach("brine_basin", n, [("minecraft:gravel", 2)], [ziel], zeit * (3 if st > 2 else 1), st, [(WASSER, 1000)], ae2=ae)
SONST = [("sky_stone", "ae2:sky_stone_block", 2, 200), ("ancient_debris", "minecraft:ancient_debris", 4, 1600), ("obsidian", "minecraft:obsidian", 3, 200)]
for n, ziel, st, zeit in SONST:
    mach("drill", n, [("#c:cobblestones/normal", 4)], [(ziel, 1)], zeit, st, werkzeug=f"#stahlhimmel:drill_heads/{st}")
    mach("scrapyard", n, [], [(ziel, 1)], zeit * 8 // 5, st)
    mach("brine_basin", n, [("minecraft:gravel", 2)], [(ziel, 1)], zeit * 2, st, [(WASSER, 1000)])
mach("scrapyard", "garden", [], [("minecraft:dirt", 2), ("minecraft:bone_meal", 1), ("minecraft:clay_ball", 1)], 200, 1)
mach("scrapyard", "nether", [], [("minecraft:netherrack", 2), ("minecraft:soul_sand", 1)], 240, 2)
mach("scrapyard", "remains", [], [("minecraft:bone", 1), ("minecraft:string", 1), ("minecraft:gunpowder", 1)], 240, 2)
mach("scrapyard", "plants", [], [("minecraft:sugar_cane", 1), ("minecraft:kelp", 1), ("minecraft:cactus", 1)], 240, 1)
mach("brine_basin", "clay", [("minecraft:gravel", 2)], [("minecraft:clay_ball", 4)], 200, 1, [(WASSER, 1000)])
mach("brine_basin", "prismarine", [("minecraft:gravel", 2)], [("minecraft:prismarine_shard", 2), ("minecraft:prismarine_crystals", 1)], 400, 3, [(WASSER, 1000)])


# --- Werkbank -------------------------------------------------------------------
def bank(name, reihen, wo, ergebnis=None, zahl=1, ae2=False):
    WERK[name] = dict(art="shaped", reihen=reihen, wo=wo, ergebnis=ergebnis or f(name), zahl=zahl)


def misch(name, was, ergebnis, zahl=1):
    WERK[name] = dict(art="shapeless", was=was, ergebnis=ergebnis, zahl=zahl)


def ofen(name, was, ergebnis, zeit=200):
    WERK[name] = dict(art="smelting", was=was, ergebnis=ergebnis, zeit=zeit)


COB = "#c:cobblestones/normal"
bank("chisel", ["C", "S"], {"C": COB, "S": "#c:rods/wooden"})
bank("hammer", ["CCC", "CSC", " S "], {"C": "minecraft:iron_ingot", "S": "#c:rods/wooden"})
bank("wrench", ["I I", " O ", " I "], {"I": tag("iron", "ingot"), "O": tag("copper", "ingot")})
# Vor dem ersten Strom: gebrochenes Erz geht auch im normalen Ofen
for n in ("iron", "copper", "tin"):
    ofen(f"smelt_crushed_{n}", item(n, "crushed"), item(n, "ingot"))
for n in STUFE_METALL:
    if STUFE_METALL[n] < 3:
        misch(f"{n}_plate_hammer", [f("hammer"), tag(n, "ingot"), tag(n, "ingot")], item(n, "plate"))
    if n not in VANILLA:
        bank(f"{n}_block", ["###", "###", "###"], {"#": tag(n, "ingot")})
        misch(f"{n}_ingot_from_block", [f(f"{n}_block")], item(n, "ingot"), 9)
for n in ZAHNRAD:
    bank(f"{n}_gear", [" P ", "P P", " P "], {"P": tag(n, "plate")}, item(n, "gear"))
bank("board", ["CCC", "PPP"], {"C": tag("copper", "ingot"), "P": "#minecraft:planks"}, zahl=3)
bank("circuit_1", ["RC", "CB"], {"R": RED, "C": tag("copper", "ingot"), "B": f("board")})
bank("circuit_2", ["RTR", "1P1", "RTR"], {"R": RED, "T": tag("tin", "plate"), "1": f("circuit_1"), "P": tag("copper", "plate")})
bank("motor_1", [" C ", "CRC", "PIP"], {"C": tag("copper", "ingot"), "R": RED, "P": tag("iron", "plate"), "I": tag("iron", "ingot")})
bank("motor_2", ["CBC", "BMB", "CBC"], {"C": tag("copper", "ingot"), "B": tag("bronze", "plate"), "M": f("motor_1")})
bank("casing_1", ["ISI", "SPS", "ISI"], {"I": tag("iron", "ingot"), "S": "#c:stones", "P": tag("iron", "plate")})
bank("casing_2", ["BBB", "BCB", "BBB"], {"B": tag("bronze", "plate"), "C": f("casing_1")})
bank("drill_head_1", ["III", " P ", " P "], {"I": tag("iron", "ingot"), "P": tag("iron", "plate")})
bank("drill_head_2", ["BGB", " H ", " B "], {"B": tag("bronze", "plate"), "G": tag("bronze", "gear"), "H": f("drill_head_1")})
bank("power_cable_1", ["CCC"], {"C": tag("copper", "ingot")}, zahl=6)
bank("power_cable_2", ["CTC"], {"C": tag("copper", "ingot"), "T": tag("tin", "ingot")}, zahl=4)
bank("item_cable_1", ["CCC", "RRR"], {"C": tag("copper", "ingot"), "R": "minecraft:redstone"}, zahl=8)
bank("fluid_cable_1", ["CCC", "GGG"], {"C": tag("copper", "ingot"), "G": "#c:glass_blocks"}, zahl=8)
bank("frame_dark", ["SPS", "P P", "SPS"], {"S": "#c:stones", "P": tag("steel", "plate")}, zahl=8)
misch("frame_light", [f("frame_dark")] * 4 + ["minecraft:quartz"], f("frame_light"), 4)
misch("frame_brass", [f("frame_dark")] * 4 + [tag("bronze", "plate")], f("frame_brass"), 4)
misch("frame_lamp", [f("frame_dark")] * 4 + ["minecraft:redstone", "minecraft:redstone", "#c:glass_blocks"], f("frame_lamp"), 4)

# Maschinen: Gehäuse, Motoren und Schaltkreise der Stufe, dazu das, was sie ausmacht
GLAS = "#c:glass_blocks"
bank("crusher", ["FBF", "MCM", "PPP"], {"F": "minecraft:flint", "B": tag("iron", "plate"), "M": f("motor_1"), "C": f("casing_1"), "P": COB})
bank("washer", ["GWG", "MCM", "KKK"], {"G": GLAS, "W": "minecraft:bucket", "M": f("motor_1"), "C": f("casing_1"), "K": tag("copper", "ingot")})
bank("furnace", ["KKK", "OCO", "S1S"], {"K": tag("copper", "ingot"), "O": "minecraft:furnace", "C": f("casing_1"), "S": COB, "1": f("circuit_1")})
bank("well", ["IWI", "K K", "SSS"], {"I": "#c:rods/wooden", "W": "minecraft:bucket", "K": tag("copper", "ingot"), "S": COB})
bank("drill", ["IMI", "1C1", "PMP"], {"I": tag("iron", "ingot"), "M": f("motor_1"), "1": f("circuit_1"), "C": f("casing_1"), "P": tag("iron", "plate")})
bank("scrapyard", ["PPP", "MRM", "1C1"], {"P": tag("iron", "plate"), "M": f("motor_1"), "R": "minecraft:redstone_block", "1": f("circuit_1"), "C": f("casing_1")})
bank("brine_basin", ["K K", "KWK", "1C1"], {"K": tag("copper", "ingot"), "W": "minecraft:bucket", "1": f("circuit_1"), "C": f("casing_1")})
bank("steam_turbine", ["KMK", "OCO", "SWS"], {"K": tag("copper", "ingot"), "M": f("motor_1"), "O": "minecraft:furnace", "C": f("casing_1"), "S": COB, "W": "minecraft:bucket"})
bank("gas_engine", ["PMP", "GCG", "P1P"], {"P": tag("iron", "plate"), "M": f("motor_1"), "G": GLAS, "C": f("casing_1"), "1": f("circuit_1")})
bank("heat_recovery", ["KKK", "KCK", "1M1"], {"K": tag("copper", "ingot"), "C": f("casing_1"), "1": f("circuit_1"), "M": f("motor_1")})
bank("centrifuge", ["GBG", "2C2", "BMB"], {"G": GLAS, "B": tag("bronze", "plate"), "2": f("circuit_2"), "C": f("casing_2"), "M": f("motor_2")})
bank("magnet", ["IRI", "2C2", "BMB"], {"I": "minecraft:iron_block", "R": "minecraft:redstone_block", "B": tag("bronze", "plate"), "2": f("circuit_2"), "C": f("casing_2"), "M": f("motor_2")})
bank("roller", ["III", "2C2", "MBM"], {"I": tag("iron", "plate"), "B": tag("bronze", "gear"), "2": f("circuit_2"), "C": f("casing_2"), "M": f("motor_2")})
bank("wire_drawer", ["KBK", "2C2", "KMK"], {"K": tag("copper", "plate"), "B": tag("bronze", "gear"), "2": f("circuit_2"), "C": f("casing_2"), "M": f("motor_2")})
bank("assembler", ["2M2", "BCB", "KKK"], {"K": tag("tin", "plate"), "B": tag("bronze", "gear"), "2": f("circuit_2"), "C": f("casing_2"), "M": f("motor_2")})
bank("acid_bath", ["GSG", "3C3", "SMS"], {"G": GLAS, "S": tag("steel", "plate"), "3": f("circuit_3"), "C": f("casing_3"), "M": f("motor_3")})
bank("electrolyzer", ["GKG", "3C3", "SMS"], {"G": tag("gold", "plate"), "K": tag("copper", "block"), "S": tag("steel", "plate"), "3": f("circuit_3"), "C": f("casing_3"), "M": f("motor_3")})
bank("grand_crusher", ["ZBZ", "MCM", "3B3"], {"Z": tag("steel", "gear"), "B": f("crusher"), "M": f("motor_3"), "C": f("casing_3"), "3": f("circuit_3")})
bank("acid_plant", ["GBG", "MCM", "3S3"], {"G": GLAS, "B": "minecraft:cauldron", "S": tag("steel", "block"), "M": f("motor_3"), "C": f("casing_3"), "3": f("circuit_3")})
bank("electrolysis_hall", ["KBK", "MCM", "3B3"], {"K": tag("gold", "plate"), "B": f("electrolyzer"), "M": f("motor_3"), "C": f("casing_3"), "3": f("circuit_3")})
bank("arc_furnace", ["HBH", "MCM", "4B4"], {"H": tag("stainless", "block"), "B": f("furnace"), "M": f("motor_4"), "C": f("casing_4"), "4": f("circuit_4")})
bank("processor_factory", ["PBP", "MCM", "4B4"], {"P": f("plastic"), "B": f("assembler"), "M": f("motor_4"), "C": f("casing_4"), "4": f("circuit_4")})
bank("circuit_factory", ["DBD", "MCM", "4B4"], {"D": "minecraft:diamond", "B": f("assembler"), "M": f("motor_4"), "C": f("casing_4"), "4": f("circuit_4")})
bank("plate_works", ["ZBZ", "MCM", "4B4"], {"Z": tag("stainless", "gear"), "B": f("roller"), "M": f("motor_4"), "C": f("casing_4"), "4": f("circuit_4")})
bank("washing_plant", ["GBG", "MCM", "3B3"], {"G": GLAS, "B": f("washer"), "M": f("motor_3"), "C": f("casing_3"), "3": f("circuit_3")})
bank("separation_hall", ["ZBZ", "MCM", "3A3"], {"Z": tag("steel", "gear"), "B": f("centrifuge"), "A": f("magnet"), "M": f("motor_3"), "C": f("casing_3"), "3": f("circuit_3")})
bank("wire_works", ["KBK", "MCM", "4B4"], {"K": tag("gold", "block"), "B": f("wire_drawer"), "M": f("motor_4"), "C": f("casing_4"), "4": f("circuit_4")})
bank("assembly_hall", ["ZBZ", "MCM", "4B4"], {"Z": tag("stainless", "plate"), "B": f("assembler"), "M": f("motor_4"), "C": f("casing_4"), "4": f("circuit_4")})
bank("control_room", ["GGG", "2C2", "RPR"], {"G": GLAS, "2": f("circuit_2"), "C": f("casing_2"), "R": RED, "P": tag("copper", "plate")})

# Deko, in Mengen und aus frühen Stoffen
bank("belt", ["RRR", "PIP"], {"R": "minecraft:clay_ball", "P": tag("iron", "plate"), "I": tag("iron", "ingot")}, zahl=16)
bank("factory_brick", ["BCB", "CSC", "BCB"], {"B": COB, "C": "minecraft:clay_ball", "S": "#c:stones"}, zahl=16)
bank("chimney", ["B B", "B B", "B B"], {"B": f("factory_brick")}, zahl=6)
bank("grating", ["PIP", "I I", "PIP"], {"P": tag("iron", "plate"), "I": tag("iron", "ingot")}, zahl=32)
bank("factory_floor", ["SPS", "P P", "SPS"], {"P": tag("iron", "plate"), "S": "#c:stones"}, zahl=32)
bank("factory_glass", ["GPG", "PGP", "GPG"], {"P": tag("iron", "plate"), "G": GLAS}, zahl=16)
bank("girder", ["PPP", " I ", "PPP"], {"P": tag("iron", "plate"), "I": tag("iron", "ingot")}, zahl=24)
misch("hazard", [f("factory_floor")] * 4 + [tag("gold", "ingot"), "minecraft:coal"], f("hazard"), 4)
misch("vent", [f("factory_floor")] * 4 + [f("grating")], f("vent"), 4)
misch("rusty_plate", [f("factory_floor")] * 4 + [tag("copper", "ingot")], f("rusty_plate"), 4)
misch("warning_lamp", [f("factory_floor"), "minecraft:redstone", "#c:glass_blocks"], f("warning_lamp"), 2)
bank("world_machine", ["5I5", "MCM", "5W5"], {"5": f("circuit_5"), "I": tag("iridium", "block"), "M": f("motor_5"), "C": f("casing_5"), "W": tag("hardmetal", "block")})
