# Kernwerk 3D

Kernwerk wird echtes 3D. Freigegeben von Stanis am 22.12.2026: nach dem Plan bauen, nach eigenem Ermessen erweitern, Grafik und Texturen schön machen.

## Ziel

Dasselbe Fabrikspiel, aber auf großen runden Planeten, um die man herumbauen kann. Berge lassen sich abtragen, Wasser und Lava mit Beton schließen. Alte Spielstände laufen weiter.

Nicht dabei: Steuerung am Handy, laufende Spielfigur, Mehrspieler.

## Wege

1. **three.js im Browser, eigene Ansicht, alte Regeln (gewählt).** Die Regeln in `fabrik.ts` kennen die Zeichnung nicht und bleiben. Läuft weiter über einen Link.
2. Ebene Karte in 3D: weniger Arbeit, aber kein Planet zum Umrunden.
3. Neu in Unity oder Godot: alles neu schreiben, kein einfacher Link.

## Karte und Regeln

- Baugebiet 300 x 68 Felder. `x` läuft einmal um den Planeten (`um`, `dX`, `weite` in `karte.ts`), `y` von -20 bis 47. Die Polkappen bleiben frei.
- Der alte Grundriss von 44 x 28 Feldern liegt unverändert am Ursprung. Deshalb passen alte Spielstände ohne Umrechnung.
- Außerhalb: Berge, Seen, 64 Vorkommen (ferne sind reich: doppelte Förderung), 10 Wracks.
- `Fabrik.umbau` merkt sich je Feld: unberührt, planiert oder Beton. Abtragen bringt 1 Gestein je Feld, Beton kostet 1. Beton hält auch, wenn sich Wasser oder Lava später ausbreiten.
- Tag und Nacht hängen vom Ort ab (`lichtBei`). Solarfelder rund um den Planeten liefern rund um die Uhr.
- Alle sieben Minuten fällt ein Meteorit, der sich einsammeln lässt. Er beschädigt nichts.
- Fünf neue Meilensteine.

## Ansicht (`src/welt/`)

- `kugel.ts`: Karte auf Kugel und zurück, Strahl auf Gelände.
- `gelaende.ts`: Boden, Wasser und Lava in Kacheln, ändert sich im Spiel mit.
- `modelle.ts`, `waren.ts`: alle Gebäude und Waren aus Code, je Teil eine Instanzgruppe.
- `effekte.ts`: Rauch, Funken, Staub, Wetter, Warnzeichen.
- `buehne.ts`: Zeichnen in Schritten: Bild, Umgebungsschatten, Leuchten, Abschluss mit den drei Stilen Modell, Comic und Blaupause.
- `ansicht.ts`: fügt alles für einen Planeten zusammen. `himmel.ts`: Himmel, Sonne, Sterne. `planeten.ts`: Startbildschirm, Sternenkarte, Kernansicht.
- Texturen entstehen mit `werkzeug/texturen.py` und liegen als WebP im Projekt.

Ohne WebGL 2 erscheint ein klarer Hinweis. Eine 2D-Ersatzansicht gibt es nicht mehr, weil sie den großen Planeten nicht zeigen könnte.

## Prüfen

Regeltests mit Vitest, ein Durchlauf im Browser mit echter Maus, Bilder von allen Planeten und Stilen, eine Messung mit einer großen Fabrik.
