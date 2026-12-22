# Mini-Planet

Mod für Minecraft 1.21.1 mit NeoForge, gedacht für **All the Mods 10: To the Sky**. Statt zu sieben züchtest du einen Planeten aus echten Blöcken, der über deiner Insel schwebt.

## Installieren

1. In CurseForge das Profil von ATM10 Sky öffnen, auf die drei Punkte und dann auf „Ordner öffnen“ klicken.
2. Die `.jar` in den Ordner `mods` legen.
3. Spiel starten. Auf einem Server muss die Datei dort ebenfalls in `mods` liegen.

Vorher am besten eine Sicherung der Welt machen.

## So geht's los

1. **Planeten-Anker** bauen: 4 Bruchstein in die Ecken, 3 Stämme oben, links und rechts, 1 Erde unten, 1 Kohle oder Holzkohle in die Mitte.
2. Anker hinstellen. Der Planet wächst **13 Blöcke darüber**, dort muss frei sein (am Anfang 7 Blöcke breit, später 15).
3. Bruchstein, Erde oder Kies in die drei Futterplätze links legen. Der Planet beginnt zu wachsen.
4. Hochbauen und mit der Spitzhacke abbauen. Er wächst nach, solange Futter da ist.
5. Mit **Hitze** und **Druck** bestimmst du, welche Erze wachsen. Die Vorschau im Menü zeigt die Chancen. Bis 10 ist beides kostenlos, darüber braucht der Anker Kohle, Lava oder Strom.

| Hitze / Druck | Gut für |
|---|---|
| 10 / 10 | Kohle, Ton, Moos |
| 25 / 14 | Kupfer |
| 35 / 26 | Eisen, Zinn |
| 60 / 40 | Gold, Redstone |
| 84 / 20 | Quarz, Glowstone |
| 8 / 58 | Lapis |
| 52 / 92 | Diamant (ab Kernstufe 2) |

## Ausbauen

- **Kernstufen 2 bis 5:** größerer Planet, schnelleres Wachstum, neue Erze. Allthemodium gibt es ab Stufe 5 bei 100 / 100, aber selten.
- **Wachstum** (bis 8), **Erzader** (bis 8) und **Verdichtung** (bis 5) kommen in die rechten Plätze im Anker.
- **Bohrlaser Mk1 bis Mk4** im Umkreis von 16 Blöcken um den Anker aufstellen, Kiste direkt daneben. Strom holen sie sich vom Anker.
- **Glückslinse** (bis 3 pro Laser) und **Schmelzlinse** per Rechtsklick in den Laser setzen. Mit der Schmelzlinse wird taubes Gestein wieder zu Futter. Schleichen und Rechtsklick mit leerer Hand holt die Linsen heraus.
- Trichter und Rohre können Futter und Brennstoff in den Anker legen. Komprimierte Blöcke zählen 9-, 81- und 729-fach.

## Balance

| Ausbau | Neue Blöcke pro Stunde | davon Erz |
|---|---|---|
| Kernstufe 1, ohne Upgrades | 2.400 | 360 |
| Kernstufe 3, je 4 Upgrades | 21.600 | 8.000 |
| Kernstufe 5, alles voll | 108.000 | 64.000 |

Das sind Rechenwerte bei gut passender Hitze und passendem Druck, ohne Glück. Zum Vergleich: Ein Sieb von Hand kommt mit Fadennetz und durchgehend Kies auf rund 540 Erze pro Stunde.

Tempo, Erzanteil und Kosten stehen in `config/miniplanet-server.toml`. Die Erze liegen als Datenpaket in `data/miniplanet/planet_ores/default.json`.

## Entwickeln

```sh
./gradlew build               # Mod bauen, liegt danach in build/libs/
./gradlew runGameTestServer   # Tests in einem echten Minecraft-Server
./gradlew runClient           # Spiel mit der Mod starten
```
