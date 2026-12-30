# Stahlhimmel (Mod)

NeoForge-Mod für Minecraft 1.21.1: 25 Maschinen, drei getrennte Kabel, fünf Stromstufen und die Weltmaschine. Das Pack dazu liegt in [`stahlhimmelpack/`](../stahlhimmelpack).

- `tools/inhalt.py`: Metalle, Bauteile und alle Rezepte. Danach `python3 tools/assets.py`, das schreibt Bilder, Modelle, Texte und Daten neu.
- `tools/pruefen.py`: prüft ohne Spiel, ob auf jedem der drei Rohstoffwege alles herstellbar ist.
- `tools/modelle/export.cjs`: schreibt die 3D-Modelle, `tools/sounds.py` die Geräusche.
- `./gradlew runGameTestServer`: 28 Spieltests. Vorher `run/mods` und `run/kubejs` leeren.
- `./gradlew build`: die fertige Mod liegt in `build/libs/`.

Tempo, Strom und Verbrauch stehen in der Welt in `serverconfig/stahlhimmel-server.toml`.
