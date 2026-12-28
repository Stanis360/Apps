"""Sucht Werkbankrezepte, die sich gegenseitig verdecken: gleiche Form, überall passende Zutaten, anderes Ergebnis.

Aufruf: python3 werkzeuge/rezepte.py rezepte.json [--nur mod]     (rezepte.json kommt aus „testserver.sh export“)
Bei Rezepten, die nur in einem Teil der Zutaten übereinstimmen, steht „teilweise“ dahinter.
"""
import json
import sys
from collections import defaultdict
from itertools import combinations, permutations
from pathlib import Path

daten = json.loads(Path(sys.argv[1]).read_text())
tags = {t: frozenset(v) for t, v in daten["tags"].items()}
nur = sys.argv[sys.argv.index("--nur") + 1] if "--nur" in sys.argv else ""
merke = {}


def zutat(z):
    schluessel = json.dumps(z, sort_keys=True)
    if schluessel not in merke:
        if isinstance(z, list):
            merke[schluessel] = frozenset().union(*(zutat(x) for x in z))
        elif "tag" in z:
            merke[schluessel] = tags.get(z["tag"], frozenset())
        elif "item" in z:
            merke[schluessel] = frozenset([z["item"]])
        else:       # besondere Zutaten (Komponenten, Schnittmengen) nur mit sich selbst vergleichen
            merke[schluessel] = frozenset([schluessel])
    return merke[schluessel]


formen = defaultdict(list)
for name, text in daten["rezepte"].items():
    r = json.loads(text)
    if r["type"] == "minecraft:crafting_shaped":
        breite = max(map(len, r["pattern"]))
        reihen = [[zutat(r["key"][c]) if c != " " else None for c in zeile.ljust(breite)] for zeile in r["pattern"]]
        for fassung in {tuple(map(tuple, reihen)), tuple(tuple(reversed(z)) for z in reihen)}:
            felder = [f for zeile in fassung for f in zeile]
            formen["fest", breite, tuple(f is None for f in felder)].append((name, r["result"].get("id"), felder))
    elif r["type"] == "minecraft:crafting_shapeless":
        formen["lose", len(r["ingredients"])].append((name, r["result"].get("id"), [zutat(z) for z in r["ingredients"]]))


def passt(a, b, lose):
    if not lose:
        return all(x is None or x & y for x, y in zip(a, b))
    if len(a) > 5 and len(set(a)) > 2:       # viele verschiedene Zutaten: nur der Reihe nach, sonst dauert es ewig
        return all(any(x & y for y in b) for x in a) and all(any(x & y for x in a) for y in b)
    return any(all(x & y for x, y in zip(a, p)) for p in set(permutations(b)) if len(b) <= 5) if len(b) <= 5 else all(x & y for x, y in zip(a, b))


gefunden = {}
for form, rezepte in formen.items():
    for (n1, e1, a), (n2, e2, b) in combinations(rezepte, 2):
        if e1 != e2 and n1 != n2 and (not nur or nur in (n1.split(":")[0], n2.split(":")[0], e1.split(":")[0], e2.split(":")[0])) \
                and passt(a, b, form[0] == "lose"):
            gefunden[tuple(sorted((n1, n2)))] = "" if sorted(map(str, a)) == sorted(map(str, b)) else " (teilweise)"
for (n1, n2), art in sorted(gefunden.items()):
    print(f"{n1}  <->  {n2}{art}")
print(f"{len(gefunden)} Paare")
