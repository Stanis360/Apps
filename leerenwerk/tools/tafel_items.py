"""Übersicht der Gegenstandsbilder: python3 tools/tafel_items.py ziel.png"""
import json
import sys
from pathlib import Path
from PIL import Image
sys.path.insert(0, str(Path(__file__).parent))
import bild_items as B  # noqa: E402

items = json.loads((Path(__file__).parent.parent / "src/generated/resources/leerenwerk/inhalt.json").read_text())["items"]
b = B.alle(items)
met = [k for k in b if k.split("_", 1)[-1] in B.TON and k.split("_")[0] in list(B.FORMEN) + ["konzentrat"]]
formen = ["barren", "roh", "klumpen", "bruch", "rohstaub", "salz", "konzentrat", "kristall", "staub", "platte", "draht"]
rest = [k for k in b if k not in met]
Z, G = 52, 3
sp = 24
h = len(formen) + -(-len(rest) // sp)
t = Image.new("RGB", (sp * Z, h * Z), (139, 139, 139))
def setz(k, x, y):
    i = b[k].bild().resize((16 * G, 16 * G), 0)
    t.paste(i, (x * Z + 2, y * Z + 2), i)
for y, f in enumerate(formen):
    for x, m in enumerate(B.TON):
        if f"{f}_{m}" in b: setz(f"{f}_{m}", x, y)
for n, k in enumerate(rest): setz(k, n % sp, len(formen) + n // sp)
t.save(sys.argv[1])
