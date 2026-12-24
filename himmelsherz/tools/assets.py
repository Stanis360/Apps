"""Erzeugt Texturen, Modelle, Rezepte, Aufgaben, Tags, Fortschritte und Texte. Diese Dateien nie von Hand ändern.

Aufruf: python3 tools/assets.py (braucht Pillow)
"""
import json
import random
import shutil
from pathlib import Path

from PIL import Image

ZIEL = Path(__file__).parent.parent / "src/main/resources"
ID = "himmelsherz"
ASSETS, DATA = ZIEL / "assets" / ID, ZIEL / "data" / ID


def schreibe(pfad, inhalt):
    pfad.parent.mkdir(parents=True, exist_ok=True)
    pfad.write_text(json.dumps(inhalt, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


# ---------------------------------------------------------------- Aufgaben
# (Art, Name, Farbe, Bild, Bedarf, deutscher Titel, deutscher Hinweis, englischer Titel, englischer Hinweis)
AUFGABEN = [
    ("ray", "planet", 0x6FD08C, "miniplanet:star_remnant", [("miniplanet:star_remnant", 64)],
     "Strahl des Planeten", "Sternenreste gibt es nur aus Supernovas. Jede bringt mehr als die davor.",
     "Ray of the Planet", "Star remnants only come from supernovas. Each one yields more than the last."),
    ("ray", "tiefe", 0x4FC9D8, "leviathan:elder_scale", [("leviathan:elder_scale", 64), ("leviathan:chain_tier_6", 1)],
     "Strahl der Tiefe", "Urschuppen fallen beim Häuten. Zwei Tiere, die sich achtmal häuten, reichen.",
     "Ray of the Deep", "Elder scales drop when a leviathan molts. Two of them molting eight times will do."),
    ("ray", "zeit", 0x7FA8FF, "zeitriss:eternal_moment", [("zeitriss:eternal_moment", 32)],
     "Strahl der Zeit", "Ewige Augenblicke bringt nur eine Zeitenwende, mindestens vier auf einmal.",
     "Ray of Time", "Eternal moments only come from a turning of time, at least four at once."),
    ("ray", "klang", 0xC79BFF, "klangkraftwerk:crystal_5",
     [("klangkraftwerk:heart_tier_5", 1), ("klangkraftwerk:crystal_5", 16), ("klangkraftwerk:sound_shard", 2048)],
     "Strahl des Klangs", "Ein ganzes Orchester aus Sternkristallen, samt Sphärenklang.",
     "Ray of Sound", "A whole orchestra of star crystals and a fifth resonance core."),
    ("ray", "sturm", 0xFFD23F, "sturmzucht:heart_tier_5", [("sturmzucht:heart_tier_5", 1), ("sturmzucht:mast_mk4", 16)],
     "Strahl des Sturms", "Ein Ewiger Sturm und die Masten, die ihn halten.",
     "Ray of the Storm", "An eternal storm and the masts that hold it."),
    ("ray", "feuer", 0xFF7A3C, "vulkanzucht:heart_tier_5",
     [("vulkanzucht:heart_tier_5", 1), ("vulkanzucht:turbine_mk4", 8), ("vulkanzucht:glass", 128)],
     "Strahl des Feuers", "Die Weltenschmelze. Vulkanglas steckt selten in gefangenen Bomben.",
     "Ray of Fire", "The world forge. Volcanic glass is rarely found in caught bombs."),
    ("gem", "stadt", 0xF2C14E, "stadtimglas:masterpiece", [("stadtimglas:masterpiece", 16)],
     "Werk der Stadt", "Sechzehn Meisterwerke. Ein Musterverteiler an der Kuppel bestellt sie im ME-Netz.",
     "Work of the City", "Sixteen masterpieces. A pattern provider on the dome orders them through the ME network."),
    ("gem", "loch", 0x9B5CFF, "schwarzesloch:dark_matter", [("schwarzesloch:dark_matter", 2048)],
     "Dunkelheit des Lochs", "Ein Stück Dunkle Materie entsteht aus 2.500 Masse. Komprimierter Bruchstein zählt vielfach.",
     "Darkness of the Hole", "One dark matter per 2,500 mass. Compressed cobblestone counts many times over."),
    ("gem", "baum", 0x7DC45A, "weltenbaum:crown_fruit_sky",
     [(f"weltenbaum:crown_fruit_{f}", 4) for f in "heart wind reach bark might miner feather sky".split()],
     "Krone des Weltenbaums", "Vier von jeder Kronenfrucht. Welche als Nächstes reift, wählst du im Wurzelherz.",
     "Crown of the World Tree", "Four of every crown fruit. Pick the next one to ripen in the root heart."),
    ("gem", "weber", 0xB868FF, "sternweber:star_prism", [("sternweber:star_prism", 64)],
     "Licht der Sternweber", "Jedes Prisma braucht Sternenstaub in allen sechs Farben, also sechs Kronen am Himmel.",
     "Light of the Star Weavers", "Each prism needs star dust in all six colors, so hang six crowns in the sky."),
    ("gem", "inseln", 0x8FD3FF, "inselfang:world_core", [("inselfang:world_core", 128), ("inselfang:sky_crystal", 4096)],
     "Kern der fremden Inseln", "Himmelskristalle liefert nur die Himmelsinsel, Weltkerne presst du aus Splittern.",
     "Core of Foreign Islands", "Sky crystals only come from the sky island, world cores are pressed from shards."),
    ("gem", "spiegel", 0x6FE3D2, "spiegelinsel:deep_glass", [("spiegelinsel:deep_glass", 1024)],
     "Tiefe des Spiegels", "Tiefenglas entsteht nebenbei, wenn der Spiegel Schimmer macht. Blitzableiter helfen.",
     "Depth of the Mirror", "Deep glass forms while the mirror makes shimmer. Lightning rods help."),
    ("gem", "traum", 0xE06AA8, "albtraumfaenger:pearl", [("albtraumfaenger:pearl", 64)],
     "Perlen der Nacht", "Albtraumperlen musst du dir selbst erkämpfen. Tiefe Träume aus drei Ängsten geben am meisten.",
     "Pearls of the Night", "You have to win nightmare pearls yourself. Deep dreams of three fears give the most."),
    ("shell", "schale", 0xBFE4FF, "advanced_ae:quantum_alloy_block",
     [("ae2:singularity", 512), ("advanced_ae:quantum_alloy", 256), ("advanced_ae:quantum_processor", 4096),
      ("megacells:accumulation_processor", 4096), ("extendedae:concurrent_processor", 4096), ("allthemodium:allthemodium_block", 64),
      ("allthemodium:vibranium_block", 64), ("allthemodium:unobtainium_block", 64), ("minecraft:netherite_block", 256)],
     "Die Schale", "Mengen, die nur ein großes ME-Netz schafft. Ein ME-Speicherbus am Sockel liefert alles von selbst.",
     "The Shell", "Amounts only a large ME network can make. An ME storage bus on the pedestal delivers it all by itself."),
]

# ---------------------------------------------------------------- Texte
DE = {
    "itemGroup.himmelsherz": "Himmelsherz",
    "block.himmelsherz.pedestal": "Herzsockel",
    "block.himmelsherz.pedestal.hint": "Hier wächst das Himmelsherz. Über dem Sockel braucht es freien Himmel.",
    "block.himmelsherz.pedestal.kept": "Alles, was du schon abgegeben hast, ist noch darin.",
    "block.himmelsherz.pillar": "Himmelssäule",
    "item.himmelsherz.himmelsherz": "Himmelsherz",
    "item.himmelsherz.himmelsherz.hint1": "Rechtsklick: Du kannst für immer fliegen, überall.",
    "item.himmelsherz.himmelsherz.hint2": "Im Herzsockel gibt es endlos Strom und Rohstoffe deiner Wahl.",
    "gui.himmelsherz.energy": "Strom",
    "gui.himmelsherz.energy.hint": "Das Herz trinkt aus Kabeln und Flux-Punkten am Sockel. Im Ritual braucht es dann %s FE pro Tick.",
    "gui.himmelsherz.buffer": "Reserve fürs Ritual: %s %%",
    "gui.himmelsherz.deposit": "Aus dem Inventar abgeben",
    "gui.himmelsherz.pillars": "Säulen",
    "gui.himmelsherz.total": "Gesamt",
    "gui.himmelsherz.ignite": "Zünden",
    "gui.himmelsherz.heart": "Himmelsherz",
    "gui.himmelsherz.power": "Strom",
    "gui.himmelsherz.dark": "Der Sockel ist leer. Leg das Himmelsherz links unten hinein, dann steigt der Stern wieder auf.",
    "gui.himmelsherz.endless": "Endlose Rohstoffe",
    "gui.himmelsherz.endless.hint": "Feld mit einem Rohstoff anklicken. Rohre und ME-Speicherbusse holen ihn ohne Ende.",
    "gui.himmelsherz.ritual": "Das Ritual: %s %%",
    "gui.himmelsherz.ritual.hint": "Flackert eine Säule, berühre sie, bevor sie verlischt. Sonst stolpert das Herz und fällt ein Stück zurück.",
    "gui.himmelsherz.unpowered": "Zu wenig Strom! Das Herz wird schwächer.",
    "gui.himmelsherz.pillars_missing": "Es fehlt eine Säule! Das Herz wird schwächer.",
    "gui.himmelsherz.obstacle.collect": "Es fehlt noch etwas. Offen ist alles ohne Haken.",
    "gui.himmelsherz.obstacle.pillars": "Stell sechs Himmelssäulen auf, höchstens 10 Blöcke vom Sockel entfernt.",
    "gui.himmelsherz.obstacle.buffer": "Die Reserve fürs Ritual lädt noch. Du siehst sie beim Punkt Strom.",
    "message.himmelsherz.goal": "%s leuchtet jetzt im Himmelsherz.",
    "message.himmelsherz.flicker": "Eine Säule flackert! Berühre sie.",
    "message.himmelsherz.stumble": "Das Herz stolpert.",
    "message.himmelsherz.pillar.alone": "Diese Säule gehört noch zu keinem Herzsockel.",
    "message.himmelsherz.pillar.calm": "Die Säule steht ruhig.",
    "message.himmelsherz.pillar.caught": "Die Säule leuchtet wieder.",
    "message.himmelsherz.ignited": "Himmelsherz",
    "message.himmelsherz.ignited.sub": "Dein eigener Stern brennt",
    "message.himmelsherz.flight": "Du kannst jetzt für immer fliegen.",
    "message.himmelsherz.flight_known": "Du kannst schon fliegen.",
    "message.himmelsherz.not_endless": "Nur Rohstoffe: Erze, Barren, Edelsteine, Staub und einfache Blöcke.",
    "command.himmelsherz.done": "Der nächste Schritt am Herzsockel ist erledigt.",
    "command.himmelsherz.none": "Hier steht kein Herzsockel.",
}
EN = {
    "itemGroup.himmelsherz": "Heart of the Sky",
    "block.himmelsherz.pedestal": "Heart Pedestal",
    "block.himmelsherz.pedestal.hint": "The Heart of the Sky grows here. It needs open sky above.",
    "block.himmelsherz.pedestal.kept": "Everything you have delivered is still inside.",
    "block.himmelsherz.pillar": "Sky Pillar",
    "item.himmelsherz.himmelsherz": "Heart of the Sky",
    "item.himmelsherz.himmelsherz.hint1": "Right-click: you can fly forever, everywhere.",
    "item.himmelsherz.himmelsherz.hint2": "In the heart pedestal it gives endless power and resources of your choice.",
    "gui.himmelsherz.energy": "Power",
    "gui.himmelsherz.energy.hint": "The heart drinks from cables and flux points on the pedestal. The ritual then needs %s FE per tick.",
    "gui.himmelsherz.buffer": "Ritual reserve: %s %%",
    "gui.himmelsherz.deposit": "Deliver from inventory",
    "gui.himmelsherz.pillars": "Pillars",
    "gui.himmelsherz.total": "Total",
    "gui.himmelsherz.ignite": "Ignite",
    "gui.himmelsherz.heart": "Heart",
    "gui.himmelsherz.power": "Power",
    "gui.himmelsherz.dark": "The pedestal is empty. Put the Heart of the Sky in at the bottom left and the star rises again.",
    "gui.himmelsherz.endless": "Endless resources",
    "gui.himmelsherz.endless.hint": "Click a field with a resource. Pipes and ME storage buses can take it without end.",
    "gui.himmelsherz.ritual": "The ritual: %s %%",
    "gui.himmelsherz.ritual.hint": "When a pillar flickers, touch it before it goes out. Otherwise the heart stumbles and falls back a bit.",
    "gui.himmelsherz.unpowered": "Not enough power! The heart is fading.",
    "gui.himmelsherz.pillars_missing": "A pillar is missing! The heart is fading.",
    "gui.himmelsherz.obstacle.collect": "Something is still missing. Everything without a check mark is open.",
    "gui.himmelsherz.obstacle.pillars": "Place six sky pillars, at most 10 blocks from the pedestal.",
    "gui.himmelsherz.obstacle.buffer": "The ritual reserve is still charging. See the power point.",
    "message.himmelsherz.goal": "%s now shines in the Heart of the Sky.",
    "message.himmelsherz.flicker": "A pillar is flickering! Touch it.",
    "message.himmelsherz.stumble": "The heart stumbles.",
    "message.himmelsherz.pillar.alone": "This pillar does not belong to a heart pedestal yet.",
    "message.himmelsherz.pillar.calm": "The pillar is calm.",
    "message.himmelsherz.pillar.caught": "The pillar shines again.",
    "message.himmelsherz.ignited": "Heart of the Sky",
    "message.himmelsherz.ignited.sub": "Your own star is burning",
    "message.himmelsherz.flight": "You can now fly forever.",
    "message.himmelsherz.flight_known": "You can already fly.",
    "message.himmelsherz.not_endless": "Resources only: ores, ingots, gems, dusts and simple blocks.",
    "command.himmelsherz.done": "The next step at the heart pedestal is done.",
    "command.himmelsherz.none": "There is no heart pedestal here.",
}

FORTSCHRITTE = [
    ("root", None, f"{ID}:pedestal", "task", "Ein leerer Sockel", "Bau den Herzsockel", "An Empty Pedestal", "Build the heart pedestal"),
    ("first", "root", f"{ID}:pillar", "task", "Der erste Funke", "Erfülle eine Aufgabe am Herzsockel", "The First Spark", "Complete a task at the heart pedestal"),
    ("ray", "first", "minecraft:prismarine_crystals", "goal", "Alle sechs Wege", "Bring das Beste aus jedem Rohstoff- und Strom-Weg", "All Six Ways", "Bring the best of every resource and power way"),
    ("gem", "first", "minecraft:amethyst_shard", "goal", "Sieben Meisterstücke", "Bring das Meisterstück aus allen übrigen Mods", "Seven Masterpieces", "Bring the masterpiece of all other mods"),
    ("shell", "first", "minecraft:diamond", "goal", "Unter Glas", "Schließ die Schale um das Herz", "Under Glass", "Close the shell around the heart"),
    ("charged", "first", "minecraft:lightning_rod", "goal", "Vollgesogen", "Lade das Herz mit Strom", "Fully Charged", "Charge the heart with power"),
    ("ignited", "root", f"{ID}:himmelsherz", "challenge", "Himmelsherz", "Zünde deinen eigenen Stern", "Heart of the Sky", "Ignite your own star"),
]


# ---------------------------------------------------------------- Bilder
def mische(a, b, t):
    return tuple(round(x + (y - x) * t) for x, y in zip(a, b))


def bild(name, malen):
    zufall = random.Random(name)
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            img.putpixel((x, y), (*malen(x, y, zufall), 255))
    pfad = ASSETS / f"textures/block/{name}.png"
    pfad.parent.mkdir(parents=True, exist_ok=True)
    img.save(pfad)


NACHT, TIEF, HELL = (34, 40, 78), (20, 24, 52), (62, 72, 128)
GOLD, GOLD_DUNKEL, GOLD_HELL = (222, 172, 78), (158, 108, 42), (255, 226, 148)
MARMOR, MARMOR_DUNKEL = (226, 230, 244), (178, 186, 214)


def stein(x, y, z):
    kante = x in (0, 15) or y in (0, 15)
    farbe = mische(NACHT, TIEF, z.random() * 0.7)
    if z.random() < 0.03:
        return (190, 205, 255)
    return mische(farbe, TIEF, 0.6) if kante else farbe


def stein_gold(x, y, z):
    if y in (0, 1):
        return GOLD_HELL if y == 0 else GOLD
    if y == 2:
        return GOLD_DUNKEL
    return stein(x, y, z)


def gold(x, y, z):
    grund = mische(GOLD, GOLD_DUNKEL, z.random() * 0.45)
    if x == 0 or y == 0:
        return GOLD_HELL
    return GOLD_DUNKEL if x == 15 or y == 15 else grund


def schale(x, y, z):
    """Oberseite des Sockels: goldener Rand, darin ein Stern im Nachthimmel."""
    dx, dy = abs(x - 7.5), abs(y - 7.5)
    if max(dx, dy) > 6:
        return gold(x, y, z)
    if max(dx, dy) > 5:
        return GOLD_DUNKEL
    strahl = min(dx, dy) < 0.6 and dx + dy < 5.6 or abs(dx - dy) < 0.4 and dx + dy < 4.2
    if dx + dy < 2.2:
        return (255, 250, 226)
    if strahl:
        return mische(GOLD_HELL, (120, 150, 255), (dx + dy) / 7)
    return stein(7, 7, z)


def marmor(x, y, z):
    ader = (x * 3 + y * 5 + (x * y) % 7) % 19 == 0
    grund = mische(MARMOR, MARMOR_DUNKEL, z.random() * 0.35)
    return mische(grund, (150, 160, 205), 0.6) if ader else grund


def kannelur(x, y, z):
    welle = (0.0, 0.25, 0.8, 0.35)[x % 4]
    return mische(MARMOR, (140, 150, 192), welle)


def leuchten(x, y, z):
    d = max(abs(x - 7.5), abs(y - 7.5)) / 7.5
    return mische((255, 255, 255), (150, 190, 255), d * d)


# ---------------------------------------------------------------- Modelle
def quader(von, bis, textur, oben=None, unten=None, licht=0):
    seiten = {}
    for seite in "north south east west up down".split():
        welche = oben if seite == "up" and oben else unten if seite == "down" and unten else textur
        # Ohne eigene Angabe nimmt Minecraft die Lage im Block, über 16 hinaus landet das neben dem Bild.
        flaeche = [0, 0, 16, 16] if textur == "glow" else None
        seiten[seite] = {"texture": f"#{welche}", **({"uv": flaeche} if flaeche else {})}
    teil = {"from": von, "to": bis, "faces": seiten}
    if licht:
        teil["shade"] = False
        teil["neoforge_data"] = {"block_light": licht, "sky_light": licht}
    return teil


def modelle():
    t = lambda n: f"{ID}:block/{n}"  # noqa: E731
    schreibe(ASSETS / "models/block/pedestal.json", {
        "parent": "minecraft:block/block",
        "textures": {"particle": t("stone"), "stone": t("stone"), "band": t("stone_gold"), "gold": t("gold"), "top": t("bowl"), "glow": t("glow")},
        "elements": [
            quader([0, 0, 0], [16, 3, 16], "band", oben="stone"),
            quader([1.5, 3, 1.5], [14.5, 5, 14.5], "stone"),
            quader([4, 5, 4], [12, 10, 12], "stone"),
            quader([3.5, 7, 3.5], [12.5, 8, 12.5], "gold"),
            quader([1, 10, 1], [15, 14, 15], "band", oben="top"),
            quader([6.5, 14, 6.5], [9.5, 14.6, 9.5], "glow", licht=15),
            *[quader([x, 14, z], [x + 2, 16, z + 2], "gold") for x in (1, 13) for z in (1, 13)],
        ]})
    schreibe(ASSETS / "models/block/pillar.json", {
        "parent": "minecraft:block/block",
        "textures": {"particle": t("marble"), "marble": t("marble"), "flute": t("flute"), "gold": t("gold"), "glow": t("glow")},
        "elements": [
            quader([1, 0, 1], [15, 2, 15], "marble"),
            quader([2, 2, 2], [14, 4, 14], "gold"),
            quader([4, 4, 4], [12, 13, 12], "flute"),
            quader([3, 12, 3], [13, 13, 13], "gold"),
            quader([2, 13, 2], [14, 16, 14], "marble"),
            quader([5, 16, 5], [11, 16.6, 11], "glow", licht=15),
        ]})
    for block in ("pedestal", "pillar"):
        schreibe(ASSETS / f"blockstates/{block}.json", {"variants": {"": {"model": t(block)}}})
        schreibe(ASSETS / f"models/item/{block}.json", {"parent": t(block)})
    hand = lambda s, y=0: {"scale": [s, s, s], "translation": [0, y, 0]}  # noqa: E731
    schreibe(ASSETS / "models/item/himmelsherz.json", {
        "parent": "minecraft:builtin/entity", "gui_light": "front",
        "textures": {"particle": t("glow")},
        "display": {
            "gui": hand(1), "fixed": hand(1), "ground": hand(0.7, 3), "head": hand(1, 14),
            "firstperson_righthand": {"scale": [0.6] * 3, "translation": [1, 4, -2]},
            "firstperson_lefthand": {"scale": [0.6] * 3, "translation": [1, 4, -2]},
            "thirdperson_righthand": hand(0.55, 4), "thirdperson_lefthand": hand(0.55, 4),
        }})


# ---------------------------------------------------------------- Daten
def daten():
    for nr, (art, name, farbe, symbol, bedarf, *texte) in enumerate(AUFGABEN):
        schreibe(DATA / f"{ID}/goal/{name}.json", {
            "kind": art, "order": nr, "color": farbe, "icon": symbol,
            "needs": [{"item": item, "count": zahl} for item, zahl in bedarf]})
        DE[f"goal.{ID}.{name}"], DE[f"goal.{ID}.{name}.hint"] = texte[:2]
        EN[f"goal.{ID}.{name}"], EN[f"goal.{ID}.{name}.hint"] = texte[2:]

    # Rezepte ohne andere Mods. Im Modpack ersetzt KubeJS sie durch Teile vom Ende des Sonnensystems.
    schreibe(DATA / "recipe/pedestal.json", {
        "type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["NSN", "CBC", "OOO"],
        "key": {"N": {"tag": "c:storage_blocks/netherite"}, "S": {"item": "minecraft:nether_star"}, "C": {"item": "minecraft:end_crystal"},
                "B": {"item": "minecraft:beacon"}, "O": {"item": "minecraft:crying_obsidian"}},
        "result": {"id": f"{ID}:pedestal", "count": 1}})
    schreibe(DATA / "recipe/pillar.json", {
        "type": "minecraft:crafting_shaped", "category": "building", "pattern": ["QGQ", " P ", "QNQ"],
        "key": {"Q": {"tag": "c:storage_blocks/quartz"} , "G": {"item": "minecraft:end_rod"}, "P": {"item": "minecraft:quartz_pillar"},
                "N": {"tag": "c:ingots/netherite"}},
        "result": {"id": f"{ID}:pillar", "count": 1}})
    schreibe(DATA / "loot_table/blocks/pillar.json", {
        "type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{ID}:pillar"}],
                                              "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    # Ohne survives_explosion: Im Sockel stecken viele Stunden, er darf nie verloren gehen.
    schreibe(DATA / "loot_table/blocks/pedestal.json", {
        "type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{
            "type": "minecraft:item", "name": f"{ID}:pedestal",
            "functions": [{"function": "minecraft:copy_components", "source": "block_entity", "include": [f"{ID}:progress"]}]}]}]})
    for tag in ("mineable/pickaxe",):
        schreibe(ZIEL / f"data/minecraft/tags/block/{tag}.json", {"values": [f"{ID}:pedestal", f"{ID}:pillar"]})
    c = "ores raw_materials ingots nuggets gems dusts storage_blocks cobblestones stones sands gravels obsidians netherracks end_stones"
    schreibe(DATA / "tags/item/endless.json", {"values": [
        *[{"id": f"#c:{n}", "required": False} for n in c.split()],
        *[f"#minecraft:{n}" for n in ("logs", "dirt", "planks", "wool", "coals")],
        *[f"minecraft:{n}" for n in ("clay", "clay_ball", "glowstone", "ice", "snowball", "bone_meal", "flint", "leather", "string", "ender_pearl",
                                     "blaze_rod", "glass", "basalt", "blackstone", "soul_sand", "soul_soil", "moss_block", "slime_ball")],
        {"id": "ae2:sky_stone_block", "required": False}]})

    for name, eltern, symbol, rahmen, *texte in FORTSCHRITTE:
        anzeige = {"icon": {"id": symbol}, "title": {"translate": f"advancements.{ID}.{name}"},
                   "description": {"translate": f"advancements.{ID}.{name}.description"}, "frame": rahmen}
        if eltern is None:
            anzeige["background"] = f"{ID}:textures/block/stone.png"
            kriterien = {"has_pedestal": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": f"{ID}:pedestal"}]}}}
        else:
            kriterien = {"reached": {"trigger": "minecraft:impossible"}}
        inhalt = {"display": anzeige, "criteria": kriterien}
        if eltern:
            inhalt["parent"] = f"{ID}:{eltern}"
        schreibe(DATA / f"advancement/{name}.json", inhalt)
        DE[f"advancements.{ID}.{name}"], DE[f"advancements.{ID}.{name}.description"] = texte[:2]
        EN[f"advancements.{ID}.{name}"], EN[f"advancements.{ID}.{name}.description"] = texte[2:]


def main():
    shutil.rmtree(ASSETS, ignore_errors=True)
    for ordner in (ID, "recipe", "loot_table", "tags", "advancement"):
        shutil.rmtree(DATA / ordner, ignore_errors=True)
    for name, malen in {"stone": stein, "stone_gold": stein_gold, "gold": gold, "bowl": schale, "marble": marmor, "flute": kannelur, "glow": leuchten}.items():
        bild(name, malen)
    modelle()
    daten()
    assert DE.keys() == EN.keys()
    schreibe(ASSETS / "lang/de_de.json", DE)
    schreibe(ASSETS / "lang/en_us.json", EN)


if __name__ == "__main__":
    main()
