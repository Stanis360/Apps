#!/usr/bin/env python3
"""Schreibt aus tools/inhalt alle Daten der Mod nach src/generated/resources (keine Modelle, keine Bilder)."""
import json
import sys
from pathlib import Path

sys.dont_write_bytecode = True
HIER = Path(__file__).resolve().parent
sys.path.insert(0, str(HIER))
from inhalt import bloecke, fluide, gegenstaende, hallen  # noqa: E402

ZIEL = HIER.parent / "src/generated/resources"
MOD = "bunkerwerk"


def zahl(farbe):
    return int(farbe.lstrip("#"), 16)


def schreib(pfad, daten, kompakt=False):
    pfad.parent.mkdir(parents=True, exist_ok=True)
    text = json.dumps(daten, ensure_ascii=False, indent=None if kompakt else 1) + "\n"
    if not pfad.exists() or pfad.read_text("utf8") != text:
        pfad.write_text(text, "utf8")


def inhalt_json():
    from inhalt import vorkommen
    g = []
    for i, form, farbe, de, en, zusatz in gegenstaende.alle():
        g.append({"id": i, "art": zusatz.get("art", "normal"), **{k: v for k, v in zusatz.items() if k != "art"}})
    b = []
    for i, form, art, licht, farbe, von, de, en in bloecke.alle():
        b.append({"id": i, "art": art, "licht": licht, **({"von": von} if von else {})})
    return {
        "hallen": [{"id": h, "farbe": zahl(f), "preis": [{"item": x, "anzahl": n} for x, n in vorkommen.PREISE[h]]}
                   for h, (_, f, _, _) in hallen.HALLEN.items()],
        "maschinen": [{"id": m[0], "halle": m[1], "fe": m[2]} for m in hallen.maschinen()],
        "gegenstaende": g,
        "fluide": [{"id": i, "farbe": zahl(f), "gas": gas} for i, gas, f, _, _, _ in fluide.alle()],
        "bloecke": b,
        "bohrer": [{"ab": ab, "funde": [{"item": x, "gewicht": n} for x, n in f]} for ab, f in vorkommen.BOHRER],
        "schrott": [{"item": x, "gewicht": n} for x, n in vorkommen.SCHROTT],
        "brunnen": [{"ab": ab, "fluid": f, "menge": n} for ab, f, n in vorkommen.BRUNNEN],
        "brennwert": {f"{MOD}:{i}": w for i, _, _, w, _, _ in fluide.alle() if w},
        "meister": list(hallen.HALLEN),
        "startkiste": [{"item": x, "anzahl": n} for x, n in vorkommen.STARTKISTE],
    }


def texte():
    """schluessel -> (de, en)"""
    t = {f"itemGroup.{MOD}": ("Bunkerwerk", "Bunkerwerk")}
    for h, (_, _, de, en) in hallen.HALLEN.items():
        t[f"halle.{MOD}.{h}"] = (de, en)
    for i, _, _, de, en, z in gegenstaende.alle():
        t[f"item.{MOD}.{i}"] = (de, en)
        if z.get("art") == "ausbau":
            _, sde, sen = gegenstaende.AUSBAU[z["stufe"]]
            t[f"item.{MOD}.{i}.text"] = (f"Rechtsklick auf eine Maschine der Stufe {z['stufe'] - 1}: {sde}.",
                                          f"Right-click a tier {z['stufe'] - 1} machine: {sen}.")
    for i, *_, de, en in bloecke.alle():
        t[f"block.{MOD}.{i}"] = (de, en)
    for i, _, _, de, en, sde, sen in hallen.maschinen():
        t[f"block.{MOD}.{i}"] = (de, en)
        t[f"block.{MOD}.{i}.text"] = (sde, sen)
    for i, de, en, sde, sen in hallen.anlagen():
        if i == "anlagenteil":
            continue  # ohne eigenen Namen zeigt Jade den der Anlage, zu der das Teil gehört
        t[f"block.{MOD}.{i}"] = (de, en)
        t[f"block.{MOD}.{i}.text"] = (sde, sen)
    for i, _, _, _, de, en in fluide.alle():
        for k in ("fluid_type", "fluid", "block"):
            t[f"{k}.{MOD}.{i}"] = (de, en)
        t[f"item.{MOD}.{i}_eimer"] = (f"Eimer {de}", f"{en} Bucket")
    for pfad in sorted((HIER / "texte").glob("*.json")):
        for k, (de, en) in json.loads(pfad.read_text("utf8")).items():
            t[k] = (de, en)
    return dict(sorted(t.items()))


def zeichenliste():
    """tools/gegenstaende.json für die Icon- und Texturzeichner."""
    return {
        "gegenstaende": [{"id": i, "form": f, "farbe": c, "de": de, "en": en} for i, f, c, de, en, _ in gegenstaende.alle()],
        "bloecke": [{"id": i, "form": f, "art": a, "farbe": c, **({"von": v} if v else {}), "de": de, "en": en}
                    for i, f, a, _, c, v, de, en in bloecke.alle()],
        "fluide": [{"id": i, "form": "gas" if gas else "fluessig", "farbe": c, "de": de, "en": en}
                   for i, gas, c, _, de, en in fluide.alle()],
    }


def main():
    schreib(ZIEL / MOD / "inhalt.json", inhalt_json())
    t = texte()
    for sprache, n in (("de_de", 0), ("de_at", 0), ("de_ch", 0), ("en_us", 1)):
        schreib(ZIEL / f"assets/{MOD}/lang/{sprache}.json", {k: v[n].replace("ß", "ss") if sprache == "de_ch" else v[n] for k, v in t.items()})
    schreib(HIER / "gegenstaende.json", zeichenliste())
    z = zeichenliste()
    print(len(z["gegenstaende"]), "Gegenstände,", len(z["bloecke"]), "Blöcke,", len(z["fluide"]), "Fluide,", len(t), "Texte")
    from inhalt import ausgabe
    ausgabe.main(ZIEL, schreib)


if __name__ == "__main__":
    main()
