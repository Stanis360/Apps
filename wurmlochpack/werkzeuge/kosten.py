"""Überschlägt, was die großen Ziele kosten, gemessen in Funden des Wurmloch-Baggers.

Aufruf: python3 werkzeuge/kosten.py export_recipes.json mods-ordner
Ein Fund ist ein Zug aus der passenden Linse in der günstigsten Tiefe. Fertigkeit, Laufwege und Wartezeiten stecken nicht darin.
"""
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from erreichbar import FOLGEN, LINSEN, WINZIG, ergaenze_tags, voll  # noqa: E402

SELTEN = {"diamond": 5, "emerald": 25, "lapis_lazuli": 1.2, "redstone": 1.2, "raw_gold": 4.5, "wurmloch:shard": 4.5, "mekanism:raw_uranium": 12, "mekanism:raw_lead": 4,
          "mekanism:fluorite_gem": 1.5, "mekanism:dust_sulfur": 2.5, "blaze_rod": 12, "ghast_tear": 25, "ancient_debris": 25, "ender_pearl": 4,
          "dragon_breath": 10, "shulker_shell": 20, "echo_shard": 20, "nether_star": 40_000 / 8}
PRO_SEKUNDE = [1 / 3, 1, 8 / 3, 16, 64, 256]


def mengen(r, tags):
    """(Alternativen, Anzahl) je Zutat, dann Ergebnis und Anzahl. Nur Rezeptarten, deren Aufbau klar ist."""
    def wahl(z):
        z = z if isinstance(z, list) else [z]
        return [i for e in z if isinstance(e, dict) for i in ([e["item"]] if "item" in e else tags.get(e.get("tag"), []))]
    ein = []
    if "key" in r and "pattern" in r:
        ein = [(wahl(z), sum(zeile.count(s) for zeile in r["pattern"])) for s, z in r["key"].items()]
    elif "ingredients" in r:
        ein = [(wahl(z), z.get("count", 1) if isinstance(z, dict) else 1) for z in r["ingredients"]]
    elif r["type"] == "minecraft:smithing_transform":
        ein = [(wahl(r[n]), 1) for n in ("template", "base", "addition")]
    elif r["type"] == "ae2:inscriber":
        ein = [(wahl(z), 1 if n == "middle" or r.get("mode") == "press" else 0) for n, z in r["ingredients"].items()]
    else:
        for n, z in r.items():
            if isinstance(z, dict) and ("ingredient" in n or n in ("input", "item_input", "main_input", "extra_input", "itemInput")):
                kern = z.get("ingredient", z)
                if wahl(kern):
                    ein.append((wahl(kern), z.get("count", z.get("amount", 1))))
    aus = r.get("result") or r.get("output") or r.get("item_output") or {}
    if isinstance(aus, str):
        aus = {"id": aus}
    if not isinstance(aus, dict):
        return None
    aus = aus.get("id") or (aus.get("item") if isinstance(aus.get("item"), str) else None), aus.get("count", 1)
    return (ein, *aus) if ein and aus[0] and all(e for e, _ in ein) else None


def main():
    daten = json.loads(Path(sys.argv[1]).read_text())
    tags = dict(daten["tags"])
    ergaenze_tags(sys.argv[2], daten["recipes"].values(), tags)
    rezepte = []
    for r in map(json.loads, daten["recipes"].values()):
        if r["type"] == "ae2:inscriber" and isinstance(r.get("ingredients"), dict):
            ein = [([z["item"]] if "item" in z else tags.get(z.get("tag"), []), 1) for n, z in r["ingredients"].items() if n == "middle" or r.get("mode") == "press"]
            rezepte.append((ein, r["result"]["id"], r["result"].get("count", 1)))
        elif (m := mengen(r, tags)):
            rezepte.append(m)
    preis = {voll(i): 1.0 for i in WINZIG}
    preis.update({voll(i): 1.0 for l in LINSEN.values() for i in l.split()})
    preis.update({voll(i): float(p) for i, p in SELTEN.items()})
    preis.update({"ae2:matter_ball": 256.0, "ae2:singularity": 256_000.0, "minecraft:experience_bottle": 1.0, "ae2:fluix_crystal": 1.5,
                  "extendedae:entro_crystal": 10.0, "mekanism:dust_lithium": 0.1, "mekanism:hdpe_sheet": 6.0})
    for folge in FOLGEN.values():
        for i in folge.split():
            preis.setdefault(voll(i), 1.0)
    for _ in range(60):
        neu = False
        for ein, aus, zahl in rezepte:
            try:
                p = sum(min(preis.get(i, 1e18) for i in e) * n for e, n in ein) / zahl
            except TypeError:
                continue
            if p < preis.get(aus, 1e18) * 0.999 and p < 1e15 and p > 0:
                preis[aus], neu = p, True
        if not neu:
            break
    ziele = ["throat", "stabilizer", "curvature_chip", "exotic_matter", "nullpoint", *[f"ring_{n}" for n in range(2, 7)], "eternal_wormhole",
             *[f"segment_{n}" for n in "ore power network chemistry storage life links origin".split()]]
    for z in ziele:
        stufe = int(z[5]) - 1 if z.startswith("ring") else 6 if z.startswith(("segment", "eternal")) else 0
        p = preis.get("wurmloch:" + z, float("nan"))
        zeit = f"  = {p / PRO_SEKUNDE[stufe - 1] / 60:8.1f} Minuten mit einem Bagger auf Stufe {stufe}" if stufe else ""
        print(f"{z:20}{p:14,.0f} Funde{zeit}")
    if len(sys.argv) > 3:
        for i in sys.argv[3:]:
            print(i, preis.get(i))


if __name__ == "__main__":
    main()
