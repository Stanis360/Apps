"""Schreibt das Questbuch (FTB Quests) aus den Kapiteldateien in werkzeuge/quests/.

Aufruf: python3 werkzeuge/questbuch.py [items.json] [--quelle ordner] [--ziel ordner] [--nur-pruefen]
items.json kommt aus „testserver.sh export“. Ohne die Datei bleibt ungeprüft, ob es alle Items gibt.

Jede Datei NN_name.py ist ein Kapitel, die Nummer bestimmt die Reihenfolge:

    from questbuch import *

    k = Kapitel("ankunft", ("Ankunft", "Arrival"), symbol="minecraft:lantern", gruppe=("Der Bunker", "The Bunker"),
                unter=("Die ersten Minuten", "The first few minutes"))
    k.quest("aufwachen", ("Aufwachen", "Waking Up"), (0, 0), [Haken(("Umgesehen", "Looked around"))],
            ("Absatz eins.\\nAbsatz zwei.", "Paragraph one.\\nParagraph two."), symbol="minecraft:torch")
    k.quest("stein", ("Stein", "Stone"), (2, 0), [Item("minecraft:cobblestone", 16)], ("…", "…"),
            nach="aufwachen", lohn=[Item("minecraft:bread", 4), Erfahrung(10)])

Meist legt das Werkzeug die Quests selbst aus: k.neu(name, titel, aufgaben, text, nach=…) ist wie k.quest, nur ohne Ort. Der erste Vorgänger
aus demselben Kapitel ist der Ast, an dem die Quest hängt, der Hauptweg läuft gerade nach rechts, Nebenwege wachsen abwechselnd nach unten und oben.

tuerpreis("mechanik") liefert als Paar, was die Tür der Halle frisst, frisch aus der Mod.

Texte sind immer Paare (deutsch, englisch) mit gleich vielen Absätzen. Farben wie bei FTB: &6 gold, &l fett, &r zurück.
Der Name einer Quest legt ihre Id fest. Wer ihn ändert, löscht den Spielern den Fortschritt dieser Quest.
Vorgänger aus anderen Kapiteln gehen auch, sie erscheinen als Hinweis unter dem Text statt als Linie.
"""
import argparse
import hashlib
import json
import math
import re
import runpy
import sys
from dataclasses import dataclass, field
from itertools import combinations
from pathlib import Path

__all__ = ["Kapitel", "Item", "Haken", "Fortschritt", "Besuch", "Erfahrung", "tuerpreis"]

PACK = Path(__file__).resolve().parent.parent
DEUTSCH, ENGLISCH = ("de_de", "de_at", "de_ch"), ("en_us",)
# Art der Quest: Form, Größe, freiwillig
ARTEN = {
    "haupt": ("square", 1.25, False),
    "halle": ("hexagon", 1.75, False),
    "ziel": ("gear", 2.25, False),
    "neben": ("circle", 1.0, True),
    "wissen": ("rsquare", 0.9, True),
}


# ---- Bausteine der Kapiteldateien

@dataclass
class Item:
    id: str
    anzahl: int = 1
    titel: tuple | None = None          # nur bei Aufgaben: eigener Name statt des Gegenstands
    abgeben: bool = False               # nur bei Aufgaben: Ware wird verbraucht


@dataclass
class Haken:
    titel: tuple


@dataclass
class Fortschritt:
    id: str
    titel: tuple


@dataclass
class Besuch:
    dimension: str
    titel: tuple | None = None


@dataclass
class Erfahrung:
    punkte: int


@dataclass
class Quest:
    name: str
    titel: tuple
    ort: tuple
    aufgaben: list
    text: tuple
    nach: list
    lohn: list
    art: str
    symbol: str | None
    unter: tuple | None
    eine_reicht: bool
    ohne_linie: bool
    versteckt: bool

    @property
    def groesse(self):
        return ARTEN[self.art][1]


@dataclass
class Kapitel:
    name: str
    titel: tuple
    symbol: str
    gruppe: tuple
    unter: tuple | None = None
    quests: list = field(default_factory=list)

    def __post_init__(self):
        ALLE.append(self)

    def quest(self, name, titel, ort, aufgaben, text, *, nach=(), lohn=(), art="haupt", symbol=None, unter=None,
              eine_reicht=False, ohne_linie=False, versteckt=False):
        self.quests.append(Quest(name, titel, ort, list(aufgaben), text, [nach] if isinstance(nach, str) else list(nach), list(lohn),
                                 art, symbol, unter, eine_reicht, ohne_linie, versteckt))

    def neu(self, name, titel, aufgaben, text, **rest):
        """Wie quest, der Ort ergibt sich aus dem Vorgänger."""
        self.quest(name, titel, None, aufgaben, text, **rest)

    def auslegen(self, breit=2.25, hoch=1.75):
        """Verteilt alle Quests ohne Ort als Baum, bei dem sich nichts überschneidet."""
        namen, kinder = {q.name: q for q in self.quests if not q.ort}, {}
        for q in namen.values():
            kinder.setdefault(next((v for v in q.nach if v in namen), None), []).append(q)

        def stapeln(aeste, belegt, wo, ab):
            """Hängt Äste untereinander in die Spalten ab „ab“. belegt: Spalte -> (oben, unten)."""
            aeste = sorted(aeste, key=lambda a: a.art not in ("haupt", "halle", "ziel"))
            for i, q in enumerate(aeste):
                sub, orte = ast(q)
                sub = {s + ab: w for s, w in sub.items()}
                gemeinsam = sub.keys() & belegt.keys()
                if not gemeinsam:
                    y = 0
                elif i % 2:
                    y = max(belegt[s][1] + hoch - sub[s][0] for s in gemeinsam)
                else:
                    y = min(belegt[s][0] - hoch - sub[s][1] for s in gemeinsam)
                for s, (o, u) in sub.items():
                    alt = belegt.get(s, (o + y, u + y))
                    belegt[s] = (min(alt[0], o + y), max(alt[1], u + y))
                wo |= {n: (x + ab, y2 + y) for n, (x, y2) in orte.items()}
            return belegt, wo

        def ast(q):
            unten, orte = stapeln(kinder.get(q.name, []), {}, {}, 1)
            return {0: (0, 0)} | unten, {q.name: (0, 0)} | orte

        for n, (x, y) in stapeln(kinder.get(None, []), {}, {}, 0)[1].items():
            namen[n].ort = (x * breit, y)


ALLE: list[Kapitel] = []


def aufzaehlung(teile, und):
    """„a, b und c“"""
    return und.join([", ".join(teile[:-1]), teile[-1]] if teile[1:] else teile)


def tuerpreis(halle):
    """(deutsch, englisch): was die Tür frisst, zum Beispiel „256 Eisenplatte und 256 Kupferdraht“."""
    daten = PACK.parent / "bunkerwerk/src/generated/resources"
    preis = next(h["preis"] for h in json.loads((daten / "bunkerwerk/inhalt.json").read_text("utf8"))["hallen"] if h["id"] == halle)
    vanille = {"iron_ingot": ("Eisenbarren", "Iron Ingot"), "copper_ingot": ("Kupferbarren", "Copper Ingot"), "glass": ("Glas", "Glass"),
               "cobblestone": ("Bruchstein", "Cobblestone")}
    aus = []
    for s, (sprache, und) in enumerate((("de_de", " und "), ("en_us", " and "))):
        worte = json.loads((daten / f"assets/bunkerwerk/lang/{sprache}.json").read_text("utf8"))
        teile = []
        for p in preis:
            raum, name = p["item"].split(":")
            wort = vanille[name][s] if raum == "minecraft" else worte.get(f"item.{raum}.{name}") or worte[f"block.{raum}.{name}"]
            teile.append(f"&6{p['anzahl']}× {wort}&r")
        aus.append(aufzaehlung(teile, und))
    return tuple(aus)


def absaetze(text):
    return [" ".join(z.split()) for z in text.strip().split("\n") if z.strip()]


# ---- Prüfen

def abstand(p, a, b):
    """Abstand des Punkts p von der Strecke a-b."""
    dx, dy = b[0] - a[0], b[1] - a[1]
    t = max(0, min(1, ((p[0] - a[0]) * dx + (p[1] - a[1]) * dy) / (dx * dx + dy * dy or 1)))
    return math.hypot(p[0] - a[0] - t * dx, p[1] - a[1] - t * dy)


def kreuzt(a, b, c, d):
    def seite(p, q, r):
        return (q[0] - p[0]) * (r[1] - p[1]) - (q[1] - p[1]) * (r[0] - p[0])
    return seite(a, b, c) * seite(a, b, d) < -1e-9 and seite(c, d, a) * seite(c, d, b) < -1e-9


def pruefe(items):
    fehler, wo = [], {}
    for k in ALLE:
        k.auslegen()

    def paar(ort, text, muss=True):
        if text is None and not muss:
            return
        if not (isinstance(text, tuple) and len(text) == 2 and all(isinstance(t, str) and t.strip() for t in text)):
            fehler.append(f"{ort}: braucht (deutsch, englisch), ist {text!r}")
        elif re.search(r"&(?![0-9a-fk-or&#])", text[0] + text[1]):
            fehler.append(f"{ort}: „&“ ohne Farbbuchstaben, für das Zeichen selbst \\\\& schreiben")

    def item(ort, name):
        if items and name not in items:
            fehler.append(f"{ort}: Item gibt es nicht: {name}")

    for k in ALLE:
        paar(k.name, k.titel), paar(k.name, k.gruppe), paar(k.name, k.unter, False), item(k.name, k.symbol)
        for q in k.quests:
            hier = f"{k.name}/{q.name}"
            if q.name in wo:
                fehler.append(f"{hier}: Name schon in Kapitel {wo[q.name][0].name} vergeben")
            wo[q.name] = (k, q)
            if q.art not in ARTEN:
                raise SystemExit(f"{hier}: unbekannte Art {q.art}")
            paar(hier, q.titel), paar(hier, q.text), paar(hier, q.unter, False)
            if isinstance(q.text, tuple) and len(q.text) == 2 and len(absaetze(q.text[0])) != len(absaetze(q.text[1])):
                fehler.append(f"{hier}: {len(absaetze(q.text[0]))} Absätze deutsch, {len(absaetze(q.text[1]))} englisch")
            if not q.aufgaben:
                fehler.append(f"{hier}: hat keine Aufgabe")
            for ding in q.aufgaben + q.lohn:
                if isinstance(ding, Item):
                    item(hier, ding.id)
                paar(hier, getattr(ding, "titel", None), isinstance(ding, (Haken, Fortschritt)))
            if q.symbol:
                item(hier, q.symbol)
            elif not any(isinstance(a, Item) for a in q.aufgaben):
                fehler.append(f"{hier}: ohne Item in den Aufgaben braucht es ein symbol")

    for k in ALLE:
        linien = []
        for q in k.quests:
            for v in q.nach:
                if v not in wo:
                    fehler.append(f"{k.name}/{q.name}: Vorgänger {v} gibt es nicht")
                elif wo[v][0] is k and not q.ohne_linie:
                    linien.append((wo[v][1], q))
        for a, b in combinations(k.quests, 2):
            if max(abs(a.ort[0] - b.ort[0]), abs(a.ort[1] - b.ort[1])) < (a.groesse + b.groesse) / 2:
                fehler.append(f"{k.name}: {a.name} und {b.name} überdecken sich")
        for a, b in linien:
            for q in k.quests:
                if q not in (a, b) and abstand(q.ort, a.ort, b.ort) < q.groesse / 2:
                    fehler.append(f"{k.name}: die Linie {a.name} – {b.name} läuft durch {q.name}")
        for (a, b), (c, d) in combinations(linien, 2):
            if len({a.name, b.name, c.name, d.name}) == 4 and kreuzt(a.ort, b.ort, c.ort, d.ort):
                fehler.append(f"{k.name}: die Linien {a.name} – {b.name} und {c.name} – {d.name} kreuzen sich")

    fertig, offen = set(), {n: [v for v in q.nach if v in wo] for n, (_, q) in wo.items()}
    while frei := [n for n, v in offen.items() if fertig.issuperset(v)]:
        fertig.update(frei)
        for n in frei:
            del offen[n]
    if offen:
        fehler.append("Diese Quests warten im Kreis aufeinander: " + ", ".join(offen))
    if fehler:
        raise SystemExit("\n".join(fehler) + f"\n{len(fehler)} Fehler, nichts geschrieben")
    return wo


# ---- Schreiben

class Lang(int):
    """Ganzzahl, die im SNBT ein L bekommt."""


def nummer(*teile):
    wert = int.from_bytes(hashlib.sha256("|".join(("bunkerwerk",) + teile).encode()).digest()[:8], "big")
    return f"{wert >> 1 or 1:016X}"


def snbt(wert, tiefe=0):
    innen, aussen = "\t" * (tiefe + 1), "\t" * tiefe
    if isinstance(wert, bool):
        return str(wert).lower()
    if isinstance(wert, Lang):
        return f"{int(wert)}L"
    if isinstance(wert, float):
        return f"{wert}d"
    if isinstance(wert, str):
        return json.dumps(wert, ensure_ascii=False)
    if isinstance(wert, dict):
        zeilen = [f"{innen}{s if re.fullmatch(r'[A-Za-z_][A-Za-z0-9_]*', s) else json.dumps(s)}: {snbt(w, tiefe + 1)}\n" for s, w in wert.items()]
        return "{\n" + "".join(zeilen) + aussen + "}" if zeilen else "{ }"
    if isinstance(wert, list):
        return "[\n" + "".join(f"{innen}{snbt(w, tiefe + 1)}\n" for w in wert) + aussen + "]" if wert else "[ ]"
    return str(wert)


def schreibe(ziel, wo):
    worte = ({}, {})
    dateien = {}

    def sage(schluessel, paar, liste=False):
        for buch, text in zip(worte, paar):
            buch[schluessel] = text if not liste else text if isinstance(text, list) else [text]

    def ding(art, q, nr, d):
        ident = nummer(art, q.name, str(nr))
        if isinstance(d, Item):
            daten = {"id": ident, "type": "item", "item": {"id": d.id, "count": 1}}
            if d.anzahl > 1:
                daten["count"] = Lang(d.anzahl) if art == "aufgabe" else d.anzahl
            if d.abgeben:
                daten["consume_items"] = True
        elif isinstance(d, Haken):
            daten = {"id": ident, "type": "checkmark"}
        elif isinstance(d, Fortschritt):
            daten = {"id": ident, "type": "advancement", "advancement": d.id, "criterion": ""}
        elif isinstance(d, Besuch):
            daten = {"id": ident, "type": "dimension", "dimension": d.dimension}
        else:
            daten = {"id": ident, "type": "xp", "xp": d.punkte}
        if art == "aufgabe" and d.titel:
            sage(f"task.{ident}.title", d.titel)
        return daten

    def hinweis(k, q):
        """Nennt Vorgänger aus anderen Kapiteln, zu denen es keine Linie gibt."""
        fremd = [wo[v] for v in q.nach if wo[v][0] is not k]
        if not fremd:
            return [], []
        return tuple(["", f"&7{vor} " + aufzaehlung([f"„{a.titel[s]} – {b.titel[s]}“" if s == 0 else f"“{a.titel[s]} – {b.titel[s]}”" for a, b in fremd], wort) + "&r"]
                     for s, (vor, wort) in enumerate((("Zuerst:", " oder " if q.eine_reicht else " und "), ("First:", " or " if q.eine_reicht else " and "))))

    gruppen = list(dict.fromkeys(k.gruppe for k in ALLE))
    sage("file.0000000000000001.title", ("Bunkerwerk", "Bunkerwerk"))
    for g in gruppen:
        sage(f"chapter_group.{nummer('gruppe', g[0])}.title", g)
    dateien["chapter_groups.snbt"] = {"chapter_groups": [{"id": nummer("gruppe", g[0])} for g in gruppen]}
    dateien["data.snbt"] = {
        "version": 13, "default_autoclaim_rewards": "disabled", "default_consume_items": False, "default_quest_disable_jei": False,
        "default_quest_shape": "circle", "default_reward_team": False, "detection_delay": 20, "disable_gui": False,
        "drop_book_on_death": False, "drop_loot_crates": False, "emergency_items_cooldown": 300, "fallback_locale": "en_us",
        "grid_scale": 0.5, "lock_message": "", "pause_game": False, "progression_mode": "flexible", "show_lock_icons": True,
    }
    for reihe, k in enumerate(ALLE):
        kid = nummer("kapitel", k.name)
        sage(f"chapter.{kid}.title", k.titel)
        if k.unter:
            sage(f"chapter.{kid}.chapter_subtitle", k.unter, True)
        quests = []
        for q in k.quests:
            qid = nummer("quest", q.name)
            form, groesse, freiwillig = ARTEN[q.art]
            sage(f"quest.{qid}.title", q.titel)
            if q.unter:
                sage(f"quest.{qid}.quest_subtitle", q.unter)
            texte = []
            for t, zusatz in zip(q.text, hinweis(k, q)):
                zeilen = [z for a in absaetze(t) for z in (a, "")][:-1]
                texte.append(zeilen + zusatz)
            sage(f"quest.{qid}.quest_desc", texte, True)
            daten = {"id": qid, "x": float(q.ort[0]), "y": float(q.ort[1]), "shape": form, "size": float(groesse),
                     "tasks": [ding("aufgabe", q, i, a) for i, a in enumerate(q.aufgaben)],
                     "rewards": [ding("lohn", q, i, a) for i, a in enumerate(q.lohn)]}
            if q.nach:
                daten["dependencies"] = [nummer("quest", v) for v in q.nach]
            if q.symbol:
                daten["icon"] = {"id": q.symbol, "count": 1}
            for an, name, wert in ((q.eine_reicht, "dependency_requirement", "one_completed"), (freiwillig, "optional", True),
                                   (q.ohne_linie, "hide_dependency_lines", True), (q.versteckt, "hide_until_deps_visible", True)):
                if an:
                    daten[name] = wert
            quests.append(daten)
        dateien[f"chapters/{k.name}.snbt"] = {
            "id": kid, "filename": k.name, "group": nummer("gruppe", k.gruppe[0]), "order_index": reihe,
            "icon": {"id": k.symbol, "count": 1}, "default_hide_dependency_lines": False, "default_quest_shape": "",
            "autofocus_id": nummer("quest", k.quests[0].name) if k.quests else "", "quest_links": [], "quests": quests}
    for sprachen, buch in ((DEUTSCH, worte[0]), (ENGLISCH, worte[1])):
        for s in sprachen:
            dateien[f"lang/{s}.snbt"] = dict(sorted(buch.items()))

    for alt in ziel.rglob("*.snbt"):                # was kein Kapitel mehr ist, verschwindet
        if alt.relative_to(ziel).as_posix() not in dateien:
            alt.unlink()
    for name, inhalt in dateien.items():
        (ziel / name).parent.mkdir(parents=True, exist_ok=True)
        (ziel / name).write_text(snbt(inhalt) + "\n", encoding="utf-8")


def main():
    leser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    leser.add_argument("items", nargs="?", type=Path)
    leser.add_argument("--quelle", type=Path, default=Path(__file__).parent / "quests")
    leser.add_argument("--ziel", type=Path, default=PACK / "overrides/config/ftbquests/quests")
    leser.add_argument("--nur-pruefen", action="store_true")
    wahl = leser.parse_args()
    sys.modules["questbuch"] = sys.modules["__main__"]      # die Kapitel sollen genau dieses Modul bekommen, nicht ein zweites
    for datei in sorted(wahl.quelle.glob("[0-9]*.py")):
        runpy.run_path(str(datei))
    if not ALLE:
        raise SystemExit(f"Keine Kapitel in {wahl.quelle}")
    items = set(json.loads(wahl.items.read_text())["items"]) if wahl.items else set()
    if items and not any(i.startswith("bunkerwerk:") for i in items):       # Export ohne unsere Mod: die eigenen Ids stehen in der Sprachdatei
        worte = json.loads((PACK.parent / "bunkerwerk/src/generated/resources/assets/bunkerwerk/lang/de_de.json").read_text("utf8"))
        items |= {"bunkerwerk:" + w.split(".")[2] for w in worte if re.fullmatch(r"(item|block)\.bunkerwerk\.\w+", w)}
    wo = pruefe(items)
    for k in ALLE:
        print(f"{k.titel[0]}: {len(k.quests)} Quests")
    if not wahl.nur_pruefen:
        schreibe(wahl.ziel, wo)
        print(f"{len(wo)} Quests in {len(ALLE)} Kapiteln geschrieben")


if __name__ == "__main__":
    main()
