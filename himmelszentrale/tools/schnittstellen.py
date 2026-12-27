"""Baut libs/schnittstellen.jar: nur die Klassen, die die Himmelszentrale zum Übersetzen braucht.

Aufruf: python3 tools/schnittstellen.py ORDNER   (darin die jars der eigenen Mods und Flux Networks)

Die Zentrale liest andere Mods direkt über deren öffentliche Methoden. Ändert eine Mod so eine Methode,
fällt das hier beim Übersetzen auf und nicht erst im Spiel.
"""
import re
import struct
import sys
import zipfile
from pathlib import Path

ZIEL = Path(__file__).parent.parent / "libs/schnittstellen.jar"
START = re.compile(r"(/(block|offshoot)/\w*(Entity|Store|Docked|Haul)|/(ModContent|craft/Order|logic/CityStats|logic/Bait|world/Timeline))(\$\w+)?\.class$"
                   r"|^sonar/fluxnetworks/common/connection/(FluxNetworkData|FluxNetwork|NetworkStatistics)\.class$"
                   r"|^sonar/fluxnetworks/register/RegistryItems\.class$")
EIGEN = re.compile(r"((?:io/github/stanis360|sonar/fluxnetworks)/[\w/$]+)")


def namen(daten):
    """Alle Klassennamen aus Zeichenketten im Konstantenbereich, also auch aus Signaturen."""
    gefunden, i = set(), 10
    anzahl = struct.unpack(">H", daten[8:10])[0]
    nummer = 1
    laenge = {3: 4, 4: 4, 5: 8, 6: 8, 7: 2, 8: 2, 9: 4, 10: 4, 11: 4, 12: 4, 15: 3, 16: 2, 17: 4, 18: 4, 19: 2, 20: 2}
    while nummer < anzahl:
        art = daten[i]
        if art == 1:
            n = struct.unpack(">H", daten[i + 1:i + 3])[0]
            gefunden.update(EIGEN.findall(daten[i + 3:i + 3 + n].decode("utf-8", "ignore")))
            i += 3 + n
        else:
            i += 1 + laenge[art]
        nummer += 2 if art in (5, 6) else 1
    return gefunden


klassen = {}
for jar in sorted(Path(sys.argv[1]).glob("*.jar")):
    with zipfile.ZipFile(jar) as z:
        klassen.update({n: z.read(n) for n in z.namelist() if n.endswith(".class")})
nehmen = {n for n in klassen if START.search(n)}
# ModContent nennt fast jede Klasse seiner Mod, dessen Umfeld braucht hier niemand.
nehmen |= {k for n in list(nehmen) if "ModContent" not in n for r in namen(klassen[n]) if (k := r + ".class") in klassen}
ZIEL.parent.mkdir(exist_ok=True)
with zipfile.ZipFile(ZIEL, "w", zipfile.ZIP_DEFLATED) as z:
    for name in sorted(nehmen):
        z.writestr(zipfile.ZipInfo(name, (2026, 1, 1, 0, 0, 0)), klassen[name], zipfile.ZIP_DEFLATED)
print(len(nehmen), "Klassen,", ZIEL.stat().st_size // 1024, "KB")
