"""Ersetzt Allthemodium, Vibranium und Unobtainium in den Fundorten unserer Mods durch Mondsilber, Blitzgold und Leerenstahl.

Aufruf: python3 werkzeuge/sternenmetalle.py mods-ordner

Schreibt geänderte Kopien der Mod-Dateien nach overrides/kubejs/data. Sie gehen den Dateien in der Mod vor, deshalb nach
jeder neuen Fassung von Mini-Planet, Leviathan, Zeitriss, Weltenbaum oder Himmelsherz neu aufrufen.
Statt eines Erzes liegt dort ein ganzer Block Sternenmetall, der Mond und der Weltenbaum geben Barren.
"""
import json
import re
import sys
import zipfile
from pathlib import Path

ZIEL = Path(__file__).parent.parent / "overrides/kubejs/data"
# Mengen, die im Pack kleiner sind als in der Mod. Hier eingetragen, damit ein neuer Aufruf sie nicht zurücksetzt.
MENGEN = {"advanced_ae:quantum_processor": 512}
METALLE = {"allthemodium": "moon_silver", "vibranium": "lightning_gold", "unobtainium": "void_steel"}
ALT = re.compile(r"^#?(?:c|allthemodium):(ores/|raw_materials/|)(allthemodium|vibranium|unobtainium)(_ore|_block|)$")


def neu(wert):
    treffer = ALT.match(wert)
    if not treffer:
        return wert
    form = "ingot" if treffer[1] == "raw_materials/" else "block"
    return f"sternengiesserei:{METALLE[treffer[2]]}_{form}"


def tausche(knoten):
    if isinstance(knoten, str):
        return neu(knoten)
    if isinstance(knoten, list):  # Erz-Tag und Erz-Block werden zum selben Metallblock
        werte = [tausche(k) for k in knoten]
        return [w for i, w in enumerate(werte) if w not in werte[:i]]
    if isinstance(knoten, dict):
        werte = {k: tausche(v) for k, v in knoten.items()}
        if knoten.get("item") in MENGEN and "count" in knoten:
            werte["count"] = MENGEN[knoten["item"]]
        if knoten.get("type") == "minecraft:tag" and ALT.match(knoten["name"]):
            werte["type"] = "minecraft:item"
            werte.pop("expand", None)
        return werte
    return knoten


def main():
    for mod in "miniplanet leviathan zeitriss weltenbaum himmelsherz".split():
        jar = sorted(Path(sys.argv[1]).glob(f"{mod}-*.jar"))[-1]
        with zipfile.ZipFile(jar) as z:
            for name in z.namelist():
                if not re.match(r"data/.*\.json$", name):
                    continue
                text = z.read(name).decode()
                if not re.search("|".join(METALLE), text):
                    continue
                pfad = ZIEL / name.removeprefix("data/")
                pfad.parent.mkdir(parents=True, exist_ok=True)
                pfad.write_text(json.dumps(tausche(json.loads(text)), ensure_ascii=False, indent=1) + "\n")
                print(pfad.relative_to(ZIEL))


if __name__ == "__main__":
    main()
