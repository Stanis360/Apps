# Waldriese

Ein kleiner Baumriese zieht bei dir ein. Er pflanzt Setzlinge, reißt ausgewachsene Bäume mitsamt der Wurzel aus und trägt das Holz in deine Kisten. Mit jedem Baum wird er größer, und irgendwann führst du eine ganze Herde.

Riesen laufen **nur auf Waldboden**. Wo keiner liegt, gehen sie nie hin, also stehen sie dir auch nicht im Weg.

Mod für Minecraft 1.21.1 mit NeoForge ab 21.1. JEI wird unterstützt, ist aber nicht nötig. Strom braucht sie nicht.

## Installieren

`waldriese-neoforge-1.21.1-0.1.0.jar` in den Ordner `mods` legen. Auf einem Server braucht sie der Server und jeder Spieler.

## So geht's los

1. Bau **Waldboden**: acht Erde um einen Setzling ergeben acht Stück. Leg damit eine Fläche aus, für den Anfang 9 mal 9 Felder. Darauf passen neun Bäume.
2. Bau das **Riesennest**: eine Truhe in die Mitte, einen Setzling darunter, Stämme links und rechts. Stell es direkt neben den Waldboden, so wie eine Kiste auf den Boden daneben.
3. Bau den **Riesensetzling**: einen Eisenbarren in die Mitte, vier Setzlinge in die Ecken, Knochenmehl dazwischen. Klick damit auf das Nest, und ein Riese schlüpft.
4. Klick auf das Nest und leg Setzlinge in die **Saatfächer**.
5. Stell eine Kiste neben das Nest. Dort landet die Ernte.

Unten im Fenster steht immer, was gerade fehlt.

## Was er anbaut

| Saat | Ernte |
|---|---|
| Setzlinge aller Art, auch aus anderen Mods, dazu Azaleen | Stämme, Setzlinge, Stöcke, Äpfel |
| Karmesin- und Wirrpilz | Stiele, Warzenblöcke, Schimmerlichter |
| Rote und braune Pilze | Riesenpilze, also viele Pilze |
| Weizen, Karotten, Kartoffeln, Rote Bete, Netherwarzen und Feldfrüchte anderer Mods | die Frucht, gleich wieder eingepflanzt |
| Kürbis- und Melonenkerne | Kürbisse und Melonen |
| Süßbeeren, Zuckerrohr, Kaktus, Bambus | wächst stehend nach |

- Bäume bekommen vier Felder Abstand, Feldfrüchte wachsen dazwischen. Jede Sorte hat ihre eigene Reihe.
- Ein leeres Saatfach merkt sich, was hineingehört, und füllt sich aus der Ernte wieder auf. Zu jedem gepflanzten Baum findet der Riese mindestens einen Setzling, der Wald geht also nie aus.
- Ein Saatfach nimmt nur an, was die Riesen auch anbauen können. Tomaten und Reis aus Farmer's Delight und Trauben gehören nicht dazu.
- Auf Waldboden wächst alles ohne Wasser, und Monster erscheinen dort nicht.
- Häuser aus Holz sind sicher: Ausgerissen wird nur, was direkt auf Waldboden steht und gewachsenes Laub trägt oder von einem Riesen gepflanzt wurde.

## Größe

| Größe | Name | Ernte insgesamt | Riesen im Nest | Waldboden | Korb | Felder auf einen Griff |
|---|---|---|---|---|---|---|
| 1 | Sprössling | | 1 | 81 | 64 | 1 |
| 2 | Jungriese | 300 | 2 | 144 | 192 | 9 |
| 3 | Waldriese | 2.500 | 3 | 225 | 640 | 9 |
| 4 | Baumvater | 15.000 | 4 | 324 | 2.048 | 25 |
| 5 | Uralter | 80.000 | 6 | 484 | 8.192 | 49 |

Es zählt der größte Riese im Nest. Knochenmehl gibt 5 Punkte dazu, ein Knochenblock 45: Rechtsklick auf den Riesen, Schleichen gibt den ganzen Stapel.

Gemessen über zwei Minuten auf vollem Waldboden:

| Herde | Stämme pro Stunde |
|---|---|
| ein Riese der Größe 1 | rund 2.000 |
| zwei der Größe 2 | rund 6.000 |
| drei der Größe 3, jeder Ausbau einmal | rund 35.000 |
| sechs der Größe 5, alles ausgebaut | rund 340.000 |
| dieselben mit dicken Fichten | rund 3 Millionen |

## Ausbauten

Jeder geht bis zu viermal ins Nest.

| Ausbau | Wirkung je Stück |
|---|---|
| Flinke Wurzeln | laufen und arbeiten 35 % schneller |
| Regenlied | alles wächst 50 % schneller |
| Voller Korb | 50 % mehr Ernte |
| Weiter Wald | 50 % mehr Waldboden |

## Schalter im Fenster

- **Laub sammeln**: Du bekommst Laubblöcke statt Setzlingen und Äpfeln.
- **Dicke Bäume**: Fichten und Tropenbäume wachsen aus vier Setzlingen im Quadrat und geben viel mehr Holz. Schwarzeichen wachsen immer so.
- **Pause**: Alle setzen sich ans Nest.
- **Wald zeigen**: Der Rand des Waldes und die Plätze für Bäume leuchten auf.

## Gut zu wissen

- Klick mit einem Setzling auf einen Riesen, und er sieht aus wie dieser Baum. Acht Arten gibt es. Ein Namensschild ändert seinen Namen.
- Treppen aus Waldboden mit einem Block Höhe schaffen sie.
- Baust du das Nest ab, kommen alle Riesen mit, samt Saat und Ausbauten.
- Rohre holen die Ernte heraus und bringen Saat, die ein Fach schon kennt.
- Riesen kann man nicht verletzen, anleinen oder wegschubsen, und du läufst durch sie hindurch.

## Anpassen

- `config/waldriese-server.toml`: Wachstum der Riesen, Wachstum der Pflanzen, Ernte
- Datenpaket: Was als Stamm und Krone zählt, steht in den Block-Tags `waldriese:trunk` und `waldriese:canopy`

## Entwickeln

```sh
python3 tools/assets.py       # Texturen, Modelle, Rezepte und Texte erzeugen
./gradlew build               # Mod bauen und Zahlen testen, Ergebnis in build/libs/
./gradlew runGameTestServer   # Tests in einem echten Minecraft-Server
./gradlew runClient           # Spiel mit der Mod starten
```

Alles, was `tools/assets.py` erzeugt, dort ändern und nicht von Hand. Die Texte stehen in `tools/lang.py`. Die Maße der Figur liest das Skript aus `GiantModel.java`.
