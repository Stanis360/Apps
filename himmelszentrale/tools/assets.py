"""Erzeugt Texturen, Modelle, Rezepte, Tags, Fortschritte und Texte. Diese Dateien nie von Hand ändern.

Aufruf: python3 tools/assets.py (braucht Pillow)
"""
import json
import random
import shutil
from pathlib import Path

from PIL import Image

ZIEL = Path(__file__).parent.parent / "src/main/resources"
ID = "himmelszentrale"
ASSETS, DATA = ZIEL / "assets" / ID, ZIEL / "data" / ID


def schreibe(pfad, inhalt):
    pfad.parent.mkdir(parents=True, exist_ok=True)
    pfad.write_text(json.dumps(inhalt, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


# ---------------------------------------------------------------- Texte: Schlüssel, Deutsch, Englisch
TEXTE = [
    ("itemGroup.{}", "Himmelszentrale", "Sky Control"),
    ("block.{}.screen", "Zentralbildschirm", "Control Screen"),
    ("block.{}.screen.hint", "Neben- und übereinander wird daraus ein großer Bildschirm. Steht etwas still, gibt er ein Redstone-Signal.",
     "Side by side they join into one big screen. Gives a redstone signal when something has stopped."),
    ("item.{}.tablet", "Himmelstablet", "Sky Tablet"),
    ("item.{}.tablet.hint", "Zeigt die Zentrale von überall. Solange du es dabeihast, meldet es sich, wenn etwas stehen bleibt.",
     "Opens the control center from anywhere. While you carry it, it tells you when something stops."),
    ("key.{}.open", "Himmelstablet öffnen", "Open sky tablet"),
    ("key.categories.{}", "Himmelszentrale", "Sky Control"),

    ("gui.{}.title", "Himmelszentrale", "Sky Control"),
    ("gui.{}.fine", "Alles läuft", "All is well"),
    ("gui.{}.fine_short", "Alles gut", "All well"),
    ("gui.{}.problem", "1 Anlage braucht dich", "1 machine needs you"),
    ("gui.{}.problems", "%s Anlagen brauchen dich", "%s machines need you"),
    ("gui.{}.empty", "Noch keine Anlage gefunden. Sobald eine steht und geladen ist, erscheint sie hier von selbst.",
     "No machines found yet. As soon as one is placed and loaded, it shows up here by itself."),
    ("gui.{}.empty_tab", "Hier ist gerade nichts.", "Nothing here right now."),
    ("gui.{}.tab.all", "Alle", "All"),
    ("gui.{}.tab.problems", "Probleme", "Problems"),
    ("gui.{}.group.resources", "Rohstoffe", "Resources"),
    ("gui.{}.group.power", "Strom", "Power"),
    ("gui.{}.group.nature", "Natur", "Nature"),
    ("gui.{}.group.work", "Werkstatt", "Workshop"),
    ("gui.{}.north", "N", "N"),
    ("gui.{}.elsewhere", "Nicht auf der Karte:", "Not on the map:"),
    ("station.{}.foundry", "Sternengießerei", "Star Foundry"),
    ("station.{}.house", "Lebendes Haus", "Living House"),
    ("station.{}.ants", "Ameisenstaat", "Ant Colony"),
    ("station.{}.golem", "Beutegolem", "Loot Golem"),
    ("station.{}.giants", "Waldriesen", "Forest Giants"),
    ("station.{}.pasture", "Wolkenweide", "Cloud Pasture"),
    ("station.{}.reef", "Traumaquarium", "Dream Aquarium"),
    ("station.{}.offshoots", "Ableger", "Offshoots"),
    ("gui.{}.power", "Stromerzeugung", "Power production"),
    ("gui.{}.history", "Verlauf, %s min", "History, %s min"),
    ("gui.{}.history_at", "%s vor %s", "%s, %s ago"),
    ("gui.{}.hint", "Klick eine Anlage an, um mehr zu sehen.", "Click a machine to see more."),
    ("gui.{}.lasts", "reicht noch %s", "lasts %s"),
    ("gui.{}.distance", "%s Blöcke entfernt", "%s blocks away"),
    ("gui.{}.show", "Zeigen", "Show"),
    ("gui.{}.show.hint", "Markiert die Anlage eine Minute lang, auch durch Wände.", "Marks the machine for a minute, even through walls."),
    ("gui.{}.name", "Name", "Name"),
    ("gui.{}.name.hint", "Eigenen Namen geben. Leer lassen stellt den alten wieder her.", "Give it your own name. Leave it empty to restore the old one."),
    ("gui.{}.save", "Fertig", "Done"),
    ("gui.{}.save.hint", "Namen speichern", "Save the name"),
    ("gui.{}.mute", "Stumm", "Mute"),
    ("gui.{}.mute.hint", "Die Anlage meldet sich nicht mehr und zählt nicht als Problem.", "The machine stays quiet and no longer counts as a problem."),
    ("gui.{}.unmute", "Laut", "Unmute"),
    ("gui.{}.unmute.hint", "Die Anlage darf sich wieder melden.", "The machine may speak up again."),
    ("gui.{}.state.good", "laufen", "running"),
    ("gui.{}.state.idle", "warten", "waiting"),
    ("gui.{}.state.asleep", "schlafen", "asleep"),
    ("gui.{}.state.warn", "brauchen Hilfe", "need help"),
    ("gui.{}.state.alarm", "stehen still", "stopped"),
    ("message.{}.distance", "%s: noch %s Blöcke", "%s: %s blocks to go"),
    ("message.{}.elsewhere", "%s steht in einer anderen Welt: %s", "%s is in another world: %s"),
    ("alert.{}.many", "%s Anlagen stehen still", "%s machines have stopped"),
    ("alert.{}.look", "Die Himmelszentrale zeigt, was fehlt.", "Sky Control shows what is missing."),
    ("alert.{}.welcome_one", "Eine Anlage steht still", "One machine has stopped"),
    ("alert.{}.welcome", "%s Anlagen stehen still", "%s machines have stopped"),

    ("unit.{}.percent", "%s %%", "%s%%"),
    ("unit.{}.energy", "%s FE", "%s FE"),
    ("unit.{}.energy_of", "%s / %s FE", "%s / %s FE"),
    ("unit.{}.energy_rate", "%s FE/t", "%s FE/t"),
    ("unit.{}.per_minute", "%s/min", "%s/min"),
    ("unit.{}.buckets_of", "%s / %s Eimer", "%s / %s buckets"),
    ("unit.{}.minutes", "%s min", "%s min"),
    ("unit.{}.hours", "%s h", "%s h"),

    ("gauge.{}.mass", "Masse", "Mass"),
    ("gauge.{}.grown", "Gewachsen", "Grown"),
    ("gauge.{}.energy", "Strom", "Power"),
    ("gauge.{}.lasers", "Bohrlaser", "Mining lasers"),
    ("gauge.{}.heat", "Hitze", "Heat"),
    ("gauge.{}.ignition", "Zündung", "Ignition"),
    ("gauge.{}.planets", "Planeten", "Planets"),
    ("gauge.{}.catch", "Fang", "Catch"),
    ("gauge.{}.food", "Futter", "Food"),
    ("gauge.{}.ores", "Erze", "Ores"),
    ("gauge.{}.progress", "Fortschritt", "Progress"),
    ("gauge.{}.depth", "Tiefe", "Depth"),
    ("gauge.{}.unrest", "Unruhe", "Unrest"),
    ("gauge.{}.water", "Wasser", "Water"),
    ("gauge.{}.compost", "Dünger", "Compost"),
    ("gauge.{}.ripe", "Reife Früchte", "Ripe fruit"),
    ("gauge.{}.output", "Erzeugt", "Output"),
    ("gauge.{}.resonance", "Resonanz", "Resonance"),
    ("gauge.{}.crystals", "Kristalle", "Crystals"),
    ("gauge.{}.warmth", "Wärme", "Warmth"),
    ("gauge.{}.pressure", "Druck", "Pressure"),
    ("gauge.{}.flux_in", "Hinein", "Input"),
    ("gauge.{}.flux_out", "Hinaus", "Output"),
    ("gauge.{}.flux_stored", "Gespeichert", "Stored"),
    ("gauge.{}.people", "Einwohner", "Citizens"),
    ("gauge.{}.happiness", "Zufriedenheit", "Happiness"),
    ("gauge.{}.made", "Hergestellt", "Made"),
    ("gauge.{}.mobs", "Monster", "Mobs"),
    ("gauge.{}.shimmer", "Schimmer", "Shimmer"),
    ("gauge.{}.waiting", "Warten", "Waiting"),
    ("gauge.{}.light", "Sternenlicht", "Starlight"),
    ("gauge.{}.watch", "Traum", "Dream"),
    ("gauge.{}.metal", "Metall", "Metal"),
    ("gauge.{}.ants", "Ameisen", "Ants"),
    ("gauge.{}.chests", "Kisten", "Chests"),
    ("gauge.{}.health", "Leben", "Health"),
    ("gauge.{}.giants", "Riesen", "Giants"),
    ("gauge.{}.animals", "Tiere", "Animals"),
    ("gauge.{}.slimes", "Fleißige Schleime", "Busy slimes"),
    ("gauge.{}.brood", "Brut", "Brood"),
    ("gauge.{}.places", "Belegte Plätze", "Places used"),
    ("gauge.{}.catchers", "Fangen gerade", "Catching now"),
    ("gauge.{}.reserve", "Reserve", "Reserve"),

    ("status.{}.asleep", "Schläft, ihr Gebiet ist nicht geladen", "Asleep, its area is not loaded"),
    ("status.{}.asleep_hint", "Damit sie weiterläuft, muss jemand in der Nähe sein oder das Gebiet dauerhaft geladen bleiben.",
     "To keep it running, someone has to be near or the area has to stay loaded."),
    ("status.{}.runs_out", "%s nur noch %s min", "%s only lasts %s min"),
    ("status.{}.unreadable", "Passt nicht zu dieser Version der Zentrale", "Does not match this version of Sky Control"),
    ("status.{}.lasers_powerless", "%s von %s Lasern ohne Strom", "%s of %s lasers without power"),
    ("status.{}.lasers_full", "%s von %s Lasern sind voll", "%s of %s lasers are full"),
    ("status.{}.no_bait", "Kein Köder, fängt nur Kleines", "No bait, only small catches"),
    ("status.{}.towers_powerless", "%s von %s Türmen ohne Strom", "%s of %s towers without power"),
    ("status.{}.dock_empty", "Kein Leviathan am Steg", "No leviathan at the dock"),
    ("status.{}.dock_hungry", "%s hat Hunger", "%s is hungry"),
    ("status.{}.dock_fed", "%s, Stufe %s, ist satt", "%s, level %s, is fed"),
    ("status.{}.nest_done", "Ein Ei liegt bereit", "An egg is ready"),
    ("status.{}.nest_empty", "Es fehlt ein Paar", "Needs a pair"),
    ("status.{}.nest_breeding", "Brütet", "Breeding"),
    ("status.{}.rift_breaking", "Der Riss bricht gleich", "The rift is about to break"),
    ("status.{}.rift_open", "Offen, Tiefe %s", "Open, depth %s"),
    ("status.{}.rift_starved", "Zu wenig Strom für alle Geräte", "Not enough power for every device"),
    ("status.{}.rift_closed", "Geschlossen", "Closed"),
    ("status.{}.rift_opening", "Öffnet sich gleich", "About to open"),
    ("status.{}.rift_locked", "Diese Epoche ist noch gesperrt", "This epoch is still locked"),
    ("status.{}.tree_growing", "Wächst", "Growing"),
    ("status.{}.tree_complete", "Ausgewachsen", "Fully grown"),
    ("status.{}.tree_reshaping", "Formt sich um", "Changing shape"),
    ("status.{}.tree_thirsty", "Hat Durst", "Needs water"),
    ("status.{}.tree_hungry", "Braucht Dünger", "Needs compost"),
    ("status.{}.baskets_full", "%s von %s Körben sind voll", "%s of %s baskets are full"),
    ("status.{}.tree_cuts", "%s Schnitte übrig", "%s cuts left"),
    ("status.{}.island_unclaimed", "%s wartet auf dich", "%s is waiting for you"),
    ("status.{}.island_docked", "%s, Stufe %s", "%s, level %s"),
    ("status.{}.island_none", "Keine Insel angedockt", "No island docked"),
    ("status.{}.island_hauling", "Zieht heran: %s", "Hauling in: %s"),
    ("status.{}.storm_no_dust", "Mit Wolkenstaub wächst der Sturm schneller", "Cloud dust makes the storm grow faster"),
    ("status.{}.flux_no_plug", "Kein Stecker speist das Netz", "No plug feeds the network"),
    ("status.{}.flux_no_point", "Kein Punkt nimmt Strom ab", "No point takes power"),
    ("status.{}.flux_running", "Verteilt Strom", "Distributing power"),
    ("status.{}.city_busy", "Arbeitet an Aufträgen", "Working on orders"),
    ("status.{}.city_done", "Alle Aufträge erledigt", "All orders done"),
    ("status.{}.city_waiting", "Bereitet Aufträge vor", "Preparing orders"),
    ("status.{}.city_stuck", "Kommt nicht weiter: %s", "Stuck on %s"),
    ("status.{}.city_missing", "Für %s fehlt: %s", "%s is missing: %s"),
    ("status.{}.city_wish", "Die Bürger wünschen sich: %s", "The citizens wish for: %s"),
    ("status.{}.loom_no_spell", "Kein Zauber gewebt", "No spell woven"),
    ("status.{}.loom_spells", "Zauber am Himmel: %s", "Spells in the sky: %s"),
    ("status.{}.heart_collect", "Sammelt", "Collecting"),
    ("status.{}.heart_ready", "Bereit zum Zünden", "Ready to ignite"),
    ("status.{}.heart_starved", "Ritual hat zu wenig Strom", "The ritual lacks power"),
    ("status.{}.heart_flicker", "Eine Säule flackert, berühre sie", "A pillar flickers, touch it"),
    ("status.{}.heart_ritual", "Das Ritual läuft", "The ritual is running"),
    ("status.{}.heart_alight", "Leuchtet", "Alight"),
    ("status.{}.heart_dark", "Sockel ist leer", "The pedestal is empty"),
    ("status.{}.eyes_empty", "Hat noch keinen Zauber", "Has no spell yet"),
    ("status.{}.eye", "Zaubert von selbst", "Casting by itself"),
    ("status.{}.eyes", "%s Augen zaubern", "%s eyes are casting"),
    ("status.{}.foundry_open", "Dem Tiegel fehlen %s Blöcke", "The crucible is missing %s blocks"),
    ("status.{}.house_organ", "%s: %s", "%s: %s"),
    ("status.{}.offshoot", "Arbeitet", "Working"),
    ("status.{}.offshoots", "%s Ableger arbeiten", "%s offshoots working"),
    ("status.{}.offshoots_full", "%s von %s sind voll", "%s of %s are full"),
    ("status.{}.ants_no_queen", "Noch keine Königin", "No queen yet"),
    ("status.{}.ants_busy", "Das Volk arbeitet", "The colony is working"),
    ("status.{}.ants_idle", "Nichts zu tun", "Nothing to do"),
    ("status.{}.ants_hungry", "Hungrig, sehr langsam", "Hungry, very slow"),
    ("status.{}.ants_chamber", "%s: %s", "%s: %s"),
    ("status.{}.kraken_no_chest", "Kennt noch keine Kiste", "Knows no chest yet"),
    ("status.{}.kraken_no_table", "Braucht eine Werkbank", "Needs a crafting table"),
    ("status.{}.golem_none", "Hier schläft noch kein Golem", "No golem sleeps here yet"),
    ("status.{}.golem_away", "Ist unterwegs", "Is out hunting"),
    ("status.{}.golem_fallen", "Kam geschlagen zurück", "Came back beaten"),
    ("status.{}.giant_no_giant", "Noch kein Riese im Nest", "No giant in the nest yet"),
    ("status.{}.giant_no_soil", "Kein Waldboden am Nest", "No forest soil at the nest"),
    ("status.{}.giant_paused", "Macht Pause", "Taking a break"),
    ("status.{}.giant_full", "Alles voll, Kiste fehlt", "Everything is full, needs a chest"),
    ("status.{}.giant_no_seeds", "Keine Saat ausgewählt", "No seeds chosen"),
    ("status.{}.giant_out_of_seeds", "Saat ist aus", "Out of seeds"),
    ("status.{}.giant_no_space", "Zu wenig Platz für Bäume", "Not enough room for trees"),
    ("status.{}.giant_fine", "Der Wald gedeiht", "The forest thrives"),
    ("status.{}.pasture_empty", "Noch keine Tiere", "No animals yet"),
    ("status.{}.pasture_fine", "%s Tiere auf der Weide", "%s animals on the pasture"),
    ("status.{}.pasture_no_chest", "Kiste am Anker fehlt", "No chest at the anchor"),
    ("status.{}.pasture_jammed", "Die Kiste ist voll", "The chest is full"),
    ("status.{}.slimes_none", "Noch kein Schleim", "No slime yet"),
    ("status.{}.slimes_working", "%s von %s Schleimen arbeiten", "%s of %s slimes working"),
    ("status.{}.slimes_full", "%s von %s Gläsern sind voll", "%s of %s jars are full"),
    ("status.{}.slimes_waiting", "Wartet auf Zutaten", "Waiting for ingredients"),
    ("status.{}.slimes_breeding", "Im Zuchtbecken wird gekreuzt", "The breeding tank is busy"),
    ("status.{}.reef_dry", "Kein Wasser im Becken", "No water in the tank"),
    ("status.{}.reef_asleep", "Schläft, ein anderes Riff wirkt", "Asleep, another reef is active"),
    ("status.{}.reef_no_bonus", "Noch kein Bonus aktiv", "No bonus active yet"),
    ("status.{}.reef_bonus", "1 Bonus aktiv", "1 bonus active"),
    ("status.{}.reef_bonuses", "%s Boni aktiv", "%s bonuses active"),
    ("status.{}.reef_no_food", "Der Brut fehlt Traumfutter", "The brood needs dream food"),
    ("status.{}.reef_fry_full", "Kein Platz mehr für Junge", "No room for more fry"),
    ("status.{}.catcher_no_sky", "Kein freier Himmel", "No open sky"),
    ("status.{}.catcher_no_bottles", "Keine leeren Flaschen", "No empty bottles"),
    ("status.{}.catcher_full", "Alle Flaschen sind voll", "All bottles are full"),
    ("status.{}.catcher_catching", "Fängt Wetter", "Catching weather"),
    ("status.{}.mixer_empty", "Wartet auf Wetterflaschen", "Waiting for weather bottles"),
    ("status.{}.mixer_clash", "Flaschen vertragen sich nicht", "These bottles do not mix"),
    ("status.{}.mixer_strongest", "Stärker geht es nicht", "Cannot get any stronger"),
    ("status.{}.mixer_needs_stir", "Zutat zum Verrühren fehlt", "Needs something to stir in"),
    ("status.{}.mixer_full", "Kein Platz für Fertiges", "No room for the result"),
    ("status.{}.mixer_working", "Mischt Wetter", "Mixing weather"),

    ("{}.configuration.title", "Himmelszentrale", "Sky Control"),
    ("{}.configuration.section.himmelszentrale.server.toml", "Welt", "World"),
    ("{}.configuration.section.himmelszentrale.server.toml.title", "Welt", "World"),
    ("{}.configuration.section.himmelszentrale.client.toml", "Anzeige", "Display"),
    ("{}.configuration.section.himmelszentrale.client.toml.title", "Anzeige", "Display"),
    ("{}.configuration.low_minutes", "Knapp ab (Minuten)", "Low below (minutes)"),
    ("{}.configuration.alerts", "Meldungen", "Alerts"),
    ("{}.configuration.alert_volume", "Lautstärke der Meldung", "Alert volume"),
    ("{}.configuration.island_map", "Inselkarte auf großen Bildschirmen", "Island map on large screens"),
    ("{}.configuration.page_seconds", "Sekunden je Seite", "Seconds per page"),
    ("{}.configuration.view_distance", "Sichtweite der Bildschirme", "Screen view distance"),
]
# Name, davor, Symbol, Rahmen, Titel, Beschreibung (deutsch, dann englisch)
FORTSCHRITTE = [
    ("root", None, "tablet", "task", "Himmelszentrale", "Wirf einen Blick in die Zentrale",
     "Sky Control", "Take a look at the control center"),
    ("big_screen", "root", "screen", "task", "Großes Kino", "Bau einen Bildschirm aus mindestens sechs Tafeln",
     "The Big Picture", "Build a screen from at least six panels"),
    ("all_well", "root", "screen", "goal", "Alles läuft", "Lass mindestens fünf Anlagen laufen, ohne dass eine etwas braucht",
     "All Is Well", "Have at least five machines running with none of them needing anything"),
]

# ---------------------------------------------------------------- Texturen
NACHT, NACHT_HELL = (13, 17, 34), (26, 33, 63)
METALL, METALL_HELL, METALL_DUNKEL = (52, 60, 96), (84, 95, 142), (32, 38, 66)
GOLD, GOLD_HELL, GOLD_DUNKEL = (231, 183, 90), (255, 226, 150), (160, 112, 48)


def mische(a, b, t):
    return tuple(round(x + (y - x) * t) for x, y in zip(a, b))


def bild(pfad, malen, breite=16, hoehe=16):
    z = random.Random(pfad)
    b = Image.new("RGBA", (breite, hoehe))
    for y in range(hoehe):
        for x in range(breite):
            f = malen(x, y, z)
            b.putpixel((x, y), (0, 0, 0, 0) if f is None else f if len(f) == 4 else (*f, 255))
    ziel = ASSETS / f"textures/{pfad}.png"
    ziel.parent.mkdir(parents=True, exist_ok=True)
    b.save(ziel)


def glas(x, y, z):
    """Nahtlos, damit man in der Wand keine Tafeln zählt."""
    return NACHT


def rahmen(x, y, z):
    """Goldene Leiste, längs gestreift. Benutzt wird nur ein Streifen davon."""
    return (GOLD_HELL, GOLD, GOLD, GOLD_DUNKEL)[y % 4]


def ruecken(x, y, z):
    if x in (0, 15) or y in (0, 15):
        return METALL_DUNKEL
    if x in (1, 14) and y in (1, 14):
        return GOLD
    if 4 <= x <= 11 and y in (4, 6, 8, 10):
        return NACHT
    return mische(METALL, METALL_HELL, 0.4 if x == 1 or y == 1 else z.random() * 0.2)


TABLET = """
................
..gggggggggggg..
.gHHHHHHHHHHHHg.
.gHnnnnnnnnnnHg.
.gHnGGnnnnnnnHg.
.gHnnnnnnnnrnHg.
.gHnTTTTTTnnnHg.
.gHnnnnnnnnnnHg.
.gHnGGGnnnnnnHg.
.gHnnnnnnnnynHg.
.gHnTTTTnnnnnHg.
.gHnnnnnnnnnnHg.
.gHHHHHHHHHHHHg.
.gddddddddddddg.
..gggggggggggg..
................
""".split()
TABLETFARBEN = {"g": GOLD, "H": METALL, "n": NACHT, "d": GOLD_DUNKEL, "G": (111, 208, 140), "T": (111, 168, 255), "r": (255, 107, 107),
                "y": (255, 200, 87)}


def tablet(x, y, z):
    zeichen = TABLET[y][x]
    if zeichen == "g" and (y == 1 or x == 1):
        return GOLD_HELL
    return TABLETFARBEN.get(zeichen)


# 8x8 Zeichen: Haken, Achtung, Kreuz, Pause, Mond, Blitz, stumme Glocke, Uhr
ZEICHEN = [
    "........ .......# ......## #....##. ##..##.. .####... ..##.... ........",
    "...##... ...##... ..#..#.. ..####.. .##..##. .######. ###..### ........",
    ".#....#. ###..### .######. ..####.. ..####.. .######. ###..### .#....#.",
    "........ .##..##. .##..##. .##..##. .##..##. .##..##. .##..##. ........",
    "..###... .##..... ##...... ##...... ##.....# .##...## ..#####. ........",
    "...###.. ..###... .###.... .######. ...###.. ..###... .##..... .#......",
    "#..##... .#####.. .##.###. .###.##. .####.#. .#####.. ######.. ...##..#",
    "..####.. .#..#.#. #...#..# #...#..# #...##.# #......# .#....#. ..####..",
]
# Das Ausrufezeichen steht frei im Dreieck, sonst liest man es von weitem nicht.
ZEICHEN[1] = "...##... ..####.. ..#..#.. .##..##. .##..##. ######## ###..### ########"


def zeichen(x, y, z):
    return (255, 255, 255) if ZEICHEN[x // 8].split()[y][x % 8] == "#" else None


# ---------------------------------------------------------------- Modelle
TIEFE = 2


def flaechen(von, bis, textur, seiten="north south east west up down", uv=None):
    return {"from": von, "to": bis, "faces": {s: {"texture": f"#{textur}", **({"uv": uv} if uv else {})} for s in seiten.split()}}


def modelle():
    t = lambda n: f"{ID}:block/{n}"  # noqa: E731
    z0 = 16 - TIEFE
    # Blick nach Norden: Das Bild liegt auf der Nordseite, rechts vom Betrachter ist Westen.
    texturen = {"particle": t("back"), "glass": t("glass"), "back": t("back"), "frame": t("frame")}
    tafel = {"from": [0, 0, z0], "to": [16, 16, 16], "faces": {
        # Die schmalen Seiten verdeckt immer der Rahmen oder die Tafel daneben.
        "north": {"texture": "#glass"}, "south": {"texture": "#back", "cullface": "south"}}}
    schreibe(ASSETS / "models/block/screen.json", {"parent": "minecraft:block/block", "textures": texturen, "elements": [tafel]})
    v = z0 - 0.4
    quer = [0, 1, 16, 2]
    leisten = {
        "up": flaechen([0, 15, v], [16, 16, 16], "frame", uv=quer),
        "down": flaechen([0, 0, v], [16, 1, 16], "frame", uv=quer),
        "left": flaechen([15, 0, v], [16, 16, 16], "frame", uv=quer),
        "right": flaechen([0, 0, v], [1, 16, 16], "frame", uv=quer),
    }
    for seite, leiste in leisten.items():
        schreibe(ASSETS / f"models/block/screen_{seite}.json", {"textures": texturen, "elements": [leiste]})
    drehung = {"north": 0, "east": 90, "south": 180, "west": 270}
    teile = []
    for richtung, y in drehung.items():
        dreh = {"y": y} if y else {}
        teile.append({"when": {"facing": richtung}, "apply": {"model": t("screen"), **dreh}})
        for seite in leisten:
            teile.append({"when": {"facing": richtung, seite: "true"}, "apply": {"model": t(f"screen_{seite}"), **dreh}})
    schreibe(ASSETS / "blockstates/screen.json", {"multipart": teile})
    # Als Gegenstand mit angedeutetem Bild, sonst wäre er nur eine dunkle Platte.
    def lampe(x0, y0, x1, y1, textur):
        return flaechen([x0, y0, z0 - 0.2], [x1, y1, z0], textur, uv=[0, 0, 1, 1])
    schreibe(ASSETS / "models/item/screen.json", {
        "parent": "minecraft:block/block", "textures": {**texturen, **{n: t(n) for n in ("green", "blue", "gold", "red")}},
        "elements": [tafel, *leisten.values(), lampe(5, 11, 13, 13, "gold"), lampe(9, 7, 13, 9, "green"), lampe(3, 7, 7, 9, "blue"),
                     lampe(9, 3, 13, 5, "blue"), lampe(3, 3, 7, 5, "red")],
        "display": {"gui": {"rotation": [12, 205, 0], "translation": [2.6, 0, 0], "scale": [0.88] * 3},
                    "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, -7], "scale": [1] * 3},
                    "ground": {"translation": [0, 3, 0], "scale": [0.4] * 3},
                    "firstperson_righthand": {"rotation": [0, 195, 0], "translation": [2, 3, 0], "scale": [0.28] * 3},
                    "thirdperson_righthand": {"rotation": [75, 180, 0], "translation": [0, 2.5, 0], "scale": [0.375] * 3}}})
    schreibe(ASSETS / "models/item/tablet.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{ID}:item/tablet"},
        "display": {"firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.45] * 3}}})
    schreibe(ASSETS / "font/icons.json", {"providers": [{
        "type": "bitmap", "file": f"{ID}:font/icons.png", "ascent": 8, "height": 8, "chars": ["".join(chr(0xE000 + i) for i in range(8))]}]})


# ---------------------------------------------------------------- Daten
def daten():
    # Früh bezahlbar: Die Zentrale soll von Anfang an helfen.
    schreibe(DATA / "recipe/screen.json", {
        "type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["CGC", "GRG", "CLC"],
        "key": {"C": {"tag": "c:ingots/copper"}, "G": {"tag": "c:glass_blocks/cheap"}, "R": {"tag": "c:dusts/redstone"},
                "L": {"item": "minecraft:glowstone_dust"}},
        "result": {"id": f"{ID}:screen", "count": 4}})
    schreibe(DATA / "recipe/tablet.json", {
        "type": "minecraft:crafting_shaped", "category": "misc", "pattern": [" S ", "IRI", " I "],
        "key": {"S": {"item": f"{ID}:screen"}, "I": {"tag": "c:ingots/iron"}, "R": {"tag": "c:dusts/redstone"}},
        "result": {"id": f"{ID}:tablet", "count": 1}})
    schreibe(DATA / "loot_table/blocks/screen.json", {
        "type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{ID}:screen"}],
                                              "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    schreibe(ZIEL / "data/minecraft/tags/block/mineable/pickaxe.json", {"values": [f"{ID}:screen"]})
    for rezept, ausloeser in (("screen", {"tag": "c:dusts/redstone"}), ("tablet", {"item": f"{ID}:screen"})):
        was = "#" + ausloeser["tag"] if "tag" in ausloeser else ausloeser["item"]
        schreibe(DATA / f"advancement/recipes/{rezept}.json", {
            "parent": "minecraft:recipes/root",
            "criteria": {"has": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": was}]}},
                         "known": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipe": f"{ID}:{rezept}"}}},
            "requirements": [["has", "known"]], "rewards": {"recipes": [f"{ID}:{rezept}"]}})
    for name, eltern, symbol, art, *texte in FORTSCHRITTE:
        anzeige = {"icon": {"id": f"{ID}:{symbol}"}, "title": {"translate": f"advancements.{ID}.{name}"},
                   "description": {"translate": f"advancements.{ID}.{name}.description"}, "frame": art}
        inhalt = {"display": anzeige, "criteria": {"done": {"trigger": "minecraft:impossible"}}}
        if eltern:
            inhalt["parent"] = f"{ID}:{eltern}"
        else:
            anzeige["background"] = f"{ID}:textures/block/back.png"
        schreibe(DATA / f"advancement/{name}.json", inhalt)


def main():
    shutil.rmtree(ASSETS, ignore_errors=True)
    for ordner in ("recipe", "loot_table", "advancement"):
        shutil.rmtree(DATA / ordner, ignore_errors=True)
    for name, malen in {"glass": glas, "frame": rahmen, "back": ruecken}.items():
        bild(f"block/{name}", malen)
    for name, farbe in {"green": (111, 208, 140), "blue": (111, 168, 255), "gold": GOLD, "red": (255, 107, 107)}.items():
        bild(f"block/{name}", lambda x, y, z, f=farbe: f)
    bild("item/tablet", tablet)
    bild("font/icons", zeichen, 64, 8)
    modelle()
    daten()
    sprachen = [{}, {}]
    for schluessel, *worte in TEXTE:
        for sprache, wort in zip(sprachen, worte):
            assert schluessel.format(ID) not in sprache, schluessel
            sprache[schluessel.format(ID)] = wort
    for name, _, _, _, *texte in FORTSCHRITTE:
        for sprache, (titel, text) in zip(sprachen, (texte[:2], texte[2:])):
            sprache[f"advancements.{ID}.{name}"], sprache[f"advancements.{ID}.{name}.description"] = titel, text
    schreibe(ASSETS / "lang/de_de.json", sprachen[0])
    schreibe(ASSETS / "lang/en_us.json", sprachen[1])


if __name__ == "__main__":
    main()
