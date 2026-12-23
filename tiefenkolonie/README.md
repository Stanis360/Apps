# Tiefenkolonie

Survivors-Spiel mit Fabrik-Twist auf einem fremden Planeten. Konzept: `docs/superpowers/specs/2026-12-20-tiefenkolonie-design.md`.

**Stand: Einsatz und Fabrik spielbar und verbunden.** Sieben Klassen (Soldat, Ingenieur, Geologe, Tank, ab der ersten neuen Kolonie der Käferzähmer, ab der zweiten der Brenner, ab der dritten der Blitzwerfer) mit eigenen Boni und Skillbäumen, vier Schichten mit zufälligen Höhlen, neun Gegnerarten und vier Bosse (Brutmutter, Kristallkönigin, Glutwurm, Eisenkoloss).

## Steuerung

| Taste | Aktion |
|---|---|
| WASD / Pfeiltasten | Bewegen (die Waffe schießt automatisch) |
| 1 – 7 im Menü | Klasse wählen |
| K im Menü | Skillbaum der gewählten Klasse |
| S im Menü | Schicht wechseln (sobald eine weitere frei ist) |
| G im Menü | Gefahrenstufe wechseln (ab der zweiten Kolonie) |
| P in der Basis | Sternenbaum und neue Kolonie |
| Leertaste | Dash: kurzer Sprung, dabei unverwundbar (alle 6 Sekunden, mit Stiefeln öfter) |
| T | Geschütz aufstellen (nur Ingenieur; ist das Limit voll, wird das älteste versetzt) |
| 1 / 2 / 3 | Verbesserung beim Level-up wählen |
| 1 / 2 nach dem Boss | Beute sichern oder tiefer fahren (Endlosmodus) |
| Esc | Pause |
| M | Ton an / aus (überall) |

### Am Handy

Läuft ohne Tastatur, am besten quer. Das Spiel merkt selbst, ob mit dem Finger oder mit Tastatur und Maus gespielt wird, und wechselt Knöpfe und Texte (`src/logic/touch.ts`).

- **Einsatz:** links der Stick (er springt unter den Daumen), rechts Dash mit Abklingring, der Knopf für die Klassen-Fähigkeit (Turm, Ruf, Hitze, Ableiter) und Pause. Die Knöpfe liegen als Seiten-Elemente über dem Spiel (`src/touchControls.ts`).
- **Basis:** ziehen verschiebt die Karte, zwei Finger zoomen (auch beim Bauen). Unten ein Gebäude wählen und aufs Feld tippen, Bänder ziehen. Links unten: Abreißen, Drehen, Fertig. Der erste Tipp auf eine Maschine oder ein Gebiet zeigt die Info, der zweite kauft oder verbessert. Der Aufzug fährt sofort.
- **Neue Texte mit Tasten** in `de.ts` immer mit `say(Tastatur, Finger)` schreiben; ein Test prüft das.

- **Erz abbauen:** still neben einer blauen Erzader stehen.
- **Flüchten:** 3 Sekunden auf dem Aufzug stehen, dann behältst du die ganze Beute. Wer stirbt, verliert die Hälfte.
- **Erz** wächst etwa alle 40 Sekunden nach.
- **Level-up-Karten:** Mindestens eine Karte gehört immer zur eigenen Klasse. Je Klasse gibt es vier weitere Boni und eine **Meisterkarte** (gelber Rand): auf Level 8 liegt sie sicher dabei, danach zufällig, und man kann sie einmal je Einsatz nehmen. Alle Karten und Zahlen: `docs/superpowers/specs/2026-12-22-tiefenkolonie-klassenboni-design.md`.
- **Klassen-Boni:** Jede Klasse hat zwei Boni ohne Obergrenze (z. B. Kugelhagel, Schwarm, Splittergranate, Dornenpanzer). Gedeckelt sind nur Kugeln pro Schuss (15), Drohnen (12) und Granaten pro Wurf (12).
- **Tank:** 180 Leben, 30 % Rüstung, langsamer. Heilt immer 2 Leben pro Sekunde (Level-up Koloss +0,5 je Stufe). Je 5 Leben über 100 macht er 1 % mehr Schaden. Keine Geschütze, keine Granaten.
- **Käferzähmer:** wird mit der ersten Neugründung gratis frei. Schwache Waffe, dafür zahme Käfer: Start mit 2, Platz für 5 (höchstens 15). Jeder 5. besiegte Gegner lässt ein Ei liegen, das nach 1 s schlüpft, wenn Platz ist. **Ruf (T):** alle Käfer rennen her und machen 3 s doppelten Schaden, alle 10 s. Regeln in `src/logic/bugs.ts`, Konzept: `docs/superpowers/specs/2026-12-22-tiefenkolonie-kaeferzaehmer-design.md`.
- **Brenner:** wird mit der zweiten Neugründung gratis frei. Flammenwerfer statt Kugeln: trifft alle in einem kurzen Kegel und setzt sie in Brand. Nach 5 s Dauerfeuer überhitzt er und fällt 1,5 s aus. **Hitzestoß (T):** lässt ab 30 % Hitze alles als Feuerring ab, je heißer, desto stärker. Regeln in `src/logic/flame.ts`, Konzept: `docs/superpowers/specs/2026-12-22-tiefenkolonie-brenner-design.md`.
- **Blitzwerfer:** wird mit der dritten Neugründung gratis frei. Jede Sekunde ein Blitz, der auf bis zu 3 weitere Gegner springt und je Sprung 15 % stärker wird. **Blitzableiter (T):** steht 6 s, alle 12 s; über ihn springt der Blitz zurück und trifft denselben Gegner mehrmals, wichtig beim Boss. Regeln in `src/logic/lightning.ts`, Konzept: `docs/superpowers/specs/2026-12-22-tiefenkolonie-blitzwerfer-design.md`.
- **Skillbaum:** Je Levelaufstieg im Einsatz 1 Klassen-Erfahrung (bei Tod die Hälfte), je 5 Erfahrung 1 Skillpunkt. 6 Fähigkeiten in 3 Reihen, „Punkte zurückholen“ ist kostenlos. Konzept: `docs/superpowers/specs/2026-12-21-tiefenkolonie-klassen-design.md`.
- **Töne und Musik:** werden im Browser erzeugt (`src/audio.ts`), ohne Dateien. Drei Musikstücke: Basis, Einsatz, Boss. Lautstärke von Musik und Tönen im Menü oben links; die Einstellung bleibt gespeichert. Gleiche Töne kurz hintereinander werden gebündelt.
- **Boss:** kommt nach 6 Minuten. Mit `?schnell=1` hinter der Adresse schon nach 60 Sekunden.

## Schichten

Jeder Einsatz bekommt eine neue, zufällige Höhle. Regeln: alles verbunden, freier Platz an Start und Aufzug, der Aufzug liegt weit genug weg, keine Gänge mit nur einem Feld Breite. Konzept: `docs/superpowers/specs/2026-12-22-tiefenkolonie-schicht2-design.md`.

- **Schicht 1 · Die Höhlen:** Schwärmer, Säure-Spucker, Boss Brutmutter.
  - **Wache Höhle:** schwerere Fassung von Schicht 1, im Menü bei der Schicht wählbar (S oder antippen), sobald die Brutmutter einmal besiegt ist. Gegner und Boss haben 1,5-faches Leben und 1,5-fachen Schaden, die Wellen starten so stark wie sonst nach einem Fünftel des Einsatzes, dafür +50 % Kristallerz. Gefahrenstufe und Endlosmodus kommen obendrauf. Werte: `AWAKE` in `src/logic/layers.ts`, Konzept: `docs/superpowers/specs/2026-12-23-tiefenkolonie-wache-hoehle-design.md`.
- **Schicht 2 · Die Kristallgrotten:** wird frei, sobald die Brutmutter einmal besiegt ist (gilt für alle Klassen). Größere Höhle mit Kristallsäulen, Gegner mit 1,5-fachem Leben, Schaden und Erfahrung, doppelt so viele.
  - **Panzerkäfer:** langsam und zäh. Schüsse von vorne (Gewehr, Drohnen, Geschütze) machen nur halben Schaden, also von der Seite oder von hinten treffen. Granaten, Laser, Dornen und Schulterstoß wirken voll.
  - **Splitterflieger:** Schwärme aus 5–8, fliegen über Wände. Ein blinkendes Warnzeichen am Bildrand zeigt 1 Sekunde vorher, woher sie kommen.
  - **Boss Kristallkönigin:** lässt alle 8 Sekunden Säulen um dich wachsen (Risse im Boden warnen 1 Sekunde vorher, nach 10 Sekunden zerfallen sie). Alle 5 Sekunden zielt sie mit einer roten Linie und schießt dann einen breiten Strahl: seitlich ausweichen oder dashen.
  - **Leuchterz:** 2 je abgebauter Ader, 15 von der Königin. Kommt ins Lager und wird für Leuchtkerne und Eck-Gebiete gebraucht.
- **Schicht 3 · Die Glutkammern:** wird frei, sobald die Kristallkönigin einmal besiegt ist. Größte Höhle (96 × 64). Gegner mit doppeltem Leben, 2,2-fachem Schaden und 1,6-facher Erfahrung. Konzept: `docs/superpowers/specs/2026-12-22-tiefenkolonie-schicht3-design.md`, Regeln in `src/logic/glut.ts`, Darstellung in `src/scenes/GlutCave.ts`.
  - **Lavaseen:** 15 Schaden pro Sekunde für dich. Gegner laufen außen herum, Schüsse fliegen darüber.
  - **Geysire:** brechen alle 7 Sekunden aus (1 Sekunde Warnung). 25 Schaden für dich, 120 für Gegner.
  - **Glutkäfer:** zäh, hinterlässt beim Sterben 4 Sekunden lang eine Lavapfütze, die auch Gegner verbrennt.
  - **Magmaspringer:** springt dorthin, wo du beim Absprung stehst. In der Luft trifft ihn nichts.
  - **Boss Glutwurm:** gräbt sich unter dir durch und bricht nach 1 Sekunde Warnung aus. Taucht er neben einem Geysir auf, ist er 3 Sekunden benommen und nimmt doppelten Schaden.
  - **Glutstein:** 2 je abgebauter Ader, 15 vom Wurm. Für Waffe und Rüstung ab Stufe 6 und für Glutkerne.

- **Schicht 4 · Die Magnethallen:** wird frei, sobald der Glutwurm einmal besiegt ist. Höhle 104 × 70. Gegner mit 2,5-fachem Leben, 2,6-fachem Schaden und 1,7-facher Erfahrung. Konzept: `docs/superpowers/specs/2026-12-22-tiefenkolonie-schicht4-design.md`, Regeln in `src/logic/magnet.ts`, Darstellung in `src/scenes/MagnetCave.ts`.
  - **Magnetfelsen:** ruhen 5 Sekunden, warnen 1 Sekunde, ziehen dann 2 Sekunden alles heran und knallen. 25 Schaden für dich, 150 für Gegner.
  - **Rollassel:** zielt und rollt dann geradeaus los. Prallt sie gegen eine Wand, liegt sie 3 Sekunden auf dem Rücken und nimmt doppelten Schaden.
  - **Kugelfänger:** biegt Schüsse in seiner Nähe zu sich hin und schützt so die anderen. Zuerst ausschalten.
  - **Boss Eisenkoloss:** seine Platten halten 70 % des Schadens ab. Zieht ihn ein Magnetfelsen, reißen sie für 8 Sekunden ab. Er stampft (1 Sekunde Warnung) und wirft Platten, die zurückkommen.
  - **Magneterz:** 2 je abgebauter Ader, 15 vom Koloss. Für das Montagewerk, die Bauteile und den zweiten Bohrer.
- **Schicht 5 · Das Urnest:** wird frei, sobald der Eisenkoloss einmal besiegt ist. Höhle 112 × 76. Gegner mit 3-fachem Leben, 3-fachem Schaden und 1,8-facher Erfahrung. Konzept: `docs/superpowers/specs/2026-12-22-tiefenkolonie-schicht5-design.md`, Regeln in `src/logic/urnest.ts`, Darstellung in `src/scenes/Urnest.ts`.
  - **Brutnester:** 6 Stück, je 750 Leben. Alle 5 Sekunden schlüpfen Schwärmer: am Anfang einer, nach 75 Sekunden zwei, nach 150 Sekunden drei. Ihr Schleim bremst dich um 35 %. Ein zerstörtes Nest gibt 5 Bernstein und macht die Wellen kleiner (alle zusammen 40 %). Ein Pfeil zeigt zum nächsten Nest.
  - **Teiler** zerfällt in 3 kleine Käfer. **Amme** heilt Käfer in ihrem Kreis (36 Leben pro Sekunde) und weicht dir aus.
  - **Boss Urmutter** in 3 Abschnitten: Kugelringe, dann ein Säurestrahl mit 1 Sekunde Zielzeit, dann gräbt sie und bricht unter dir aus. Dazwischen wächst neben ihr ein Nest: Sie trinkt daran, heilt sich und ist unverwundbar, bis das Nest zerstört ist. Danach ist sie 4 Sekunden benommen und nimmt doppelten Schaden.
  - **Bernstein:** 2 je abgebauter Ader, 5 je Nest, 25 von der Urmutter. Für das Roboterwerk, den Grubenroboter und den dritten Bohrer.

## Basis und Fabrik

Das Spiel startet in der **Basis**. Konzept: `docs/superpowers/specs/2026-12-21-tiefenkolonie-fabrik-design.md`.

| Taste / Maus | Aktion |
|---|---|
| 1 – 9, 0 | Förderband, Bohrmine, Schmelze, Lager, Werkbank, Waffenschmiede, Rüstungsschmiede, Hochofen, Heizkessel, Dampfgenerator wählen; auf Seite 2: Teiler, Kreuzung, Ausgabe, Elektronikwerk, Legierungsofen, Labor, Handelsposten |
| Tab / Knopf rechts unten | andere Seite der Bauleiste |
| Linksklick | bauen; Förderbänder mit gedrückter Maus ziehen; ohne Auswahl auf eine Schmiede: zeigt, was fehlt |
| Aufzug anklicken / Enter | in den Einsatz (Klassenwahl; Esc führt zurück) |
| R | Drehen |
| Rechtsklick | abreißen (Kosten kommen voll zurück) |
| Rechte Maus ziehen / WASD | Kamera verschieben |
| Mausrad | Zoom |
| Esc | Auswahl aufheben |

- **Kette:** Bohrmine → Schmelze → Barren. Werkbank: 2 Eisenbarren + 1 Kupferbarren → Waffenteil. Eisen und Kupfer am besten auf **getrennten Bändern** zuführen: Auf einem gemischten Band kann die Werkbank festlaufen (die Info beim Darüberfahren sagt es dann).
- **Schmieden:** Die Waffenschmiede sammelt Waffenteile (vom Band und aus dem Lager), die Rüstungsschmiede Eisenbarren (nur vom Band). Von selbst schmieden sie nichts: Schmiede anklicken und bestätigen oder den Knopf „Kristallerz verteilen“ links oben nehmen (so bis 7; Stufe 6 und 7 kosten dazu 40 und 80 Glutstein, Stufe 8 und 9 siehe Montagewerk): Waffe +20 % Schaden der Hauptwaffe, Rüstung +20 Leben je Stufe.
- **Lager-Grenze:** Erz, Barren und Waffenteile haben je Sorte eine Grenze. Ist eine Sorte voll, staut das Band vor dem Lager. Kristallerz, Leuchterz, Glutstein, Magneterz, Bernstein und Bauteile sind unbegrenzt. Lager-Stufen (ohne Bauauswahl aufs Lager klicken): 100 / 200 / 400 / 800 / 1600 je Sorte für 20 / 40 / 80 / 160 Kristallerz. Die Stufe gilt für alle Lager zusammen. Was schon über der Grenze liegt, bleibt erhalten.
- **Kohle und Stahl:** Im Gebiet West liegt ein Kohlefeld (6 × 6). Der Hochofen (Taste 8, 30 Eisenbarren + 10 Kupferbarren) macht aus 1 Eisenbarren + 1 Kohle in 4 s einen Stahl. Stahl brauchen Waffe und Rüstung ab Stufe 4 (15, dann 30) und das Lager für Stufe 4 und 5 (20 und 40). Spielstand Version 6, ältere Stände laden mit 0 Kohle und Stahl.
- **Leuchtkerne:** Ohne Bauauswahl auf Bohrmine, Schmelze, Werkbank oder Hochofen klicken und bestätigen. Kern I kostet 10 Leuchterz (50 % schneller), Kern II weitere 25 (doppelt so schnell). Die Maschine glüht türkis, je Stufe ein Kristall. Kern III (Glutkern) kostet weitere 15 Glutstein (2,5-mal so schnell). Abriss gibt alles zurück. Spielstand Version 7, mit Glutstein Version 9.
- **Strom:** Kohlemine → Heizkessel (Taste 9) → Dampfgeneratoren (Taste 0). Ein Heizkessel macht Dampf für 2 Dampfgeneratoren, die mit einer Kante an ihm stehen müssen. Jeder liefert 6 MW, jede arbeitende Bohrmine, Schmelze, Werkbank und jeder Hochofen braucht 1 MW. Der Strom verteilt sich ohne Kabel. Voll versorgt laufen Maschinen 50 % (vom Grundtempo) schneller, bei Mangel anteilig weniger, ohne Strom normal. Ein voll ausgelasteter Kessel verbrennt 1 Kohle in 2 s, sonst nur nach Bedarf. Konzept: `docs/superpowers/specs/2026-12-22-tiefenkolonie-strom-design.md`. Spielstand Version 8.
- **Glutofen:** Frei nach dem Glutwurm (Boss 3), einer je Kolonie, Knopf rechts oben. Kostet 40 Eisenbarren, 20 Stahl und 10 Glutstein, steht überall und braucht weder Band noch Dampfgenerator. Zum Befüllen anklicken: 5 Glutstein je Ladung, höchstens 20. Er liefert 24 MW, und solange er brennt, darf jede Maschine 2 MW ziehen und läuft damit doppelt so schnell. Kohle deckt das erste MW je Maschine, der Ofen den Rest. Volle Last verbrennt 1 Glutstein in 2 Minuten, ohne Arbeit verbrennt er nichts. Konzept: `docs/superpowers/specs/2026-12-22-tiefenkolonie-glutofen-design.md`. Spielstand Version 10.
- **Montagewerk:** Frei nach dem Eisenkoloss (Boss 4), eins je Kolonie, Knopf rechts oben. Kostet 60 Eisenbarren, 30 Stahl und 10 Magneterz. Macht aus 2 Stahl vom Band und 1 Magneterz aus dem Lager in 20 Sekunden ein Bauteil, das direkt ins Lager geht. Braucht 10 MW und bekommt sie zuerst; mit weniger Strom läuft es langsamer, ohne steht es. Regeln in `src/logic/montagewerk.ts`. Spielstand Version 11.
  - **Waffe und Rüstung Stufe 8 und 9:** 20 und 40 Bauteile, dazu Kristallerz. Gekauft werden sie wie die Stufen davor.
  - **Stiefel:** Montagewerk anklicken und bestätigen. 3 Stufen für 10, 20 und 30 Bauteile, je Stufe ist der Dash 1 Sekunde früher bereit.
- **Roboterwerk:** Frei nach der Urmutter (Boss 5), eins je Kolonie, Knopf rechts oben. Kostet 80 Eisenbarren, 40 Stahl und 10 Bernstein, braucht weder Strom noch Band. Anklicken und bestätigen baut den Grubenroboter, der in jeden Einsatz mitkommt. Stufe 1 (20 Bauteile, 20 Bernstein) gräbt Adern in deiner Nähe ab, Stufe 2 (30, 40) schießt mit einem Viertel deines Schadens, Stufe 3 (40, 60) rettet dich einmal je Einsatz unter 30 % Leben und schützt dich 5 Sekunden. Eine neue Kolonie beginnt ohne ihn. Regeln in `src/logic/roboterwerk.ts`, Darstellung in `src/scenes/MineBot.ts`. Spielstand Version 12.
- **Teiler und Kreuzung:** Der Teiler verteilt ein Band reihum auf alle Bänder und Maschinen ringsum und führt auch zwei Zuläufe zusammen. Über eine Kreuzung laufen zwei Bänder hinweg, ohne sich zu mischen.
- **Ausgabe:** Anklicken und eine Ware wählen: Sie kommt aus dem Lager auf die angrenzenden Bänder, 30 Stück bleiben immer liegen. Kostet 20 Eisenbarren und 10 Stahl.
- **Handelsposten:** Einer je Kolonie (30 Eisenbarren, 15 Kupferbarren). Bis zu drei Aufträge tauschen Ware aus dem Lager gegen Kristallerz oder seltene Beute. Neue kommen nach jedem Einsatz ab 2 Minuten. Regeln in `src/logic/orders.ts`.
- **Titan und Quarz:** Titanerz liegt in Nordost, Quarz in Südwest. Die Schmelze macht daraus Titanbarren und Glas. Elektronikwerk: 2 Kupferbarren + 1 Glas → Schaltkreis in 5 s. Legierungsofen: 1 Titanbarren + 1 Stahl → Titanstahl in 6 s.
- **Labor:** Eins je Kolonie (40 Eisenbarren, 20 Stahl, 10 Titanbarren). Anklicken öffnet die Auswahl: sieben Module mit je 3 Stufen aus Schaltkreisen und Titanstahl, höchstens drei gleichzeitig eingesetzt, Tauschen kostenlos. Regeln in `src/logic/modules.ts`, Konzept: `docs/superpowers/specs/2026-12-22-tiefenkolonie-ausbau-design.md`. Spielstand Version 13.
- **Gebiete freikaufen:** Die Karte ist 112 × 72 Felder groß. Frei ist nur die Mitte (64 × 40). Ringsum liegen 8 gesperrte Gebiete: Nord und Süd kosten je 60 Kristallerz, West und Ost je 100. Die Ecken kosten 20 bzw. 30 Leuchterz und brauchen erst eine angrenzende Seite. Zum Kaufen ohne Bauauswahl auf das Gebiet klicken und bestätigen. Nord, Süd, Nordwest und Südost enthalten neue Erzfelder, West ein Kohlefeld, Nordost Titan, Südwest Quarz; Ost ist der Platz für die Bohrer.
- **Kristallerz verteilen:** Kristallerz wird nie von selbst verbraucht. Der Knopf links oben zeigt alles, wofür man es ausgeben kann (Waffe, Rüstung, Lager, Gebiete), mit Preis und was noch fehlt. Er ist gelb, sobald etwas bezahlbar ist.
- **Kristallerz** kommt aus Einsätzen: Die Erz-Beute landet als Kristallerz im Lager (bei Tod die Hälfte). Später holen es auch Bohrer.
- **Bohrer für alte Schichten:** Boss 3 gibt den Bohrer für Schicht 1 frei (2 Kristallerz pro Minute, 40 Eisenbarren + 20 Stahl + 30 Glutstein), Boss 4 den für Schicht 2 (1 Leuchterz pro Minute, 80 Eisenbarren + 40 Stahl + 30 Magneterz), Boss 5 den für Schicht 3 (1 Glutstein pro Minute, füllt zuerst den Glutofen, 120 Eisenbarren + 60 Stahl + 30 Bernstein). Boss 3 ist der Glutwurm, Boss 4 der Eisenkoloss, Boss 5 die Urmutter. Je Schicht ein Bohrer, nur im Gebiet Ost, ohne Band und Strom. Zählt nicht für Sterne. Regeln in `src/logic/drills.ts`, Konzept: `docs/superpowers/specs/2026-12-22-tiefenkolonie-bohrer-design.md`.
- Die Fabrik läuft auch während des Einsatzes weiter, solange das Spiel offen und sichtbar ist.
- Der Spielstand (Fabrik, Klassen-Erfahrung, Skillbäume) wird im Browser gespeichert (alle 10 Sekunden, beim Einsatz-Start, nach dem Ergebnis und beim Verlassen).

## Prestige: Neue Kolonie

Konzept: `docs/superpowers/specs/2026-12-22-tiefenkolonie-prestige-design.md`.

- **Neu gründen:** Knopf „Neue Kolonie“ in der Basis. Geht, sobald in dieser Kolonie die Kristallkönigin besiegt ist. Bringt 1 Stern je 100 Kristallerz, das in dieser Kolonie aus Einsätzen kam.
- **Weg:** Gebäude, Leuchtkerne, Lager, alle Stufen, Gebiete. **Bleibt:** Sterne und Boni, Klassen-Erfahrung, Skillbäume, freie Schichten.
- **Sternenbaum:** 9 dauerhafte Boni in drei Spalten (1, 2 und 3 Sterne), dazu Sternenkraft ohne Obergrenze (3 Sterne: +5 % Schaden und Startleben). Start-Boni wirken beim Kauf sofort.
- **Gefahrenstufen:** Jede Gründung macht eine Stufe frei. Je Stufe haben Gegner +25 % Leben und +15 % Schaden, dafür gibt es +25 % Kristallerz. Leuchterz bleibt gleich.
- Alte Spielstände: Das bisher verdiente Kristallerz wird aus Lager, Stufen und Gebieten zurückgerechnet. Gespeichert unter `tiefenkolonie.prestige`.

## Endlosmodus

Konzept: `docs/superpowers/specs/2026-12-22-tiefenkolonie-endlos-design.md`. Regeln in `src/logic/endless.ts`.

- **Frei**, sobald die Kristallkönigin einmal besiegt ist. Dann kommt nach jedem Boss die Frage: Beute sichern oder tiefer fahren.
- **Je Tiefe:** neue Höhle, 3 Minuten, dann der Boss. Gegner haben je Tiefe 1,5-faches Leben und 1,2-fachen Schaden, malgenommen und zusätzlich zur Gefahrenstufe. Ab Tiefe 5 kommen zwei Bosse: der eigene und die Kristallkönigin (in Schicht 2 die Brutmutter). Lebt ein Boss dort länger als 1 Minute, wird er alle 20 Sekunden wütender (Schaden × 1,4, etwas schneller).
- Level, Karten, Leben, Beute, Schild und Käferrudel kommen mit, Geschütze nicht. Wer stirbt, verliert die Hälfte der ganzen Beute.
- Besiegte Bosse und Rekorde (je Klasse und Schicht, im Menü auf der Klassenkarte) zählen sofort. Gespeichert unter `tiefenkolonie.endlos`.

## Grafik

Alle Bilder malt das Spiel beim Start selbst, es gibt keine Bilddateien. Der Stil: dunkler Rand, Licht von links oben, grobe Struktur.

- `src/gfx/paint.ts`: Pinsel (`vol` für runde Körper, `plate` für Bleche, `limb`, `shard`, `glow`). `paintTex` legt ein Bild mit mehreren Bewegungsbildern an.
- `src/gfx/terrain.ts`: Höhlenboden und Fels, Farben je Schicht in `THEMES`. Gemalt wird in Stücken, das Sichtbare zuerst.
- `src/gfx/sprites.ts`: Figuren, Gegner, Bosse, Geschosse, Effekte.
- `src/gfx/machines.ts`: Maschinen (`DRAW`), Waren (`ITEMS`), Erze im Boden (`ORES`). Eine neue Maschine oder Ware braucht dort einen Eintrag, ein neues Erz dazu einen in `BaseLook`.
- `RunLook`, `BaseLook` und `Backdrop` in `src/scenes/` bewegen das Ganze und kennen keine Spielregeln. Neue Karten bekommen ihr Bild in `upgradeArt.ts`.
- Ruckelt ein Einsatz länger als 3 s, fallen Schatten, Lichtkegel und Schwebeteilchen weg.

## Entwickeln

```bash
npm install
npm run dev      # Spiel lokal starten
npm test         # Spielregeln testen
npm run smoke    # automatischer Durchlauf im Browser
npm run smoke:prestige  # kurzer Durchlauf nur für Prestige
npm run smoke:boni  # Durchlauf nur für die Klassen-Boni
npm run smoke:zaehmer   # kurzer Durchlauf nur für den Käferzähmer
npm run smoke:endlos    # Durchlauf nur für den Endlosmodus
npm run smoke:brenner   # kurzer Durchlauf nur für den Brenner
npm run smoke:glut      # Durchlauf nur für Schicht 3
npm run smoke:magnet    # Durchlauf nur für Schicht 4 und das Montagewerk
npm run smoke:urnest    # Durchlauf nur für Schicht 5 und das Roboterwerk
npm run smoke:blitz     # kurzer Durchlauf nur für den Blitzwerfer
npm run smoke:strom     # kurzer Durchlauf nur für Strom
npm run smoke:touch     # Durchlauf nur für die Handy-Steuerung
npm run smoke:bohrer    # kurzer Durchlauf nur für die Bohrer
npm run smoke:ofen      # kurzer Durchlauf nur für den Glutofen
npm run smoke:verteilen  # kurzer Durchlauf nur für „Kristallerz verteilen“ am Handy
npm run smoke:wach      # kurzer Durchlauf nur für die Wache Höhle (Tastatur und Handy)
npm run smoke:ausbau    # Durchlauf nur für Teiler, Kreuzung, Ausgabe, Titan, Quarz, Labor und Handelsposten
npm run build    # fertige Fassung in dist/
npm run build:artifact  # Fassung für den privaten Link (Phaser vom CDN) in dist-artifact/
```

Test-Parameter (nur zusammen mit `?test=1`): `&seed=123` erzeugt eine feste Höhle, `&schicht=2` bis `&schicht=4` startet direkt in dieser Schicht.

Spielregeln liegen ohne Phaser in `src/logic/` (getestet), die Darstellung in `src/scenes/`, alle Texte in `src/texts/de.ts`.
