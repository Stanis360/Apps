# Kernwerk

Fabrikspiel in 2D für den PC-Browser, in Richtung Dyson Sphere Program. Du landest auf einem Planeten, baust eine Fabrik und bohrst einen Schacht bis zum Kern. Konzept: `docs/superpowers/specs/2026-12-22-kernwerk-design.md`.

**Stand: spielbar mit Forschung.** Zwei Bäume (52 Forschungen je Planet, 12 Maschinen mit je fünf Leistungsstufen), 27 Gebäude, 7 Bauteile, 16 freiwillige Meilensteine, danach endlos. Eisplanet und Lavaplanet, je ein Spielstand im Browser. Der feste Bauplan im Test erreicht den Kern nach etwa 35 Minuten Spielzeit. Mit derselben kleinen Fabrik und einem Labor dauern alle 44 festen Forschungen danach gut drei Stunden.

## Steuerung

| Taste / Maus | Aktion |
|---|---|
| 1 – 9 | Gebäude der gewählten Gruppe wählen |
| Q / E | Gruppe der Bauleiste wechseln |
| F | Forschung, Leistung und Meilensteine |
| Linksklick | bauen; Förderbänder mit gedrückter Maus ziehen, auch direkt von einer Maschine aus |
| Rechtsklick (mit Auswahl) oder X | abreißen, Kosten kommen voll zurück |
| R | Band, Tunnel oder Filter drehen |
| Ziehen / WASD / Pfeiltasten | Karte verschieben |
| Mausrad | Zoom |
| Leertaste | Pause |
| Esc | Auswahl aufheben |

`?tempo=20` hinter der Adresse beschleunigt das Spiel zum Testen.

## Aufbau

- `src/daten.ts`: alle Zahlen und Texte
- `src/forschung.ts`, `src/meilensteine.ts`: beide Bäume, alle Kosten und Wirkungen, Meilensteine
- `src/karte.ts`, `src/fabrik.ts`, `src/speicher.ts`, `src/ziele.ts`: Regeln, ohne Browser testbar
- `src/figuren.ts`, `src/gebaeudebilder.ts`, `src/teilebilder.ts`, `src/baumbilder.ts`, `src/bilder.ts`, `src/ansicht.ts`: Zeichnung
- `src/forschungsblick.ts`: Vollbild mit beiden Bäumen und den Meilensteinen
- `src/main.ts`: Bedienung und Spielschleife

## Befehle

`npm run dev` startet lokal, `npm test` prüft die Regeln. `npm run build:artifact` baut die Fassung für den Link, danach spielt `npm run smoke` sie mit echter Maus im Browser an.
