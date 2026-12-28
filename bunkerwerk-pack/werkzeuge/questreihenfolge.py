"""Prüft, ob jede Quest nur verlangt, was zu ihrem Zeitpunkt herstellbar ist.

Aufruf: python3 werkzeuge/questreihenfolge.py rezepte.json [--mods ordner] [--wann item …] [--in halle]
Der Export kennt nicht alle Tags, der Rest wird aus den Jars im Ordner --mods gelesen (sonst /tmp/bw-test/mods).
rezepte.json kommt aus „testserver.sh export“. Die Rezepte von Bunkerwerk selbst kommen immer frisch aus ../bunkerwerk.

Welche Hallen offen sind, ergibt sich aus den Fortschritten bunkerwerk:halle_<id> bei der Quest und ihren Vorgängern. Nur damit und
mit der Startkiste wird gerechnet. Innerhalb der Hallen gilt außerdem: Was auf dem Hauptweg verlangt wird, muss mit den Maschinen gehen,
die in Quests davor (oder in derselben) schon vorkamen. Reicht einer von mehreren Vorgängern, muss es mit jedem gehen.
--wann sagt für Gegenstände, mit welchen Hallen es sie frühestens gibt. --in zeigt, welche Maschinen einer Halle andere derselben Halle brauchen.
"""
import argparse
import json
import runpy
import sys
import zipfile
from collections import defaultdict
from itertools import combinations, product
from pathlib import Path

sys.dont_write_bytecode = True
WERKZEUGE = Path(__file__).resolve().parent
sys.path[:0] = [str(WERKZEUGE), str(WERKZEUGE.parent.parent / "bunkerwerk/tools")]
import questbuch  # noqa: E402
import pruefen  # noqa: E402

FEST = ("zerlegen", "schmelzen", "mechanik")
FREI = pruefen.FREI
SPAET = ("elektronik", "hochtechnik")
ORT = {"ae2:inscriber": "ae2:inscriber", "ae2:charger": "ae2:charger", "extendedae:crystal_assembler": "extendedae:crystal_assembler",
       "extendedae:circuit_cutter": "extendedae:circuit_cutter", "advanced_ae:reaction": "advanced_ae:reaction_chamber",
       "farmersdelight:cooking": "farmersdelight:cooking_pot", "ae2:crafting_unit_transform": "ae2:crafting_unit"}
EIN = ("ingredients", "ingredient", "key", "input_items", "input", "input_fluid", "template", "base", "addition", "input_cell", "input_component",
       "upgrade_item", "terminal", "terminalA", "terminalB", "block", "lower_input")
AUS = ("result", "output", "result_cell", "upgraded_block", "higher_input")
# Diese Dinge gibt es ohne Rezept: aus dem Startraum, vom Graben oder durch Benutzen
FREI_HAUS = {"minecraft:cobblestone", "minecraft:stone", "minecraft:water", "minecraft:water_bucket", "minecraft:dirt", "minecraft:gravel", "ftbquests:book",
             "minecraft:oak_leaves", "minecraft:apple"}
KERN = {"functionalstorage:woodless": "minecraft:oak_planks", "sophisticatedstorage:base_tier_wooden_storage": "sophisticatedstorage:barrel"}
WERDEN = {"extendedae:entro_shard": ("extendedae:entro_seed", "ae2:fluix_block"), "extendedae:entro_crystal": ("extendedae:entro_seed", "ae2:fluix_block"),
          "ae2:matter_ball": ("ae2:condenser", "ae2:cell_component_1k"), "ae2:singularity": ("ae2:condenser", "ae2:cell_component_64k"),
          "lebendeswerkzeug:living_tool": ("lebendeswerkzeug:metal_egg",), "minecraft:lava_bucket": ("minecraft:lava", "minecraft:bucket"),
          "lebendeswerkzeug:nibbler": ("lebendeswerkzeug:living_tool",), "lebendeswerkzeug:setter": ("lebendeswerkzeug:living_tool",),
          "lebendeswerkzeug:tapper": ("lebendeswerkzeug:living_tool",)}


class Rechnung:
    def __init__(self, datei, mods=None):
        fremd = json.loads(Path(datei).read_text()) if datei else {"rezepte": {}, "tags": {}}
        roh, eigen, self.namen = pruefen.lade()
        self.inhalt = json.loads((pruefen.QUELLE / "bunkerwerk/inhalt.json").read_text("utf8"))
        # Brecher und Lichtbogenofen stehen schon im Startraum
        self.halle = {pruefen.MOD + m["id"]: m["halle"] for m in self.inhalt["maschinen"] if m["id"] not in ("brecher", "lichtbogenofen")}
        self.fest = {t: frozenset(v) for t, v in fremd["tags"].items()}
        for jar in sorted(Path(mods).glob("*.jar")) if mods else ():
            with zipfile.ZipFile(jar) as z:
                for n in z.namelist():
                    t = n.split("/")
                    if n.endswith(".json") and n.startswith("data/") and t[2:4] == ["tags", "item"]:
                        werte = json.loads(z.read(n))["values"]
                        roh["item", f"{t[1]}:{'/'.join(t[4:])[:-5]}"] += [(w if isinstance(w, str) else w["id"], False) for w in werte]
        self.roh, self.merke = roh, {}
        rezepte = {n: json.loads(t) for n, t in fremd["rezepte"].items() if not n.startswith(pruefen.MOD)}
        rezepte |= {n: r for n, r in eigen.items() if n.startswith(pruefen.MOD) or not fremd["rezepte"]}
        self.rezepte, self.nutzt = [], defaultdict(list)
        for n, r in rezepte.items():
            self.nimm(n, r)
        for ziel, zutaten in WERDEN.items():
            self.rezepte.append((ziel, None, [frozenset([z]) for z in zutaten], [ziel]))
        for i, (_, ort, zutaten, _) in enumerate(self.rezepte):
            for x in {ort} | {x for z in zutaten for x in z}:
                self.nutzt[x].append(i)
        self.stand = {}

    def tag(self, name, pfad=()):
        if name not in self.merke and name not in pfad:
            s = set(self.fest.get(name, ()))
            for w, _ in self.roh.get(("item", name), ()):
                s |= self.tag(w[1:], (*pfad, name)) if w.startswith("#") else {w}
            if pfad:
                return s
            self.merke[name] = frozenset(s)
        return self.merke.get(name, frozenset())

    def zutat(self, z):
        if isinstance(z, str):
            return frozenset([z])
        if isinstance(z, list):
            return frozenset().union(*map(self.zutat, z))
        if z.get("type") in KERN:
            return frozenset([KERN[z["type"]]])
        for k in ("item", "id", "fluid"):
            if isinstance(z.get(k), str):
                return frozenset([z[k]])
        if "tag" in z:
            return self.tag(z["tag"])
        for k in ("ingredient", "zutat", "children", "base", "items", "fluid"):
            if k in z:
                return self.zutat(z[k])
        return frozenset()

    def nimm(self, name, r):
        ort = ORT.get(r["type"])
        if r["type"] == "bunkerwerk:verarbeitung":
            ort = pruefen.MOD + r["maschine"]
            ein = [e["zutat"] for e in r.get("ein", [])] + [e["fluid"] for e in r.get("fluid_ein", [])]
            aus = [a["item"] for a in r.get("aus", [])] + [a["fluid"] for a in r.get("fluid_aus", [])]
        else:
            ein = []
            for k in EIN:
                if k in r:
                    w = r[k]
                    ein += w if k in ("ingredients", "input_items") and isinstance(w, list) else \
                        list(w.values()) if k in ("key", "ingredients") else [w]
            aus = []
            for k in AUS:
                w = r.get(k)
                for a in w if isinstance(w, list) else [w]:
                    a = a.get("item", a.get("id")) if isinstance(a, dict) else a
                    aus += [a["id"] if isinstance(a, dict) else a] if a else []
        zutaten = [self.zutat(z) for z in ein]
        if aus and zutaten and all(zutaten):
            self.rezepte.append((name, ort, zutaten, aus))

    def erreichbar(self, hallen, ohne=()):
        """Alles, was es mit genau diesen offenen Hallen gibt."""
        schluessel = (frozenset(hallen), tuple(ohne))
        if schluessel in self.stand:
            return self.stand[schluessel]
        M, tief = pruefen.MOD, pruefen.WEIT[len(hallen)]
        da = set(FREI_HAUS) | {M + "brecher", M + "lichtbogenofen"} | {s["item"] for s in self.inhalt["startkiste"]} | {M + "bauplan_" + h for h in hallen}
        da |= {f"{M}{x}" for x in ("bauplanpult", "hallentuer")}
        stapel = list(da)

        def dazu(liste):
            for x in liste:
                if x not in da and x not in ohne:
                    da.add(x)
                    stapel.append(x)

        while stapel:
            x = stapel.pop()
            if x == M + "tunnelbohrer":
                dazu(f["item"] for t in self.inhalt["bohrer"] if t["ab"] <= tief for f in t["funde"])
            if x == M + "schrottschacht":
                dazu(f["item"] for f in self.inhalt["schrott"])
            if x == M + "tiefbrunnen":
                dazu(f["fluid"] for f in self.inhalt["brunnen"])
            for i in self.nutzt.get(x, ()):
                _, ort, zutaten, aus = self.rezepte[i]
                if (not ort or ort in da and self.halle.get(ort) in (*hallen, None)) and all(z & da for z in zutaten):
                    dazu(aus)
        self.stand[schluessel] = da
        return da

    def wann(self, item):
        for n in range(4):
            if item in self.erreichbar(FEST[:n]):
                return "Start" if not n else FEST[n - 1]
        for n in range(1, 5):
            gut = [c for c in combinations(FREI, n) if item in self.erreichbar((*FEST, *c))]
            if gut:
                return " oder ".join("+".join(c) for c in gut)
        for n in (1, 2):
            if item in self.erreichbar((*FEST, *FREI, *SPAET[:n])):
                return SPAET[n - 1]
        return "nie"


def pruefe(rechnung, wo):
    """Fehler für alle Quests, deren Aufgaben zu früh kommen."""
    offen, fehler, davor = {}, [], {}
    alle = (*FEST, *FREI, *SPAET)
    folge = {h: alle[:alle.index(h)] if h not in FREI else FEST for h in alle}     # was eine offene Halle voraussetzt

    def hallen(name):
        """Alle Möglichkeiten, welche Hallen dann offen sind. Mehr als eine gibt es nur, wo ein Vorgänger von mehreren reicht."""
        if name not in offen:
            _, q = wo[name]
            vor = [hallen(v) for v in q.nach]
            moeglich = set().union(*vor) if q.eine_reicht and vor else {frozenset().union(*x) for x in product(*vor)}
            for a in q.aufgaben:
                h = a.id.removeprefix("bunkerwerk:halle_") if isinstance(a, questbuch.Fortschritt) else ""
                if h in alle:
                    moeglich = {s | {h, *folge[h]} for s in moeglich}
                if isinstance(a, questbuch.Fortschritt) and a.id in ("bunkerwerk:tor", "bunkerwerk:weltmaschine"):
                    moeglich = {frozenset(alle)}
            offen[name] = {s for s in moeglich if not any(t < s for t in moeglich)}
        return offen[name]

    def gebaut(name):
        if name not in davor:
            _, q = wo[name]
            davor[name] = {a.id for a in q.aufgaben if isinstance(a, questbuch.Item)}.union(*(gebaut(v) for v in q.nach))
        return davor[name]

    for name, (k, q) in wo.items():
        for h in (sorted(x, key=alle.index) for x in hallen(name)):
            da = rechnung.erreichbar(tuple(h))
            for a in q.aufgaben:
                if isinstance(a, questbuch.Item) and a.id not in da:
                    fehler.append(f"{k.name}/{name}: {a.id} geht noch nicht, offen sind nur {', '.join(h) or 'keine Hallen'} (gibt es ab: {rechnung.wann(a.id)})")
                elif isinstance(a, questbuch.Item) and a.id.startswith(pruefen.MOD) and q.art not in ("neben", "wissen"):
                    ohne = tuple(sorted(m for m, halle in rechnung.halle.items() if halle in h and m not in gebaut(name)))
                    if a.id not in rechnung.erreichbar(tuple(h), ohne):
                        noetig = [m[11:] for m in ohne if a.id in rechnung.erreichbar(tuple(h), tuple(x for x in ohne if x != m))]
                        fehler.append(f"{k.name}/{name}: {a.id} braucht erst eine Maschine, die noch keine Quest davor nennt: {' oder '.join(noetig) or 'mehrere'}")
    return fehler


def main():
    leser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    leser.add_argument("rezepte", nargs="?")
    leser.add_argument("--mods", default="/tmp/bw-test/mods")
    leser.add_argument("--wann", nargs="+", default=[])
    leser.add_argument("--in", dest="halle")
    leser.add_argument("--quelle", type=Path, default=WERKZEUGE / "quests")
    wahl = leser.parse_args()
    r = Rechnung(wahl.rezepte, wahl.mods)
    for x in wahl.wann:
        print(f"{x}: {r.wann(x)}")
    if wahl.halle:
        alle = (*FEST, *FREI, *SPAET)
        hallen = tuple(h for h in alle[:alle.index(wahl.halle)] if wahl.halle not in FREI or h in FEST) + (wahl.halle,)
        ganz, masch = r.erreichbar(hallen), [pruefen.MOD + m["id"] for m in r.inhalt["maschinen"] if m["halle"] == wahl.halle]
        for m in masch:
            print(m[11:], "braucht:", ", ".join(x[11:] for x in masch if x != m and m not in r.erreichbar(hallen, (x,))) or "-", "" if m in ganz else "NICHT HERSTELLBAR")
    if wahl.wann or wahl.halle:
        return
    for datei in sorted(wahl.quelle.glob("[0-9]*.py")):
        runpy.run_path(str(datei))
    wo = {q.name: (k, q) for k in questbuch.ALLE for q in k.quests}
    fehler = pruefe(r, wo)
    print(*fehler, sep="\n", end="\n" if fehler else "")
    print(f"{len(wo)} Quests, {len(r.rezepte)} Rezepte, {len(fehler)} Fehler")
    sys.exit(bool(fehler))


if __name__ == "__main__":
    main()
