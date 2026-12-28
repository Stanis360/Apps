"""Erzeugt alle Bilder, Modelle und Blockzustände: python3 tools/aussehen.py"""
import json
import shutil
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
import bild_anzug  # noqa: E402
import bild_items  # noqa: E402
import bild_leitwarte  # noqa: E402
import bild_maschinen as BM  # noqa: E402
import bild_partikel  # noqa: E402
import bild_stoffe as S  # noqa: E402
import inhalt as I  # noqa: E402

GEN = Path(__file__).parent.parent / "src/generated/resources"
ZIEL = GEN / "assets/leerenwerk"
ID = "leerenwerk:"
DREH = {"north": 0, "east": 90, "south": 180, "west": 270}


def schreibe(pfad, daten):
    pfad = ZIEL / pfad
    pfad.parent.mkdir(parents=True, exist_ok=True)
    pfad.write_text(json.dumps(daten, ensure_ascii=False, separators=(",", ":")) + "\n")


def bild(name, b):
    """Einzelbild oder Film (Bilder, Takt, weich)"""
    pfad = ZIEL / f"textures/{name}.png"
    pfad.parent.mkdir(parents=True, exist_ok=True)
    if isinstance(b, tuple):
        bilder, takt, weich = b
        Image.fromarray(np.clip(np.vstack(bilder), 0, 255).astype("uint8"), "RGBA").save(pfad)
        schreibe(f"textures/{name}.png.mcmeta", {"animation": {"frametime": takt, "interpolate": bool(weich)}})
    elif isinstance(b, np.ndarray):
        Image.fromarray(np.clip(b, 0, 255).astype("uint8"), "RGBA").save(pfad)
    else:
        b.bild().save(pfad)


def anzeige(massstab, dy=0):
    """Darstellung im Inventar und in der Hand für Modelle, die höher als ein Block sind"""
    h = .4 * massstab / .625
    return {"gui": {"rotation": [30, 225, 0], "translation": [0, dy, 0], "scale": [massstab] * 3},
            "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [.25 * massstab / .625] * 3},
            "fixed": {"rotation": [0, 0, 0], "translation": [0, dy / 2, 0], "scale": [.5 * massstab / .625] * 3},
            "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [.375 * massstab / .625] * 3},
            "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [h] * 3},
            "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 0, 0], "scale": [h] * 3}}


# Itembild für hohe Anlagen: Maßstab und Verschiebung
HOCH = {"leerenbohrer": (.36, -3), "schwungrad": (.44, -2.2), "heliostat": (.5, -1), "magnetkran": (.52, 1), "trennsaeule": (.54, -1.2), "lichtbogenofen": (.58, -.8), "beutesimulator": (.58, -.8), "erdwaerme": (.52, -.4)}


def stufenmodelle(name, wort, b):
    """Elternmodell und je Stufe ein Kind. Mit Glas ist das Kind aus fester und durchscheinender Schicht zusammengesetzt."""
    partikel = "weltplatte" if name == "weltmaschine" else "huelle"
    ort = f"block/{name}/{wort}"
    fest, glas = b.fertig({}, partikel, glas=False), b.fertig({}, partikel, "translucent", glas=True)
    fest["textures"]["akzent"] = ID + "block/m/akzent_1"
    form = {"display": anzeige(*HOCH[name])} if name in HOCH else {}
    schreibe(f"models/{ort}.json", fest | form)
    if glas["elements"]:
        schreibe(f"models/{ort}_glas.json", glas)
    for n in range(1, 6):
        kind = {"parent": ID + ort, "textures": {"akzent": f"{ID}block/m/akzent_{n}"}}
        if glas["elements"]:
            kind = {"parent": "minecraft:block/block", "loader": "neoforge:composite", "textures": {"particle": fest["textures"]["particle"]}, **form,
                    "children": {"fest": kind, "glas": {"parent": f"{ID}{ort}_glas"}}, "item_render_order": ["fest", "glas"]}
        schreibe(f"models/{ort}_{n}.json", kind)


def maschinen():
    for name in list(BM.M) + list(BM.A):
        for aktiv in (False, True):
            stufenmodelle(name, "an" if aktiv else "aus", BM.modell(name, aktiv))
        schreibe(f"blockstates/{name}.json", {"variants": {f"aktiv={str(a).lower()},facing={f},stufe={n}": {"model": f"{ID}block/{name}/{'an' if a else 'aus'}_{n}"} | ({"y": w} if w else {})
                 for a in (False, True) for f, w in DREH.items() for n in range(1, 6)}})
        # Im Inventar läuft die Maschine, so zeigt sie ihr Kennzeichen; Anlagen tragen dort ihr bewegtes Teil
        wort = "an"
        if name in BM.MIT_TEIL:
            wort = "item"
            stufenmodelle(name, wort, BM.itemmodell(name))
        schreibe(f"models/item/{name}.json", {"parent": f"{ID}block/{name}/{wort}_1", "overrides": [{"predicate": {ID + "stufe": n / 10}, "model": f"{ID}block/{name}/{wort}_{n}"} for n in range(2, 6)]})
    for name in BM.TEIL:
        schreibe(f"models/block/teil/{name}.json", BM.teilmodell(name).fertig({}, "trim"))


def bloecke():
    def leucht(tex, seiten="north east south west".split()):
        return {"from": [0, 0, 0], "to": [16, 16, 16], "shade": False, "neoforge_data": {"block_light": 15, "sky_light": 15, "ambient_occlusion": False},
                "faces": {s: {"texture": tex, "uv": [0, 0, 16, 16], "cullface": s} for s in seiten}}

    def wuerfel(tex, seiten="down up north south west east".split()):
        return {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {s: {"texture": tex, "uv": [0, 0, 16, 16], "cullface": s} for s in seiten}}

    alle = [(b[0], b[3]) for b in I.BLOECKE] + [(k, "metall") for k in S.B if k.startswith("block_")]
    for name, art in alle:
        t = f"{ID}block/{name}"
        m = {"parent": "minecraft:block/cube_all", "textures": {"all": t}}
        rund = "down up north south west east".split()
        if name in ("reinraumglas", "weltglas", "sternglas"):
            m["render_type"] = "minecraft:translucent"
        elif art == "gitter":
            m["render_type"] = "minecraft:cutout"
        elif name in ("reinraumlicht", "sternlicht"):
            m = {"parent": "minecraft:block/block", "textures": {"particle": t, "all": t}, "elements": [leucht("#all", rund)]}
        elif name == "reinraumlichtstreifen":
            m = {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": {"particle": t, "all": t, "leucht": t + "_leucht"}, "elements": [wuerfel("#all"), leucht("#leucht", rund)]}
        elif name == "weltgehaeuse":
            m = {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": {"particle": t, "all": t, "leucht": ID + "block/m/weltader"}, "elements": [wuerfel("#all"), leucht("#leucht", rund)]}
        schreibe(f"models/block/{name}.json", m)
        schreibe(f"blockstates/{name}.json", {"variants": {"": {"model": t}}})
        schreibe(f"models/item/{name}.json", {"parent": t})
    for f in I.FLUESSIG:
        schreibe(f"models/block/fluessig_{f[0]}.json", {"textures": {"particle": f"{ID}block/fluid_{'gas' if f[4] else 'still'}"}})
        schreibe(f"blockstates/fluessig_{f[0]}.json", {"variants": {"": {"model": f"{ID}block/fluessig_{f[0]}"}}})
        schreibe(f"models/item/eimer_{f[0]}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": ID + "item/eimer", "layer1": f"{ID}item/eimer_{'gas' if f[4] else 'inhalt'}"}})


def partikel():
    for art, bilder in bild_partikel.alle().items():
        namen = [f"{art}_{i}" for i in range(len(bilder))]
        for n, b in zip(namen, bilder):
            bild(f"particle/{n}", b)
        schreibe(f"particles/{art}.json", {"textures": [ID + n for n in namen]})


def benutzte_stoffe():
    aus = set()
    for p in (ZIEL / "models").rglob("*.json"):
        d = json.loads(p.read_text())
        for teil in [d, *d.get("children", {}).values()]:
            aus |= {t.removeprefix(ID) for t in teil.get("textures", {}).values()}
    return aus


def main():
    for ordner in ("textures", "models", "blockstates"):
        shutil.rmtree(ZIEL / ordner, ignore_errors=True)
    items = json.loads((GEN / "leerenwerk/inhalt.json").read_text())["items"]
    for name, b in bild_items.alle(items).items():
        bild(f"item/{name}", b)
        if not name.startswith("eimer"):
            schreibe(f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{ID}item/{name}"}})
    bild_anzug.schreiben(bild, schreibe, GEN)
    maschinen()
    bloecke()
    bild_leitwarte.bauen(schreibe, bild)
    for name, b in S.B.items():
        bild(f"block/{name}", b)
    partikel()
    noetig = benutzte_stoffe()
    for name, b in S.T.items():
        if f"block/m/{name}" in noetig:
            bild(f"block/m/{name}", b)
    fehlt = [t for t in noetig if not t.startswith("#") and ":" not in t and not (ZIEL / f"textures/{t}.png").exists()]
    if fehlt:
        raise SystemExit(f"Fehlende Bilder: {sorted(fehlt)}")
    zahl = lambda o: sum(1 for _ in (ZIEL / o).rglob("*.*"))  # noqa: E731
    print(f"{zahl('textures')} Bilddateien, {zahl('models')} Modelle, {zahl('blockstates')} Blockzustände")


if __name__ == "__main__":
    main()
