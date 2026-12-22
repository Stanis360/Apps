"""Schreibt das Questbuch (FTB Quests) aus den Kapiteldateien in werkzeuge/kapitel/.

Aufruf: python3 werkzeuge/questbuch.py [items.json]
Mit einer Liste aller Item-Ids prüft das Skript auch, ob es jedes Item im Pack gibt.
"""
import hashlib
import importlib.util
import json
import shutil
import sys
from pathlib import Path

HIER = Path(__file__).parent
ZIEL = HIER.parent / "overrides/config/ftbquests/quests"
FORMEN = {
    "ziel": ("hexagon", 2.0),
    "haupt": ("square", 1.25),
    "neben": ("circle", 1.0),
    "info": ("gear", 1.0),
    "probe": ("diamond", 1.25),
}


def kennung(*teile):
    """Feste 16-stellige Id, damit der Fortschritt bei Updates erhalten bleibt."""
    zahl = int.from_bytes(hashlib.sha256("/".join(teile).encode()).digest()[:8], "big")
    return f"{(zahl & 0x7FFFFFFFFFFFFFFF) | 1:016X}"


class Kapitel:
    def __init__(self, name, titel, untertitel, symbol, gruppe):
        self.name, self.titel, self.untertitel = name, titel, untertitel
        self.symbol, self.gruppe, self.quests = symbol, gruppe, []

    def quest(self, name, titel, x, y, aufgaben, text, nach=(), lohn=(), art="neben", symbol=None, unter=None,
              eine_reicht=False, versteckt=False, ohne_linie=False):
        """aufgaben: "id", ("id", anzahl), ("haken", text), ("fort", fortschritt), ("jagd", wesen, anzahl), ("welt", dimension)."""
        self.quests.append(dict(name=name, titel=titel, x=x, y=y, aufgaben=aufgaben, text=text,
                                nach=[nach] if isinstance(nach, str) else list(nach), lohn=list(lohn), art=art,
                                symbol=symbol, unter=unter, eine_reicht=eine_reicht, versteckt=versteckt,
                                ohne_linie=ohne_linie))


def snbt(wert, tiefe=0):
    rand = "\t" * tiefe
    if isinstance(wert, bool):
        return "true" if wert else "false"
    if isinstance(wert, float):
        return f"{wert}d"
    if isinstance(wert, str):
        return json.dumps(wert, ensure_ascii=False)
    if isinstance(wert, dict):
        if not wert:
            return "{ }"
        zeilen = [f"{rand}\t{k if k.replace('_', '').isalnum() else json.dumps(k)}: {snbt(v, tiefe + 1)}"
                  for k, v in wert.items()]
        return "{\n" + "\n".join(zeilen) + f"\n{rand}}}"
    if isinstance(wert, list):
        if not wert:
            return "[ ]"
        return "[\n" + "\n".join(f"{rand}\t{snbt(v, tiefe + 1)}" for v in wert) + f"\n{rand}]"
    return str(wert)


def aufgabe(kap, quest, nr, roh, sprache):
    ident = kennung("aufgabe", kap.name, quest["name"], str(nr))
    if isinstance(roh, str):
        roh = (roh, 1)
    if roh[0] == "haken":
        sprache[f"task.{ident}.title"] = roh[1]
        return {"id": ident, "type": "checkmark"}
    if roh[0] == "fort":
        return {"advancement": roh[1], "criterion": "", "id": ident, "type": "advancement"}
    if roh[0] == "jagd":
        return {"entity": roh[1], "id": ident, "type": "kill", "value": Lang(roh[2])}
    if roh[0] == "welt":
        return {"dimension": roh[1], "id": ident, "type": "dimension"}
    daten = {"id": ident, "item": {"count": 1, "id": roh[0]}, "type": "item"}
    if roh[1] > 1:
        daten["count"] = Lang(roh[1])
    return daten


class Lang(int):
    def __str__(self):
        return f"{int(self)}L"


def belohnung(kap, quest, nr, roh):
    ident = kennung("lohn", kap.name, quest["name"], str(nr))
    if isinstance(roh, int):
        return {"id": ident, "type": "xp", "xp": roh}
    if isinstance(roh, str):
        roh = (roh, 1)
    daten = {"id": ident, "item": {"count": 1, "id": roh[0]}, "type": "item"}
    if roh[1] > 1:
        daten["count"] = roh[1]
    return daten


def lade_kapitel():
    alle = []
    for datei in sorted((HIER / "kapitel").glob("k*.py")):
        spez = importlib.util.spec_from_file_location(datei.stem, datei)
        modul = importlib.util.module_from_spec(spez)
        spez.loader.exec_module(modul)
        alle.append(modul.kapitel(Kapitel))
    return alle


def pruefe(alle, items):
    fehler, bekannt = [], {}
    for kap in alle:
        orte = {}
        for q in kap.quests:
            if q["name"] in bekannt:
                fehler.append(f"doppelter Name {q['name']}")
            bekannt[q["name"]] = kap
            ort = (q["x"], q["y"])
            if ort in orte:
                fehler.append(f"{q['name']} liegt auf {orte[ort]}")
            orte[ort] = q["name"]
            ids = [a if isinstance(a, str) else a[0] for a in q["aufgaben"] + q["lohn"] if not isinstance(a, int)]
            ids += [q["symbol"]] if q["symbol"] else []
            for ident in ids:
                if ident not in ("haken", "jagd", "welt") and items and ident not in items:
                    fehler.append(f"{q['name']}: Item fehlt: {ident}")
    for kap in alle:
        for q in kap.quests:
            fehler += [f"{q['name']}: unbekannte Vorgängerin {n}" for n in q["nach"] if n not in bekannt]
    if fehler:
        raise SystemExit("\n".join(fehler))
    return bekannt


def main():
    items = set(json.loads(Path(sys.argv[1]).read_text())["items"]) if len(sys.argv) > 1 else set()
    alle = lade_kapitel()
    bekannt = pruefe(alle, items)
    shutil.rmtree(ZIEL, ignore_errors=True)
    (ZIEL / "chapters").mkdir(parents=True)
    (ZIEL / "lang").mkdir()
    sprache = {"file.0000000000000001.title": "Himmelszucht"}

    gruppen = list(dict.fromkeys(k.gruppe for k in alle))
    for g in gruppen:
        sprache[f"chapter_group.{kennung('gruppe', g)}.title"] = g
    (ZIEL / "chapter_groups.snbt").write_text(
        snbt({"chapter_groups": [{"id": kennung("gruppe", g)} for g in gruppen]}) + "\n")
    (ZIEL / "data.snbt").write_text(snbt({
        "default_autoclaim_rewards": "disabled", "default_consume_items": False, "default_quest_disable_jei": False,
        "default_quest_shape": "circle", "default_reward_team": False, "detection_delay": 20, "disable_gui": False,
        "drop_book_on_death": False, "drop_loot_crates": False,
        "emergency_items": [{"count": 2, "id": "minecraft:oak_sapling"}, {"count": 4, "id": "minecraft:bread"}],
        "emergency_items_cooldown": 300, "fallback_locale": "de_de", "grid_scale": 0.5, "lock_message": "",
        "pause_game": False, "progression_mode": "flexible", "show_lock_icons": True, "version": 13,
    }) + "\n")

    for nr, kap in enumerate(alle):
        kid = kennung("kapitel", kap.name)
        sprache[f"chapter.{kid}.title"] = kap.titel
        sprache[f"chapter.{kid}.chapter_subtitle"] = [kap.untertitel]
        quests = []
        for q in kap.quests:
            qid = kennung("quest", q["name"])
            sprache[f"quest.{qid}.title"] = q["titel"]
            if q["unter"]:
                sprache[f"quest.{qid}.quest_subtitle"] = q["unter"]
            zeilen = [z.strip() for z in q["text"].strip().split("\n")]
            sprache[f"quest.{qid}.quest_desc"] = zeilen
            form, groesse = FORMEN[q["art"]]
            daten = {"id": qid, "shape": form, "size": groesse, "x": float(q["x"]), "y": float(q["y"]),
                     "tasks": [aufgabe(kap, q, i, a, sprache) for i, a in enumerate(q["aufgaben"])],
                     "rewards": [belohnung(kap, q, i, l) for i, l in enumerate(q["lohn"])]}
            if q["nach"]:
                daten["dependencies"] = [kennung("quest", n) for n in q["nach"]]
            if q["eine_reicht"]:
                daten["dependency_requirement"] = "one_completed"
            if q["symbol"]:
                daten["icon"] = {"id": q["symbol"]}
            if q["art"] in ("neben", "probe", "info"):
                daten["optional"] = True
            if q["ohne_linie"]:
                daten["hide_dependency_lines"] = True
            if q["versteckt"]:
                daten["hide_until_deps_visible"] = True
            quests.append(daten)
        (ZIEL / f"chapters/{kap.name}.snbt").write_text(snbt({
            "autofocus_id": kennung("quest", kap.quests[0]["name"]), "default_hide_dependency_lines": False, "default_quest_shape": "", "filename": kap.name,
            "group": kennung("gruppe", kap.gruppe), "icon": {"id": kap.symbol}, "id": kid, "order_index": nr,
            "quest_links": [], "quests": quests}) + "\n")
        print(f"{kap.titel}: {len(kap.quests)} Quests")

    # Das Pack ist deutsch. Wer Minecraft auf Englisch spielt, sieht denselben Text.
    text = snbt(dict(sorted(sprache.items()))) + "\n"
    for code in ("de_de", "en_us"):
        (ZIEL / f"lang/{code}.snbt").write_text(text)


if __name__ == "__main__":
    main()
