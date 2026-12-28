"""Rechnet alle Geräusche der Mod aus und schreibt sie als OGG samt sounds.json.

Aufruf: python3 tools/sounds.py (braucht numpy und ffmpeg mit libvorbis)
Alles ist gerechnet, keine fremden Aufnahmen. Mono, weil Minecraft nur Mono im Raum verteilt.
"""
import json
import subprocess
from pathlib import Path

import numpy as np

RATE = 44100
ASSETS = Path(__file__).parent.parent / "src/main/resources/assets/wurmloch"
zufall = np.random.default_rng(7)


def zeit(sekunden):
    return np.arange(int(RATE * sekunden)) / RATE


def rauschen(sekunden, von, bis):
    """Rauschen in einem Frequenzband. Über die Fouriertransformation gebaut, deshalb passt das Ende nahtlos an den Anfang."""
    n = int(RATE * sekunden)
    f = np.fft.rfftfreq(n, 1 / RATE)
    staerke = np.exp(-((np.log(np.maximum(f, 1)) - np.log((von * bis) ** .5)) / (np.log(bis / von) / 2)) ** 2)
    welle = np.fft.irfft(staerke * np.exp(2j * np.pi * zufall.random(len(f))), n)
    return welle / np.abs(welle).max()


def ton(t, frequenz, dauer):
    """Sinus, dessen Frequenz so gerundet ist, dass er in die Schleife passt."""
    return np.sin(2 * np.pi * round(frequenz * dauer) / dauer * t)


def gleiten(t, von, nach, dauer):
    """Ton, der in dauer Sekunden von einer Höhe zur anderen gleitet."""
    f = von * (nach / von) ** np.clip(t / dauer, 0, 1)
    return np.sin(2 * np.pi * np.cumsum(f) / RATE)


def huelle(t, an, ab):
    return np.clip(t / an, 0, 1) * np.exp(-np.maximum(t - an, 0) / ab)


def ab(t, wann):
    """Dieselbe Zeit, aber erst ab wann. Davor negativ und damit durch huelle() still."""
    return t - wann


def glocke(t, wann, frequenz, laenge):
    s = ab(t, wann)
    summe = sum(np.sin(2 * np.pi * frequenz * m * s) * a * np.exp(-np.maximum(s, 0) * m / laenge) for m, a in ((1, 1), (2.76, .4), (5.4, .2)))
    return np.where(s > 0, summe * np.clip(s / .004, 0, 1), 0)


# --- Schleifen ---

def hum_hole():
    d = 6
    t = zeit(d)
    tief = ton(t, 55, d) + .7 * ton(t, 55.5, d) + .35 * ton(t, 110.3, d) + .15 * ton(t, 165, d)
    luft = rauschen(d, 250, 900) * (.5 + .5 * ton(t, .5, d)) + .5 * rauschen(d, 900, 2200) * (.5 - .5 * ton(t, 1 / 3, d))
    return tief * (.8 + .2 * ton(t, .5, d)) * .5 + luft * .45


def hum_power():
    d = 4
    t = zeit(d)
    summe = sum(ton(t, 100 * k, d) / k ** 1.4 for k in (1, 2, 3, 4, 6))
    return summe * (.85 + .15 * ton(t, 3, d)) * .5 + .25 * rauschen(d, 1500, 4000) * (.5 + .5 * ton(t, 6, d)) ** 2 + .2 * ton(t, 50, d)


def hum_factory():
    d = 4
    t = zeit(d)
    takt = t % 1
    stampf = gleiten(takt, 110, 48, .15) * np.clip(takt / .005, 0, 1) * np.exp(-takt / .12) * np.clip((1 - takt) / .02, 0, 1)
    zisch = (t + .5) % 1
    dampf = rauschen(d, 2000, 7000) * np.clip(zisch / .05, 0, 1) * np.exp(-zisch / .14)
    return stampf * .7 + dampf * .22 + .3 * ton(t, 65, d) + .3 * rauschen(d, 90, 350)


def hum_giant():
    d = 8
    t = zeit(d)
    glut = rauschen(d, 40, 160) * (.75 + .25 * ton(t, .375, d)) + .3 * rauschen(d, 300, 1200) * (.5 + .5 * ton(t, .25, d))
    return glut * .8 + .35 * ton(t, 41, d) + .2 * ton(t, 61.6, d) + .06 * (ton(t, 329.6, d) + ton(t, 493.9, d)) * (.5 + .5 * ton(t, .125, d))


# --- Einmalige Geräusche ---

def press():
    t = zeit(.9)
    schlag = gleiten(t, 150, 45, .12) * huelle(t, .003, .1)
    metall = sum(np.sin(2 * np.pi * f * t) for f in (523, 811, 1377)) / 3 * huelle(t, .002, .06)
    luft = rauschen(.9, 1800, 7000) * huelle(ab(t, .16), .03, .16)
    return schlag + .25 * metall + .35 * luft


def collapse():
    t = zeit(2)
    sog = rauschen(2, 300, 2500) * np.clip(t / .5, 0, 1) ** 3 * (t < .5) + .5 * gleiten(t, 90, 420, .5) * np.clip(t / .5, 0, 1) ** 2 * (t < .5)
    s = ab(t, .5)
    knall = gleiten(np.maximum(s, 0), 120, 32, .4) * huelle(s, .004, .4) + .6 * rauschen(2, 60, 600) * huelle(s, .003, .22)
    return .45 * sog + 1.1 * knall


def upgrade():
    t = zeit(2.4)
    wind = rauschen(2.4, 500, 3000) * np.sin(np.pi * np.clip(t / 1, 0, 1)) ** 2
    steigen = gleiten(t, 110, 440, .9) * np.sin(np.pi * np.clip(t / 1, 0, 1))
    return .3 * wind + .3 * steigen + sum(glocke(t, .7 + i * .09, f, .7) for i, f in enumerate((440, 554.4, 659.3, 880))) * .28


def shard():
    t = zeit(1.6)
    return glocke(t, 0, 1318.5, .5) + .6 * glocke(t, .09, 1975.5, .5) + .4 * glocke(t, .2, 2637, .4)


def open_():
    d = 11
    t = zeit(d)
    anlauf = np.clip(t / 4, 0, 1) ** 2 * (t < 4)
    beben = (rauschen(d, 35, 130) + .6 * gleiten(t, 40, 160, 4) + .5 * rauschen(d, 400, 2500) * np.clip((t - 1.5) / 2.5, 0, 1)) * anlauf
    s = ab(t, 4)
    knall = gleiten(np.maximum(s, 0), 140, 28, .8) * huelle(s, .004, .9) + .5 * rauschen(d, 50, 500) * huelle(s, .003, .5)
    # Danach ein heller Akkord, jede Stimme dreifach leicht verstimmt wie ein Chor.
    chor = sum(np.sin(2 * np.pi * f * v * t + i) for i, f in enumerate((110, 220, 277.2, 329.6, 440, 659.3)) for v in (.997, 1, 1.003)) / 18
    klang = chor * np.clip(s / 1.2, 0, 1) * np.clip((d - t) / 4, 0, 1)
    funkeln = sum(glocke(t, 4.4 + i * .28, f, .8) for i, f in enumerate((880, 1108.7, 1318.5, 1760, 1318.5, 2217.5, 1760, 2637)))
    return .7 * beben + 1.1 * knall + 1.6 * klang + .16 * funkeln


# Name: (Funktion, Spitze, Lautstärke im Spiel, Reichweite, Untertitel)
ALLE = {
    "hum_hole": (hum_hole, .6), "hum_power": (hum_power, .5), "hum_factory": (hum_factory, .7), "hum_giant": (hum_giant, .7),
    "press": (press, .8), "collapse": (collapse, .85), "upgrade": (upgrade, .7), "open": (open_, .95), "shard": (shard, .5),
}


def main():
    ziel = ASSETS / "sounds"
    ziel.mkdir(parents=True, exist_ok=True)
    liste = {}
    for name, (rechne, spitze) in ALLE.items():
        welle = rechne()
        if not name.startswith("hum_"):
            welle = welle * np.clip((len(welle) - np.arange(len(welle))) / (RATE * .05), 0, 1)
        welle = np.tanh(welle / np.abs(welle).max() * 1.3)
        roh = (welle / np.abs(welle).max() * spitze * 32767).astype("<i2").tobytes()
        subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-f", "s16le", "-ar", str(RATE), "-ac", "1", "-i", "-", "-map_metadata", "-1", "-fflags", "+bitexact",
                        "-flags", "+bitexact", "-c:a", "libvorbis", "-q:a", "3", str(ziel / f"{name}.ogg")], input=roh, check=True)
        liste[name] = {"sounds": [f"wurmloch:{name}"]}
        if not name.startswith("hum_"):
            liste[name]["subtitle"] = f"subtitles.wurmloch.{name}"
    (ASSETS / "sounds.json").write_text(json.dumps(liste, indent=2) + "\n")


if __name__ == "__main__":
    main()
