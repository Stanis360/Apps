# Kernwerk

Fabrikspiel in 2D für den PC-Browser, in Richtung Dyson Sphere Program. Du landest auf einem Planeten, baust eine Fabrik und bohrst einen Schacht bis zum Kern. Konzept: `docs/superpowers/specs/2026-12-22-kernwerk-design.md`.

**Stand: spielbar mit vier Planeten, Sternenkarte und Sternentor.** Du beginnst auf Eis- oder Lavaplanet. Nach jedem Kern bringt dich eine beladene Startrampe weiter, auch zu Wüsten- und Salzplanet. Alle Planeten laufen gleichzeitig. Zwei Bäume (52 Forschungen je Planet, 39 davon gelten überall; 12 Maschinen mit je zehn Leistungsstufen), 10 Bauteile, 26 freiwillige Meilensteine, Aufträge der Raumstation, danach endlos durch neue Sonnensysteme. Der feste Bauplan im Test erreicht auf jedem Planeten den Kern nach etwa 35 Minuten Spielzeit.

## Steuerung

| Taste / Maus | Aktion |
|---|---|
| 1 – 9 | Gebäude der gewählten Gruppe wählen |
| Q / E | Gruppe der Bauleiste wechseln |
| F | Forschung, Leistung und Meilensteine |
| M | Sternenkarte: Planet wechseln, weiterfliegen, Sternentor bauen |
| Linksklick | bauen; Förderbänder mit gedrückter Maus ziehen, auch direkt von einer Maschine aus |
| Rechtsklick (mit Auswahl) oder X | abreißen, Kosten kommen voll zurück |
| R | Band, Tunnel oder Filter drehen |
| Ziehen / WASD / Pfeiltasten | Karte verschieben |
| Mausrad | Zoom |
| C oder Mausrad-Klick | Gebäude unter der Maus noch einmal bauen, samt Einstellung |
| Strg + Z | letzten Bau oder Abriss rückgängig machen |
| G | Spieltempo 1×, 2×, 3× |
| P | Statistik: Strom und Waren der letzten zehn Minuten |
| O | Aufträge der Raumstation |
| T | Ton an oder aus |
| U | Bedienung ausblenden, für freie Sicht |
| H | alle Tasten anzeigen |
| Leertaste | Pause |
| Esc | Auswahl aufheben |

Strom fließt nur im Umkreis von Strommasten. Masten, deren Kreise sich berühren, teilen sich ihren Strom. Ab 13 Rohren Tiefe gibt es das Umspannwerk mit doppelter Reichweite, ab 30 Rohren den Taktgeber, der Nachbarmaschinen schneller macht.

Ab 100 gelieferten Barren meldet sich die Raumstation und tauscht Waren aus dem Lager gegen seltene Teile und fremde Metalle. In der Gruppe „Boden“ gibt es Stahl, Beton und Warnstreifen zum Aufmalen.

Alle 200 Sekunden schlägt ein Meteorit ein. Ein Klick sammelt ihn ein. Jeder Planet hat an jedem zweiten Nachmittag sein Unwetter.

`?tempo=20` hinter der Adresse beschleunigt das Spiel zum Testen. `?gl=1` erzwingt die Texturen auch ohne Grafikkarte.

## Aufbau

- `src/daten.ts`: alle Zahlen und Texte
- `src/forschung.ts`, `src/meilensteine.ts`: beide Bäume, alle Kosten und Wirkungen, Meilensteine
- `src/karte.ts`, `src/fabrik.ts` (ein Planet), `src/reise.ts` (alle Planeten, Flug, Fracht, Boni, Sternentor), `src/speicher.ts`, `src/ziele.ts`: Regeln, ohne Browser testbar
- `src/figuren.ts`, `src/gebaeudebilder.ts`, `src/teilebilder.ts`, `src/baumbilder.ts`, `src/bilder.ts`, `src/ansicht.ts`: Zeichnung
- `src/glsl.ts`, `src/gelaende.ts`, `src/erzbilder.ts`: Böden, Flüsse, Planetenkugeln (WebGL 2) und Erze. Ohne Grafikkarte wird der schöne Boden einmal als Standbild gemalt und dann nur verschoben; ohne WebGL 2 malt `bilder.ts` ihn einfacher
- `src/roboter.ts`: Wartungsroboter, reine Zierde
- `src/statistik.ts`, `src/statistikblick.ts`, `src/ton.ts`: Statistik und Töne (ohne Klangdateien)
- `src/forschungsblick.ts`: Vollbild mit beiden Bäumen und den Meilensteinen
- `src/sternenkarte.ts`: Vollbild mit Planeten und Sternentor
- `src/auftraege.ts`, `src/auftragsblick.ts`, `src/boden.ts`: Aufträge und Bodenbeläge
- `src/bilder3d.ts`, `src/schwaden.ts`: vorgerenderte 3D-Bilder, Rauch und Funken. Fehlt ein Bild, springen die gezeichneten Figuren ein
- `render/`: 3D-Modelle (Blender als Python-Modul). Ergebnis: `public/bilder/*.webp` und `src/bilder.json`
- `src/main.ts`: Bedienung und Spielschleife

## Befehle

`npm run dev` startet lokal, `npm test` prüft die Regeln. `npm run build:artifact` baut die Fassung für den Link, danach spielt `npm run smoke` sie mit echter Maus im Browser an.

## Bilder neu rendern

Nur nötig, wenn sich ein Modell in `render/` ändert. Braucht Python 3.11 mit `pip install bpy==4.5.18 pillow numpy`, keine Grafikkarte. Die Rohbilder landen in `/tmp/k3d`.

```
python render/rendern.py gebaeude schmelze     # ein Gebäude oder mehrere (Namen in render/modelle.py)
python render/natur_rendern.py erz eis         # erz, deko, waren, band, tunnel, boden, rover, meteor; zweites Wort filtert
python render/himmel.py                        # Weltraum, Sternentor, Schiff
python render/packen.py                        # alles in Bögen packen
node render/planeten.cjs                       # Planetenkugeln nach /tmp (Entwicklungsserver auf 5199 nötig), danach als public/bilder/planet_*.webp sichern
```
