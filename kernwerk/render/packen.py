"""Packt die Rohbilder in WebP-Bögen (public/bilder) und schreibt die Lagepläne nach src/bilder.json.

Gebäude: je ein Bogen mit Tagbild, Nachtlicht, fünf Schatten und den bewegten Ausschnitten.
Alle Flächen liegen auf Vielfachen von 4, damit das Spiel sie sauber halbieren kann."""
import glob
import json
import os
import sys

import numpy as np
from PIL import Image, ImageFilter

sys.path.insert(0, os.path.dirname(__file__))
ROH = os.environ.get('ROH', '/tmp/k3d')
HIER = os.path.dirname(os.path.abspath(__file__))
ZIEL, PLAN = f'{HIER}/../public/bilder', f'{HIER}/../src/bilder.json'
os.makedirs(ZIEL, exist_ok=True)


def lies(p):
    return np.asarray(Image.open(p).convert('RGBA'))


def kasten(a, luft=1):
    """Kleinster Ausschnitt mit Inhalt, auf 4 Bildpunkte gerundet."""
    y, x = np.where(a[..., 3] > 5)
    if not len(x):
        return 0, 0, 4, 4
    x0, y0 = max(0, (x.min() - luft) // 4 * 4), max(0, (y.min() - luft) // 4 * 4)
    x1, y1 = min(a.shape[1], -(-(x.max() + 1 + luft) // 4) * 4), min(a.shape[0], -(-(y.max() + 1 + luft) // 4) * 4)
    return int(x0), int(y0), int(x1), int(y1)


def bogen(teile, breite):
    """Regalpackung; liefert Bogen und Lage jedes Teils."""
    folge = sorted(range(len(teile)), key=lambda i: -teile[i].shape[0])
    lage, x, y, zeile = [None] * len(teile), 4, 4, 0
    breite = max(breite, max(t.shape[1] for t in teile) + 8)
    for i in folge:
        h, b = teile[i].shape[:2]
        if x + b + 4 > breite:
            x, y, zeile = 4, y + zeile + 4, 0
        lage[i] = (x, y)
        x += -(-b // 4) * 4 + 4
        zeile = max(zeile, -(-h // 4) * 4)
    b = np.zeros((y + zeile + 4, breite, 4), np.uint8)
    for t, (x, y) in zip(teile, lage):
        b[y:y + t.shape[0], x:x + t.shape[1]] = t
    return b, lage


def sichere(name, b, guete=86):
    Image.fromarray(b).save(f'{ZIEL}/{name}.webp', quality=guete, alpha_quality=92, method=6)


def leuchten(p):
    """Nachtlicht auf Schwarz wird zu Farbe mit Deckkraft, damit leere Stellen nichts kosten."""
    a = lies(p)[..., :3].astype(np.float32)
    m = np.clip(a.max(2) - 6, 0, 255)
    f = np.divide(a * 255, a.max(2, keepdims=True), out=np.zeros_like(a), where=a.max(2, keepdims=True) > 0)
    return np.dstack([f, m]).astype(np.uint8)


def gebaeude(d):
    info = json.load(open(f'{d}/info.json'))
    dicht, k, ks = info['dicht'], info['kasten'], info['schatten']
    tag = lies(f'{d}/tag.png')
    teile, wo = [], []

    def nimm(a, ecke, dichte):
        x0, y0, x1, y1 = kasten(a)
        teile.append(a[y0:y1, x0:x1])
        wo.append((ecke[0] + x0 / dichte, ecke[1] + y0 / dichte, dichte))
    nimm(tag, k, dicht)
    nimm(leuchten(f'{d}/nacht.png'), k, dicht)
    for i in range(5):
        s = lies(f'{d}/s{i}.png').copy()
        s[..., :3] = 0
        nimm(s, ks, 48)
    grund = tag.astype(np.int16)
    grund = np.dstack([grund[..., :3] * (grund[..., 3:] / 255), grund[..., 3]]).astype(np.int16)
    for i in range(info.get('bilder', 0)):
        f = lies(f'{d}/f{i:02d}.png')
        g = np.dstack([f[..., :3] * (f[..., 3:] / 255), f[..., 3]]).astype(np.int16)
        rand = lies(f'{d}/f{i:02d}.png')[..., 3]
        m = (np.abs(g - grund).max(2) > 14)
        # Außerhalb des gerenderten Ausschnitts ist das Bild leer; dort gilt das Grundbild.
        gueltig = np.zeros_like(m)
        yy, xx = np.where(rand > 0)
        gueltig[yy.min():yy.max() + 1, xx.min():xx.max() + 1] = True
        m &= gueltig
        maske = Image.fromarray((m * 255).astype(np.uint8)).filter(ImageFilter.MedianFilter(3)).filter(ImageFilter.MaxFilter(7)).filter(ImageFilter.BoxBlur(1.5))
        mm = np.asarray(maske) * gueltig
        o = f.copy()
        o[..., 3] = (f[..., 3].astype(np.float32) * mm / 255).astype(np.uint8)
        nimm(o, k, dicht)
    b, lage = bogen(teile, 1024 if info.get('bilder', 0) > 10 else 512)
    n = os.path.basename(d)
    sichere(n, b)
    e = dict(g=info['groesse'], r=[[x, y, t.shape[1], t.shape[0], round(u, 4), round(v, 4), dd] for t, (x, y), (u, v, dd) in zip(teile, lage, wo)])
    if 'bilder' in info:
        e['dauer'] = info['dauer']
    return n, e


def sammlung(name, muster, ecke, dicht, breite, guete=88):
    plan, teile, namen = {}, [], []
    for p in sorted(glob.glob(f'{ROH}/n/{muster}.png')):
        a = lies(p).copy()
        if name in ('waren', 'erze', 'deko'):
            # Schatten, die bis an den Bildrand reichen, laufen dort weich aus.
            h, b = a.shape[:2]
            rand = np.minimum(np.minimum(np.arange(h), np.arange(h)[::-1])[:, None], np.minimum(np.arange(b), np.arange(b)[::-1])[None]) / 14
            a[..., 3] = np.where(a[..., 3] < 235, a[..., 3] * np.clip(rand, 0, 1), a[..., 3]).astype(np.uint8)
        x0, y0, x1, y1 = kasten(a)
        teile.append(a[y0:y1, x0:x1])
        namen.append((os.path.basename(p)[:-4], ecke[0] + x0 / dicht, ecke[1] + y0 / dicht))
    if not teile:
        return {}
    b, lage = bogen(teile, breite)
    sichere(name, b, guete)
    for (n, u, v), t, (x, y) in zip(namen, teile, lage):
        plan[n] = [x, y, t.shape[1], t.shape[0], round(u, 4), round(v, 4), dicht]
    return plan


if __name__ == '__main__':
    plan = json.load(open(PLAN)) if os.path.exists(PLAN) else dict(haus={}, natur={})
    nur = sys.argv[1:]
    for d in sorted(glob.glob(f'{ROH}/*/info.json')):
        d = os.path.dirname(d)
        if not nur or os.path.basename(d) in nur:
            n, e = gebaeude(d)
            plan['haus'][n] = e
            print(n, os.path.getsize(f'{ZIEL}/{n}.webp') // 1024, 'KB')
    if not nur or 'natur' in nur:
        from natur_rendern import KASTEN
        for name, muster, k, dicht, b in (('erze', 'erz_*', KASTEN['erz'], 96, 1536), ('deko', 'deko_*', KASTEN['deko'], 96, 1536), ('waren', 'w_*', KASTEN['waren'], 200, 1536), ('tunnel', 'tunnel_*', (-.125, -.5), 128, 768), ('meteor', 'meteor_*', KASTEN['meteor'], 112, 768), ('rover', 'rover_*', KASTEN['rover'], 144, 640), ('boden', 'boden_*', (0, 0), 128, 544)):
            plan['natur'][name] = sammlung(name, muster, k, dicht, b)
        # Bänder: 12 Bewegungsschritte nebeneinander, 28 Formen untereinander, je 128 + 8 Rand
        if len(glob.glob(f'{ROH}/n/band_*.png')) == 28 * 12:
            b = np.zeros((28 * 136, 12 * 136, 4), np.uint8)
            for r in range(4):
                for m in range(1, 8):
                    for q in range(12):
                        a = np.pad(lies(f'{ROH}/n/band_{r}_{m}_{q:02d}.png'), ((4, 4), (4, 4), (0, 0)), 'edge')
                        y, x = (r * 7 + m - 1) * 136, q * 136
                        b[y:y + 136, x:x + 136] = a
            b[..., 3] = 255
            Image.fromarray(b[..., :3]).save(f'{ZIEL}/baender.webp', quality=84, method=6)
            plan['natur']['baender'] = {}
    json.dump(plan, open(PLAN, 'w'), separators=(',', ':'))
    print('gesamt', sum(os.path.getsize(p) for p in glob.glob(f'{ZIEL}/*')) // 1024, 'KB')
