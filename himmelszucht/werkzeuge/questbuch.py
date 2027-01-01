"""Schreibt das Questbuch (FTB Quests) aus den Kapiteldateien in werkzeuge/kapitel/.

Aufruf: python3 werkzeuge/questbuch.py [items.json]
Mit einer Liste aller Item-Ids prüft das Skript auch, ob es jedes Item im Pack gibt.

Rohstoffe und Strom kommen aus austauschbaren Wegen (werkzeuge/wege/). Jeder Weg bringt sein eigenes Kapitel mit
und sagt, welche seiner Quests welchen Meilenstein im Hauptweg erfüllt. Wie man einen dazunimmt, steht im README.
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
    "wahl": ("octagon", 1.75),
    "meilenstein": ("pentagon", 1.75),
}
TAGS = HIER.parent / "overrides/kubejs/data/himmelszucht/tags/item"
BILDER = HIER.parent / "overrides/kubejs/assets/himmelszucht/textures/bild"
WEGLISTE = HIER.parent / "overrides/kubejs/startup_scripts/wege.js"
# Welche Items eines Wegs in welchen Sammel-Tag gehören. Rezepte des Packs benutzen nur diese Tags.
WEG_TAGS = {"kern_5": "rohstoff_stufe_5", "stern": "himmelsrest", "herz_5": "strom_stufe_5"}


def kennung(*teile):
    """Feste 16-stellige Id, damit der Fortschritt bei Updates erhalten bleibt."""
    zahl = int.from_bytes(hashlib.sha256("/".join(teile).encode()).digest()[:8], "big")
    return f"{(zahl & 0x7FFFFFFFFFFFFFFF) | 1:016X}"


class Kapitel:
    def __init__(self, name, titel, untertitel, symbol, gruppe):
        self.name, self.titel, self.untertitel = name, titel, untertitel
        self.symbol, self.gruppe, self.quests = symbol, gruppe, []
        self.weg = None

    def wahl(self, art, titel, x, y, text, nach, lohn=10):
        """Die Frage nach dem Weg. Daneben steht für jeden Weg dieser Art eine Quest zum Abhaken."""
        self.quest(f"wahl_{art}", titel, x, y, [("haken", "Verstanden")], text, nach, [lohn], "info",
                   "minecraft:compass")
        wege = [w for w in lade_wege() if w["art"] == art]
        for nr, weg in enumerate(wege):
            self.quest(f"weg_{weg['name']}", weg["titel"], x + 2, y + 1.25 * (nr - (len(wege) - 1) / 2),
                       [("haken", "Diesen Weg gehe ich")], weg["text"], nach, weg.get("lohn", ()), "wahl",
                       weg["symbol"], unter=weg["unter"], bild=weg["name"])

    def meilenstein(self, name, titel, x, y, text, nach, lohn, symbol):
        """Erfüllt sich selbst, sobald irgendein Weg so weit ist.

        Die passende Quest im Kapitel des Wegs vergibt dafür unsichtbar eine Stufe an das Team.
        nach ist die Quest davor oder "rohstoff" bzw. "strom" für die Wahl selbst.
        Eine Quest ganz ohne Aufgabe ginge nicht: FTB Quests hält sie sofort für erledigt.
        """
        wege = [f"weg_{w['name']}" for w in lade_wege() if w["art"] == nach] if nach in ("rohstoff", "strom") else nach
        self.quest(name, titel, x, y, [("stufe", name)], text, wege, lohn, "meilenstein", symbol,
                   eine_reicht=nach is not wege)

    def quest(self, name, titel, x, y, aufgaben, text, nach=(), lohn=(), art="neben", symbol=None, unter=None,
              eine_reicht=False, versteckt=False, ohne_linie=False, bild=None, heimat=None):
        """aufgaben: "id", ("id", anzahl), ("haken", text), ("fort", fortschritt[, titel]), ("jagd", wesen, anzahl), ("welt", dimension).

        bild: Name einer Datei in assets/himmelszucht/textures/bild (16:9), sie steht dann über dem Text.
        heimat: Kapitel, in dem die Quest früher stand. Aufgaben und Belohnungen behalten damit ihre Kennung.
        """
        self.quests.append(dict(name=name, titel=titel, x=x, y=y, aufgaben=aufgaben, text=text,
                                nach=[nach] if isinstance(nach, str) else list(nach), lohn=list(lohn), art=art,
                                symbol=symbol, unter=unter, eine_reicht=eine_reicht, versteckt=versteckt,
                                ohne_linie=ohne_linie, bild=bild, heimat=heimat))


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
    ident = kennung("aufgabe", quest["heimat"] or kap.name, quest["name"], str(nr))
    if isinstance(roh, str):
        roh = (roh, 1)
    if roh[0] == "haken":
        sprache[f"task.{ident}.title"] = roh[1]
        return {"id": ident, "type": "checkmark"}
    if roh[0] == "fort":
        if len(roh) > 2:
            sprache[f"task.{ident}.title"] = roh[2]
        return {"advancement": roh[1], "criterion": "", "id": ident, "type": "advancement"}
    if roh[0] == "jagd":
        return {"entity": roh[1], "id": ident, "type": "kill", "value": Lang(roh[2])}
    if roh[0] == "stufe":
        sprache[f"task.{ident}.title"] = "Dein eigenes Sonnensystem" if roh[1].startswith("trophaee_") else "Kommt aus dem Kapitel deines Wegs"
        return {"id": ident, "stage": f"himmelszucht_{roh[1]}", "team_stage": True, "type": "gamestage"}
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
    ident = kennung("lohn", quest["heimat"] or kap.name, quest["name"], str(nr))
    if isinstance(roh, int):
        return {"id": ident, "type": "xp", "xp": roh}
    if isinstance(roh, str):
        roh = (roh, 1)
    if roh[0] == "stufe":
        return {"auto": "invisible", "id": ident, "stage": f"himmelszucht_{roh[1]}", "team_reward": True,
                "type": "gamestage"}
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
    # Reihenfolge im Buch: Hauptweg, die gewählten Wege, Freiwilliges
    haupt = [k for k in alle if k.gruppe == "Himmelszucht"]
    return haupt + [wegkapitel(w) for w in lade_wege()] + [k for k in alle if k not in haupt]


# Zeilen, die unter jedem Questtext stehen, der sie braucht: was selbst abzuhaken ist, welche Quest aus einem
# anderen Kapitel noch fehlt und was genau zu tun ist, damit ein Meilenstein grün wird.
HINWEISE = {
    "de": {
        "haken": "&6Selbst abhaken:&r Klick oben unter „Aufgaben“ auf den grauen Haken, sobald das stimmt: &b{0}&r.",
        "gelesen": "&6Selbst abhaken:&r Klick oben unter „Aufgaben“ auf den grauen Haken.",
        "vorher": "&6Wird erst grün nach:&r {0}.",
        "wahl": "&6Vorher:&r Hak einen dieser Wege ab: {0}. Links im Buch erscheint dann sein Kapitel.",
        "so_gehts": "&6So wird die Quest grün:&r Erledige im Kapitel deines Wegs die passende Quest.",
        "weg": "&b{0}:&r „{1}“. {2}",
        "weg_haken": "&b{0}:&r „{1}“. {2} Hak die Quest dann dort ab.",
        "danach": "&6Danach geht es weiter mit:&r {0}.",
        "ort": "„{0}“ ({1})", "hier": "„{0}“", "und": " und ", "oder": " oder ",
    },
    "en": {
        "haken": "&6Tick this off yourself:&r Click the grey tick under “Tasks” above as soon as this is true: &b{0}&r.",
        "gelesen": "&6Tick this off yourself:&r Click the grey tick under “Tasks” above.",
        "vorher": "&6Only turns green after:&r {0}.",
        "wahl": "&6First:&r Tick off one of these paths: {0}. Its chapter then appears on the left of the book.",
        "so_gehts": "&6How to turn this quest green:&r Complete the matching quest in the chapter of your path.",
        "weg": "&b{0}:&r “{1}”. {2}",
        "weg_haken": "&b{0}:&r “{1}”. {2} Then tick the quest off there.",
        "danach": "&6This also unlocks:&r {0}.",
        "ort": "“{0}” ({1})", "hier": "“{0}”", "und": " and ", "oder": " or ",
    },
}


# Bei diesen Haken gibt es nichts zu tun außer lesen.
GELESEN = ("Verstanden", "Gemerkt", "Gut zu wissen", "Auch gut zu wissen")


def hinweise(kap, quest, orte, satz, t):
    """Die Zusatzzeilen einer Quest. orte: Name -> (Kapitel, Quest), satz: Vorlagen, t: Übersetzung eines Textes."""
    def ort(name):
        anderes, q = orte[name]
        return satz["hier"].format(t(q["titel"])) if anderes is kap else satz["ort"].format(t(q["titel"]), t(anderes.titel))

    def liste(namen, wort):
        teile = [ort(n) for n in namen]
        return wort.join([", ".join(teile[:-1]), teile[-1]]) if len(teile) > 1 else teile[0]

    zeilen = []
    # Bei der ersten Quest eines Wegs ist die Wahl schon getroffen, sonst wäre sie nicht zu sehen.
    if quest["eine_reicht"]:
        zeilen.append(satz["wahl"].format(liste(quest["nach"], satz["oder"])))
    elif any(orte[n][0] is not kap for n in quest["nach"]) and not (kap.weg and quest is kap.quests[0]):
        zeilen.append(satz["vorher"].format(liste(quest["nach"], satz["und"])))
    if quest["art"] == "meilenstein":
        zeilen += ["", satz["so_gehts"]]
        for weg in lade_wege():
            if quest["name"] in weg["meilensteine"]:
                ziel = orte[weg["meilensteine"][quest["name"]]][1]
                vorlage = "weg_haken" if any(a[0] == "haken" for a in ziel["aufgaben"]) else "weg"
                zeilen.append(satz[vorlage].format(t(weg["titel"]), t(ziel["titel"]), t(weg["so_gehts"][quest["name"]])))
    for a in quest["aufgaben"]:
        if a[0] == "haken":
            zeilen.append(satz["gelesen" if quest["art"] == "wahl" or a[1] in GELESEN else "haken"].format(t(a[1])))
    if kap.weg:
        stufen = [s for s, name in kap.weg["meilensteine"].items() if name == quest["name"]]
        if stufen:
            zeilen.append(satz["danach"].format(liste(stufen, satz["und"])))
    return [""] + zeilen if zeilen and zeilen[0] else zeilen


WEGE = []


def lade_wege():
    """Alle Dateien in werkzeuge/wege/, in der Reihenfolge ihrer Namen."""
    if not WEGE:
        for datei in sorted((HIER / "wege").glob("*.py")):
            spez = importlib.util.spec_from_file_location(datei.stem, datei)
            modul = importlib.util.module_from_spec(spez)
            spez.loader.exec_module(modul)
            WEGE.append(modul.WEG | {"kapitel": modul.kapitel})
    return WEGE


def wegkapitel(weg):
    kap = Kapitel(f"weg_{weg['name']}", weg["titel"], weg["unter"], weg["symbol"],
                  {"rohstoff": "Dein Weg zu Rohstoffen", "strom": "Dein Weg zu Strom"}[weg["art"]])
    kap.weg = weg
    weg["kapitel"](kap.quest)
    for stufe, name in weg["meilensteine"].items():
        next(q for q in kap.quests if q["name"] == name)["lohn"].append(("stufe", stufe))
    # Wer den letzten Meilenstein schafft, hat den Weg für die Trophäenhalle ganz geschafft.
    letzter = {"rohstoff": "stern", "strom": "strom5"}[weg["art"]]
    next(q for q in kap.quests if q["name"] == weg["meilensteine"][letzter])["lohn"].append(("stufe", f"ganz_{weg['name']}"))
    # Die erste Quest erscheint mit der Wahl, alle anderen hängen an ihr.
    kap.quests[0]["nach"] = [f"weg_{weg['name']}"]
    return kap


def schreibe_tags():
    shutil.rmtree(TAGS, ignore_errors=True)
    TAGS.mkdir(parents=True)
    for schluessel, tag in WEG_TAGS.items():
        werte = [{"id": w["items"][schluessel], "required": False} for w in lade_wege() if schluessel in w["items"]]
        (TAGS / f"{tag}.json").write_text(json.dumps({"values": werte}, indent=2) + "\n")


def schreibe_wegliste():
    """Für den Himmelswürfel (41_himmelswuerfel.js) und die Trophäen (42_trophaeen.js)."""
    liste = [{"name": w["name"], "mod": w["symbol"].split(":")[0], "art": w["art"], "titel": w["titel"], "farbe": w["farbe"]} for w in lade_wege()]
    WEGLISTE.write_text("// Geschrieben von werkzeuge/questbuch.py, nicht von Hand ändern.\n"
                        f"global.himmelszuchtWege = {json.dumps(liste, ensure_ascii=False, indent=2)}\n")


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
                if ident not in ("haken", "jagd", "welt", "fort", "stufe") and items and ident not in items:
                    fehler.append(f"{q['name']}: Item fehlt: {ident}")
    for kap in alle:
        for q in kap.quests:
            if q["bild"] and not (BILDER / f"{q['bild']}.png").exists():
                fehler.append(f"{q['name']}: Bild {q['bild']}.png fehlt")
            if kap.weg and q is not kap.quests[0] and not {p["name"] for p in kap.quests} & set(q["nach"]):
                fehler.append(f"{q['name']}: wäre auch ohne Wahl des Wegs zu sehen")
            if q["art"] == "meilenstein":
                fehler += [f"{w['name']}: so_gehts für {q['name']} fehlt" for w in lade_wege()
                           if q["name"] in w["meilensteine"] and q["name"] not in w["so_gehts"]]
                art = "strom" if q["name"].startswith("strom") else "rohstoff"
                fehler += [f"{w['name']}: Meilenstein {q['name']} fehlt" for w in lade_wege()
                           if w["art"] == art and q["name"] not in w["meilensteine"]]
            fehler += [f"{q['name']}: unbekannte Vorgängerin {n}" for n in q["nach"] if n not in bekannt]
    if fehler:
        raise SystemExit("\n".join(fehler))


def uebersetze(sprache, alle):
    """Ersetzt jede deutsche Zeile durch die englische und hängt an beide Sprachen die Hinweise an.

    Fehlt eine Übersetzung oder ist eine übrig, bricht das Skript ab.
    """
    tabelle = json.loads((HIER / "englisch.json").read_text())
    benutzt, fehlt = set(), []

    def zeile(text):
        if not text or text.startswith("{image"):
            return text
        benutzt.add(text)
        if text not in tabelle:
            fehlt.append(text)
        return tabelle.get(text, text)

    ergebnis = {k: [zeile(z) for z in v] if isinstance(v, list) else zeile(v) for k, v in sprache.items()}
    orte = {q["name"]: (kap, q) for kap in alle for q in kap.quests}
    for kap in alle:
        for q in kap.quests:
            text = f"quest.{kennung('quest', q['name'])}.quest_desc"
            ergebnis[text] += hinweise(kap, q, orte, HINWEISE["en"], zeile)
            sprache[text] = sprache[text] + hinweise(kap, q, orte, HINWEISE["de"], lambda z: z)
    if fehlt or set(tabelle) - benutzt:
        raise SystemExit("\n".join([f"ohne Übersetzung: {z}" for z in fehlt]
                                   + [f"Übersetzung ohne Text: {z}" for z in tabelle if z not in benutzt]))
    return ergebnis


def main():
    items = set(json.loads(Path(sys.argv[1]).read_text())["items"]) if len(sys.argv) > 1 else set()
    alle = lade_kapitel()
    pruefe(alle, items)
    schreibe_tags()
    schreibe_wegliste()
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
        "emergency_items_cooldown": 300, "fallback_locale": "en_us", "grid_scale": 0.5, "lock_message": "",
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
            if q["bild"]:
                zeilen = [f"{{image:himmelszucht:textures/bild/{q['bild']}.png width:192 height:108 align:center}}", ""] + zeilen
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
            if q["art"] in ("neben", "probe", "info", "wahl"):
                daten["optional"] = True
            if q["ohne_linie"]:
                daten["hide_dependency_lines"] = True
            if q["versteckt"]:
                daten["hide_until_deps_visible"] = True
            if kap.weg:
                daten["hide_until_deps_complete" if q is kap.quests[0] else "hide_until_deps_visible"] = True
            quests.append(daten)
        (ZIEL / f"chapters/{kap.name}.snbt").write_text(snbt({
            "autofocus_id": kennung("quest", kap.quests[0]["name"]), "default_hide_dependency_lines": False, "default_quest_shape": "", "filename": kap.name,
            "group": kennung("gruppe", kap.gruppe), "icon": {"id": kap.symbol}, "id": kid, "order_index": nr,
            "quest_links": [], "quests": quests}) + "\n")
        print(f"{kap.titel}: {len(kap.quests)} Quests")

    # Geschrieben wird das Questbuch auf Deutsch. Die Übersetzung steht Zeile für Zeile in englisch.json.
    englisch = uebersetze(sprache, alle)
    for code, texte in (("de_de", sprache), ("de_at", sprache), ("de_ch", sprache), ("en_us", englisch)):
        (ZIEL / f"lang/{code}.snbt").write_text(snbt(dict(sorted(texte.items()))) + "\n")


if __name__ == "__main__":
    main()
