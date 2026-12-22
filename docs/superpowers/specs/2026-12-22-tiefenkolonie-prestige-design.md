# Tiefenkolonie – Prestige: Neue Kolonie

**Status:** freigegeben am 2026-12-22 (Stanis: „Ja, mit Gefahrenstufen“). Entwurf zum Antippen: https://claude.ai/artifact/AFqwV51UHngszyUFbczzoN

## Warum

Nach den zwei Bossen fehlt ein Ziel. Ein Neustart mit dauerhaften Boni gibt eines, und Gefahrenstufen sorgen dafür, dass er nicht nur dasselbe Spiel in leichter ist.

## Ablauf

1. Kristallkönigin in dieser Kolonie besiegen (auf beliebiger Gefahrenstufe).
2. „Neue Kolonie“ in der Basis: 1 Stern je 100 Kristallerz, das in dieser Kolonie aus Einsätzen kam. Mindestens 1 Stern nötig.
3. Gelöscht: Gebäude, Leuchtkerne, Lagerbestand, Waffen-, Rüstungs- und Lager-Stufe, Gebiete.
4. Bleibt: Sterne, Sternenbaum, Klassen-Erfahrung, Skillbäume, Schicht 2, Gefahrenstufen.

## Sternenbaum

Drei Spalten, je von oben nach unten, Kosten 1 / 2 / 3 Sterne. Keine Rückgabe.

| Fabrik | Kolonie | Einsatz |
|---|---|---|
| Startkapital: Start mit 100 Eisen- und 60 Kupferbarren | Notvorrat: Start mit 60 Kristallerz | Reiche Adern: +20 % Kristallerz |
| Schnelle Bänder: doppelt so schnell | Landrecht: Gebiet West frei | Vierte Wahl: 4 Karten beim Level-up |
| Flotte Maschinen: 25 % schneller | Alte Baupläne: Waffe und Rüstung ab Stufe 2 | Zweite Chance: einmal je Einsatz mit halbem Leben weiter |

**Sternenkraft:** 3 Sterne je Stufe, +5 % auf jeden Schaden und +5 % Startleben, ohne Obergrenze.

Start-Boni wirken beim Kauf sofort auch in der laufenden Kolonie, denn Sterne gibt es erst nach dem Neustart.

## Gefahrenstufen

Jede Gründung macht eine Stufe frei (n Gründungen → Gefahr 0 … n). Auswahl im Menü, jederzeit niedriger spielbar. Je Stufe: Gegner und Bosse +25 % Leben, +15 % Schaden, Kristallerz am Ende +25 %. Leuchterz bleibt gleich.

## Speichern

Eigener Schlüssel `tiefenkolonie.prestige`. Alte Spielstände: verdientes Kristallerz wird aus Lager, Schmiede-, Lager-Stufen und Gebieten zurückgerechnet (Gebäude kosten kein Kristallerz), „Königin besiegt“ kommt aus den besiegten Bossen. „Zurücksetzen“ löscht auch Prestige.

## Wege, die geprüft wurden

- **Nur Boni:** einfacher, aber jeder Neustart wird leichter und verliert den Reiz.
- **Boni und wählbare Gefahr (gewählt):** neues Ziel, und niemand bleibt stecken.
- **Feste Gefahr je Kolonie:** könnte Spieler festfahren.

## Nicht-Ziele

Neue Klassen, neue Schichten, Rückgabe von Sternen. Die Zahl der Gründungen wird gespeichert, damit neue Klassen später daran hängen können.
