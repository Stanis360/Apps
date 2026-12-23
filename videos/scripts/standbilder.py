"""Prüfbilder je Satz: python scripts/standbilder.py Kohle kohle  ->  out/bogen-1.jpg, out/bogen-2.jpg …"""
import json
import subprocess
import sys

bild, name = sys.argv[1:3]
saetze = [s for z in json.load(open(f"src/{name}-zeiten.json", encoding="utf-8")) for s in z["saetze"]]
bilder = [round((s["bis"] - 0.15) * 30) for s in saetze]
JE = 16
for n in range(0, len(bilder), JE):
    subprocess.run(["scripts/bilder.sh", bild, ",".join(map(str, bilder[n:n + JE])), "4"], check=True)
    subprocess.run(["mv", "out/bogen.jpg", f"out/bogen-{n // JE + 1}.jpg"], check=True)
