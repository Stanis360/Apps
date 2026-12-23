"""Weltraum: Nebelhimmel, Sternentor und Schiff von oben -> public/bilder/{all,strudel,tor,schiff}.webp"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
import numpy as np
from PIL import Image, ImageFilter

ZIEL = f'{os.path.dirname(os.path.abspath(__file__))}/../public/bilder'
ROH = os.environ.get('ROH', '/tmp/k3d')


def nebel(b=2048, h=1280):
    rnd = np.random.default_rng(11)

    def rausch(skala, stufen=6, dx=0., dy=0.):
        """Gradientenrauschen, je Stufe doppelt so fein."""
        yy, xx = np.mgrid[0:h, 0:b].astype(np.float32)
        aus, kraft, summe = np.zeros((h, b), np.float32), 1., 0.
        for k in range(stufen):
            f = skala * 2 ** k / h
            u, v = (xx + dx) * f + 40, (yy + dy) * f + 40
            g = rnd.uniform(0, math.tau, (256, 256)).astype(np.float32)
            i, j = np.floor(u).astype(int), np.floor(v).astype(int)
            fu, fv = u - i, v - j
            su, sv = fu ** 3 * (fu * (fu * 6 - 15) + 10), fv ** 3 * (fv * (fv * 6 - 15) + 10)

            def e(a, c):
                w = g[(j + c) & 255, (i + a) & 255]
                return np.cos(w) * (fu - a) + np.sin(w) * (fv - c)
            aus += kraft * ((e(0, 0) * (1 - su) + e(1, 0) * su) * (1 - sv) + (e(0, 1) * (1 - su) + e(1, 1) * su) * sv)
            summe += kraft
            kraft *= .55
        return aus / summe * 1.6 + .5
    glatt = lambda x, a, c: np.clip((x - a) / (c - a), 0, 1) ** 2 * (3 - 2 * np.clip((x - a) / (c - a), 0, 1))
    wx, wy = (rausch(2) - .5) * 520, (rausch(2) - .5) * 520
    yy, xx = np.mgrid[0:h, 0:b].astype(np.float32)
    band = np.exp(-(((yy / h - .5) + (xx / b - .5) * .55 + (rausch(1.5, 4) - .5) * .5) / .30) ** 2)
    a, c, s = rausch(2.6, 7, wx, wy), rausch(3.4, 7, wy, wx), rausch(5, 7, wx * .8, -wy * .8)
    bild = np.zeros((h, b, 3), np.float32) + np.array([22, 16, 31], np.float32)
    for m, f in ((glatt(a, .38, .95) * band, (150, 62, 78)), (glatt(c, .45, .95) * band, (38, 96, 124)), (glatt(a * c * 2, .52, 1.1) * band, (238, 142, 72))):
        bild += m[..., None] * np.array(f, np.float32) * .6
    bild *= (1 - .62 * glatt(s, .5, .78) * band)[..., None]
    # Sterne: viele schwache, wenige helle mit Hof
    sterne = np.zeros((h, b, 3), np.float32)
    for n, lo, hi, r in ((5200, 20, 110, 0), (700, 110, 230, 0), (90, 200, 255, 1)):
        x, y, q = rnd.integers(3, b - 3, n), rnd.integers(3, h - 3, n), rnd.uniform(lo, hi, n)
        t = np.array([(255, 236, 214), (255, 206, 170), (190, 218, 255)], np.float32)[rnd.integers(0, 3, n)] / 255
        for p, z in (((0, 0), 1), *(((d, 0), .45) for d in (-1, 1) if r), *(((0, d), .45) for d in (-1, 1) if r)):
            sterne[y + p[1], x + p[0]] = np.maximum(sterne[y + p[1], x + p[0]], q[:, None] * t * z)
    hof = np.asarray(Image.fromarray(np.clip(sterne, 0, 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(4)), np.float32)
    bild += sterne + hof * 2.2
    bild += rnd.uniform(-1.5, 1.5, (h, b, 1))
    Image.fromarray(np.clip(bild, 0, 255).astype(np.uint8)).save(f'{ZIEL}/all.webp', quality=82, method=6)


def strudel(n=512):
    """Leuchtender Wirbel im offenen Tor; das Spiel dreht ihn."""
    y, x = (np.mgrid[0:n, 0:n].astype(np.float32) + .5) / n * 2 - 1
    r, w = np.hypot(x, y), np.arctan2(y, x)
    arm = np.zeros_like(r)
    for k, (z, d, a) in enumerate(((3, 5.5, 1.), (5, 8., .6), (11, 12., .35), (23, 17., .2))):
        arm += a * (.5 + .5 * np.sin(z * w + d * np.log(r + .06) * 1.4 + k * 2.1)) ** 2
    arm /= 2.15
    kern = np.exp(-(r / .26) ** 2)
    q = np.clip(arm * (1.15 - r * .7) + kern * 1.1 + .12, 0, 1)
    stufen = np.array([(60, 14, 26), (176, 44, 22), (255, 138, 52), (255, 214, 128), (255, 250, 232)], np.float32)
    f = np.dstack([np.interp(q, np.linspace(0, 1, 5), stufen[:, i]) for i in range(3)])
    d = np.clip((1 - r) / .06, 0, 1) * 255
    Image.fromarray(np.dstack([f, d]).astype(np.uint8)).save(f'{ZIEL}/strudel.webp', quality=84, method=6)


def schichten(n=640):
    """Vier nahtlose Reliefs für den Forschungsbaum: Kruste, Strömung, Gestein, Glut. Nur Licht und Schatten, die Farbe liegt darunter."""
    rnd = np.random.default_rng(5)
    yy, xx = np.mgrid[0:n, 0:n].astype(np.float32) / n

    def rausch(fx, fy, stufen=5, dx=0., dy=0.):
        aus, kraft = np.zeros((n, n), np.float32), 1.
        for k in range(stufen):
            a, c = fx * 2 ** k, fy * 2 ** k
            g = rnd.uniform(0, math.tau, (c, a)).astype(np.float32)
            u, v = (xx + dx) * a, (yy + dy) * c
            i, j = np.floor(u).astype(int), np.floor(v).astype(int)
            fu, fv = u - i, v - j
            su, sv = fu * fu * (3 - 2 * fu), fv * fv * (3 - 2 * fv)

            def e(p, q):
                w = g[(j + q) % c, (i + p) % a]
                return np.cos(w) * (fu - p) + np.sin(w) * (fv - q)
            aus += kraft * ((e(0, 0) * (1 - su) + e(1, 0) * su) * (1 - sv) + (e(0, 1) * (1 - su) + e(1, 1) * su) * sv)
            kraft *= .5
        return aus

    def zellen(m, dx=0., dy=0.):
        p = (np.stack(np.meshgrid(np.arange(m), np.arange(m)), -1).reshape(-1, 2) + rnd.uniform(.1, .9, (m * m, 2))) / m
        d = np.full((2, n, n), 9., np.float32)
        for a, c in p:
            u, v = np.abs((xx + dx) % 1 - a), np.abs((yy + dy) % 1 - c)
            q = np.hypot(np.minimum(u, 1 - u), np.minimum(v, 1 - v))
            d[1] = np.where(q < d[0], d[0], np.minimum(d[1], q))
            d[0] = np.minimum(d[0], q)
        return np.clip((d[1] - d[0]) * m, 0, 1)
    wx, wy = rausch(3, 3) * .07, rausch(3, 3) * .07
    hoehen = (
        np.minimum(zellen(4, wx, wy) * 3, 1) * .8 + rausch(4, 8) * .7,
        rausch(2, 9, 5, wx * 2, wy * 2) * 1.6,
        np.minimum(zellen(6, wx, wy) * 2.2, 1) ** .6 * 1.3 + rausch(6, 6) * .8,
        np.abs(rausch(3, 3, 5, wx * 3, wy * 3)) * 2.4,
    )
    for k, h in enumerate(hoehen):
        l = ((np.roll(h, 1, 0) - np.roll(h, -1, 0)) * -1. + (np.roll(h, 1, 1) - np.roll(h, -1, 1)) * -.7) * n / 90
        w = np.clip(l * .5 + (h - h.mean()) * .28, -1, 1)
        w = np.asarray(Image.fromarray(((w + 1) * 127.5).astype(np.uint8)).filter(ImageFilter.GaussianBlur(.8)), np.float32) / 127.5 - 1
        a = np.dstack([np.where(w > 0, 255, 14)] * 3 + [np.abs(w) * np.where(w > 0, 78, 150)]).astype(np.uint8)
        Image.fromarray(a).save(f'{ZIEL}/schicht{k}.webp', quality=74, alpha_quality=70, method=6)


def oben(kasten, px, py, proben):
    import bpy
    import werkzeug as w
    s = w.leeren()
    w.kamera(-1, -1, 1, 1, 10)
    k = bpy.data.objects['kamera']
    k.location, k.rotation_euler = (0, 0, 20), (0, 0, 0)
    k.data.ortho_scale = kasten
    r = s.render
    r.resolution_x, r.resolution_y, r.pixel_aspect_x, r.pixel_aspect_y = px, py, 1, 1
    s.cycles.samples = proben
    w.sonne(.9)
    return w


def tor(fertig):
    w = oben(2.6, 832, 832, 64)
    import bpy
    dunkel, stahl, hell = w.lack(w.DUNKEL, .5), w.metall(w.STAHL_S), w.lack(w.IVORY, .4)
    if not fertig:
        w.ring(0, 0, -.05, 1.12, .012, stahl)
        w.ring(0, 0, -.05, .88, .012, stahl)
        for k in range(48):
            a = w.TAU * k / 48
            c = a + (w.TAU / 48 if k % 2 else -w.TAU / 48)
            w.stab((math.cos(a) * .88, math.sin(a) * .88, -.05), (math.cos(a) * 1.12, math.sin(a) * 1.12, -.05), .007, stahl)
            w.stab((math.cos(a) * .88, math.sin(a) * .88, -.05), (math.cos(c) * 1.12, math.sin(c) * 1.12, -.05), .006, stahl)
    else:
        for k in range(12):
            vor = set(bpy.data.objects)
            h = w.TAU / 24 - .022
            bogen = lambda r0, r1, q=1.: [(math.cos(-h * q + 2 * h * q * i / 10) * r1, math.sin(-h * q + 2 * h * q * i / 10) * r1) for i in range(11)] + [(math.cos(h * q - 2 * h * q * i / 10) * r0, math.sin(h * q - 2 * h * q * i / 10) * r0) for i in range(11)]
            w.prisma(bogen(.86, 1.15), -.1, .12, dunkel, .012)
            w.prisma(bogen(.93, 1.12, .93), .0, .07, hell, .014)
            w.prisma(bogen(.875, .905, .96), -.02, .06, w.glut(w.HEISS, 5), 0)
            w.quader(.955, -.075, .05, .125, .15, .05, w.metall(w.STAHL), .012)
            w.zylinder(1.017, 0, .09, .045, .035, w.gummi(), n=24)
            w.kuppel(1.017, 0, .12, .032, .025, w.glut('#ffb04a', 7))
            for d in (-.2, .2):
                w.quader(.945, d - .012 if d > 0 else d - .012, .065, .16, .024, .014, w.lack(w.ROT, .4), .004)
            w.quader(1.13, -.05, -.06, .09, .1, .07, stahl, .012)
            w.schrauben([(math.cos(q) * rr, math.sin(q) * rr, .07) for q in (-.17, .17) for rr in (.95, 1.1)], r=.009, h=.008)
            o = w.leer(0, 0, 0, *(set(bpy.data.objects) - vor))
            o.rotation_euler.z = w.TAU * (k + .5) / 12
    from rendern import bild
    bild(f'{ROH}/tor_{int(fertig)}.png')


def schiff():
    """Raumfrachter von oben, die Nase zeigt im Bild nach oben."""
    w = oben(2.4, 256, 256, 96)
    hell, rot, st = w.lack(w.IVORY, .35), w.lack(w.ROT, .38), w.metall()
    o = w.rohr_profil([(0, 1.1), (.09, 1.02), (.2, .8), (.27, .5), (.3, .1), (.29, -.45), (.22, -.7), (0, -.72)], hell, fase=0)
    w.ort(o, 0, 0, 0, rx=-math.pi / 2)
    for z, r in ((.62, .255), (-.3, .3)):
        w.ort(w.band_ring(0, 0, 0, r + .012, .03, .07, rot), 0, -z, 0, rx=-math.pi / 2)
    for s in (-1, 1):
        w.prisma([(s * .2, -.1), (s * .78, .42), (s * .78, .72), (s * .2, .55)][::s], -.03, .05, rot, .015)
        w.quader(s * .8 - .05, .3, -.06, .1, .5, .1, st, .03)
        for k in range(2):
            w.quader(s * .42 - .11, .02 + k * .3, .0, .22, .24, .16, w.lack(w.GOLD if k else '#2f6d86', .45), .02)
    w.kuppel(0, -.42, .2, .1, .08, w.glas('#2f7d95', .05, .4))
    for x in (-.12, .12):
        w.ort(w.zylinder(0, 0, 0, .08, .16, st, .11), x, .7, 0, rx=math.pi / 2)
    from rendern import bild
    bild(f'{ROH}/schiff_oben.png')


if __name__ == '__main__':
    was = sys.argv[1:] or ['nebel', 'schichten', 'strudel', 'tor', 'schiff']
    if 'nebel' in was:
        nebel()
    if 'schichten' in was:
        schichten()
    if 'strudel' in was:
        strudel()
    if 'tor' in was:
        tor(False), tor(True)
        a = [Image.open(f'{ROH}/tor_{i}.png') for i in (0, 1)]
        b = Image.new('RGBA', (1664, 832))
        b.paste(a[0], (0, 0)), b.paste(a[1], (832, 0))
        b.save(f'{ZIEL}/tor.webp', quality=86, method=6)
    if 'schiff' in was:
        schiff()
        Image.open(f'{ROH}/schiff_oben.png').save(f'{ZIEL}/schiff.webp', quality=88, method=6)
