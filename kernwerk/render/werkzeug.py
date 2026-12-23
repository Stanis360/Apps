"""Werkzeugkasten für die 3D-Modelle von Kernwerk (Blender/Cycles als Python-Modul `bpy`).

Maße wie im Spiel: ein Feld ist 1 breit, x nach rechts, y nach UNTEN, z in die Höhe.
Die Kamera schaut schräg von oben; ein Punkt landet im Bild bei (x, y - z * HOCH).
"""
import math
import bpy
import bmesh
from mathutils import Matrix, Vector

NEIGUNG = math.radians(55)
HIMMEL = .8
HOCH = 1 / math.tan(NEIGUNG)
TAU = math.tau

IVORY, IVORY_S, ROT, ROT_S = '#f0e4cd', '#c9bba3', '#cf3a1a', '#8f2712'
DUNKEL, DUNKEL_S, STAHL, STAHL_S = '#4a3e50', '#2a2130', '#aaa5b2', '#726b7a'
GOLD, PAN, HEISS = '#eda523', '#234a86', '#ff7a22'


def lin(c):
    v = [int(c[i:i + 2], 16) / 255 for i in (1, 3, 5)]
    return tuple(x / 12.92 if x <= .04045 else ((x + .055) / 1.055) ** 2.4 for x in v) + (1,)


# --------------------------------------------------------------------- Szene
def leeren():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    _mat.clear()
    s = bpy.context.scene
    s.render.engine = 'CYCLES'
    c = s.cycles
    c.device = 'CPU'
    c.samples = 48
    c.use_denoising = True
    c.max_bounces = 5
    c.diffuse_bounces = 3
    c.glossy_bounces = 3
    c.transparent_max_bounces = 6
    c.caustics_reflective = c.caustics_refractive = False
    c.sample_clamp_indirect = 4
    s.render.film_transparent = True
    s.render.use_persistent_data = True
    s.view_settings.view_transform = 'Khronos PBR Neutral'
    s.view_settings.exposure = 0
    s.render.image_settings.file_format = 'PNG'
    s.render.image_settings.color_mode = 'RGBA'
    w = bpy.data.worlds.new('w')
    s.world = w
    w.use_nodes = True
    n, l = w.node_tree.nodes, w.node_tree.links
    n.clear()
    # Heller Himmel oben, warmer Boden unten, dazu helle Streifen für Spiegelungen im Metall
    co = n.new('ShaderNodeTexCoord')
    sep = n.new('ShaderNodeSeparateXYZ')
    r = n.new('ShaderNodeValToRGB')
    e = r.color_ramp.elements
    e[0].position, e[0].color = .30, (.10, .07, .09, 1)
    e[1].position, e[1].color = 1, (.62, .74, 1, 1)
    for p, k in ((.48, (.42, .34, .34, 1)), (.53, (1.0, .93, .86, 1)), (.68, (.48, .56, .74, 1))):
        x = e.new(p)
        x.color = k
    m = n.new('ShaderNodeMapRange')
    m.inputs[1].default_value, m.inputs[2].default_value = -1, 1
    bg = n.new('ShaderNodeBackground')
    bg.name = 'himmel'
    bg.inputs[1].default_value = HIMMEL
    o = n.new('ShaderNodeOutputWorld')
    l.new(co.outputs['Generated'], sep.inputs[0])
    l.new(sep.outputs[2], m.inputs[0])
    l.new(m.outputs[0], r.inputs[0])
    l.new(r.outputs[0], bg.inputs[0])
    l.new(bg.outputs[0], o.inputs[0])
    sonne(.75)
    return s


def sonne(sx, staerke=3.9, winkel=4):
    """sx: um wie viel ein Schatten je Höheneinheit nach rechts (+) oder links (-) wandert; positiv = Licht von links."""
    o = bpy.data.objects.get('sonne')
    if not o:
        d = bpy.data.lights.new('sonne', 'SUN')
        o = bpy.data.objects.new('sonne', d)
        bpy.context.collection.objects.link(o)
    o.data.energy = staerke
    o.data.angle = math.radians(winkel)
    o.data.color = (1, .93, .82)
    d = Vector((sx, -.42, -1))
    o.rotation_euler = d.to_track_quat('-Z', 'Y').to_euler()
    return o


def kamera(x0, y0, x1, y1, dicht):
    s = bpy.context.scene
    o = bpy.data.objects.get('kamera')
    if not o:
        o = bpy.data.objects.new('kamera', bpy.data.cameras.new('kamera'))
        bpy.context.collection.objects.link(o)
        o.data.type = 'ORTHO'
        o.data.sensor_fit = 'HORIZONTAL'
        s.camera = o
    si, co = math.sin(NEIGUNG), math.cos(NEIGUNG)
    d, u = Vector((0, co, -si)), Vector((0, si, co))
    o.location = Vector(((x0 + x1) / 2, 0, 0)) + u * (-si * (y0 + y1) / 2) - d * 40
    o.rotation_euler = d.to_track_quat('-Z', 'Y').to_euler()
    o.data.ortho_scale = x1 - x0
    o.data.clip_end = 200
    r = s.render
    r.resolution_x, r.resolution_y = round((x1 - x0) * dicht), round((y1 - y0) * dicht)
    r.pixel_aspect_x, r.pixel_aspect_y = 1 / si, 1


# ------------------------------------------------------------------ Material
_mat = {}


def _neu(name):
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    n, l = m.node_tree.nodes, m.node_tree.links
    n.clear()
    b = n.new('ShaderNodeBsdfPrincipled')
    o = n.new('ShaderNodeOutputMaterial')
    l.new(b.outputs[0], o.inputs[0])
    return m, n, l, b


def lack(farbe, rau=.42, abrieb=1., schmutz=1., metall=0., streifen=None, koernung=1.):
    """Lackiertes Blech: Kanten sind blank gerieben, in Ecken sitzt Schmutz, unten liegt Staub."""
    k = ('lack', farbe, rau, abrieb, schmutz, metall, streifen, koernung)
    if k in _mat:
        return _mat[k]
    m, n, l, b = _neu('lack')
    geo = n.new('ShaderNodeNewGeometry')

    def rausch(skala, detail=4, verz=0.):
        t = n.new('ShaderNodeTexNoise')
        t.inputs['Scale'].default_value = skala
        t.inputs['Detail'].default_value = detail
        t.inputs['Distortion'].default_value = verz
        l.new(geo.outputs['Position'], t.inputs['Vector'])
        return t.outputs['Fac']

    def rechne(op, a, c, klemm=False):
        t = n.new('ShaderNodeMath')
        t.operation, t.use_clamp = op, klemm
        for i, w in enumerate((a, c)):
            if isinstance(w, (int, float)):
                t.inputs[i].default_value = w
            else:
                l.new(w, t.inputs[i])
        return t.outputs[0]

    def spanne(w, a, c, x=0., y=1.):
        t = n.new('ShaderNodeMapRange')
        t.interpolation_type = 'SMOOTHSTEP'
        l.new(w, t.inputs[0])
        for i, v in enumerate((a, c, x, y)):
            t.inputs[i + 1].default_value = v
        return t.outputs[0]

    def mische(f, a, c, art='MIX'):
        t = n.new('ShaderNodeMix')
        t.data_type, t.blend_type = 'RGBA', art
        if isinstance(f, (int, float)):
            t.inputs[0].default_value = f
        else:
            l.new(f, t.inputs[0])
        for i, w in ((6, a), (7, c)):
            if isinstance(w, tuple):
                t.inputs[i].default_value = w
            else:
                l.new(w, t.inputs[i])
        return t.outputs[2]

    grund = lin(farbe)
    if streifen:
        w = n.new('ShaderNodeSeparateXYZ')
        l.new(geo.outputs['Position'], w.inputs[0])
        s = rechne('FRACT', rechne('MULTIPLY', rechne('ADD', rechne('ADD', w.outputs[0], w.outputs[1]), w.outputs[2]), streifen[1]), 0)
        grund = mische(rechne('GREATER_THAN', s, .5), grund, lin(streifen[0]))
    hell = mische(rechne('MULTIPLY', spanne(rausch(2.3, 5), .3, .75), .16 * koernung), grund, (1, .97, .9, 1))
    fleck = mische(rechne('MULTIPLY', spanne(rausch(9, 6, .6), .48, .72), .20 * koernung), hell, (.12, .08, .09, 1), 'MULTIPLY')
    ao = n.new('ShaderNodeAmbientOcclusion')
    ao.samples = 3
    ao.inputs['Distance'].default_value = .16
    ecke = rechne('MULTIPLY', spanne(ao.outputs['AO'], .85, .25), rechne('ADD', rausch(14, 5), .25), True)
    z = n.new('ShaderNodeSeparateXYZ')
    l.new(geo.outputs['Position'], z.inputs[0])
    staub = rechne('MULTIPLY', spanne(z.outputs[2], .22, .0), spanne(rausch(6, 5), .3, .7))
    dreck = rechne('MULTIPLY', rechne('MAXIMUM', ecke, rechne('MULTIPLY', staub, .55)), .85 * schmutz, True)
    f2 = mische(dreck, fleck, (.075, .045, .04, 1))
    # Blanke Kanten
    be = n.new('ShaderNodeBevel')
    be.samples = 3
    be.inputs[0].default_value = .022
    dp = n.new('ShaderNodeVectorMath')
    dp.operation = 'DOT_PRODUCT'
    l.new(be.outputs[0], dp.inputs[0])
    l.new(geo.outputs['Normal'], dp.inputs[1])
    kante = rechne('MULTIPLY', spanne(dp.outputs['Value'], .985, .86), spanne(rausch(11, 6, .4), .44, .62), True)
    kratz = rechne('MULTIPLY', spanne(rausch(30, 3, 2.5), .71, .76), .5)
    blank = rechne('MULTIPLY', rechne('MAXIMUM', kante, kratz), abrieb, True)
    farbe3 = mische(blank, f2, (.62, .58, .60, 1))
    l.new(farbe3, b.inputs['Base Color'])
    l.new(rechne('MAXIMUM', rechne('MULTIPLY', blank, .85), metall), b.inputs['Metallic'])
    l.new(rechne('ADD', rechne('MULTIPLY', rechne('SUBTRACT', rausch(7, 5), .5), .35), rechne('ADD', rau, rechne('MULTIPLY', dreck, .3)), True), b.inputs['Roughness'])
    bu = n.new('ShaderNodeBump')
    bu.inputs['Strength'].default_value = .12
    bu.inputs['Distance'].default_value = .02
    l.new(rausch(24, 4), bu.inputs['Height'])
    l.new(bu.outputs[0], b.inputs['Normal'])
    _mat[k] = m
    return m


def metall(farbe=STAHL, rau=.34, schmutz=1.):
    return lack(farbe, rau, .5, schmutz, .88)


def gummi(farbe='#1d1820'):
    return lack(farbe, .75, .12, .5)


def warn():
    return lack(GOLD, .45, 1., 1., 0., ('#221a26', 5.5))


def glas(farbe='#2f7d95', rau=.06, leucht=0., tiefe=.85):
    k = ('glas', farbe, rau, leucht, tiefe)
    if k in _mat:
        return _mat[k]
    m, n, l, b = _neu('glas')
    b.inputs['Base Color'].default_value = lin(farbe)
    b.inputs['Roughness'].default_value = rau
    b.inputs['Coat Weight'].default_value = 1
    b.inputs['Alpha'].default_value = tiefe
    b.inputs['Emission Color'].default_value = lin(farbe)
    b.inputs['Emission Strength'].default_value = leucht
    _mat[k] = m
    return m


def glut(farbe=HEISS, staerke=5., kern=None):
    k = ('glut', farbe, staerke, kern)
    if k in _mat:
        return _mat[k]
    m, n, l, b = _neu('glut')
    b.inputs['Base Color'].default_value = (.02, .01, .01, 1)
    b.inputs['Emission Strength'].default_value = staerke
    if kern:
        geo = n.new('ShaderNodeNewGeometry')
        t = n.new('ShaderNodeTexNoise')
        t.name = 'fluss'
        t.noise_dimensions = '4D'
        t.inputs['Scale'].default_value = 7
        t.inputs['Detail'].default_value = 4
        t.inputs['Distortion'].default_value = 1
        l.new(geo.outputs['Position'], t.inputs['Vector'])
        r = n.new('ShaderNodeValToRGB')
        r.color_ramp.elements[0].position, r.color_ramp.elements[0].color = .36, lin(farbe)
        r.color_ramp.elements[1].position, r.color_ramp.elements[1].color = .66, lin(kern)
        l.new(t.outputs['Fac'], r.inputs[0])
        l.new(r.outputs[0], b.inputs['Emission Color'])
    else:
        b.inputs['Emission Color'].default_value = lin(farbe)
    _mat[k] = m
    return m


def spiegel():
    return metall('#dfeaf2', .05, .2)


def solar():
    """Solarzellen mit feinen Leiterbahnen."""
    if 'solar' in _mat:
        return _mat['solar']
    m, n, l, b = _neu('solar')
    geo = n.new('ShaderNodeTexCoord')
    br = n.new('ShaderNodeTexBrick')
    br.offset = 0
    for i, v in (('Scale', 1), ('Mortar Size', .006), ('Brick Width', .115), ('Row Height', .115)):
        br.inputs[i].default_value = v
    br.inputs['Color1'].default_value = lin('#16306e')
    br.inputs['Color2'].default_value = lin('#234f9c')
    br.inputs['Mortar'].default_value = lin('#a9bfe0')
    l.new(geo.outputs['Object'], br.inputs['Vector'])
    l.new(br.outputs['Color'], b.inputs['Base Color'])
    b.inputs['Roughness'].default_value = .12
    b.inputs['Metallic'].default_value = .35
    b.inputs['Coat Weight'].default_value = 1
    _mat['solar'] = m
    return m


# ---------------------------------------------------------------------- Form
def _objekt(bm, mat, fase=.02, stufen=2, glatt=True, name='teil'):
    me = bpy.data.meshes.new(name)
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    bm.to_mesh(me)
    bm.free()
    o = bpy.data.objects.new(name, me)
    bpy.context.collection.objects.link(o)
    me.materials.append(mat)
    if glatt:
        me.shade_smooth()
        me.set_sharp_from_angle(angle=math.radians(38))
    if fase:
        b = o.modifiers.new('fase', 'BEVEL')
        b.width, b.segments, b.limit_method, b.angle_limit = fase, stufen, 'ANGLE', math.radians(38)
        b.harden_normals = True
    return o


def ort(o, x, y, z, rx=0., ry=0., rz=0.):
    o.location = (x, -y, z)
    o.rotation_euler = (rx, ry, rz)
    return o


def quader(x, y, z, b, t, h, mat, fase=.02, oben=1., rz=0., stufen=2):
    """Quader ab der Ecke (x, y) auf Höhe z; `oben` verjüngt ihn."""
    bm = bmesh.new()
    bmesh.ops.create_cube(bm, size=1)
    for v in bm.verts:
        q = oben if v.co.z > 0 else 1
        v.co = Vector((v.co.x * b * q, v.co.y * t * q, (v.co.z + .5) * h))
    return ort(_objekt(bm, mat, fase, stufen), x + b / 2, y + t / 2, z, rz=rz)


def rohr_profil(profil, mat, x=0., y=0., n=48, fase=0., stufen=1, deckel=True):
    """Drehkörper aus (Radius, Höhe); ohne Deckel bleibt er innen offen."""
    bm = bmesh.new()
    ringe = []
    for r, h in profil:
        if r <= 1e-5:
            ringe.append([bm.verts.new((0, 0, h))])
        else:
            ringe.append([bm.verts.new((math.cos(TAU * k / n) * r, math.sin(TAU * k / n) * r, h)) for k in range(n)])
    for a, c in zip(ringe, ringe[1:]):
        for k in range(n):
            m = (k + 1) % n
            f = [a[k % len(a)], a[m % len(a)], c[m % len(c)], c[k % len(c)]]
            f = list(dict.fromkeys(f))
            if len(f) > 2:
                bm.faces.new(f)
    for r in (ringe[0], ringe[-1]):
        if deckel and len(r) > 2:
            bm.faces.new(r)
    return ort(_objekt(bm, mat, fase, stufen), x, y, 0)


def zylinder(x, y, z, r, h, mat, r2=None, fase=.015, n=40):
    r2 = r if r2 is None else r2
    o = rohr_profil([(r, 0), (r2, h)], mat, x, y, n, fase, 2)
    o.location.z = z
    return o


def kuppel(x, y, z, r, h, mat, n=40, ab=0.):
    o = rohr_profil([(r, 0)] + [(math.cos(a) * r, math.sin(a) * h) for a in [ab + (math.pi / 2 - ab) * k / 10 for k in range(0, 11)]], mat, x, y, n)
    o.location.z = z
    return o


def kugel(x, y, z, r, mat):
    bm = bmesh.new()
    bmesh.ops.create_uvsphere(bm, u_segments=28, v_segments=16, radius=r)
    return ort(_objekt(bm, mat, 0), x, y, z)


def ring(x, y, z, r, d, mat, rx=0., ry=0., n=48):
    bm = bmesh.new()
    m = 12
    v = [[bm.verts.new(((r + d * math.cos(TAU * j / m)) * math.cos(TAU * i / n), (r + d * math.cos(TAU * j / m)) * math.sin(TAU * i / n), d * math.sin(TAU * j / m))) for j in range(m)] for i in range(n)]
    for i in range(n):
        for j in range(m):
            bm.faces.new((v[i][j], v[(i + 1) % n][j], v[(i + 1) % n][(j + 1) % m], v[i][(j + 1) % m]))
    return ort(_objekt(bm, mat, 0), x, y, z, rx, ry)


def band_ring(x, y, z, r, b, h, mat, n=48):
    """Flacher Reifen um einen Zylinder."""
    o = rohr_profil([(r - b, 0), (r, 0), (r, h), (r - b, h), (r - b, 0)], mat, x, y, n, 0, deckel=False)
    o.location.z = z
    return o


def leitung(punkte, r, mat, rund=.12, kappe=True):
    """Rohr durch (x, y, z)-Punkte mit gerundeten Ecken."""
    p = [Vector((a, -b, c)) for a, b, c in punkte]
    weg = [p[0]]
    for i in range(1, len(p) - 1):
        a, b, c = p[i - 1], p[i], p[i + 1]
        q = min(rund, (a - b).length * .49, (c - b).length * .49)
        s, e = b + (a - b).normalized() * q, b + (c - b).normalized() * q
        for k in range(7):
            t = k / 6
            weg.append(s * (1 - t) ** 2 + b * 2 * t * (1 - t) + e * t * t)
    weg.append(p[-1])
    cu = bpy.data.curves.new('leitung', 'CURVE')
    cu.dimensions = '3D'
    cu.bevel_depth, cu.bevel_resolution, cu.use_fill_caps = r, 5, kappe
    sp = cu.splines.new('POLY')
    sp.points.add(len(weg) - 1)
    for i, w in enumerate(weg):
        sp.points[i].co = (*w, 1)
    sp.use_smooth = True
    o = bpy.data.objects.new('leitung', cu)
    bpy.context.collection.objects.link(o)
    cu.materials.append(mat)
    return o


def stab(a, b, r, mat, n=12):
    return leitung([a, b], r, mat)


def flansch(x, y, z, r, mat, richtung='z', d=.035):
    o = zylinder(0, 0, 0, r, d, mat, fase=.006, n=24)
    if richtung == 'x':
        return ort(o, x - d / 2, y, z, ry=math.pi / 2)
    if richtung == 'y':
        return ort(o, x, y - d / 2, z, rx=-math.pi / 2 + math.pi)
    return ort(o, x, y, z - d / 2)


def schrauben(orte, mat=None, r=.018, h=.014):
    mat = mat or metall()
    for x, y, z in orte:
        zylinder(x, y, z, r, h, mat, fase=.004, n=6)


def schlitze(x, y, z, b, h, n, mat=None, tief=.02):
    """Lüftungsgitter auf einer Vorderwand (Wand zeigt nach unten im Bild)."""
    quader(x, y - .004, z, b, .012, h, gummi('#120d14'), .004)
    mat = mat or metall(STAHL_S)
    for k in range(n):
        o = quader(x + .01, y, z, b - .02, tief, h / n * .5, mat, .004)
        o.location.z = z + h * (k + .2) / n
        o.rotation_euler.x = .5


def gitter(x, y, z, b, t, mat=None, weite=.07, d=.008):
    """Begehbarer Gitterrost."""
    mat = mat or metall(STAHL_S)
    for k in range(int(b / weite) + 1):
        quader(x + k * weite - d / 2, y, z, d, t, .018, mat, 0)
    for k in range(int(t / weite) + 1):
        quader(x, y + k * weite - d / 2, z, b, d, .018, mat, 0)


def gelaender(punkte, mat=None, h=.16, zu=False):
    mat = mat or lack(GOLD, .4)
    p = list(punkte) + ([punkte[0]] if zu else [])
    for a, b in zip(p, p[1:]):
        l = math.dist(a[:2], b[:2])
        for q in (h, h * .55):
            stab((a[0], a[1], a[2] + q), (b[0], b[1], b[2] + q), .009, mat)
        n = max(1, round(l / .22))
        for k in range(n + 1):
            t = k / n
            u, v, w = (a[i] + (b[i] - a[i]) * t for i in range(3))
            stab((u, v, w), (u, v, w + h), .009, mat)


def leiter(x, y, z0, z1, mat=None, b=.12):
    mat = mat or lack(GOLD, .4)
    for a in (-b / 2, b / 2):
        stab((x + a, y, z0), (x + a, y, z1), .01, mat)
    n = int((z1 - z0) / .075)
    for k in range(n):
        stab((x - b / 2, y, z0 + (k + .5) * (z1 - z0) / n), (x + b / 2, y, z0 + (k + .5) * (z1 - z0) / n), .007, mat)


def fachwerk(x, y, z0, z1, b0, b1, mat, felder=5, r=.022, strebe=.013):
    """Vierbeiniger Gittermast um (x, y)."""
    def e(k, q):
        h = b0 + (b1 - b0) * q
        s = ((-1, -1), (1, -1), (1, 1), (-1, 1))[k % 4]
        return (x + s[0] * h, y + s[1] * h, z0 + (z1 - z0) * q)
    for k in range(4):
        stab(e(k, 0), e(k, 1), r, mat)
        for f in range(felder):
            a, b = f / felder, (f + 1) / felder
            stab(e(k, a), e(k + 1, b), strebe, mat)
            stab(e(k + 1, a), e(k, b), strebe, mat)
            stab(e(k, b), e(k + 1, b), strebe, mat)


def zahnrad(x, y, z, r, h, mat, zaehne=12, loch=.3):
    bm = bmesh.new()
    pts = []
    for k in range(zaehne):
        for d, q in ((-.30, .84), (-.17, 1.), (.17, 1.), (.30, .84)):
            a = TAU * (k + d) / zaehne
            pts.append((math.cos(a) * r * q, math.sin(a) * r * q))
    n = len(pts)
    i = [(math.cos(math.atan2(b, a)) * r * loch, math.sin(math.atan2(b, a)) * r * loch) for a, b in pts]
    v = [[bm.verts.new((a, b, w)) for a, b in q] for q, w in ((pts, 0), (pts, h), (i, h), (i, 0))]
    for k in range(n):
        m = (k + 1) % n
        for j in range(4):
            bm.faces.new((v[j][k], v[j][m], v[(j + 1) % 4][m], v[(j + 1) % 4][k]))
    o = _objekt(bm, mat, .008)
    if loch < .5:
        w = zylinder(0, 0, 0, r * loch * 1.02, h * .8, gummi(), n=20)
        w.parent = o
    return ort(o, x, y, z)


def prisma(punkte, z, h, mat, fase=.01):
    """Senkrecht hochgezogene Fläche; Punkte im Uhrzeigersinn in Spielmaßen."""
    bm = bmesh.new()
    a = [bm.verts.new((u, -v, 0)) for u, v in punkte]
    b = [bm.verts.new((u, -v, h)) for u, v in punkte]
    bm.faces.new(a)
    bm.faces.new(b)
    for k in range(len(a)):
        m = (k + 1) % len(a)
        bm.faces.new((a[k], a[m], b[m], b[k]))
    o = _objekt(bm, mat, fase)
    o.location.z = z
    return o


def fluegel(laenge, breite, mat, drall=.5, n=9, dick=.02):
    """Rotorblatt entlang +z, gedreht wird das Elternteil."""
    bm = bmesh.new()
    r = []
    for k in range(n):
        q = k / (n - 1)
        b = breite * (1 - q * .72) * (1 if q > .12 else .45 + q * 4.5)
        w = drall * (1 - q) + .06
        d = dick * (1 - q * .7)
        r.append([bm.verts.new((math.cos(w) * u * b - math.sin(w) * v * d, math.sin(w) * u * b + math.cos(w) * v * d, q * laenge)) for u, v in ((-.3, 0), (0, 1), (.7, 0), (0, -1))])
    for a, c in zip(r, r[1:]):
        for k in range(4):
            bm.faces.new((a[k], a[(k + 1) % 4], c[(k + 1) % 4], c[k]))
    bm.faces.new(r[0])
    bm.faces.new(r[-1])
    return _objekt(bm, mat, 0)


def schrift(text, x, y, z, hoehe, mat, liegend=False):
    """Aufdruck auf Vorderwand oder Dach."""
    c = bpy.data.curves.new('schrift', 'FONT')
    c.body, c.size, c.align_x, c.align_y, c.extrude = text, hoehe * 1.35, 'CENTER', 'CENTER', .002
    o = bpy.data.objects.new('schrift', c)
    bpy.context.collection.objects.link(o)
    c.materials.append(mat)
    return ort(o, x, y, z, 0 if liegend else math.pi / 2)


def leuchte(x, y, z, r=.03, farbe='#ffd873', staerke=9., mat=None):
    zylinder(x, y, z, r * 1.35, r * .6, mat or gummi(), n=16, fase=.004)
    return kuppel(x, y, z + r * .5, r, r * 1.1, glut(farbe, staerke), 16)


def licht(x, y, z, farbe=HEISS, watt=3., r=.05):
    """Punktlicht, das nur im Nachtbild (und schwach am Tag) wirkt."""
    d = bpy.data.lights.new('lampe', 'POINT')
    d.energy, d.color, d.shadow_soft_size = watt, lin(farbe)[:3], r
    o = bpy.data.objects.new('lampe', d)
    bpy.context.collection.objects.link(o)
    return ort(o, x, y, z)


def leer(x, y, z, *kinder):
    """Drehpunkt; Kinder behalten ihre Lage relativ zu ihm."""
    o = bpy.data.objects.new('achse', None)
    bpy.context.collection.objects.link(o)
    ort(o, x, y, z)
    for k in kinder:
        k.parent = o
    return o


def sockel(s, h=.1, mat=None, rand=.04, warnung=True):
    """Fundament mit abgesetzter Kante und Schrauben in den Ecken."""
    m = mat or lack(DUNKEL, .5)
    quader(rand, rand, 0, s - 2 * rand, s - 2 * rand, h * .6, lack(DUNKEL_S, .6), .02)
    quader(rand + .035, rand + .035, h * .5, s - 2 * rand - .07, s - 2 * rand - .07, h * .5, m, .015)
    e = rand + .085
    schrauben([(a, b, h) for a in (e, s - e) for b in (e, s - e)], r=.022)
    if warnung:
        quader(s / 2 - .24, s - rand - .045, h * .62, .48, .012, h * .3, warn(), .003)
