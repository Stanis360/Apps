"""Alle Fische und Korallen des Traumaquariums als Voxel."""
import math
import random

from voxel import Voxels, mix

WEISS, SCHWARZ = "f7fbff", "10131c"


def auge(v, x, y, farbe=SCHWARZ, glanz=True, glut=False):
    v.seiten(x, y, 0, farbe, glut)
    if glanz:
        v.seiten(x, y + 1, 0, WEISS)


def farbverlauf(oben, mitte, unten):
    return lambda y: mix(mitte, oben, y) if y > 0 else mix(mitte, unten, -y)


def aehrling():
    v = Voxels(20, 13, 5)
    f = farbverlauf("d99a1f", "f6c945", "fff0b0")
    v.profil([(6, 6, 1, .5), (10, 6, 3, 1.4), (14, 6, 3, 1.5), (18, 6, 1.2, .8)], lambda t, y, z, x, Y, Z: "c57f16" if (x + abs(Y - 6)) % 4 == 0 and x < 14 else f(y))
    # Der Schwanz ist eine Ähre.
    v.flosse(["a....", ".ab..", "a.ab.", ".abab", "..bbb", ".abab", "a.ab.", ".ab..", "a...."], 1, 2, 2, {"a": "ffe38a", "b": "e0a429"})
    v.flosse(["..a.a.a", ".ababab", "abababa"], 7, 10, 2, {"a": "ffe38a", "b": "e0a429"})
    v.flosse(["aba", ".ab"], 11, 1, 2, {"a": "ffe38a", "b": "e0a429"})
    for x, y in ((12, 5), (11, 4), (12, 4), (11, 5)):
        v.seiten(x, y, 1 if x == 11 else 0, "9cc24a")
    auge(v, 16, 6)
    return v, dict(swim="tail", scale=.62)


def kieselbeisser():
    r = random.Random(3)
    v = Voxels(19, 12, 7)
    stein = ["8b929c", "7b828d", "9aa2ab", "6f7682"]
    v.profil([(5, 5, 1.2, .6), (8, 5, 3.4, 2), (13, 5, 3.8, 2.6), (17, 5, 2.4, 1.9)], lambda t, y, z, x, Y, Z: "c9d0d6" if y < -.55 else stein[r.randrange(4)])
    v.flosse(["ab..", ".ab.", "..ba", "..ab", "..ba", ".ab.", "ab.."], 2, 2, 3, {"a": "4d8fd6", "b": "3a6fb5"})
    v.flosse(["..aab", ".abaab", "ababab"], 7, 8, 3, {"a": "4d8fd6", "b": "3a6fb5"})
    for x, y, f in ((9, 6, "5ad1e8"), (10, 6, "5ad1e8"), (10, 7, "a6f0fa"), (12, 3, "5ad1e8"), (12, 4, "a6f0fa"), (8, 4, "5ad1e8")):
        v.seiten(x, y, 0, f)
    v.flosse(["aa", "ba"], 11, 1, 0, {"a": "4d8fd6", "b": "3a6fb5"})
    v.flosse(["aa", "ba"], 11, 1, 6, {"a": "4d8fd6", "b": "3a6fb5"})
    for z in (2, 4):
        v.set(18, 4, z, "f2f0e6")
        v.set(18, 5, z, "f2f0e6")
    auge(v, 15, 6)
    return v, dict(swim="tail", scale=.66)


def laternenfisch():
    v = Voxels(22, 15, 7)
    f = farbverlauf("3b1420", "6d2130", "a63a3a")
    v.profil([(4, 5, 1, .5), (8, 5, 3, 1.8), (13, 5, 4, 2.5), (17, 5, 2.8, 2)], lambda t, y, z, x, Y, Z: f(y))
    v.flosse(["a...", "ab..", ".aba", "..ba", ".aba", "ab..", "a..."], 1, 2, 3, {"a": "ff8a4c", "b": "c74634"})
    v.flosse(["a.a.a", "ababa"], 7, 9, 3, {"a": "ff8a4c", "b": "c74634"})
    for x, y in ((13, 9), (14, 10), (15, 11), (16, 12), (17, 12), (18, 12)):
        v.set(x, y, 3, "8c3038")
    for x in (18, 19, 20):
        for y in (9, 10, 11):
            for z in (2, 3, 4):
                if abs(x - 19) + abs(y - 10) + abs(z - 3) < 3:
                    v.set(x, y, z, "fff3b8" if abs(x - 19) + abs(z - 3) < 1 or y == 10 else "ffc24d", True)
    for x in (15, 16, 17):
        v.seiten(x, 3, 0, WEISS if x % 2 else "3b1420")
    for x in (7, 9, 11):
        v.seiten(x, 4, 0, "ffb347", True)
    auge(v, 15, 6, "ffd86b", False, True)
    return v, dict(swim="tail", scale=.62)


def federflosser():
    v = Voxels(24, 19, 9)
    f = farbverlauf("f48fbd", "ffc4dc", WEISS)
    v.profil([(9, 9, .8, .4), (13, 9, 2.4, 1.2), (18, 9, 2.4, 1.3), (22, 9, .8, .6)], lambda t, y, z, x, Y, Z: f(y))
    c = {"a": WEISS, "b": "ffd3e6", "c": "f7a3ca", "d": "e56fa8"}
    v.flosse(["aab.......", ".abbc.....", "..abbcc...", "...abbcd..", "....bbccdd", ".....bcdd.", "....bbccdd", "...abbcd..", "..abbcc...", ".abbc.....", "aab......."], 0, 4, 4, c)
    v.flosse(["ab.....", ".abb...", "..abbc.", "...bccd", "....ccd"], 11, 12, 4, c)
    v.flosse(["...bcd", "..abc.", ".ab...", "ab...."], 12, 3, 4, c)
    for z, s in ((3, -1), (5, 1)):
        for i in range(4):
            for j in range(3):
                v.set(17 - i - j, 8 - i // 2, z + s * i, c["dcba"[i]])
    auge(v, 20, 9)
    return v, dict(swim="tail", scale=.6)


def wunschkarpfen():
    v = Voxels(22, 14, 7)
    f = farbverlauf("5b35a8", "8a5be0", "d3bcff")
    v.profil([(5, 6, 1, .6), (9, 6, 3, 1.8), (14, 6, 3.4, 2.2), (19, 6, 1.8, 1.4)], lambda t, y, z, x, Y, Z: "7547cc" if (x + Y) % 3 == 0 and x < 16 and abs(y) < .8 else f(y))
    c = {"a": "ffd76a", "b": "b78bff", "c": "7c4fd6"}
    v.flosse(["a....", "abb..", ".bbc.", "..bcc", ".bbc.", "abb..", "a...."], 1, 3, 3, c)
    v.flosse(["..a...", ".abb..", "abbcca"], 8, 9, 3, c)
    v.flosse(["cbb", ".ba"], 11, 1, 3, c)
    # Der Stern, der Wünsche erfüllt.
    for dx, dy in ((0, 2), (-1, 0), (0, 0), (1, 0), (-2, 1), (-1, 1), (0, 1), (1, 1), (2, 1), (-1, -1), (1, -1)):
        v.seiten(12 + dx, 6 + dy, 0, "ffe27a", True)
    v.set(20, 4, 2, "ffd76a")
    v.set(20, 4, 4, "ffd76a")
    auge(v, 17, 7)
    return v, dict(swim="tail", scale=.66)


def lapisbarsch():
    r = random.Random(8)
    v = Voxels(23, 17, 7)
    f = farbverlauf("173a9e", "2f63e0", "8db8ff")
    v.profil([(5, 7, 1, .6), (9, 7, 4, 1.7), (14, 7, 5, 2.3), (18, 7, 3.4, 1.8), (21, 7, 1, 1)],
             lambda t, y, z, x, Y, Z: "f2c84b" if r.random() < .07 else mix(f(y), "0f2a7a", .55 if (x // 2) % 3 == 0 and x < 17 else 0))
    c = {"a": "f2c84b", "b": "4b86ff", "c": "1f49b8"}
    v.flosse(["ab...", "abb..", ".abbc", "..bcc", ".abbc", "abb..", "ab..."], 1, 4, 3, c)
    v.flosse(["a.a.a.a..", "bababab..", "bbbbbbbbc"], 8, 12, 3, c)
    v.flosse(["cbbb", ".abb", "..a."], 8, 1, 3, c)
    v.flosse(["ab", "ba"], 14, 5, 0, c)
    v.flosse(["ab", "ba"], 14, 5, 6, c)
    auge(v, 18, 8)
    return v, dict(swim="tail", scale=.7)


def greifkrake():
    v = Voxels(17, 20, 17)
    f = farbverlauf("a04fd0", "8a3fc0", "6b2fa0")
    v.ei((8, 14, 8), (4.6, 5, 4.6), lambda x, y, z: "c78bf0" if math.sin(x * 7 + 1) + math.sin(z * 7) + math.sin(y * 9) > 1.5 else f(y))
    v.ei((8, 9.5, 8), (3.6, 2.4, 3.6), "7a36ae")
    for k in range(8):
        a = k * math.pi / 4 + .39
        for i in range(12):
            rad = 2.6 + i * .42 + math.sin(i * .6 + k) * .3
            y = 8.5 - i * .75
            farbe = mix("8a3fc0", "d9a5ff", i / 12)
            v.set(8 + math.cos(a) * rad, y, 8 + math.sin(a) * rad, farbe)
            if i < 7:
                v.set(8 + math.cos(a) * rad, y - 1, 8 + math.sin(a) * rad, "e9c8ff" if i % 2 else farbe)
    for z in (5, 6, 10, 11):
        for y in (12, 13):
            v.set(12, y, z, SCHWARZ if (z in (5, 11)) == (y == 12) or y == 12 else WEISS)
    return v, dict(swim="pulse", scale=.62)


def herzqualle():
    v = Voxels(15, 22, 15)
    for x in range(15):
        for y in range(12, 21):
            for z in range(15):
                q = ((x - 7) / 6.4) ** 2 + ((z - 7) / 6.4) ** 2 + ((y - 13) / 7) ** 2
                if .62 < q <= 1:
                    v.set(x, y, z, "ffe3f0" if y == 12 or (x + z) % 5 == 0 else mix("ff8fc0", "ffc6df", (y - 12) / 8))
    herz = [".##.##.", "#######", "#######", ".#####.", "..###..", "...#..."]
    for j, zeile in enumerate(herz):
        for i, c in enumerate(zeile):
            if c == "#":
                for d in (6, 7, 8):
                    v.set(d, 17 - j, 4 + i, "ff3f78", True)
    # Das Herz soll von allen Seiten zu sehen sein: vorn und hinten ein Fenster.
    for x in (0, 1, 2, 3, 11, 12, 13, 14):
        for y in range(13, 18):
            for z in range(4, 11):
                v.weg(x, y, z)
    for k in range(10):
        a = k * math.pi / 5
        rad = 5.2 if k % 2 else 3
        for i in range(12 if k % 2 else 9):
            v.set(7 + math.cos(a) * rad + math.sin(i * .8 + k) * .7, 11 - i, 7 + math.sin(a) * rad + math.cos(i * .7 + k) * .7, mix("ff9cc8", "fff0f7", i / 11), i % 4 == 3)
    return v, dict(swim="pulse", scale=.6)


def honigkarpfen():
    v = Voxels(23, 15, 9)

    def haut(t, y, z, x, Y, Z):
        if y < -.6:
            return "fff0c4"
        wabe = (x + (2 if (Y // 2) % 2 else 0)) % 4 == 0 or Y % 2 == 0 and x % 4 in (0, 1)
        return "b8690f" if wabe and x < 17 else mix("f0a21c", "ffc84a", y)
    v.profil([(5, 6, 1.4, .8), (9, 6, 4, 2.6), (14, 6, 4.4, 3.2), (19, 6, 2.6, 2.2), (21, 6, 1.4, 1.2)], haut)
    c = {"a": "fff3cf", "b": "ffd98a", "c": "e08e1a"}
    v.flosse(["aa...", "abb..", ".bbc.", "..bcc", ".bbc.", "abb..", "aa..."], 1, 3, 4, c)
    v.flosse(["..aaa..", ".abbbb.", "abbccccc"], 9, 10, 4, c)
    for z in (0, 8):
        v.flosse(["abc", ".ab"], 13, 3, z, c)
    for y in (0, 1, 2):
        v.set(10, y, 4, "ffb52e", True)
    auge(v, 18, 7)
    return v, dict(swim="tail", scale=.7)


def erzwels():
    r = random.Random(5)
    v = Voxels(34, 15, 13)
    fels = ["4d5a6e", "46536a", "5a687e", "3f4a5e"]
    v.profil([(5, 6, 1.3, .7), (12, 6, 3, 2.4), (20, 6, 4, 4), (27, 6, 3.6, 4.8), (31, 5, 1.8, 3.8)], lambda t, y, z, x, Y, Z: "b9c4d4" if y < -.6 else fels[r.randrange(4)])
    erze = [("ffd24a", "fff0a8"), ("4de0e8", "c4fbff"), ("ff5a4a", "ffb3a3"), ("4ee07c", "c0ffd2"), ("ffb48a", "ffe0c8")]
    for k in range(13):
        x, z = r.randint(9, 27), r.randint(2, 10)
        saeule = [y for y in range(15) if v.voll[x, y, z]]
        if saeule and saeule[-1] > 5:
            dunkel, hell = erze[k % 5]
            v.set(x, saeule[-1], z, dunkel, True)
            v.set(x + 1, saeule[-1], z, hell, True, True)
            v.set(x, saeule[-1] + 1, z, hell, True)
    c = {"a": "8fb4dd", "b": "5f83b0", "c": "3f5a80"}
    v.flosse(["a....", "abb..", ".bbc.", "..bcc", ".bbbc", "abbb.", "aab.."], 1, 3, 6, c)
    v.flosse(["..ab.", ".abbc", "abbcc"], 13, 10, 6, c)
    v.flosse(["cbbbbbbb", ".ababab."], 9, 1, 6, c)
    for s in (-1, 1):
        for i in range(8):
            v.set(31 + min(i, 2), 4 - i * .35, 6 + s * (3 + i * .5), mix("3f4a5e", "a9c6e8", i / 7))
            if i < 5:
                v.set(20 - i, 3, 6 + s * (4.5 + i * .4), c["cbaaa"[i]])
    for z in (1, 11):
        v.set(28, 7, z, "ffd24a", True)
        v.set(28, 7, z + (1 if z == 1 else -1), "ffd24a", True)
    return v, dict(swim="tail", scale=.78)


def zitterrochen():
    v = Voxels(34, 9, 33)
    for x in range(10, 32):
        for z in range(33):
            d = abs(z - 16)
            breite = 15.5 * math.sin(math.pi * min(1, max(0, (x - 9) / 22.5))) ** .8
            if d <= breite:
                dick = 2.4 * (1 - d / 16) ** 1.2 * math.sin(math.pi * min(1, (x - 8) / 25)) + .4
                for y in range(9):
                    if abs(y - 4) <= dick:
                        v.set(x, y, z, "fff4c8" if y < 4 else mix("e8b321", "8a5a10", d / 15.5 * .8))
    for x in range(1, 12):
        v.set(x, 4, 16, "8a5a10")
        v.set(x, 5 if x > 6 else 4, 16, "a8721a")
    for x in (1, 2):
        v.set(x, 5, 16, "bff6ff", True)
        v.set(x, 3, 16, "bff6ff", True)

    def oben(x, z, farbe):
        s = [y for y in range(9) if v.voll[x, y, z]]
        if s:
            v.set(x, s[-1], z, farbe, True)
    for s in (-1, 1):
        for i, x in enumerate((24, 22, 24, 21, 23, 20, 21, 19, 20, 18, 19)):
            oben(x, 16 + s * (3 + i), "8af2ff")
            oben(x - 1, 16 + s * (3 + i), "e6fdff")
        oben(28, 16 + s * 3, SCHWARZ)
        v.set(28, 7, 16 + s * 3, "8af2ff", True)
    return v, dict(swim="flap", scale=.62)


def schattenaal():
    v = Voxels(44, 13, 5)
    for x in range(2, 42):
        t = x / 41
        my = 5.5 + math.sin(x * .33) * 1.2
        h = .6 + 2 * min(1, t * 1.6) * (1 if x < 38 else 1 - (x - 38) * .12)
        for y in range(13):
            for z in range(5):
                if ((y - my) / (h + .2)) ** 2 + ((z - 2) / (h * .72 + .3)) ** 2 <= 1:
                    v.set(x, y, z, mix("2a1b4a", "14101f", (y - my) / 3) if y >= my - 1 else "5a3f8c")
        for i in range(1, 3 if x % 3 else 4):
            if 6 < x < 34:
                v.set(x, my + h + i, 2, mix("6a3fc0", "b98bff", i / 3))
        if x % 5 == 2 and 6 < x < 36:
            v.seiten(x, round(my), 0, "c79bff", True)
    for y in (7, 8):
        v.seiten(38, y - 1, 0, "f2e6ff" if y == 8 else "d23cff", True)
    for x in (39, 40, 41):
        v.set(x, 4, 2, "f2e6ff" if x % 2 else "14101f")
    return v, dict(swim="tail", scale=.75, wave=2.2)


def fruchtsegler():
    v = Voxels(22, 29, 5)
    f = farbverlauf("d9243f", "f2465a", "ff9a8a")
    v.profil([(5, 14, 1.2, .5), (8, 14, 5, 1.2), (13, 14, 7, 1.6), (17, 14, 4.5, 1.3), (20, 14, 1.4, .8)],
             lambda t, y, z, x, Y, Z: "ffe9a0" if (x * 2 + Y * 3) % 11 == 0 and x < 17 else "a8152f" if x in (9, 10, 15) else f(y))
    c = {"a": "b8f07a", "b": "6cc24a", "c": "3c8a35"}
    v.flosse(["ab......", ".ab.....", ".abb....", "..abb...", "..abbc..", "...abbc.", "...abbcc"], 6, 21, 2, c)
    v.flosse(["...abbcc", "...abbc.", "..abbc..", "..abb...", ".abb....", ".ab.....", "ab......"], 6, 1, 2, c)
    v.flosse(["ab..", "abb.", ".bbc", ".bbc", ".bbc", "abb.", "ab.."], 2, 11, 2, c)
    v.flosse(["c", "b", "b", "a", "a"], 14, 4, 1, c)
    v.flosse(["c", "b", "b", "a", "a"], 14, 4, 3, c)
    auge(v, 18, 15)
    return v, dict(swim="tail", scale=.66)


def uhrwerkskrabbe():
    v = Voxels(21, 17, 31)
    v.ei((9, 7, 15), (7, 4.2, 9), lambda x, y, z: "8c3a22" if y < -.3 else mix("d9623a", "f29a5c", y))

    def oben(x, z, farbe, glut=False, h=0):
        s = [y for y in range(17) if v.voll[x, y, z]]
        if s:
            v.set(x, s[-1] + h, z, farbe, glut)
    # Ein Zahnrad auf dem Panzer.
    for x in range(21):
        for z in range(31):
            d = math.hypot(x - 8, z - 15)
            a = math.atan2(z - 15, x - 8)
            if 1.6 < d < 4.2 or 4.2 <= d < 5.4 and math.cos(a * 8) > .2:
                oben(x, z, "f7cf5c" if d < 3 or d > 4.2 else "c9922c", False, 1)
            elif d <= 1.6:
                oben(x, z, "ffefb0", True, 1)
    for s in (-1, 1):
        for k, x in enumerate((3, 7, 11)):
            for i in range(6):
                v.set(x, 6 - abs(i - 1.5) * 1.2 + 1, 15 + s * (9 + i * .9), "b84a2c" if i % 2 else "e07a48")
        for i in range(4):
            v.set(14 + i, 6, 15 + s * (6 + i), "b84a2c")
        for x in range(16, 21):
            for y in range(4, 10):
                if abs(x - 17.5) + abs(y - 6.5) < 4 and not (x > 18 and y in (6, 7)):
                    for z in (9, 10):
                        v.set(x, y, 15 + s * z, "f7cf5c" if y > 7 else "e0733e")
        for y in (10, 11, 12):
            v.set(14, y, 15 + s * 3, "b84a2c" if y < 12 else SCHWARZ)
        v.set(15, 12, 15 + s * 3, WEISS)
    return v, dict(swim="walk", scale=.62)


def sparseepferd():
    v = Voxels(17, 30, 7)
    f = lambda y: mix("ff9ec4", "ffe08a", y)
    pfad = [(8, 23, 2.4), (7.4, 21, 2.2), (6.6, 19, 2.3), (6.4, 17, 2.7), (6.8, 15, 2.9), (7.4, 13, 2.6), (7.8, 11, 2.1), (7.6, 9, 1.7), (7, 7, 1.4),
            (6.6, 5, 1.2), (7, 3, 1), (8.2, 2, .9), (9.6, 2.4, .8), (10, 4, .7), (9, 4.6, .6)]
    for (x0, y0, r0), (x1, y1, r1) in zip(pfad, pfad[1:]):
        for k in range(5):
            t = k / 5
            x, y, r = x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, r0 + (r1 - r0) * t
            for i in range(17):
                for j in range(30):
                    for z in range(7):
                        if (i - x) ** 2 + (j - y) ** 2 + ((z - 3) * 1.15) ** 2 <= r * r:
                            v.set(i, j, z, mix("e0668f", f(j / 28), .35) if j % 3 == 0 else "fff2cf" if i > x + r * .45 and j < 20 else f(j / 28))
    for x in range(9, 15):
        for y in (22, 23):
            v.set(x, y, 3, "ff8fb8")
    v.set(15, 22, 3, "ffd98a")
    v.set(15, 23, 3, "ffd98a")
    # Krone aus Münzgold.
    for x, y in ((6, 26), (7, 26), (8, 26), (9, 26), (6, 27), (8, 27), (9, 27), (7, 28), (9, 28)):
        v.set(x, y, 3, "ffd24a", y > 26)
    v.flosse(["ab.", "abb", "abb", "ab."], 1, 14, 3, {"a": "fff6d8", "b": "ffc3da"})
    auge(v, 9, 23)
    return v, dict(swim="hover", scale=.72)


def glueckskroete():
    v = Voxels(31, 13, 27)
    klee = lambda x, z: (abs(x) - .42) ** 2 + (abs(z) - .34) ** 2 < .06

    def panzer(x, y, z):
        if y < -.1:
            return "f3e2a4"
        if x * x + z * z > .78:
            return "2f7a4a"
        return "ffe27a" if klee(x, z) and abs(x) > .12 and abs(z) > .08 else "3f9e5c" if (int(x * 9) + int(z * 9)) % 2 else "4bb36b"
    v.ei((14, 6, 13), (9.5, 4.6, 8.5), panzer)
    for x in range(30):
        for y in range(3):
            for z in range(27):
                v.voll[x, y, z] = False
    v.ei((25, 6, 13), (3.4, 2.6, 2.6), lambda x, y, z: "8fd36a" if y > -.2 else "d8f0a8")
    for s in (-1, 1):
        for i in range(10):
            for j in range(4 - i // 4):
                v.set(20 - i * .7 - j, 5, 13 + s * (6 + i * .75), "8fd36a" if (i + j) % 3 else "5fae4e")
        for i in range(5):
            for j in range(3):
                v.set(6 - i * .6 - j, 5, 13 + s * (5 + i * .9), "8fd36a" if (i + j) % 2 else "5fae4e")
        v.set(26, 7, 13 + s * 2, SCHWARZ)
        v.set(26, 7, 13 + s * 3, SCHWARZ)
        v.set(26, 8, 13 + s * 2, WEISS)
    v.set(4, 5, 13, "8fd36a")
    v.set(3, 5, 13, "5fae4e")
    return v, dict(swim="flap", scale=.75)


def himmelsmanta():
    r = random.Random(11)
    v = Voxels(40, 11, 57)
    for x in range(4, 38):
        for z in range(57):
            d = abs(z - 28) / 28
            vorn = 34 - 15 * d ** 1.35
            hinten = 12 + 7 * d ** .7 - 2 * math.sin(d * math.pi)
            if hinten <= x <= vorn:
                dick = 3 * (1 - d) ** 1.4 + .3
                for y in range(11):
                    if abs(y - 5) <= dick:
                        if y < 5 or y == 5 and d > .86:
                            farbe = "eaf6ff"
                        else:
                            farbe = mix("2a63c9", "7fd0ff", d ** 1.5)
                            if x > vorn - 2.2:
                                farbe = "bfeaff"
                        v.set(x, y, z, farbe)
    for x in range(1, 14):
        v.set(x, 5, 28, "2a63c9")
    for s in (-1, 1):
        for i in range(5):
            for y in (4, 5):
                v.set(33 + i, y, 28 + s * (5 - i * .3), "2a63c9" if y == 5 else "eaf6ff")
        v.set(31, 6, 28 + s * 5, SCHWARZ)
        v.set(31, 7, 28 + s * 5, WEISS)
        # Wolken auf dem Rücken.
        for x0, z0, n in ((24, 5, 4), (20, 11, 5), (25, 14, 3), (19, 19, 3)):
            for i in range(-n // 2, n // 2 + 1):
                for j in (0, 1):
                    x, z = x0 + j, 28 + s * (z0 + i)
                    oben = [y for y in range(11) if v.voll[x, y, z]]
                    if oben and (j == 0 or abs(i) < n / 2 - .5):
                        v.set(x, oben[-1], z, WEISS)
    for _ in range(26):
        x, z = r.randint(13, 30), r.randint(4, 52)
        oben = [y for y in range(11) if v.voll[x, y, z]]
        if oben and oben[-1] >= 5:
            v.set(x, oben[-1], z, "fff6c0", True)
    return v, dict(swim="flap", scale=.8)


def sternenwal():
    r = random.Random(21)
    v = Voxels(56, 25, 27)

    def haut(t, y, z, x, Y, Z):
        if y < -.35:
            return "8d9be8" if Z % 3 == 0 and x > 26 else "c3ccff"
        nebel = math.sin(x * .27 + Z * .3) + math.sin(x * .13 - Y * .5)
        return mix(mix("1a1550", "2d2a86", y), "7a3fb8", (nebel - .6) * .5)
    v.profil([(8, 11, 1.2, 1), (16, 11, 3.2, 3), (26, 11, 6.4, 6), (38, 11, 7.6, 7.4), (47, 11, 6.4, 6.6), (53, 11, 3.4, 4)], haut)
    for x in range(1, 11):
        for z in range(27):
            d = abs(z - 13)
            if d <= 9 and 1 + d * .35 - (1.6 if d < 2 else 0) <= x <= 9 - d * .35 + .2:
                v.set(x, 11, z, mix("2d2a86", "9a7bff", d / 9))
                if d < 5:
                    v.set(x, 12, z, "2d2a86")
    v.flosse(["ab..", "abb.", "abbb"], 20, 16, 13, {"a": "7a5be0", "b": "2d2a86"})
    for s in (-1, 1):
        for i in range(8):
            for j in range(6 - i // 2):
                v.set(40 - j - i * .9, 6 - i * .45, 13 + s * (6 + i * .85), mix("2d2a86", "9a7bff", i / 8))
        v.set(47, 9, 13 + s * 7, SCHWARZ)
        v.set(48, 9, 13 + s * 6, SCHWARZ)
        v.set(47, 10, 13 + s * 7, WEISS)
    aussen = [(x, y, z) for x in range(12, 52) for y in range(8, 25) for z in range(27) if v.voll[x, y, z]
              and (y == 24 or not v.voll[x, y + 1, z] or not v.voll[x, y, max(0, z - 1)] or not v.voll[x, y, min(26, z + 1)])]
    for p in r.sample(aussen, 90):
        v.set(*p, r.choice(["fff7cf", "ffffff", "a8e4ff", "ffd0f2"]), True)
    # Ein Sternbild auf jeder Seite.
    for x, y in ((22, 12), (25, 14), (29, 13), (33, 15), (37, 14), (41, 16), (37, 11), (33, 11)):
        v.seiten(x, y, 0, "fff2a0", True)
    return v, dict(swim="whale", scale=1.0)


FISCHE = dict(aehrling=aehrling, kieselbeisser=kieselbeisser, laternenfisch=laternenfisch, federflosser=federflosser, wunschkarpfen=wunschkarpfen,
              lapisbarsch=lapisbarsch, greifkrake=greifkrake, herzqualle=herzqualle, honigkarpfen=honigkarpfen,
              erzwels=erzwels, zitterrochen=zitterrochen, schattenaal=schattenaal, fruchtsegler=fruchtsegler,
              uhrwerkskrabbe=uhrwerkskrabbe, sparseepferd=sparseepferd, glueckskroete=glueckskroete,
              himmelsmanta=himmelsmanta, sternenwal=sternenwal)
VON_OBEN = {"zitterrochen", "glueckskroete", "himmelsmanta", "uhrwerkskrabbe"}


# ---------------------------------------------------------------- Korallen

def ast(v, r, p, richtung, laenge, dicke, farben, tiefe, spitze):
    x, y, z = p
    for i in range(int(laenge)):
        t = i / laenge
        for a in range(-1, 2):
            for b in range(-1, 2):
                if a * a + b * b <= dicke:
                    v.set(x + a, y, z + b, mix(farben[0], farben[1], min(1, y / 20)))
        x, y, z = x + richtung[0], y + richtung[1], z + richtung[2]
        richtung = (richtung[0] * .93, richtung[1], richtung[2] * .93)
        if tiefe and i > 2 and r.random() < .3:
            w = r.random() * math.tau
            ast(v, r, (x, y, z), (math.cos(w) * .8, .6, math.sin(w) * .8), laenge * (1 - t) * .7 + 2, dicke * .5, farben, tiefe - 1, spitze)
    v.set(x, y, z, spitze, True)


def koralle_blau():
    v, r = Voxels(19, 22, 19), random.Random(2)
    for _ in range(11):
        w, d = r.random() * math.tau, r.random() * 6
        x, z, h = int(9 + math.cos(w) * d), int(9 + math.sin(w) * d), r.randint(6, 19) - int(d)
        for y in range(h):
            for a, b in ((0, 0), (1, 0), (0, 1), (-1, 0), (0, -1), (1, 1), (-1, -1), (1, -1), (-1, 1)):
                if y >= h - 2 and (a, b) == (0, 0):
                    v.set(x, y, z, "123a8c") if y < h - 1 else None
                else:
                    v.set(x + a, y, z + b, "bfe6ff" if y == h - 1 else mix("1d56c4", "4fa3ff", y / 16 - (.15 if a + b else 0)), y == h - 1)
    return v


def koralle_rosa():
    v = Voxels(23, 14, 23)

    def furche(x, y, z):
        return "ffd0e4" if math.sin(x * 9 + math.sin(z * 6) * 2.2 + y * 3) + math.sin(z * 8 + math.sin(y * 5 + x * 4) * 2) > .25 else "d6548f"
    v.ei((11, 1, 11), (10.5, 11.5, 10.5), furche)
    return v


def koralle_lila():
    v, r = Voxels(21, 19, 21), random.Random(6)
    for y, d, n in ((3, 6.5, 9), (7, 4.8, 7), (11, 3, 5), (14, 0, 1)):
        for k in range(n):
            w = k * math.tau / n + y
            c = (10 + math.cos(w) * d, y + r.random() * 1.5, 10 + math.sin(w) * d)
            g = 2.3 + r.random() * 1.1
            v.ei(c, (g, g, g), lambda x, y, z: "f0d6ff" if x + y * 1.4 > .95 else mix("8a37cf", "c67bff", (y + 1) / 2))
    for x, y, z in list(zip(*v.voll.nonzero()))[::47]:
        if y > 8:
            v.set(x, y, z, "f7e6ff", True)
    return v


def koralle_rot():
    v, r = Voxels(25, 24, 25), random.Random(9)
    for k in range(6):
        w = k * math.tau / 6 + .3
        ast(v, r, (12 + math.cos(w) * 2, 0, 12 + math.sin(w) * 2), (math.cos(w) * .75, .9, math.sin(w) * .75), 12 + r.randint(0, 5), .5, ("b3202c", "ff6a4a"), 2, "ffd08a")
    return v


def koralle_gelb():
    v = Voxels(25, 23, 11)
    # Ein Fächer mit feinem Netz.
    for x in range(25):
        for y in range(23):
            d, w = math.hypot(x - 12, y + 1), math.atan2(x - 12, y + 1)
            if d <= 21.5 - 2 * abs(math.sin(w * 6)) and abs(w) < 1.05 and (int(d) % 3 == 0 or abs(math.sin(w * 13)) > .72 or d < 6):
                z = 5 + math.sin(x * .35) * 1.6
                v.set(x, y, z, mix("d98f12", "ffe15a", d / 21), d > 19)
                if d < 9:
                    v.set(x, y, z + 1, "c47f10")
    v.ei((12, 0, 5), (4, 2.5, 4), "a86a10")
    return v


KORALLEN = dict(blue=koralle_blau, pink=koralle_rosa, purple=koralle_lila, red=koralle_rot, yellow=koralle_gelb)
