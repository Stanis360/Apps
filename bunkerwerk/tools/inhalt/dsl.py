"""Kurzschrift für Rezepte.

Maschinen:  Block beginnt mit [maschine] <Standardzeit>, dann je Zeile
    2 bruch_eisen + 200mb water > 3 rein_eisen + staub_stein@25 : 120
  Zahl vorn = Anzahl, 200mb = Flüssigkeit, @25 = Chance in Prozent, ": Zeit" nur bei Abweichung,
  "!" am Ende = das ME-Netz bekommt das Rezept nie von selbst angeboten.
  Metallformen (platte_eisen) werden als Zutat zum c:-Tag, schmelzgut_eisen nimmt Barren oder Staub.
Namen ohne Vorsatz: erst unsere, sonst Minecraft. ae2:x und #tag:x gehen auch.

netz: das erste Rezept je Ergebnis (erste sichere Ausgabe) bekommt netz:true, außer es schlösse einen Kreis.
"""
import re

from . import bloecke, fluide, gegenstaende, hallen, metalle

MOD = "bunkerwerk:"
EIGEN = {g[0] for g in gegenstaende.alle()} | {b[0] for b in bloecke.alle()} | {m[0] for m in hallen.maschinen()} | {a[0] for a in hallen.anlagen()}
FLUIDE = {f[0] for f in fluide.alle()}
_FORM = re.compile(r"(%s)_(\w+)$" % "|".join(metalle.FORMEN))
HALB_TAGS = {"staub_kohle": "c:dusts/coal", "staub_schwefel": "c:dusts/sulfur", "staub_salz": "c:dusts/salt", "staub_quarz": "ae2:all_quartz_dust",
             "staub_diamant": "c:dusts/diamond", "staub_obsidian": "c:dusts/obsidian", "staub_holz": "c:dusts/wood"}


def ergebnis(name):
    if ":" in name:
        return name
    m = _FORM.match(name)
    if m and m[2] in metalle.ALLE and m[2] in metalle.FORMEN[m[1]][3] or (m and m[2] in metalle.VANILLA and m[1] in ("barren", "roh")):
        return metalle.ding(m[1], m[2])
    return (MOD if name in EIGEN else "minecraft:") + name


def zutat(name):
    if name.startswith("#"):
        return {"tag": name[1:]}
    if name.startswith("schmelzgut_"):
        return {"tag": f"{MOD}schmelzgut/{metalle.ALLE[name[11:]][0]}"}
    if name in HALB_TAGS and name != "staub_quarz":
        return {"tag": HALB_TAGS[name]}
    m = _FORM.match(name)
    if m and m[2] in metalle.ALLE and ergebnis(name).split(":")[1] in ({name} | {f"{metalle._V.get(m[2])}_ingot", f"raw_{metalle._V.get(m[2])}"}):
        return {"tag": metalle.tag(m[1], m[2])}
    return {"item": ergebnis(name)}


def fluid(name):
    return name if ":" in name else (MOD if name in FLUIDE else "minecraft:") + name


_TEIL = re.compile(r"(?:(\d+)(mb)?\s+)?(\S+?)(?:@(\d+))?$")


def _teile(text):
    for t in text.split(" + "):
        m = _TEIL.match(t.strip())
        if not m:
            raise ValueError(t)
        yield int(m[1] or 1), bool(m[2]), m[3], int(m[4] or 100) / 100


def lies(text):
    """Text -> Liste von Rezepten (dict wie in der JSON-Datei, dazu '_nie')."""
    out, masch, std = [], None, 100
    fe = {m[0]: m[2] for m in hallen.maschinen()}
    for z in text.splitlines():
        z = z.split("//")[0].strip()
        if not z:
            continue
        if z.startswith("["):
            m = re.match(r"\[(\w+)\]\s*(\d+)?", z)
            masch, std = m[1], int(m[2] or 100)
            assert masch in fe, masch
            continue
        nie = z.endswith("!")
        z = z.rstrip("! ")
        zeit = std
        if " : " in z:
            z, t = z.rsplit(" : ", 1)
            zeit = int(t)
        links, rechts = z.split(" > ")
        r = {"type": MOD + "verarbeitung", "maschine": masch, "ein": [], "fluid_ein": [], "aus": [], "fluid_aus": [], "zeit": zeit, "fe": fe[masch]}
        for n, mb, name, _ in _teile(links):
            if mb:
                r["fluid_ein"].append({"fluid": fluid(name), "menge": n})
            else:
                r["ein"].append({"zutat": zutat(name), "anzahl": n})
        for n, mb, name, c in _teile(rechts):
            if mb:
                r["fluid_aus"].append({"fluid": fluid(name), "menge": n})
            else:
                r["aus"].append({"item": ergebnis(name), "anzahl": n, "chance": c})
        r["_nie"] = nie
        out.append(r)
    return out


def haupt(r):
    """Hauptergebnis: erster Gegenstand, sonst erste Flüssigkeit."""
    return r["aus"][0]["item"] if r["aus"] else r["fluid_aus"][0]["fluid"]


def bestellziel(r):
    """Wofür das ME-Netz das Rezept bestellt: die erste Ausgabe, die sicher kommt. Beim Rohöl ist das der Diesel und nicht der Schwefel. None, wenn alles Zufall ist."""
    return next((a["item"] for a in r["aus"] if a["chance"] >= 1), r["fluid_aus"][0]["fluid"] if r["fluid_aus"] else None)


def _knoten(r):
    return [next(iter(e["zutat"].items())) for e in r["ein"]] + [("item", f["fluid"]) for f in r["fluid_ein"]]


def netze(rezepte, tags):
    """Setzt netz: je Ergebnis genau eines, ohne Kreise. tags: tag -> Menge von Ids (für Zutaten)."""
    kanten, vergeben = {}, set()

    def zutaten(r):
        s = set()
        for art, x in _knoten(r):
            s |= tags.get(x, set()) if art == "tag" else {x}
        return s

    def erreicht(von, ziel):
        stapel, gesehen = list(von), set()
        while stapel:
            x = stapel.pop()
            if x == ziel:
                return True
            if x not in gesehen:
                gesehen.add(x)
                stapel += kanten.get(x, ())
        return False

    for r in rezepte:
        nie, ziel = r.pop("_nie"), bestellziel(r)
        z = zutaten(r)
        r["netz"] = not nie and ziel is not None and ziel not in vergeben and not erreicht(z, ziel)
        if r["netz"]:
            vergeben.add(ziel)
            kanten[ziel] = z
    return rezepte
