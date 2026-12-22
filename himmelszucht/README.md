# Himmelszucht

Skyblock-Modpack für Minecraft 1.21.1 mit NeoForge 21.1.265. Du züchtest einen Planeten für Erze und einen Sturm für Strom. Dazu kommen eine winzige Stadt, die für dich baut, ein Schwarzes Loch für Mob-Beute und ein Baum, der fast alles trägt. Nebenbei fängst du fremde Inseln mit der Harpune, und unter deiner Insel hängt ein Spiegelbild, das alles rückwärts macht. Technik kommt aus AE2, Mekanism und Industrial Foregoing.

## Spielen

1. `Himmelszucht-<Version>.zip` herunterladen, nicht entpacken.
2. In der CurseForge-App oben auf „Create“ klicken, dann auf „Import“, und die Datei wählen. Die App lädt alle Mods selbst.
3. Beim Profil 6 bis 8 GB Arbeitsspeicher einstellen.
4. In Minecraft die Sprache auf Deutsch stellen und eine neue Welt anlegen. Der Welttyp ist schon richtig eingestellt, du landest direkt auf der Insel.
5. Das Questbuch liegt im Inventar. Kapitel 1 führt dich durch den Anfang.

Auf einem eigenen Server muss in `server.properties` die Zeile `allow-flight=true` stehen, sonst wirft er dich beim Fliegen raus.

## Was drin ist

| Kapitel | Inhalt | Quests |
|---|---|---|
| 1. Ein Kern im Nichts | Insel, Planet, erstes Eisen, erster Diamant | 43 |
| 2. Blitz und Laser | Sturm, Bohrlaser, Flux Networks, Mekanism | 49 |
| 3. Die kleine Stadt | Stadt im Glas, AE2, Extended AE, Monde | 51 |
| 4. Das Schwarze Loch | Mob-Beute aus Schatten, Netherstern, Ewiger Sturm | 37 |
| 5. Der Weltenbaum | Früchte kreuzen, Sternweber, Ars Nouveau | 48 |
| 6. Sterne zünden | Supernova, Advanced AE, Sonnensystem | 32 |
| Inseln am Haken | freiwillig: fremde Inseln fangen, erkunden und behalten | 21 |
| Die Insel unter der Insel | freiwillig: zerlegen, entzaubern, auffrischen, abschreiben | 17 |
| Schöner wohnen im Nichts | freiwillig: Wegsteine, Magnet, Küche, Möbel, Verzauberungen | 24 |

Das Ziel ist ein eigenes Sonnensystem. Die Sonnenwiege dafür braucht sechs Teile, aus jedem Kapitel eines.

## Was im Pack anders ist

- **Unsere eigenen Mods** brauchen jeweils etwas aus dem Kapitel davor: Die Stadt ein Stahlgehäuse, das Loch zwei Materiekugeln, der Baum Dunkle Materie und Mondmoos, der Sternwebstuhl eine Kristallfrucht.
- **Vier Teile kann nur die Stadt bauen**: Winzgetriebe für den Mast Mk3, Winzlinsen für den Bohrlaser Mk3, das Uhrwerksherz für den Haltering 4 und das Meisterwerk für die Sonnenwiege.
- **Flux-Staub** gibt es an der Werkbank: acht Redstone um einen Obsidian.
- **AE2-Pressen** haben Rezepte, weil es keine Meteoriten gibt.
- **Leder** entsteht aus verrottetem Fleisch, **Kies** aus Bruchstein, **Magmablöcke** wachsen auf heißen Planeten.
- **Zauberholz und die Helfer von Ars Nouveau** entstehen aus Früchten vom Weltenbaum.
- **Polonium und Plutonium** kommen aus Dunkler Materie. Spalt- und Fusionsreaktor gibt es nicht.
- **Flux Networks** überträgt bis zu 50 Mio. FE/t pro Anschluss.
- Generatoren aus Just Dire Things und Industrial Foregoing fehlen, der Sturm ist die Stromquelle.
- Der Erz-Bohrlaser von Industrial Foregoing braucht einen Sternenrest aus der Supernova.
- Ein Sturz ins Nichts kostet höchstens drei Herzen.

## Bauen

```sh
python3 werkzeuge/insel.py       # Startinsel erzeugen
python3 werkzeuge/bilder.py      # Bilder der Endspiel-Teile zeichnen
python3 werkzeuge/questbuch.py   # Questbuch aus werkzeuge/kapitel/ erzeugen
python3 werkzeuge/pack.py --pruefen ausgabe/ eigene-mods/*.jar
```

`werkzeuge/erreichbar.py` rechnet nach, ob sich jeder Gegenstand aus den Quests auf der Insel herstellen lässt. Es braucht einen Export aller Rezepte aus einem laufenden Server, das Skript dafür liegt in `werkzeuge/export.js`.

Fremde Mods liegen nicht im Repo. `mods.json` nennt ihre Projekt- und Dateinummern bei CurseForge.
