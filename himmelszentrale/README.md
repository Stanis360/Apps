# Himmelszentrale

Ein großer Bildschirm für die Basis und ein Tablet für unterwegs. Beide zeigen, wie es allen Anlagen der eigenen Mods geht, und melden, wenn etwas stillsteht oder bald Futter braucht. Gebaut für das Modpack Himmelszucht (Minecraft 1.21.1, NeoForge 21.1.265).

## So geht es

1. **Zentralbildschirm** an die Wand hängen. Klickst du mit weiteren Tafeln auf den Bildschirm, wächst er zur angeklickten Seite hin, bis 16 mal 9 Blöcke. Ab 4 mal 2 Tafeln zeigt er die **Inselkarte**, kleiner sind es Kacheln. Ein Bildschirm, der nur eine Tafel breit ist, zeigt nur, wie viele Anlagen dich brauchen.
2. **Himmelstablet** bauen und dabeihaben. Rechtsklick öffnet die Zentrale überall, auch in anderen Dimensionen. In den Steuerungen kannst du eine Taste dafür belegen.
3. Mehr ist nicht nötig: Anlagen erscheinen von selbst, sobald sie stehen und geladen sind.

**Die Inselkarte** zeigt deine echte Insel von oben, Norden ist oben. Jede Anlage steht mit ihrem Bild an ihrem Platz, der Rand hat die Farbe aus der Tabelle. Was dich braucht, ist größer und steht rechts mit Grund daneben. Stehen Anlagen dicht beieinander, rücken die Bilder auseinander, und ein Punkt markiert den echten Platz. Die Karte reicht 112 Blöcke weit in jede Richtung. Weiter entfernte Anlagen, andere Welten und Flux-Netze stehen unten rechts. Gebiete, die noch nie geladen waren, seit die Welt läuft, bleiben leer.

| Farbe | Bedeutung |
|---|---|
| Grün | läuft |
| Blau | wartet auf dich, nichts ist kaputt |
| Gelb | läuft nicht mehr lange oder nicht richtig, zum Beispiel „Futter nur noch 2 min“ |
| Rot | steht still |
| Grau | schläft, weil ihr Gebiet nicht geladen ist |

**Meldungen** kommen nur bei Rot, nur wenn du ein Tablet dabeihast und nur, wenn die Anlage vorher lief. Sie muss zehn Sekunden stillstehen. Nach dem Anmelden erfährst du einmal, ob etwas liegen geblieben ist. Solange etwas rot ist, geben alle Bildschirme ein **Redstone-Signal**.

**Im Menü** gibt es Reiter für Probleme, Rohstoffe, Strom, Natur und Werkstatt, die Stromerzeugung der letzten zehn Minuten und zu jeder Anlage alle Werte. Dort kannst du sie auch umbenennen, stumm schalten oder dir eine Minute lang durch alle Wände zeigen lassen.

## Rezepte

| Ergebnis | Zutaten |
|---|---|
| 4 Zentralbildschirme | 4 Kupferbarren, 3 Glas, 1 Redstone, 1 Glowstonestaub |
| Himmelstablet | 1 Zentralbildschirm, 3 Eisenbarren, 1 Redstone |

## Was erkannt wird

| Mod | Anlagen | Gemeldet wird zum Beispiel |
|---|---|---|
| Mini-Planet | Anker mit Bohrlasern, Orbitstation, Planetenschale, Sonnenwiege | Hunger, zu wenig Strom, volle Laser |
| Leviathan | Kettenkran mit Türmen, Liegeplatz, Nest | Hunger, kein Köder, Türme ohne Strom |
| Zeitriss | Zeitanker | Riss bricht gleich, zu wenig Strom |
| Weltenbaum | Wurzelherz mit Körben | Durst, Dünger, volle Körbe |
| Inselfang | Kettenwinde | Insel wartet, Problem beim Ziehen |
| Klangkraftwerk | Klangherz | fehlende Kristalle oder Lied |
| Sturmzucht | Sturmkessel | Wasser, Wärme, Masten |
| Vulkanzucht | Schlotkern | Futter, Turbinen |
| Stadt im Glas | Stadt | Hunger, fehlende Zutaten für Aufträge |
| Schwarzes Loch | Loch-Sockel | Masse, Strom, volles Lager |
| Spiegelinsel | Spiegelkern | Schimmer, volles Lager |
| Sternweber | Sternwebstuhl, Sternenaugen | volle Ausgabe, zu wenig Sternenlicht |
| Sternengießerei | Tiegel | kein Brennstoff, Tiegel voll, fehlende Blöcke |
| Lebendes Werk | das ganze Haus | je Organ, was fehlt: Wasser, Strom, Zutaten |
| Lebendes Werkzeug | Ableger | volle Ableger |
| Ameisenstaat | Nest | Hunger, Kammer ohne Platz |
| Lagerkrake | Krake im Fass | volle Kisten, fehlende Zutaten oder Werkbank |
| Beutegolem | Golemtor | geschlagen zurückgekommen |
| Waldriese | Riesennest | Saat ist aus, alles voll |
| Wolkenweide | Wolkenanker | Futter, volle oder fehlende Kiste |
| Schleimlabor | Gläser mit Zuchtbecken | alle Gläser voll |
| Traumaquarium | Riffherz | kein Wasser, kein Traumfutter |
| Wetterwerkstatt | Fänger, Mischer, Kanone | keine Flaschen, kein freier Himmel |
| Albtraumfänger | Traumfänger | nur Anzeige |
| Himmelsherz | Herzsockel | Strom im Ritual, flackernde Säule |
| Flux Networks | jedes Netz mit Anschlüssen | kein Stecker im Netz |

Schleimgläser, Ableger, Sternenaugen und Wetterfänger, die höchstens 16 Blöcke auseinander stehen, teilen sich eine Kachel. Luftschloss und Flickwerk haben keine Anlage, die weiterläuft, und kommen darum nicht vor. Fehlt eine der Mods, fehlen nur ihre Kacheln.

## Einstellungen

- `himmelszentrale-server.toml`: `low_minutes` (5), ab wann ein Vorrat als knapp gilt
- `himmelszentrale-client.toml`: Meldungen an oder aus, Lautstärke, Sekunden je Seite, Sichtweite der Bildschirme, `island_map` (an) schaltet die Inselkarte ab

## Fürs Modpack

Fortschritte für Quests: `himmelszentrale:root` (Zentrale geöffnet), `himmelszentrale:big_screen` (Bildschirm aus mindestens sechs Tafeln), `himmelszentrale:all_well` (mindestens fünf Anlagen laufen und keine meldet ein Problem). Sie werden im Spiel vergeben, das Kriterium heißt `done`.

## Entwickeln

- `./gradlew build` übersetzt und prüft die Rechenregeln. `./gradlew runGameTestServer` startet die Tests im Spiel. Liegen die anderen Mods als jar in `run/mods`, prüft er auch jede ihrer Anlagen.
- Eine neue Anlage braucht eine Leserklasse in `read/` und einen Eintrag in `Readers.load()`. Viele gleiche kleine Anlagen fasst `swarm` zu einer Kachel zusammen.
- `libs/schnittstellen.jar` enthält nur die Klassen anderer Mods, gegen die übersetzt wird. Neu erzeugen: `python3 tools/schnittstellen.py ORDNER_MIT_JARS`. Ändert sich eine fremde Klasse, zeigt die Kachel „Passt nicht zu dieser Version der Zentrale“, der Server läuft weiter.
- Texturen, Rezepte und Texte kommen aus `tools/assets.py`, erzeugte Dateien nie von Hand ändern.
