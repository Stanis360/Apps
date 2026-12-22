# Tiefenkolonie: Käferzähmer (erste neue Klasse nach dem Prestige)

Stand: 22.12.2026, von Stanis freigegeben („Ja, einbauen“). Entwurf zum Anfassen: https://claude.ai/artifact/TXttgkHoF1bHt4zwQA8aUD

## Ziel
Jede Neugründung schaltet gratis eine neue Klasse frei. Neue Klassen sind **anders, nicht stärker**, und kosten keine Sterne. Der Käferzähmer kommt mit der ersten Neugründung; wer schon gegründet hat, hat ihn sofort.

## Spielweise
Er kämpft kaum selbst. Ein Rudel zahmer Käfer jagt für ihn und wächst mit jedem Kampf. Ohne Rudel ist er schwach.

| Wert | Zahl |
|---|---|
| Leben / Tempo / Waffenschaden | 90 / 200 / 60 % |
| Rudel | Start 2, Platz für 5, höchstens 15 |
| Käfer | 30 Leben, 16 Schaden pro Sekunde |
| Ei | jeder 5. besiegte Gegner, schlüpft nach 1 s; bei vollem Rudel keines |
| Ruf (T) | alle rennen her, 3 s doppelter Schaden, alle 10 s |

Karten für alle Waffen (+% Schaden), Schmiede und Sterne wirken auch auf Käfer.

### Karten
- Ohne Grenze: **Großes Rudel** (+1 Platz, bis 15 Käfer), **Brutpflege** (+25 % Leben und Schaden).
- Weitere: **Schnelle Brut** (Ei 1 Gegner früher, 3×), **Säurebiss** (3 s lang +10 % Schaden auf Gebissene, 3×), **Platzer** (sterbende Käfer explodieren, +40), **Leibwache** (je naher Käfer 2 % weniger Schaden, 3×, zusammen höchstens 50 %).
- Meisterkarte: **Kleine Brutmutter** (600 Leben, 80 Schaden pro Sekunde, kommt 20 s nach ihrem Tod wieder, belegt keinen Platz).

### Skillbaum
1. Handaufzucht (+2 Startkäfer), Zähe Brut (+20 % Leben)
2. Lauter Ruf (7 statt 10 s), Größeres Nest (+1 Platz)
3. Zwillingsei (jedes 4. Ei bringt zwei), Blutsband (nahe Käfer fangen 25 % des Schadens ab)

## Entscheidungen beim Bauen
- Die Grenze von 50 % bei der Leibwache fehlte im Entwurf: 15 Käfer mit 3 Stapeln hätten sonst 90 % abgefangen.
- Käfer jagen nur, was sie sehen und was nah am Spieler ist; sonst laufen sie über das Wegfeld zurück. Weit abgehängte Käfer werden zum Spieler gesetzt.
- Schwärmer und Panzerkäfer gehen auf Käfer los, die dicht vor ihnen stehen. Säure trifft Käfer nicht.
- Gesperrt ist die Klasse in der Auswahl mit Schloss und Bedingung zu sehen, aber nicht wählbar.
- Kein neues Format im Spielstand: fehlende Klassen-Erfahrung lädt als 0.

## Ansätze
- **Eigenes Rudel als Klasse `BugPack` (gewählt):** hält `RunScene` schlank, Regeln liegen testbar in `logic/bugs.ts`.
- Käfer als Drohnen mit anderem Bild: wenig Code, aber ohne Leben, Wege und Eier.
- Gezähmte Gegner aus der Gegnerliste: viele Ausnahmen in Zielsuche, Schaden und Zählung.

## Nicht dabei
Weitere Klassen. Ideen, nicht freigegeben: Brenner (2. Neugründung), Blitzwerfer (3.).
