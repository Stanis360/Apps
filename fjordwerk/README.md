# Fjordwerk

Ruhiges Aufbau- und Fabrikspiel in 3D. Du baust an einem nordischen Fjord Förderbänder, Maschinen, Häuser und Kraftwerke, erforschst 100 Themen, schickst Schiffe auf Entdeckungsfahrt, gründest Außenposten und errichtest fünf große Bauwerke, vom Leuchtturm bis zum Polarstern. Gäste kommen für Sehenswürdigkeiten, ein Rathaus fasst Beschlüsse, und die Jahreszeiten wechseln mit Regen und Schnee. Es gibt keine Gegner und man kann nicht verlieren. Läuft im Browser auf Handy und PC.

## Starten

```
cd fjordwerk
npm start
```

Danach die angezeigte Adresse öffnen. Es gibt keinen Bauschritt und nichts zu installieren. Ein einfacher Dateiserver genügt, `index.html` direkt per Doppelklick geht wegen der Module nicht.

## Bedienung

- **Handy:** ein Finger schiebt die Karte oder zieht Bänder, zwei Finger zoomen und drehen. Gebäude: Platz antippen, dann den Haken.
- **PC:** WASD und Mausrad, `1` bis `7` Baumenü, `B` Band, `R` drehen, `X` abreißen, `C` kopieren, `Z` rückgängig, Leertaste Pause.

Gespeichert wird von selbst im Browser. Im Menü gibt es drei weitere Plätze und einen Code zum Mitnehmen.

## Aufbau

| Datei | Inhalt |
| --- | --- |
| `src/data.js` | Waren, Rezepte, Gebäude, Forschung, Aufgaben. Hier wird ausbalanciert. |
| `src/world.js` | Karte aus einer Startzahl |
| `src/sim.js` | Spielregeln ohne Darstellung, 20 Takte je Sekunde |
| `src/city.js`, `src/season.js` | Gäste, Stadtordnung, Ratsaufträge, Stadtrechte, Jahreszeiten und Wetterlage |
| `src/terrain.js`, `src/weather.js` | Berge, Küsten, Bäume, Gras; Regen und Schnee |
| `src/view.js`, `src/models.js`, `src/models2.js`, `src/models3.js` | 3D-Darstellung mit three.js, alle Modelle aus Code |
| `src/look.js` | Oberflächen (Holz, Stein, Ziegel, Metall, Gras) und Wasser, beim Start erzeugt |
| `src/input.js`, `src/ui.js`, `src/ui-city.js`, `src/audio.js`, `src/main.js` | Eingabe, Menüs, Ton, Speichern |
| `vendor/`, `fonts/` | three.js und Schrift mit ihren Lizenzen |

## Prüfen

```
npm test                    # Regeln
node tests/bot.mjs 3 20     # Computer spielt Karte 3 bis zu 20 Spielstunden
```
