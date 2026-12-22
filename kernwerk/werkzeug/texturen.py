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
    w = rausch(41, 2, 14, 1.0)
    phase = (Y * 22 + (w - 0.5) * 5 + np.sin(X * 2 * np.pi * 2 + w * 3) * 0.35) * 2 * np.pi
    rippe = norm(np.sin(phase) + 0.35 * np.sin(phase * 2 + 0.8)); korn = rausch(42, 160, 512, -0.5); f = rausch(43, 5, 60, 0.9)
    staerke = kontrast(f, 0.25, 0.7)
    h = rippe * 0.5 * (0.35 + staerke) + w * 0.5 + korn * 0.06
    c = farbe(norm(rippe * 0.35 * staerke + f * 0.5 + w * 0.3), (0, '#b87a3c'), (0.4, '#d39a55'), (0.75, '#e8b871'), (1, '#f7d79c'))
    speichere('sand', licht(c, h, 0.55) + (korn[..., None] - 0.5) * 34, h, 5)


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
    c = 232 + (g - 0.5) * 34 + (f - 0.5) * 10 - schmutz * 34 - np.clip(nah * 2, 0, 1) * 44 - fugen * 70 + niete * 14 - kr * 40
    c = np.stack([c, c - schmutz * 5, c - schmutz * 12], -1)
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


def rauschbild():
    """Drei Lagen Rauschen für Wolken, Rauch und große Farbflecken."""
    a = np.stack([rausch(181, 2, 200, 0.8), rausch(182, 4, 120, 0.7), rausch(183, 2, 14, 0.6)], -1)
    Image.fromarray((a * 255).astype(np.uint8)).resize((512, 512)).save(ZIEL / 'rauschen.webp', quality=88, method=5)


STOFFE = [wellen, lava, rauschbild, schnee, eis, basalt, asche, sand, geroell, salz, rosa, fels, sandstein, kies, beton, metall]
if __name__ == '__main__':
    for s in STOFFE:
        if len(sys.argv) < 2 or s.__name__ in sys.argv[1:]:
            s()
            print(s.__name__)
