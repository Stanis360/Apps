#!/usr/bin/env python3
"""Rechnet die erzeugten Daten nach: Reihenfolge der Hallen, Erreichbarkeit, Vermehrung, Netzkreise, Schreibfehler.

Braucht die Jars von Minecraft, NeoForge und AE2 (werden nach ~/.cache/bunkerwerk geholt) und scipy.
Aufruf: python3 tools/pruefen.py [-v]
"""
import itertools
import json
import subprocess
import sys
import zipfile
from collections import defaultdict
from pathlib import Path

sys.dont_write_bytecode = True
HIER = Path(__file__).resolve().parent
sys.path.insert(0, str(HIER))
from inhalt import hallen, vorkommen  # noqa: E402

QUELLE = HIER.parent / "src/generated/resources"
LAGER = Path.home() / ".cache/bunkerwerk"
JARS = {
    "client-1.21.1.jar": "https://piston-data.mojang.com/v1/objects/30c73b1c5da787909b2f73340419fdf13b9def88/client.jar",
    "neoforge-21.1.265-universal.jar": "https://maven.neoforged.net/releases/net/neoforged/neoforge/21.1.265/neoforge-21.1.265-universal.jar",
    "ae2-19.2.17.jar": "https://cdn.modrinth.com/data/XxWD5pD3/versions/kfyIqgJ6/appliedenergistics2-19.2.17.jar",
}
MOD = "bunkerwerk:"
FREI = hallen.FREI
UNBAUBAR = {"hallentuer", "grosses_tor", "bauplanpult", "panzerbeton", "panzerglas", "hallenlampe", "anlagenteil", "weltmaschine"}
# Wie weit der Tunnelbohrer sein darf, wenn n Hallen offen sind (Länge)
WEIT = {0: 0, 1: 16, 2: 16, 3: 48, 4: 96, 5: 96, 6: 96, 7: 192, 8: 192, 9: 192}
# Dinge, die es laut Auftrag ohne Nether, Ende und Monster geben muss
PFLICHT = """blaze_rod ender_pearl quartz netherite_ingot nether_star shulker_shell slime_ball leather string bone gunpowder feather ghast_tear
nether_wart soul_sand netherrack end_stone chorus_fruit prismarine_shard prismarine_crystals phantom_membrane echo_shard dragon_breath wither_skeleton_skull
totem_of_undying elytra heart_of_the_sea nautilus_shell egg honeycomb ink_sac glow_ink_sac rabbit_hide spider_eye turtle_scute sponge
trident saddle name_tag netherite_upgrade_smithing_template milk_bucket honey_bottle experience_bottle skeleton_skull red_sand crying_obsidian vine
dirt clay_ball wheat carrot potato beetroot melon_slice pumpkin sugar_cane cactus bamboo cocoa_beans sweet_berries kelp brown_mushroom red_mushroom
crimson_stem warped_stem obsidian ice glowstone_dust diamond emerald lapis_lazuli""".split() + [
    f"{b}_log" for b in "oak spruce birch jungle acacia dark_oak mangrove cherry".split()] + [
    f"{f}_{x}" for f in "white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black".split() for x in ("dye", "wool", "concrete", "stained_glass")]
AE_FRUEH = "controller drive energy_acceptor terminal crafting_terminal pattern_encoding_terminal pattern_provider crafting_unit item_storage_cell_1k fluix_glass_cable blank_pattern molecular_assembler interface".split()

fehler, hinweise = [], []


def jar(name):
    pfad = LAGER / name
    if not pfad.exists():
        LAGER.mkdir(parents=True, exist_ok=True)
        subprocess.run(["curl", "-sfL", JARS[name], "-o", str(pfad)], check=True)
    return zipfile.ZipFile(pfad)


class R:
    """Einheitliches Rezept: zutaten = [(frozenset Alternativen, Menge)], aus = [(id, erwartete Menge)]"""
    __slots__ = ("name", "ort", "zutaten", "aus", "roh", "immer")

    def __init__(self, name, ort, zutaten, aus, roh=None, immer=()):
        self.name, self.ort, self.zutaten, self.aus, self.roh, self.immer = name, ort, zutaten, aus, roh, immer


def lade():
    tags, rez = defaultdict(list), {}
    namen = set()

    def tagdatei(schluessel, j):
        if j.get("replace"):
            tags[schluessel] = []
        tags[schluessel] += [(v if isinstance(v, str) else v["id"], not isinstance(v, str) and v.get("required") is False) for v in j["values"]]

    for name in JARS:
        z = jar(name)
        for n in z.namelist():
            if not n.endswith(".json"):
                continue
            t = n.split("/")
            if n.startswith("data/") and len(t) > 3:
                if t[2] == "tags" and t[3] in ("item", "fluid"):
                    tagdatei((t[3], f"{t[1]}:" + "/".join(t[4:])[:-5]), json.loads(z.read(n)))
                elif t[2] == "recipe":
                    rez[f"{t[1]}:" + "/".join(t[3:])[:-5]] = json.loads(z.read(n))
            elif n.startswith("assets/") and "/models/item/" in n:
                namen.add(f"{t[1]}:{t[-1][:-5]}")
    for p in (QUELLE / "data").rglob("*.json"):
        t = p.relative_to(QUELLE / "data").parts
        if t[1] == "tags" and t[2] in ("item", "fluid"):
            tagdatei((t[2], f"{t[0]}:" + "/".join(t[3:])[:-5]), json.loads(p.read_text("utf8")))
        elif t[1] == "recipe":
            rez[f"{t[0]}:" + "/".join(t[2:])[:-5]] = json.loads(p.read_text("utf8"))
    return tags, rez, namen


def main():
    inhalt = json.loads((QUELLE / "bunkerwerk/inhalt.json").read_text("utf8"))
    tags, roh, namen = lade()
    eigene_items = {MOD + g["id"] for g in inhalt["gegenstaende"]}
    eigene_bloecke = {MOD + b["id"] for b in inhalt["bloecke"]}
    maschinen = {m["id"]: m for m in inhalt["maschinen"]}
    anlagen = {a[0] for a in hallen.anlagen()}
    fluide = {MOD + f["id"] for f in inhalt["fluide"]} | {"minecraft:water", "minecraft:lava"}
    namen |= eigene_items | eigene_bloecke | {MOD + m for m in maschinen} | {MOD + a for a in anlagen}
    cache = {}

    def auf(tag, pfad=()):
        if tag in cache:
            return cache[tag]
        if tag in pfad:
            return frozenset()
        s = set()
        if ("item", tag) not in tags:
            return frozenset()
        for w, _ in tags["item", tag]:
            s |= auf(w[1:], (*pfad, tag)) if w.startswith("#") else {w}
        cache[tag] = frozenset(s)
        return cache[tag]

    def zut(j):
        if isinstance(j, list):
            return frozenset().union(*map(zut, j))
        if "item" in j:
            return frozenset([j["item"]])
        if "tag" in j:
            return auf(j["tag"])
        if j.get("type") == "neoforge:difference":
            return zut(j["base"]) - zut(j["subtracted"])
        return frozenset()

    # ---- unsere Tags: zeigen sie auf etwas? ----
    for (art, tag), werte in tags.items():
        for w, optional in werte:
            if art == "item" and w.startswith(MOD) and w not in namen:
                fehler.append(f"Tag {tag}: {w} gibt es nicht")
            if w.startswith("#") and (art, w[1:]) not in tags and not optional and tag.startswith((MOD, "c:")):
                fehler.append(f"Tag {tag}: #{w[1:]} gibt es nicht")

    # ---- Rezepte vereinheitlichen ----
    R_, gleich, netz = [], defaultdict(list), {}
    for name, j in sorted(roh.items()):
        typ, eigen = j["type"], name.startswith(MOD)
        try:
            if typ == MOD + "verarbeitung":
                ein = [(zut(e["zutat"]), e["anzahl"]) for e in j.get("ein", [])] + [(frozenset([f["fluid"]]), f["menge"] / 1000) for f in j.get("fluid_ein", [])]
                aus = [(a["item"], a["anzahl"] * a["chance"]) for a in j.get("aus", [])] + [(f["fluid"], f["menge"] / 1000) for f in j.get("fluid_aus", [])]
                r = R(name, j["maschine"], ein, aus, j)
                grenzen = (len(j.get("ein", [])) <= 6, len(j.get("fluid_ein", [])) <= 2, len(j.get("aus", [])) <= 4, len(j.get("fluid_aus", [])) <= 2)
                if not all(grenzen) or not aus or not ein:
                    fehler.append(f"{name}: zu viele oder keine Ein-/Ausgaben")
                for e in j.get("ein", []):
                    for e2 in j.get("ein", []):
                        if e is not e2 and zut(e["zutat"]) & zut(e2["zutat"]):
                            fehler.append(f"{name}: zwei Zutaten überschneiden sich")
                for f in j.get("fluid_ein", []) + j.get("fluid_aus", []):
                    if f["fluid"] not in fluide:
                        fehler.append(f"{name}: Flüssigkeit {f['fluid']} gibt es nicht")
                if j["maschine"] not in maschinen:
                    fehler.append(f"{name}: Maschine fehlt")
                gleich[j["maschine"]].append(r)
                if j["netz"]:
                    ziel = aus[0][0]
                    if ziel in netz:
                        fehler.append(f"{ziel}: zwei Netzrezepte {netz[ziel].name}, {name}")
                    netz[ziel] = r
                if any(not 20 <= j[k] <= m for k, m in (("zeit", 1200), ("fe", 4000))):
                    fehler.append(f"{name}: zeit/fe außerhalb")
            elif typ == "minecraft:crafting_shaped":
                zahl = defaultdict(int)
                for c in "".join(j["pattern"]):
                    if c != " ":
                        zahl[c] += 1
                if set(zahl) != set(j["key"]) or len({len(p) for p in j["pattern"]}) != 1:
                    fehler.append(f"{name}: Muster und Belegung passen nicht")
                r = R(name, "hand", [(zut(j["key"][c]), n) for c, n in zahl.items()], [(j["result"]["id"], j["result"].get("count", 1))])
            elif typ == "minecraft:crafting_shapeless":
                r = R(name, "hand", [(zut(z), 1) for z in j["ingredients"]], [(j["result"]["id"], j["result"].get("count", 1))])
            elif typ in ("minecraft:smelting", "minecraft:blasting", "minecraft:smoking", "minecraft:campfire_cooking", "minecraft:stonecutting"):
                r = R(name, "hand", [(zut(j["ingredient"]), 1)], [(j["result"]["id"], j["result"].get("count", 1))])
            elif typ == "minecraft:smithing_transform":
                r = R(name, "hand", [(zut(j[k]), 1) for k in ("template", "base", "addition")], [(j["result"]["id"], 1)])
            elif typ == "ae2:inscriber":
                ein = j["ingredients"]
                press = j["mode"] == "inscribe"
                r = R(name, "ae2:inscriber", [(zut(v), 1) for k, v in ein.items() if k == "middle" or not press],
                      [(j["result"]["id"], j["result"].get("count", 1))], immer=[zut(v) for k, v in ein.items() if k != "middle" and press])
            elif typ == "ae2:transform" and j.get("circumstance", {}).get("type") != "explosion":
                r = R(name, "hand", [(zut(z), 1) for z in j["ingredients"]], [(j["result"]["id"], j["result"].get("count", 1))])
            elif typ == "ae2:charger":
                r = R(name, "ae2:charger", [(zut(j["ingredient"]), 1)], [(j["result"]["id"], j["result"].get("count", 1))])
            else:
                continue
        except (KeyError, AttributeError) as e:
            if eigen:
                fehler.append(f"{name}: {e!r}")
            continue
        if eigen:
            for z, n in r.zutaten:
                if not z:
                    fehler.append(f"{name}: Zutat ohne Gegenstand")
                fehler.extend(f"{name}: {x} gibt es nicht" for x in z if x not in namen and x not in fluide)
            fehler.extend(f"{name}: Ergebnis {x} gibt es nicht" for x, _ in r.aus if x not in namen and x not in fluide)
        # Baupläne bleiben liegen, Eimer kommen zurück
        fest = [(z, n) for z, n in r.zutaten if any(x.startswith(MOD + "bauplan_") for x in z)]
        r.zutaten = [(z, n) for z, n in r.zutaten if (z, n) not in fest]
        r.immer = [*r.immer, *(z for z, _ in fest)]
        if all(z for z, _ in r.zutaten):
            R_.append(r)

    werkbank_streit(roh, zut)

    # ---- gleiche Eingaben je Maschine ----
    teilmengen = 0
    for m, liste in gleich.items():
        for a, b in itertools.combinations(liste, 2):
            klein, gross = sorted((a, b), key=lambda r: len(r.zutaten))
            if all(any(z & z2 for z2, _ in gross.zutaten) for z, _ in klein.zutaten):
                if len(klein.zutaten) == len(gross.zutaten):
                    fehler.append(f"{m}: gleiche Eingaben in {a.name} und {b.name}")
                else:
                    teilmengen += 1
                    if "-v" in sys.argv:
                        print("  Teilmenge:", klein.name[11:], "<", gross.name[11:])
    for m in maschinen:
        if len(gleich[m]) < 4:
            fehler.append(f"{m}: nur {len(gleich[m])} Rezepte")
    hinweise.append(f"{teilmengen} Rezeptpaare, bei denen eines alle Zutaten des anderen enthält (das mit mehr Zutaten muss Vorrang haben)")

    # ---- Netzkreise ----
    farbe = {}

    def tief(x, pfad):
        if farbe.get(x) == 2 or x not in netz:
            return
        if farbe.get(x) == 1:
            fehler.append("Netzkreis: " + " <- ".join(pfad[pfad.index(x):] + [x]))
            return
        farbe[x] = 1
        for z, _ in netz[x].zutaten:
            for y in z:
                tief(y, pfad + [x])
        farbe[x] = 2

    sys.setrecursionlimit(9999)
    for x in netz:
        tief(x, [])

    # ---- Erreichbarkeit ----
    start = {"minecraft:" + x for x in "cobblestone water dirt gravel".split()} | {MOD + "brecher", MOD + "lichtbogenofen"} | {s["item"] for s in inhalt["startkiste"]}
    fehler.extend(f"Startkiste: {x} gibt es nicht" for x in start if x not in namen and x not in fluide)
    preise = {h["id"]: [p["item"] for p in h["preis"]] for h in inhalt["hallen"]}
    nutzt = defaultdict(list)
    for i, r in enumerate(R_):
        for z in [z for z, _ in r.zutaten] + list(r.immer):
            for x in z:
                nutzt[x].append(i)
        nutzt[r.ort if ":" in r.ort else MOD + r.ort].append(i)

    def erreichbar(offen, bekannt=()):
        da, stapel = set(bekannt), []

        def dazu(x):
            if x not in da:
                da.add(x)
                stapel.append(x)

        n = len(offen)
        for x in start:
            dazu(x)
        for h in offen:
            dazu(MOD + "bauplan_" + h)
        stapel += list(bekannt)

        def geht(r):
            if r.ort in maschinen:
                if maschinen[r.ort]["halle"] not in offen or MOD + r.ort not in da:
                    return False
            elif r.ort != "hand" and r.ort not in da:
                return False
            return all(not z.isdisjoint(da) for z, _ in r.zutaten) and all(not z.isdisjoint(da) for z in r.immer)

        while stapel:
            x = stapel.pop()
            if x == MOD + "tunnelbohrer":
                for teil in inhalt["bohrer"]:
                    if teil["ab"] <= WEIT[n]:
                        for f in teil["funde"]:
                            dazu(f["item"])
            if x == MOD + "schrottschacht":
                for f in inhalt["schrott"]:
                    dazu(f["item"])
            if x == MOD + "tiefbrunnen":
                for f in inhalt["brunnen"]:
                    dazu(f["fluid"])
            for i in nutzt.get(x, ()):
                if geht(R_[i]):
                    for y, _ in R_[i].aus:
                        dazu(y)
        return da

    def fehlt_kette(ziel, da, tiefe=3):
        """Woran es hängt, für die Fehlermeldung."""
        out, x = [], ziel
        for _ in range(tiefe):
            quellen = [r for r in R_ if any(a == x for a, _ in r.aus)]
            if not quellen:
                out.append(f"{x} (kein Rezept)")
                break
            r = min(quellen, key=lambda r: sum(z.isdisjoint(da) for z, _ in r.zutaten))
            weg = [min(z) for z, _ in r.zutaten if z.isdisjoint(da)] + [min(z) for z in r.immer if z.isdisjoint(da)]
            if not weg:
                out.append(f"{x} (Maschine {r.ort})")
                break
            out.append(f"{x} braucht {weg[0]}")
            x = weg[0]
        return "; ".join(out)

    def verlange(dinge, da, wann):
        for x in dinge:
            x = x if ":" in x else MOD + x
            if x not in da:
                fehler.append(f"{wann}: {x} nicht erreichbar: {fehlt_kette(x, da)}")

    halle_masch = defaultdict(list)
    for m in maschinen.values():
        halle_masch[m["halle"]].append(m["id"])
    s0 = erreichbar(())
    verlange(preise["zerlegen"] + "tunnelbohrer schwungrad akku tank leitung werkbeton".split(), s0, "Start")
    s1 = erreichbar(("zerlegen",))
    verlange(preise["schmelzen"] + ["brecher", "muehle", "hammerwerk", "lichtbogenofen"][:3], s1, "nach zerlegen")
    s2 = erreichbar(("zerlegen", "schmelzen"))
    verlange(preise["mechanik"] + "walzwerk drahtzieher legierungsofen giesserei hochofen ultraschallbad kommandopult".split() + ["ae2:" + x for x in AE_FRUEH], s2, "nach schmelzen")
    drei = ("zerlegen", "schmelzen", "mechanik")
    s3 = erreichbar(drei)
    verlange([m for h in drei for m in halle_masch[h]] + "schrottschacht tiefbrunnen erdwaerme dieselblock grossbildschirm motor pumpe heizspule schaltkreis_1 schaltkreis_2 ausbau_2".split(), s3, "nach mechanik")
    tuerware = dict(zip(("chemie", "leben", "baustoffe", "recycling"), ("kunststoff", "naehrsubstrat", "reinraumglas", "altkupfer")))
    stand = {}
    for h in FREI:
        verlange(preise[h], s3, f"Tür {h}")
        s = erreichbar((*drei, h))
        verlange(halle_masch[h] + [tuerware[h]], s, f"nur {h} offen")
        # jede Maschine der Halle hat genug Rezepte ohne die anderen Hallen
        for m in halle_masch[h]:
            geht = sum(all(not z.isdisjoint(s) for z, _ in r.zutaten) for r in gleich[m])
            if geht < 3:
                fehler.append(f"{m}: nur {geht} Rezepte laufen, wenn nur {h} offen ist")
    for folge in itertools.permutations(FREI):
        offen = drei
        for h in folge:
            if frozenset(offen) not in stand:
                stand[frozenset(offen)] = erreichbar(offen)
            verlange(preise[h], stand[frozenset(offen)], f"Reihenfolge {folge}, Tür {h}")
            offen = (*offen, h)
    sieben = (*drei, *FREI)
    s7 = erreichbar(sieben)
    verlange(preise["elektronik"] + ["ausbau_3"], s7, "nach den freien Hallen")
    s8 = erreichbar((*sieben, "elektronik"))
    verlange(preise["hochtechnik"] + halle_masch["elektronik"] + ["gasturbine", "ausbau_4"], s8, "nach elektronik")
    s9 = erreichbar(tuple(hallen.HALLEN))
    verlange(halle_masch["hochtechnik"] + ["plasmakraftwerk", "ausbau_5"] + ["meister_" + h for h in hallen.HALLEN], s9, "am Ende")
    verlange(["minecraft:" + x for x in PFLICHT] + sorted(eigene_items | eigene_bloecke) + [MOD + a for a in anlagen if a not in UNBAUBAR] + sorted(fluide), s9, "am Ende")
    # Elektronik braucht alle vier freien Hallen
    for h in FREI:
        ohne = tuple(x for x in sieben if x != h)
        if all((x in erreichbar(ohne)) for x in preise["elektronik"]):
            hinweise.append(f"Tür elektronik ginge auch ohne {h}")
    for r in R_:
        if r.name.startswith(MOD) and r.ort in maschinen and not all(not z.isdisjoint(s9) for z, _ in r.zutaten):
            fehler.append(f"{r.name}: läuft nie, " + ", ".join(min(z) for z, _ in r.zutaten if z.isdisjoint(s9)))

    # ---- wird alles benutzt? ----
    benutzt = {x for r in R_ for z in [z for z, _ in r.zutaten] + list(r.immer) for x in z} | {x for p in preise.values() for x in p}
    benutzt |= {MOD + f"ausbau_{n}" for n in range(2, 6)} | {MOD + "meister_" + h for h in hallen.HALLEN} | set(inhalt["brennwert"])
    fehler.extend(f"{x} wird nirgends gebraucht" for x in sorted(eigene_items | fluide) if x not in benutzt)

    if "-v" in sys.argv:
        print("  Ohne Netzrezept:", *sorted(x[11:] for x in eigene_items if x not in netz and "bauplan" not in x))
        print("  Nicht erreichbar aus Minecraft:", *sorted(x[10:] for x in namen if x.startswith("minecraft:") and x not in s9))
        print("  Nicht erreichbar aus AE2:", *sorted(x[4:] for x in namen if x.startswith("ae2:") and x not in s9))
    vermehrung(R_)
    kosten(R_, netz, maschinen, preise)

    for h in hinweise:
        print("Hinweis:", h)
    for f in dict.fromkeys(fehler):
        print("FEHLER:", f)
    m = [r for r in R_ if r.ort in maschinen]
    print(f"{len(m)} Maschinenrezepte, {len(netz)} im Netz, {len(eigene_items)} Gegenstände, {len(s9)} Dinge erreichbar, {len(set(fehler))} Fehler")
    sys.exit(bool(fehler))


def werkbank_streit(roh, zut):
    """Zwei Werkbankrezepte mit demselben Muster und überlappenden Zutaten, mindestens eines von uns."""
    formen = defaultdict(list)
    for name, j in roh.items():
        if j["type"] == "minecraft:crafting_shaped":
            zellen = tuple(zut(j["key"][c]) if c != " " else None for p in j["pattern"] for c in p)
            formen[len(j["pattern"]), len(j["pattern"][0]), tuple(z is None for z in zellen)].append((name, zellen))
        elif j["type"] == "minecraft:crafting_shapeless":
            zellen = tuple(sorted((zut(z) for z in j["ingredients"]), key=sorted))
            formen["frei", len(zellen)].append((name, zellen))
    for liste in formen.values():
        for (a, za), (b, zb) in itertools.combinations(liste, 2):
            if (a.startswith(MOD) or b.startswith(MOD)) and all(x is None or x & y for x, y in zip(za, zb)):
                fehler.append(f"Werkbank: {a} und {b} haben dasselbe Muster")


def vermehrung(R_):
    """Gibt es Werte für alle Dinge, bei denen kein Rezept mehr herausgibt als hineingeht? Dann ist Vermehrung unmöglich."""
    import numpy as np
    from scipy.optimize import linprog
    from scipy.sparse import coo_matrix
    dinge, zeilen = {}, []
    nr = lambda x: dinge.setdefault(x, len(dinge))
    gruppen = {}
    for r in R_:
        z = defaultdict(float)
        for x, n in r.aus:
            z[nr(x)] += n
        for alt, n in r.zutaten:
            if len(alt) == 1:
                z[nr(next(iter(alt)))] -= n
            else:
                if alt not in gruppen:
                    gruppen[alt] = nr(("gruppe", alt))
                z[gruppen[alt]] -= n
        zeilen.append((r.name, z))
        # Eimer zurück: kleine Unschärfe, Eimer zählen nicht als Verlust
    for alt, g in gruppen.items():
        for x in alt:
            zeilen.append(("", {g: 1.0, nr(x): -1.0}))
    n, k = len(dinge), len(zeilen)
    # x >= 1 für echte Dinge; Schlupf je Rezept zeigt bei Unlösbarkeit den Übeltäter
    zi, si, w = [], [], []
    for i, (_, z) in enumerate(zeilen):
        for s, v in z.items():
            zi.append(i), si.append(s), w.append(v)
        zi.append(i), si.append(n + i), w.append(-1.0)
    A = coo_matrix((w, (zi, si)), shape=(k, n + k)).tocsr()
    c = np.concatenate([np.zeros(n), np.ones(k)])
    grenzen = [((0 if isinstance(x, tuple) else 1), None) for x in dinge] + [(0, None if name else 0) for name, _ in zeilen]
    e = linprog(c, A_ub=A, b_ub=np.zeros(k), bounds=grenzen, method="highs")
    if e.status != 0:
        fehler.append(f"Vermehrungsprüfung: {e.message}")
        return
    for i, (name, _) in enumerate(zeilen):
        if e.x[n + i] > 1e-6:
            fehler.append(f"Vermehrung möglich über {name}")


def kosten(R_, netz, maschinen, preise):
    """Grobe Maschinenzeit für Türen und Meisterstücke auf Stufe 1, nur zur Ansicht."""
    zeit = defaultdict(float)

    def rechne(x, menge, tiefe=0):
        if x not in netz or tiefe > 40:
            return
        r = netz[x]
        laeufe = menge / max(r.aus[0][1], 1e-9)
        zeit[r.ort] += laeufe * r.roh["zeit"] / 1200
        for z, n in r.zutaten:
            y = next((y for y in sorted(z) if y in netz), min(z))
            rechne(y, laeufe * n, tiefe + 1)

    inhalt = json.loads((QUELLE / "bunkerwerk/inhalt.json").read_text("utf8"))
    ziele = {f"Tür {h['id']}": [(p["item"], p["anzahl"]) for p in h["preis"]] for h in inhalt["hallen"]}
    ziele |= {f"meister_{h}": [(f"{MOD}meister_{h}", 1)] for h in hallen.HALLEN}
    ziele |= {x: [(MOD + x, 1)] for x in ("ausbau_2", "ausbau_3", "ausbau_4", "ausbau_5")}
    if "-v" in sys.argv:
        for name, p in ziele.items():
            zeit.clear()
            for x, n in p:
                rechne(x, n)
            oben = sorted(zeit.items(), key=lambda t: -t[1])[:4]
            print(f"  {name}: längste Maschinen auf Stufe 1: " + ", ".join(f"{m} {t:.0f} min" for m, t in oben))


if __name__ == "__main__":
    main()
