"""Erzeugt alle Texturen für Kernwerk 3D, nahtlos kachelbar, je Stoff zwei Bilder:
name.webp (Farbe) und name-n.webp (Rot und Grün: Neigung, Blau: Höhe).
Aufruf: python3 werkzeug/texturen.py [name ...]"""
import sys
from pathlib import Path
import numpy as np
from PIL import Image
from scipy.ndimage import gaussian_filter, map_coordinates
from scipy.spatial import cKDTree

N = 1024
ZIEL = Path(__file__).resolve().parent.parent / 'src' / 'texturen'
Y, X = np.mgrid[0:N, 0:N].astype(np.float32) / N


def norm(a):
    return (a - a.min()) / (a.max() - a.min() + 1e-9)


def rausch(start, grob, fein=512, steil=1.0, dehnung=(1, 1)):
    """Rauschen aus dem Frequenzraum: grob ist die kleinste, fein die größte Zahl von Wellen je Kachel."""
    r = np.random.default_rng(start)
    fy, fx = np.fft.fftfreq(N) * N * dehnung[1], np.fft.fftfreq(N) * N * dehnung[0]
    f = np.hypot(*np.meshgrid(fy, fx, indexing='ij'))
    amp = np.where((f >= grob) & (f <= fein), 1 / np.maximum(f, 1) ** (1 + steil), 0)
    return norm(np.fft.ifft2(np.fft.fft2(r.standard_normal((N, N))) * amp).real).astype(np.float32)


def kontrast(a, unten, oben):
    t = np.clip((a - unten) / (oben - unten), 0, 1)
    return t * t * (3 - 2 * t)


def zellen(start, anzahl, verzerrt=0.0, k=2):
    """Abstände zu den nächsten Punkten und die Nummer des nächsten, über die Ränder hinweg."""
    r = np.random.default_rng(start)
    seite = int(round(anzahl ** 0.5))
    g = (np.stack(np.meshgrid(np.arange(seite), np.arange(seite)), -1).reshape(-1, 2) + r.random((seite * seite, 2)) * 0.9 + 0.05) / seite
    alle = np.concatenate([g + (i, j) for i in (-1, 0, 1) for j in (-1, 0, 1)])
    u, v = X, Y
    if verzerrt:
        u, v = X + (rausch(start + 1, 3, 60) - 0.5) * verzerrt, Y + (rausch(start + 2, 3, 60) - 0.5) * verzerrt
    d, n = cKDTree(alle).query(np.stack([u, v], -1).reshape(-1, 2), k=k, workers=-1)
    return (d.reshape(N, N, k) * seite).astype(np.float32), n[:, 0].reshape(N, N) % len(g), len(g)


def je_zelle(n, zahl, start):
    return np.random.default_rng(start).random(zahl).astype(np.float32)[n]


def farbe(h, *stufen):
    """Farbverlauf: (Wert, '#rrggbb') aufsteigend."""
    w = [s[0] for s in stufen]
    c = np.array([[int(s[1][i:i + 2], 16) for i in (1, 3, 5)] for s in stufen], np.float32)
    return np.stack([np.interp(h, w, c[:, i]) for i in range(3)], -1).astype(np.float32)


def misch(a, b, t):
    return a + (b - a) * t[..., None]


def licht(c, h, staerke):
    """Vertiefungen etwas dunkler: Schatten, die eine Normalenkarte allein nicht zeigt."""
    tief = h - gaussian_filter(h, 9, mode='wrap')
    return c * (1 + np.clip(tief * staerke, -0.45, 0.3))[..., None]


def speichere(name, c, h, tiefe, q=84):
    h = h.astype(np.float32)
    dx = (np.roll(h, -1, 1) - np.roll(h, 1, 1)) * tiefe * N / 256
    dy = (np.roll(h, -1, 0) - np.roll(h, 1, 0)) * tiefe * N / 256
    l = np.sqrt(dx * dx + dy * dy + 1)
    n = np.stack([-dx / l * 0.5 + 0.5, -dy / l * 0.5 + 0.5, norm(h)], -1)
    ZIEL.mkdir(parents=True, exist_ok=True)
    Image.fromarray(np.clip(c, 0, 255).astype(np.uint8)).save(ZIEL / f'{name}.webp', quality=q, method=5)
    Image.fromarray((n * 255).astype(np.uint8)).save(ZIEL / f'{name}-n.webp', quality=74, method=5)


def schnee():
    wehen = rausch(1, 2, 24, 1.2, (1, 2.6)); fein = rausch(2, 24, 512, 0.2); korn = rausch(3, 120, 512, -0.4)
    kruste = kontrast(rausch(4, 4, 90, 0.9), 0.5, 0.62)
    h = wehen * 1.1 + fein * 0.16 + kruste * 0.14 + korn * 0.05
    c = farbe(norm(wehen * 0.8 + fein * 0.3), (0, '#b9d0e0'), (0.45, '#dbe8f0'), (0.75, '#f0f6fa'), (1, '#ffffff'))
    speichere('schnee', licht(c, h, 0.7) + (korn[..., None] - 0.5) * 10, h, 5)


def eis():
    d, n, z = zellen(11, 36, 0.22); d2, _, _ = zellen(14, 196, 0.1)
    riss = 1 - kontrast(d[..., 1] - d[..., 0], 0.0, 0.07); haar = 1 - kontrast(d2[..., 1] - d2[..., 0], 0.0, 0.05)
    wolke = rausch(12, 2, 60, 0.9); blase = kontrast(rausch(13, 40, 300, 0.3), 0.66, 0.8)
    h = wolke * 0.5 + je_zelle(n, z, 5) * 0.22 - riss * 0.4 - haar * 0.08
    c = farbe(norm(wolke + je_zelle(n, z, 6) * 0.4), (0, '#4f8fb0'), (0.4, '#7fb3cc'), (0.75, '#a9d0e0'), (1, '#d3ebf3'))
    c = misch(c, farbe(riss * 0 + 1, (0, '#eefaff'), (1, '#e6f6fc')), np.clip(riss * 0.75 + haar * 0.3 + blase * 0.4, 0, 1))
    speichere('eis', licht(c, h, 0.5), h, 3.2)


def basalt():
    d, n, z = zellen(21, 100, 0.12)
    fuge = kontrast(d[..., 1] - d[..., 0], 0.02, 0.2); t = je_zelle(n, z, 22); poren = kontrast(rausch(23, 60, 400, 0.1), 0.62, 0.75); g = rausch(24, 3, 200, 0.7)
    h = fuge * (0.65 + t * 0.4) + g * 0.35 - poren * 0.1
    c = farbe(norm(t * 0.6 + g * 0.8), (0, '#33272c'), (0.4, '#4b3a40'), (0.7, '#5f4a50'), (1, '#7b636a'))
    c = misch(farbe(g, (0, '#1c1418'), (1, '#2a1d20')), c, fuge)
    speichere('basalt', licht(c, h, 0.8), h, 6)


def asche():
    g = rausch(31, 3, 80, 1.0); f = rausch(32, 30, 512, 0.1); d, n, z = zellen(33, 900, 0.03)
    stein = (1 - kontrast(d[..., 0], 0.16, 0.36)) * (je_zelle(n, z, 34) > 0.72)
    h = g * 0.8 + f * 0.25 + stein * 0.35
    c = misch(farbe(norm(g + f * 0.4), (0, '#2c2226'), (0.5, '#43353a'), (1, '#5d4b50')), farbe(je_zelle(n, z, 35), (0, '#5a464c'), (1, '#8d777d')), stein)
    speichere('asche', licht(c, h, 0.8), h, 5)


def sand():
    """Feiner Sand: Windrippen nur in Feldern, dazwischen glatte Wehen."""
    w = rausch(41, 1, 5, 1.2); v = rausch(44, 2, 9, 1.3); f = rausch(43, 2, 9, 1.0); korn = rausch(42, 160, 512, -0.5); g = rausch(45, 8, 120, 0.6)
    lage = Y * 34 + X * 3 + (w - 0.5) * 5 + (v - 0.5) * 2.4; r = lage - np.floor(lage)
    # Flach ansteigend zum Wind, steil im Windschatten.
    rippe = np.where(r < 0.68, r / 0.68, (1 - r) / 0.32); rippe = rippe * rippe * (3 - 2 * rippe)
    da = kontrast(f, 0.25, 0.85)
    h = rippe * 0.18 * da + w * 0.7 + v * 0.35 + g * 0.1 + korn * 0.03
    c = farbe(norm(v * 0.6 + g * 0.35 + rippe * 0.22 * da), (0, '#c08a4c'), (0.4, '#d6a263'), (0.75, '#e6bb7c'), (1, '#f3d49b'))
    speichere('sand', licht(c, h, 0.5) + (korn[..., None] - 0.5) * 22, h, 5)


def geroell():
    g = rausch(51, 4, 80, 0.9); korn = rausch(52, 120, 512, -0.3); c = farbe(g, (0, '#a56a35'), (1, '#cf9450')); h = g * 0.3 + korn * 0.05
    for k, (anzahl, schwelle, hoch) in enumerate([(1600, 0.5, 0.3), (400, 0.62, 0.55), (81, 0.55, 0.8)]):
        d, n, z = zellen(53 + k, anzahl, 0.05); r = 0.2 + je_zelle(n, z, 60 + k) * 0.22
        s = (1 - kontrast(d[..., 0], r * 0.55, r)) * (je_zelle(n, z, 70 + k) > schwelle)
        c = misch(c, farbe(np.clip(je_zelle(n, z, 80 + k) + (g - 0.5) * 0.5, 0, 1), (0, '#7a4a32'), (0.5, '#a4623a'), (1, '#c98f63')), kontrast(s, 0.1, 0.5)); h = np.maximum(h, s * hoch * 0.8 + g * 0.15)
    speichere('geroell', licht(c, h, 0.9) + (korn[..., None] - 0.5) * 18, h, 5)


def salz():
    d, n, z = zellen(61, 64, 0.06); rand = d[..., 1] - d[..., 0]
    grat = np.exp(-(rand / 0.075) ** 2); krume = rausch(62, 40, 512, 0.0); g = rausch(63, 3, 70, 0.9); t = je_zelle(n, z, 64)
    h = grat * (0.5 + krume * 0.6) + g * 0.2 + krume * 0.1 - kontrast(rand, 0.1, 0.6) * 0.08
    c = farbe(norm(t * 0.5 + g * 0.8), (0, '#d9bcc0'), (0.5, '#ead6d6'), (1, '#f6ebe8'))
    c = misch(c, farbe(krume, (0, '#f3e8e6'), (1, '#ffffff')), np.clip(grat * 1.1, 0, 1))
    speichere('salz', licht(c, h, 0.6), h, 5)


def rosa():
    g = rausch(71, 2, 50, 1.0); k = rausch(72, 50, 512, 0.0); d, _, _ = zellen(73, 400, 0.12)
    kristall = 1 - kontrast(d[..., 0], 0.05, 0.6); fleck = kontrast(g, 0.42, 0.62)
    h = g * 0.4 + kristall * 0.3 * (1 - fleck * 0.5) + k * 0.14
    c = misch(farbe(k, (0, '#d79aaa'), (1, '#efc4cb')), farbe(k, (0, '#efdcd9'), (1, '#fffaf7')), fleck)
    speichere('rosa', licht(c, h, 0.7), h, 4)


def fels():
    g = rausch(81, 2, 200, 0.75); d, n, z = zellen(82, 49, 0.35); d2, n2, z2 = zellen(85, 300, 0.2)
    riss = 1 - kontrast(d[..., 1] - d[..., 0], 0.0, 0.1); t = je_zelle(n, z, 83); t2 = je_zelle(n2, z2, 86); f = rausch(84, 50, 512, 0.1)
    schraeg = norm(t * 0.7 + t2 * 0.35 + g * 0.9)
    h = schraeg - riss * 0.35 + f * 0.1
    # Grau: Die Farbe des Planeten kommt im Spiel dazu.
    c = misch(farbe(schraeg, (0, '#5d5d62'), (0.5, '#8f8e93'), (1, '#c9c8ca')), farbe(riss * 0, (0, '#39393f'), (1, '#39393f')), riss * 0.7)
    speichere('fels', licht(c, h, 0.7) + (f[..., None] - 0.5) * 26, h, 6)


def sandstein():
    w = rausch(91, 2, 12, 1.1); f = rausch(92, 30, 512, 0.1); lage = Y * 9 + (w - 0.5) * 0.9
    schicht = np.random.default_rng(93).random(64).astype(np.float32); i = np.floor(lage).astype(int) % 9; r = lage - np.floor(lage)
    kante = kontrast(r, 0, 0.12) * (1 - kontrast(r, 0.86, 1)); band = norm(np.sin(lage * 2 * np.pi * 3 + w * 2)) * 0.25
    h = schicht[i] * 0.5 * kante + kante * 0.4 + f * 0.14 + rausch(94, 4, 80, 0.8) * 0.3
    c = farbe(np.clip(schicht[i] * 0.8 + band, 0, 1), (0, '#8a4f33'), (0.35, '#a9683f'), (0.7, '#c98a57'), (1, '#e2b07a'))
    speichere('sandstein', licht(c, h, 0.7) + (f[..., None] - 0.5) * 30, h, 5)


def kies():
    h = rausch(101, 3, 60, 0.9) * 0.3; c = farbe(h, (0, '#5b5a5f'), (0.3, '#77757a'))
    for k, (anzahl, hoch) in enumerate([(2500, 0.35), (784, 0.6)]):
        d, n, z = zellen(102 + k, anzahl, 0.04); r = 0.34 + je_zelle(n, z, 110 + k) * 0.16
        s = (1 - kontrast(d[..., 0], r * 0.4, r)) * (je_zelle(n, z, 120 + k) > (0.15 if k == 0 else 0.6))
        c = misch(c, farbe(je_zelle(n, z, 130 + k), (0, '#66646a'), (0.5, '#8f8c90'), (1, '#bdb9ba')), kontrast(s, 0.05, 0.4)); h = np.maximum(h, s * hoch)
    speichere('kies', licht(c, h, 1.0), h, 5)


def beton():
    g = rausch(141, 2, 60, 0.8); k = rausch(142, 90, 512, -0.2); pore = kontrast(rausch(143, 60, 260, 0.2), 0.74, 0.82); fleck = kontrast(rausch(144, 2, 20, 0.8), 0.55, 0.8)
    d = np.minimum(np.abs((X * 4 + 0.5) % 1 - 0.5), np.abs((Y * 4 + 0.5) % 1 - 0.5)); fuge = 1 - kontrast(d, 0.012, 0.028)
    h = g * 0.12 + k * 0.05 - pore * 0.12 - fuge * 0.4 + 0.5
    c = farbe(norm(g + k * 0.35), (0, '#98958f'), (0.5, '#b0ada6'), (1, '#c8c5bd'))
    c = c * (1 - 0.12 * fleck - 0.35 * pore - 0.5 * fuge)[..., None]
    speichere('beton', c, h, 3)


def metall():
    """Lackiertes Blech: Farbe als Faktor um Weiß, damit jedes Gebäude seinen Ton behält."""
    kr = np.zeros((N, N), np.float32); r = np.random.default_rng(151)
    for _ in range(260):
        x, y, a, l = r.random() * N, r.random() * N, r.normal(0.3, 0.7), r.integers(20, 150)
        t = np.arange(l); kr[(y + np.sin(a) * t).astype(int) % N, (x + np.cos(a) * t).astype(int) % N] = r.random() * 0.8 + 0.2
    kr = gaussian_filter(kr, 0.7, mode='wrap'); g = rausch(152, 2, 80, 0.7); f = rausch(153, 80, 512, -0.2); schmutz = kontrast(rausch(154, 3, 120, 0.6), 0.52, 0.75)
    fugen = np.zeros((N, N), np.float32); niete = np.zeros((N, N), np.float32); e = N // 4
    def linie(x0, y0, x1, y1):
        fugen[y0 % N:(y1 if y1 > y0 else y0 + 4), x0 % N:(x1 if x1 > x0 else x0 + 4)] = 1
    for i, (a, b) in enumerate([(0, 2), (1, 1), (0, 1), (1, 3)]):
        linie(0, i * e, N, i * e)
        for q in (a, b): linie(q * e + (i % 2) * e // 2, i * e, q * e + (i % 2) * e // 2, (i + 1) * e)
        for q in range(0, N, e // 4): niete[(i * e + 14) % N, q % N] = 1
    niete = np.clip(gaussian_filter(niete, 3.2, mode='wrap') * 70, 0, 1)
    nah = gaussian_filter(fugen, 7, mode='wrap')
    h = 0.5 + g * 0.05 - fugen * 0.35 + niete * 0.22 - kr * 0.06
    c = 236 + (g - 0.5) * 14 + (f - 0.5) * 5 - schmutz * 9 - np.clip(nah * 2, 0, 1) * 20 - fugen * 84 + niete * 12 - kr * 16
    c = np.stack([c, c - schmutz * 2, c - schmutz * 5], -1)
    speichere('metall', c, gaussian_filter(h, 0.8, mode='wrap'), 3.2)


def wellen():
    h = rausch(161, 3, 40, 0.9) + 0.35 * rausch(162, 20, 160, 0.6)
    speichere('wellen', farbe(norm(h), (0, '#000000'), (1, '#ffffff')), h, 2.4, 80)
    (ZIEL / 'wellen.webp').unlink()  # gebraucht wird nur die Neigung


def lava():
    # Farbe ist hier das Leuchten: helle Risse zwischen dunklen Schollen.
    d, n, z = zellen(171, 100, 0.2); g = rausch(172, 2, 80, 0.8); f = rausch(173, 20, 300, 0.3)
    riss = np.clip(1.15 - (d[..., 1] - d[..., 0]) * 2.6 - (g - 0.5) * 0.9 + (f - 0.5) * 0.35, 0, 1)
    c = farbe(riss, (0, '#1a0a0a'), (0.3, '#4a120a'), (0.5, '#b02c08'), (0.72, '#ff6a14'), (0.9, '#ffb43c'), (1, '#ffe89a'))
    speichere('lava', c, 1 - riss * 0.9 + f * 0.12, 4)


def moos():
    """Weiche Moospolster mit einzelnen hellen Trieben."""
    d, n, z = zellen(201, 121, 0.16); d2, n2, z2 = zellen(204, 3600, 0.05); g = rausch(202, 2, 40, 1.0); f = rausch(203, 60, 512, -0.1)
    kissen = 1 - kontrast(d[..., 0], 0.0, 0.85); bueschel = 1 - kontrast(d2[..., 0], 0.05, 0.62); t = je_zelle(n, z, 205); t2 = je_zelle(n2, z2, 206)
    h = kissen * 0.8 + bueschel * 0.1 + g * 0.5 + f * 0.05
    c = farbe(norm(kissen * 0.5 + bueschel * 0.2 + t * 0.2 + g * 0.6), (0, '#36493a'), (0.35, '#4f6a48'), (0.65, '#6f8c57'), (0.85, '#8fa668'), (1, '#b3c283'))
    c = misch(c, farbe(t2, (0, '#a8d8a0'), (1, '#d8f0b0')), kontrast(t2, 0.94, 0.96) * bueschel * 0.6)
    speichere('moos', licht(c, h, 0.5) + (f[..., None] - 0.5) * 16, h, 3)


def myzel():
    """Waldboden mit hellen Pilzfäden."""
    g = rausch(211, 3, 80, 0.9); f = rausch(212, 60, 512, -0.1); d, _, _ = zellen(213, 49, 0.3); d2, _, _ = zellen(216, 256, 0.22)
    faden = np.clip((1 - kontrast(d[..., 1] - d[..., 0], 0.0, 0.09)) + 0.7 * (1 - kontrast(d2[..., 1] - d2[..., 0], 0.0, 0.1)) * kontrast(g, 0.4, 0.7), 0, 1)
    h = g * 0.5 + faden * 0.3 + f * 0.12
    c = farbe(norm(g + f * 0.3), (0, '#241c2c'), (0.4, '#3f3140'), (0.7, '#5b4550'), (1, '#7d6060'))
    c = misch(c, farbe(f, (0, '#a9b8a0'), (1, '#e8efd2')), faden * 0.75)
    speichere('myzel', licht(c, h, 0.8), h, 4.5)


def amethyst():
    """Boden aus gebrochenem, violettem Glas: jede Scherbe liegt etwas anders."""
    h = np.zeros((N, N), np.float32); ton = np.zeros((N, N), np.float32); kante = np.ones((N, N), np.float32)
    for k, (anzahl, wucht) in enumerate([(49, 0.6), (225, 0.35)]):
        d, n, z = zellen(221 + k, anzahl, 0.02); s = int(round(anzahl ** 0.5)); r = np.random.default_rng(231 + k)
        a, b = (r.random(z) - 0.5).astype(np.float32)[n], (r.random(z) - 0.5).astype(np.float32)[n]
        # Neigung nur innerhalb der Scherbe, damit die Kachel nahtlos bleibt.
        u, v = np.sin(X * 2 * np.pi * s / 2) * 0.5, np.sin(Y * 2 * np.pi * s / 2) * 0.5
        h += (a * u + b * v + je_zelle(n, z, 241 + k) * 0.5) * wucht; ton += je_zelle(n, z, 251 + k) * wucht
        kante *= kontrast(d[..., 1] - d[..., 0], 0.0, 0.05)
    g = rausch(228, 2, 60, 0.9); f = rausch(229, 60, 512, 0.0)
    c = farbe(norm(ton + g * 0.5), (0, '#4a3a78'), (0.35, '#6f5aa6'), (0.7, '#9d86cf'), (1, '#d2c2f2'))
    c = misch(farbe(g * 0 + 1, (0, '#efe2ff'), (1, '#e2d2ff')), c, 1 - (1 - kante) * 0.75)
    speichere('amethyst', licht(c, h, 0.6) + (f[..., None] - 0.5) * 12, h + f * 0.02, 5)


def geode():
    """Heller Glasstaub mit einzelnen eingewachsenen Kristallspitzen."""
    g = rausch(261, 2, 30, 1.1); f = rausch(262, 30, 400, 0.2); korn = rausch(263, 160, 512, -0.4); d, n, z = zellen(264, 196, 0.02); t = je_zelle(n, z, 265); w = je_zelle(n, z, 266) * 2 * np.pi
    da = (t > 0.86) * (1 - kontrast(d[..., 0], 0.1, 0.2)); innen = np.clip(1 - d[..., 0] / 0.2, 0, 1) * (t > 0.86)
    hx, hy = np.roll(innen, 3, 1) - np.roll(innen, -3, 1), np.roll(innen, 3, 0) - np.roll(innen, -3, 0)
    seite = norm(np.sin(np.round((np.arctan2(hy, hx) + w) / (np.pi / 3)) * 1.7))
    h = g * 0.7 + f * 0.12 + innen * 0.6
    c = farbe(norm(g + f * 0.4), (0, '#7f78b4'), (0.4, '#a49cd0'), (0.75, '#c8c0e8'), (1, '#ebe4fb'))
    c = misch(c, farbe(np.clip(seite * 0.7 + innen * 0.4, 0, 1), (0, '#5a78c0'), (0.5, '#93c4ea'), (1, '#ecfaff')), da)
    speichere('geode', licht(c, h, 0.6) + (korn[..., None] - 0.5) * 20, h, 5)


def schiefer():
    """Große, gebrochene Schieferplatten, jede leicht geneigt und fein gemasert."""
    h = np.zeros((N, N), np.float32); ton = np.zeros((N, N), np.float32); bruch = np.zeros((N, N), np.float32); g = rausch(271, 2, 40, 0.9); f = rausch(272, 40, 512, 0.1)
    for k, (anzahl, wucht) in enumerate([(25, 0.8), (144, 0.35)]):
        d, n, z = zellen(273 + k, anzahl, 0.16); r = np.random.default_rng(276 + k); s = int(round(anzahl ** 0.5))
        a, b = (r.random(z) - 0.5).astype(np.float32)[n], (r.random(z) - 0.5).astype(np.float32)[n]
        h += (a * np.sin(X * np.pi * 2 * s / 2) + b * np.sin(Y * np.pi * 2 * s / 2) + je_zelle(n, z, 278 + k)) * 0.5 * wucht; ton += je_zelle(n, z, 280 + k) * wucht
        bruch = np.maximum(bruch, (1 - kontrast(d[..., 1] - d[..., 0], 0.0, 0.05)) * (1 if k == 0 else 0.6))
    maser = norm(rausch(284, 6, 200, 0.5, (0.18, 1)))
    h = h - bruch * 0.3 + maser * 0.1 + g * 0.15 + f * 0.04
    c = farbe(norm(ton * 0.8 + maser * 0.35 + g * 0.5), (0, '#38434c'), (0.4, '#515f6a'), (0.75, '#71808b'), (1, '#99a9b3'))
    c = c * (1 - 0.45 * bruch)[..., None]
    speichere('schiefer', licht(c, h, 0.6) + (f[..., None] - 0.5) * 14, h, 4)


def nasskies():
    """Nasser, dunkler Grund mit rund gewaschenen Steinen und Rostspuren."""
    g = rausch(281, 3, 60, 0.9); f = rausch(282, 80, 512, 0.0); c = farbe(g, (0, '#22292e'), (1, '#3d484f')); h = g * 0.3
    for k, (anzahl, hoch, schwelle) in enumerate([(1225, 0.35, 0.25), (256, 0.7, 0.55)]):
        d, n, z = zellen(283 + k, anzahl, 0.05); r = 0.32 + je_zelle(n, z, 290 + k) * 0.18
        s = np.sqrt(np.clip(1 - (d[..., 0] / r) ** 2, 0, 1)) * (je_zelle(n, z, 293 + k) > schwelle)
        c = misch(c, farbe(je_zelle(n, z, 296 + k), (0, '#3a464d'), (0.5, '#5d6b73'), (0.8, '#85959d'), (1, '#8a6a52')), kontrast(s, 0.05, 0.4)); h = np.maximum(h, s * hoch)
    speichere('nasskies', licht(c, h, 0.9) + (f[..., None] - 0.5) * 12, h, 5)


def platten():
    """Straßen und Dächer einer versunkenen Stadt: Platten mit Leitungen, vieles gerissen, manches verschüttet."""
    r = np.random.default_rng(301); g = rausch(302, 2, 80, 0.8); f = rausch(303, 60, 512, 0.0); q = 8; e = N // q
    nr = np.zeros((N, N), np.int32); fuge = np.zeros((N, N), np.float32); frei = np.ones((q, q), bool); zahl = 0
    for j in range(q):
        for i in range(q):
            if not frei[j, i]: continue
            b = 2 if i + 1 < q and frei[j, i + 1] and r.random() < 0.45 else 1; t = 2 if j + 1 < q and frei[j:j + 2, i:i + b].all() and r.random() < 0.4 else 1
            frei[j:j + t, i:i + b] = False; zahl += 1; y0, y1, x0, x1 = j * e, (j + t) * e, i * e, (i + b) * e
            nr[y0:y1, x0:x1] = zahl
            fuge[y0:y1, x0:x0 + 5] = 1; fuge[y0:y1, x1 - 5:x1] = 1; fuge[y0:y0 + 5, x0:x1] = 1; fuge[y1 - 5:y1, x0:x1] = 1
            if r.random() < 0.5:
                for s in range(20, min(y1 - y0, x1 - x0) - 20, 26): fuge[y0 + s:y0 + s + 3, x0 + 18:x1 - 18] = 0.6
    fuge = gaussian_filter(fuge, 1.4, mode='wrap'); t = r.random(zahl + 1).astype(np.float32)[nr]; d, _, _ = zellen(304, 36, 0.35)
    riss = (1 - kontrast(d[..., 1] - d[..., 0], 0.0, 0.035)) * kontrast(g, 0.35, 0.6); schutt = kontrast(rausch(305, 3, 40, 0.9), 0.52, 0.68)
    h = 0.5 + t * 0.25 - fuge * 0.4 - riss * 0.4; h = h * (1 - schutt) + (0.65 + f * 0.3) * schutt
    c = farbe(norm(t * 0.8 + g * 0.6), (0, '#5b5148'), (0.4, '#7c6f61'), (0.75, '#9c8d7a'), (1, '#c2b299')) * (1 - 0.55 * fuge - 0.5 * riss)[..., None]
    c = misch(c, farbe(f, (0, '#6d5c48'), (1, '#a8926f')), schutt)
    c = misch(c, farbe(g, (0, '#7a3f26'), (1, '#b56a3c')), kontrast(rausch(306, 3, 60, 0.7), 0.6, 0.75) * (1 - schutt) * 0.6)
    speichere('platten', licht(c, h, 0.7) + (f[..., None] - 0.5) * 16, h, 4)


def truemmer():
    """Schutt: eckige Brocken, Splitter und Staub."""
    g = rausch(311, 3, 60, 0.9); f = rausch(312, 80, 512, -0.1); c = farbe(g, (0, '#5e5040'), (1, '#8c7a60')); h = g * 0.25
    for k, (anzahl, hoch, schwelle) in enumerate([(1600, 0.3, 0.35), (324, 0.6, 0.5), (100, 0.9, 0.72)]):
        d, n, z = zellen(313 + k, anzahl, 0.0); w = je_zelle(n, z, 320 + k); innen = d[..., 1] - d[..., 0]
        s = kontrast(innen, 0.12, 0.3) * (je_zelle(n, z, 330 + k) > schwelle)
        c = misch(c, farbe(w, (0, '#6b5f54'), (0.4, '#94877a'), (0.7, '#b8aa97'), (0.85, '#8a4f33'), (1, '#4f7f7a')), kontrast(s, 0.1, 0.5)); h = np.maximum(h, s * hoch * (0.7 + w * 0.4))
    speichere('truemmer', licht(c, h, 1.0) + (f[..., None] - 0.5) * 20, h, 5)


def rauschbild():
    """Drei Lagen Rauschen für Wolken, Rauch und große Farbflecken."""
    a = np.stack([rausch(181, 2, 200, 0.8), rausch(182, 4, 120, 0.7), rausch(183, 2, 14, 0.6)], -1)
    Image.fromarray((a * 255).astype(np.uint8)).resize((512, 512)).save(ZIEL / 'rauschen.webp', quality=88, method=5)


STOFFE = [wellen, lava, rauschbild, schnee, eis, basalt, asche, sand, geroell, salz, rosa, fels, sandstein, kies, beton, metall,
          moos, myzel, amethyst, geode, schiefer, nasskies, platten, truemmer]
if __name__ == '__main__':
    for s in STOFFE:
        if len(sys.argv) < 2 or s.__name__ in sys.argv[1:]:
            s()
            print(s.__name__)
