"""Rendert die Modelle zu Bildstreifen für das Spiel.

  python rendern.py probe schmelze montage   -> schnelle Einzelbilder nach /tmp/k3d
  python rendern.py gebaeude [namen]         -> Rohbilder nach render/roh (nicht im Repo)
  python packen.py                           -> public/bilder/*.webp und src/bilder.json
"""
import json
import math
import os
import sys
import time

sys.path.insert(0, os.path.dirname(__file__))
import bpy
import numpy as np
from bpy_extras.object_utils import world_to_camera_view
from mathutils import Vector
import werkzeug as w
from modelle import MODELLE

DICHT = 128
SONNEN = (-1.4, -.7, 0, .7, 1.4)
ROH = os.environ.get('ROH', '/tmp/k3d')


def alle(o):
    yield o
    for k in o.children:
        yield from alle(k)


def bild(pfad, ausschnitt=None):
    s = bpy.context.scene
    r = s.render
    r.use_border = bool(ausschnitt)
    r.use_crop_to_border = False
    if ausschnitt:
        r.border_min_x, r.border_max_x, r.border_min_y, r.border_max_y = ausschnitt
    r.filepath = pfad
    bpy.ops.render.render(write_still=True)


def baue(name):
    s = w.leeren()
    fn, g, hoch = MODELLE[name]
    b = fn()
    rand = .3
    k = (-rand, -hoch * w.HOCH - .05, g + rand, g + .3)
    k = tuple(round(v * DICHT / 4) * 4 / DICHT for v in k)
    w.kamera(*k, DICHT)
    return s, g, b, k


def huelle(s, teile):
    """Bildausschnitt, in dem sich die bewegten Teile gerade befinden."""
    bpy.context.view_layer.update()
    dg = bpy.context.evaluated_depsgraph_get()
    p = []
    for t in teile:
        for o in alle(t):
            if o.type in ('MESH', 'CURVE'):
                e = o.evaluated_get(dg)
                p += [world_to_camera_view(s, s.camera, o.matrix_world @ Vector(c)) for c in e.bound_box]
    return min(v.x for v in p), max(v.x for v in p), min(v.y for v in p), max(v.y for v in p)


def nacht(an):
    s = bpy.context.scene
    s.world.node_tree.nodes['himmel'].inputs[1].default_value = 0 if an else w.HIMMEL
    bpy.data.objects['sonne'].hide_render = an
    s.render.film_transparent = not an
    for o in bpy.data.objects:
        if o.type == 'LIGHT' and o.name != 'sonne':
            o.hide_render = not an


def gebaeude(name, probe=False):
    t0 = time.time()
    s, g, b, k = baue(name)
    d = f'{ROH}/{name}'
    os.makedirs(d, exist_ok=True)
    s.cycles.samples = 40 if probe else 72
    nacht(False)
    if b:
        b['stelle'](0)
    if probe:
        bild(f'{ROH}/{name}.png')
        nacht(True)
        bild(f'{ROH}/{name}_n.png')
        print(name, round(time.time() - t0, 1), flush=True)
        return
    info = dict(groesse=g, kasten=k, dicht=DICHT)
    if b:
        n = b['bilder']
        h = []
        for i in range(n):
            b['stelle'](i / n)
            h.append(huelle(s, b['teile']))
        rx, ry = s.render.resolution_x, s.render.resolution_y
        # Etwas Luft für Schatten auf dem eigenen Gebäude
        a = (max(0, min(v[0] for v in h) - .03), min(1, max(v[1] for v in h) + .10), max(0, min(v[2] for v in h) - .08), min(1, max(v[3] for v in h) + .02))
        info.update(bilder=n, dauer=b['dauer'])
        s.cycles.samples = 36
        for i in range(n):
            b['stelle'](i / n)
            bild(f'{d}/f{i:02d}.png', a)
        s.cycles.samples = 72
        for o in b['teile']:
            for c in alle(o):
                c.hide_render = True
    bild(f'{d}/tag.png')
    if b:
        b['stelle'](0)
        for o in b['teile']:
            for c in alle(o):
                c.hide_render = False
    nacht(True)
    s.cycles.samples = 64
    bild(f'{d}/nacht.png')
    nacht(False)
    # Schatten je Sonnenstand, nur der Boden ist sichtbar
    boden = w.quader(-12, -12, -.01, 26, 26, .01, w.gummi(), 0)
    boden.is_shadow_catcher = True
    for o in bpy.data.objects:
        if o.type in ('MESH', 'CURVE') and o is not boden:
            o.visible_camera = False
    s.world.node_tree.nodes['himmel'].inputs[1].default_value = 0
    s.cycles.samples = 16
    hoch = MODELLE[name][2]
    ks = (-.3 - 1.45 * hoch, -.2, g + .3 + 1.45 * hoch, g + .3 + .45 * hoch)
    ks = tuple(round(v * 12) / 12 for v in ks)
    w.kamera(*ks, 48)
    for i, sx in enumerate(SONNEN):
        w.sonne(sx, 4, 5)
        bild(f'{d}/s{i}.png')
    info['schatten'] = ks
    json.dump(info, open(f'{d}/info.json', 'w'))
    print(name, round(time.time() - t0, 1), flush=True)


if __name__ == '__main__':
    art, *namen = sys.argv[1:]
    os.makedirs(ROH, exist_ok=True)
    for n in namen or MODELLE:
        gebaeude(n, art == 'probe')
