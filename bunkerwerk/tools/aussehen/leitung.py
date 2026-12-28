#!/usr/bin/env python3
"""Aussehen der Leitung: ein Kern, sechs Arme, an Geräten ein Flansch mit farbigem Ring (Farbe = Einstellung des Endes)."""
import os
import sys

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from kasten import KUPFER, STAHL, Bild, NS, misch, rampe, schreibe_json, schreibe_textur  # noqa: E402

# Blickrichtung Norden -> Drehung im Blockzustand
SEITEN = {"north": {}, "east": {"y": 90}, "south": {"y": 180}, "west": {"y": 270}, "up": {"x": 270}, "down": {"x": 90}}
# 3D-Nummer der Richtung, die Farbe des Rings kommt aus LeitungBlock.farbe
NUMMER = {"down": 0, "up": 1, "north": 2, "south": 3, "west": 4, "east": 5}
T = {"particle": f"{NS}:block/leitung_kern", "k": f"{NS}:block/leitung_kern", "r": f"{NS}:block/leitung_rohr", "f": f"{NS}:block/leitung_flansch", "i": f"{NS}:block/leitung_ring"}


def texturen():
    s, k = rampe("#565e68"), rampe(KUPFER)
    # Kern 6x6: dunkle Muffe mit Kupferkreuz
    b = Bild(16, 16, s[2])
    b.kante(s, 5, 5, 6, 6)
    b.rect(7, 7, 2, 2, k[3]); b.px(7, 7, k[4]); b.px(8, 8, k[1])
    schreibe_textur("block/leitung_kern", b)
    # Rohr: drei Adern längs, für Gegenstände, Flüssigkeit und Strom. Längs ist v.
    b = Bild(16, 16, s[1])
    for x, f in zip(range(5, 11), (s[4], "#8fa2b4", s[1], "#4a86c8", s[1], k[3])):
        b.v_(x, 0, 16, f)
    for y in (2, 13):
        b.h_(5, y, 6, s[0])
    schreibe_textur("block/leitung_rohr", b)
    # Flansch 10x10
    r = rampe(STAHL)
    b = Bild(16, 16, r[2])
    b.kante(r, 3, 3, 10, 10)
    for x in (4, 11):
        for y in (4, 11):
            b.px(x, y, r[4])
    b.rect(5, 5, 6, 6, r[0])
    schreibe_textur("block/leitung_flansch", b)
    # Ring: fast weiß, das Spiel färbt ihn
    b = Bild(16, 16, "#f2f2f2")
    for x in range(0, 16, 4):
        b.v_(x, 0, 16, misch("#f2f2f2", "#404040", .25))
    schreibe_textur("block/leitung_ring", b)


def quader(a, b, tex, ohne=(), tint=None, uv=None):
    f = {}
    maß = {"north": (16 - b[0], 16 - b[1], 16 - a[0], 16 - a[1]), "south": (a[0], 16 - b[1], b[0], 16 - a[1]), "west": (a[2], 16 - b[1], b[2], 16 - a[1]),
           "east": (16 - b[2], 16 - b[1], 16 - a[2], 16 - a[1]), "up": (a[0], a[2], b[0], b[2]), "down": (a[0], 16 - b[2], b[0], 16 - a[2])}
    for s, m in maß.items():
        if s in ohne:
            continue
        f[s] = {"uv": list(uv[s]) if uv and s in uv else list(m), "texture": "#" + tex}
        if uv and s in ("west", "east") and tex == "r":
            f[s]["rotation"] = 90
        if tint is not None:
            f[s]["tintindex"] = tint
    return {"from": list(a), "to": list(b), "faces": f}


def modell(name, elemente):
    schreibe_json(f"models/block/leitung/{name}.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": T, "elements": elemente})


def arm(bis=0):
    lang = {s: (5, bis, 11, 5) for s in ("up", "down", "west", "east")}
    return quader((5.5, 5.5, bis), (10.5, 10.5, 5), "r", ("south",) + (("north",) if bis == 0 else ()), uv=lang)


def ende(nr):
    e = [arm(), quader((3, 3, 0), (13, 13, 1), "f"), quader((4, 4, 1), (12, 12, 2.5), "i", ("north",), tint=nr)]
    e[2]["neoforge_data"] = {"block_light": 12, "sky_light": 12}
    return e


def main():
    texturen()
    modell("kern", [quader((5, 5, 5), (11, 11, 11), "k")])
    modell("arm", [arm()])
    teile = [{"apply": {"model": f"{NS}:block/leitung/kern"}}]
    for s, d in SEITEN.items():
        # Der Ring braucht je Richtung eine eigene Nummer, darum sechs Modelle
        modell("ende_" + s, ende(10 + NUMMER[s]))
        teile.append({"when": {s: "rohr"}, "apply": {"model": f"{NS}:block/leitung/arm", **d}})
        teile.append({"when": {s: "ende"}, "apply": {"model": f"{NS}:block/leitung/ende_{s}", **d}})
    schreibe_json("blockstates/leitung.json", {"multipart": teile})
    # Im Inventar ein gerades Stück mit zwei Flanschen
    hinten = [quader((5.5, 5.5, 11), (10.5, 10.5, 16), "r", ("north", "south"), uv={s: (5, 11, 11, 16) for s in ("up", "down", "west", "east")}),
              quader((3, 3, 15), (13, 13, 16), "f"), quader((4, 4, 13.5), (12, 12, 15), "i", ("south",))]
    schreibe_json("models/item/leitung.json", {"parent": "minecraft:block/block", "textures": T, "elements": [quader((5, 5, 5), (11, 11, 11), "k"), *ende(9), *hinten],
                                               "display": {"gui": {"rotation": [30, 225, 0], "scale": [.8, .8, .8]}}})
    print("Leitung geschrieben")


if __name__ == "__main__":
    main()
