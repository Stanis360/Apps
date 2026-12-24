# Himmelsherz

Das schwere Zielitem für das Modpack [Himmelszucht](../himmelszucht/README.md) (Minecraft 1.21.1, NeoForge 21.1.265). Du ziehst über deiner Insel einen eigenen Stern groß. Dafür braucht er das Beste aus allen sechs Wegen, ein Meisterstück aus jeder anderen eigenen Mod, große Mengen aus AE2 und sehr viel Strom. Bosse kommen nicht vor.

Gedacht sind rund 150 Stunden vom Weltstart bis zur Zündung.

## So geht es

1. **Herzsockel** unter freien Himmel stellen. Rechtsklick zeigt alle Aufgaben im Kreis um das Herz. Ein Klick auf eine Aufgabe zeigt Mengen und einen Hinweis.
2. **Abgeben**: mit Umschalt-Klick, dem Knopf im Menü, Rohren oder einem ME-Speicherbus. Der Sockel nimmt nur, was noch fehlt. Umbenannte oder verzauberte Gegenstände nimmt er nie.
3. **Strom** über Kabel oder einen Flux-Punkt anschließen.
4. **Sechs Himmelssäulen** höchstens 10 Blöcke vom Sockel entfernt aufstellen.
5. **Zünden.** Das Ritual dauert 10 Minuten und braucht 40 Mio. FE/t. Ein voll ausgebautes Kraftwerk schafft 20 Mio. FE/t, also müssen Klang, Sturm und Vulkan zusammen laufen. Flackert eine Säule, berühr sie, sonst fällt das Herz 8 % zurück. Fehlt Strom, geht es langsam rückwärts, es bricht aber nie ab.

Baust du den Sockel ab, bleibt der ganze Fortschritt im Gegenstand.

## Die Belohnung

- **Endlos Strom** für alles, was am Sockel hängt.
- **Neun Rohstoffe deiner Wahl, endlos.** Ein ME-Speicherbus sieht sie in unendlicher Menge. Erlaubt ist, was im Tag `himmelsherz:endless` steht: Erze, Barren, Edelsteine, Staub und einfache Blöcke.
- **Fliegen für immer**, in jeder Welt und auch nach dem Tod, für alle im Umkreis von 64 Blöcken. Später gilt es per Rechtsklick mit dem Himmelsherz.
- **Dein Stern** über der Insel, mit einem Arm in der Farbe jedes Wegs.

Das Himmelsherz verbrennt nicht, verschwindet nicht und kehrt aus dem Nichts zurück.

## Was das Herz braucht

| Aufgabe | Bedarf |
|---|---|
| Strahl des Planeten | 64 Sternenreste |
| Strahl der Tiefe | 64 Urschuppen, Kette 6 |
| Strahl der Zeit | 32 Ewige Augenblicke |
| Strahl des Klangs | Resonanzkern 5, 16 Sternkristalle, 2.048 Klangsplitter |
| Strahl des Sturms | Sturmherz 5, 16 Masten Mk4 |
| Strahl des Feuers | Glutherz 5, 8 Turbinen Mk4, 128 Vulkanglas |
| Werk der Stadt | 16 Meisterwerke |
| Dunkelheit des Lochs | 2.048 Dunkle Materie |
| Krone des Weltenbaums | je 4 von allen 8 Kronenfrüchten |
| Licht der Sternweber | 64 Sternenprismen |
| Kern der fremden Inseln | 128 Weltkerne, 4.096 Himmelskristalle |
| Tiefe des Spiegels | 1.024 Tiefenglas |
| Perlen der Nacht | 64 Albtraumperlen |
| Die Schale | 512 Singularitäten, 256 Quantenlegierungen, je 4.096 Quanten-, Akkumulations- und Parallelprozessoren, je 64 Blöcke Allthemodium, Vibranium und Unobtainium, 256 Netheritblöcke |
| Strom | 40 Billionen FE |

Fehlt eine Mod, fallen ihre Teile einfach weg.

## Woher die 150 Stunden kommen

Das ist eine Rechnung, kein gespielter Durchgang. Am unsichersten ist die erste Zeile.

| Abschnitt | Stunden | Grundlage |
|---|---|---|
| Weltstart bis Sonnensystem | rund 70 | geschätzt nach Umfang der Kapitel 1 bis 6 |
| Die vier Wege, die man nicht gewählt hat | rund 25 | etwa sechs Stunden je Weg, weil Rohstoffe und Strom dann schon reichlich da sind |
| Die sieben Meisterstücke | rund 25 | 16 Meisterwerke sind 42 Mio. Handgriffe, eine Metropole mit 1.000 Leuten unter Strom schafft 4.000 pro Sekunde und sitzt drei Stunden daran. Eine Kronenfrucht reift 40 Minuten, 32 Stück brauchen an drei Bäumen sieben Stunden. 64 Perlen sind zehn tiefe Kämpfe. |
| Die Schale | rund 25 | AE2 so weit ausbauen, dass es Tausende der teuersten Prozessoren nebenher macht |
| Strom | läuft nebenbei | mit drei vollen Kraftwerken gut 9 Stunden, mit einem 28 |
| Säulen und Ritual | rund 2 | |

Passt es nicht, ändert ein einziger Wert alles auf einmal: `amount` in `config/himmelsherz-server.toml` (0,5 halbiert die Mengen). Dort stehen auch `energy`, `ritual_power`, `ritual_minutes` und `flicker`.

## Für Packs

- Aufgaben: `data/<name>/himmelsherz/goal/<aufgabe>.json` mit `kind` (`ray`, `gem` oder `shell`), `order`, `color`, `icon` und `needs`. Titel und Hinweis kommen aus `goal.<name>.<aufgabe>` und `goal.<name>.<aufgabe>.hint`.
- Endlose Rohstoffe: Item-Tag `himmelsherz:endless`.
- Fortschritte für Quests: `himmelsherz:root`, `first`, `ray`, `gem`, `shell`, `charged`, `ignited`.
- `/himmelsherz fertig` erledigt den nächsten Schritt am Sockel in der Nähe. Nur für Tests, braucht Cheats.

## Bauen

```sh
python3 tools/assets.py      # Texturen, Modelle, Rezepte, Aufgaben und Texte erzeugen (braucht Pillow)
./gradlew build              # jar in build/libs/
./gradlew runGameTestServer  # Spielregeln im echten Spiel prüfen
```
