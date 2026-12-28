"""Rechnet für jede Quest nach, ob ihre Aufgaben mit den Mitteln der Vorgängerquests herstellbar sind.

Aufruf: python3 werkzeuge/reihenfolge.py export_recipes.json mods-ordner [--lohn] [quest ...]

Maschinen, Anlagen, Ausbausätze und Bohrschichten zählen erst, wenn eine Vorgängerquest sie verlangt (oder die Quest
selbst). Alles andere darf der Spieler jederzeit nebenbei herstellen. Ausbeuten bis 5 % zählen nicht, darauf soll keine
Quest bauen. Mit --lohn meldet das Skript auch Belohnungen, die es vor der Quest noch nicht gibt.
Es prüft außerdem die Karte: Symbole, die sich berühren, und Linien, die sich kreuzen oder durch eine Quest laufen.
"""
import json
import math
import re
import sys
from collections import defaultdict
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import erreichbar as e  # noqa: E402
from questbuch import FORMEN, lade_kapitel  # noqa: E402

INHALT = json.loads((Path(__file__).parents[2] / "leerenwerk/src/generated/resources/leerenwerk/inhalt.json").read_text())
L = "leerenwerk:"
# Diese Quests führen in die nächste Bohrschicht.
SCHICHTEN = {"bohrer": 1, "tiefe_2": 2, "tiefe_3": 3, "tiefe_4": 4, "tiefe_5": 5}


def rezepte_laden(datei, ordner):
    daten = json.loads(Path(datei).read_text())
    tags = dict(daten["tags"])
    quelle = Path(__file__).parents[2] / "leerenwerk/src/generated/resources/data/leerenwerk/recipe"
    roh = {n: r for n, r in daten["recipes"].items() if not n.startswith(L)}
    roh |= {f"{L}{p.relative_to(quelle).with_suffix('')}": p.read_text() for p in quelle.rglob("*.json")}
    e.ergaenze_tags(ordner, roh.values(), tags)
    aus, maschinen = [], set()
    for text in roh.values():
        r = json.loads(text)
        if r.get("type") == "leerenwerk:verarbeitung":
            maschinen.add(L + r["maschine"])
            r["ausgaben"] = [a for a in r.get("ausgaben", []) if a.get("chance", 1) > 0.05]
        ein, ergebnis = e.zerlege(r, tags)
        if ein and ergebnis:
            aus.append((ein, ergebnis))
    for i, schicht in enumerate(INHALT["bohrer"], 1):
        satz = [{f"{L}ausbau_{n}"} for n in range(2, i)]
        aus.append(([{L + "leerenbohrer"}, {f"schicht {i}"}] + satz, {f["id"] for f in schicht["funde"]}))
    aus.append(([{L + "magnetkran"}], {f["id"] for f in INHALT["kran"] if f["gewicht"] > 0.4}))
    aus.append(([{L + "nebelfaenger"}], {"fluid leerenwerk:leerennebel", "fluid minecraft:water"}))
    aus += [([{f"fluid {L}{f['id']}"}, {"minecraft:bucket"}], {f"{L}eimer_{f['id']}"}) for f in INHALT["fluessig"]]
    aus.append(([{"ae2:charger"}, {"ae2:certus_quartz_crystal"}], {"ae2:charged_certus_quartz_crystal"}))
    aus.append(([{"ae2:condenser"}, {"ae2:cell_component_64k"}], {"ae2:matter_ball", "ae2:singularity"}))
    return aus, maschinen


class Netz:
    def __init__(self, rezepte):
        self.rezepte = rezepte
        self.wo = defaultdict(list)
        for nr, (ein, _) in enumerate(rezepte):
            for j, menge in enumerate(ein):
                for i in menge:
                    self.wo[i].append((nr, j))
        self.folgen = {e.voll(q): [e.voll(f) for f in z.split()] for q, z in e.FOLGEN.items()}

    def wachse(self, start, gesperrt):
        habe, offen = set(), list(start)
        fehlt = [len(ein) for ein, _ in self.rezepte]
        erledigt = set()
        while offen:
            i = offen.pop()
            if i in habe or i in gesperrt:
                continue
            habe.add(i)
            offen += self.folgen.get(i, [])
            for nr, j in self.wo.get(i, []):
                if (nr, j) in erledigt:
                    continue
                erledigt.add((nr, j))
                fehlt[nr] -= 1
                if fehlt[nr] == 0:
                    offen += self.rezepte[nr][1]
        return habe


def ids(liste):
    return [a if isinstance(a, str) else a[0] for a in liste if not isinstance(a, int) and (isinstance(a, str) or ":" in a[0])]


def karte(kap):
    """Berührungen und Kreuzungen im Kapitel."""
    q = {x["name"]: x for x in kap.quests}
    halb = {n: FORMEN[x["art"]][1] / 2 for n, x in q.items()}
    aus, linien = [], []
    namen = list(q)
    for i, a in enumerate(namen):
        for b in namen[i + 1:]:
            d = math.hypot(q[a]["x"] - q[b]["x"], q[a]["y"] - q[b]["y"])
            if d < halb[a] + halb[b] + 0.2:
                aus.append(f"zu nah: {a} und {b} ({d:.2f})")
        if not q[a]["ohne_linie"]:
            linien += [(a, v) for v in q[a]["nach"] if v in q]

    def p(n):
        return q[n]["x"], q[n]["y"]

    def seite(a, b, c):
        return (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0])

    for i, (a, b) in enumerate(linien):
        A, B = p(a), p(b)
        for n in namen:
            if n in (a, b):
                continue
            C = p(n)
            lang = math.dist(A, B)
            t = max(0, min(1, ((C[0] - A[0]) * (B[0] - A[0]) + (C[1] - A[1]) * (B[1] - A[1])) / lang ** 2))
            if math.dist(C, (A[0] + t * (B[0] - A[0]), A[1] + t * (B[1] - A[1]))) < halb[n] + 0.05:
                aus.append(f"Linie {b} bis {a} läuft durch {n}")
        for c, d in linien[i + 1:]:
            if len({a, b, c, d}) == 4 and seite(A, B, p(c)) * seite(A, B, p(d)) < -1e-9 and seite(p(c), p(d), A) * seite(p(c), p(d), B) < -1e-9:
                aus.append(f"Linien kreuzen sich: {b} bis {a} und {d} bis {c}")
    return aus


def main():
    schalter = [a for a in sys.argv[1:] if a.startswith("--")]
    datei, ordner, *nur = [a for a in sys.argv[1:] if not a.startswith("--")]
    rezepte, maschinen = rezepte_laden(datei, ordner)
    netz = Netz(rezepte)
    alle = lade_kapitel()
    quests = {q["name"]: q for k in alle for q in k.quests}
    tor = maschinen | {L + a["id"] if isinstance(a, dict) else L + a for a in INHALT.get("anlagen", [])} - {L + "tank"}
    tor |= {L + a for a in ("leerenbohrer magnetkran nebelfaenger schwungrad spiegelturm heliostat gasturbine plasmakraftwerk akku weltmaschine").split()}
    tor |= {f"{L}ausbau_{n}" for n in range(2, 6)} | {f"schicht {n}" for n in range(1, 6)}
    vor = {}

    def vorfahren(n):
        if n not in vor:
            vor[n] = set()
            q = quests[n]
            # Reicht eine von mehreren, darf man sich nur auf das verlassen, was alle gemeinsam haben.
            teile = [vorfahren(v) | {v} for v in q["nach"]]
            vor[n] = (set.intersection(*teile) if q["eine_reicht"] and teile else set().union(*teile))
        return vor[n]

    grund = set(map(e.voll, e.INSEL + e.MONSTER)) | {"fluid minecraft:water", "fluid minecraft:lava"}
    fehler, merk = 0, {}
    for k in alle:
        for q in k.quests:
            if nur and q["name"] not in nur:
                continue
            ahnen = vorfahren(q["name"]) | {q["name"]}
            frei = {i for a in ahnen for i in ids(quests[a]["aufgaben"])} & tor
            frei |= {f"schicht {SCHICHTEN[a]}" for a in ahnen if a in SCHICHTEN}
            schluessel = frozenset(frei)
            if schluessel not in merk:
                merk[schluessel] = netz.wachse(grund | {f for f in frei if f.startswith("schicht")}, tor - frei)
            habe = merk[schluessel]
            for i in ids(q["aufgaben"]):
                if i not in habe:
                    fehler += 1
                    print(f"{k.name}/{q['name']}: {i} geht noch nicht")
                    for ein, aus in rezepte:
                        if i in aus:
                            print("     es fehlt", [sorted(m)[:2] for m in ein if not m & habe][:5])
            if "--lohn" in schalter:
                for i in ids(q["lohn"]):
                    if i not in habe:
                        print(f"  Lohn vor der Zeit: {k.name}/{q['name']}: {i}")
    for k in alle:
        for zeile in karte(k):
            fehler += 1
            print(f"{k.name}: {zeile}")
    print(f"{len(quests)} Quests geprüft, {fehler} Befunde")
    return 1 if fehler else 0


if __name__ == "__main__":
    sys.exit(main())
