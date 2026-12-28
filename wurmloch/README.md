# Wurmloch

NeoForge-Mod für Minecraft 1.21.1. Maschinen, die durch Wurmlöcher greifen, von einem winzigen Loch bis zum Ewigen Wurmloch.

- **Rohstoffe:** Winziges Wurmloch, Wurmloch-Bagger (Linsen), Endlosfall, Tauschtor
- **Strom:** Gefälle-Turbine, Sonnenfenster, Kollaps-Generator
- **Bauteile:** Raumpresse
- **Helfer:** Gartenloch, Beuteloch, Saugloch, Greifloch, Setzloch, Quellloch, Verbindungsloch
- **Ziel:** Ewiges Wurmloch. Acht Segmente und 2 Billionen FE, danach holt es jedes Item.

Alle Maschinen außer dem Ziel steigen mit Ringen auf (bis Stufe 7, das Winzige Wurmloch bis 3). Stufe 7 braucht Ewigkeitssplitter, die nur das offene Ewige Wurmloch liefert. Riesenschmelze und Prozessorfabrik fangen bei Stufe 3 an und brauchen einen Rahmen aus Rahmenblöcken, der mit jeder Stufe wächst; Weltenbagger, Sternenherz und Leitzentrale haben keine Stufen. Ohne andere Mods ist alles mit Zutaten aus Minecraft baubar, das [Wurmlochpack](../wurmlochpack) ersetzt die Rezepte.

## Bauen und testen

```
./gradlew build
./gradlew runGameTestServer
```

`tools/assets.py` erzeugt Texturen, Modelle, Rezepte und Tags, `tools/lang.py` die Sprachdateien. Neue Rezepte haben den Typ `wurmloch:pressing` mit `ingredients`, `result`, `energy`, `time` und `tier`.
