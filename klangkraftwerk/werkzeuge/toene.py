"""Erzeugt die Töne der Mod. Aufruf: python3 toene.py zielordner (assets/klangkraftwerk/sounds)"""
import subprocess, sys, os, numpy as np
R = 44100; ziel = sys.argv[1]; os.makedirs(ziel, exist_ok=True); rng = np.random.default_rng(7)
def t(s): return np.arange(int(R * s)) / R
def hall(x, laenge=1.6, anteil=.28, dumpf=.35):
    """Weicher Hall: abklingendes, gedämpftes Rauschen, per FFT gefaltet."""
    n = int(R * laenge); r = rng.standard_normal(n) * np.exp(-np.arange(n) / R * 5.5 / laenge)
    y = np.zeros(n); a = 0
    for i, v in enumerate(r): a += dumpf * (v - a); y[i] = a
    y /= np.sqrt((y ** 2).sum()); m = len(x) + n; k = 1 << (m - 1).bit_length()
    w = np.fft.irfft(np.fft.rfft(x, k) * np.fft.rfft(y, k), k)[:len(x)]
    return x * (1 - anteil) + w * anteil
def ende(x, s=.25):
    n = int(R * s); x[-n:] *= np.cos(np.linspace(0, np.pi / 2, n)) ** 2; return x
def speichern(name, x, spitze=.5):
    x = ende(x / np.abs(x).max() * spitze); p = (x * 32767).astype('<i2').tobytes()
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(R), '-ac', '1', '-i', '-', '-c:a', 'libvorbis', '-q:a', '4', '-map_metadata', '-1', f'{ziel}/{name}.ogg'], input=p, check=True)
FIS = 440 * 2 ** (-3 / 12)  # Fis4, Mitte des Tonvorrats C bis H
def teile(z, f, liste, an=.004):
    return sum(a * np.sin(2 * np.pi * f * v * z + p) * np.exp(-z / d) for p, (v, a, d) in enumerate(liste)) * (1 - np.exp(-z / an))
z = t(2.4); f = FIS * 2
speichern('chime', hall(teile(z, f, [(1, 1, .7), (1.003, .5, .9), (2.001, .28, .35), (2.76, .12, .16), (4.07, .07, .09), (5.4, .04, .05)])))
z = t(3.2); f = FIS / 2
speichern('bass', hall(teile(z, f, [(1, 1, 1.1), (1.004, .5, 1.2), (2, .35, .7), (3, .12, .4)], .05), anteil=.2))
z = t(4.4); x = np.zeros_like(z); f = FIS
for v in (.994, 1, 1.006):
    ph = 2 * np.pi * f * v * z + .02 * np.sin(2 * np.pi * 4.6 * z + v * 90) * 6
    for k in range(1, 9):
        fk = f * k; form = np.exp(-((fk - 500) / 260) ** 2) + .5 * np.exp(-((fk - 1000) / 220) ** 2) + .15 * np.exp(-((fk - 2500) / 400) ** 2) + .06
        x += form / k ** .5 * np.sin(k * ph + k * v * 7)
speichern('choir', hall(x * np.minimum(1, z / .9) ** 2 * np.minimum(1, (4.4 - z) / 1.8), anteil=.4))
z = t(1.6); f = FIS * 4
speichern('sparkle', hall(teile(z, f, [(1, 1, .28), (2.01, .3, .12), (3.02, .12, .06)], .002), anteil=.42))
z = t(4); f = 98
speichern('gong', hall(teile(z, f, [(1, 1, 1.6), (1.48, .6, 1.2), (2.02, .7, 1.1), (2.74, .45, .8), (3.76, .3, .5), (5.2, .2, .3), (7.1, .12, .15)], .006), 2.2, .3), .6)
