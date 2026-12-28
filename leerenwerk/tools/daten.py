"""Schreibt aus inhalt.py alle Datendateien der Mod: python3 tools/daten.py"""
import json
import re
import shutil
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import inhalt as I  # noqa: E402

ZIEL = Path(__file__).parent.parent / "src/generated/resources"
DATEN = ZIEL / "data/leerenwerk"
EN = {m[2]: m[3] for m in I.METALLE} | {l[2]: l[3] for l in I.LEGIERUNGEN}


def voll(ident):
    if ident.startswith("#"):
        return ident
    return ident if ":" in ident else "leerenwerk:" + ident


def schreibe(pfad, daten):
    pfad.parent.mkdir(parents=True, exist_ok=True)
    pfad.write_text(json.dumps(daten, ensure_ascii=False, indent=1) + "\n")


def gegenstaende():
    """id, deutsch, englisch, Gruppe"""
    aus = []
    for ident, _, de, en, _, _ in I.METALLE:
        if ident not in I.VANILLA:
            aus += [(f"roh_{ident}", f"Roh{de.lower()}", f"Raw {en}", "erz"), (f"barren_{ident}", f"{de}barren", f"{en} Ingot", "metall")]
        if ident not in I.VANILLA or ident == "kupfer":
            aus.append((f"klumpen_{ident}", f"{de}klumpen", f"{en} Nugget", "metall"))
        aus += [(f"{f}_{ident}", de_.format(de), en_.format(en), "erz") for f, de_, en_ in I.ERZFORMEN]
    for ident, _, de, en, _ in I.LEGIERUNGEN:
        aus += [(f"barren_{ident}", f"{de}barren", f"{en} Ingot", "metall"), (f"klumpen_{ident}", f"{de}klumpen", f"{en} Nugget", "metall")]
    for zeile in I.METALLE + I.LEGIERUNGEN:
        ident, de, en = zeile[0], zeile[2], zeile[3]
        aus += [(f"staub_{ident}", f"{de}staub", f"{en} Dust", "metall"), (f"platte_{ident}", f"{de}platte", f"{en} Plate", "metall")]
        if ident in I.DRAEHTE:
            aus.append((f"draht_{ident}", f"{de}draht", f"{en} Wire", "metall"))
    for gruppe, liste in (("mineral", I.MINERALE), ("bauteil", I.BAUTEILE), ("elektronik", I.ELEKTRONIK), ("technik", I.TECHNIK), ("welt", I.WELTTEILE), ("ausruestung", I.AUSRUESTUNG), ("welt", I.STERNE)):
        aus += [(*z, gruppe) for z in liste]
    return aus


def metallbloecke():
    return [(f"block_{z[0]}", f"{z[2]}block", f"Block of {z[3]}") for z in I.METALLE + I.LEGIERUNGEN if z[0] not in I.VANILLA]


def zutat(text):
    return {"tag": text[1:]} if text.startswith("#") else {"item": voll(text)}


def zerlege(text):
    """"3 #c:x 20%" wird zu (3, "#c:x", 0.2), "250mb wasser" zu ("mb", 250, "wasser")"""
    teile = text.split()
    if re.fullmatch(r"\d+mb", teile[0]):
        return "mb", int(teile[0][:-2]), voll(teile[1])
    chance = 1.0
    if teile[-1].endswith("%"):
        chance = int(teile.pop()[:-1]) / 100
    return (int(teile[0]) if len(teile) > 1 else 1), teile[-1], chance


def rezepte():
    namen = set()
    for maschine, name, ein, aus, ticks, fe in I.REZEPTE:
        assert (maschine, name) not in namen, (maschine, name)
        namen.add((maschine, name))
        d = {"type": "leerenwerk:verarbeitung", "maschine": maschine, "eingaben": [], "proben": [], "fluessig_ein": [], "ausgaben": [], "fluessig_aus": [], "ticks": ticks, "fe": fe}
        if (maschine, name) in I.OHNE_ERTRAG:
            d["ertrag"] = False
        for t in ein:
            a, b, c = zerlege(t)
            if a == "mb":
                d["fluessig_ein"].append({"fluid": c, "menge": b})
            elif c == 0:
                d["proben"].append(zutat(b))
            else:
                assert c == 1, t
                d["eingaben"].append({"zutat": zutat(b), "anzahl": a})
        for t in aus:
            a, b, c = zerlege(t)
            if a == "mb":
                d["fluessig_aus"].append({"fluid": c, "menge": b})
            else:
                d["ausgaben"].append({"id": voll(b), "anzahl": a, "chance": c})
        assert len(d["eingaben"]) <= 6 and len(d["ausgaben"]) <= 6 and len(d["fluessig_ein"]) <= 3 and len(d["fluessig_aus"]) <= 3, name
        schreibe(DATEN / f"recipe/{maschine}/{name}.json", d)
    for name, ergebnis, muster, z in I.WERKBANK:
        n, ident, _ = zerlege(ergebnis)
        schreibe(DATEN / f"recipe/werkbank/{name}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": muster,
                 "key": {k: zutat(v) for k, v in z.items()}, "result": {"id": voll(ident), "count": n}})
    # Klumpen, Barren, Blöcke
    for z in I.METALLE + I.LEGIERUNGEN:
        ident = z[0]
        barren, klumpen, block = I.form("barren", ident), I.form("klumpen", ident), I.form("block", ident)
        paare = [] if ident in ("eisen", "gold") else [(klumpen, barren, "klumpen")]
        if ident not in I.VANILLA:
            paare.append((barren, block, "block"))
        for klein, gross, was in paare:
            art = "klumpen" if was == "klumpen" else "barren"
            schreibe(DATEN / f"recipe/werkbank/{was}_{ident}_zu.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["AAA"] * 3,
                     "key": {"A": zutat(I.tag(art, ident))}, "result": {"id": voll(gross), "count": 1}})
            schreibe(DATEN / f"recipe/werkbank/{was}_{ident}_auf.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
                     "ingredients": [zutat(gross)], "result": {"id": voll(klein), "count": 9}})
        # Im gewöhnlichen Ofen geht das Schmelzen auch
        if ident not in I.VANILLA and len(z) == 6:
            schreibe(DATEN / f"recipe/ofen/roh_{ident}.json", {"type": "minecraft:smelting", "category": "misc", "cookingtime": 200, "experience": 0.5,
                     "ingredient": zutat(I.tag("roh", ident)), "result": {"id": voll(barren)}})


def tags():
    t = {}

    def dazu(tag, ident, art="item"):
        t.setdefault((art, tag), []).append(voll(ident))
    for z in I.METALLE + I.LEGIERUNGEN:
        ident, c = z[0], z[1]
        for form in ("barren", "roh", "klumpen", "block", "staub", "platte", "draht"):
            if form == "roh" and len(z) != 6 or form == "draht" and ident not in I.DRAEHTE:
                continue
            ding = I.form(form, ident)
            tag = I.tag(form, ident)[1:]
            if not ding.startswith("minecraft:"):
                dazu(tag, ding)
                t.setdefault(("item", tag.rsplit("/", 1)[0]), [])
                if "#" + tag not in t[("item", tag.rsplit("/", 1)[0])]:
                    t[("item", tag.rsplit("/", 1)[0])].append("#" + tag)
                if form == "block":
                    dazu(tag, ding, "block")
    dazu("c:dusts/sulfur", "schwefel")
    dazu("c:dusts/coal", "kohlenstaub")
    dazu("c:dusts/diamond", "diamantstaub")
    dazu("c:dusts/quartz", "quarzstaub")
    dazu("c:dusts/obsidian", "obsidianstaub")
    dazu("c:plastic", "kunststoffplatte")
    # Damit nehmen Bücher am Amboss, Rezepte und andere Mods die Ausrüstung als das, was sie ist
    for tag in ("pickaxes", "axes", "shovels"):
        dazu("minecraft:" + tag, "akkubohrer")
    dazu("ftbultimine:included_tools", "akkubohrer")
    for tag, ding in (("head", "helm"), ("chest", "jacke"), ("leg", "hose"), ("foot", "stiefel")):
        dazu(f"minecraft:{tag}_armor", "reinraum" + ding)
    for x in I.LEEREN_BILLIG:
        dazu("leerenwerk:leeren_billig", x)
    for b in alle_bloecke():
        dazu("minecraft:mineable/pickaxe", b[0], "block")
    for (art, tag), werte in t.items():
        raum, pfad = tag.split(":")
        schreibe(ZIEL / f"data/{raum}/tags/{art}/{pfad}.json", {"values": werte})


def alle_bloecke():
    return [(m[0], m[1], m[2]) for m in I.MASCHINEN] + I.ANLAGEN + [(b[0], b[1], b[2]) for b in I.BLOECKE] + metallbloecke()


def main():
    shutil.rmtree(ZIEL / "data", ignore_errors=True)
    dinge = gegenstaende()
    ids = [d[0] for d in dinge] + [b[0] for b in alle_bloecke()]
    assert len(ids) == len(set(ids)), [i for i in ids if ids.count(i) > 1]
    rezepte()
    tags()
    for b in metallbloecke() + [(x[0],) for x in I.BLOECKE] + [("leitwarte",)]:
        schreibe(DATEN / f"loot_table/blocks/{b[0]}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": voll(b[0])}],
                 "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    funde = [voll(zerlege(p)[1]) for a in I.AUFTRAEGE for p in a[5]] + [voll(f) for f, _ in I.KRAN] + [voll(f) for _, s in I.BOHRER for f, _ in s]
    # Jede verwendete Id muss es geben
    bekannt = {voll(i) for i in ids} | {voll(f[0]) for f in I.FLUESSIG}
    text = "\n".join(p.read_text() for p in DATEN.rglob("*.json"))
    fehlt = ({x for x in re.findall(r'"(leerenwerk:[a-z0-9_]+)"', text)} | {f for f in funde if f.startswith("leerenwerk:")}) - bekannt - {"leerenwerk:verarbeitung"}
    if fehlt:
        raise SystemExit(f"Unbekannt: {sorted(fehlt)}")
    schreibe(ZIEL / "leerenwerk/inhalt.json", {
        "bohrer": [{"tiefe": t, "funde": [{"id": voll(f), "gewicht": g} for f, g in s]} for t, s in I.BOHRER], "kran": [{"id": voll(f), "gewicht": g} for f, g in I.KRAN],
        "auftraege": [{"id": a[0], "rang": a[3], "siegel": a[4], "posten": [{"id": voll(zerlege(p)[1]), "menge": zerlege(p)[0]} for p in a[5]]} for a in I.AUFTRAEGE],
        "items": [d[0] for d in dinge], "gruppen": {d[0]: d[3] for d in dinge},
        "bloecke": [{"id": b[0], "art": b[3], "licht": b[4]} for b in I.BLOECKE] + [{"id": b[0], "art": "metall", "licht": 0} for b in metallbloecke()],
        "fluessig": [{"id": f[0], "farbe": f[3], "gas": bool(f[4]), "brennwert": I.BRENNWERT.get(f[0], 0)} for f in I.FLUESSIG],
        "maschinen": [{"id": m[0], "familie": m[3], "fe": m[4],
                       "ein": max(len([e for e in r[2] if "mb " not in e and not e.endswith(" 0%")]) for r in I.REZEPTE if r[0] == m[0]),
                       "proben": max(len([e for e in r[2] if e.endswith(" 0%")]) for r in I.REZEPTE if r[0] == m[0]),
                       "aus": max(len([e for e in r[3] if "mb " not in e]) for r in I.REZEPTE if r[0] == m[0]),
                       "fluessig_ein": max(len([e for e in r[2] if "mb " in e]) for r in I.REZEPTE if r[0] == m[0]),
                       "fluessig_aus": max(len([e for e in r[3] if "mb " in e]) for r in I.REZEPTE if r[0] == m[0])} for m in I.MASCHINEN]})
    extra = {}
    for datei in sorted(Path(__file__).parent.glob("texte*.json")):
        extra |= json.loads(datei.read_text())
    de, en = {}, {}
    for ident, d, e, _ in dinge:
        de[f"item.leerenwerk.{ident}"], en[f"item.leerenwerk.{ident}"] = d, e
    for ident, d, e in alle_bloecke():
        de[f"block.leerenwerk.{ident}"], en[f"block.leerenwerk.{ident}"] = d, e
    for f in I.FLUESSIG:
        de[f"fluid_type.leerenwerk.{f[0]}"], en[f"fluid_type.leerenwerk.{f[0]}"] = f[1], f[2]
        de[f"item.leerenwerk.eimer_{f[0]}"], en[f"item.leerenwerk.eimer_{f[0]}"] = f"{f[1]}-Eimer", f"{f[2]} Bucket"
    for ident, d, e in I.FAMILIEN:
        de[f"leerenwerk.familie.{ident}"], en[f"leerenwerk.familie.{ident}"] = d, e
    for a in I.AUFTRAEGE:
        de[f"leerenwerk.auftrag.{a[0]}"], en[f"leerenwerk.auftrag.{a[0]}"] = a[1], a[2]
    for k, (d, e) in extra.items():
        de[k], en[k] = d, e
    for code, texte in (("de_de", de), ("de_at", de), ("de_ch", de), ("en_us", en)):
        schreibe(ZIEL / f"assets/leerenwerk/lang/{code}.json", texte)
    print(f"{len(dinge)} Gegenstände, {len(alle_bloecke())} Blöcke, {len(I.FLUESSIG)} Flüssigkeiten, {len(I.REZEPTE)} Maschinenrezepte, {len(I.WERKBANK)} Werkbankrezepte")


if __name__ == "__main__":
    main()
