"""Schreibt das Questbuch (FTB Quests) aus werkzeuge/kapitel.py.

Aufruf: python3 werkzeuge/questbuch.py [export_items.json]
Mit einer Liste aller Item-Ids prüft das Skript auch, ob es jedes Item im Pack gibt.
"""
import hashlib
import json
import re
import shutil
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from kapitel import KAPITEL, KETTEN  # noqa: E402
from aufbau import AUFBAUTEN, BREITE, KAPITELBILDER, QUESTBILDER, TEXTUREN  # noqa: E402
import kapitel_en  # noqa: E402

kapitel_en.ketten(KETTEN)
EN = kapitel_en.EN

ZIEL = Path(__file__).parent.parent / "overrides/config/ftbquests/quests"
FORMEN = {"ziel": ("hexagon", 2.0), "haupt": ("square", 1.25), "neben": ("circle", 1.0), "info": ("gear", 1.25), "probe": ("diamond", 1.25)}
GELESEN = "Verstanden"  # Bei diesem Haken gibt es nichts zu tun außer lesen.


class Zwei(str):
    """Ein deutscher Text, der seine englische Fassung mitbringt."""
    en: str

    def __new__(cls, de, en):
        text = super().__new__(cls, de)
        text.en = en
        return text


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


def haken_text(quest, roh):
    """Der n-te selbst geschriebene Aufgabentext einer Quest gehört zum n-ten Text in kapitel_en."""
    eigene = [a for a in quest["aufgaben"] if a[0] == "haken" or a[0] == "fort" and len(a) > 2]
    return Zwei(roh[-1], EN[quest["name"]][2][eigene.index(roh)])


def aufgabe(quest, nr, roh, sprache):
    ident = kennung("aufgabe", quest["name"], str(nr))
    if isinstance(roh, str):
        roh = (roh, 1)
    if roh[0] == "haken":
        sprache[f"task.{ident}.title"] = haken_text(quest, roh)
        return {"id": ident, "type": "checkmark"}
    if roh[0] == "fort":
        if len(roh) > 2:
            sprache[f"task.{ident}.title"] = haken_text(quest, roh)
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
    fehler = []
    alle = [q for k in KAPITEL for q in k["quests"]]
    namen = [q["name"] for q in alle]
    fehler += [f"doppelter Name {n}" for n in set(namen) if namen.count(n) > 1]
    fehler += [f"kein englischer Text für {n}" for n in namen if n not in EN] + [f"englischer Text ohne Quest: {n}" for n in EN if n not in namen]
    fehler += [f"{k['name']}: Kapitel ohne englischen Titel" for k in KAPITEL if k["name"] not in kapitel_en.KAPITEL_EN]
    vor = {q["name"]: q["nach"] for q in alle}
    offen, frei = dict(vor), set()
    while neu := [n for n, v in offen.items() if all(x in frei for x in v)]:
        frei.update(neu)
        offen = {n: v for n, v in offen.items() if n not in frei}
    fehler += [f"{n}: Vorgängerin fehlt oder Kreis: {v}" for n, v in offen.items()]
    for q in alle:
        texte = len([a for a in q["aufgaben"] if a[0] == "haken" or a[0] == "fort" and len(a) > 2])
        if q["name"] in EN and len(EN[q["name"]][2]) != texte:
            fehler.append(f"{q['name']}: {texte} Aufgabentexte, auf Englisch {len(EN[q['name']][2])}")
        ids = [a if isinstance(a, str) else a[0] for a in q["aufgaben"] + q["lohn"] if not isinstance(a, int)] + [q["symbol"] or "haken"]
        fehler += [f"{q['name']}: Item fehlt: {i}" for i in ids if i not in ("haken", "fort") and items and i not in items]
    if fehler:
        raise SystemExit("\n".join(fehler))


def hinweise(kap, quest, orte):
    """Zeilen unter dem Text, je Sprache: was selbst abzuhaken ist, was vorher fehlt und was danach kommt."""
    def titel(k, q, en):
        name = f"“{EN[q['name']][0]}”" if en else f"„{q['titel']}“"
        return name if k is kap else f"{name} ({kapitel_en.KAPITEL_EN[k['name']][0] if en else k['titel']})"

    danach = [(k, q) for k, q in orte.values() if quest["name"] in q["nach"]]
    haupt = [(k, q) for k, q in danach if q["art"] in ("haupt", "ziel", "info") and k["gruppe"] != "Freiwillig"]
    if quest["art"] in ("haupt", "ziel", "info"):
        weiter = ([o for o in haupt if o[0] is kap] + [o for o in haupt if o[0] is not kap] or danach)[:4]
    else:
        weiter = danach[:3]
    fremd = [orte[n] for n in quest["nach"] if orte[n][0] is not kap]
    out = []
    for en in (False, True):
        zeilen = []
        for a in quest["aufgaben"]:
            if a[0] == "haken":
                was = "." if a[1] == GELESEN else (f", once this is true: &b{haken_text(quest, a).en}&r." if en else f", sobald das stimmt: &b{a[1]}&r.")
                zeilen.append(("&6Tick it yourself:&r click the grey check mark under “Tasks” above" if en else "&6Selbst abhaken:&r Klick oben unter „Aufgaben“ auf den grauen Haken") + was)
        if fremd:
            zeilen.append(("&6Needed first:&r " if en else "&6Vorher nötig:&r ") + ", ".join(titel(k, q, en) for k, q in fremd) + ".")
        if weiter:
            zeilen.append(("&aNext:&r " if en else "&aDanach:&r ") + ", ".join(titel(k, q, en) for k, q in weiter) + ".")
        out.append([""] + zeilen if zeilen else [])
    return out


def absaetze(text):
    """Tipps und Warnungen bekommen eine Leerzeile davor, damit sie auffallen."""
    zeilen = []
    for z in text.strip().split("\n"):
        if zeilen and re.match(r"&[6c](Tipp|Tip|Wichtig|Important|Gut zu wissen|Good to know|So packst|How to tackle)", z.strip()):
            zeilen.append("")
        zeilen.append(z.strip())
    return zeilen


def groesse(name):
    """Breite und Höhe einer PNG-Datei, ohne sie zu öffnen."""
    kopf = (TEXTUREN / f"{name}.png").read_bytes()[16:24]
    return int.from_bytes(kopf[:4], "big"), int.from_bytes(kopf[4:], "big")


def aufbaubild(quest, en):
    """Unter dem Text: das Foto mit Nummern, darunter Grundriss und Teileliste."""
    if quest["name"] not in QUESTBILDER:
        return []
    a = AUFBAUTEN[QUESTBILDER[quest["name"]]]
    zeilen = ["", f"&6{'The best layout' if en else 'So steht es am besten'}:&r {a.titel[en]}"]
    for datei in (a.name, f"{a.name}_{'en' if en else 'de'}"):
        b, h = groesse(datei)
        zeilen.append(f"{{image:stahlhimmelpack:textures/aufbau/{datei}.png width:{BREITE} height:{round(h * BREITE / b)} align:center}}")
    return zeilen


def kapitelbild(kap, sprache):
    """Die Übersicht unter dem Baum. Ein Klick öffnet die Quest mit Grundriss und Liste."""
    if kap["name"] not in KAPITELBILDER:
        return []
    name, quest = KAPITELBILDER[kap["name"]]
    b, h = groesse(f"{name}_frei")
    a, ident = AUFBAUTEN[name], kennung("bild", kap["name"])
    xs, ys = [q["x"] for q in kap["quests"]], [q["y"] for q in kap["quests"]]
    breit = 12.0
    hoch = round(breit * h / b, 2)
    sprache[f"image.{ident}.title"] = Zwei(f"&6{a.titel[0]}&r\\nKlick: Grundriss und Teileliste", f"&6{a.titel[1]}&r\\nClick: floor plan and parts list")
    return [{"id": ident, "x": (min(xs) + max(xs)) / 2, "y": max(ys) + 1.5 + hoch / 2, "width": breit, "height": hoch, "rotation": 0.0,
             "image": f"stahlhimmelpack:textures/aufbau/{name}_frei.png", "click_action": f"open_quest:{kennung('quest', quest)}"}]


def main():
    pruefe(set(json.loads(Path(sys.argv[1]).read_text())["items"]) if len(sys.argv) > 1 else set())
    shutil.rmtree(ZIEL, ignore_errors=True)
    (ZIEL / "chapters").mkdir(parents=True)
    (ZIEL / "lang").mkdir()
    sprache = {"file.0000000000000001.title": "Stahlhimmel"}
    gruppen = list(dict.fromkeys(k["gruppe"] for k in KAPITEL))
    for g in gruppen:
        sprache[f"chapter_group.{kennung('gruppe', g)}.title"] = Zwei(g, kapitel_en.GRUPPEN_EN[g])
    (ZIEL / "chapter_groups.snbt").write_text(snbt({"chapter_groups": [{"id": kennung("gruppe", g)} for g in gruppen]}) + "\n")
    (ZIEL / "data.snbt").write_text(snbt({
        "default_autoclaim_rewards": "disabled", "default_consume_items": False, "default_quest_disable_jei": False,
        "default_quest_shape": "circle", "default_reward_team": False, "detection_delay": 20, "disable_gui": False,
        "drop_book_on_death": False, "drop_loot_crates": False,
        "emergency_items": [{"count": 2, "id": "minecraft:oak_sapling"}, {"count": 4, "id": "minecraft:bread"}, {"count": 1, "id": "stahlhimmel:chisel"}],
        "emergency_items_cooldown": 300, "fallback_locale": "en_us", "grid_scale": 0.5, "lock_message": "",
        "pause_game": False, "progression_mode": "flexible", "show_lock_icons": True, "version": 13,
    }) + "\n")
    orte = {q["name"]: (k, q) for k in KAPITEL for q in k["quests"]}
    for nr, kap in enumerate(KAPITEL):
        ordne(kap["quests"])
        kid = kennung("kapitel", kap["name"])
        sprache[f"chapter.{kid}.title"] = Zwei(kap["titel"], kapitel_en.KAPITEL_EN[kap["name"]][0])
        sprache[f"chapter.{kid}.chapter_subtitle"] = [Zwei(kap["unter"], kapitel_en.KAPITEL_EN[kap["name"]][1])]
        quests = []
        for q in kap["quests"]:
            qid = kennung("quest", q["name"])
            sprache[f"quest.{qid}.title"] = Zwei(q["titel"], EN[q["name"]][0])
            de, en = hinweise(kap, q, orte)
            sprache[f"quest.{qid}.quest_desc"] = (absaetze(q["text"]) + aufbaubild(q, 0) + de, absaetze(EN[q["name"]][1]) + aufbaubild(q, 1) + en)
            form, groesse = FORMEN[q["art"]]
            daten = {"id": qid, "shape": form, "size": groesse, "x": float(q["x"]), "y": float(q["y"]),
                     "tasks": [aufgabe(q, i, a, sprache) for i, a in enumerate(q["aufgaben"])],
                     "rewards": [belohnung(q, i, b) for i, b in enumerate(q["lohn"])]}
            if q["name"] in QUESTBILDER:
                daten["min_width"] = BREITE + 14
            if q["nach"]:
                daten["dependencies"] = [kennung("quest", n) for n in q["nach"]]
            if q["symbol"]:
                daten["icon"] = {"id": q["symbol"]}
            if q["art"] in ("neben", "probe"):
                daten["optional"] = True
            quests.append(daten)
        (ZIEL / f"chapters/{kap['name']}.snbt").write_text(snbt({
            "autofocus_id": kennung("quest", kap["quests"][0]["name"]), "default_hide_dependency_lines": False, "default_quest_shape": "",
            "filename": kap["name"], "group": kennung("gruppe", kap["gruppe"]), "icon": {"id": kap["symbol"]}, "id": kid, "images": kapitelbild(kap, sprache), "order_index": nr,
            "quest_links": [], "quests": quests}) + "\n")
        print(f"{kap['titel']}: {len(kap['quests'])} Quests")
    def fassung(wert, en):
        if isinstance(wert, tuple):
            return wert[1 if en else 0]
        if isinstance(wert, list):
            return [fassung(w, en) for w in wert]
        return wert.en if en and isinstance(wert, Zwei) else wert

    for code in ("de_de", "de_at", "de_ch", "en_us"):
        (ZIEL / f"lang/{code}.snbt").write_text(snbt({k: fassung(v, code == "en_us") for k, v in sorted(sprache.items())}) + "\n")


if __name__ == "__main__":
    main()
