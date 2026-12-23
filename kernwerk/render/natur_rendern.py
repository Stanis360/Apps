"""Rendert Erze, Felsen, Waren und Bänder: python natur_rendern.py erz|deko|waren|band|tunnel [Filter]"""
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
import bpy
import werkzeug as w
import natur as n
from rendern import ROH, bild


def szene(kasten, dicht, proben, boden=True):
    s = w.leeren()
    w.kamera(*kasten, dicht)
    s.cycles.samples = proben
    if boden:
        b = w.quader(-6, -6, -.03, 13, 13, .03, w.gummi(), 0)
        b.is_shadow_catcher = True
    return s


def lauf(name, kasten, dicht, bau, proben=48, boden=True):
    szene(kasten, dicht, proben, boden)
    bau()
    for o in bpy.data.objects:
        if o.type == 'LIGHT' and o.name != 'sonne':
            o.hide_render = True
    bild(f'{ROH}/n/{name}.png')
    print(name, flush=True)


KASTEN = {'erz': (-.25, -.5, 1.25, 1.25), 'deko': (-.25, -.75, 1.5, 1.25), 'waren': (.1, .0, .9, .8), 'rover': (0, 0, 1, 1), 'meteor': (0, 0, 3, 3)}
SETS = {frozenset(z) for m in range(1, 8) for z in [[i + 1 for i in range(3) if m >> i & 1]]}

if __name__ == '__main__':
    art = sys.argv[1]
    filt = sys.argv[2] if len(sys.argv) > 2 else ''
    os.makedirs(f'{ROH}/n', exist_ok=True)
    if art == 'erz':
        for p in n.FARBEN:
            for k in ('erz', 'roh', 'eigen'):
                for v in range(6):
                    name = f'erz_{p}_{k}_{v}'
                    if filt in name:
                        lauf(name, KASTEN['erz'], 96, lambda: n.erz(p, k, v))
    if art == 'deko':
        for p in n.FARBEN:
            for k in range(len(n.DEKO[p])):
                for v in range(3):
                    name = f'deko_{p}_{k}_{v}'
                    if filt in name:
                        lauf(name, KASTEN['deko'], 96, lambda: n.deko(p, k, v))
    if art == 'waren':
        for name, bau in n.WAREN.items():
            if filt in name:
                lauf('w_' + name, KASTEN['waren'], 200, bau)
    if art == 'band':
        for r in range(4):
            for m in range(1, 8):
                zu = [(r + 1 + i) % 4 for i in range(3) if m >> i & 1]
                name = f'band_{r}_{m}'
                if filt not in name:
                    continue
                s = szene((0, 0, 1, 1), 128, 40, False)
                # Bänder sind flach und müssen in jede Richtung nahtlos anschließen, also genau von oben.
                k = bpy.data.objects['kamera']
                k.location, k.rotation_euler, k.data.ortho_scale = (.5, -.5, 20), (0, 0, 0), 1
                s.render.pixel_aspect_x = s.render.pixel_aspect_y = 1
                st = n.band(r, zu)
                for q in range(1 if 'PROBE' in os.environ else 12):
                    st(q / 12)
                    bild(f'{ROH}/n/{name}_{q:02d}.png')
                print(name, flush=True)
    if art == 'tunnel':
        for r in range(4):
            for a in (0, 1):
                lauf(f'tunnel_{r}_{a}', (-.125, -.5, 1.125, 1.125), 128, lambda: n.tunnel(r, a), 56, False)
    if art == 'boden':
        for a in ('stahl', 'beton', 'warnung'):
            for v in range(4):
                lauf(f'boden_{a}_{v}', (0, 0, 1, 1), 128, lambda: n.boden(a, v), 48, False)
    if art == 'rover':
        for r in range(16):
            lauf(f'rover_{r:02d}', KASTEN['rover'], 144, lambda: n.rover(r), 56)
    if art == 'meteor':
        for h in (0, 1):
            lauf(f'meteor_{h}', KASTEN['meteor'], 112, lambda: n.meteor(h), 96)
