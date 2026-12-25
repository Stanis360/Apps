"""Spricht ein Drehbuch mit Supertonic 3 ein (kostenlos, läuft lokal).

Aufruf: python scripts/sprechen.py reel MODELLORDNER [STIMME]
Liest texte/<name>.json, schreibt public/ton/<name>.wav und src/<name>-zeiten.json.
Jeder Satz wird zwischengespeichert, nur geänderte Sätze werden neu gesprochen.
"""
import hashlib
import json
import re
import sys
import wave
from pathlib import Path

import numpy as np
import sherpa_onnx
from num2words import num2words

AUSSPRACHE = {"Miner": "Meiner", "AWESOME": "Ossem", "Mk.": "Mark ", "MAM": "Mamm", "HUB": "Habb", "SAM": "Samm", "FICSMAS": "Fixmas", "Somersloop": "Sammersluup", "Hypertube": "Heipertjub", "Proliferator": "Proliferaator", "Like": "Laik", "Caterium": "Katerium", "YouTube": "Jutjub"}
TEMPO, SCHRITTE = 1.1, 16
VORLAUF, SATZPAUSE, SZENENPAUSE = 0.15, 0.25, 0.4

name, modell = sys.argv[1], Path(sys.argv[2])
stimme = int(sys.argv[3]) if len(sys.argv) > 3 else 5
wurzel = Path(__file__).resolve().parent.parent
lager = wurzel / "public/ton/saetze"
lager.mkdir(parents=True, exist_ok=True)
tts = sherpa_onnx.OfflineTts(sherpa_onnx.OfflineTtsConfig(model=sherpa_onnx.OfflineTtsModelConfig(
    supertonic=sherpa_onnx.OfflineTtsSupertonicModelConfig(
        **{t: str(modell / f"{t}.int8.onnx") for t in ("duration_predictor", "text_encoder", "vector_estimator", "vocoder")},
        tts_json=str(modell / "tts.json"), unicode_indexer=str(modell / "unicode_indexer.bin"), voice_style=str(modell / "voice.bin")),
    num_threads=4)))
rate = tts.sample_rate


def lautschrift(text: str) -> str:
    for wort, laut in AUSSPRACHE.items():
        text = text.replace(wort, laut)
    return re.sub(r"\d+", lambda m: num2words(int(m[0]), lang="de"), text)


def sprich(text: str) -> np.ndarray:
    datei = lager / f"{hashlib.sha1(f'{stimme}|{TEMPO}|{SCHRITTE}|{text}'.encode()).hexdigest()[:16]}.npy"
    if datei.exists():
        return np.load(datei)
    k = sherpa_onnx.GenerationConfig()
    k.sid, k.speed, k.num_steps, k.extra = stimme, TEMPO, SCHRITTE, {"lang": "de"}
    ton = np.asarray(tts.generate(text, k).samples, dtype=np.float32)
    laut = np.flatnonzero(np.abs(ton) > 0.012)  # Stille am Rand abschneiden
    ton = ton[max(0, laut[0] - rate // 40): laut[-1] + rate // 12]
    ton = ton * (0.1 / np.sqrt(np.mean(ton[np.abs(ton) > 0.01] ** 2)))
    np.save(datei, ton)
    return ton


teile, szenen, t = [np.zeros(int(VORLAUF * rate))], [], VORLAUF
for szene in json.loads((wurzel / f"texte/{name}.json").read_text("utf-8")):
    saetze = []
    for i, satz in enumerate(szene["saetze"]):
        ton = sprich(lautschrift(satz.get("sprich", satz["text"])))
        saetze.append({"text": satz["text"], "von": round(t, 3), "bis": round(t + len(ton) / rate, 3)})
        letzter = i == len(szene["saetze"]) - 1
        stille = np.zeros(int((szene.get("pause", SZENENPAUSE) if letzter else satz.get("pause", SATZPAUSE)) * rate))
        teile += [ton, stille]
        t += (len(ton) + len(stille)) / rate
    szenen.append({"id": szene["id"], "karte": szene.get("karte", ""), "von": saetze[0]["von"], "saetze": saetze})
alles = np.clip(np.concatenate(teile), -1, 1)
with wave.open(str(wurzel / f"public/ton/{name}.wav"), "wb") as w:
    w.setnchannels(1)
    w.setsampwidth(2)
    w.setframerate(rate)
    w.writeframes((alles * 32767).astype("<i2").tobytes())
(wurzel / f"src/{name}-zeiten.json").write_text(json.dumps(szenen, indent=1, ensure_ascii=False) + "\n", "utf-8")
print(name, round(t, 1), "Sekunden")
for s in szenen:
    print(s["id"], [(a["von"], a["bis"]) for a in s["saetze"]])
