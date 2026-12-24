"""Trophäenhalle: eine Quest je Kombination. Die Stufen dafür vergibt overrides/kubejs/server_scripts/42_trophaeen.js."""
from questbuch import lade_wege


def kapitel(Kapitel):
    wege = {art: [w for w in lade_wege() if w["art"] == art] for art in ("rohstoff", "strom")}
    erste = f"himmelszucht:trophaee_{wege['rohstoff'][0]['name']}_{wege['strom'][0]['name']}"
    k = Kapitel("trophaeen", "Trophäenhalle", "Jeder Durchgang hinterlässt etwas", erste, "Nebenbei")
    q = k.quest

    q("trophaeenhalle", "Eine Halle für deine Siege", -2.5, 0, [("haken", "Ich baue mir eine Halle")], """
        Kreist zum ersten Mal ein Planet um deine Sonne, bekommst du eine Trophäe. Sie zeigt, mit welchem Rohstoff-Weg und welchem Strom-Weg du es geschafft hast.
        Hast du bis dahin mehrere Wege ganz zu Ende gebracht, zählt jede Kombination daraus.
        &bDeine Trophäen kommen mit in jede neue Welt.&r Sie liegen dort gleich am Anfang hier im Buch.
        """, (), [("minecraft:item_frame", 4)], "ziel", "minecraft:quartz_pillar")
    namen = []
    for x, roh in enumerate(wege["rohstoff"]):
        for y, strom in enumerate(wege["strom"]):
            name = f"trophaee_{roh['name']}_{strom['name']}"
            namen.append(name)
            q(name, f"{roh['titel']} + {strom['titel']}", 2 * x, 2 * (y - 1), [("stufe", name)], f"""
                Schaff das Sonnensystem mit {roh['titel']} und {strom['titel']}.
                """, (), [f"himmelszucht:{name}"], "probe", f"himmelszucht:{name}")
    q("alle_trophaeen", "Jeder Himmel, den es gibt", 2 * len(wege["rohstoff"]) + 1, 0, [("haken", "Die Halle ist voll")], """
        Alle Wege, alle Kombinationen. Mehr Himmel gibt es nicht zu züchten.
        """, namen, [("minecraft:firework_rocket", 64), ("minecraft:dragon_egg", 1), 10000], "ziel", "minecraft:nether_star")
    return k
