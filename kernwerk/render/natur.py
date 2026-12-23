"""Erze, Felsen, Pflanzen, Waren und Förderbänder als 3D-Modelle."""
import math
import random
from math import cos, pi, sin
import bmesh
import bpy
from mathutils import Matrix, Vector, noise
from werkzeug import *
from werkzeug import _neu, _objekt, _mat

FARBEN = {
    'eis': dict(erz=('#6f7a5e', '#a3ad8b', '#4f573f'), roh=('#b98fd0', '#e6cdf0', '#8a63a5'), eigen=('#5fb4de', '#e2f6ff', '#3a86b4'), fels=('#7f8fa6', '#5b6780'), kappe='#f4f9ff', barren='#c5cbb4', stoff='#9fd8ec'),
    'lava': dict(erz=('#5d74a8', '#a9bde6', '#3d4f7c'), roh=('#8d868f', '#bdb6be', '#5e5862'), eigen=('#ff7a1f', '#ffd25a', '#a52a12'), fels=('#4a3a42', '#2a1f27'), kappe=None, barren='#b9c4dc', stoff='#b8935e'),
    'wueste': dict(erz=('#f6e2b8', '#ffffff', '#c9a468'), roh=('#3f9c86', '#8fd9bd', '#256253'), eigen=('#7d4a34', '#a86c4a', '#54301f'), fels=('#b5763f', '#8a5230'), kappe='#e3b26a', barren='#7f8aa6', stoff='#e0793a'),
    'salz': dict(erz=('#b48ad6', '#e4ccf5', '#7d57a0'), roh=('#f08a6a', '#ffd0bd', '#b3543a'), eigen=('#3fb0a8', '#b5f0e6', '#23766f'), fels=('#c9b2ba', '#9c838f'), kappe='#fbf2f2', barren='#d8d2ea', stoff='#f4f1e6'),
}


def fels_mat(farbe, dunkel, kappe=None, ader=None, glueh=None, metallisch=.55):
    k = ('fels', farbe, dunkel, kappe, ader, glueh)
    if k in _mat:
        return _mat[k]
    m, n, l, b = _neu('fels')
    geo = n.new('ShaderNodeTexCoord')
    lage = n.new('ShaderNodeNewGeometry')

    def rausch(s, d=6, v=0.):
        t = n.new('ShaderNodeTexNoise')
        t.inputs['Scale'].default_value, t.inputs['Detail'].default_value, t.inputs['Distortion'].default_value = s, d, v
        l.new(lage.outputs['Position'], t.inputs['Vector'])
        return t.outputs['Fac']

    def rampe(w, a, c, fa, fc):
        r = n.new('ShaderNodeValToRGB')
        e = r.color_ramp.elements
        e[0].position, e[0].color, e[1].position, e[1].color = a, fa, c, fc
        l.new(w, r.inputs[0])
        return r.outputs[0]

    def mische(f, a, c):
        t = n.new('ShaderNodeMix')
        t.data_type = 'RGBA'
        l.new(f, t.inputs[0])
        for i, w in ((6, a), (7, c)):
            if isinstance(w, tuple):
                t.inputs[i].default_value = w
            else:
                l.new(w, t.inputs[i])
        return t.outputs[2]
    s, w = (0, 0, 0, 1), (1, 1, 1, 1)
    f = rampe(rausch(5.5, 8, .4), .32, .68, lin(dunkel), lin(farbe))
    ao = n.new('ShaderNodeAmbientOcclusion')
    ao.samples = 3
    ao.inputs['Distance'].default_value = .1
    f = mische(rampe(ao.outputs['AO'], .35, .8, w, s), f, tuple(v * .35 for v in lin(dunkel)[:3]) + (1,))
    if ader:
        maske = rampe(rausch(8, 4, .8), .43, .50, s, w)
        f = mische(maske, f, rampe(rausch(20, 3), .3, .7, lin(ader[2]), lin(ader[1])))
        mr = n.new('ShaderNodeMath')
        mr.operation = 'MULTIPLY'
        mr.inputs[1].default_value = metallisch
        l.new(maske, mr.inputs[0])
        l.new(mr.outputs[0], b.inputs['Metallic'])
        r = n.new('ShaderNodeMapRange')
        r.inputs[3].default_value, r.inputs[4].default_value = .85, .3
        l.new(maske, r.inputs[0])
        l.new(r.outputs[0], b.inputs['Roughness'])
    else:
        b.inputs['Roughness'].default_value = .85
    if kappe:
        z = n.new('ShaderNodeSeparateXYZ')
        l.new(lage.outputs['Normal'], z.inputs[0])
        a = n.new('ShaderNodeMath')
        a.operation = 'ADD'
        l.new(z.outputs[2], a.inputs[0])
        q = n.new('ShaderNodeMath')
        q.operation = 'MULTIPLY'
        q.inputs[1].default_value = .5
        l.new(rausch(8, 5), q.inputs[0])
        l.new(q.outputs[0], a.inputs[1])
        f = mische(rampe(a.outputs[0], .92, 1.02, s, w), f, lin(kappe))
    if glueh:
        maske = rampe(rausch(3.4, 2, 1.2), .485, .5, s, w)
        m2 = rampe(rausch(3.4, 2, 1.2), .5, .515, w, s)
        x = n.new('ShaderNodeMix')
        x.data_type, x.blend_type = 'RGBA', 'MULTIPLY'
        x.inputs[0].default_value = 1
        l.new(maske, x.inputs[6])
        l.new(m2, x.inputs[7])
        l.new(x.outputs[2], b.inputs['Emission Strength'])
        b.inputs['Emission Color'].default_value = lin(glueh)
        v = n.new('ShaderNodeMath')
        v.operation = 'MULTIPLY'
        v.inputs[1].default_value = 4
        l.new(x.outputs[2], v.inputs[0])
        l.new(v.outputs[0], b.inputs['Emission Strength'])
    l.new(f, b.inputs['Base Color'])
    bu = n.new('ShaderNodeBump')
    bu.inputs['Strength'].default_value, bu.inputs['Distance'].default_value = .5, .03
    l.new(rausch(16, 8), bu.inputs['Height'])
    l.new(bu.outputs[0], b.inputs['Normal'])
    _mat[k] = m
    return m


def kristall_mat(mitte, hell, dunkel, klar=.35, rau=.14):
    k = ('kristall', mitte, klar)
    if k in _mat:
        return _mat[k]
    m, n, l, b = _neu('kristall')
    geo = n.new('ShaderNodeNewGeometry')
    z = n.new('ShaderNodeSeparateXYZ')
    l.new(geo.outputs['Position'], z.inputs[0])
    t = n.new('ShaderNodeTexNoise')
    t.inputs['Scale'].default_value, t.inputs['Detail'].default_value = 7, 4
    l.new(geo.outputs['Position'], t.inputs['Vector'])
    a = n.new('ShaderNodeMath')
    a.operation = 'MULTIPLY_ADD'
    a.inputs[1].default_value = 1.5
    l.new(z.outputs[2], a.inputs[0])
    l.new(t.outputs['Fac'], a.inputs[2])
    r = n.new('ShaderNodeValToRGB')
    e = r.color_ramp.elements
    e[0].position, e[0].color, e[1].position, e[1].color = .38, lin(dunkel), 1.0, lin(hell)
    x = e.new(.66)
    x.color = lin(mitte)
    l.new(a.outputs[0], r.inputs[0])
    l.new(r.outputs[0], b.inputs['Base Color'])
    b.inputs['Roughness'].default_value = rau
    b.inputs['Transmission Weight'].default_value = klar
    b.inputs['Coat Weight'].default_value = .6
    b.inputs['Emission Strength'].default_value = .10
    l.new(r.outputs[0], b.inputs['Emission Color'])
    _mat[k] = m
    return m


def brocken(x, y, r, mat, rnd, platt=.75, n=16, fase=.05, tief=.25):
    """Behauener Fels: Hülle aus Zufallspunkten."""
    bm = bmesh.new()
    for k in range(n):
        v = Vector((rnd.gauss(0, 1), rnd.gauss(0, 1), rnd.gauss(0, 1))).normalized() * r * rnd.uniform(.82, 1.08)
        bm.verts.new((v.x, v.y * .95, v.z * platt))
    g = bmesh.ops.convex_hull(bm, input=bm.verts)
    bmesh.ops.delete(bm, geom=[v for v in bm.verts if not v.link_faces], context='VERTS')
    o = _objekt(bm, mat, fase * r, 2, name='fels')
    return ort(o, x, y, r * platt * (1 - tief) - .0, rz=rnd.uniform(0, TAU))


def nadel(x, y, z, l, r, mat, kipp, richt, rnd, ecken=6, spitze=.28):
    """Sechseckiger Kristall mit Spitze."""
    bm = bmesh.new()
    unten, oben = [], []
    for k in range(ecken):
        q = r * rnd.uniform(.85, 1.12)
        a = TAU * k / ecken
        unten.append(bm.verts.new((cos(a) * q * .8, sin(a) * q * .8, -.08)))
        oben.append(bm.verts.new((cos(a) * q, sin(a) * q, l * (1 - spitze) * rnd.uniform(.92, 1.06))))
    s = bm.verts.new((r * rnd.uniform(-.3, .3), r * rnd.uniform(-.3, .3), l))
    for k in range(ecken):
        m = (k + 1) % ecken
        bm.faces.new((unten[k], unten[m], oben[m], oben[k]))
        bm.faces.new((oben[k], oben[m], s))
    o = _objekt(bm, mat, min(.012, r * .15), 1, glatt=False)
    ort(o, x, y, z)
    o.rotation_mode = 'AXIS_ANGLE'
    o.rotation_axis_angle = (kipp, -sin(richt), cos(richt), 0)
    return o


def drusen(x, y, r, mat, rnd, n=6, hoch=1.):
    for k in range(n):
        a = k * TAU / n + rnd.uniform(-.4, .4)
        d = 0 if k == 0 else r * rnd.uniform(.25, .6)
        k2 = 0.12 if k == 0 else rnd.uniform(.3, .75)
        nadel(x + cos(a) * d, y - sin(a) * d, 0, r * (2.1 if k == 0 else rnd.uniform(1.1, 1.8)) * hoch, r * rnd.uniform(.2, .32), mat, k2, a, rnd)


def saeulen(x, y, r, mat, rnd, n=7, hoch=.6):
    """Basaltsäulen dicht an dicht."""
    s = r * .42
    orte = [(0, 0)] + [(cos(k * TAU / 6) * s * 1.76, sin(k * TAU / 6) * s * 1.76) for k in range(6)]
    for u, v in orte[:n]:
        bm = bmesh.new()
        h = hoch * rnd.uniform(.35, 1)
        a = [bm.verts.new((cos(k * TAU / 6 + pi / 6) * s, sin(k * TAU / 6 + pi / 6) * s, 0)) for k in range(6)]
        c = [bm.verts.new((cos(k * TAU / 6 + pi / 6) * s, sin(k * TAU / 6 + pi / 6) * s, h + rnd.uniform(-.02, .02))) for k in range(6)]
        bm.faces.new(a)
        bm.faces.new(c)
        for k in range(6):
            bm.faces.new((a[k], a[(k + 1) % 6], c[(k + 1) % 6], c[k]))
        ort(_objekt(bm, mat, .012, 2), x + u, y - v, -.02)


def wuerfel(x, y, r, mat, rnd, n=5):
    for k in range(n):
        g = r * (1.25 if k == 0 else rnd.uniform(.45, .9))
        a = rnd.uniform(0, TAU)
        d = 0 if k == 0 else r * rnd.uniform(.5, .95)
        o = quader(-g / 2, -g / 2, -g / 2, g, g, g, mat, g * .06)
        ort(o, x + cos(a) * d, y + sin(a) * d, g * rnd.uniform(.05, .32), rnd.uniform(-.35, .35), rnd.uniform(-.35, .35), rnd.uniform(0, 1.5))


ART = {'eis': dict(erz='brocken', roh='drusen', eigen='drusen'), 'lava': dict(erz='brocken', roh='saeulen', eigen='spalte'),
       'wueste': dict(erz='drusen', roh='brocken', eigen='platte'), 'salz': dict(erz='drusen', roh='wuerfel', eigen='brocken')}


def rohstoff(p, w):
    f = FARBEN[p]
    if ART[p][w] == 'brocken':
        return fels_mat('#87936f' if p == 'eis' else f['fels'][0], '#5a6548' if p == 'eis' else f['fels'][1], None, f[w] if p != 'eis' else ('#8f9a74', '#dfe8b8', '#7d8a5a'))
    if ART[p][w] == 'saeulen':
        return fels_mat('#8d868f', '#57505a')
    return kristall_mat(*f[w], klar=.45 if (p, w) == ('eis', 'eigen') else .25)


def erz(p, w, v):
    """Ein Feld voller Rohstoff."""
    rnd = random.Random(f'{p}{w}{v}')
    m, art = rohstoff(p, w), ART[p][w]
    if art == 'platte':
        mm = fels_mat('#a0643f', '#6d3f28')
        # Fugen zerlegen die Platte in grobe Schollen
        schnitt = rnd.uniform(.35, .65), rnd.uniform(.35, .65)
        for x0, x1 in ((.0, schnitt[0]), (schnitt[0], 1)):
            y = schnitt[1] + rnd.uniform(-.12, .12)
            for y0, y1 in ((.0, y), (y, 1)):
                e = .018
                j = lambda: rnd.uniform(0, .035)
                prisma([(x0 + e + j(), y0 + e + j()), (x1 - e - j(), y0 + e + j()), (x1 - e - j(), y1 - e - j()), (x0 + e + j(), y1 - e - j())], -.03, .08 + rnd.uniform(0, .05), mm, .02)
        return
    if art == 'spalte':
        quader(-.02, -.02, -.02, 1.04, 1.04, .025, glut('#f23c04', 1.5, '#ffae30'), 0)
        mm = fels_mat('#43333b', '#1f151b')
        q = [(rnd.random(), rnd.random()) for _ in range(9)]
        q += [(x + a, y + b) for x, y in list(q) for a in (-1, 0, 1) for b in (-1, 0, 1) if (a, b) != (0, 0)]
        for i in range(9):
            zx, zy = q[i]
            poly = [(-.02, -.02), (1.02, -.02), (1.02, 1.02), (-.02, 1.02)]
            for j, (ax, ay) in enumerate(q):
                if j == i:
                    continue
                mx, my, nx, ny = (zx + ax) / 2, (zy + ay) / 2, ax - zx, ay - zy
                ln = math.hypot(nx, ny)
                nx, ny = nx / ln, ny / ln
                mx, my = mx - nx * .028, my - ny * .028
                neu = []
                for a, b in zip(poly, poly[1:] + poly[:1]):
                    da, db = (a[0] - mx) * nx + (a[1] - my) * ny, (b[0] - mx) * nx + (b[1] - my) * ny
                    if da <= 0:
                        neu.append(a)
                    if (da < 0) != (db < 0):
                        t = da / (da - db)
                        neu.append((a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t))
                poly = neu
                if len(poly) < 3:
                    break
            if len(poly) > 2:
                prisma(poly, -.01, rnd.uniform(.05, .11), mm, .018)
        licht(.5, .5, .5, HEISS, 1)
        return
    # Drei große, einige kleine Stücke, ungefähr gleichmäßig verteilt
    gross = [(.28, .30), (.74, .36), (.30, .74), (.76, .78), (.52, .55)]
    rnd.shuffle(gross)
    for k, (x, y) in enumerate(gross[:5 if art != 'saeulen' else 3]):
        x, y, r = x + rnd.uniform(-.09, .09), y + rnd.uniform(-.09, .09), rnd.uniform(.17, .23) * (1 if k < 2 else .8)
        if art == 'brocken':
            brocken(x, y, r, m, rnd)
        elif art == 'drusen':
            drusen(x, y, r * .95, m, rnd, rnd.randint(5, 7))
        elif art == 'saeulen':
            saeulen(x, y, r * 1.15, m, rnd, rnd.randint(4, 7), .34)
        else:
            wuerfel(x, y, r, m, rnd, rnd.randint(3, 5))
    for k in range(9):
        x, y, r = rnd.uniform(.03, .97), rnd.uniform(.03, .97), rnd.uniform(.035, .07)
        if art in ('brocken', 'saeulen'):
            brocken(x, y, r, m, rnd, n=10)
        elif art == 'wuerfel':
            wuerfel(x, y, r, m, rnd, 1)
        else:
            nadel(x, y, 0, r * 2.6, r * .6, m, rnd.uniform(.2, .9), rnd.uniform(0, TAU), rnd)


# --------------------------------------------------------- Felsen und Pflanzen
def f_mat(p):
    f = FARBEN[p]
    return fels_mat(*f['fels'], f['kappe'])


def d_felsen(p, rnd):
    m = f_mat(p)
    brocken(.5, .5, rnd.uniform(.24, .34), m, rnd, .8, 18)
    for k in range(rnd.randint(2, 4)):
        a = rnd.uniform(0, TAU)
        brocken(.5 + cos(a) * .36, .5 + sin(a) * .3, rnd.uniform(.06, .15), m, rnd, n=12)


def d_kiesel(p, rnd):
    m = f_mat(p)
    for k in range(6):
        brocken(.5 + rnd.gauss(0, .2), .5 + rnd.gauss(0, .16), rnd.uniform(.03, .10), m, rnd, n=11)


def d_eisnadeln(p, rnd):
    m = kristall_mat('#8fd0ee', '#f2fcff', '#4f97c4', .5)
    drusen(.5, .55, rnd.uniform(.24, .32), m, rnd, 8, 1.25)
    brocken(.35, .7, .1, f_mat(p), rnd)


def d_schneewehe(p, rnd):
    # Schnee, den der Wind im Schutz von zwei Felsen angehäuft hat, mit ein paar Eissplittern
    schnee = fels_mat('#f4f9ff', '#b9d2ea')
    for k in range(5):
        t = k / 4
        brocken(.3 + t * .52 + rnd.uniform(-.04, .04), .5 + t * .1 + rnd.uniform(-.05, .05), .25 - t * .14, schnee, rnd, platt=.42 - t * .16, n=40, fase=.16, tief=.3 + t * .3)
    brocken(.26 + rnd.uniform(-.04, .04), .42, rnd.uniform(.17, .22), f_mat(p), rnd, platt=1.05)
    brocken(.52, .36 + rnd.uniform(-.03, .03), rnd.uniform(.08, .12), f_mat(p), rnd, platt=.9)
    for k in range(3):
        nadel(.62 + rnd.uniform(-.1, .18), .42 + rnd.uniform(-.06, .06), 0, rnd.uniform(.14, .26), rnd.uniform(.025, .04), kristall_mat('#9fd6f0', '#f2fbff', '#5fa3cc'), rnd.uniform(.1, .5), rnd.uniform(-.6, .9), rnd)


def _busch(x, y, r, mat, rnd, n=9, dick=.014, hoch=1., gabel=2):
    for k in range(n):
        a = k * TAU / n + rnd.uniform(-.3, .3)
        n2 = rnd.uniform(.5, 1)
        p = [(x, y, 0), (x + cos(a) * r * .4 * n2, y + sin(a) * r * .4 * n2, r * .75 * hoch * n2), (x + cos(a) * r * n2, y + sin(a) * r * n2, r * 1.2 * hoch * n2)]
        leitung(p, dick, mat, .1)
        for g in range(gabel):
            b = a + rnd.uniform(-.9, .9)
            t = rnd.uniform(.4, .9)
            q = tuple(p[1][i] + (p[2][i] - p[1][i]) * t for i in range(3))
            stab(q, (q[0] + cos(b) * r * .35, q[1] + sin(b) * r * .35, q[2] + r * .3 * hoch), dick * .7, mat, 6)


def d_frostbusch(p, rnd):
    _busch(.5, .55, .3, lack('#dfeefa', .5, 0, .3), rnd, 10)
    _busch(.5, .55, .2, lack('#8ab4cf', .5, 0, .3), rnd, 6)


def d_saeulen(p, rnd):
    saeulen(.5, .5, .42, fels_mat('#5b4d57', '#2c2129'), rnd, 7, .85)
    for k in range(4):
        brocken(.5 + rnd.uniform(-.42, .42), .82 + rnd.uniform(-.08, .1), rnd.uniform(.04, .09), f_mat(p), rnd)


def d_glutfels(p, rnd):
    m = fels_mat('#40323a', '#1d141a', None, None, '#ff5a10')
    brocken(.5, .5, .34, m, rnd, .75, 18)
    brocken(.8, .7, .14, m, rnd)
    brocken(.2, .72, .11, f_mat(p), rnd)


def d_baumstumpf(p, rnd):
    m = lack('#2b2024' if p == 'lava' else '#b9a7a4', .9, 0, .6)
    h = rnd.uniform(.7, 1.05)
    o = leitung([(.5, .6, -.02), (.49, .59, h * .5), (.53, .6, h)], .05, m, .2)
    for k in range(6):
        a, z = rnd.uniform(0, TAU), h * rnd.uniform(.4, .95)
        l = rnd.uniform(.16, .34)
        e = (.5 + cos(a) * l, .6 + sin(a) * l, z + l * .7)
        leitung([(.5, .6, z), (.5 + cos(a) * l * .5, .6 + sin(a) * l * .5, z + l * .2), e], .02, m, .08)
        stab((.5 + cos(a) * l * .5, .6 + sin(a) * l * .5, z + l * .2), (e[0] + rnd.uniform(-.1, .1), e[1] + rnd.uniform(-.1, .1), e[2] - .06), .011, m, 6)
    for k in range(4):
        a = k * TAU / 4 + .5
        leitung([(.5, .6, .08), (.5 + cos(a) * .1, .6 + sin(a) * .1, .03), (.5 + cos(a) * .22, .6 + sin(a) * .22, -.02)], .026, m, .06)


def d_kaktus(p, rnd):
    m = lack('#4f8a55', .6, 0, .3)
    def arm(x, y, z0, z1, r):
        o = rohr_profil([(r * .8, 0), (r, .06), (r, z1 - z0 - r), (r * .85, z1 - z0 - r * .45), (r * .5, z1 - z0 - r * .1), (0, z1 - z0)], m, x, y, 20)
        o.location.z = z0
        for k in range(10):
            a = k * TAU / 10
            stab((x + r * .97 * cos(a), y + r * .97 * sin(a), z0 + .03), (x + r * .97 * cos(a), y + r * .97 * sin(a), z1 - r), .012, lack('#6fae6c', .6, 0, .2), 6)
        kugel(x, y, z1, .025, lack('#ff7a9a', .5, 0, 0))
    h = rnd.uniform(.75, 1.05)
    arm(.5, .6, -.02, h, .1)
    for s in rnd.sample((-1, 1), rnd.randint(1, 2)):
        z = h * rnd.uniform(.35, .55)
        leitung([(.5, .6, z), (.5 + s * .22, .6, z), (.5 + s * .22, .6, z + .14)], .062, m, .1)
        arm(.5 + s * .22, .6, z + .1, z + rnd.uniform(.3, .42), .064)
    brocken(.28, .74, .07, f_mat(p), rnd)


def d_duerrbusch(p, rnd):
    _busch(.5, .55, .34, lack('#a77a45', .8, 0, .3), rnd, 13, .012, .9, 3)


def d_knochen(p, rnd):
    m = lack('#efe2c6', .6, 0, .6)
    for k in range(5):
        x = .16 + k * .15
        h = .36 - abs(k - 2) * .05
        for s in (-1, 1):
            leitung([(x, .55, .02), (x + .02, .55 + s * .2, h * .5), (x + .03, .55 + s * .12, h), (x + .03, .55 + s * .02, h * 1.02)], .018, m, .16)
    leitung([(.08, .55, .03), (.82, .55, .03)], .03, m)
    kuppel(.93, .55, 0, .1, .13, m)


def d_salzsaeule(p, rnd):
    m = fels_mat('#f7ecec', '#cfb0bc')
    for k in range(rnd.randint(3, 5)):
        x, y, h, r = .5 + rnd.uniform(-.28, .28), .55 + rnd.uniform(-.14, .14), rnd.uniform(.3, .95), rnd.uniform(.08, .14)
        pr = [(r * 1.5, 0), (r, h * .15)] + [(r * (1 - q * .55) * rnd.uniform(.85, 1.15), h * (.15 + q * .8)) for q in (.2, .4, .6, .8)] + [(0, h)]
        o = rohr_profil(pr, m, x, y, 14)
    wuerfel(.74, .76, .1, kristall_mat('#f6b8c8', '#fff2f4', '#d07a96', .3), rnd, 3)


def d_sukkulente(p, rnd):
    for f, r, z, n in (('#b8476a', .27, .3, 9), ('#e0708a', .2, .62, 8), ('#ffb0b0', .11, 1.0, 6)):
        m = lack(f, .4, 0, .2)
        for k in range(n):
            a = k * TAU / n + z
            o = kuppel(0, 0, 0, .06, r * 1.15, m, 14)
            o.scale = (1, .55, 1)
            ort(o, .5 + cos(a) * r * .25, .55 - sin(a) * r * .25, .03)
            o.rotation_mode = 'QUATERNION'
            o.rotation_quaternion = Vector((cos(a), sin(a), z)).to_track_quat('Z', 'Y')


DEKO = {
    'eis': [d_felsen, d_felsen, d_kiesel, d_eisnadeln, d_schneewehe, d_frostbusch],
    'lava': [d_felsen, d_glutfels, d_kiesel, d_saeulen, d_baumstumpf, d_glutfels],
    'wueste': [d_felsen, d_felsen, d_kiesel, d_kaktus, d_duerrbusch, d_knochen],
    'salz': [d_felsen, d_salzsaeule, d_kiesel, d_salzsaeule, d_baumstumpf, d_sukkulente],
}


def deko(p, k, v):
    DEKO[p][k](p, random.Random(f'{p}{k}{v}x'))


# ------------------------------------------------------------------- Waren
def w_roh(p, w, v):
    rnd = random.Random(f'{p}{w}{v}w')
    m, art = rohstoff(p, w), ART[p][w]
    if (p, w) == ('lava', 'eigen'):
        m, art = fels_mat('#40323a', '#1d141a', None, None, '#ff5a10'), 'brocken'
    if (p, w) == ('wueste', 'eigen'):
        m, art = fels_mat('#a0643f', '#6d3f28'), 'brocken'
    if art == 'brocken':
        brocken(.5, .5, .19, m, rnd, .8, 14)
        brocken(.36, .60, .09, m, rnd)
        brocken(.65, .59, .08, m, rnd)
    elif art == 'drusen':
        drusen(.5, .55, .155, m, rnd, 6)
    elif art == 'saeulen':
        saeulen(.5, .52, .2, m, rnd, 5, .3)
    else:
        wuerfel(.5, .52, .17, m, rnd, 4)


def w_barren(f):
    m = lack(f, .22, .6, .5, .92, koernung=.5)
    b = quader(.28, .34, .0, .44, .34, .17, m, .03, .78)
    quader(.40, .435, .168, .2, .15, .006, lack(f, .4, 0, 1, .8), .004)
    # Prägung
    schrift('KW', .5, .51, .176, .07, lack('#5a5360', .5, 0, 0, .6), True)


def _spule(f, metallisch, scheibe):
    m = lack(f, .3 if metallisch else .5, .2, .6, metallisch)
    zylinder(.5, .52, .0, .23, .035, scheibe)
    for k in range(5):
        ring(.5, .52, .06 + k * .042, .16, .026, m)
    zylinder(.5, .52, .03, .16, .2, m)
    zylinder(.5, .52, .245, .23, .035, scheibe)
    zylinder(.5, .52, .275, .09, .012, metall())
    zylinder(.5, .52, .28, .05, .012, gummi())


def w_stoff(p):
    f = FARBEN[p]['stoff']
    if p == 'eis':
        o = zylinder(0, 0, -.24, .17, .48, glas('#8fd6f2', .12, .12, .92), fase=.015)
        ort(o, .5 - .24 * math.cos(.25), .5 + .24 * math.sin(.25), .17)
        o.rotation_euler = (0, pi / 2, .25)
        o = zylinder(0, 0, -.265, .075, .53, ei_(), fase=.008)
        ort(o, .5 - .265 * math.cos(.25), .5 + .265 * math.sin(.25), .17)
        o.rotation_euler = (0, pi / 2, .25)
        quader(.36, .64, .0, .34, .16, .012, glas('#bfeaff', .1, .1, .8), .003, rz=.25)
    elif p == 'salz':
        for k in range(4):
            quader(.29 + (k % 2) * .02, .35 + (k % 3) * .012, k * .055, .4, .3, .045, lack(('#fbf8f0', '#e9e2ea')[k % 2], .3, .05, .3), .014, rz=(k - 1.5) * .06)
        quader(.45, .33, .0, .07, .35, .23, lack('#e07a94', .4, .1, .2), .006)
    else:
        _spule(f, .9 if p == 'wueste' else 0, ei_() if p == 'wueste' else lack('#5a4a3a', .6))


def ei_():
    return lack(IVORY, .4)


def w_rohr():
    o = zylinder(0, 0, -.31, .13, .62, metall('#c9c3d0', .25), n=36)
    k = [o]
    for z in (-.29, .2):
        k.append(zylinder(0, 0, z, .152, .09, lack(GOLD, .3), n=36))
    k.append(zylinder(0, 0, .305, .095, .01, gummi('#0c080d')))
    d = leer(.5, .52, .15, *k)
    d.rotation_euler = (0, pi / 2, 0)


def w_zahnrad():
    zahnrad(.5, .52, .02, .25, .1, metall('#c2bccb', .25), 12, .28)
    band_ring(.5, .52, .11, .15, .03, .03, metall())


def w_spule():
    k = [zylinder(0, 0, -.26, .17, .05, lack(DUNKEL, .45)), zylinder(0, 0, .21, .17, .05, lack(DUNKEL, .45)), zylinder(0, 0, -.22, .12, .44, metall('#c9702c', .3)), zylinder(0, 0, -.31, .045, .62, metall())]
    for i in range(9):
        k.append(ring(0, 0, -.19 + i * .047, .125, .025, metall('#d9803a', .22)))
    leer(.5, .52, .18, *k).rotation_euler = (0, pi / 2, 0)


def w_motor():
    k = [zylinder(0, 0, -.2, .17, .36, rot_()), zylinder(0, 0, -.25, .15, .06, lack(DUNKEL, .45)), zylinder(0, 0, .16, .15, .05, metall()), zylinder(0, 0, .2, .035, .15, metall('#d6d0de', .2))]
    for i in range(12):
        a = i * TAU / 12
        q = quader(-.012, -.012, -.17, .024, .05, .3, rot_(), .004)
        q.location = (cos(a) * .17, sin(a) * .17, -.17)
        q.rotation_euler.z = a - pi / 2
        k.append(q)
    leer(.47, .52, .2, *k).rotation_euler = (0, pi / 2, 0)
    quader(.33, .44, 0, .24, .18, .06, lack(DUNKEL, .5), .01)
    quader(.4, .46, .36, .12, .12, .06, lack(GOLD, .4), .012)


def rot_():
    return lack(ROT, .38)


def w_krone():
    k = [rohr_profil([(0, 0), (.05, .02), (.22, .2), (.235, .27), (.12, .33), (.11, .46), (0, .46)], metall('#bdb7c6', .25), 0, 0, 30)]
    for i in range(9):
        a, q = i * TAU / 3 + (i // 3) * .45, (.75, .5, .28)[i // 3]
        z = kugel(cos(a) * .235 * q, sin(a) * .235 * q, .02 + .2 * q, .036, metall(GOLD, .2))
        k.append(z)
    d = leer(.68, .38, .27, *k)
    d.rotation_euler = (pi * .55, 0, -.9)


def w_turbine():
    zylinder(.5, .52, 0, .25, .06, lack(DUNKEL, .45))
    band_ring(.5, .52, .04, .26, .03, .09, metall())
    for i in range(9):
        b = quader(.04, -.05, 0, .19, .1, .012, ei_(), .003)
        b.rotation_euler.x = .6
        h = leer(.5, .52, .1, b)
        h.rotation_euler.z = i * TAU / 9
    zylinder(.5, .52, .06, .06, .09, rot_())
    kuppel(.5, .52, .15, .06, .05, rot_())


def w_steuer():
    quader(.27, .30, .02, .46, .44, .04, lack('#1f6a4c', .35, .1, .3), .01)
    for i in range(5):
        for s in (0, 1):
            quader(.30 + i * .085, .27 if s == 0 else .735, .025, .035, .04, .02, metall(GOLD, .2), .003)
    quader(.36, .38, .06, .2, .2, .05, gummi('#17131a'), .01)
    quader(.62, .36, .06, .06, .1, .07, metall('#c9c3d0'), .006)
    zylinder(.65, .60, .06, .035, .1, lack(PAN, .4))
    zylinder(.34, .67, .06, .025, .06, lack(GOLD, .4))
    leuchte(.55, .67, .06, .018, '#7dff9a', 5)


def w_kern():
    o = quader(.27, .33, 0, .46, .36, .19, glut('#ff4a08', 2.2, '#ffd668'), .03, .78)
    for x in (.33, .63):
        quader(x, .31, .0, .05, .40, .21, metall(STAHL_S), .008, .8)


def w_formfeder():
    p = []
    for i in range(80):
        a = i * TAU * 5 / 80
        p.append((.5 + cos(a) * .14, .54 + sin(a) * .14, .06 + i * .0044))
    leitung(p, .026, metall('#d6d0de', .2), 0)
    zylinder(.5, .54, 0, .19, .045, rot_())
    zylinder(.5, .54, .41, .19, .045, rot_())


def w_kernrechner():
    quader(.26, .29, .02, .48, .46, .05, gummi('#241c28'), .015)
    for i in range(5):
        for s in (0, 1):
            quader(.30 + i * .085, .25 if s == 0 else .74, .025, .035, .05, .02, metall(GOLD, .2), .003)
            quader(.22 if s == 0 else .73, .32 + i * .085, .025, .05, .035, .02, metall(GOLD, .2), .003)
    band_ring(.5, .52, .07, .19, .04, .05, metall())
    zylinder(.5, .52, .07, .15, .03, glut('#ff5a10', 2.4, '#ffd668'))
    kuppel(.5, .52, .09, .15, .08, glas('#ffb060', .05, .3, .4))


def w_grosszelle():
    zylinder(.5, .56, 0, .15, .40, ei_())
    zylinder(.5, .56, .05, .156, .1, rot_())
    zylinder(.5, .56, .39, .13, .03, metall())
    zylinder(.5, .56, .42, .055, .05, metall(GOLD, .2))
    quader(.46, .70, .19, .08, .02, .15, glut('#5dff6a', 2), .004)


def w_probe(f1, f2, glueh=None):
    k = []
    for i, (z, h, f) in enumerate(((-.25, .16, f1), (-.09, .17, f2), (.08, .17, f1))):
        k.append(zylinder(0, 0, z, .11, h, fels_mat(f, f2 if f != f2 else f1, None, None, glueh), fase=.008, n=30))
    k += [zylinder(0, 0, -.29, .13, .05, metall()), zylinder(0, 0, .24, .13, .05, metall())]
    d = leer(.5, .52, .14, *k)
    d.rotation_euler = (0, pi / 2, .3)


WAREN = {'rohr': w_rohr, 'zahnrad': w_zahnrad, 'spule': w_spule, 'motor': w_motor, 'krone': w_krone, 'turbine': w_turbine, 'steuer': w_steuer, 'kern': w_kern,
         'formfeder': w_formfeder, 'kernrechner': w_kernrechner, 'grosszelle': w_grosszelle,
         'probe1': lambda: w_probe('#a3948c', '#74655e'), 'probe2': lambda: w_probe('#7a5a68', '#4a3440'), 'probe3': lambda: w_probe('#4a2a2a', '#241418', '#ff6a18')}
for _p, _f in FARBEN.items():
    WAREN[f'barren_{_p}'] = lambda f=_f: w_barren(f['barren'])
    WAREN[f'stoff_{_p}'] = lambda p=_p: w_stoff(p)
    for _w in ('erz', 'roh', 'eigen'):
        for _v in range(4):
            WAREN[f'{_w}_{_p}_{_v}'] = lambda p=_p, w=_w, v=_v: w_roh(p, w, v)


# ------------------------------------------------------------------ Bänder
SEITE = [(.5, 0), (1, .5), (.5, 1), (0, .5)]


def auf_band(von, nach, p):
    a = SEITE[von if p < .5 else nach]
    t = p * 2 if p < .5 else (1 - p) * 2
    return a[0] + (.5 - a[0]) * t, a[1] + (.5 - a[1]) * t


def band(r, zu):
    """Ein Bandstück mit Abgang r und Zuläufen zu; gibt stelle(q) für die laufenden Pfeile zurück."""
    offen = [r] + zu
    quader(-.5, -.5, -.02, 2, 2, .05, lack(DUNKEL_S, .6), 0)
    b = lack('#372d3f', .6, 0, .35, 0., None, .35)
    quader(-.5, -.5, .03, 2, 2, .03, b, 0)
    # Seitenleisten: lackiertes Blech auf Stahlwangen, an Ecken mit Pfosten
    e, st = ei_(), metall(STAHL_S)
    for k in range(4):
        if k in offen:
            continue
        # Zum offenen Nachbarn hin läuft die Leiste weiter, sonst endet sie an der Ecke.
        vor, nach = (.4 if a in offen else 0 for a in ((3, 1) if k % 2 == 0 else (0, 2)))
        x, y, w, h = ((-vor, 0, 1 + vor + nach, .11), (.89, -vor, .11, 1 + vor + nach), (-vor, .89, 1 + vor + nach, .11), (0, -vor, .11, 1 + vor + nach))[k]
        quader(x, y, 0, w, h, .10 - .001 * (k % 2), st, .004)
        d, tief = .018, .001 * (k % 2)
        quader(x + (d if k % 2 else 0), y + (0 if k % 2 else d), .09, w - (2 * d if k % 2 else 0), h - (0 if k % 2 else 2 * d), .05 - tief, e, .014)
        for q in (.25, .75):
            zylinder(x + w / 2 if k % 2 else q, q if k % 2 else y + h / 2, .14, .02, .012, metall(), fase=.004, n=6)
    for a, c in ((0, 1), (1, 2), (2, 3), (3, 0)):
        if a in offen and c in offen:
            x, y = ((.89, 0), (.89, .89), (0, .89), (0, 0))[(0, 1, 2, 3)[a]]
            quader(x, y, 0, .11, .11, .13, e, .016)
    hell, rille = lack('#cdbfd2', .5, 0, .2), lack('#1f1826', .8, 0, .3, 0., None, .3)
    pf, ri = [], []
    haupt = (r + 2) % 4 if (r + 2) % 4 in zu else zu[0]
    for z in zu:
        for k in range(-1, 3):
            bm = bmesh.new()
            w = .042
            v = [bm.verts.new(p) for p in ((-.09, .21, 0), (-.09 + w, .21, 0), (.09 + w, 0, 0), (-.09 + w, -.21, 0), (-.09, -.21, 0), (.09, 0, 0))]
            bm.faces.new((v[0], v[5], v[2], v[1]))
            bm.faces.new((v[5], v[4], v[3], v[2]))
            g = bmesh.ops.extrude_face_region(bm, geom=bm.faces[:])
            for x in g['geom']:
                if isinstance(x, bmesh.types.BMVert):
                    x.co.z += .008
            pf.append((_objekt(bm, hell, 0), z, k))
        if z == (r + 2) % 4:
            for k in range(10):
                o = quader(-.008, -.37, 0, .016, .74, .006, rille, .002)
                ri.append((o, z, k))

    def stelle(q):
        for o, z, k in pf:
            # Auch Pfeile, die nur mit der Spitze oder dem Ende hereinragen, gehören ins Bild.
            p = (k + q) / 2
            o.hide_render = p > 1.12 or p < -.15 or (z != haupt and p > .17)
            x, y = auf_band(z, r, p)
            a, c = SEITE[z], SEITE[r]
            u, v = math.atan2(-(.5 - a[1]), .5 - a[0]), math.atan2(-(c[1] - .5), c[0] - .5)
            w = u + math.remainder(v - u, math.tau) * min(1, max(0, (p - .3) / .4))
            o.location, o.rotation_euler = (x, -y, .061), (0, 0, w)
        for o, z, k in ri:
            p = (k + (q * 4) % 1) / 8 - .06
            o.hide_render = p > 1.0 or p < 0
            x, y = auf_band(z, r, max(0, min(p, 1)))
            a = SEITE[r]
            o.location, o.rotation_euler = (x, -y, .058), (0, 0, math.atan2(-(a[1] - .5), a[0] - .5))
    return stelle


def tunnel(r, aus):
    """Einfahrt oder Ausfahrt; Grundstellung nach rechts, gedreht um r."""
    t = []
    alt = set(bpy.data.objects)
    quader(-.01, -.01, -.02, 1.02, 1.02, .05, lack(DUNKEL_S, .6), 0)
    x0 = .4 if aus else -.01
    quader(x0, .1, .031, .61, .8, .005, lack('#372d3f', .6, 0, .35, 0., None, .35), 0)
    # Leisten so flach, dass sie an die von oben gezeigten Bänder anschließen
    for y in (0, .89):
        quader(-.01, y + .012, .03, 1.02, .1, .03, ei_(), .01)
        for q in (.25, .75):
            zylinder(q, y + .062, .06, .02, .008, metall(), fase=.004, n=6)
    for x in ((.76,) if aus else (.22,)):
        bm = bmesh.new()
        v = [bm.verts.new(p) for p in ((-.09, .21, 0), (-.048, .21, 0), (.132, 0, 0), (-.048, -.21, 0), (-.09, -.21, 0), (.09, 0, 0))]
        bm.faces.new((v[0], v[5], v[2], v[1]))
        bm.faces.new((v[5], v[4], v[3], v[2]))
        ort(_objekt(bm, lack('#cdbfd2', .5, 0, .2), 0), x, .5, .038)
    a = 0 if aus else .5
    # Haube mit Schlund
    for y in (.0, .86):
        quader(a, y, 0, .5, .14, .34, ei_(), .025)
    quader(a, .02, .24, .5, .96, .12, ei_(), .035)
    k = .42 if aus else .5
    quader(k, .0, .0, .08, .14, .37, rot_(), .015)
    quader(k, .86, .0, .08, .14, .37, rot_(), .015)
    quader(k, .0, .23, .08, 1, .145, rot_(), .015)
    quader(a + (.1 if aus else .12), .13, .03, .26, .74, .22, gummi('#070509'), 0)
    for i, x in enumerate((a + .19, a + .32) if not aus else (a + .1, a + .23)):
        bm = bmesh.new()
        w = .05
        v = [bm.verts.new(p) for p in ((-.05, .16, 0), (-.05 + w, .16, 0), (.05 + w, 0, 0), (-.05 + w, -.16, 0), (-.05, -.16, 0), (.05, 0, 0))]
        bm.faces.new((v[0], v[5], v[2], v[1]))
        bm.faces.new((v[5], v[4], v[3], v[2]))
        ort(_objekt(bm, lack(DUNKEL, .5, 0, 0), 0), x, .5, .363)
    d = leer(.5, .5, 0)
    for o in set(bpy.data.objects) - alt:
        if o is not d and not o.parent:
            t = o.location.copy()
            o.parent = d
            o.location = (t.x - .5, t.y + .5, t.z)
    d.rotation_euler.z = -(r - 1) * pi / 2


# ------------------------------------------------------------- Bodenbeläge
def boden(art, v):
    rnd = random.Random(f'boden{art}{v}')
    if art == 'beton':
        quader(-.1, -.1, -.05, 1.2, 1.2, .05, lack('#6f6668', .9), 0)
        m = lack('#b0a6a2', .85, .15, 1., 0., None, .4)
        if v % 2:
            quader(.012, .012, -.02, .976, .976, .05, m, .018)
        else:
            for x in (0, 1):
                quader(x * .5 + .012, .012, -.02, .476, .976, .05 + rnd.uniform(0, .006), m, .016)
        for k in range(3):
            x, y = rnd.uniform(.1, .8), rnd.uniform(.1, .9)
            stab((x, y, .031), (x + rnd.uniform(-.2, .2), y + rnd.uniform(-.2, .2), .031), .003, lack('#5a5052', .9))
    else:
        quader(-.1, -.1, -.05, 1.2, 1.2, .05, lack('#1f1822', .9), 0)
        if art == 'warnung':
            quader(.012, .012, -.02, .976, .976, .05, lack('#d9981f', .5, 1.1, 1., 0., ('#251c29', 4.0), .5), .012)
        else:
            quader(.012, .012, -.02, .976, .976, .05, lack('#847d8c', .45, .5, 1., .8, None, .35), .012)
            m = metall('#a29bab', .35)
            for i in range(7):
                for j in range(7):
                    o = quader(-.04, -.009, .029, .08, .018, .009, m, .004)
                    ort(o, .11 + i * .13, .11 + j * .13, .029, rz=pi / 4 if (i + j) % 2 else -pi / 4)
        schrauben([(x, y, .03) for x in (.06, .94) for y in (.06, .94)], r=.02, h=.01)


# --------------------------------------------------------- Wartungsroboter
def rover(r):
    """Kleiner Wartungsroboter, r in Sechzehnteln einer Drehung; 0 fährt nach rechts."""
    alt = set(bpy.data.objects)
    ei, rot, st, gu = lack(IVORY, .38), lack(ROT, .4), metall(STAHL_S), gummi()
    for x in (-.15, 0, .15):
        for y in (-.125, .125):
            o = zylinder(0, 0, -.03, .062, .06, gu, fase=.012, n=20)
            ort(o, x, y + (.03 if y > 0 else -.03), .062, rx=pi / 2)
            o = zylinder(0, 0, 0, .03, .066, st, fase=.004, n=12)
            ort(o, x, y + (.033 if y > 0 else .033), .062, rx=pi / 2)
    quader(-.2, -.1, .075, .4, .2, .035, lack(DUNKEL, .5), .012)
    quader(-.17, -.105, .11, .33, .21, .075, ei, .028, oben=.9)
    quader(-.172, -.108, .12, .335, .216, .018, rot, .006)
    # Werkzeugkiste, Kameramast, Antenne
    quader(-.15, -.075, .18, .12, .15, .05, lack(GOLD, .42), .014)
    stab((.09, 0, .18), (.09, 0, .27), .014, st)
    quader(.055, -.045, .26, .08, .09, .055, ei, .016)
    for y in (-.022, .022):
        ort(zylinder(0, 0, 0, .017, .02, glas('#2f7d95', .05, .8), fase=.003, n=16), .133, y, .288, ry=pi / 2)
    stab((-.12, .09, .18), (-.15, .1, .38), .005, st)
    kugel(-.15, .1, .385, .012, glut('#ff5a3a', 5))
    for y in (-.07, .07):
        ort(zylinder(0, 0, 0, .02, .014, glut('#ffe9b0', 9), fase=.002, n=16), .152, y, .15, ry=pi / 2)
    d = leer(0, 0, 0)
    for o in set(bpy.data.objects) - alt:
        if o is not d and not o.parent:
            o.parent = d
    d.location = (.5, -.5, 0)
    d.rotation_euler.z = -r * TAU / 16


def meteor(heiss):
    """Einschlag: aufgeworfener Rand, in der Mitte der zerbrochene Meteorit, glühend oder erkaltet. Mitte bei (1.5, 1.5)."""
    rnd = random.Random('meteor')
    erde = fels_mat('#4a3a44', '#2a1f2b')
    # Unregelmäßiger Wall: Der Rand taucht an jeder Stelle anders in den Boden ab.
    bm, N, R = bmesh.new(), 120, 34
    def wall(a, q):
        rau_ = noise.noise(Vector((cos(a) * 1.7, sin(a) * 1.7, 3.)))
        fein = noise.fractal(Vector((cos(a) * q * 4, sin(a) * q * 4, 1.)), 1., 2., 4)
        mitte = .86 + .16 * rau_
        return .014 + .17 * math.exp(-((q - mitte) / .15) ** 2) * (1 + .5 * fein) + .02 * fein * min(1, q) - max(0, q - mitte) * .12
    v = [[bm.verts.new((cos(TAU * i / N) * 1.4 * j / R, sin(TAU * i / N) * 1.4 * j / R, wall(TAU * i / N, 1.4 * j / R))) for i in range(N)] for j in range(1, R + 1)]
    m0 = bm.verts.new((0, 0, .014))
    for i in range(N):
        bm.faces.new((m0, v[0][i], v[0][(i + 1) % N]))
        for j in range(R - 1):
            bm.faces.new((v[j][i], v[j + 1][i], v[j + 1][(i + 1) % N], v[j][(i + 1) % N]))
    ort(_objekt(bm, erde, 0), 1.5, 1.5, 0)
    for k in range(34):
        a, q = rnd.uniform(0, TAU), rnd.gauss(1.0, .09)
        brocken(1.5 + cos(a) * q, 1.5 + sin(a) * q, rnd.uniform(.04, .13), erde, rnd, tief=.1)
    for k in range(16):
        a, q = rnd.uniform(0, TAU), rnd.uniform(1.2, 1.42)
        brocken(1.5 + cos(a) * q, 1.5 + sin(a) * q, rnd.uniform(.02, .05), erde, rnd)
    stein = fels_mat('#6f6172', '#3b3040', None, None, '#ff7a22' if heiss else None)
    for x, y, r in ((1.48, 1.42, .4), (1.12, 1.62, .22), (1.85, 1.68, .2), (1.6, 1.88, .15), (1.9, 1.3, .12), (1.18, 1.24, .1)):
        brocken(x, y, r, stein, rnd, .85, 18, .04)
    if heiss:
        # Glühende Ritzen am Grund, je weiter außen, desto weniger
        g = glut('#8f240c', 1.3, '#ff8a2a')
        for k in range(15):
            a, q = k * TAU / 15 + rnd.uniform(-.2, .2), rnd.uniform(.1, .5)
            p = [(1.5 + cos(a) * q + cos(b) * rnd.uniform(.05, .14), 1.5 + sin(a) * q + sin(b) * rnd.uniform(.05, .14)) for b in [TAU * i / 7 for i in range(7)]]
            prisma(p, .01, .035, g, 0)
        licht(1.5, 1.5, .5, watt=14, r=.3)
