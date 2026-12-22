# Tiefenkolonie – Endlosmodus: Immer tiefer

**Status:** freigegeben am 2026-12-22 (Stanis: „Ja, so einbauen“). Entwurf zum Antippen: https://claude.ai/artifact/NWAXoD5hGsufAYEN1fQ29t

## Ablauf

1. Frei, sobald die Kristallkönigin einmal besiegt ist. Das bleibt nach einer Neugründung so.
2. Nach jedem Boss, in beiden Schichten: „Beute sichern“ oder „Tiefer fahren“.
3. Je Tiefe eine neue Zufallshöhle mit vollen Adern, 3 Minuten, dann der Boss der Schicht. Ab Tiefe 5 kommen Brutmutter und Kristallkönigin zusammen; erst wenn beide besiegt sind, geht es weiter.
4. Fliehen geht jederzeit am Aufzug.

## Werte

- Je Tiefe Gegnerleben × 1,5 und Schaden × 1,2, malgenommen, zusätzlich zu Schicht und Gefahrenstufe. Erfahrung bleibt gleich.
- Wellen starten so stark wie zur Mitte eines normalen Einsatzes.
- Beute je Tiefe: Adern und der Boss der Schicht (25 bzw. 40 Erz, Königin dazu 15 Leuchterz). Der zweite Boss bringt keine Extra-Beute. Boni aus Gefahr und Reichen Adern gelten auf alles.
- Tod kostet die Hälfte der ganzen Beute.

## Was mitkommt

Level, Karten, Leben, Beute, Schild, Zähler abgebauter Adern, Zweite Chance (falls noch da), Größe des Käferrudels (geheilt, mindestens die Startgröße). Geschütze, liegende Kristalle und Eier bleiben zurück.

## Speichern

Besiegte Bosse und Rekorde zählen sofort beim Sieg. Rekorde je Klasse und Schicht unter `tiefenkolonie.endlos`; „Zurücksetzen“ löscht sie. Die Beute gibt es wie bisher erst am Ende des Laufs.

## Prüfung der Werte

Automatischer Testspieler (weicht aus, sammelt Kristalle, unverwundbar), Schicht 1, ohne Gefahr, je Tiefe ein Lauf mit geschätztem Level. Gemessen wurde, wie viel Prozent des maximalen Lebens er pro Sekunde verloren hätte:

| Klasse | Tiefe 1 | Tiefe 3 | Tiefe 5 | Tiefe 7 | Tiefe 9 |
|---|---|---|---|---|---|
| Soldat | 2,7 | 2,8 | 19 | 36 | 61 |
| Ingenieur | 2,6 | 13 | 24 | 23 | 23 |
| Geologe | 5,5 | 1,5 | 3,7 | 11 | 4,8 |
| Tank | 0,7 | 0 | 0,1 | 0 | 0,1 |

Der Testspieler spielt schlechter als ein Mensch, und Einzelläufe streuen stark. Offen: Der Tank stirbt mit viel Koloss kaum, schafft ab Tiefe 5 aber den Boss nicht mehr. Wenn sich das beim Spielen bestätigt, wäre ein Boss, der mit der Zeit wütender wird, der einfachste Ausgleich. Käferzähmer und Brenner wurden nicht gemessen.

## Wege, die geprüft wurden

- **Nur Gefahrenstufen (+25 % je Stufe, gleichmäßig):** Level-up-Boni wachsen schneller, der Lauf würde nie enger.
- **Eigener Modus im Menü:** getrennt vom normalen Einsatz, verliert die Entscheidung nach dem Boss.
- **Weiterfahren nach dem Boss (gewählt).**
