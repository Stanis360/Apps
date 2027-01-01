"""Baut die Datei, die man in der CurseForge-App importiert, und prüft vorher, was schiefgehen kann.

Aufruf: python3 werkzeuge/pack.py bunkerwerk.jar lebendeswerkzeug.jar [--ziel ordner] [--ohne-netz]
Ohne --ohne-netz wird bei CurseForge nachgesehen, ob es jede Datei aus mods.json wirklich gibt.
Ohne --ziel landet das Pack in bunkerwerk-pack/ausgabe/.
"""
import argparse
import html
import json
import tomllib
import urllib.error
import urllib.request
import zipfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

from testumgebung import MC, NEO, PACK, adresse

NAME = "Bunkerwerk"
PFLICHT = {"bunkerwerk", "lebendeswerkzeug"}


def da(mod):
    """Fragt nur die Kopfzeilen ab. Die Größe kommt mit, damit eine leere Datei auffällt."""
    for _ in range(3):
        try:
            anfrage = urllib.request.Request(adresse(mod), method="HEAD")
            with urllib.request.urlopen(anfrage, timeout=30) as antwort:
                return antwort.status == 200 and int(antwort.headers.get("Content-Length", 1)) > 0
        except urllib.error.HTTPError as fehler:
            if fehler.code == 404:
                return False
        except OSError:
            pass
    return False


def mod_ids(jar):
    with zipfile.ZipFile(jar) as z:
        return {m["modId"] for m in tomllib.loads(z.read("META-INF/neoforge.mods.toml").decode())["mods"]}


def pruefe(mods, eigene, netz):
    fehler = []
    for feld in ("projekt", "datei", "jar"):
        werte = [m[feld] for m in mods]
        fehler += [f"mods.json: {feld} {w} kommt doppelt vor" for w in sorted(set(werte), key=str) if werte.count(w) > 1]
    ids = [i for jar in eigene for i in mod_ids(jar)]
    fehler += [f"Die Mod {i} fehlt im Aufruf" for i in sorted(PFLICHT - set(ids))]
    fehler += [f"{i} gehört nicht ins Pack" for i in ids if i not in PFLICHT]
    for datei in (PACK / "overrides").rglob("*.json"):
        try:
            json.loads(datei.read_text(encoding="utf-8"))
        except ValueError as grund:
            fehler.append(f"{datei.relative_to(PACK)}: {grund}")
    for datei in (PACK / "overrides").rglob("*.toml"):
        try:
            tomllib.loads(datei.read_text(encoding="utf-8"))
        except tomllib.TOMLDecodeError as grund:
            fehler.append(f"{datei.relative_to(PACK)}: {grund}")
    if not (PACK / "overrides/config/ftbquests/quests/data.snbt").exists():
        print("Hinweis: Das Questbuch ist noch nicht geschrieben (werkzeuge/questbuch.py)")
    if netz:
        with ThreadPoolExecutor(12) as gleichzeitig:
            ergebnis = list(gleichzeitig.map(da, mods))
        fehler += [f"Nicht bei CurseForge gefunden: {m['jar']}" for m, gut in zip(mods, ergebnis) if not gut]
        print(f"{sum(ergebnis)} von {len(mods)} Dateien bei CurseForge gefunden")
    if fehler:
        raise SystemExit("\n".join(fehler))


def main():
    leser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    leser.add_argument("jars", nargs="+", type=Path)
    leser.add_argument("--ziel", type=Path, default=PACK / "ausgabe")
    leser.add_argument("--ohne-netz", action="store_true")
    wahl = leser.parse_args()
    version = (PACK / "VERSION").read_text().strip()
    mods = json.loads((PACK / "mods.json").read_text())
    pruefe(mods, wahl.jars, not wahl.ohne_netz)

    manifest = {
        "manifestType": "minecraftModpack", "manifestVersion": 1, "name": NAME, "version": version, "author": "Stanis360",
        "minecraft": {"version": MC, "modLoaders": [{"id": f"neoforge-{NEO}", "primary": True}], "recommendedRam": 6144},
        "files": [{"projectID": m["projekt"], "fileID": m["datei"], "required": True} for m in mods],
        "overrides": "overrides",
    }
    liste = "".join(f'<li><a href="{html.escape(m["seite"])}">{html.escape(m["name"])}</a></li>\n' for m in mods)
    wahl.ziel.mkdir(parents=True, exist_ok=True)
    ausgabe = wahl.ziel / f"{NAME}-{version}.zip"
    with zipfile.ZipFile(ausgabe, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        z.writestr("manifest.json", json.dumps(manifest, indent=2, ensure_ascii=False))
        z.writestr("modlist.html", f"<ul>\n{liste}</ul>\n")
        for datei in sorted(p for p in (PACK / "overrides").rglob("*") if p.is_file()):
            z.write(datei, datei.relative_to(PACK).as_posix())
        for jar in wahl.jars:
            z.write(jar, f"overrides/mods/{jar.name}")
    print(f"{ausgabe}: {ausgabe.stat().st_size / 1e6:.1f} MB, {len(mods)} fremde und {len(wahl.jars)} eigene Mods")


if __name__ == "__main__":
    main()
