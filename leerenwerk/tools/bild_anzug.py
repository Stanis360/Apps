"""Reinraumanzug, Akkubohrer und ihre Module: Gegenstandsbilder, getragenes Modell und Bohrermodell."""
import numpy as np
from PIL import Image
from farbe import *  # noqa: F403
import bild_items as B

WEISS, GRAU, DUNKEL, CYAN, ORANGE = 0xE6EBEF, 0xAEBAC4, 0x37414D, 0x35C4F5, 0xF29A2E

# ---------------------------------------------------------------- Module, 8 mal 6 Pixel auf der Karte
ZEICHEN = {
    "anzugmodul_nachtsicht": (0x6FE08A, "..3443..\n.355553.\n35511553\n25511542\n.245542.\n..2332.."),
    "anzugmodul_atmung": (0x5FC8F5, ".343....\n35.43.3.\n4...3343\n3...2.3.\n.3432343\n..32..3."),
    "anzugmodul_werkstattblick": (0xF5B73A, "...44...\n..4334..\n..4554..\n.445533.\n.3.33.3.\n44553333"),
    "anzugmodul_versorger": (0xF07A5A, "....2...\n.34.234.\n35544443\n35444433\n.344333.\n..3322.."),
    "anzugmodul_kraftschild": (0x4FA8FF, "34444443\n35554443\n35544433\n.354433.\n..3443..\n...33..."),
    "anzugmodul_rueckenlader": (0xF7CE3E, "...45...\n..45....\n.45544..\n...553..\n...43...\n..43...."),
    "anzugmodul_reichweite": (0x57D0C0, "..3..3..\n.4....4.\n45444454\n34333343\n.3....3.\n..2..2.."),
    "anzugmodul_hitzeschutz": (0xF0642C, "...4....\n..44.3..\n.4544.3.\n.455543.\n.455553.\n..4444.."),
    "anzugmodul_tempo": (0x38BDF5, "55.55...\n.45.45..\n..45.45.\n..34.34.\n.34.34..\n33.33..."),
    "anzugmodul_stufensteiger": (0xA6B8C8, "......55\n......44\n...55543\n...44433\n55543333\n44433333"),
    "anzugmodul_sprung": (0x7BE05A, "...55...\n..5445..\n.544445.\n...44...\n...33...\n.222222."),
    "anzugmodul_daempfer": (0xC79BF2, "...55...\n...44...\n.444444.\n..3443..\n...33...\n45454545"),
    "bohrermodul_glueck": (0x46D7E8, "..4554..\n.455443.\n45544433\n.354433.\n..3433..\n...33..."),
    "bohrermodul_behutsam": (0xF2A6C8, ".....455\n...4554.\n..45543.\n.45433..\n.3433...\n2......."),
    "bohrermodul_me_sender": (0x9B7BF5, ".344443.\n3......3\n..3443..\n.3....3.\n...44...\n...44..."),
}


def zusatzakku():
    b = Bild().form(rechteck(5, 0, 10, 2), B.GOLD).form(rechteck(2, 2, 13, 15), WEISS)
    b.form(rechteck(4, 5, 11, 13), DUNKEL)
    for i, y in enumerate((11, 9, 7)):
        b.fuell(rechteck(5, y, 10, y), [0xE07818, ORANGE, 0xFFC26B][i])
    return b.fuell(rechteck(3, 3, 12, 3), CYAN).punkt(0xE4F8FF, (4, 3), (5, 3))


# ---------------------------------------------------------------- Anzug im Inventar
def helm():
    b = Bild().form(vieleck((4, 1), (11, 1), (14, 4), (14, 12), (12, 14), (3, 14), (1, 12), (1, 4)), WEISS)
    b.form(vieleck((3, 5), (12, 5), (13, 6), (13, 9), (11, 11), (4, 11), (2, 9), (2, 6)), 0x1D4A66)
    b.fuell(rechteck(4, 6, 11, 6), 0x2F7FA8).fuell(linie(4, 9, 7, 6) | linie(5, 9, 8, 6), 0x7FDDFB).fuell(rechteck(5, 10, 10, 10), 0x163A52)
    b.fuell(rechteck(7, 1, 8, 3), GRAU).fuell(rechteck(0, 6, 1, 9), DUNKEL).fuell(rechteck(14, 6, 15, 9), DUNKEL)
    return b.punkt(CYAN, (0, 7), (0, 8), (15, 7), (15, 8)).fuell(rechteck(6, 13, 9, 13), CYAN)


def jacke():
    b = Bild().form(vieleck((4, 1), (11, 1), (15, 3), (15, 9), (12, 9), (12, 15), (3, 15), (3, 9), (0, 9), (0, 3)), WEISS)
    b.fuell(rechteck(3, 5, 3, 9) | rechteck(12, 5, 12, 9), 0x8494A2).fuell(rechteck(5, 1, 10, 2), DUNKEL).fuell(rechteck(6, 1, 9, 1), 0x222B34)
    b.form(rechteck(5, 4, 10, 9), GRAU).fuell(rechteck(6, 5, 9, 8), DUNKEL).fuell(rechteck(7, 6, 8, 7), CYAN).punkt(0xE4F8FF, (7, 6))
    b.fuell(rechteck(1, 8, 2, 8) | rechteck(13, 8, 14, 8), CYAN).fuell(rechteck(4, 11, 11, 11), 0xB4C0CA)
    return b.fuell(rechteck(5, 13, 7, 13), ORANGE).fuell(rechteck(9, 13, 10, 13), 0x8494A2)


def hose():
    b = Bild().form(vieleck((2, 0), (13, 0), (14, 15), (9, 15), (8, 6), (7, 6), (6, 15), (1, 15)), WEISS)
    b.fuell(rechteck(2, 1, 13, 2), DUNKEL).fuell(rechteck(7, 1, 8, 2), CYAN).punkt(ORANGE, (4, 1), (11, 1))
    b.form(rechteck(2, 8, 5, 11), GRAU).form(rechteck(10, 8, 13, 11), GRAU)
    return b.fuell(rechteck(3, 13, 4, 13) | rechteck(11, 13, 12, 13), CYAN)


def stiefel():
    b = Bild()
    for x in (0, 8):
        b.form(vieleck((x + 2, 2), (x + 6, 2), (x + 6, 13), (x, 13), (x, 9), (x + 2, 8)), WEISS)
        b.fuell(rechteck(x, 13, x + 7 - (x > 0), 14), DUNKEL).fuell(rechteck(x + 3, 3, x + 5, 4), GRAU).fuell(rechteck(x + 1, 11, x + 5, 11), CYAN).fuell(rechteck(x + 3, 7, x + 5, 7), 0xB4C0CA)
    return b


def abzeichen(art):
    """Zweite Schicht, das Spiel färbt sie nach der Stufe."""
    b = Bild()
    for x, y in {"helm": ((7, 2), (8, 2)), "jacke": ((1, 5), (1, 6), (14, 5), (14, 6)), "hose": ((3, 9), (4, 9), (11, 9), (12, 9)), "stiefel": ((4, 5), (12, 5), (5, 5), (13, 5))}[art]:
        b.punkt(0xFFFFFF, (x, y))
    return b


# ---------------------------------------------------------------- Getragener Anzug
# Teil, Glied: Quader (Name, Ecke, Maße, Aufblasen). Koordinaten wie im Spielermodell, vorn ist -z, unten ist +y.
ANZUG = {
    "helm": {"head": [
        ("kopf", (-4, -8, -4), (8, 8, 8), .75), ("visier", (-4, -6, -5), (8, 4, 1), .25), ("grat", (-1, -9, -4), (2, 1, 9), .2),
        ("ohr", (-6, -6, -2), (1, 4, 4), .1), ("ohr", (5, -6, -2), (1, 4, 4), .1), ("filter", (-2, -2, -6), (4, 2, 2), 0)]},
    "jacke": {"body": [
        ("rumpf", (-4, 0, -2), (8, 12, 4), .55), ("kragen", (-4, -1, -3), (8, 2, 6), .3), ("brust", (-3, 2, -4), (6, 5, 1), .15), ("ruecken", (-3, 2, 2), (6, 8, 1), .2)],
        "right_arm": [("aermel", (-3, -2, -2), (4, 12, 4), .45), ("schulter", (-4, -3, -3), (5, 4, 6), .05), ("stulpe", (-4, 6, -3), (5, 3, 6), -.1)],
        "left_arm": [("aermel", (-1, -2, -2), (4, 12, 4), .45), ("schulter", (-1, -3, -3), (5, 4, 6), .05), ("stulpe", (-1, 6, -3), (5, 3, 6), -.1)]},
    "hose": {"body": [("guertel", (-4, 10, -2), (8, 2, 4), .65), ("schnalle", (-1, 10, -3), (2, 2, 1), .1)],
             "right_leg": [("bein", (-2, 0, -2), (4, 10, 4), .35), ("knie", (-2, 4, -3), (4, 3, 1), -.05), ("batterie", (-3, 1, -1), (1, 4, 3), 0)],
             "left_leg": [("bein", (-2, 0, -2), (4, 10, 4), .33), ("knie", (-2, 4, -3), (4, 3, 1), -.05), ("batterie", (2, 1, -1), (1, 4, 3), 0)]},
    "stiefel": {"right_leg": [("schaft", (-2, 7, -2), (4, 4, 4), .7), ("sohle", (-3, 11, -4), (6, 1, 7), .1), ("kappe", (-2, 9, -4), (4, 2, 2), .05)],
                "left_leg": [("schaft", (-2, 7, -2), (4, 4, 4), .68), ("sohle", (-3, 11, -4), (6, 1, 7), .08), ("kappe", (-2, 9, -4), (4, 2, 2), .05)]},
}
GROESSE, S = 128, 2


def flaeche(w, h, grund, rand=True):
    """Eine Platte: oben heller, unten dunkler, mit feiner Kante."""
    r = rampe(grund, .8)
    f = np.zeros((h, w, 3))
    for y in range(h):
        f[y] = misch(misch(r[4], r[3], .4), r[3] if h < 6 else misch(r[3], r[2], .35), y / max(1, h - 1))
    if rand and w > 3 and h > 3:
        f[0], f[:, 0] = r[5], misch(r[4], r[5], .4)
        f[-1], f[:, -1] = r[2], misch(r[3], r[2], .7)
    return f


def male(name, seite, w, h):
    """Farbe und Leuchten (0 bis 1) einer Seite, w und h in Bildpunkten."""
    grund = {"visier": 0x1D4A66, "sohle": DUNKEL, "ohr": DUNKEL, "filter": GRAU, "brust": GRAU, "ruecken": GRAU, "kragen": 0xC6D0D8, "guertel": DUNKEL, "schnalle": GRAU, "batterie": DUNKEL,
             "knie": GRAU, "schulter": 0xF1F5F8, "stulpe": GRAU, "grat": GRAU, "kappe": GRAU}.get(name, WEISS)
    f, l = flaeche(w, h, grund), np.zeros((h, w))
    fuge, cy, hell = rgb(0x97A5B1), rgb(CYAN), rgb(0xD8F6FF)
    rund = seite in ("vorn", "hinten", "links", "rechts")

    def strich(y0, y1, x0, x1, c=cy, leucht=1.0):
        f[y0:y1, x0:x1] = c
        l[y0:y1, x0:x1] = leucht
    if name == "kopf":
        if rund:
            f[h - 3] = fuge
            f[4] = misch(f[4], fuge, .6)
        if seite == "hinten":
            strich(5, 6, 5, w - 5)
            f[8:12, 5:w - 5] = rgb(DUNKEL)
            f[9:11:2, 6:w - 6] = rgb(0x5B6977)
        if seite in ("links", "rechts"):
            strich(h - 2, h - 1, 2, w - 2)
        if seite == "oben":
            f[:, 2], f[:, -3] = fuge, fuge
    elif name == "visier":
        for y in range(h):
            for x in range(w):
                f[y, x] = misch(rgb(0x3BA7D8), rgb(0x10324A), min(1, (y + x * .25) / (h + w * .2)))
        if seite == "vorn":
            for i in range(3):
                for y in range(1, h - 1):
                    x = 9 - y + i
                    if 0 <= x < w:
                        f[y, x] = misch(f[y, x], rgb(0xE4F8FF), .65 - .12 * i)
            f[0], f[-1] = rgb(0x26333F), rgb(0x26333F)
            strich(h - 2, h - 1, 2, w - 2, leucht=.8)
    elif name == "ohr" and rund and w > 4:
        strich(2, h - 2, 2, w - 2)
        f[3:h - 3, 3:w - 3] = rgb(DUNKEL)
        l[3:h - 3, 3:w - 3] = 0
    elif name == "filter" and seite == "vorn":
        f[1, 1:-1] = f[h - 2, 1:-1] = rgb(0x55636F)
    elif name == "grat" and seite == "oben":
        strich(2, h - 2, w // 2 - 1, w // 2 + 1)
    elif name == "rumpf" and rund:
        f[h - 8] = fuge
        if seite in ("vorn", "hinten"):
            f[:, w // 2] = misch(f[:, w // 2], fuge, .8)
            strich(h - 6, h - 5, 2, 6)
            strich(h - 6, h - 5, w - 6, w - 2)
        else:
            f[4:h - 9, w // 2 - 1:w // 2 + 1] = rgb(GRAU)
    elif name == "brust" and seite == "vorn":
        f[2:h - 2, 2:w - 2] = rgb(DUNKEL)
        strich(3, h - 3, 4, w - 4)
        strich(4, h - 4, 5, w - 5, hell)
        f[h // 2, 2:4] = f[h // 2, w - 4:w - 2] = rgb(ORANGE)
        l[h // 2, 2:4] = l[h // 2, w - 4:w - 2] = 1
    elif name == "ruecken" and seite == "hinten":
        for i in range(3):
            y = 3 + 4 * i
            f[y:y + 2, 2:w - 2] = rgb(DUNKEL)
            strich(y, y + 1, 3, w - 3, rgb(ORANGE) if i == 2 else cy)
    elif name == "aermel" and rund:
        f[11] = misch(f[11], fuge, .8)
        strich(h - 3, h - 2, 1, w - 1)
    elif name == "schulter" and rund:
        strich(h - 3, h - 2, 1, w - 1)
    elif name == "schulter" and seite == "oben":
        f[2:h - 2, 2:w - 2] = misch(rgb(WEISS), rgb(GRAU), .4)
    elif name == "stulpe" and rund:
        f[2, :] = rgb(DUNKEL)
        if seite in ("links", "rechts"):
            strich(3, 5, 3, 7)
    elif name == "guertel" and rund:
        for x in range(2, w - 2, 5):
            f[1:3, x:x + 3] = rgb(0x66727F)
    elif name == "schnalle" and seite == "vorn":
        strich(1, h - 1, 1, w - 1)
    elif name == "bein" and rund:
        f[h - 3] = fuge
        if seite in ("links", "rechts"):
            f[8:h - 3, w // 2 - 1:w // 2 + 1] = rgb(GRAU)
        if seite == "hinten":
            strich(h - 6, h - 5, 2, w - 2)
    elif name == "knie" and seite == "vorn":
        strich(h - 2, h - 1, 2, w - 2)
    elif name == "batterie" and rund:
        strich(2, h - 2, w // 2 - 1, w // 2, rgb(ORANGE))
    elif name == "schaft" and rund:
        strich(1, 2, 1, w - 1)
        f[4] = fuge
    elif name == "sohle" and rund:
        strich(0, 1, 1, w - 1)
    return np.clip(f, 0, 255), l


def anzug():
    """Bild, Leuchtbild und die Quader mit ihrem Platz im Bild, die der Client einliest."""
    bild, leucht = np.zeros((GROESSE * S, GROESSE * S, 4)), np.zeros((GROESSE * S, GROESSE * S, 4))
    x = y = hoch = 0
    teile = {}
    for teil, glieder in ANZUG.items():
        for glied, quader in glieder.items():
            for name, ecke, (w, h, d), auf in quader:
                if x + 2 * (w + d) > GROESSE:
                    x, y, hoch = 0, y + hoch, 0
                assert y + h + d <= GROESSE
                teile.setdefault(teil, {}).setdefault(glied, []).append([x, y, *ecke, w, h, d, auf])
                for seite, u, v, b, t in (("oben", x + d, y, w, d), ("unten", x + d + w, y, w, d), ("rechts", x, y + d, d, h), ("vorn", x + d, y + d, w, h), ("links", x + d + w, y + d, d, h), ("hinten", x + 2 * d + w, y + d, w, h)):
                    f, l = male(name, seite, b * S, t * S)
                    ort = slice(v * S, (v + t) * S), slice(u * S, (u + b) * S)
                    bild[ort] = np.dstack([f, np.full(l.shape, 255)])
                    leucht[ort] = np.dstack([f, (l > 0) * 255])
                x += 2 * (w + d)
                hoch = max(hoch, h + d)
    return bild, leucht, {"groesse": GROESSE, "teile": teile}


# ---------------------------------------------------------------- Bohrer als Modell, die Spitze zeigt nach Norden
def bohrerstoffe():
    def eben(c, w=16, h=16):
        return np.dstack([flaeche(w, h, c), np.full((h, w), 255)])
    aus = {"bohrer_weiss": eben(WEISS), "bohrer_grau": eben(GRAU), "bohrer_dunkel": eben(DUNKEL)}
    griff = eben(DUNKEL)
    griff[2::3, 1:-1, :3] = rgb(0x222B34)
    aus["bohrer_griff"] = griff
    leucht = np.dstack([np.tile(rgb(CYAN), (16, 16, 1)), np.full((16, 16), 255)])
    leucht[4:12, 4:12, :3] = rgb(0xC8F2FF)
    aus["bohrer_leucht"] = leucht
    marke = np.dstack([flaeche(16, 16, 0xE8E8E8), np.full((16, 16), 255)])
    aus["bohrer_marke"] = marke
    # Wendel: schräge Streifen, im Film wandern sie und der Bohrer scheint sich zu drehen
    r = rampe(0x8E9BA8, 1.3)
    filme = []
    for t in range(8):
        b = np.zeros((16, 16, 4))
        for y in range(16):
            for x in range(16):
                k = (x + y * 2 + t) % 8
                b[y, x] = [*r[[5, 4, 4, 3, 2, 1, 0, 3][k]], 255]
        filme.append(b)
    return aus | {"bohrer_wendel": filme[0], "bohrer_wendel_an": (filme, 1, False)}


def bohrermodell(laeuft):
    e = []

    def q(von, bis, stoff, leucht=False, tint=None, seiten="north south east west up down"):
        flaechen = {}
        for s in seiten.split():
            a, b = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}[s]
            w, h = min(16, abs(bis[a] - von[a])), min(16, abs(bis[b] - von[b]))
            uv = [0, 0, 16, 16] if stoff in ("weiss", "grau", "dunkel", "leucht", "marke") else [0, 0, max(2, w * 1.5), max(2, h * 1.5)]
            flaechen[s] = {"texture": "#" + stoff, "uv": uv} | ({"tintindex": tint} if tint is not None else {})
        d = {"from": list(von), "to": list(bis), "faces": flaechen}
        if leucht:
            d |= {"shade": False, "neoforge_data": {"block_light": 15, "sky_light": 15, "ambient_occlusion": False}}
        e.append(d)
    # Gehäuse
    q((5, 6, 5), (11, 12, 15), "weiss")
    q((5.5, 11.8, 6), (10.5, 12.8, 14), "grau")
    q((6.5, 12.6, 7), (9.5, 13.1, 13), "leucht", True)
    q((4.7, 7, 6), (11.3, 7.9, 14), "marke", tint=1)
    q((4.8, 9.6, 7), (11.2, 10.4, 11), "leucht", True)
    q((4.8, 9.6, 12), (11.2, 10.4, 13), "marke", tint=1)
    q((5.5, 6.5, 15), (10.5, 11.5, 16.2), "dunkel")
    q((6.5, 7.5, 16), (9.5, 10.5, 16.6), "leucht", True)
    # Griff mit Akku am Fuß
    q((6.4, -1, 10.6), (9.6, 6.5, 14), "griff")
    q((7, 3.2, 9.7), (9, 5.4, 10.7), "leucht", True)
    q((5.2, -4, 8.6), (10.8, -1, 15), "weiss")
    q((5, -3, 9.4), (11, -2.2, 14.2), "dunkel")
    q((5.8, -4.4, 9.4), (10.2, -3.9, 14.2), "dunkel")
    # Futter und Spitze
    q((5.6, 6.6, 3.4), (10.4, 11.4, 5), "dunkel")
    q((5.3, 6.3, 4.2), (10.7, 11.7, 4.7), "leucht", True)
    for r, z0, z1 in ((2.6, .6, 3.4), (2.05, -2, .6), (1.5, -4.6, -2), (.95, -7, -4.6), (.45, -9, -7)):
        q((8 - r, 9 - r, z0), (8 + r, 9 + r, z1), "wendel")
    t = "leerenwerk:item/bohrer_"
    return {"textures": {s: t + s for s in ("weiss", "grau", "dunkel", "griff", "leucht", "marke")} | {"wendel": t + ("wendel_an" if laeuft else "wendel"), "particle": t + "grau"}, "gui_light": "front",
            "elements": e, "display": {
                "gui": {"rotation": [25, 125, 0], "translation": [1.4, .6, 0], "scale": [.66, .66, .66]},
                "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [.45, .45, .45]},
                "fixed": {"rotation": [0, 90, 0], "translation": [0, 1, 0], "scale": [.75, .75, .75]},
                "thirdperson_righthand": {"rotation": [80, 0, 0], "translation": [0, 3.5, 3], "scale": [.7, .7, .7]},
                "thirdperson_lefthand": {"rotation": [80, 0, 0], "translation": [0, 3.5, 3], "scale": [.7, .7, .7]},
                "firstperson_righthand": {"rotation": [3, 8, 0], "translation": [-1.5, 3.4, -1.5], "scale": [.46, .46, .46]},
                "firstperson_lefthand": {"rotation": [3, -8, 0], "translation": [-1.5, 3.4, -1.5], "scale": [.46, .46, .46]}}}


# ---------------------------------------------------------------- Zeichen des Werkstattblicks: Strom, voll, fehlt, steht
def blickzeichen():
    aus = []
    for c, z in ((ORANGE, "....55..\n...55...\n..5555..\n...55...\n..55....\n..5....."), (0xE5524A, "55555555\n5.5555.5\n5.5555.5\n5.5555.5\n5......5\n55555555"),
                 (0xE5524A, "..5555..\n.55..55.\n....55..\n...55...\n........\n...55..."), (0xE5524A, "...55...\n...55...\n...55...\n...55...\n........\n...55...")):
        b = Bild().fuell(ellipse(7.5, 7.5, 7.6), 0xFFFFFF).fuell(ellipse(7.5, 7.5, 6.6), 0x202A33).fuell(ellipse(7.5, 7.5, 5.8), c)
        aus.append(b.muster(z, [rgb(0xFFFFFF)] * 6, dx=4, dy=5).p)
    return np.hstack(aus)


def itembilder():
    aus = {k: B.modul(c, z) for k, (c, z) in ZEICHEN.items()} | {"zusatzakku": zusatzakku()}
    for art, b in (("helm", helm), ("jacke", jacke), ("hose", hose), ("stiefel", stiefel)):
        aus["reinraum" + art] = b()
    return aus


def schreiben(bild, schreibe, gen):
    """Alles außer den Itembildern, die laufen über bild_items. bild und schreibe kommen aus aussehen.py."""
    import json
    for art in ("helm", "jacke", "hose", "stiefel"):
        bild(f"item/reinraum{art}_stufe", abzeichen(art))
        schreibe(f"models/item/reinraum{art}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"leerenwerk:item/reinraum{art}", "layer1": f"leerenwerk:item/reinraum{art}_stufe"}})
    for name, b in bohrerstoffe().items():
        bild(f"item/{name}", b)
    schreibe("models/item/akkubohrer_an.json", bohrermodell(True))
    schreibe("models/item/akkubohrer.json", bohrermodell(False) | {"overrides": [{"predicate": {"leerenwerk:bohrt": 1}, "model": "leerenwerk:item/akkubohrer_an"}]})
    bild("gui/werkstattblick", blickzeichen())
    farbe, leucht, teile = anzug()
    bild("models/armor/reinraum_layer_1", farbe)
    bild("models/armor/reinraum_layer_2", farbe)
    bild("models/armor/reinraum_leucht", leucht)
    (gen / "leerenwerk/anzug.json").write_text(json.dumps(teile, separators=(",", ":")) + "\n")
