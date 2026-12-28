"""Erzeugt alle Töne der Mod: python3 tools/klang.py (braucht ffmpeg mit libvorbis). Mit --pruefen werden nur Naht und Pegel gemessen.

Eine Schleife ist von Anfang an ringförmig gebaut: Rauschen entsteht aus einem Spektrum, Töne passen ganzzahlig hinein,
und was am Ende übersteht, geht am Anfang weiter. Darum hat sie keine Naht.
"""
import json
import subprocess
import sys
from pathlib import Path

import numpy as np

ZIEL = Path(__file__).parent.parent / "src/generated/resources/assets/leerenwerk"
SR = 44100
SEK = 6
N = SR * SEK
t = np.arange(N) / SR
WEITE = 14      # Blöcke, danach ist nichts mehr zu hören
LAUT = -33      # Zielpegel der Schleifen in dBFS, gehörrichtig gemessen
STILL = .0006   # so kleine Sprünge, 64 dB unter Vollausschlag, gehen in jeder Schleife unter
Z = np.random.default_rng(1721)


# ---------------------------------------------------------------- Bausteine
def rauschen(unten, oben, farbe=1.0):
    """Ringförmiges Rauschen zwischen zwei Frequenzen, farbe 1 ist rosa"""
    f = np.fft.rfftfreq(N, 1 / SR)
    f[0] = 1
    a = f ** (-farbe / 2) / (1 + (unten / f) ** 6) / (1 + (f / oben) ** 6)
    s = np.fft.irfft(a * np.exp(2j * np.pi * Z.random(len(f))), N)
    return s / s.std()


def ton(f, a=1.0, weite=0.0, tempo=1):
    """Sinus, auf ganze Schwingungen je Schleife gerundet, dazu etwas Schwanken der Tonhöhe"""
    k = round(f * SEK)
    return a * np.sin(2 * np.pi * (k * t / SEK + Z.random()) + weite * np.sin(2 * np.pi * tempo * t / SEK))


def atem(tief=.4, *k):
    """Langsame Lautstärke um 1, schwingt k mal je Schleife"""
    return 1 + tief * sum(np.cos(2 * np.pi * (i * t / SEK + Z.random())) for i in k) / max(1, len(k))


def takt(je_sekunde, scharf=2):
    """Weiche Stöße von 0 bis 1"""
    return (.5 + .5 * np.cos(2 * np.pi * round(je_sekunde * SEK) * t / SEK)) ** scharf


def lege(ziel, stelle, stueck):
    ziel[(int(stelle) + np.arange(len(stueck))) % N] += stueck


def huelle(n, an=.002):
    """Kurzer Anstieg, dann abklingend bis fast null"""
    x = np.arange(n) / n
    return np.minimum(1, np.arange(n) / (an * SR)) * np.exp(-5 * x) * (1 - x) ** .5


def koerner(anzahl, dauer, unten, oben, staerke=(.3, 1)):
    """Viele kurze Rauschstücke: Mahlgut, Knistern"""
    aus = np.zeros(N)
    quelle = rauschen(unten, oben, 0)
    for _ in range(anzahl):
        n = int(SR * Z.uniform(*dauer))
        o = Z.integers(N - n)
        lege(aus, Z.integers(N), quelle[o:o + n] * huelle(n) * Z.uniform(*staerke))
    return aus


def blasen(anzahl, tief, hoch, dauer=(.04, .1), steigt=.5):
    aus = np.zeros(N)
    for _ in range(anzahl):
        n = int(SR * Z.uniform(*dauer))
        x = np.arange(n) / SR
        f = np.exp(Z.uniform(np.log(tief), np.log(hoch)))
        lege(aus, Z.integers(N), np.sin(2 * np.pi * f * (x + steigt * x ** 2 / (n / SR) / 2)) * huelle(n, .006) * Z.uniform(.25, 1))
    return aus


def klicken(anzahl, f=1800, dauer=.012):
    aus = np.zeros(N)
    for _ in range(anzahl):
        n = int(SR * dauer)
        x = np.arange(n) / SR
        lege(aus, Z.integers(N), (np.sin(2 * np.pi * f * x) + .5 * np.sin(2 * np.pi * f * 1.62 * x)) * huelle(n, .0008) * Z.uniform(.4, 1))
    return aus


def zug(unten, oben, mal, abwaerts=True, baender=14):
    """Rauschen, dessen Tonhöhe je Schleife mal-mal wandert"""
    aus = np.zeros(N)
    for i in range(baender):
        p = i / (baender - 1)
        f = unten * (oben / unten) ** p
        wo = (1 - p if abwaerts else p) * .7 + .15
        phase = (t / SEK * mal - wo + .5) % 1 - .5
        aus += rauschen(f / 1.12, f * 1.12, 0) * np.exp(-(phase / .13) ** 2)
    return aus / aus.std()


def brumm(f, *a):
    return sum(ton(f * (i + 1), x) for i, x in enumerate(a))


# ---------------------------------------------------------------- Schleifen je Klangart, Namen wie in Klangart.java
def mahlen():
    return rauschen(70, 260) * atem(.25, 3, 5) + .9 * koerner(260, (.012, .05), 350, 1600) + brumm(49, .5, .3, .12) * atem(.2, 12)


def walzen():
    return brumm(98, .7, .35, .2, .08) * atem(.15, 6) + .5 * rauschen(180, 750) * (.35 + takt(2.5)) + .12 * klicken(15, 900, .02)


def lichtbogen():
    netz = sum(ton(100 * i, 1 / i ** 1.3) for i in range(1, 12))
    return .55 * netz * atem(.35, 5, 7, 11) + .5 * rauschen(60, 300) + 1.3 * koerner(150, (.003, .014), 1200, 4200) * atem(.6, 2, 3)


def glut():
    return rauschen(45, 380, 1.4) * atem(.3, 2, 5, 9) + .35 * rauschen(400, 1100) * atem(.5, 3, 7) + .5 * koerner(28, (.006, .025), 600, 2200)


def blubbern():
    return 1.6 * blasen(75, 280, 950) + .14 * rauschen(2200, 5200, .5) * atem(.8, 1, 3) + .3 * rauschen(90, 300)


def kaelte():
    return .5 * rauschen(900, 4200, 1.3) * atem(.45, 1, 2, 5) + brumm(74, .45, .3, .12) * atem(.1, 6) + .5 * blasen(9, 1300, 2300, (.03, .06), -.1)


def surren():
    return brumm(120, .7, .45, .25, .16, .08) * atem(.08, 4) + .16 * rauschen(700, 2400) + .5 * klicken(11) + .06 * ton(1440, 1, .6, 5)


def singen():
    akkord = sum(ton(f, a) + ton(f + 2 / SEK, a * .8) for f, a in ((220, .8), (330, .5), (440, .4), (660, .16), (880, .07)))
    return akkord * atem(.2, 1, 3) + .1 * rauschen(1500, 4000) * atem(.7, 2, 5)


def gluckern():
    return 1.8 * blasen(38, 130, 420, (.07, .16), .8) + .5 * blasen(26, 450, 900, (.03, .06)) + .3 * rauschen(200, 800) * atem(.5, 1, 2, 5)


def bohren():
    saege = sum(ton(55 * i, 1 / i ** 1.2) for i in range(1, 10))
    return saege * (.55 + .45 * takt(3, 1)) + .7 * rauschen(150, 900) * (.4 + .6 * takt(3)) + .5 * koerner(90, (.01, .04), 500, 1900)


def schwungrad():
    return 1.1 * rauschen(90, 520, 1.2) * (.18 + takt(1.5)) + brumm(66, .55, .25, .08) * atem(.15, 9) + .1 * klicken(9, 700, .02)


def turbine():
    pfeifen = ton(620, .32, 1.2, 1) + ton(930, .16, 1.2, 1) + ton(1240, .07, 1.2, 1)
    return pfeifen + .7 * rauschen(350, 2600, .9) * atem(.1, 2, 5) + brumm(82, .5, .3)


def plasma():
    return (ton(60, 1) + ton(61, .8) + ton(120, .5) + ton(121.5, .4)) + .5 * rauschen(700, 1300, .5) * takt(1, 2) + .16 * ton(1080, 1, 2, 2) * atem(.8, 3, 4) + .25 * koerner(30, (.003, .01), 1500, 4500)


def welt():
    tief = ton(55, .9) + ton(55.5, .7) + ton(82.5, .6) + ton(110, .4) + ton(110.5, .3)
    glocke = np.zeros(N)
    for i, f in enumerate((440, 660, 550, 825)):
        n = int(SR * 2.4)
        x = np.arange(n) / SR
        lege(glocke, i * N / 4 + SR * .3, sum(np.sin(2 * np.pi * f * m * x) * a for m, a in ((1, 1), (2.01, .3), (2.99, .12))) * huelle(n, .25))
    return tief * atem(.25, 1, 2) + .4 * glocke + .2 * rauschen(250, 900) * atem(.7, 1, 3)


def erdwaerme():
    return rauschen(45, 160, 1.3) * atem(.2, 2, 3) + .55 * rauschen(700, 3600, 1) * (.12 + takt(1 / 3 * 1, 3)) + .3 * klicken(7, 520, .05) + .5 * blasen(14, 160, 360, (.06, .12))


def leere():
    return .75 * zug(140, 1500, 3) * atem(.2, 2) + ton(46, .8) + ton(46.5, .7) + brumm(92, .3) + .15 * ton(277, 1, 3, 3) * atem(.6, 3)


SCHLEIFEN = [mahlen, walzen, lichtbogen, glut, blubbern, kaelte, surren, singen, gluckern, bohren, schwungrad, turbine, plasma, welt, erdwaerme, leere]


# ---------------------------------------------------------------- kurze Töne
def glocke(f, dauer, a=1.0):
    n = int(SR * dauer)
    x = np.arange(n) / SR
    return a * sum(np.sin(2 * np.pi * f * m * x) * b for m, b in ((1, 1), (2, .25), (3.01, .08))) * huelle(n, .006)


def reihe(dauer, *stuecke):
    aus = np.zeros(int(SR * dauer))
    for wann, s in stuecke:
        i = int(wann * SR)
        s = s[:len(aus) - i]
        aus[i:i + len(s)] += s
    return aus


def fertig():
    return reihe(.9, (0, glocke(784, .6)), (.11, glocke(1175, .75, .8)))


def ausbau():
    n = int(SR * .05)
    schlag = rauschen(300, 1800, 0)[:n] * huelle(n) * .7
    return reihe(1.3, (0, schlag), (.12, schlag * .8), (.22, glocke(523, .5, .7)), (.32, glocke(659, .5, .7)), (.42, glocke(988, .85)))


def blitz(nr):
    n = int(SR * (.16 + .05 * nr))
    x = np.arange(n) / SR
    zerhackt = np.repeat(Z.random(n // 180 + 1), 180)[:n] ** 2
    return (rauschen(900, 5000, .4)[:n] * zerhackt + .8 * np.sign(np.sin(2 * np.pi * (110 + 40 * nr) * x)) * zerhackt) * huelle(n, .001)


KURZ = {"fertig": (fertig, -23), "ausbau": (ausbau, -20), "blitz_1": (lambda: blitz(0), -25), "blitz_2": (lambda: blitz(1), -25), "blitz_3": (lambda: blitz(2), -25)}


# ---------------------------------------------------------------- Pegel, Datei, Prüfung
def gehoer(s):
    """Pegel in dBFS mit A-Bewertung, tiefes Brummen zählt also wenig"""
    f = np.fft.rfftfreq(len(s), 1 / SR)
    f2 = f ** 2
    a = 12194 ** 2 * f2 ** 2 / ((f2 + 20.6 ** 2) * np.sqrt((f2 + 107.7 ** 2) * (f2 + 737.9 ** 2)) * (f2 + 12194 ** 2)) * 1.2589
    return 10 * np.log10(np.mean(np.fft.irfft(np.fft.rfft(s) * a, len(s)) ** 2) + 1e-12)


def pegeln(s, ziel):
    s = s - s.mean()
    # Tiefe Klänge nicht beliebig aufdrehen, sonst brummt es auf großen Boxen
    faktor = min(10 ** ((ziel - gehoer(s)) / 20), 10 ** (-21 / 20) / s.std(), .5 / np.abs(s).max())
    return s * faktor


def schreibe(name, s):
    pfad = ZIEL / f"sounds/{name}.ogg"
    pfad.parent.mkdir(parents=True, exist_ok=True)
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "s16le", "-ar", str(SR), "-ac", "1", "-i", "-", "-c:a", "libvorbis", "-q:a", "4", "-fflags", "+bitexact", "-flags:a", "+bitexact", "-map_metadata", "-1", str(pfad)],
                   input=(np.clip(s, -1, 1) * 32767).astype("<i2").tobytes(), check=True)


def lies(name):
    roh = subprocess.run(["ffmpeg", "-v", "error", "-i", str(ZIEL / f"sounds/{name}.ogg"), "-f", "s16le", "-"], capture_output=True, check=True).stdout
    return np.frombuffer(roh, "<i2") / 32768


def knick(s):
    """Wie schlecht sagt ein Verlauf aus drei Werten den nächsten voraus? Ein Knacken fiele hier auf. Die letzten drei Werte liegen auf der Naht."""
    ring = np.concatenate([s, s[:3]])
    return np.abs(ring[3:] - 3 * ring[2:-1] + 3 * ring[1:-2] - ring[:-3])


def schleife(name, s):
    """Vorbis rundet Anfang und Ende verschieden. Der Ring lässt sich überall aufschneiden, also dort, wo das am wenigsten ausmacht."""
    bestes = None
    for i in range(120):
        schreibe(name, np.roll(s, -i * 1753))
        k = knick(lies(name))
        guete = k[-3:].max() / max(np.percentile(k, 99.5), STILL)
        if bestes is None or guete < bestes[0]:
            bestes = guete, i
        if guete < 1:
            break
    schreibe(name, np.roll(s, -bestes[1] * 1753))


def pruefen():
    """Der Sprung über die Naht muss so klein sein wie überall sonst in der Datei"""
    for f in SCHLEIFEN:
        s = lies("schleife/" + f.__name__)
        k = knick(s)
        naht, sonst = k[-3:].max(), np.percentile(k, 99.9)
        ok = len(s) == N and naht <= max(sonst, 1.6 * STILL)
        print(f"{f.__name__:12} {len(s)} Werte, {gehoer(s):6.1f} dB(A), Spitze {20 * np.log10(np.abs(s).max()):6.1f} dB, Naht {naht:.5f}, 99,9 % {sonst:.5f} {'gut' if ok else 'FEHLER'}")
        if not ok:
            raise SystemExit("Naht oder Länge stimmt nicht")
    for name in KURZ:
        s = lies(name)
        print(f"{name:12} {len(s) / SR:.2f} s, {gehoer(s):6.1f} dB(A), Spitze {20 * np.log10(np.abs(s).max()):6.1f} dB, Ende {abs(s[-1]):.5f}")


def main():
    if "--pruefen" not in sys.argv:
        toene = {}
        for f in SCHLEIFEN:
            name = "schleife/" + f.__name__
            schleife(name, pegeln(f(), LAUT))
            toene["schleife." + f.__name__] = {"subtitle": "leerenwerk.untertitel." + f.__name__, "sounds": [{"name": "leerenwerk:" + name, "attenuation_distance": WEITE}]}
        for name, (f, laut) in KURZ.items():
            schreibe(name, pegeln(f(), laut))
        for name in ("fertig", "ausbau"):
            toene[name] = {"subtitle": "leerenwerk.untertitel." + name, "sounds": [{"name": "leerenwerk:" + name, "attenuation_distance": WEITE}]}
        toene["blitz"] = {"subtitle": "leerenwerk.untertitel.blitz", "sounds": [{"name": f"leerenwerk:blitz_{i}", "attenuation_distance": WEITE} for i in (1, 2, 3)]}
        (ZIEL / "sounds.json").write_text(json.dumps(toene, ensure_ascii=False, indent=1) + "\n")
    pruefen()


if __name__ == "__main__":
    main()
