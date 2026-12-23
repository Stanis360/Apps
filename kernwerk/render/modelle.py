"""Alle Gebäude von Kernwerk als 3D-Modelle. Jede Funktion baut ein Modell und
gibt bei Bewegung ein Dict zurück: bilder (Anzahl), dauer (Sekunden je Umlauf),
teile (bewegte Objekte), stelle(q) setzt die Bewegung für q von 0 bis 1."""
import math
from math import cos, pi, sin
from mathutils import Vector
from werkzeug import *
from werkzeug import solar as solar_

MODELLE = {}


def modell(groesse, hoch):
    """hoch: höchster Punkt in Feldern, für den Bildausschnitt."""
    def f(fn):
        MODELLE[fn.__name__] = (fn, groesse, hoch)
        return fn
    return f


def bew(teile, stelle, bilder=20, dauer=1.):
    return dict(teile=teile if isinstance(teile, list) else [teile], stelle=stelle, bilder=bilder, dauer=dauer)


def ei():
    return lack(IVORY, .4)


def rot():
    return lack(ROT, .38)


# ------------------------------------------------------------- Grundgebäude
@modell(1, 1.4)
def schmelze():
    sockel(1, .1)
    e = ei()
    # Bauchiger Ofen mit Reifen
    o = rohr_profil([(.37, 0), (.385, .06), (.385, .40), (.34, .52), (.25, .60), (.17, .64)], e, .5, .47, 48)
    o.location.z = .1
    for z in (.16, .46):
        band_ring(.5, .47, z, .402, .03, .05, rot())
    band_ring(.5, .47, .70, .2, .05, .05, metall(STAHL_S))
    # Schornstein
    zylinder(.5, .47, .72, .13, .42, metall(STAHL), .115)
    for z in (.82, 1.0):
        band_ring(.5, .47, z, .137, .02, .025, gummi())
    band_ring(.5, .47, 1.12, .135, .04, .05, metall())
    zylinder(.5, .47, 1.10, .1, .012, glut('#f2480c', 3, '#ffb648'))
    # Ofenmaul mit Rahmen und Abstichrinne
    quader(.31, .80, .10, .38, .1, .31, lack(DUNKEL, .5), .02)
    quader(.36, .893, .155, .28, .012, .19, glut('#f2400a', 3.2, '#ffc14a'), .004)
    for k in range(4):
        quader(.385 + k * .07, .9, .15, .018, .016, .2, metall(STAHL_S), .003)
    quader(.42, .87, .1, .16, .1, .035, metall(STAHL_S), .006)
    quader(.445, .88, .125, .11, .1, .014, glut('#ff6a14', 4), .002)
    licht(.5, 1.02, .24, HEISS, 5)
    licht(.5, .47, 1.3, HEISS, 1.4)
    # Zuluft und Gasleitung
    leitung([(.1, .82, .1), (.1, .82, .5), (.1, .5, .5), (.2, .47, .5)], .035, lack(GOLD, .4), .08)
    flansch(.1, .82, .3, .052, metall())
    zylinder(.88, .74, .1, .075, .26, lack(PAN, .4))
    kuppel(.88, .74, .36, .075, .05, lack(PAN, .4))
    leitung([(.88, .74, .4), (.88, .74, .47), (.8, .6, .47)], .018, metall(), .04)
    schrauben([(.5 + .3 * cos(a), .47 + .3 * sin(a), .575) for a in [k * TAU / 10 for k in range(10)]], r=.016)


@modell(2, 1.1)
def montage():
    sockel(2, .1)
    e = ei()
    quader(.14, .14, .1, 1.72, 1.66, .52, e, .045)
    quader(.14, 1.795, .16, 1.72, .012, .1, rot(), .004)
    # Dachrand und verglaste Halle
    quader(.24, .22, .60, 1.52, 1.2, .07, lack(DUNKEL, .5), .02)
    quader(.32, .29, .625, 1.36, 1.06, .05, lack('#2b4650', .5), .01)
    for x in (.24, 1.70):
        quader(x, .22, .66, .06, 1.2, .1, e, .015)
    for y in (.22, 1.36):
        quader(.24, y, .66, 1.52, .06, .1, e, .015)
    # Werktisch mit Werkstück
    zylinder(1, .82, .675, .3, .06, metall(STAHL_S))
    zylinder(1, .82, .735, .2, .04, rot())
    o = zylinder(0, 0, -.16, .075, .32, metall(), n=24)
    w = leer(1, .82, .86, o)
    o.rotation_euler = (0, pi / 2, .4)
    # Zwei Greifarme
    arme = []
    for s, (x, y) in enumerate(((.52, .82), (1.48, .82))):
        zylinder(x, y, .67, .12, .1, lack(DUNKEL, .45))
        r = 1 if s == 0 else -1
        a = [quader(-.05, -.045, .1, .1, .09, .2, lack(GOLD, .4), .015), kugel(0, 0, .3, .06, metall())]
        b = leitung([(0, 0, .3), (r * .17, 0, .4), (r * .34, 0, .27)], .032, lack(GOLD, .4), .06)
        c = zylinder(r * .34, 0, .16, .022, .12, metall())
        arme.append((leer(x, y, .67, *a, b, c), r))
    # Laufkran über der Halle
    k = [quader(-.05, -.6, 0, .1, 1.2, .06, rot(), .012), quader(-.09, -.1, .05, .18, .2, .1, lack(DUNKEL, .45), .02), stab((0, 0, 0), (0, 0, -.08), .012, metall())]
    kran = leer(1, .82, .80, *k)
    # Vorderseite: Tore, Fenster, Lüftung
    for x in (.3, 1.42):
        quader(x, 1.79, .1, .28, .03, .34, lack(DUNKEL_S, .5), .01)
        for k in range(5):
            quader(x + .02, 1.815, .12 + k * .062, .24, .012, .045, metall(STAHL_S), .004)
    quader(.72, 1.79, .3, .56, .02, .17, glas('#ffcf7a', .15, 1.6), .006)
    for k in range(1, 4):
        quader(.72 + k * .14 - .008, 1.8, .3, .016, .018, .17, lack(DUNKEL, .5), .002)
    schrift('MONTAGE', 1, 1.803, .21, .07, lack(IVORY, .5, 0, 0))
    for k, f in enumerate(('#7dff9a', '#ffd873', '#ff6a3a')):
        leuchte(.82 + k * .18, 1.62, .62, .024, f, 7)
    quader(.3, 1.5, .62, .34, .2, .1, metall(STAHL_S), .02)
    for k in range(4):
        quader(.33 + k * .075, 1.52, .715, .04, .16, .02, gummi(), .004)
    zylinder(1.62, 1.61, .62, .1, .1, metall(STAHL_S))
    zylinder(1.62, 1.61, .70, .075, .025, gummi())
    licht(1, .82, 1.0, '#ffd9a0', 5)
    licht(1, 1.95, .5, '#ffcf7a', 1.6)

    def stelle(q):
        for i, (a, r) in enumerate(arme):
            a.rotation_euler.z = .55 * sin(TAU * q + i * pi)
        w.rotation_euler.z = TAU * q / 1
        kran.location.x = 1 + .38 * sin(TAU * q + .8)
    return bew([a for a, _ in arme] + [w, kran], stelle, 36, 3.6)


@modell(1, 1.3)
def mine():
    sockel(1, .08)
    r = rot()
    zylinder(.5, .54, .08, .27, .05, metall(STAHL_S))
    zylinder(.5, .54, .125, .2, .012, lack('#120c12', .9))
    # Erdaushub
    for k, (x, y, d) in enumerate(((.2, .8, .09), (.3, .88, .06), (.84, .76, .08), (.76, .87, .05))):
        kuppel(x, y, .07, d, d * .7, lack('#6b4a3a', .9, 0, .4), 12)
    # Bohrturm
    for x, y in ((.14, .24), (.86, .24), (.14, .86), (.86, .86)):
        stab((x, y, .08), (.5 + (x - .5) * .38, .54 + (y - .54) * .38, .86), .032, r)
        zylinder(x, y, .06, .06, .035, metall())
    for q in (.35, .68):
        p = [(.5 + (x - .5) * (1 - q * .62), .54 + (y - .54) * (1 - q * .62), .08 + .78 * q) for x, y in ((.14, .24), (.86, .24), (.86, .86), (.14, .86))]
        for a, b in zip(p, p[1:] + p[:1]):
            stab(a, b, .016, lack(ROT_S, .4))
    quader(.33, .37, .84, .34, .34, .05, lack(DUNKEL, .45), .015)
    # Antrieb
    quader(.35, .39, .89, .30, .28, .2, ei(), .035)
    quader(.35, .665, .95, .3, .012, .05, rot(), .003)
    zylinder(.5, .53, 1.09, .1, .05, metall(STAHL_S))
    leuchte(.5, .53, 1.14, .035, '#ffd05a', 10)
    schlitze(.40, .672, .905, .2, .04, 2)
    leitung([(.66, .5, 1.0), (.8, .5, 1.0), (.88, .5, .8), (.88, .5, .1)], .024, gummi(), .09)
    licht(.5, .9, .35, '#ffd9a0', 1.2)
    # Bohrgestänge mit Schnecke
    t = [zylinder(0, 0, .0, .04, .72, metall())]
    for k in range(13):
        a = k * .62
        o = quader(-.02, .02, 0, .04, .1, .02, metall(STAHL, .25), .004)
        o.location = (cos(a) * .07, sin(a) * .07, .02 + k * .036)
        o.rotation_euler = (.35, 0, a - pi / 2)
        t.append(o)
    b = leer(.5, .54, .12, *t)

    def stelle(q):
        b.rotation_euler.z = -TAU * q
        b.location.z = .12 + .02 * sin(TAU * q)
    return bew(b, stelle, 16, .66)


@modell(1, 3.3)
def wind():
    quader(.22, .42, 0, .56, .5, .07, lack(DUNKEL, .55), .03)
    zylinder(.5, .67, .07, .17, .08, metall(STAHL_S))
    schrauben([(.5 + .14 * cos(a), .67 + .14 * sin(a), .15) for a in [k * TAU / 8 for k in range(8)]], r=.018)
    e = ei()
    zylinder(.5, .67, .14, .095, 1.86, e, .05)
    for z, h in ((.5, .12), (1.72, .07)):
        zylinder(.5, .67, z, .092 - z * .022, h, rot(), .089 - z * .022)
    quader(.46, .74, .16, .08, .03, .16, lack(DUNKEL, .5), .006)
    # Gondel
    g = quader(.415, .5, 1.97, .17, .36, .16, e, .05)
    quader(.44, .48, 2.0, .12, .03, .1, metall(STAHL_S), .01)
    leuchte(.5, .58, 2.12, .02, '#ff5030', 12)
    # Rotor schaut nach vorn (unten im Bild), Blätter in der x-z-Ebene
    t = [zylinder(0, 0, 0, .06, .08, rot()), kuppel(0, 0, .08, .06, .07, rot())]
    for o in t:
        o.rotation_euler.x = pi / 2
    for k in range(3):
        f = fluegel(.98, .15, lack('#f7f0e2', .35, .5, .5), .5)
        f.rotation_euler = (0, 0, 0)
        h = leer(0, 0, 0, f)
        h.rotation_euler = (0, k * TAU / 3, 0)
        s = quader(-.043, -.02, .74, .075, .035, .07, rot(), .004)
        s.parent = h
        t.append(h)
    r = leer(.5, .88, 2.05, *t)

    def stelle(q):
        r.rotation_euler.y = TAU / 3 * q
    return bew(r, stelle, 20, 1.05)


@modell(2, 2.4)
def bohrer():
    sockel(2, .12)
    # Bohrschacht mit Glut
    zylinder(1, 1.06, .1, .66, .09, metall(STAHL_S))
    band_ring(1, 1.06, .17, .66, .12, .05, warn())
    zylinder(1, 1.06, .185, .52, .014, glut('#8a1c08', 2.2, '#ff8a2a'))
    zylinder(1, 1.06, .19, .28, .02, glut('#ff5a10', 3.4, '#ffd060'))
    r = rot()
    for x, y in ((.2, .3), (1.8, .3), (.2, 1.8), (1.8, 1.8)):
        quader(x - .12, y - .12, .12, .24, .24, .12, lack(DUNKEL, .45), .025)
        a, b = (1 + (x - 1) * .3, 1.04 + (y - 1.04) * .3)
        stab((x, y, .2), (a, b, 1.55), .055, r)
        for q in (.25, .5, .75):
            c = (x + (a - x) * q, y + (b - y) * q, .2 + 1.35 * q)
            zylinder(c[0], c[1], c[2] - .02, .072, .05, metall())
    for q in (.36, .72):
        p = [(x + (1 + (x - 1) * .3 - x) * q, y + (1.04 + (y - 1.04) * .3 - y) * q, .2 + 1.35 * q) for x, y in ((.2, .3), (1.8, .3), (1.8, 1.8), (.2, 1.8))]
        for a, b in zip(p, p[1:] + p[:1]):
            stab(a, b, .028, lack(ROT_S, .4))
    # Kopf mit Winde
    quader(.62, .68, 1.52, .76, .72, .08, lack(DUNKEL, .45), .02)
    quader(.7, .74, 1.6, .6, .56, .34, ei(), .05)
    quader(.7, 1.295, 1.7, .6, .014, .09, rot(), .004)
    schlitze(.8, 1.302, 1.62, .4, .06, 2)
    for x in (.64, 1.30):
        o = zylinder(0, 0, 0, .12, .07, metall(STAHL_S))
        ort(o, x, 1.02, 1.8, ry=pi / 2)
    zylinder(1, 1.02, 1.94, .17, .1, metall(STAHL_S), .13)
    leuchte(1, 1.02, 2.04, .05, '#ffcf5a', 12)
    gelaender([(.64, .7, 1.6), (.64, 1.38, 1.6), (1.36, 1.38, 1.6), (1.36, .7, 1.6)], h=.13)
    leiter(1.72, 1.86, .1, .5)
    # Kühlleitungen
    leitung([(.1, 1.1, .12), (.1, 1.1, .6), (.1, .55, .6), (.1, .3, .2)], .04, lack(PAN, .4), .12)
    leitung([(1.9, 1.1, .12), (1.9, 1.1, .6), (1.9, .55, .6), (1.9, .3, .2)], .04, lack(PAN, .4), .12)
    licht(1, 1.1, .55, HEISS, 12, .2)
    licht(1, 1.55, 1.75, '#ffd9a0', 1.6)
    # Gestänge
    t = [zylinder(0, 0, .3, .1, 1.1, metall(), .1), rohr_profil([(0, 0), (.13, .12), (.2, .3), (.2, .38), (.1, .42)], metall('#c8c2ce', .25), 0, 0, 24)]
    for k in range(20):
        a = k * .5
        o = quader(-.03, .03, 0, .06, .13, .03, metall(STAHL, .25), .005)
        o.location = (cos(a) * .15, sin(a) * .15, .3 + k * .036)
        o.rotation_euler = (.35, 0, a - pi / 2)
        t.append(o)
    for k in range(3):
        z = kugel(cos(k * TAU / 3) * .16, sin(k * TAU / 3) * .16, .2, .04, lack(GOLD, .3))
        t.append(z)
    b = leer(1, 1.06, .16, *t)

    def stelle(q):
        b.rotation_euler.z = -TAU * q
        b.location.z = .16 + .07 * sin(TAU * q)
    return bew(b, stelle, 24, 1.2)


@modell(1, .75)
def solar():
    quader(.08, .12, 0, .84, .8, .05, lack(DUNKEL_S, .6), .02)
    for x in (.16, .84):
        stab((x, .30, .04), (x, .30, .36), .025, metall())
        stab((x, .78, .04), (x, .78, .17), .025, metall())
    o = quader(-.45, -.36, 0, .9, .72, .045, ei(), .015)
    p = quader(-.415, -.33, .035, .83, .66, .02, solar_(), .004)
    f = quader(-.012, -.33, .05, .024, .66, .012, ei(), .003)
    leer(.5, .54, .27, o, p, f).rotation_euler.x = .30
    quader(.38, .84, .05, .24, .08, .1, rot(), .015)
    leuchte(.5, .88, .15, .016, '#7dff9a', 8)


@modell(2, 1.35)
def zelle():
    sockel(2, .1)
    for x in (.56, 1.44):
        zylinder(x, .86, .1, .43, .07, metall(STAHL_S))
        zylinder(x, .86, .16, .37, .62, ei())
        for z in (.24, .62):
            band_ring(x, .86, z, .387, .03, .05, rot())
        band_ring(x, .86, .77, .37, .09, .06, metall())
        kuppel(x, .86, .78, .285, .22, glas('#4fd0ea', .05, .9, .7))
        zylinder(x, .86, .77, .2, .03, glut('#58dcf5', 3))
        schrauben([(x + .325 * cos(a), .86 + .325 * sin(a), .83) for a in [k * TAU / 10 for k in range(10)]], r=.016)
        for a in (.35, .5, .65):
            quader(x - .5 * .12 + (a - .5) * .5, 1.215, .3, .05, .02, .3, glas('#4fd0ea', .1, 1.4), .006)
        licht(x, .9, 1.15, '#58dcf5', 5)
        licht(x, 1.45, .4, '#58dcf5', 1.4)
    leitung([(.56, 1.2, .2), (.56, 1.58, .2), (1.44, 1.58, .2), (1.44, 1.2, .2)], .06, rot(), .12)
    for x in (.7, 1.3):
        flansch(x, 1.58, .2, .085, metall(), 'x')
    quader(.8, 1.42, .1, .4, .36, .3, lack(GOLD, .4), .03)
    schlitze(.87, 1.785, .15, .26, .14, 3)
    zylinder(1, 1.58, .4, .1, .05, metall())
    leuchte(1, 1.58, .44, .035, '#8dffe0', 6)
    leitung([(.56, .42, .72), (.56, .2, .72), (1.44, .2, .72), (1.44, .42, .72)], .05, metall(), .1)
    flansch(1, .2, .72, .075, rot(), 'x')
    quader(.92, .14, .1, .16, .14, .58, lack(DUNKEL, .5), .02)


@modell(2, 1.25)
def geo():
    sockel(2, .1, warnung=False)
    e = ei()
    o = rohr_profil([(.80, 0), (.80, .06), (.72, .12), (.70, .42), (.62, .56), (.55, .58), (.52, .57), (.51, .46)], e, 1, 1, 56, deckel=False)
    o.location.z = .1
    band_ring(1, 1, .2, .745, .05, .07, rot())
    band_ring(1, 1, .64, .59, .09, .09, rot())
    zylinder(1, 1, .58, .52, .02, glut('#b02808', 2.4, '#ff8a2a'))
    schrauben([(1 + .545 * cos(a), 1 + .545 * sin(a), .73) for a in [k * TAU / 16 for k in range(16)]], r=.018)
    t = [zylinder(0, 0, 0, .1, .1, metall(), .07), kuppel(0, 0, .1, .07, .06, rot())]
    for k in range(8):
        b = quader(.07, -.075, .03, .4, .15, .016, metall('#d9b46a', .3), .005)
        b.rotation_euler.x = .55
        h = leer(0, 0, 0, b)
        h.rotation_euler.z = k * TAU / 8
        t.append(h)
    r = leer(1, 1, .67, *t)
    for a in (0, 1, 2):
        stab((1 + .52 * cos(a * pi / 3), 1 + .52 * sin(a * pi / 3), .80), (1 - .52 * cos(a * pi / 3), 1 - .52 * sin(a * pi / 3), .80), .014, metall(STAHL_S))
    zylinder(1, 1, .785, .06, .035, metall())
    for x in (.2, 1.8):
        leitung([(x, .3, .1), (x, .3, .5), (x, 1.62, .5), (x, 1.62, .1)], .06, rot(), .12)
        for y in (.7, 1.2):
            flansch(x, y, .5, .085, metall(), 'y')
    quader(.68, 1.68, .1, .64, .2, .2, lack(DUNKEL, .5), .025)
    quader(.74, 1.875, .15, .52, .012, .1, glut('#f2480c', 3, '#ffb648'), .004)
    for k in range(6):
        quader(.80 + k * .08, 1.878, .14, .014, .016, .12, metall(STAHL_S), .002)
    licht(1, 1, 1.0, HEISS, 9, .2)
    licht(1, 2.0, .3, HEISS, 3)

    def stelle(q):
        r.rotation_euler.z = -TAU / 8 * q
    return bew(r, stelle, 10, .36)


@modell(2, 1.7)
def kraft():
    sockel(2, .1)
    for x in (.55, 1.45):
        # Hyperbolischer Kühlturm
        p = [(.44, 0), (.40, .12), (.345, .38), (.33, .58), (.345, .76), (.375, .92)]
        o = rohr_profil(p + [(.33, .92), (.30, .75), (.29, .5), (.3, .3)], ei(), x, .66, 52, deckel=False)
        o.location.z = .1
        band_ring(x, .66, .96, .385, .05, .07, rot())
        band_ring(x, .66, .18, .425, .03, .05, rot())
        zylinder(x, .66, .62, .3, .02, glut('#c03008', 2.6, '#ffa040'))
        licht(x, .66, 1.12, HEISS, 4, .12)
        leiter(x - .2, 1.03, .12, .62)
    quader(.2, 1.2, .1, 1.6, .58, .36, ei(), .04)
    quader(.2, 1.775, .17, 1.6, .012, .08, rot(), .004)
    for k in range(4):
        x = .44 + k * .374
        zylinder(x, 1.42, .46, .12, .05, metall(STAHL_S))
        zylinder(x, 1.42, .5, .085, .02, glut('#f2b030', 2.6))
        quader(x - .1, 1.77, .30, .2, .02, .1, glas('#ffcf7a', .15, 1.5), .005)
    leitung([(.55, 1.05, .3), (.55, 1.2, .56), (1.45, 1.2, .56), (1.45, 1.05, .3)], .05, metall(), .1)
    gelaender([(.24, 1.74, .46), (1.76, 1.74, .46)], h=.12)
    licht(1, 1.98, .5, '#ffcf7a', 1.6)


@modell(2, 1.75)
def kapsel():
    e = ei()
    for a in (.25, .75, 1.25, 1.75):
        c, s = cos(a * pi), sin(a * pi)
        x, y = 1 + .86 * c, 1.0 + .80 * s
        zylinder(x, y, 0, .17, .05, metall(STAHL_S), .13)
        zylinder(x, y, .05, .05, .06, metall())
        stab((x, y, .08), (1 + .5 * c, 1 + .5 * s, .46), .045, metall())
        stab((x, y, .1), (1 + .42 * c, 1 + .42 * s, .28), .028, lack(DUNKEL, .4))
    o = rohr_profil([(.50, 0), (.68, .06), (.72, .16), (.70, .22)], lack(DUNKEL, .5), 1, 1, 56)
    o.location.z = .2
    o = rohr_profil([(.71, 0), (.715, .05), (.64, .34), (.50, .70), (.37, .88), (.33, .90)], e, 1, 1, 56)
    o.location.z = .40
    band_ring(1, 1, .44, .728, .03, .1, rot())
    zylinder(1, 1, 1.28, .33, .07, lack(DUNKEL, .45))
    zylinder(1, 1, 1.34, .26, .05, metall())
    band_ring(1, 1, 1.38, .2, .05, .03, rot())
    zylinder(1, 1, 1.38, .13, .02, gummi())
    # Bullaugen und Luke auf dem schrägen Mantel
    for a, r in ((90, .13), (40, .085), (140, .085), (0, .07), (180, .07)):
        w = math.radians(a)
        d = leer(1 + .60 * cos(w), 1 + .60 * sin(w), .86)
        d.rotation_euler = (0, 0, 0)
        g = [zylinder(0, 0, -.03, r * 1.35, .06, metall(), fase=.012), zylinder(0, 0, .02, r, .025, glas('#ffd98a', .08, 2.2), fase=.01)]
        for o in g:
            o.parent = d
        n = Vector((cos(w), -sin(w), .42))
        d.rotation_euler = n.to_track_quat('Z', 'Y').to_euler()
    for a in (65, 115, 20, 160):
        w = math.radians(a)
        stab((1 + .725 * cos(w), 1 + .725 * sin(w), .5), (1 + .40 * cos(w), 1 + .40 * sin(w), 1.24), .012, metall(STAHL_S))
    # Antenne und Rampe
    stab((1.2, .8, 1.36), (1.2, .8, 1.68), .012, metall())
    leuchte(1.2, .8, 1.68, .025, '#ff5030', 10)
    o = quader(-.16, 0, 0, .32, .5, .03, metall(STAHL_S), .008)
    ort(o, .84 + .16, 1.60, .28)
    o.rotation_euler.x = .62
    licht(1, 2.0, .7, '#ffd98a', 3.5)
    licht(1.9, 1.3, .7, '#ffd98a', 1)
    licht(.1, 1.3, .7, '#ffd98a', 1)


@modell(2, 1.5)
def labor():
    sockel(2, .1)
    e = ei()
    quader(.16, .3, .1, 1.68, 1.5, .4, e, .06)
    quader(.16, 1.795, .16, 1.68, .012, .09, rot(), .004)
    # Glaskuppel mit Versuch
    band_ring(.76, .92, .48, .54, .1, .09, lack(DUNKEL, .5))
    zylinder(.76, .92, .49, .46, .02, lack('#23525f', .5))
    kuppel(.76, .92, .55, .47, .42, glas('#a8ecf5', .03, .12, .22))
    zylinder(.76, .92, .5, .13, .12, metall())
    t = [ring(0, 0, 0, .2, .018, lack(GOLD, .3)), ring(0, 0, 0, .26, .014, metall(), pi / 2)]
    k = kugel(.76, .92, .77, .085, glut('#ff5a2a', 3, '#ffd06a'))
    r = leer(.76, .92, .77, *t)
    for a in (.2, .9, 2.1, 2.9, 4, 5.2):
        zylinder(.76 + .34 * cos(a), .92 + .34 * sin(a), .5, .035, .12, glas(('#ff6a8a', '#6affc0', '#ffd35a')[int(a) % 3], .1, 1))
    # Radarschüssel auf Mast
    zylinder(1.5, .72, .5, .1, .12, lack(DUNKEL, .45))
    zylinder(1.5, .72, .6, .045, .34, metall())
    s = [rohr_profil([(0, 0), (.12, .02), (.22, .07), (.30, .15), (.30, .165), (.21, .085), (.11, .035), (0, .02)], e, 0, 0, 36), stab((0, 0, 0), (0, 0, .26), .012, metall()), kugel(0, 0, .27, .03, rot())]
    n = leer(0, 0, 0, *s)
    n.rotation_euler = (.85, 0, 0)
    sch = leer(1.5, .72, .96, n)
    quader(1.24, 1.12, .5, .5, .5, .22, metall(STAHL_S), .03)
    for j in range(5):
        quader(1.29 + j * .085, 1.16, .715, .045, .42, .02, gummi(), .004)
    for j in range(5):
        quader(.34 + j * .2, 1.79, .30, .13, .02, .12, glas('#8fe9ff', .12, 1.4), .006)
    for j, f in enumerate(('#7dff9a', '#ffd873', '#7dc8ff')):
        leuchte(.32 + j * .12, 1.66, .5, .02, f, 6)
    quader(1.44, 1.79, .1, .24, .03, .32, lack(DUNKEL_S, .5), .01)
    licht(.76, .92, 1.1, '#ffb27a', 3.5)
    licht(.8, 2, .5, '#8fe9ff', 1.6)

    def stelle(q):
        r.rotation_euler = (TAU * q, .5, TAU * q)
        sch.rotation_euler.z = .7 * sin(TAU * q)
    return bew([r, sch], stelle, 24, 3.2)


@modell(2, 1.2)
def teilewerk():
    sockel(2, .1)
    e = ei()
    quader(.14, .14, .1, 1.72, 1.66, .5, e, .045)
    quader(.14, 1.795, .16, 1.72, .012, .1, lack(GOLD, .4), .004)
    quader(.26, .24, .58, 1.48, 1.12, .05, lack('#3d2f2a', .6), .01)
    for x in (.2, 1.74):
        quader(x, .2, .6, .06, 1.2, .12, e, .015)
    for y in (.2, 1.34):
        quader(.2, y, .6, 1.6, .06, .12, e, .015)
    g1 = zahnrad(0, 0, 0, .34, .09, metall('#b9b4c2', .3), 14)
    g2 = zahnrad(0, 0, 0, .24, .09, metall(GOLD, .3), 10)
    g3 = zahnrad(0, 0, .0, .17, .07, metall('#d0703a', .3), 8)
    a, b, c = leer(.68, .72, .68, g1), leer(1.215, .84, .68, g2), leer(1.10, .47, .68, g3)
    zylinder(.68, .72, .62, .07, .22, metall())
    zylinder(1.215, .84, .62, .05, .22, metall())
    zylinder(1.10, .47, .62, .04, .2, metall())
    # Presse rechts
    quader(1.42, .36, .62, .26, .86, .16, lack(DUNKEL, .45), .02)
    p = [quader(-.1, -.12, 0, .2, .24, .12, rot(), .02), zylinder(0, 0, .12, .05, .22, metall())]
    st = leer(1.55, .8, .86, *p)
    for y in (.5, 1.1):
        zylinder(1.55, y, .78, .04, .34, metall())
    quader(1.47, .44, 1.1, .16, .72, .08, lack(GOLD, .4), .02)
    # Ausgabe vorn
    quader(.62, 1.79, .1, .76, .03, .26, lack(DUNKEL_S, .5), .01)
    for k in range(6):
        o = zylinder(0, 0, 0, .025, .64, metall(), n=14)
        ort(o, .68, 1.83, .14 + k * .036, ry=pi / 2)
    quader(.3, 1.46, .6, .5, .24, .12, metall(STAHL_S), .02)
    schlitze(.34, 1.704, .62, .42, .08, 3)
    zylinder(1.55, 1.58, .6, .12, .12, lack(PAN, .4))
    kuppel(1.55, 1.58, .72, .12, .06, lack(PAN, .4))
    for k in range(3):
        leuchte(.94 + k * .12, 1.6, .6, .02, ('#7dff9a', '#ffd873', '#ff6a3a')[k], 6)
    licht(.9, .75, 1.15, '#ffd9a0', 4.5)
    licht(1, 2, .5, '#ffcf7a', 1.4)

    def stelle(q):
        a.rotation_euler.z = TAU / 14 * 3 * q
        b.rotation_euler.z = -TAU / 10 * 3 * q + .12
        c.rotation_euler.z = -TAU / 8 * 3 * q
        st.location.z = .80 + .10 * abs(cos(pi * q)) ** .7
    return bew([a, b, c, st], stelle, 24, 1.5)


@modell(1, 2.6)
def mast():
    quader(.22, .44, 0, .56, .5, .09, lack(DUNKEL, .55), .03)
    quader(.28, .50, .09, .44, .38, .05, lack(DUNKEL_S, .5), .015)
    fachwerk(.5, .69, .12, 1.86, .19, .055, metall('#b8b2c0'), 6, .024, .013)
    zylinder(.5, .69, 1.84, .1, .06, lack(DUNKEL, .45))
    for z, r in ((1.55, .32), (1.86, .25)):
        ring(.5, .69, z, r, .036, rot())
        for k in range(4):
            a = k * pi / 2 + pi / 4
            stab((.5, .69, z), (.5 + r * cos(a), .69 + r * sin(a), z), .013, metall())
    # Keramikisolator und Kugel
    o = rohr_profil([(.05, 0), (.085, .03), (.05, .06), (.08, .09), (.045, .12), (.07, .15), (.04, .18)], lack('#e8dcc4', .2, .1, .4), .5, .69, 24)
    o.location.z = 1.9
    kugel(.5, .69, 2.17, .115, metall(GOLD, .22))
    ring(.5, .69, 2.17, .12, .014, glut('#ffd35a', 4))
    quader(.36, .86, .14, .28, .08, .2, lack(GOLD, .4), .015)
    licht(.5, 1.0, 2.15, '#ffd35a', 1.6)
    leuchte(.5, .93, .34, .014, '#7dff9a', 8)


@modell(2, 3.0)
def umspannwerk():
    sockel(2, .1)
    for x in (.14, 1.26):
        quader(x, .98, .1, .6, .74, .42, ei(), .04)
        quader(x, 1.715, .18, .6, .012, .08, rot(), .004)
        for k in range(6):
            quader(x + .05 + k * .093, 1.72, .28, .035, .07, .2, metall(STAHL_S), .008)
        for u in (.15, .30, .45):
            o = rohr_profil([(.045, 0), (.075, .03), (.045, .06), (.07, .09), (.04, .12), (.06, .15), (.03, .19)], lack('#d8c8a8', .2, .1, .4), x + u, 1.32, 20)
            o.location.z = .52
            kugel(x + u, 1.32, .73, .032, metall(GOLD, .25))
        ort(zylinder(0, 0, 0, .07, .48, metall(), fase=.03), x + .06, 1.10, .60, ry=pi / 2)
    fachwerk(1, .86, .1, 2.2, .30, .075, metall('#b8b2c0'), 6, .034, .017)
    for z, r in ((1.42, .60), (1.82, .47), (2.16, .34)):
        ring(1, .86, z, r, .048, rot())
        for k in range(4):
            a = k * pi / 2 + pi / 4
            stab((1, .86, z), (1 + r * cos(a), .86 + r * sin(a), z), .018, metall())
    o = rohr_profil([(.07, 0), (.12, .04), (.07, .08), (.11, .12), (.06, .16), (.095, .2), (.05, .24)], lack('#e8dcc4', .2, .1, .4), 1, .86, 28)
    o.location.z = 2.2
    kugel(1, .86, 2.56, .165, metall(GOLD, .22))
    ring(1, .86, 2.56, .17, .02, glut('#ffd35a', 4))
    for x in (.44, 1.56):
        leitung([(x, 1.32, .73), (x, 1.1, 1.1), (1 + (x - 1) * .3, .9, 1.42)], .012, gummi(), .2)
    licht(1, 1.3, 2.5, '#ffd35a', 4)
    licht(.44, 2.0, .7, '#ffd35a', 1.2)
    licht(1.56, 2.0, .7, '#ffd35a', 1.2)


@modell(1, 1.2)
def taktgeber():
    sockel(1, .1, warnung=False)
    for x, y in ((.17, .2), (.83, .2), (.17, .83), (.83, .83)):
        zylinder(x, y, .1, .085, .16, rot())
        zylinder(x, y, .26, .06, .04, metall())
        stab((x, y, .28), (.5 + (x - .5) * .62, .52 + (y - .52) * .62, .42), .022, metall())
    zylinder(.5, .52, .1, .3, .34, ei(), .26)
    band_ring(.5, .52, .17, .305, .03, .05, lack(GOLD, .35))
    for k in range(6):
        a = k * TAU / 6 + .5
        quader(.5 + .285 * cos(a) - .02, .52 + .285 * sin(a) - .02, .25, .04, .04, .1, glut('#6fe6f8', 3), .004)
    zylinder(.5, .52, .44, .2, .05, metall(STAHL_S), .16)
    kugel(.5, .52, .70, .125, glut('#35c8ea', 2.6, '#d8fbff'))
    a = leer(.5, .52, .70, ring(0, 0, 0, .23, .024, metall(GOLD, .25)))
    b = leer(.5, .52, .70, ring(0, 0, 0, .29, .018, metall('#cfc9d6', .25)))
    licht(.5, .7, .95, '#6fe6f8', 3)
    licht(.5, 1.05, .4, '#6fe6f8', 1)

    def stelle(q):
        a.rotation_euler = (.5, 0, 0)
        a.rotation_euler.y = pi * q
        b.rotation_euler = (1.2 + pi * q, .3, 0)
    return bew([a, b], stelle, 20, 1.0)


@modell(1, 2.0)
def laterne():
    zylinder(.5, .78, 0, .19, .06, lack(DUNKEL, .5), .16)
    zylinder(.5, .78, .06, .1, .1, metall(STAHL_S), .06)
    zylinder(.5, .78, .15, .042, 1.15, metall(), .034)
    band_ring(.5, .78, .62, .055, .02, .05, rot())
    leitung([(.5, .78, .9), (.68, .78, .98), (.68, .78, 1.1)], .014, metall(), .06)
    zylinder(.5, .78, 1.29, .17, .035, lack(DUNKEL, .45))
    zylinder(.5, .78, 1.32, .125, .26, glut('#ffc65a', 2.6, '#fff0c0'), .14)
    for k in range(6):
        a = k * TAU / 6
        stab((.5 + .15 * cos(a), .78 + .15 * sin(a), 1.31), (.5 + .165 * cos(a), .78 + .165 * sin(a), 1.6), .012, lack(DUNKEL, .45))
    zylinder(.5, .78, 1.58, .27, .1, lack(PAN, .4), .1)
    zylinder(.5, .78, 1.575, .275, .02, ei())
    kugel(.5, .78, 1.71, .035, metall(GOLD, .25))
    licht(.5, 1.05, 1.35, '#ffd58a', 5)


@modell(1, .7)
def verteiler():
    quader(.03, .05, 0, .94, .9, .08, lack(DUNKEL_S, .6), .02)
    quader(.07, .08, .06, .86, .82, .22, ei(), .04)
    for x, y, b, t in ((.0, .3, .09, .4), (.91, .3, .09, .4), (.3, .02, .4, .09), (.3, .87, .4, .1)):
        quader(x, y, .02, b, t, .17, lack(DUNKEL, .5), .015)
    quader(.31, .955, .05, .38, .015, .11, gummi('#0d090e'), .004)
    zylinder(.5, .47, .27, .29, .05, metall(STAHL_S))
    zylinder(.5, .47, .31, .22, .02, lack(DUNKEL, .5))
    p = [quader(-.028, -.02, 0, .056, .2, .035, rot(), .008)]
    r = zylinder(.5, .47, .32, .08, .07, metall())
    for a in (0, TAU / 3, -TAU / 3):
        o = quader(-.03, .02, 0, .06, .19, .035, rot(), .008)
        h = leer(.5, .47, .325, o)
        o.location = (0, -.12, 0)
        h.rotation_euler.z = a + pi
    p[0].hide_render = True
    leuchte(.5, .47, .385, .028, '#ffd35a', 5)
    schrauben([(x, y, .275) for x in (.15, .85) for y in (.16, .8)], r=.02)


@modell(1, .7)
def filter():
    quader(.03, .05, 0, .94, .9, .08, lack(DUNKEL_S, .6), .02)
    quader(.07, .08, .06, .86, .82, .22, lack(DUNKEL, .45), .04)
    for x, y, b, t in ((.0, .3, .09, .4), (.91, .3, .09, .4), (.3, .02, .4, .09), (.3, .87, .4, .1)):
        quader(x, y, .02, b, t, .17, lack(GOLD, .4), .015)
    quader(.31, .955, .05, .38, .015, .11, gummi('#0d090e'), .004)
    band_ring(.5, .47, .27, .33, .06, .06, lack(GOLD, .35))
    zylinder(.5, .47, .27, .28, .025, ei())
    schrauben([(x, y, .275) for x in (.15, .85) for y in (.16, .8)], r=.02)


@modell(1, 1.0)
def puffer():
    quader(.05, .08, 0, .9, .86, .07, lack(DUNKEL_S, .6), .02)
    quader(.08, .1, .06, .84, .8, .48, ei(), .05)
    for z in (.12, .42):
        quader(.07, .09, z, .86, .82, .06, rot() if z < .3 else metall(STAHL_S), .015)
    for x in (.08, .84):
        for y in (.1, .82):
            quader(x, y, .06, .08, .08, .5, metall(STAHL_S), .015)
    quader(.2, .2, .54, .6, .56, .05, metall(STAHL_S), .02)
    quader(.24, .24, .58, .52, .48, .02, gummi(), .01)
    # Rahmen für die Füllanzeige im Spiel
    quader(.22, .895, .20, .56, .03, .2, lack(DUNKEL, .5), .012)
    quader(.25, .92, .225, .50, .008, .15, gummi('#0d090e'), .002)


@modell(1, 1.1)
def akku():
    sockel(1, .1, warnung=False)
    for x in (.29, .71):
        zylinder(x, .54, .1, .185, .5, ei())
        for z in (.13, .5):
            band_ring(x, .54, z, .197, .03, .055, rot())
        zylinder(x, .54, .6, .14, .04, metall(STAHL_S))
        zylinder(x, .54, .63, .06, .07, metall(GOLD, .25))
        quader(x - .05, .715, .22, .1, .03, .25, lack(DUNKEL, .5), .01)
        for k in range(4):
            quader(x - .032, .74, .24 + k * .054, .064, .01, .036, glut('#5dff6a', 2.2), .003)
    leitung([(.29, .54, .69), (.29, .54, .82), (.71, .54, .82), (.71, .54, .69)], .022, metall('#c9702c', .3), .06)
    quader(.42, .2, .1, .16, .2, .4, lack(DUNKEL, .45), .02)
    licht(.29, 1.0, .5, '#5dff6a', .7)
    licht(.71, 1.0, .5, '#5dff6a', .7)


@modell(2, 1.7)
def grossmine():
    sockel(2, .1, warnung=False)
    r = rot()
    t = []
    for i, (x, y) in enumerate(((.5, .56), (1.5, .56), (.5, 1.48), (1.5, 1.48))):
        band_ring(x, y, .1, .34, .09, .05, warn())
        zylinder(x, y, .1, .26, .01, lack('#120c12', .9))
        o = [zylinder(0, 0, 0, .045, .78, metall())]
        for k in range(16):
            a = k * .6
            b = quader(-.025, .02, 0, .05, .13, .025, metall('#c8c2ce', .25), .004)
            b.location = (cos(a) * .09, sin(a) * .09, .0 + k * .034)
            b.rotation_euler = (.35, 0, a - pi / 2)
            o.append(b)
        t.append(leer(x, y, .12, *o))
        quader(x - .15, y - .13, .84, .3, .26, .2, ei(), .035)
        quader(x - .15, y + .125, .9, .3, .012, .05, r, .003)
        zylinder(x, y, 1.04, .08, .05, metall(STAHL_S))
        for s in (-1, 1):
            stab((x + s * .3, y + .02, .1), (x + s * .12, y, .86), .03, r)
    for y in (.56, 1.48):
        quader(.5, y - .05, .88, 1, .1, .08, lack(ROT_S, .4), .015)
    # Sammelbehälter in der Mitte
    quader(.74, .74, .1, .52, .56, .62, ei(), .05)
    quader(.72, .72, .66, .56, .6, .07, lack(GOLD, .4), .02)
    quader(.8, .8, .72, .4, .44, .015, lack('#120c12', .9), .004)
    schlitze(.84, 1.305, .3, .32, .2, 4)
    leuchte(1, 1.36, .72, .04, '#ffcf5a', 9)
    licht(1, 1.7, .7, '#ffd9a0', 4)

    def stelle(q):
        for i, b in enumerate(t):
            b.rotation_euler.z = -TAU * q * (1 if i % 2 else -1) + i
            b.location.z = .12 + .03 * sin(TAU * q + i * 1.6)
    return bew(t, stelle, 16, .66)


@modell(2, 1.9)
def grossschmelze():
    sockel(2, .1)
    e = ei()
    quader(.14, .5, .1, 1.72, 1.26, .62, e, .06)
    quader(.14, 1.755, .60, 1.72, .012, .07, rot(), .004)
    quader(.22, .58, .72, 1.56, 1.06, .06, lack(DUNKEL, .5), .02)
    for x in (.52, 1.48):
        zylinder(x, .74, .76, .27, .1, metall(STAHL_S), .22)
        zylinder(x, .74, .84, .19, .66, metall(), .165)
        for z in (1.02, 1.24):
            band_ring(x, .74, z, .197, .02, .03, gummi())
        band_ring(x, .74, 1.44, .2, .06, .07, rot())
        zylinder(x, .74, 1.46, .145, .015, glut('#f2480c', 3, '#ffb648'))
        licht(x, .74, 1.65, HEISS, 2)
    # Schmelzrinne auf dem Dach
    quader(.5, 1.14, .76, 1, .4, .07, metall(STAHL_S), .02)
    quader(.56, 1.2, .815, .88, .28, .02, glut('#f2480c', 3, '#ffc14a'), .004)
    for k in range(6):
        quader(.64 + k * .14, 1.17, .83, .022, .34, .02, metall(STAHL_S), .004)
    # Ofentor
    quader(.48, 1.74, .1, 1.04, .08, .38, lack(DUNKEL, .5), .02)
    quader(.56, 1.815, .15, .88, .012, .27, glut('#f2400a', 3.2, '#ffc14a'), .004)
    for k in range(8):
        quader(.6 + k * .112, 1.82, .14, .022, .018, .29, metall(STAHL_S), .003)
    for x in (.2, 1.6):
        zylinder(x + .1, 1.66, .72, .09, .16, lack(PAN, .4))
        kuppel(x + .1, 1.66, .88, .09, .05, lack(PAN, .4))
    leitung([(.08, 1.6, .1), (.08, 1.6, .5), (.08, .36, .5), (.52, .36, .5), (.52, .5, .9)], .05, lack(GOLD, .4), .12)
    leitung([(1.92, 1.6, .1), (1.92, 1.6, .5), (1.92, .36, .5), (1.48, .36, .5), (1.48, .5, .9)], .05, lack(GOLD, .4), .12)
    licht(1, 2.05, .4, HEISS, 11, .2)
    licht(1, 1.34, 1.1, HEISS, 6, .15)


@modell(1, 1.4)
def lavaschmelze():
    quader(.03, .05, 0, .94, .9, .08, lack(DUNKEL_S, .6), .02)
    zylinder(.5, .5, .06, .42, .08, metall(STAHL_S))
    o = rohr_profil([(.30, 0), (.39, .12), (.40, .34), (.33, .50), (.27, .54)], lack(DUNKEL, .5), .5, .5, 48)
    o.location.z = .12
    band_ring(.5, .5, .64, .29, .07, .05, lack(GOLD, .35))
    zylinder(.5, .5, .635, .23, .02, glut('#ff4a08', 2.6, '#ffd060'))
    for k in range(8):
        a = k * TAU / 8 + .2
        stab((.5 + .32 * cos(a), .5 + .32 * sin(a), .14), (.5 + .415 * cos(a), .5 + .415 * sin(a), .36), .018, glut('#ff6a14', 3))
    for z in (.24, .44):
        band_ring(.5, .5, z, .415 if z < .3 else .405, .03, .05, lack(GOLD, .35))
    for x in (.1, .9):
        leitung([(x, .9, .05), (x, .9, .36), (x, .62, .5), (.5 + (x - .5) * .7, .5, .58)], .036, lack(ROT_S, .4), .1)
        flansch(x, .9, .22, .052, metall())
    # Kranhaken über dem Tiegel
    stab((.5, .16, .1), (.5, .16, 1.06), .03, metall())
    stab((.5, .16, 1.04), (.5, .56, 1.04), .026, rot())
    stab((.5, .5, 1.03), (.5, .5, .88), .01, metall())
    zylinder(.5, .5, .82, .05, .07, metall(), .03)
    licht(.5, .55, .86, HEISS, 5)
    licht(.5, 1.05, .3, HEISS, 1.5)


def _station(aus):
    sockel(2, .1)
    quader(.12, .12, .1, 1.76, 1.72, .22, ei(), .06)
    quader(.12, 1.835, .15, 1.76, .012, .08, rot(), .004)
    zylinder(1, .92, .31, .72, .05, metall(STAHL_S))
    zylinder(1, .92, .355, .66, .012, lack(DUNKEL, .55))
    c = lack(GOLD, .4) if aus else rot()
    band_ring(1, .92, .36, .58, .07, .012, c)
    for a in range(4):
        w = a * pi / 2
        o = quader(-.03, -.07, 0, .06, .14, .01, lack(IVORY, .5), .002)
        ort(o, 1 + .44 * cos(w), .92 + .44 * sin(w), .366, rz=w)
    for k in range(8):
        a = k * TAU / 8 + TAU / 16
        leuchte(1 + .69 * cos(a), .92 + .69 * sin(a), .355, .022, '#ffd35a' if aus else '#ff6a3a', 7)
    quader(.2, 1.56, .32, .4, .24, .2, metall(STAHL_S), .025)
    schlitze(.24, 1.804, .35, .32, .13, 3)
    zylinder(1.72, 1.66, .32, .06, .3, lack(DUNKEL, .45))
    stab((1.72, 1.66, .6), (1.72, 1.66, 1.0), .014, metall())
    leuchte(1.72, 1.66, 1.0, .022, '#7dc8ff', 9)
    licht(1, .92, .9, '#ffd35a' if aus else '#ff8a5a', 4)


@modell(2, 1.2)
def station():
    _station(False)


@modell(2, 1.2)
def station_aus():
    _station(True)
    quader(.72, .64, .365, .56, .56, .05, metall(STAHL_S), .015)


@modell(1, .8)
def drohne():
    """Schwebt über dem Boden, Mitte bei (.5, .5)."""
    quader(.37, .4, .30, .26, .24, .12, rot(), .035)
    quader(.42, .44, .41, .16, .14, .05, ei(), .02)
    quader(.44, .635, .33, .12, .012, .05, glas('#8fe9ff', .1, 2), .003)
    t = []
    for x, y in ((.2, .3), (.8, .3), (.2, .74), (.8, .74)):
        stab((.5, .52, .37), (x, y, .37), .022, metall())
        zylinder(x, y, .34, .04, .08, lack(DUNKEL, .4))
        ring(x, y, .40, .165, .012, lack(DUNKEL, .4))
        b = [quader(-.15, -.014, 0, .3, .028, .008, ei(), .002), zylinder(0, 0, -.01, .02, .03, metall())]
        t.append(leer(x, y, .425, *b))
    for x in (.42, .58):
        stab((x, .46, .3), (x, .46, .2), .01, metall())
        stab((x, .60, .3), (x, .60, .2), .01, metall())
        stab((x, .40, .2), (x, .66, .2), .012, metall())
    leuchte(.5, .52, .46, .014, '#ff5030', 10)

    def stelle(q):
        for i, o in enumerate(t):
            o.rotation_euler.z = pi * q * (1 if i % 3 else -1) + i
    return bew(t, stelle, 8, .16)


def _rakete(x, y, z, h, r):
    e = ei()
    o = rohr_profil([(r * .82, 0), (r, h * .1), (r * 1.06, h * .35), (r * .98, h * .58), (r * .72, h * .8), (r * .34, h * .94), (0, h)], e, x, y, 48)
    o.location.z = z
    band_ring(x, y, z + h * .16, r * 1.05, .03, h * .07, rot())
    k = rohr_profil([(r * .745, h * .785), (r * .36, h * .935), (0, h * 1.005)], rot(), x, y, 48)
    k.location.z = z
    zylinder(x, y, z - .1, r * .72, .1, metall(STAHL_S), r * .5)
    for a in (0, 90, 180, 270):
        w = math.radians(a + 45)
        bm = [(r * .8, 0), (r * 1.75, 0), (r * 1.7, h * .1), (r * .95, h * .32)]
        f = prisma([(u, -v) for u, v in bm], 0, .03, rot(), .008)
        f.rotation_euler = (pi / 2, 0, 0)
        g = leer(x, y, z - .06, f)
        g.rotation_euler.z = w
    d = leer(x, y + r * 1.0, z + h * .55, zylinder(0, 0, -.02, r * .34, .04, metall(), fase=.01), zylinder(0, 0, .01, r * .25, .025, glas('#8fe9ff', .06, 1.6), fase=.008))
    d.rotation_euler.x = pi / 2 - .1


@modell(2, .7)
def frachter():
    sockel(2, .1, warnung=False)
    zylinder(1, 1.06, .1, .74, .06, metall(STAHL_S))
    band_ring(1, 1.06, .15, .74, .13, .03, warn())
    zylinder(1, 1.06, .16, .5, .012, lack('#17111a', .8))
    for a in range(4):
        w = a * pi / 2 + pi / 4
        quader(1 + .52 * cos(w) - .06, 1.06 + .52 * sin(w) - .06, .16, .12, .12, .07, lack(GOLD, .4), .015)
    quader(.12, .12, .1, .42, .3, .3, ei(), .035)
    quader(1.46, .12, .1, .42, .3, .3, ei(), .035)
    schlitze(.18, .424, .16, .3, .16, 3)
    schlitze(1.52, .424, .16, .3, .16, 3)
    for x, y in ((.2, 1.82), (1.8, 1.82), (.2, .5), (1.8, .5)):
        leuchte(x, y, .1, .026, '#ff8a3a', 8)
    licht(1, 1.8, .6, '#ffb27a', 4)


@modell(2, 2.2)
def frachter_schiff():
    _rakete(1, 1.06, .32, 1.75, .30)


def _pumpe(ton, art):
    # Schwimmponton
    for x in (.14, .86):
        o = zylinder(0, 0, 0, .1, .84, lack(ton, .4), fase=.03)
        ort(o, x, .93, .06, rx=-pi / 2)
        for y in (.3, .7):
            r = ring(0, 0, 0, .1, .014, metall())
            ort(r, x, y, .06, rx=pi / 2)
    quader(.1, .14, .1, .8, .74, .06, lack(DUNKEL, .5), .015)
    gitter(.14, .56, .16, .72, .28)
    zylinder(.38, .42, .16, .2, .26, ei())
    band_ring(.38, .42, .2, .21, .03, .05, lack(ton, .4))
    zylinder(.38, .42, .42, .15, .05, metall(STAHL_S))
    t = [zylinder(0, 0, 0, .035, .06, metall())]
    for k in range(5):
        b = quader(.03, -.03, .02, .15, .06, .012, metall('#d9b46a', .3), .004)
        b.rotation_euler.x = .5
        h = leer(0, 0, 0, b)
        h.rotation_euler.z = k * TAU / 5
        t.append(h)
    r = leer(.38, .42, .47, *t)
    ring(.38, .42, .54, .18, .012, metall(STAHL_S))
    leitung([(.56, .42, .3), (.76, .42, .3), (.76, .42, .46), (.76, .95, .46), (.76, .95, .0)], .055, metall() if art != 'lava' else lack(ROT_S, .4), .1)
    for y in (.56, .8):
        flansch(.76, y, .46, .08, lack(ton, .4), 'y')
    zylinder(.76, .42, .5, .09, .02, rot())
    if art == 'lava':
        zylinder(.38, .42, .4, .155, .025, glut('#ff5a10', 3, '#ffd060'))
    gelaender([(.14, .84, .16), (.62, .84, .16)], h=.12)
    leuchte(.2, .22, .16, .024, '#7dff9a', 7)
    licht(.5, .9, .6, '#ffd9a0', 1.5)

    def stelle(q):
        r.rotation_euler.z = -TAU / 5 * q
    return bew(r, stelle, 8, .3)


@modell(1, .9)
def pumpe():
    return _pumpe(PAN, 'eis')


@modell(1, .9)
def lavapumpe():
    return _pumpe(ROT, 'lava')


@modell(1, .9)
def sandpumpe():
    return _pumpe(GOLD, 'sand')


@modell(1, .9)
def solepumpe():
    return _pumpe('#c65f86', 'sole')


@modell(2, 3.4)
def rampe():
    sockel(2, .12, warnung=False)
    zylinder(.86, 1.16, .12, .7, .07, metall(STAHL_S))
    band_ring(.86, 1.16, .18, .7, .13, .03, warn())
    zylinder(.86, 1.16, .185, .5, .012, lack('#17111a', .8))
    for a in range(4):
        w = a * pi / 2
        quader(.86 + .5 * cos(w) - .07, 1.16 + .5 * sin(w) - .07, .18, .14, .14, .1, lack(GOLD, .4), .015)
    fachwerk(1.72, .62, .12, 3.0, .13, .10, rot(), 9, .028, .014)
    quader(1.56, .46, 2.98, .32, .32, .05, lack(DUNKEL, .45), .01)
    leuchte(1.72, .62, 3.03, .04, '#ff5030', 12)
    for z in (1.0, 1.8, 2.5):
        quader(1.2, .72, z, .5, .1, .05, lack(GOLD, .4), .01)
        gelaender([(1.22, .81, z + .05), (1.66, .81, z + .05)], h=.1)
    quader(.1, .1, .12, .5, .34, .4, ei(), .04)
    quader(.1, .435, .2, .5, .012, .08, rot(), .003)
    for x in (.2, .5):
        kuppel(x, .26, .52, .1, .08, metall())
    for x in (.12, 1.88):
        leuchte(x, 1.86, .12, .026, '#ff8a3a', 8)
    leitung([(1.86, .9, .12), (1.86, .9, .5), (1.86, 1.4, .5), (1.4, 1.4, .3)], .045, lack(PAN, .4), .1)
    licht(1.4, 1.7, 1.0, '#ffb27a', 6)
    licht(1.4, 1.2, 2.4, '#ffd9a0', 2)


@modell(2, 3.4)
def rampe_schiff():
    _rakete(.86, 1.16, .38, 2.7, .36)


@modell(2, 2.6)
def turm():
    quader(.04, .04, 0, 1.92, 1.92, .07, lack('#7a4d36', .8, .2), .03)
    quader(.1, .1, .05, 1.8, 1.8, .04, lack('#5f3a2a', .8, .2), .02)
    zylinder(1, 1.02, .08, .34, .14, lack(DUNKEL, .5), .3)
    zylinder(1, 1.02, .2, .2, 1.62, ei(), .12)
    for z in (.5, .95, 1.4):
        band_ring(1, 1.02, z, .19 - (z - .2) * .05 + .012, .02, .05, rot())
    leiter(1, 1.24, .2, 1.7)
    zylinder(1, 1.02, 1.8, .25, .05, lack(DUNKEL, .45))
    gelaender([(1 + .23 * cos(a), 1.02 + .23 * sin(a), 1.85) for a in [k * TAU / 8 for k in range(8)]], h=.1, zu=True)
    zylinder(1, 1.02, 1.85, .13, .3, glut('#ffb030', 3.2, '#fff0b0'))
    for k in range(8):
        a = k * TAU / 8
        stab((1 + .14 * cos(a), 1.02 + .14 * sin(a), 1.84), (1 + .14 * cos(a), 1.02 + .14 * sin(a), 2.16), .012, metall())
    zylinder(1, 1.02, 2.15, .18, .07, rot(), .1)
    # Heliostaten, alle zur Turmspitze geneigt
    for x, y in ((.28, .32), (.74, .22), (1.26, .22), (1.72, .32), (.24, .84), (1.76, .84), (.26, 1.34), (1.74, 1.34), (.40, 1.76), (.82, 1.8), (1.22, 1.8), (1.62, 1.76)):
        zylinder(x, y, .08, .03, .2, metall(STAHL_S))
        zylinder(x, y, .08, .06, .03, lack(DUNKEL, .5))
        o = quader(-.17, -.13, 0, .34, .26, .02, lack(DUNKEL, .4), .006)
        p = quader(-.155, -.115, .016, .31, .23, .012, spiegel(), .003)
        d = leer(x, y, .3, o, p)
        n = (Vector((1 - x, y - 1.02, 1.7)).normalized() + Vector((-.5, .3, .9)).normalized())
        d.rotation_euler = n.to_track_quat('Z', 'Y').to_euler()
        d.rotation_euler.z = 0
    licht(1, 1.4, 2.1, '#ffc65a', 7)


@modell(2, 1.25)
def osmose():
    sockel(2, .1)
    for x, f, g in ((.18, '#1f9a8c', '#8dfff0'), (1.12, '#2a78b8', '#a0e4ff')):
        quader(x, .42, .1, .7, 1.24, .5, ei(), .045)
        quader(x, 1.655, .16, .7, .012, .08, rot(), .004)
        quader(x + .06, .48, .59, .58, 1.12, .05, metall(STAHL_S), .015)
        quader(x + .11, .53, .62, .48, 1.02, .03, glas(f, .05, .55, .9), .01)
        for k in range(1, 4):
            quader(x + .08, .53 + k * .255 - .012, .64, .54, .024, .03, metall(STAHL_S), .005)
        quader(x + .12, 1.65, .30, .46, .02, .2, glas(f, .08, 1.1), .008)
        licht(x + .35, 1.05, 1.0, g, 3.5)
        licht(x + .35, 1.95, .4, g, 1)
    # Membranstapel in der Mitte
    for k in range(9):
        quader(.9, .44 + k * .13, .1, .2, .09, .68, lack(GOLD if k % 2 else '#b57d18', .35), .015)
    leitung([(.53, 1.5, .3), (.53, 1.78, .22), (1.47, 1.78, .22), (1.47, 1.5, .3)], .06, rot(), .1)
    for x in (.75, 1.25):
        flansch(x, 1.78, .22, .085, metall(), 'x')
    leitung([(.4, .5, .5), (.4, .22, .5), (1.6, .22, .5), (1.6, .5, .5)], .055, lack(PAN, .4), .1)
    zylinder(1, .22, .1, .12, .56, metall())
    kuppel(1, .22, .66, .12, .08, metall())


@modell(1, 1.5)
def sonnenofen():
    sockel(1, .1, warnung=False)
    # Hohlspiegel links hinten, Tiegel rechts vorn
    stab((.27, .34, .1), (.27, .34, .62), .035, metall())
    s = rohr_profil([(0, 0), (.14, .015), (.26, .06), (.35, .13), (.36, .13), (.36, .115), (.27, .035), (.14, -.02), (0, -.03)], spiegel(), 0, 0, 40)
    r = ring(0, 0, .125, .36, .02, rot())
    d = leer(.27, .34, .68, s, r)
    n = Vector((.55, -.55, .55))
    d.rotation_euler = n.to_track_quat('Z', 'Y').to_euler()
    o = rohr_profil([(.22, 0), (.25, .05), (.24, .24), (.2, .3)], ei(), .66, .68, 40)
    o.location.z = .1
    band_ring(.66, .68, .19, .255, .03, .05, rot())
    band_ring(.66, .68, .38, .21, .06, .045, metall())
    zylinder(.66, .68, .385, .155, .02, glut('#ffa020', 3, '#fff2b0'))
    leitung([(.9, .3, .1), (.9, .3, .34), (.9, .6, .34)], .03, lack(PAN, .4), .08)
    licht(.62, .66, .72, '#ffc65a', 2.6)


@modell(1, 1.25)
def elektrolyse():
    sockel(1, .1, warnung=False)
    quader(.1, .14, .1, .8, .74, .26, ei(), .04)
    quader(.1, .875, .15, .8, .012, .06, rot(), .003)
    quader(.15, .2, .34, .7, .58, .22, glas('#ff7fa6', .05, .5, .78), .03)
    quader(.13, .18, .34, .74, .62, .035, metall(STAHL_S), .01)
    for x in (.14, .82):
        for y in (.2, .74):
            quader(x, y, .34, .04, .04, .26, metall(STAHL_S), .008)
    for i, x in enumerate((.3, .5, .7)):
        zylinder(x, .47, .34, .045, .5, metall('#c9702c', .3) if i == 1 else gummi('#2b2530'))
        zylinder(x, .47, .80, .06, .04, metall())
    quader(.2, .43, .84, .6, .08, .05, metall(GOLD, .25), .012)
    leitung([(.8, .47, .86), (.93, .47, .86), (.93, .47, .1)], .022, gummi(), .06)
    leitung([(.2, .47, .86), (.07, .47, .86), (.07, .47, .1)], .022, rot(), .06)
    licht(.5, .75, .75, '#ff7fa6', 2.6)
    licht(.5, 1.05, .4, '#ff7fa6', .9)


@modell(2, .7)
def solarteich():
    quader(.02, .02, 0, 1.96, 1.96, .06, lack(DUNKEL_S, .6), .02)
    for x, y, b, t in ((.04, .04, 1.92, .13), (.04, 1.83, 1.92, .13), (.04, .04, .13, 1.92), (1.83, .04, .13, 1.92)):
        quader(x, y, .03, b, t, .17, ei(), .03)
    quader(.15, .15, .05, 1.7, 1.7, .05, lack('#d98a5a', .6, 0), 0)
    for q, f in ((0, '#c9507f'), (.17, '#ea7f8f'), (.34, '#ffa565'), (.52, '#ffd060')):
        prisma([(.2 + q + .1, .2 + q), (1.8 - q - .1, .2 + q), (1.8 - q, .2 + q + .1), (1.8 - q, 1.8 - q - .1), (1.8 - q - .1, 1.8 - q), (.2 + q + .1, 1.8 - q), (.2 + q, 1.8 - q - .1), (.2 + q, .2 + q + .1)], .09 + q * .02, .012, glas(f, .04, .35, 1), .003)
    leitung([(.3, 1.4, .2), (.3, .3, .2), (1.4, .3, .2)], .03, metall(), .1)
    quader(1.40, 1.36, .05, .46, .44, .36, rot(), .035)
    schlitze(1.46, 1.804, .12, .34, .16, 3)
    zylinder(1.63, 1.56, .4, .12, .05, metall(STAHL_S))
    leuchte(1.63, 1.56, .44, .035, '#ffd35a', 7)
    for k in range(3):
        quader(.2, .66 + k * .3, .16, .08, .12, .06, lack(GOLD, .4), .01)
    licht(1, 1, .8, '#ffb27a', 6, .3)


@modell(2, 1.75)
def methan():
    sockel(2, .1)
    # Gastank
    zylinder(.62, .9, .1, .48, .08, metall(STAHL_S))
    o = rohr_profil([(.44, 0), (.45, .04), (.45, .42), (.42, .52), (.34, .61), (.22, .67), (0, .69)], lack('#b98fd0', .35), .62, .9, 52)
    o.location.z = .17
    for z in (.26, .52):
        band_ring(.62, .9, z, .462, .03, .05, ei())
    zylinder(.62, .9, .85, .1, .06, metall())
    leiter(.62, 1.37, .17, .62)
    gelaender([(.62 + .3 * cos(a), .9 + .3 * sin(a), .80) for a in [k * TAU / 9 for k in range(9)]], h=.1, zu=True)
    # Kesselhaus
    quader(1.16, .42, .1, .68, 1.3, .6, ei(), .05)
    quader(1.16, 1.715, .54, .68, .012, .07, rot(), .004)
    zylinder(1.5, .7, .7, .19, .05, lack(DUNKEL, .5))
    zylinder(1.5, .7, .74, .14, .7, metall(), .12)
    band_ring(1.5, .7, 1.36, .15, .04, .06, rot())
    zylinder(1.5, .7, 1.40, .1, .012, glut('#f2480c', 2.4, '#ffb648'))
    quader(1.24, 1.0, .69, .52, .5, .08, metall(STAHL_S), .02)
    for k in range(5):
        quader(1.29 + k * .09, 1.03, .765, .05, .44, .015, gummi(), .003)
    quader(1.3, 1.70, .14, .4, .04, .3, lack(DUNKEL, .5), .015)
    ort(zylinder(0, 0, 0, .11, .03, glut('#2a7cff', 3, '#b8e4ff')), 1.5, 1.735, .29, rx=pi / 2)
    ring(1.5, 1.745, .29, .125, .018, metall(), pi / 2)
    leitung([(.62, 1.3, .3), (.62, 1.62, .26), (1.2, 1.62, .26)], .05, lack(GOLD, .4), .1)
    flansch(.95, 1.62, .26, .075, metall(), 'x')
    licht(1.5, 2.0, .4, '#5aa8ff', 4)
    licht(.62, 1.5, .8, '#e0b8ff', 1.2)


def _reaktor(farbe, kern, akzent):
    sockel(2, .1)
    e = ei()
    zylinder(1, 1, .1, .84, .1, metall(STAHL_S))
    o = rohr_profil([(.78, 0), (.80, .05), (.78, .30), (.70, .42), (.62, .46)], e, 1, 1, 64)
    o.location.z = .18
    band_ring(1, 1, .26, .812, .04, .06, akzent)
    zylinder(1, 1, .6, .62, .04, lack(DUNKEL, .5))
    # Plasmaring hinter Magnetspulen
    ring(1, 1, .72, .42, .095, glut(farbe, 2.8, kern), n=64)
    for k in range(10):
        a = k * TAU / 10 + .15
        r = ring(0, 0, 0, .14, .03, metall('#c9702c', .3) if k % 2 else metall(), n=24)
        ort(r, 1 + .42 * cos(a), 1 + .42 * sin(a), .72, rx=pi / 2)
        r.rotation_euler.z = -a
    zylinder(1, 1, .62, .16, .16, metall(STAHL_S), .12)
    kugel(1, 1, .88, .11, glut(farbe, 3.2, kern))
    for x in (.14, 1.86):
        for y in (.3, 1.7):
            zylinder(x, y, .1, .09, .5, akzent)
            kuppel(x, y, .6, .09, .06, metall())
            leitung([(x, y, .5), (1 + (x - 1) * .72, 1 + (y - 1) * .72, .62)], .028, metall(), .02)
    quader(.66, 1.74, .1, .68, .16, .2, lack(DUNKEL, .5), .02)
    quader(.72, 1.895, .15, .56, .012, .09, glut(farbe, 2.6, kern), .004)
    for a in range(12):
        w = a * TAU / 12
        quader(1 + .785 * cos(w) - .02, 1 + .785 * sin(w) - .02, .36, .04, .04, .08, glut(farbe, 2.6), .004)
    licht(1, 1.0, 1.3, farbe, 12, .25)
    licht(1, 2.05, .4, farbe, 3)


@modell(2, 1.2)
def fusion():
    _reaktor('#38c0ee', '#e8fdff', lack(PAN, .38))


@modell(2, 1.2)
def magma():
    _reaktor('#ff5208', '#ffd668', rot())
