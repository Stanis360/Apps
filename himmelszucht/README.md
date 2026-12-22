# Himmelszucht

Skyblock-Modpack für Minecraft 1.21.1 mit NeoForge 21.1.265. Du züchtest einen Planeten für Erze und einen Sturm für Strom, dazu eine winzige Stadt, die für dich baut. Technik kommt aus AE2, Mekanism und Industrial Foregoing.

## Spielen

1. `Himmelszucht-<Version>.zip` herunterladen, nicht entpacken.
2. In der CurseForge-App oben auf „Create“ klicken, dann auf „Import“, und die Datei wählen. Die App lädt alle Mods selbst.
3. Beim Profil 6 bis 8 GB Arbeitsspeicher einstellen.
4. In Minecraft die Sprache auf Deutsch stellen und eine neue Welt anlegen. Der Welttyp muss **Skyblock** sein.
5. Das Questbuch liegt im Inventar. Kapitel 1 führt dich durch den Anfang.

## Was drin ist

| Kapitel | Inhalt | Quests |
|---|---|---|
| 1. Ein Kern im Nichts | Insel, Planet, erstes Eisen, erster Diamant | 43 |
| 2. Blitz und Laser | Sturm, Bohrlaser, Flux Networks, Mekanism | 49 |
| 3. Die kleine Stadt | Stadt im Glas, AE2, Extended AE, Monde | 49 |

## Was im Pack anders ist

- **Flux-Staub** gibt es an der Werkbank: acht Redstone um einen Obsidian.
- **AE2-Pressen** haben Rezepte, weil es keine Meteoriten gibt.
- **Leder** entsteht aus verrottetem Fleisch, **Kies** aus Bruchstein, **Magmablöcke** wachsen auf heißen Planeten.
- **Flux Networks** überträgt bis zu 50 Mio. FE/t pro Anschluss.
- Generatoren aus Just Dire Things und Industrial Foregoing fehlen, der Sturm ist die Stromquelle.
- Der Erz-Bohrlaser von Industrial Foregoing ist gesperrt, weil er den Planeten ersetzen würde.
- Ein Sturz ins Nichts kostet höchstens drei Herzen.

## Bauen

```sh
python3 werkzeuge/insel.py       # Startinsel erzeugen
python3 werkzeuge/questbuch.py   # Questbuch aus werkzeuge/kapitel/ erzeugen
python3 werkzeuge/pack.py --pruefen ausgabe/ mini-planet.jar sturmzucht.jar stadtimglas.jar
```

`werkzeuge/erreichbar.py` rechnet nach, ob sich jeder Gegenstand aus den Quests auf der Insel herstellen lässt. Es braucht einen Export aller Rezepte aus einem laufenden Server, das Skript dafür liegt in `werkzeuge/export.js`.

Fremde Mods liegen nicht im Repo. `mods.json` nennt ihre Projekt- und Dateinummern bei CurseForge.
