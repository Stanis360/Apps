# Tiefenkolonie – Glutofen

**Status:** Entwurf am 2026-12-22 gezeigt, Stanis: „kannst du dann auch einbauen“. Entwurf zum Ausprobieren: https://claude.ai/artifact/7R8m2RY3WVjew2RRKReNKa

## Vorgabe von Stanis

Der Glutofen versorgt 12 Maschinen, die Stufe davor 6. Ein Dampfgenerator versorgt schon 6, deshalb bleibt beim Dampf alles wie bisher. Alle übrigen Zahlen sind Startwerte von Claude.

## Regeln

- Frei nach Boss 3 (Glutwurm), bleibt nach einer Neugründung frei. Einer je Kolonie, 2 × 2 Felder, überall baubar.
- Kosten: 40 Eisenbarren, 20 Stahl, 10 Glutstein.
- 24 MW. Solange er brennt, darf jede Maschine 2 MW ziehen statt 1 und läuft damit doppelt so schnell (+100 % des Grundtempos statt +50 %).
- Kohle deckt höchstens das erste MW je Maschine, der Ofen den Rest: Bonus = 50 % × (Kohle + Glut) / arbeitende Maschinen.
- Befüllen von Hand: 5 Glutstein je Ladung, höchstens 20. Volle Last verbrennt 1 Glutstein in 2 Minuten, bei weniger Bedarf entsprechend weniger, ohne Arbeit nichts.
- Abriss gibt alles zurück, nur der angebrannte Glutstein ist verloren.

## Warum so

- Mehr Megawatt allein wären nutzlos: Ohne den Ofen endet der Bonus bei 1 MW je Maschine, und dafür reicht Kohle.
- Glutstein gibt es nur aus Schicht 3, und die Schmieden brauchen ihn auch. Würde der Ofen sich selbst aus dem Lager bedienen, fehlte er dort.

## Technik

- Werte in `src/logic/glutofen.ts`, Strom in `Factory.runPower`. Der Fortschritt des Ofens zählt in MW-Takten.
- Spielstand Version 10: neuer Wert `fuel` je Gebäude, ältere Stände laden mit 0.

## Später

- Montagewerk (Schicht 4): Idee 10 MW, wird dort festgelegt.
- Der Bohrer für Schicht 3 (nach Boss 5) könnte den Ofen von allein nachfüllen.
