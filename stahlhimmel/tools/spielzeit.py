"""Rechnet grob aus, wie viele Maschinenstunden jede Stufe kostet und wo es sich staut. Ersetzt kein Probespielen.

Aufruf: python3 tools/spielzeit.py [-v]
Für jede Stufe: Maschinenpark und Ausbau in Grundstoffe zerlegen (bester Weg, der mit dieser Stufe geht) und die Arbeitszeit je Maschine zählen.
"""
import sys
from collections import Counter, defaultdict

import inhalt
from inhalt import KANN, LEGIERUNGEN, METALLE, REZEPTE, STUFE_AB, WERK



def eindeutig(k):
    """Schild zu einer Kennung, damit Rezepte zusammenpassen."""
    if not k.startswith("#"):
        return k
    for n in [*METALLE, *LEGIERUNGEN]:
        for form in ("dust", "ingot", "plate", "wire", "gear", "block", "raw"):
            if inhalt.tag(n, form) == k:
                return inhalt.item(n, form)
    return {"#c:dusts/redstone": "minecraft:redstone", "#c:silicon": "stahlhimmel:silicon"}.get(k, k)


MACHT = defaultdict(list)
for name, r in REZEPTE.items():
    if r["machine"] in ("scrapyard", "brine_basin"):
        continue
    for k, n in r["results"]:
        MACHT[k].append((r["machine"] if r["machine"] != "drill" else "drill:" + name.split("/")[1], r["tier"], r["time"], [(eindeutig(z), m) for z, m in r["items"]], n))
for name, r in WERK.items():
    if r["art"] == "smelting" or name.endswith("_from_block"):
        continue
    rein = Counter()
    for z in "".join(r["reihen"]) if r["art"] == "shaped" else r["was"]:
        if z not in (" ", "stahlhimmel:hammer"):
            rein[eindeutig(r["wo"][z] if r["art"] == "shaped" else z)] += 1
    MACHT[r["ergebnis"]].append(("hand", 1, 0, list(rein.items()), r["zahl"]))


def zerlege(was, stufe, merk):
    """Maschinenzeit in Ticks je Maschine für ein Stück, billigster Weg."""
    if was in merk:
        return merk[was]
    merk[was] = None
    best = None
    for maschine, st, zeit, rein, n in MACHT.get(was, []):
        if st > stufe or STUFE_AB.get(maschine, 1) > stufe:
            continue
        summe = Counter({maschine: (zeit / 2 ** (stufe - st) / (2 if stufe <= 2 else 1)) / n} if maschine != "hand" else {})
        geht = True
        for z, m in rein:
            teil = zerlege(z, stufe, merk)
            if teil is None:
                if z in MACHT:
                    geht = False
                    break
                continue  # Bruchstein, Holz und Ähnliches zählt nicht
            for k, v in teil.items():
                summe[k] += v * m / n
        if geht and (best is None or sum(summe.values()) < sum(best.values())):
            best = summe
    if best is None:
        del merk[was]
        return None
    merk[was] = best
    return best


def kosten(liste, stufe):
    summe = Counter()
    merk = {}
    for was, n in liste:
        teil = zerlege(was if ":" in was else "stahlhimmel:" + was, stufe, merk)
        assert teil is not None, (was, stufe)
        for k, v in teil.items():
            summe[k] += v * n
    return summe


# So viele Bohrtürme je Erz, wie man in dieser Stufe wohl hat
QUELLE = {1: 1, 2: 1, 3: 1, 4: 1.5, 5: 2}
# Was man in jeder Stufe baut: Zahl der kleinen und großen Maschinen, die auf die nächste Stufe gehen, dazu Extras.
PARK = {1: 9, 2: 18, 3: 28, 4: 34}
EXTRA = {1: [("item_cable_1", 64), ("power_cable_1", 64)], 2: [("item_cable_2", 128), ("power_cable_3", 128), ("steel_block", 8)], 3: [("frame_dark", 44 * 4), ("item_cable_4", 128), ("power_cable_4", 256), ("minecraft:diamond", 128)],
         4: [("frame_dark", 60 * 7), ("circuit_4", 60), ("power_cable_5", 256), ("minecraft:diamond", 512)], 5: [(f"core_{k}", 1) for k in inhalt.KERNE]}

if __name__ == "__main__":
    gesamt = 0
    for st in range(1, 6):
        liste = list(EXTRA[st])
        if st < 5:
            liste += [(f"casing_{st + 1}", PARK[st] * 1.3), (f"motor_{st + 1}", PARK[st] * 2.6), (f"circuit_{st + 1}", PARK[st] * 2.6)]
        arbeit = kosten(liste, st)
        # Anlagen: ab Stufe 3 übernimmt eine große Anlage (je Größe 8 bis 128 Vorgänge), wofür es eine gibt.
        viel = {3: 8, 4: 32, 5: 128}.get(st, 1)
        zahl = {1: 1.5, 2: 2.5, 3: 4, 4: 5, 5: 6}[st]
        stunden = {}
        for k, v in arbeit.items():
            hat = [a for a in KANN.get(k, [])[1:] if STUFE_AB[a] <= st] or k in STUFE_AB and k not in KANN
            stunden[k] = v / 72000 / (QUELLE[st] if ":" in k else viel if hat else zahl)
        eng = sorted(stunden.items(), key=lambda x: -x[1])
        gesamt += eng[0][1]
        print(f"Stufe {st}: Wartezeit {eng[0][1]:.1f} h, Maschinenzeit gesamt {sum(arbeit.values()) / 72000:.0f} h.  " + ", ".join(f"{k} {v:.1f}" for k, v in eng[:8]))
        if "-v" in sys.argv:
            print("   ", ", ".join(f"{k} {v / 72000:.1f}" for k, v in arbeit.most_common()))
    print(f"Reine Wartezeit am Engpass zusammen: {gesamt:.0f} h")
