# Tiefenkolonie – Bohrer für alte Schichten

**Status:** gebaut am 2026-12-22 im Auftrag von Stanis („dann kannst du ja schon mal etwas ins Spiel reinmachen, die Bohrer und so“). Alle Zahlen sind Startwerte von Claude.

## Vorgaben von Stanis

- Ein Bohrer holt die Kristalle einer alten Höhle von allein.
- Er kommt nicht sofort nach der Höhle, sondern versetzt: Höhle 3 gibt den Bohrer für Höhle 1, Höhle 4 den für Höhle 2.

## Regeln

| Bohrer | frei nach | Kosten | Ertrag |
|---|---|---|---|
| Schicht 1 | Boss 3 | 40 Eisenbarren, 20 Stahl | 2 Kristallerz pro Minute |
| Schicht 2 | Boss 4 | 80 Eisenbarren, 40 Stahl | 1 Leuchterz pro Minute |

- Je Schicht ein Bohrer, 2 × 2 Felder, nur im Gebiet Ost. Der Knopf rechts oben erscheint, wenn ein Bohrer frei und noch nicht gebaut ist. Er fährt die Kamera nach Ost.
- Der Fund geht direkt ins Lager. Kein Band, kein Strom, kein Leuchtkern; auch „Flotte Maschinen“ ändert das Tempo nicht.
- Läuft wie die Fabrik nur, solange das Spiel offen und sichtbar ist.
- Eine neue Kolonie löscht die Bohrer wie alle Gebäude. Die Freischaltung bleibt.

## Balance

- Der Ertrag zählt nicht für Sterne (`prestige.earned`). Sonst brächte Warten allein Sterne.
- Aus dem Code geschätzt: Ein guter Einsatz in Schicht 1 bringt in 6 Minuten bis zu rund 100 Kristallerz, der Bohrer in der Zeit 12. In Schicht 2 sind es bis zu rund 45 Leuchterz gegen 6. Im echten Spiel nicht gemessen.

## Technik

- `src/logic/drills.ts`: eine Tabelle, weitere Bohrer sind neue Einträge.
- Die Freischaltung liest `bossesBeaten` (3, 4). Bis es Schicht 3 gibt, bleibt alles gesperrt.
- Spielstand bleibt Version 8. Code ohne Bohrer kann aber keinen Stand laden, in dem einer steht.
- Mit Schicht 3 kommen laut deren Entwurf 30 Glutstein zu den Kosten von Bohrer 1 dazu.
