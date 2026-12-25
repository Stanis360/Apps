"""Erzeugt Musik und Geräusche selbst (keine fremden Rechte). Schreibt public/ton/musik.wav und plopp.wav."""
import wave
from pathlib import Path

import numpy as np

RATE = 44100
ziel = Path(__file__).resolve().parent.parent / "public/ton"
ziel.mkdir(parents=True, exist_ok=True)


def speichern(name: str, ton: np.ndarray) -> None:
    with wave.open(str(ziel / name), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes((ton / np.abs(ton).max() * 0.8 * 32767).astype("<i2").tobytes())


# Musik: 8 Takte bei 112 Schlägen, nahtlos wiederholbar.
schlag = 60 / 112
laenge = int(32 * schlag * RATE)
musik = np.zeros(laenge)


def note(start: float, freq: float, dauer: float, laut: float, art: str) -> None:
    t = np.arange(int(dauer * RATE)) / RATE
    if art == "bass":
        ton = np.tanh(2 * np.sin(2 * np.pi * freq * t)) * np.exp(-3 * t)
    elif art == "zupf":
        ton = (np.sin(2 * np.pi * freq * t) + 0.3 * np.sin(4 * np.pi * freq * t)) * np.exp(-7 * t)
    elif art == "kick":
        ton = np.sin(2 * np.pi * (48 * t + 6 * (1 - np.exp(-30 * t)))) * np.exp(-9 * t)
    else:
        ton = np.diff(np.random.default_rng(1).standard_normal(len(t) + 1)) * np.exp(-70 * t)
    ton[:80] *= np.linspace(0, 1, 80)
    ton[-400:] *= np.linspace(1, 0, 400)
    np.add.at(musik, (int(start * RATE) + np.arange(len(t))) % laenge, laut * ton)


akkorde = [(110.0, (220.0, 261.63, 329.63)), (87.31, (220.0, 261.63, 349.23)), (130.81, (196.0, 261.63, 329.63)), (98.0, (196.0, 246.94, 293.66))]
for takt in range(8):
    grund, toene = akkorde[takt % 4]
    for v in range(4):
        s = (takt * 4 + v) * schlag
        note(s, 0, 0.35, 0.5, "kick")
        note(s + schlag / 2, 0, 0.08, 0.10, "hut")
    for v in (0, 1.5, 2.5, 3):
        note((takt * 4 + v) * schlag, grund / 2 * 2, 0.45, 0.32, "bass")
    for k in range(8):
        note((takt * 4 + k / 2) * schlag, 2 * toene[(0, 2, 1, 2, 0, 1, 2, 1)[k]], 0.6, 0.2, "zupf")
speichern("musik.wav", musik)

t = np.arange(int(0.16 * RATE)) / RATE
speichern("plopp.wav", np.sin(2 * np.pi * (260 * t + 900 * t * t)) * np.exp(-28 * t) * np.clip(t * 900, 0, 1))
