"""Rechnet nach, was ein Ziel kostet und ob ein Kreislauf etwas aus nichts macht. Braucht scipy.

python3 tools/aufwand.py export_recipes.json             Aufwand je Ziel und Stufe
python3 tools/aufwand.py export_recipes.json --schleifen  sucht Endlosgewinn mit und ohne Module
Den Export schreibt werkzeuge/export.js auf dem Testserver, daraus kommen Werkbank und AE2.
"""
import json
import re
import sys
from pathlib import Path

from scipy.optimize import linprog

sys.path.insert(0, str(Path(__file__).parent))
import daten as D  # noqa: E402
import inhalt as I  # noqa: E402

GLEICHZEITIG, TEMPO, VERBRAUCH = [1, 4, 16, 64, 256], [1, 1.25, 1.5, 1.75, 2], [1, .9, .8, .7, .6]
FREI = {"minecraft:water", "minecraft:cobblestone", "minecraft:stone", "minecraft:gravel", "minecraft:sand", "minecraft:dirt", "minecraft:flint", "minecraft:clay_ball"}
# Was ein Beet und ein paar Bäume von Hand bringen
GARTEN = {"minecraft:sugar_cane", "minecraft:oak_log", "minecraft:oak_leaves", "minecraft:oak_sapling", "minecraft:wheat_seeds", "minecraft:wheat", "minecraft:string", "minecraft:cactus", "minecraft:bone", "minecraft:rotten_flesh",
          "minecraft:egg", "minecraft:feather", "minecraft:leather", "minecraft:poppy", "minecraft:dandelion", "minecraft:white_wool", "minecraft:red_mushroom", "minecraft:brown_mushroom", "minecraft:lime_dye", "minecraft:magenta_dye"}
TURBINE, SCHWUNGRAD = [1, 1.1, 1.2, 1.35, 1.5], [60, 75, 93.75, 125, 160]
PLASMA = [2400, 2800, 3200, 3600, 4000]
ERTRAG = {m[0] for m in I.MASCHINEN if m[3] in ("zerlegen", "leben")}
BRENNBAR = {"minecraft:coal": 1600, "minecraft:charcoal": 1600, "minecraft:blaze_rod": 2400, "minecraft:oak_log": 300, "minecraft:bamboo": 50, "minecraft:oak_sapling": 100}
MASCHINEN_BIS = {
    1: "brecher muehle lichtbogenofen legierungsofen giesserei walzwerk drahtzieher bestuecker waferschneider lithograf chipfertigung kristallzuechter".split(),
    2: "magnetabscheider mischreaktor saeurebad naehrstoffmischer pflanzenkammer baumkammer pruefstand magnetkran".split(),
    3: "trennsaeule elektrolysebad zentrifuge zelltank beutesimulator nebelfaenger".split(),
    4: "gasverfluessiger laserschneider vakuumkammer kaeltekammer".split(),
    5: "teilchenring materiedrucker".split(),
}


class Modell:
    """Jede Spalte ist ein Vorgang: was er braucht (minus) und gibt (plus), dazu Zeit und Art."""

    def __init__(self, export):
        self.spalten = []
        self.tags = {k.lstrip("#"): v for k, v in export["tags"].items()}
        for (art, tag), werte in self.eigene_tags().items():
            self.tags.setdefault(tag, [])
            self.tags[tag] += [w for w in werte if w not in self.tags[tag]]
        self.rezepte = export["recipes"]

    @staticmethod
    def eigene_tags():
        t = {}
        for z in I.METALLE + I.LEGIERUNGEN:
            for form in ("barren", "roh", "klumpen", "block", "staub", "platte", "draht"):
                t.setdefault(("item", I.tag(form, z[0])[1:]), []).append(D.voll(I.form(form, z[0])))
        return t

    def waehle(self, zutat):
        """Ein Tag wird zu seinem ersten Gegenstand aus Minecraft oder dieser Mod."""
        if not zutat.startswith("#"):
            return D.voll(zutat)
        fest = {"c:stones": "minecraft:stone", "c:cobblestones": "minecraft:cobblestone", "c:dusts/redstone": "minecraft:redstone", "c:silicon": "ae2:silicon", "c:gems/certus_quartz": "ae2:certus_quartz_crystal",
                "ae2:all_certus_quartz": "ae2:certus_quartz_crystal", "ae2:all_nether_quartz": "minecraft:quartz", "minecraft:planks": "minecraft:oak_planks", "minecraft:logs_that_burn": "minecraft:oak_log",
                "c:ender_pearls": "minecraft:ender_pearl", "c:gems/quartz": "minecraft:quartz", "c:dusts/fluix": "ae2:fluix_dust", "ae2:glass_cable": "ae2:fluix_glass_cable", "c:crops": "minecraft:carrot",
                "minecraft:leaves": "minecraft:oak_leaves", "minecraft:saplings": "minecraft:oak_sapling", "c:seeds": "minecraft:wheat_seeds", "minecraft:logs": "minecraft:oak_log", "minecraft:coals": "minecraft:coal"}
        t = zutat[1:]
        if t in fest:
            return fest[t]
        liste = [w for w in self.tags.get(t, []) if not w.startswith("#")]
        for raum in ("leerenwerk:", "minecraft:", "ae2:"):
            for w in liste:
                if w.startswith(raum):
                    return w
        return liste[0] if liste else "fehlt:" + t

    def spalte(self, name, werte, zeit=0, fe=0, art=""):
        self.spalten.append((name, werte, zeit, fe, art))

    def bauen(self, stufe, maschinen, ertrag=0, spar=0, bohrschicht=4, frei=FREI, foerdern=True, werkbank=True):
        self.spalten = []
        s = stufe - 1
        for m, name, ein, aus, ticks, fe in I.REZEPTE:
            if m not in maschinen:
                continue
            w = {}
            n = ertrag if m in ERTRAG and (m, name) not in I.OHNE_ERTRAG else 0
            for t in ein:
                a, b, c = D.zerlege(t)
                if a == "mb":
                    w[c] = w.get(c, 0) - b
                elif c:
                    w[self.waehle(b)] = w.get(self.waehle(b), 0) - a
            for t in aus:
                a, b, c = D.zerlege(t)
                if a == "mb":
                    w[c] = w.get(c, 0) + b
                else:
                    w[D.voll(b)] = w.get(D.voll(b), 0) + a * c * (1 + .15 * n)
            self.spalte(f"{m}/{name}", w, ticks / TEMPO[s] / GLEICHZEITIG[s], ticks * fe * VERBRAUCH[s] * 1.4 ** n * .75 ** min(spar, 4 - n), m)
        for f in frei:
            self.spalte("frei/" + f, {f: 1000}, 0, 0, "frei")
        if foerdern:
            for f in GARTEN:
                self.spalte("garten/" + f, {f: 1}, 1, 0, "garten")
            for i, (_, funde) in enumerate(I.BOHRER[:bohrschicht + 1]):
                for filt in [None] + [f for f, _ in funde]:
                    g = {}
                    for liste, anteil in ((funde, 1 if i == 0 else .75), (I.BOHRER[i - 1][1] if i else [], .25)):
                        summe = sum(x for _, x in liste)
                        for f, x in liste:
                            g[D.voll(f)] = g.get(D.voll(f), 0) + x / summe * anteil
                    if filt:
                        g[D.voll(filt)] *= 5
                    summe = sum(g.values())
                    self.spalte(f"leerenbohrer/{i + 1}", {k: v / summe for k, v in g.items()}, 40 / GLEICHZEITIG[s], 800 * VERBRAUCH[s], "leerenbohrer")
            summe = sum(x for _, x in I.KRAN)
            if "magnetkran" in maschinen:
                self.spalte("magnetkran", {D.voll(k): v / summe for k, v in I.KRAN}, 60 / GLEICHZEITIG[s], 1800 * VERBRAUCH[s], "magnetkran")
            if "nebelfaenger" in maschinen:
                self.spalte("nebelfaenger", {"leerenwerk:leerennebel": 100 * GLEICHZEITIG[s] / 20}, 1, 40 * GLEICHZEITIG[s] * VERBRAUCH[s], "nebelfaenger")
        self.spalte("ae2/laden", {"ae2:certus_quartz_crystal": -1, "ae2:charged_certus_quartz_crystal": 1}, 20, 0, "ae2-lader")
        if werkbank:
            self.handwerk()

    def handwerk(self):
        for name, r in self.rezepte.items():
            r = json.loads(r) if isinstance(r, str) else r
            if r["type"] not in ("minecraft:crafting_shaped", "minecraft:crafting_shapeless", "minecraft:smelting") or name.startswith("leerenwerk:") and "werkbank" not in name and "ofen" not in name:
                continue
            aus = r.get("result", {})
            ident = aus.get("id", "")
            if ident.split(":")[0] not in ("minecraft", "ae2", "leerenwerk"):
                continue
            if r["type"].endswith("shaped"):
                ein = [r["key"][z] for zeile in r["pattern"] for z in zeile if z != " "]
            else:
                ein = r["ingredients"] if "ingredients" in r else [r["ingredient"]]
            w = {}
            for z in ein:
                z = z[0] if isinstance(z, list) else z
                k = self.waehle("#" + z["tag"] if "tag" in z else z.get("item", "fehlt:x"))
                w[k] = w.get(k, 0) - 1
            w[ident] = w.get(ident, 0) + aus.get("count", 1)
            if any(k.startswith("fehlt") for k in w) or "minecraft:water_bucket" in w and "beton" not in name:
                continue
            for eimer in ("minecraft:water_bucket", "minecraft:lava_bucket"):
                w.pop(eimer, None)
            self.spalte("werkbank/" + name, w, 200 if r["type"].endswith("smelting") else 0, 0, "ofen" if r["type"].endswith("smelting") else "werkbank")

    def loese(self, ziel=None, kosten=None, gewinn=None, grenze=None):
        dinge = sorted({k for s in self.spalten for k in s[1]} | set(ziel or {}))
        nr = {k: i for i, k in enumerate(dinge)}
        zeilen, wo, was = [], [], []
        for j, s in enumerate(self.spalten):
            for k, v in s[1].items():
                zeilen.append(nr[k]); wo.append(j); was.append(-v)
        from scipy.sparse import coo_matrix
        a = coo_matrix((was, (zeilen, wo)), shape=(len(dinge), len(self.spalten)))
        b = [0] * len(dinge)
        for k, v in (ziel or {}).items():
            b[nr[k]] = -v
        c = [-(gewinn(s)) if gewinn else kosten(s) for s in self.spalten]
        return linprog(c, A_ub=a.tocsr(), b_ub=b, bounds=(0, grenze), method="highs")


def aufwand(m, ziele, stufe, bis, schicht):
    maschinen = {x for n in range(1, bis + 1) for x in MASCHINEN_BIS[n]}
    m.bauen(stufe, maschinen, bohrschicht=schicht)
    e = m.loese({D.voll(k): v for k, v in ziele.items()}, kosten=lambda s: s[2] + s[3] / 1e4 + 1e-6)
    if e.status:
        gibt = {k for s in m.spalten for k, v in s[1].items() if v > 0}
        return {k for s in m.spalten if any(D.voll(z) in s[1] for z in ziele) for k, v in s[1].items() if v < 0} - gibt
    zeit, fe, funde = {}, 0, 0
    for x, s in zip(e.x, m.spalten):
        if x > 1e-9:
            zeit[s[4]] = zeit.get(s[4], 0) + x * s[2] / 72000
            fe += x * s[3]
            funde += x if s[4] == "leerenbohrer" else 0
    return zeit, fe, funde


def main():
    export = json.loads(Path(next(a for a in sys.argv[1:] if not a.startswith("--"))).read_text())
    m = Modell(export)
    if "--schleifen" in sys.argv:
        return schleifen(m)
    # Ziel, Stückliste, Stufe der Maschinen, bis zu welcher Gruppe Maschinen da sind, tiefste Bohrschicht
    me = {"ae2:controller": 1, "ae2:energy_acceptor": 1, "ae2:drive": 1, "ae2:cell_component_4k": 2, "ae2:crafting_terminal": 1, "ae2:fluix_glass_cable": 16, "ae2:pattern_encoding_terminal": 1, "ae2:cell_component_16k": 1, "ae2:crafting_unit": 3}
    ziele = [("Schaltkreis 1", {"schaltkreis_1": 1}, 1, 1, 1), ("alle ersten Maschinen", {x: 1 for x in MASCHINEN_BIS[1]}, 1, 1, 1), ("Schaltkreis 2", {"schaltkreis_2": 1}, 1, 2, 1), ("ME-Start", me, 1, 2, 2),
             ("10 × Ausbau 2", {"ausbau_2": 10}, 1, 2, 1), ("Schaltkreis 3", {"schaltkreis_3": 1}, 2, 3, 2), ("10 × Ausbau 3", {"ausbau_3": 10}, 2, 3, 3), ("Schaltkreis 4", {"schaltkreis_4": 1}, 3, 4, 3),
             ("Teilchenring", {"teilchenring": 1}, 3, 4, 3), ("10 × Ausbau 4", {"ausbau_4": 10}, 3, 4, 3), ("Schaltkreis 5", {"schaltkreis_5": 1}, 4, 5, 4), ("Nullkern", {"nullkern": 1}, 4, 5, 4), ("10 × Ausbau 5", {"ausbau_5": 10}, 4, 5, 4)]
    ziele += [(d, {i: 1}, 4, 5, 4) for i, d, _ in I.WELTTEILE] + [("Weltmaschine mit Gehäuse", {"weltmaschine": 1, "weltgehaeuse": 44, "weltglas": 54}, st, 5, 4) for st in (3, 4, 5)]
    for name, was, stufe, bis, schicht in ziele:
        e = aufwand(m, was, stufe, bis, schicht)
        if isinstance(e, set):
            print(f"{name:28} Stufe {stufe}: nicht herstellbar {sorted(e) or ""}")
            continue
        zeit, fe, funde = e
        eng = sorted(zeit.items(), key=lambda z: -z[1])
        text = ", ".join(f"{k} {v:.2f}" for k, v in eng[:7] if v > .004)
        print(f"{name:28} Stufe {stufe}  {funde:10,.0f} Funde  {fe:16,.0f} FE  Stunden mit je einer Maschine: {text}")


def schleifen(m):
    alle = {x[0] for x in I.MASCHINEN}
    strom = {}
    for i, f in I.BRENNWERT.items():
        strom["leerenwerk:" + i] = lambda s, w=f: w * TURBINE[s]
    for i, t in BRENNBAR.items():
        strom[i] = lambda s, w=t: w * SCHWUNGRAD[s]
    strom["leerenwerk:plasma"] = lambda s: PLASMA[s]
    # Ohne Pflanzen, Tiere, Bohrer: Was dann noch Strom oder Stoffe gewinnt, ist ein Fehler. Danach mit Leben, das darf.
    leben = {x[0] for x in I.MASCHINEN if x[3] == "leben"}
    for titel, maschinen in (("ohne Leben", alle - leben), ("mit Leben", alle)):
        for stufe in (1, 5):
            for ertrag, spar in ((0, 0), (0, 4), (2, 2)):
                m.bauen(stufe, maschinen, ertrag, spar, foerdern=False)
                for k, f in strom.items():
                    m.spalte("kraftwerk/" + k, {k: -1}, 0, -f(stufe - 1), "kraftwerk")
                e = m.loese(gewinn=lambda s: -s[3], grenze=1)
                print(f"{titel}, Stufe {stufe}, {ertrag} Ertrag, {spar} Sparsam: Gewinn {-e.fun:,.0f} FE")
                if -e.fun > 1 and "--genau" in sys.argv:
                    for x, s in sorted(zip(e.x, m.spalten), key=lambda z: -abs(z[0] * z[1][3])):
                        if x > 1e-6 and s[4] != "frei":
                            print(f"    {x:10.4f} × {s[0]}  {-x * s[3]:,.0f} FE")
                # Stoffe aus nichts: Jeder Vorgang höchstens einmal, gesucht ist irgendein Überschuss.
                frei = {k for k in FREI}
                m.spalten = [s for s in m.spalten if s[4] != "kraftwerk"]
                for ding in sorted({k for s in m.spalten for k in s[1]} - frei):
                    if not re.fullmatch("minecraft:((iron|gold|copper|netherite)_ingot|redstone|diamond|coal|quartz|emerald|lapis_lazuli|glowstone_dust|bone_meal|obsidian)|ae2:(certus_quartz_crystal|fluix_crystal|silicon|sky_dust)|leerenwerk:(barren_.*|schwefel|steinsalz|fluorit|graphit|leerenkristall|kunststoff|zellkultur)", ding):
                        continue
                    n = len(m.spalten)
                    m.spalte("senke", {ding: -1}, 0, 0, "senke")
                    e = m.loese(gewinn=lambda s: 1 if s[4] == "senke" else 0, grenze=1)
                    if -e.fun > 1e-6:
                        weg = [f"{s[0]}×{x:.2f}" for x, s in zip(e.x, m.spalten) if x > 1e-6 and s[4] not in ("senke", "frei")]
                        print(f"    aus nichts: {ding} ({-e.fun:.3f}) über {', '.join(weg[:9])}")
                    del m.spalten[n:]


if __name__ == "__main__":
    main()
