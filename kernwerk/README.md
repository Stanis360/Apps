# Kernwerk

Fabrikspiel in 3D für den PC-Browser, in Richtung Dyson Sphere Program. Du landest auf einem runden Planeten, baust rundherum eine Fabrik und bohrst einen Schacht bis zum Kern. Konzept: `docs/superpowers/specs/2026-12-22-kernwerk-design.md`, Umbau auf 3D: `docs/superpowers/specs/2026-12-22-kernwerk-3d-design.md`.

**Stand: spielbar mit acht Planeten, Sternentor und Sternenhülle.** Du beginnst auf Eis- oder Lavaplanet. Nach jedem Kern bringt dich eine beladene Startrampe weiter, auch zu Wüsten- und Salzplanet. Hinter dem Sternentor liegen Pilz-, Kristall-, Sturm- und Ruinenplanet mit eigenen Erzen, Maschinen und Kraftwerken. Dort schießen Sonnenkatapulte Bauteile zu einer Hülle aus 18 Segeln um die Sonne. Danach wechseln sich Systeme mit Tor und mit Hülle endlos ab. Alle Planeten laufen gleichzeitig. Zwei Bäume (65 Forschungen je Planet; der Ast „Sterne“ erscheint hinter dem Tor), 13 Bauteile, 37 freiwillige Meilensteine. Jeder Planet hat 300 × 68 Felder. Berge lassen sich abtragen (bringt Gestein), Wasser, Lava und Treibsand mit Beton schließen (kostet Gestein). Zehn Wracks liegen verstreut, ab und zu schlägt ein Meteorit ein. Der feste Bauplan im Test erreicht auf jedem Planeten den Kern.

Der **Probeflug** (Startbildschirm oder Einstellungen) zeigt die vier Planeten hinter dem Tor sofort, mit allem erforscht. Er wird nie gespeichert und lässt das eigene Spiel unverändert.

## Steuerung

| Taste / Maus | Aktion |
|---|---|
| 1 – 9 | Gebäude der gewählten Gruppe wählen |
| Q / E | Gruppe der Bauleiste wechseln |
| F | Forschung, Leistung und Meilensteine |
| M | Sternenkarte: Planet wechseln, weiterfliegen, Sternentor und Sternenhülle |
| Linksklick | bauen; Förderbänder mit gedrückter Maus ziehen, auch direkt von einer Maschine aus |
| Rechtsklick (mit Auswahl) oder X | abreißen, Kosten kommen voll zurück |
| R | Band, Tunnel oder Filter drehen |
| Ziehen / WASD / Pfeiltasten | Planet drehen |
| Rechte Maustaste ziehen | Blick drehen und neigen |
| Mausrad | Zoom, von ganz nah bis zum ganzen Planeten |
| N / H | ganzer Planet / zurück zur Landekapsel |
| O | Einstellungen: Stil, Qualität, Geräusche, Musik |
| U | Fotomodus ohne Tafeln |
| C oder Mausrad-Klick | Gebäude unter der Maus noch einmal bauen, samt Einstellung |
| Strg + Z | Bauen oder Abreißen rückgängig machen |
| G | Spieltempo einfach, doppelt, dreifach |
| P | Statistik: Strom der letzten zehn Minuten, Waren je Minute |
| J | Aufträge aus dem All |
| T | Ton an oder aus |
| ? | alle Tasten |
| L | Namen über allen Erzen zeigen oder verstecken |
| Leertaste | Pause |
| Esc | Auswahl aufheben |

Strom fließt nur im Umkreis von Strommasten. Masten, deren Kreise sich berühren, teilen sich ihren Strom. Das **Umspannwerk** (ab 13 Rohren Tiefe) reicht doppelt so weit. Der **Taktgeber** (ab Rohr 30) beschleunigt Maschinen direkt daneben, zwei davon verdoppeln ihr Tempo. **Laternen** leuchten nachts. In **Wohnkuppeln** (ab Rohr 8) leben je 12 Siedler: Sie brauchen Strom und Folie aus dem Lager, laufen draußen herum und machen zusammen alle Maschinen des Planeten bis zu 50 % schneller. Wer 50 Barren geliefert hat, bekommt alle zweieinhalb Minuten **Aufträge** aus dem All: Ware aus dem Lager gegen Bauteile, abgeholt von einer Fähre. Fast jeder Planet hat sein Unwetter an jedem zweiten Nachmittag; auf Eis dreht der Schneesturm zum Beispiel die Windräder schneller.

Beim ersten Start steht die Qualität auf Automatisch: Ruckelt das Bild, geht sie eine Stufe hinunter. Ohne WebGL 2 zeigt die Seite einen Hinweis.

`?tempo=20` hinter der Adresse beschleunigt das Spiel zum Testen, `?halt` hält die Schleife an (dann zeichnet `kernwerk.schritt(ms)` ein Bild).

## Aufbau

- `src/daten.ts`: alle Zahlen und Texte
- `src/forschung.ts`, `src/meilensteine.ts`: beide Bäume, alle Kosten und Wirkungen, Meilensteine
- `src/karte.ts`, `src/fabrik.ts` (ein Planet), `src/reise.ts` (alle Planeten, Flug, Fracht, Boni, Sternentor, Sternenhülle), `src/probe.ts` (Probeflug), `src/speicher.ts`, `src/ziele.ts`: Regeln, ohne Browser testbar
- `src/welt/`: alles in 3D mit three.js
  - `buehne.ts`: Bild, Umgebungsschatten, Leuchten, die drei Stile; `kamera.ts`: Blick rund um den Planeten
  - `gelaende.ts`, `stoff.ts`, `himmel.ts`, `texturen.ts`: Boden, Wasser, Licht nach Ort auf der Kugel, Luft
  - `former.ts`, `bauteile.ts`, `modelle.ts`, `neubau.ts`, `natur.ts`: Gebäude, Waren und Zierde, aus Grundkörpern gebaut, mit Animation
  - `ansicht.ts`, `schar.ts`, `effekte.ts`: Bild eines Planeten samt Fabrik; `weltall.ts`: Startbildschirm, Sternenkarte, Kernansicht; `sternenhuelle.ts`: Sonne mit Hülle; `fotos.ts`: Bilder für Bauleiste und Forschung
- `src/texturen/`: Kacheln, erzeugt von `werkzeug/texturen.py` (braucht numpy, scipy, pillow)
- `src/ton.ts`: Geräusche und Musik, im Browser erzeugt; `src/uebersicht.ts`: kleine Karte; `src/einstellungen.ts`
- `src/figuren.ts`, `src/teilebilder.ts`, `src/baumbilder.ts`, `src/bilder.ts`: gezeichnete Symbole und das Bullauge
- `src/forschungsblick.ts`: Vollbild mit beiden Bäumen und den Meilensteinen
- `src/auftraege.ts`, `src/auftragsblick.ts`: Aufträge aus dem All und ihre Tafel
- `src/welt/leben.ts`, `src/welt/siedler.ts`: Tiere, Geysire, Siedler, Frachtfähre
- `src/statistik.ts`, `src/statistikblick.ts`: Zähler und Tafel der Statistik
- `src/sternenkarte.ts`: Vollbild mit Planeten, Sternentor und Sternenhülle
- `src/main.ts`: Bedienung und Spielschleife

## Befehle

`npm run dev` startet lokal, `npm test` prüft die Regeln. `npm run build:artifact` baut die Fassung für den Link, danach spielt `npm run smoke` sie mit echter Maus im Browser an, in sieben Teilen, zwei zugleich (einzeln: `npm run smoke -- eis`).
