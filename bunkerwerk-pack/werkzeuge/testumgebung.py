"""Richtet unter /tmp/bw-test einen NeoForge-Server oder -Client mit allen Mods aus mods.json ein.

Wird von testserver.sh und testclient.sh aufgerufen, einzeln geht es so:
  python3 testumgebung.py server [--ohne-overrides] eigene.jar …     schreibt nach /tmp/bw-test/server
  python3 testumgebung.py client [--ohne-overrides] eigene.jar …     schreibt nach /tmp/bw-test/client, samt start.args
Alles Heruntergeladene bleibt liegen, der zweite Aufruf dauert nur Sekunden.
"""
import hashlib
import json
import os
import shutil
import subprocess
import sys
import urllib.parse
import urllib.request
import zipfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

PACK = Path(__file__).resolve().parent.parent
WURZEL = Path(os.environ.get("BW_TEST", "/tmp/bw-test"))
MC, NEO = "1.21.1", "21.1.265"
# Reine Client-Mods. Ein Server startet auch mit ihnen (geprüft mit ALLE_MODS=1), braucht sie aber nicht.
NUR_CLIENT = ("sodium-", "iris-", "ImmediatelyFast-", "entityculling-", "Controlling-", "MouseTweaks-", "darkmodeeverywhere-",
              "sound-physics-", "ExtremeSoundMuffler-", "ToastControl-", "defaultoptions-")


def holen(url, ziel, sha1=None):
    ziel = Path(ziel)
    if ziel.exists() and (sha1 is None or hashlib.sha1(ziel.read_bytes()).hexdigest() == sha1):
        return ziel
    ziel.parent.mkdir(parents=True, exist_ok=True)
    grund = None
    for _ in range(4):
        try:
            with urllib.request.urlopen(url, timeout=120) as antwort:
                daten = antwort.read()
            if sha1 and hashlib.sha1(daten).hexdigest() != sha1:
                raise OSError("Prüfsumme falsch")
            halb = ziel.with_name(ziel.name + ".halb")
            halb.write_bytes(daten)
            halb.replace(ziel)
            return ziel
        except OSError as fehler:
            grund = fehler
    raise SystemExit(f"{url}: {grund}")


def alle_holen(liste):
    with ThreadPoolExecutor(8) as gleichzeitig:
        list(gleichzeitig.map(lambda e: holen(*e), liste))


def adresse(mod):
    nummer = mod["datei"]
    return f"https://edge.forgecdn.net/files/{nummer // 1000}/{nummer % 1000}/{urllib.parse.quote(mod['jar'])}"


def mods_hinlegen(ziel, eigene, server):
    """Verlinkt die fremden Mods und kopiert die eigenen. Alte Einträge verschwinden."""
    mods = json.loads((PACK / "mods.json").read_text())
    alle_holen([(adresse(m), WURZEL / "mods" / m["jar"]) for m in mods])
    ordner = ziel / "mods"
    shutil.rmtree(ordner, ignore_errors=True)
    ordner.mkdir(parents=True)
    for m in mods:
        if not (server and m["jar"].startswith(NUR_CLIENT)) or os.environ.get("ALLE_MODS"):
            (ordner / m["jar"]).symlink_to(WURZEL / "mods" / m["jar"])
    for jar in eigene:
        if not Path(jar).is_file():
            raise SystemExit(f"Jar nicht gefunden: {jar}")
        shutil.copy(jar, ordner)
    print(f"{len(list(ordner.iterdir()))} Mods in {ordner}")


def overrides_hinlegen(ziel):
    """Legt config und kubejs aus dem Pack ab. Eigene Änderungen in diesen Dateien gehen dabei verloren."""
    for teil in ("config", "kubejs", "defaultconfigs"):
        if (PACK / "overrides" / teil).is_dir():
            shutil.copytree(PACK / "overrides" / teil, ziel / teil, dirs_exist_ok=True)
    # Was es im Pack nicht mehr gibt, soll auch hier nicht weiterwirken.
    for teil in ("kubejs/server_scripts", "kubejs/client_scripts", "kubejs/startup_scripts", "kubejs/data", "kubejs/assets",
                 "config/ftbquests"):
        for datei in (ziel / teil).rglob("*"):
            if datei.is_file() and not (PACK / "overrides" / datei.relative_to(ziel)).exists():
                datei.unlink()


def versionsdatei():
    """Die Beschreibung von Minecraft selbst, von piston-meta (launchermeta ist hier gesperrt, der Inhalt ist derselbe)."""
    liste = json.loads(holen("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json", WURZEL / "laden/versionen.json").read_text())
    eintrag = next(v for v in liste["versions"] if v["id"] == MC)
    return holen(eintrag["url"], WURZEL / f"laden/{MC}.json", eintrag["sha1"])


def installer():
    """Der NeoForge-Installer ohne den Schritt, der die Namenslisten von Mojang über launchermeta lädt. Die legen wir selbst hin."""
    name = f"neoforge-{NEO}-installer.jar"
    echt = holen(f"https://maven.neoforged.net/releases/net/neoforged/neoforge/{NEO}/{name}", WURZEL / "laden" / name)
    unser = WURZEL / "laden" / f"ohne-namenslisten-{name}"
    if not unser.exists():
        with zipfile.ZipFile(echt) as alt, zipfile.ZipFile(unser, "w", zipfile.ZIP_DEFLATED) as neu:
            for eintrag in alt.namelist():
                daten = alt.read(eintrag)
                if eintrag.startswith("META-INF/") and eintrag.endswith((".SF", ".RSA", ".DSA", ".EC")):
                    continue
                if eintrag == "install_profile.json":
                    profil = json.loads(daten)
                    profil["processors"] = [p for p in profil["processors"] if "DOWNLOAD_MOJMAPS" not in p["args"]]
                    daten = json.dumps(profil)
                neu.writestr(eintrag, daten)
    return unser


def installiere(art, ziel, marke):
    if marke.exists():
        return
    jar = installer()
    with zipfile.ZipFile(jar) as z:
        neoform = json.loads(z.read("install_profile.json"))["data"]["MCP_VERSION"][art].strip("'")
    liste = json.loads(versionsdatei().read_text())["downloads"][f"{art}_mappings"]
    holen(liste["url"], ziel / f"libraries/net/minecraft/{art}/{neoform}/{art}-{neoform}-mappings.txt", liste["sha1"])
    log = WURZEL / f"installer-{art}.log"
    with log.open("w") as aus:
        ergebnis = subprocess.run(["java", "-Djava.awt.headless=true", "-jar", jar, f"--install-{art}", ziel],
                                  cwd=WURZEL, stdout=aus, stderr=subprocess.STDOUT)
    if ergebnis.returncode:
        marke.unlink(missing_ok=True)
        raise SystemExit(f"NeoForge-Installer gescheitert, siehe {log}")


def server(eigene, mit_overrides):
    ziel = WURZEL / "server"
    ziel.mkdir(parents=True, exist_ok=True)
    installiere("server", ziel, ziel / f"libraries/net/neoforged/neoforge/{NEO}/unix_args.txt")
    mods_hinlegen(ziel, eigene, True)
    if mit_overrides:
        overrides_hinlegen(ziel)
    (ziel / "eula.txt").write_text("eula=true\n")
    if not (ziel / "server.properties").exists():
        (ziel / "server.properties").write_text(
            "online-mode=false\nallow-flight=true\nlevel-seed=1\nview-distance=6\nsimulation-distance=6\n"
            "max-tick-time=-1\nspawn-protection=0\nmotd=Bunkerwerk-Test\nserver-port=25577\ngamemode=survival\n"
            "sync-chunk-writes=false\nenforce-secure-profile=false\n")


def erlaubt(regeln):
    """Wertet die Regeln der Startdatei für Linux aus."""
    ja = not regeln
    for r in regeln or []:
        if "features" in r or r.get("os", {}).get("name", "linux") != "linux" or r.get("os", {}).get("arch") == "x86":
            continue
        ja = r["action"] == "allow"
    return ja


def client(eigene, mit_overrides):
    zuhause, ziel = WURZEL / "minecraft", WURZEL / "client"
    ziel.mkdir(parents=True, exist_ok=True)
    zuhause.mkdir(parents=True, exist_ok=True)
    grund = json.loads(versionsdatei().read_text())
    (zuhause / f"versions/{MC}").mkdir(parents=True, exist_ok=True)
    shutil.copy(versionsdatei(), zuhause / f"versions/{MC}/{MC}.json")
    kern = grund["downloads"]["client"]
    holen(kern["url"], zuhause / f"versions/{MC}/{MC}.jar", kern["sha1"])
    (zuhause / "launcher_profiles.json").write_text('{"profiles":{}}')
    installiere("client", zuhause, zuhause / f"versions/neoforge-{NEO}/neoforge-{NEO}.json")
    neo = json.loads((zuhause / f"versions/neoforge-{NEO}/neoforge-{NEO}.json").read_text())

    pfade, holliste, gesehen = [], [], set()
    for bib in neo["libraries"] + grund["libraries"]:
        teil = bib["downloads"].get("artifact")
        if not teil or not erlaubt(bib.get("rules")):
            continue
        name = bib["name"].split(":")
        schluessel = tuple(name[:2] + name[3:])       # Gruppe, Name, Klassifizierung; NeoForge hat Vorrang
        if schluessel in gesehen:
            continue
        gesehen.add(schluessel)
        pfad = zuhause / "libraries" / teil["path"]
        pfade.append(str(pfad))
        if teil["url"]:
            holliste.append((teil["url"], pfad, teil["sha1"]))
    verzeichnis = grund["assetIndex"]
    index = json.loads(holen(verzeichnis["url"], zuhause / f"assets/indexes/{verzeichnis['id']}.json", verzeichnis["sha1"]).read_text())
    fertig = zuhause / "assets/vollstaendig"
    if not fertig.exists():
        for ding in {o["hash"] for o in index["objects"].values()}:
            holliste.append((f"https://resources.download.minecraft.net/{ding[:2]}/{ding}", zuhause / f"assets/objects/{ding[:2]}/{ding}", ding))
    alle_holen(holliste)
    fertig.touch()

    # Unter diesem Namen überspringt NeoForge das unveränderte Spiel und nimmt seine eigene Fassung.
    spieljar = zuhause / f"versions/neoforge-{NEO}/neoforge-{NEO}.jar"
    shutil.copy(zuhause / f"versions/{MC}/{MC}.jar", spieljar)
    werte = {"version_name": f"neoforge-{NEO}", "library_directory": str(zuhause / "libraries"), "classpath_separator": ":",
             "natives_directory": str(WURZEL / "natives"), "launcher_name": "bw-test", "launcher_version": "1",
             "classpath": ":".join(pfade + [str(spieljar)]),
             "auth_player_name": "Dev", "game_directory": str(ziel), "assets_root": str(zuhause / "assets"),
             "assets_index_name": verzeichnis["id"], "auth_uuid": "0" * 32, "auth_access_token": "0", "clientid": "0",
             "auth_xuid": "0", "user_type": "legacy", "version_type": "release"}

    def fuellen(eintraege):
        for e in eintraege:
            if isinstance(e, dict):
                if not erlaubt(e.get("rules")) or any("features" in r for r in e.get("rules", [])):
                    continue
                e = e["value"]
            for text in [e] if isinstance(e, str) else e:
                for name, wert in werte.items():
                    text = text.replace("${" + name + "}", wert)
                yield text

    zeilen = list(fuellen(grund["arguments"]["jvm"] + neo["arguments"]["jvm"])) + [neo["mainClass"]]
    zeilen += fuellen(grund["arguments"]["game"] + neo["arguments"]["game"])
    (ziel / "start.args").write_text("\n".join('"' + z.replace("\\", "\\\\").replace('"', '\\"') + '"' for z in zeilen) + "\n")
    mods_hinlegen(ziel, eigene + [testhilfe(zuhause, pfade)], False)
    if mit_overrides:
        overrides_hinlegen(ziel)
    if not (ziel / "options.txt").exists() and not os.environ.get("WIE_SPIELER"):
        # Die Vorgaben des Packs plus das, was beim Testen stört: Hilfsbildschirm, Ton, Pause ohne Fokus.
        # Mit WIE_SPIELER=1 bleibt das aus und der erste Start läuft genau wie bei einem Spieler.
        vorgabe = PACK / "overrides/config/defaultoptions/options.txt"
        zeilen = dict(z.split(":", 1) for z in vorgabe.read_text().splitlines() if ":" in z) if mit_overrides and vorgabe.exists() else {}
        zeilen |= {"version": "3955", "onboardAccessibility": "false", "soundCategory_master": "0.0", "renderDistance": "6",
                   "simulationDistance": "5", "pauseOnLostFocus": "false", "guiScale": "2", "maxFps": "60"}
        (ziel / "options.txt").write_text("".join(f"{k}:{w}\n" for k, w in zeilen.items()))
    print(f"Client bereit in {ziel}")


def testhilfe(zuhause, pfade):
    """Übersetzt die kleine Hilfs-Mod, über die testclient.sh das Spiel steuert. Sie kommt nie ins Pack."""
    quelle = PACK / "werkzeuge/testhilfe"
    jar = WURZEL / "bau/bw-testhilfe.jar"
    dateien = sorted(p for p in quelle.rglob("*") if p.is_file())
    if jar.exists() and jar.stat().st_mtime > max(p.stat().st_mtime for p in dateien):
        return jar
    klassen = WURZEL / "bau/testhilfe"
    shutil.rmtree(klassen, ignore_errors=True)
    klassen.mkdir(parents=True)
    bib = zuhause / "libraries"
    spiel = [str(p) for p in sorted(bib.glob(f"net/neoforged/neoforge/{NEO}/*.jar")) + sorted(bib.glob("net/minecraft/client/*/*srg.jar"))]
    subprocess.run(["javac", "-proc:none", "-nowarn", "-encoding", "UTF-8", "--release", "21", "-d", klassen,
                    "-cp", ":".join(spiel + pfade)] + [p for p in dateien if p.suffix == ".java"], check=True)
    shutil.copytree(quelle / "META-INF", klassen / "META-INF")
    subprocess.run(["jar", "cf", jar, "-C", klassen, "."], check=True)
    return jar


def main():
    if len(sys.argv) < 2 or sys.argv[1] not in ("server", "client"):
        raise SystemExit(__doc__)
    mit = "--ohne-overrides" not in sys.argv
    eigene = [a for a in sys.argv[2:] if not a.startswith("--")]
    {"server": server, "client": client}[sys.argv[1]](eigene, mit)


if __name__ == "__main__":
    main()
