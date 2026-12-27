"""Schreibt das Questbuch (FTB Quests) aus werkzeuge/kapitel.py.

Aufruf: python3 werkzeuge/questbuch.py [export_items.json]
Mit einer Liste aller Item-Ids prüft das Skript auch, ob es jedes Item im Pack gibt.
"""
import hashlib
import json
import shutil
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from kapitel import KAPITEL  # noqa: E402

ZIEL = Path(__file__).parent.parent / "overrides/config/ftbquests/quests"
FORMEN = {"ziel": ("hexagon", 2.0), "haupt": ("square", 1.25), "neben": ("circle", 1.0), "info": ("gear", 1.25), "probe": ("diamond", 1.25)}
# Bei diesem Haken gibt es nichts zu tun außer lesen.
GELESEN = "Verstanden"


def kennung(*teile):
    """Feste 16-stellige Id, damit der Fortschritt bei Updates erhalten bleibt."""
    zahl = int.from_bytes(hashlib.sha256("/".join(teile).encode()).digest()[:8], "big")
    return f"{(zahl & 0x7FFFFFFFFFFFFFFF) | 1:016X}"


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


def aufgabe(quest, nr, roh, sprache):
    ident = kennung("aufgabe", quest["name"], str(nr))
    if isinstance(roh, str):
        roh = (roh, 1)
    if roh[0] == "haken":
        sprache[f"task.{ident}.title"] = roh[1]
        return {"id": ident, "type": "checkmark"}
    if roh[0] == "fort":
        if len(roh) > 2:
            sprache[f"task.{ident}.title"] = roh[2]
        return {"advancement": roh[1], "criterion": "", "id": ident, "type": "advancement"}
    daten = {"id": ident, "item": {"count": 1, "id": roh[0]}, "type": "item"}
    if roh[1] > 1:
        daten["count"] = Lang(roh[1])
    return daten


class Lang(int):
    def __str__(self):
        return f"{int(self)}L"


def belohnung(quest, nr, roh):
    ident = kennung("lohn", quest["name"], str(nr))
    if isinstance(roh, int):
        return {"id": ident, "type": "xp", "xp": roh}
    if isinstance(roh, str):
        roh = (roh, 1)
    daten = {"id": ident, "item": {"count": 1, "id": roh[0]}, "type": "item"}
    if roh[1] > 1:
        daten["count"] = roh[1]
    return daten


def ordne(quests):
    """Setzt jede Quest eine Spalte rechts von der spätesten Vorgängerin und in der Spalte in die Nähe ihrer Vorgängerinnen."""
    hier = {q["name"]: q for q in quests}
    for q in quests:
        vorher = [hier[n] for n in q["nach"] if n in hier]
        q["spalte"] = max((v["spalte"] + 1 for v in vorher), default=0)
    ort = {}
    for spalte in range(max(q["spalte"] for q in quests) + 1):
        reihe = [q for q in quests if q["spalte"] == spalte]
        wunsch = {q["name"]: sum(o) / len(o) if (o := [ort[n] for n in q["nach"] if n in ort]) else 0 for q in reihe}
        reihe.sort(key=lambda q: wunsch[q["name"]])
        # Wunschplätze behalten, aber mindestens zwei Einheiten Abstand halten und die Spalte um ihre Wünsche herum ausrichten
        y = []
        for q in reihe:
            y.append(max(wunsch[q["name"]], y[-1] + 2) if y else wunsch[q["name"]])
        schub = sum(w - wunsch[q["name"]] for w, q in zip(y, reihe)) / len(reihe)
        for q, wert in zip(reihe, y):
            ort[q["name"]] = wert - schub
            q["x"], q["y"] = spalte * 2.5, round((wert - schub) * 2) / 2


def pruefe(items):
    fehler, bekannt = [], set()
    alle = [q for k in KAPITEL for q in k["quests"]]
    namen = [q["name"] for q in alle]
    fehler += [f"doppelter Name {n}" for n in set(namen) if namen.count(n) > 1]
    for q in alle:
        fehler += [f"{q['name']}: Vorgängerin {n} fehlt oder kommt erst später" for n in q["nach"] if n not in bekannt]
        bekannt.add(q["name"])
        ids = [a if isinstance(a, str) else a[0] for a in q["aufgaben"] + q["lohn"] if not isinstance(a, int)] + [q["symbol"] or "haken"]
        fehler += [f"{q['name']}: Item fehlt: {i}" for i in ids if i not in ("haken", "fort") and items and i not in items]
    if fehler:
        raise SystemExit("\n".join(fehler))


def hinweise(kap, quest, orte):
    """Zeilen unter dem Text: welche Quest aus einem anderen Kapitel noch fehlt und was selbst abzuhaken ist."""
    zeilen = []
    fremd = [orte[n] for n in quest["nach"] if orte[n][0] is not kap]
    if fremd:
        zeilen.append("&6Vorher nötig:&r " + ", ".join(f"„{q['titel']}“ ({k['titel']})" for k, q in fremd) + ".")
    for a in quest["aufgaben"]:
        if a[0] == "haken":
            was = "." if a[1] == GELESEN else f", sobald das stimmt: &b{a[1]}&r."
            zeilen.append("&6Selbst abhaken:&r Klick oben unter „Aufgaben“ auf den grauen Haken" + was)
    return [""] + zeilen if zeilen else []


def main():
    pruefe(set(json.loads(Path(sys.argv[1]).read_text())["items"]) if len(sys.argv) > 1 else set())
    shutil.rmtree(ZIEL, ignore_errors=True)
    (ZIEL / "chapters").mkdir(parents=True)
    (ZIEL / "lang").mkdir()
    sprache = {"file.0000000000000001.title": "Wurmlochpack"}
    gruppen = list(dict.fromkeys(k["gruppe"] for k in KAPITEL))
    for g in gruppen:
        sprache[f"chapter_group.{kennung('gruppe', g)}.title"] = g
    (ZIEL / "chapter_groups.snbt").write_text(snbt({"chapter_groups": [{"id": kennung("gruppe", g)} for g in gruppen]}) + "\n")
    (ZIEL / "data.snbt").write_text(snbt({
        "default_autoclaim_rewards": "disabled", "default_consume_items": False, "default_quest_disable_jei": False,
        "default_quest_shape": "circle", "default_reward_team": False, "detection_delay": 20, "disable_gui": False,
        "drop_book_on_death": False, "drop_loot_crates": False,
        "emergency_items": [{"count": 2, "id": "minecraft:oak_sapling"}, {"count": 4, "id": "minecraft:bread"}, {"count": 1, "id": "wurmloch:tiny_hole"}],
        "emergency_items_cooldown": 300, "fallback_locale": "en_us", "grid_scale": 0.5, "lock_message": "",
        "pause_game": False, "progression_mode": "flexible", "show_lock_icons": True, "version": 13,
    }) + "\n")
    orte = {q["name"]: (k, q) for k in KAPITEL for q in k["quests"]}
    for nr, kap in enumerate(KAPITEL):
        ordne(kap["quests"])
        kid = kennung("kapitel", kap["name"])
        sprache[f"chapter.{kid}.title"] = kap["titel"]
        sprache[f"chapter.{kid}.chapter_subtitle"] = [kap["unter"]]
        quests = []
        for q in kap["quests"]:
            qid = kennung("quest", q["name"])
            sprache[f"quest.{qid}.title"] = q["titel"]
            sprache[f"quest.{qid}.quest_desc"] = [z.strip() for z in q["text"].strip().split("\n")] + hinweise(kap, q, orte)
            form, groesse = FORMEN[q["art"]]
            daten = {"id": qid, "shape": form, "size": groesse, "x": float(q["x"]), "y": float(q["y"]),
                     "tasks": [aufgabe(q, i, a, sprache) for i, a in enumerate(q["aufgaben"])],
                     "rewards": [belohnung(q, i, b) for i, b in enumerate(q["lohn"])]}
            if q["nach"]:
                daten["dependencies"] = [kennung("quest", n) for n in q["nach"]]
            if q["symbol"]:
                daten["icon"] = {"id": q["symbol"]}
            if q["art"] in ("neben", "probe"):
                daten["optional"] = True
            quests.append(daten)
        (ZIEL / f"chapters/{kap['name']}.snbt").write_text(snbt({
            "autofocus_id": kennung("quest", kap["quests"][0]["name"]), "default_hide_dependency_lines": False, "default_quest_shape": "",
            "filename": kap["name"], "group": kennung("gruppe", kap["gruppe"]), "icon": {"id": kap["symbol"]}, "id": kid, "order_index": nr,
            "quest_links": [], "quests": quests}) + "\n")
        print(f"{kap['titel']}: {len(kap['quests'])} Quests")
    # Das Buch gibt es nur auf Deutsch. Wer das Spiel auf Englisch stellt, bekommt denselben Text statt leerer Quests.
    for code in ("de_de", "de_at", "de_ch", "en_us"):
        (ZIEL / f"lang/{code}.snbt").write_text(snbt(dict(sorted(sprache.items()))) + "\n")


if __name__ == "__main__":
    main()
