"""Flüssigkeiten: drei helle, bewegte Texturen (werden im Spiel eingefärbt), Blockmodelle und Eimer.  python3 fluide.py"""
import json, math, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import kasten as K
from kasten import Bild, NS

D = json.load(open(os.path.join(K.WURZEL, 'src/generated/resources/bunkerwerk/inhalt.json'), encoding='utf-8'))
G = lambda t: (t, t, min(255, t + 4))
TON = [G(176), G(196), G(214), G(232), G(252)]


def wellen(n, bilder, fluss):
    """Ruhige Wasserfläche aus wenigen Tönen, an allen Rändern und in der Zeit geschlossen."""
    aus = []; T = math.tau
    for i in range(bilder):
        p = i / bilder * T; b = Bild(n, n)
        for y in range(n):
            for x in range(n):
                if fluss: u, v = x / 16 * T, (y / 16 - i / bilder * (n // 16)) * T; w = math.sin(u + .9 * math.sin(v)) + .8 * math.sin(2 * u + v + 1.3) + .35 * math.sin(v * 2 + 3 * u)
                else: u, v = x / 16 * T, y / 16 * T; w = math.sin(u + 1.2 * math.sin(v + p)) + math.sin(v * 2 - u + 1 + .9 * math.sin(p)) * .8 + .5 * math.sin(2 * u + v - p)
                t = 4 if w > 1.62 else 3 if w > 1.05 else 1 if w < -1.35 else 2
                b.px(x, y, TON[t], 224)
        aus.append(b)
    return aus


def gas(bilder=16):
    """Weiche Schwaden, durchsichtiger als eine Flüssigkeit."""
    aus = []; T = math.tau
    for i in range(bilder):
        p = i / bilder * T; b = Bild(16, 16)
        for y in range(16):
            for x in range(16):
                u, v = x / 16 * T, y / 16 * T + p; w = math.sin(u + 1.4 * math.sin(v) + math.sin(p)) + math.sin(v + 1.1 * math.sin(u * 2 - p) + 2)
                t = 4 if w > 1.2 else 3 if w > .3 else 2 if w > -.7 else 1; b.px(x, y, TON[t], (0, 96, 120, 148, 176)[t])
        aus.append(b)
    return aus


# Eimer: 0 Umriss .. 4 Glanz, w = Flüssigkeit (kommt aus der zweiten Schicht), H = Henkel
EIMER = """
................
................
....HHHHHHHH....
..HH........HH..
.H00wwwwwwww00H.
.044wwwwwwww110.
.034400000000210
.03344444432210.
..034333332210..
..034333332210..
..034333332210..
...0343332210...
...0343332210...
...0344332210...
....00000000....
................
"""


def eimer():
    from kasten import rampe
    r = rampe('#8a939e'); z = [l.ljust(16, '.')[:16] for l in EIMER.strip('\n').split('\n')]; e, f, g = Bild(16, 16), Bild(16, 16), Bild(16, 16)
    pal = {'0': K.misch(r[0], '#000000', .25), '1': r[1], '2': r[2], '3': r[3], '4': r[4], 'H': r[1]}
    for y, l in enumerate(z):
        for x, c in enumerate(l):
            if c in pal: e.px(x, y, pal[c])
            elif c == 'w':
                e.px(x, y, r[0]); t = 255 if y == 4 and x < 9 else 226 if y == 4 else 205
                f.px(x, y, G(t if t < 252 else 251)); g.px(x, y, G(t if t < 252 else 251))
    # Farbstreifen vorn am Eimer, damit man den Inhalt auch klein erkennt; Gas zusätzlich mit Wölkchen über dem Rand
    for b in (f, g):
        b.rect(5, 8, 5, 4, G(214)); b.h_(5, 8, 5, G(248)); b.h_(5, 11, 5, G(168)); b.v_(9, 8, 4, G(184)); b.px(5, 8, G(251))
    for x, y, t in ((5, 3, 235), (6, 3, 251), (6, 2, 240), (7, 3, 225), (9, 3, 240), (10, 3, 220), (9, 1, 251), (10, 1, 226), (9, 2, 215), (7, 0, 235)): g.px(x, y, G(t))
    return e, f, g


def schreibe():
    K.schreibe_textur('block/fluid_still', wellen(16, 16, False), 4); K.schreibe_textur('block/fluid_fluss', wellen(32, 16, True), 2); K.schreibe_textur('block/fluid_gas', gas(), 5)
    e, f, g = eimer(); K.schreibe_textur('item/eimer', e); K.schreibe_textur('item/eimer_inhalt', f); K.schreibe_textur('item/eimer_gas', g)
    for x in D['fluide']:
        i = x['id']; t = f'{NS}:block/fluid_' + ('gas' if x['gas'] else 'still')
        K.schreibe_json(f'models/block/fluid/{i}.json', {'textures': {'particle': t}}); K.schreibe_json(f'blockstates/{i}.json', {'variants': {'': {'model': f'{NS}:block/fluid/{i}'}}})
        K.schreibe_json(f'models/item/{i}_eimer.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{NS}:item/eimer', 'layer1': f'{NS}:item/eimer_' + ('gas' if x['gas'] else 'inhalt')}})
    print(len(D['fluide']), 'Flüssigkeiten geschrieben')


if __name__ == '__main__': schreibe()
