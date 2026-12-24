# Beutegolem

Mod für Mob-Beute für Minecraft 1.21.1 mit NeoForge. Du baust einen Golem, gibst ihm Rüstung und Waffen und schickst ihn durch ein Portal. Er kämpft für dich in der Oberwelt, im Nether oder im Ende und bringt die Beute der besiegten Mobs mit.

## Installieren

1. In CurseForge das Profil öffnen, auf die drei Punkte und dann auf „Ordner öffnen“ klicken.
2. Die `.jar` in den Ordner `mods` legen und das Spiel starten. Auf einem Server muss die Datei dort ebenfalls liegen.

Vorher am besten eine Sicherung der Welt machen.

## So geht's los

1. **Golemtor** bauen: oben Steinziegel, leer, Steinziegel, in der Mitte Eisenbarren, Kupferbarren, Eisenbarren, unten 3 Steinziegel. Darüber braucht es rund drei Blöcke Platz für den Steinring.
2. **Golemkern** bauen: Redstoneblock in der Mitte, 4 Eisenbarren daneben, 4 Stein in die Ecken. Mit dem Kern auf das Tor klicken, und der Golem erwacht.
3. Mit Rüstung, Waffe oder Schild auf das Tor klicken, dann zieht der Golem sie an. Im Menü geht das auch.
4. Im Menü unter **Wohin?** ein Gebiet und die Gefahrenstufe wählen, dann auf **Losziehen** klicken. Durch das Portal siehst du ihm beim Kämpfen zu.
5. Nach rund einer Minute ist er zurück. Die Beute liegt im Menü unter **Beute**.

Der Punkt vor jedem Gebiet zeigt, wie es ausgehen dürfte: grün ist sicher, gelb riskant, rot verliert er wahrscheinlich. Ohne Ausrüstung schafft er nur die Grüne Weide.

Mit **Dauer: an** zieht er immer wieder los. Mit **Kiste: an** legt er die Beute in Kisten neben dem Tor. Strom braucht er nicht.

## Eine Reise

Jede Reise hat neun Kämpfe. Der letzte Gegner ist ein Anführer: Er hält viel mehr aus, lässt aber dreimal so viel fallen. Es zählen die echten Werte deiner Rüstung und Waffe samt Verzauberungen, und die Mobs lassen ihre normale Beute fallen, auch das, was andere Mods ergänzen.

- **Fällt der Golem**, verliert er nur die Hälfte der Beute dieser Reise. Ausrüstung und Stufe behält er.
- **Ausrüstung zerbricht nie.** Ist sie ganz abgenutzt, wirkt sie nicht mehr, bis sie repariert ist.
- **Flickzeug**: Stein, Kupfer, Eisen und Ähnliches heilt den Golem. Mit dem passenden Material (zum Beispiel Diamanten für Diamantrüstung) repariert er damit auch seine Ausrüstung.
- **Schild** fängt jeden dritten Treffer ab, ein **Totem der Unsterblichkeit** rettet einmal. Bogen und Armbrust brauchen keine Pfeile, machen aber 35 % weniger Schaden.

## Gebiete

| Welt | Gebiete der Reihe nach | Gefahr | Das hilft dagegen |
|---|---|---|---|
| Oberwelt | Grüne Weide, Friedhof bei Nacht, Tiefe Höhlen, Ozeanmonument, Waldanwesen, Antike Stadt | Dunkelheit (Höhlen, Antike Stadt), Wasser (Monument) | Fackel oder Laterne in der Nebenhand; Schildkrötenpanzer, Atmung oder Wasseraffinität |
| Nether | Nether-Ödland, Karmesinwald, Seelental, Netherfestung, Bastionsruine | Hitze | Feuerschutz, Magmacreme, Netherit-Brustplatte |
| Ende | Endinseln, Chorushain, Endsiedlung, Rand der Leere | Leere | Federfall, Enderperle, Elytren |

Ohne Schutz tut jeder Treffer dort anderthalbmal so weh. Die **Schutzrune** hilft gegen alles.

Der Nether öffnet sich nach Stufe 2 der Tiefen Höhlen, das Ende nach Stufe 2 der Netherfestung. Du selbst musst dafür nie dort gewesen sein.

Jedes Gebiet hat zehn Gefahrenstufen. Jede Stufe macht die Mobs um 30 % zäher und um 20 % stärker. Auf Stufe 10 gibt es 5,5 Mal so viel Beute, und seltene Funde kommen mehr als dreimal so oft.

**Seltene Funde** sind Dinge, die sonst in Truhen der Gebiete liegen, zum Beispiel Schallplatten, Schmiedevorlagen, Echoscherben oder Elytren. Sind alle Funde eines Gebiets einmal da, gibt es dort dauerhaft 25 % mehr Beute.

## Den Golem ausbauen

- **Stufe** 1 bis 100 durch Kämpfe: mehr Leben und mehr Schaden.
- **Körper** aus Tiefenschiefer, Schwarzstein, Obsidian und Sternenstein: jeder 30 % stärker als der davor.
- **Runen**: Plätze gibt es ab Stufe 1, 10, 25 und 50, in jeden passen bis zu 5 gleiche. Eile, Sammler, Glück, Zorn, Bollwerk, Lebensraub und Schutz.
- **Herzen** für Körper und Runen bringt nur der Golem mit: Moosherz aus der Oberwelt, Glutherz aus dem Nether, Leerenherz aus dem Ende.
- **Eigene Waffen** findet er sehr selten: Grabspalter (Friedhof bei Nacht), Glutklinge (Netherfestung), Leerenbrecher (Endsiedlung).

So weit kommt er ungefähr (höchste sichere Stufe, 0 heißt: noch nicht):

| Ausrüstung | Golem | Friedhof | Ödland | Festung | Endinseln | Rand der Leere |
|---|---|---|---|---|---|---|
| keine | Stufe 1 | 0 | 0 | 0 | 0 | 0 |
| Eisen | Stufe 8 | 3 | 1 | 0 | 0 | 0 |
| Eisen, Tiefenschiefer | Stufe 15 | 6 | 4 | 1 | 0 | 0 |
| Diamant | Stufe 25 | 9 | 7 | 4 | 3 | 0 |
| Diamant, Schwarzstein | Stufe 40 | 10 | 10 | 7 | 6 | 2 |
| Netherit, Obsidian | Stufe 60 | 10 | 10 | 10 | 10 | 6 |
| alles voll | Stufe 100 | 10 | 10 | 10 | 10 | 10 |

## Rohre

- **Von oben** kommt nur Flickzeug hinein.
- **Von den Seiten und von unten** kommt nur Beute heraus. Dort passt auch ein ME-Speicherbus.
- Baust du das Tor ab, bleibt alles darin: Golem, Ausrüstung, Beute und Fortschritt.

## Anpassen

- `config/beutegolem-server.toml`: Beute, seltene Funde, Erfahrung, Gefahr, Abnutzung, Verlust beim Fallen, Meldungen im Chat
- Datenpaket: Gebiete in `data/<name>/beutegolem/area/*.json`, Flickzeug in `data/beutegolem/data_maps/item/patch.json`, Schutz vor Gefahren in den Tags `beutegolem:against_water`, `against_dark`, `against_heat` und `against_void` (für Gegenstände und Verzauberungen). Gegner und Funde aus Mods, die nicht installiert sind, werden übersprungen.

## Entwickeln

```sh
python3 tools/assets.py       # Texturen, Modelle, Rezepte, Gebiete und Texte erzeugen
./gradlew build               # Mod bauen und Rechenregeln testen, Ergebnis in build/libs/
./gradlew runGameTestServer   # Tests in einem echten Minecraft-Server
./gradlew runClient           # Spiel mit der Mod starten
```

Alles, was `tools/assets.py` erzeugt, dort ändern und nicht von Hand.
