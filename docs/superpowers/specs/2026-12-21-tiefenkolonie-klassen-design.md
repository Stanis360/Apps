# Tiefenkolonie – Dash, Tank-Klasse, Klassen-Boni und Skillbäume (Konzept)

Stand: 2026-12-21 · Status: **von Thomas vorab freigegeben** („wenn du sagst gute idee dann mach das gleich im
anschluss du hast hiermit meine zustimmung“). Alle Zahlen und Einzelheiten unten sind **mein Vorschlag** und liegen
gesammelt in `src/logic/balance.ts`, damit sie sich nach dem Ausprobieren leicht ändern lassen.

## Thomas' Wünsche

1. **Dash:** Im Einsatz kann man alle 6 Sekunden wegspringen, wenn es eng wird.
2. **Mehr klassenspezifische, extrem skalierbare Boni** beim Stufenaufstieg im Einsatz.
3. **Tank-Klasse:** Sie hat mehr Leben und Rüstung als die anderen, und der Schaden wächst mit den Leben.
4. **Skillbaum je Klasse**, getrennt und dauerhaft. Beispiele: Der Ingenieur hat von Anfang an eine Drohne, der
   Tank macht Dornenschaden.

## 1. Dash (alle Klassen)

- **Taste:** Leertaste. Abklingzeit **6 s**.
- **Sprung:** 170 px in Laufrichtung in 0,15 s. Steht man still, geht es in die zuletzt gelaufene Richtung.
- **Wände** halten den Dash auf. Man fliegt nicht hindurch.
- Während des Dashs ist man **unverwundbar**: kein Kontakt- und kein Säureschaden.
- **Anzeige:** Ein Ring unter dem Lebensbalken füllt sich während der Abklingzeit. Ist er voll, ist der Dash bereit.

## 2. Klassen-Boni beim Stufenaufstieg

Jede Klasse bekommt **zwei eigene Verbesserungen ohne Obergrenze** („extrem skalierbar“). Sie stehen zusätzlich
im Angebot. Sind alle normalen Verbesserungen ausgereizt, gibt es dadurch weiter echte Auswahl, auch in
langen Einsätzen.

| Klasse | Verbesserung | Wirkung je Stufe (ohne Obergrenze) |
|---|---|---|
| Soldat | Durchschlag | Kugeln durchdringen +1 Gegner |
| Soldat | Kugelhagel | +1 Kugel pro Schuss (Fächer); jede weitere Kugel macht 70 % Schaden |
| Ingenieur | Schwarm | +1 Drohne |
| Ingenieur | Überladung | Geschütze +20 % Feuerrate |
| Geologe | Splittergranate | +1 Granate pro Wurf |
| Geologe | Sprengmeister | Granatenradius +15 % |
| Tank | Dornenpanzer | +6 Dornenschaden (trifft jeden Gegner, der dich berührt, 2× pro Sekunde) |
| Tank | Koloss | +25 maximales Leben und +3 % Rüstung (Rüstung höchstens 75 %) |

## 3. Tank-Klasse

- **Name:** Tank. Taste **4** in der Klassenwahl.
- **Leben:** 180 (andere Klassen 100).
- **Rüstung:** 30 %. Jeder Schaden wird um 30 % verringert. Rüstung ist ein neuer Wert für alle Klassen; die
  anderen starten mit 0 %.
- **Tempo:** 175 (andere 200).
- **Wucht:** +1 % Schaden für je 5 maximale Leben über 100. Mit 180 Leben sind das +16 %. Jedes
  Lebens-Upgrade und die Rüstungs-Stufe der Fabrik erhöhen also auch den Schaden.
- **Waffe:** normales Gewehr, Grundschaden ×0,9.
- **Keine Geschütze, keine Granaten.**

## 4. Skillbaum je Klasse

**Punkte:**
- Jede Klasse sammelt eigene **Klassen-Erfahrung**: so viele Punkte, wie man im Einsatz Level aufgestiegen
  ist (Level 12 erreicht = 11 Punkte).
- Das gilt bei Flucht, Sieg und Tod. Wer stirbt, bekommt nur die Hälfte (abgerundet), wie beim Erz.
- **Je 5 Klassen-Erfahrung gibt es 1 Skillpunkt.** Ein guter Einsatz von 6 Minuten bringt etwa 2–3 Punkte.

**Bedienung:**
- In der Klassenwahl öffnet Taste **K** oder der Knopf „Skillbaum“ den Baum der gewählten Klasse.
- Jede Klasse hat **6 Fähigkeiten in 3 Reihen**. Eine Fähigkeit der Reihe 2 braucht eine aus Reihe 1, eine aus
  Reihe 3 eine aus Reihe 2.
- Kosten: Reihe 1 kostet 1 Punkt, Reihe 2 kostet 2, Reihe 3 kostet 3. Alle 6 zusammen kosten 12 Punkte.
- Klick kauft. **„Punkte zurückholen“** setzt den Baum der Klasse kostenlos zurück.

| Klasse | Reihe 1 (1 Punkt) | Reihe 2 (2 Punkte) | Reihe 3 (3 Punkte) |
|---|---|---|---|
| Soldat | Ruhige Hand: +10 % Schaden · Schnellabzug: +10 % Feuerrate | Sprinter: Dash-Abklingzeit −1,5 s · Vollmantel: startet mit Durchschlag 1 | Adrenalin: nach jedem Dash 3 s +40 % Feuerrate · Doppellauf: startet mit Kugelhagel 1 |
| Ingenieur | Startdrohne: startet mit 1 Drohne · Feinmechanik: Geschütze +15 % Schaden | Vierter Turm: +1 Geschütz · Robuste Türme: Geschütze +50 % Leben | Schwarmlogik: startet mit 1 weiteren Drohne · Selbstreparatur: Geschütze heilen 5 Leben/s |
| Geologe | Erzspürer: +20 % Erz · Sprengkopf: Granaten +15 % Schaden | Schnellbohrer: Abbau 30 % schneller · Weitwurf: Granatenreichweite +30 % | Kettenreaktion: startet mit Splittergranate 1 · Erzrausch: Erz abbauen gibt auch Erfahrung |
| Tank | Dornen: startet mit Dornenpanzer 1 · Dicke Haut: +5 % Rüstung | Bollwerk: +40 Leben · Schulterstoß: Dash stößt Gegner weg und macht 20 Schaden | Unbeugsam: unter 30 % Leben +20 % Rüstung · Dornenkönig: Dornenschaden ×2 |

**Speichern:** Klassen-Erfahrung und gekaufte Fähigkeiten werden mit dem Fabrik-Spielstand im Browser
gespeichert. „Spielstand zurücksetzen“ löscht auch sie.

## Nicht-Ziele (diese Fassung)

- Neue Grafiken über Platzhalter-Formen hinaus.
- Eigene Waffe für den Tank, zum Beispiel Nahkampf. Das wäre ein eigener Schritt.
- Ein Skillbaum, der sich über das Prestige-System zurücksetzt. Das Prestige-System gibt es noch nicht.

## Stufen

1. Dash und Rüstung (Grundlage).
2. Tank-Klasse und die acht Klassen-Boni.
3. Skillbäume mit Klassen-Erfahrung, Bildschirm und Speichern.
