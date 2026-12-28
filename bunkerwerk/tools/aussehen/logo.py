"""Mod-Logo: Schriftzug vor der Bunkerwand mit der Weltmaschine in der Mitte.  python3 logo.py"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from PIL import Image
import kasten as K, bloecke as B, anlagen as A, maschinen as M
from kasten import Bild, rampe, misch

BUCHST = {'B': '####./#...#/#...#/####./#...#/#...#/####.', 'U': '#...#/#...#/#...#/#...#/#...#/#...#/.###.', 'N': '#...#/##..#/##..#/#.#.#/#..##/#..##/#...#', 'K': '#...#/#..#./#.#../##.../#.#../#..#./#...#',
          'E': '#####/#..../#..../####./#..../#..../#####', 'R': '####./#...#/#...#/####./#.#../#..#./#...#', 'W': '#...#/#...#/#...#/#.#.#/#.#.#/##.##/#...#'}


def schrift(b, text, x, y, g, farbe):
    """Dicke Metallbuchstaben aus Blöcken der Größe g, mit Kante und Schlagschatten."""
    r = rampe(farbe); P = [(x + (n * 6 + i) * g, y + j * g, i, j, n) for n, c in enumerate(text) for j, l in enumerate(BUCHST[c].split('/')) for i, z in enumerate(l) if z == '#']
    voll = {(a, c) for a, c, *_ in P}
    for a, c, *_ in P: b.rect(a - 1, c - 1, g + 2, g + 4, '#0c0d12')
    for a, c, i, j, n in P:
        b.rect(a, c, g, g, r[2] if j < 4 else misch(r[2], r[1], .5))
        if (a, c - g) not in voll: b.h_(a, c, g, r[4])
        if (a - g, c) not in voll: b.v_(a, c, g, r[3])
        if (a, c + g) not in voll: b.h_(a, c + g - 1, g, r[0])
        if (a + g, c) not in voll: b.v_(a + g - 1, c, g, r[1])


def logo():
    w, h = 256, 128; t = Image.new('RGBA', (w, h))
    wand = [B.fuge(B.grundbeton('#3c3f47', n), '#3c3f47') for n in range(5)]
    for y in range(0, h, 16):
        for x in range(0, w, 16): t.paste(Image.fromarray(wand[(x // 16 * 3 + y // 16 * 5) % 5].a, 'RGBA'), (x, y))
    st = B.T['warnstreifen']('x')[0][0]
    for x in range(0, w, 16):
        s = Image.fromarray(st.a[:7], 'RGBA'); t.paste(s, (x, 0)); t.paste(s, (x, h - 7))
    b = Bild(w, h); b.h_(0, 7, w, '#0c0d12'); b.h_(0, h - 8, w, '#0c0d12'); t.alpha_composite(Image.fromarray(b.a, 'RGBA'))
    def setze(m, s, cx, unten):
        z = K.zeichne(m, True, s * 4); z = z.crop(z.getbbox()); z = z.resize((z.width // 4, z.height // 4), Image.LANCZOS)
        a = z.getchannel('A').point(lambda v: 255 if v > 110 else 0); z.putalpha(a); t.alpha_composite(z, (int(cx - z.width / 2), int(unten - z.height)))
    halle = lambda h_, i: M.baue(h_, [i])[0]
    setze(halle('zerlegen', 'brecher'), 1.75, 24, 76); setze(halle('chemie', 'trennsaeule'), 1.7, 62, 77); setze(halle('mechanik', 'schweissroboter'), 1.75, 194, 76); setze(halle('hochtechnik', 'teilchenring'), 1.75, 232, 76); setze(A.baue(['weltmaschine'])[0], 1.42, 128, 84)
    b = Bild(w, h); schrift(b, 'BUNKERWERK', 9, 85, 4, '#e0a42a'); t.alpha_composite(Image.fromarray(b.a, 'RGBA'))
    p = os.path.join(K.WURZEL, 'src/main/resources/bunkerwerk.png'); t.convert('RGB').save(p, optimize=True); return p


if __name__ == '__main__': print(logo())
