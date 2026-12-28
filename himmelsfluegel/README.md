# Himmelsflügel

Wachsende Flügel für Minecraft 1.21.1 (NeoForge). Sie ersetzen Iron Jetpacks und sind ab Stufe 3 deutlich schneller als der Pylon-Flug (rund 11 Blöcke pro Sekunde, beim Sprinten 22).

## Benutzen
- Bauen: sechs Federn, ein Faden, ein Kupferbarren (`F C F / F S F / F _ F`, F Feder, C Kupfer, S Faden).
- Rechtsklick setzt sie auf den Rücken. Sie belegen keinen Rüstungsplatz, gehen zusammen mit jeder Rüstung und bleiben nach dem Tod dran.
- **N tippen** öffnet das Menü: wachsen, Tricks schalten, Aussehen wählen, verstecken, ablegen.
- Drei Aussehen (Federn, Sterne, lebend), kostenlos umschaltbar, gleiche Fähigkeiten.
- Kein Strom, kein Futter, kein Fallschaden.

## Stufen
| Stufe | Dafür nötig | Neu |
|---|---|---|
| 1 Flaum | Rezept | dreimal flattern (Leertaste), Leertaste halten gleitet |
| 2 Küken | 0,5 km geflogen, 16 Eisen | freier Flug (zweimal Leertaste), Auffangen über dem Nichts |
| 3 Schwinge | 15 km, 16 Diamanten oder Sternenstahl | Boost 40 Blöcke/s, 10 s; Schweben; volles Grabtempo in der Luft |
| 4 Sturm | 60 km, 4 Netherit oder Nova | Boost 60, 15 s; Rolle; Sturzflug |
| 5 Stern | 200 km, 4 Leerenstahl oder Nethersterne | Boost 90, 30 s; Heimflug aus jeder Dimension |

Die Strecke zählt immer ab der letzten Stufe, nur in der Luft, auch beim Fliegen mit Pylon oder Elytra.

## Steuerung
| Trick | Taste |
|---|---|
| Boost | im Flug vorwärts und Sprinten (Strg) halten, geflogen wird in Blickrichtung |
| Sturzflug | beim Boost zusätzlich Ducken; der Aufprall trifft Monster, Blöcke bleiben heil |
| Schweben | Ducken und Leertaste zusammen, noch einmal beendet es |
| Rolle | zweimal schnell A oder D, solange trifft einen nichts |
| Heimflug | N halten; Ziel ist das Bett oder ein im Menü gemerkter Ort |

Der Boost braucht Wind. Er füllt sich in acht Sekunden von selbst. Trägt man ein Rüstungsteil, das selbst fliegen lässt (Flügel-Modul im lebenden Anzug), hält er doppelt so lange.

## Für Packs
- `himmelsfluegel-server.toml`: `growth` vervielfacht die gezählte Strecke.
- Metalle: Item-Tags `himmelsfluegel:growth_2` bis `growth_5`.
- Fortschritte: `himmelsfluegel:root`, `worn`, `stage_2` bis `stage_5`, `caught`, `boosted`, `hovered`, `rolled`, `shockwave`, `home`, `all_looks`.
- Fehlt Iron Jetpacks, werden alte Jetpacks beim Laden zu Flügeln der Stufe 2.

## Bauen
`./gradlew build runGameTestServer`. `tools/assets.py` und `tools/lang.py` erzeugen Texturen, Rezepte, Tags, Fortschritte und Texte; erzeugte Dateien nicht von Hand ändern.
