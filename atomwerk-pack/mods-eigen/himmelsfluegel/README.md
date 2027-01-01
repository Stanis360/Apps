# Himmelsflügel

Wachsende Flügel für Minecraft 1.21.1 (NeoForge): freier Flug wie im Kreativmodus, Dashes in jede Richtung, Boost, Sturzflug und Heimflug. Kein Jetpack: kein Strom, kein Treibstoff.

## Benutzen
- Bauen: vier Eisenbarren, zwei Kupferbarren, ein Redstone, ein Faden oder Papier (`I R I / I S I / C _ C`, I Eisen, R Redstone, S Faden oder Papier, C Kupfer).
- Rechtsklick setzt sie auf den Rücken. Sie belegen keinen Rüstungsplatz, gehen zusammen mit jeder Rüstung und bleiben nach dem Tod dran.
- **N tippen** öffnet das Menü: wachsen, Tricks schalten, Aussehen wählen, verstecken, ablegen.
- Vier Aussehen (Technik, Federn, Sterne, lebend), kostenlos umschaltbar, gleiche Fähigkeiten. Neue Flügel sehen nach Technik aus.
- Kein Fallschaden.

## Stufen
| Stufe | Dafür nötig | Neu |
|---|---|---|
| 1 Flaum | Rezept | dreimal flattern (Leertaste), Leertaste halten gleitet |
| 2 Küken | 150 m geflogen, 16 Eisen | freier Flug (zweimal Leertaste), Auffangen über dem Nichts, Dash mit 1 Ladung |
| 3 Schwinge | 3 km, 8 Titan | 2 Dashes; Boost 40 Blöcke/s, 10 s; Schweben; volles Grabtempo in der Luft |
| 4 Sturm | 10 km, 8 Hartmetall | 3 Dashes, zur Seite als Rolle; Boost 60, 15 s; Sturzflug |
| 5 Stern | 25 km, 4 Nullstahl | Boost 90, 30 s; Heimflug aus jeder Dimension |

Die Strecke zählt immer ab der letzten Stufe, nur in der Luft, auch beim Fliegen auf andere Art. Läuft die Mod allein, kosten die Stufen 3 bis 5 Diamanten, Netherit und Nethersterne in gleicher Zahl.

## Steuerung
| Trick | Taste |
|---|---|
| Dash | im Flug zweimal schnell W, A, S oder D, oder die Dash-Taste (**Alt links**, frei belegbar) |
| Boost | im Flug vorwärts und Sprinten (Strg) halten, geflogen wird in Blickrichtung |
| Sturzflug | beim Boost zusätzlich Ducken; der Aufprall trifft Monster, Blöcke bleiben heil |
| Schweben | Ducken und Leertaste zusammen, noch einmal beendet es |
| Heimflug | N halten; Ziel ist das Bett oder ein im Menü gemerkter Ort |

- **Dash:** nach vorn in Blickrichtung, sonst waagerecht, rund 10 Blöcke weit auf Stufe 2 und 14 auf Stufe 5. Die Dash-Taste nimmt die gerade gedrückte Richtung, auch schräg, mit Leertaste oder Ducken auch hoch und runter. Eine Ladung füllt sich in drei Sekunden, auf Stufe 5 in zwei. Die Bögen unter dem Fadenkreuz zeigen die Ladungen.
- **Rolle:** Ab Stufe 4 rollt man beim Dash zur Seite, und solange trifft einen nichts.
- Beim Schweben löst der Doppeltipp nichts aus, damit man in Ruhe bauen kann. Die Dash-Taste geht trotzdem, danach schwebt man weiter.
- Ein Dash beim Boost kommt obendrauf. Durch Wände geht er nicht.
- Der Boost braucht Wind. Er füllt sich in acht Sekunden von selbst. Mit einem Brustpanzer, der selbst fliegen lässt, hält er doppelt so lange.

## Für Packs
- `himmelsfluegel-server.toml`: `growth` vervielfacht die gezählte Strecke. `himmelsfluegel-client.toml`: `doubleTap` schaltet den Doppeltipp für den Dash ab.
- Metalle: Item-Tags `himmelsfluegel:growth_2` bis `growth_5` mit `c:ingots/iron`, `titanium`, `tungsten_carbide` und `void_steel`. Ist ein Tag leer, gilt `growth_3_vanilla` bis `growth_5_vanilla`.
- Bespannung im Rezept: Item-Tag `himmelsfluegel:covering`.
- Fortschritte: `himmelsfluegel:root`, `worn`, `stage_2` bis `stage_5`, `dashed`, `caught`, `boosted`, `hovered`, `rolled`, `shockwave`, `home`, `all_looks`.
- Fehlt Iron Jetpacks, werden alte Jetpacks beim Laden zu Flügeln der Stufe 2.
- Auf Servern lockert `MoveCheckMixin` die Tempoprüfung von Minecraft, solange jemand boostet oder dasht. Sonst setzt der Server ihn nach jedem Ruckler zurück.

## Bauen
`./gradlew runGameTestServer build`. `tools/assets.py` und `tools/lang.py` erzeugen Texturen, Rezepte, Tags, Fortschritte und Texte; erzeugte Dateien nicht von Hand ändern. Die Nummern in `Look` und `Trick` sind in Welten gespeichert, Neues kommt dort ans Ende.
