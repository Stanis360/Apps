"""Baut die Pack-Datei, die man in der CurseForge-App importiert.

Aufruf: python3 werkzeuge/pack.py ziel-ordner eigene-mod.jar [weitere.jar ...]
Mit --pruefen wird vorher bei CurseForge nachgesehen, ob jede Datei der Modliste existiert.
"""
import json
import sys
import urllib.parse
import urllib.request
import zipfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

WURZEL = Path(__file__).parent.parent
VERSION = (WURZEL / "VERSION").read_text().strip()


def vorhanden(mod):
    nummer = mod["datei"]
    url = f"https://edge.forgecdn.net/files/{nummer // 1000}/{nummer % 1000}/{urllib.parse.quote(mod['jar'])}"
    anfrage = urllib.request.Request(url, method="HEAD", headers={"User-Agent": "modpack-builder/1.0"})
    try:
        with urllib.request.urlopen(anfrage, timeout=30) as antwort:
            return antwort.status == 200
    except OSError:
        return False


def main():
    argumente = [a for a in sys.argv[1:] if a != "--pruefen"]
    ziel, eigene = Path(argumente[0]), [Path(a) for a in argumente[1:]]
    mods = json.loads((WURZEL / "mods.json").read_text())
    if "--pruefen" in sys.argv:
        with ThreadPoolExecutor(16) as gleichzeitig:
            fehlend = [m["jar"] for m, da in zip(mods, gleichzeitig.map(vorhanden, mods)) if not da]
        if fehlend:
            raise SystemExit("Nicht bei CurseForge gefunden: " + ", ".join(fehlend))
        print(f"Alle {len(mods)} Dateien bei CurseForge gefunden")
    manifest = {
        "minecraft": {"version": "1.21.1", "modLoaders": [{"id": "neoforge-21.1.265", "primary": True}],
                      "recommendedRam": 6144},
        "manifestType": "minecraftModpack", "manifestVersion": 1,
        "name": "Atomwerk", "version": VERSION, "author": "Stanis360",
        "files": [{"projectID": m["projekt"], "fileID": m["datei"], "required": True} for m in mods],
        "overrides": "overrides",
    }
    liste = "<ul>\n" + "\n".join(f'<li><a href="{m["seite"]}">{m["name"]}</a></li>' for m in mods) + "\n</ul>\n"
    ziel.mkdir(parents=True, exist_ok=True)
    datei = ziel / f"Atomwerk-{VERSION}.zip"
    with zipfile.ZipFile(datei, "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("manifest.json", json.dumps(manifest, indent=2))
        z.writestr("modlist.html", liste)
        for pfad in sorted((WURZEL / "overrides").rglob("*")):
            if pfad.is_file():
                z.write(pfad, "overrides/" + pfad.relative_to(WURZEL / "overrides").as_posix())
        for jar in eigene:
            z.write(jar, "overrides/mods/" + jar.name)
    print(f"{datei} ({datei.stat().st_size / 1e6:.1f} MB), {len(mods)} Mods und {len(eigene)} eigene")


if __name__ == "__main__":
    main()
