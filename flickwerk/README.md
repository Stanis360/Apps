# Flickwerk

Kleine Mod für Minecraft 1.21.1 mit NeoForge 21.1: Werkzeug und Rüstung mit Material reparieren, und Talismane, die das von selbst tun.

## Im Spiel

**An der Werkbank oder im 2×2-Feld:** Ein beschädigtes Teil und sein Material zusammen hineinlegen, zum Beispiel Diamantspitzhacke und Diamanten. Jedes Stück repariert rund ein Drittel. Verzauberungen und Name bleiben, überzähliges Material wird nicht verbraucht. Es gilt dasselbe Material wie am Amboss. Bogen, Angel, Schere und ein paar andere, die am Amboss keins haben, stehen in einer eigenen Liste.

| Talisman | Haltbarkeit pro Sekunde und Teil | Rezept |
|---|---|---|
| klein | 0,5 | Faden, drei Kupferbarren, Lapislazuli |
| mittel | 2 | kleiner Talisman, vier Diamanten, vier Goldbarren |
| groß | 10 | mittlerer Talisman, vier Netheritbarren, drei Amethystblöcke, Netherstern |

Der Talisman wirkt im Inventar und im Anhänger-Platz von Curios. Er repariert Inventar, Rüstung, Zweithand und Curios. Mehrere Talismane addieren sich nicht, der beste zählt. Was du in der Hand hältst, ist dran, sobald du kurz nicht zuschlägst.

## Einstellen

`flickwerk-server.toml`: Tempo der drei Talismane und wie viel ein Stück Material repariert (0 schaltet es ab).

Für Modpacks: Der Item-Tag `flickwerk:not_repaired` nimmt Gegenstände vom Talisman und vom Reparieren aus. Die Data-Map `flickwerk:repair_material` gibt Gegenständen ohne Amboss-Material eins.

## Entwickeln

`tools/assets.py` erzeugt Texturen, Modelle, Rezepte, Tags, Erfolge und Texte, die erzeugten Dateien nicht von Hand ändern.

```sh
./gradlew build
./gradlew runGameTestServer   # 5 Tests
```
