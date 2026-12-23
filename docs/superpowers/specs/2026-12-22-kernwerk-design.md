# Kernwerk – erste spielbare Version

**Status:** freigegeben am 2026-12-22 (Stanis: „Ja, so bauen“). Konzept: https://claude.ai/artifact/YUNLWoPDtmASLXzFTHwF9H · Entwurf zum Antippen: https://claude.ai/artifact/GhLL2m1sif9DLCh1p9W3ki

## Ziel

Fabrikspiel in 2D für den PC-Browser, in Richtung Dyson Sphere Program, aber mit eigenem Ziel: ein Schacht bis zum Planetenkern, 60 Bohrrohre tief. Etwa eine Stunde je Planet. Kein Kampf, keine Spielfigur, keine Handy-Steuerung.

## Regeln

- Zwei Startplaneten: Eis (Nickelerz, Methaneis, Wassereis) und Lava (Titanerz, Basalt, heiße Spalten). Je Planet ein eigener Spielstand, der sich selbst speichert.
- Kette: Bohrmine → Schmelze (1:1) → Montagewerk (2 Folie/Faser + 1 Barren → 1 Bohrrohr) → Kernbohrer.
- Maschinen legen Fertiges auf jedes angrenzende Band, das nicht in sie hineinführt. Nur Bänder haben eine Richtung.
- Die Landekapsel nimmt Barren und Folie/Faser an. Daraus wird gebaut. Start: 100 Barren. Abriss gibt die Kosten voll zurück, also kann man sich nicht festfahren.
- Strom verteilt sich ohne Kabel. Minen, Schmelzen und Montagewerke laufen ohne Strom mit 40 %, voll versorgt mit 100 %. Der Kernbohrer braucht Strom, je Schicht mehr. Solarfelder arbeiten nur am Tag.
- Nur ein Kernbohrer je Planet. Das Tiefenkraftwerk liefert mehr, je tiefer der Schacht ist.
- Der Planet verändert sich mit der Tiefe: Lavaflüsse werden schmaler (Bauland), Erdwärmewerke bis 70 % schwächer. Auf dem Eis werden die Spalten breiter; stehende Gebäude bleiben.
- Ein Hinweis zeigt immer den nächsten Schritt. Am Kern gibt es eine Siegmeldung, danach geht es weiter.

Alle Zahlen stehen in `kernwerk/src/daten.ts`.

## Wege

- **2D im Browser, Zeichnung direkt auf Canvas (gewählt):** Grafik aus dem freigegebenen Entwurf bleibt gleich. Vite, TypeScript und Vitest wie bei Tiefenkolonie, aber ohne Phaser, weil das Spiel weder Physik noch Szenen braucht.
- Phaser: gleiche Technik wie Tiefenkolonie, aber die Grafik müsste neu gebaut werden.
- 3D-Kugelplanet: näher an der Vorlage, von Stanis zugunsten von 2D verworfen.

## Nicht dabei

Weitere Schächte, Forschung, weitere Planeten, Handel, Ton.

## Nachtrag: Forschung, Leistung und Meilensteine

Von Stanis am 22.12.2026 am Entwurf freigegeben.

- **Forschung:** 52 je Planet in vier Ästen, 44 fest und 8 endlos. Material kommt aus dem Lager der Landekapsel, die Zeit läuft in Laboren (mehrere Labore addieren sich). Abweichung vom Konzept: Das Material geht nicht per Band ins Labor, damit es dieselbe Quelle hat wie das Bauen.
- **Leistung:** 12 Maschinen, je fünf Stufen (+10, 25, 45, 70, 100 %), bezahlt mit Bauteilen aus dem Teilewerk, sofort und ohne Labor. Boni aus beiden Bäumen multiplizieren sich.
- **Proben:** 10 je Rohr ab der zweiten Schicht, direkt ins Lager. Ein fertiger Schacht holt mit weiteren Rohren Proben aus einer wählbaren Schicht, damit nie eine Sorte ausgeht.
- **Schächte:** bis zu zwölf, jeder mit eigener Tiefe. Ein neuer Kernbohrer setzt den tiefsten freien Schacht fort.
- **Zwei Planeten:** Raumfrachter und Funkstrom arbeiten über den gespeicherten Stand des anderen Planeten; es läuft immer nur ein Planet.
- **Alte Spielstände** der ersten Version laden weiter.

## Nachtrag: Sternenkarte, vier Planeten und Sternentor

Von Stanis am 22.12.2026 am Entwurf freigegeben („gleich alle vier Planeten“).

- **Reise:** Alle Planeten eines Spielstands laufen gleichzeitig, der sichtbare mit 60 Schritten je Sekunde, die anderen mit 30. Das ersetzt den Nachtrag oben, nach dem immer nur ein Planet lief.
- **Flug:** Start auf Eis oder Lava. Weiter geht es, wenn alle Planeten des Sonnensystems ihren Kern erreicht haben und eine Startrampe mit 500 Barren, 200 Folie (oder dem Gegenstück) und 20 Motoren beladen ist. Die Ladung liegt nach der Landung im Lager.
- **Fracht:** Raumfrachter gibt es ab dem ersten Kern ohne Forschung. Die alte Forschung „Raumfrachter“ vergrößert jetzt den Frachtraum. Barren kommen als fremdes Metall an, das nur Teilewerke verwenden.
- **Teile:** Formfeder, Kernrechner und Großzelle für die Leistungsstufen VI bis X und das Sternentor.
- **Geteiltes Wissen (Ergänzung beim Bauen):** Die Äste Fabrik, Strom und Bohren sowie alle Leistungsstufen gelten auf allen Planeten, der vierte Ast nur auf seinem.
- **Boni:** je Kern dauerhaft für alle Planeten, doppelt bei zwölf fertigen Schächten.
- **Sternentor:** Abschnitt n kostet 50·n Teile aus allen Lagern und setzt 100·n MW Kernenergie voraus (wird nicht verbraucht). Dahinter liegt ein neues Sonnensystem: Kernbohrer brauchen je System 50 % mehr Strom und Zeit, Flug und Tor kosten entsprechend mehr.
- **Alte Spielstände** einzelner Planeten werden beim Laden zu einer Reise zusammengefasst.

## Nachtrag: Strommasten

Von Stanis am 22.12.2026 gewünscht, ersetzt den gemeinsamen Stromtopf je Planet.

- **Strommast:** 15 Barren, von Anfang an baubar. Er nimmt den Strom aller Kraftwerke im Umkreis von 7 Feldern auf und verteilt ihn dort kabellos. Berühren sich zwei Kreise, bilden die Masten ein Netz. Jedes Netz rechnet Erzeugung, Bedarf und Akkus für sich.
- **Außerhalb:** Kraftwerke liefern und verbrennen nichts, Maschinen arbeiten mit 40 %, der Kernbohrer steht. Ein Blitz blinkt über diesen Gebäuden.
- **Strom ohne Gebäude** (Wärmerohre, Funkstrom) geht in das Netz an der Landekapsel, sonst in das älteste.
- **Alte Spielstände** bekommen beim ersten Laden kostenlos so viele Masten, dass alles in einem Netz hängt.

## Nachtrag: Grafik und Erweiterungen (2026-12-22, freie Hand von Stanis)

Entschieden von Claude, Stanis kann alles ändern:

- **Grafik:** Böden, Flüsse, Lava, Wolkenschatten und Planetenkugeln entstehen in WebGL 2. Gebäude haben Lichtkanten, Schatten nach Sonnenstand und beleuchten nachts ihre Umgebung. Ohne Grafikkarte, oder wenn der Rechner dauerhaft zu langsam ist, malt das Spiel den Boden einfacher.
- **Umspannwerk** (2 × 2 Felder, 150 Barren, 60 Folie): Mast mit 14 statt 7 Feldern Umkreis, ab 13 Rohren Tiefe.
- **Taktgeber** (200 Barren, 100 Folie, 4 MW): berührende Maschinen arbeiten 50 % schneller, höchstens zwei wirken auf eine Maschine. Ab 30 Rohren Tiefe.
- **Laterne** (3 Barren): Licht bei Nacht, ohne Strom.
- Beide neuen Werke brauchen keine Forschung, damit die Zahl von 52 Forschungen bleibt. Wer schon einen Kern hat, darf sie auf jedem Planeten sofort bauen.
- **Unwetter** je Planet an jedem zweiten Nachmittag: Schneesturm (Wind ×2, Sonne halb), Ascheregen (Erdwärme ×1,25, Sonne halb), Salzwind (Wind ×3). Der Sandsturm bleibt wie bisher.
- **Meteoriten** alle 200 Sekunden, liegen 120 Sekunden. Nach dem ersten fremden Kern bringen sie auch Metalle anderer Planeten.
- **Bedienung:** Töne, Statistik, Tempo bis 3×, Pipette, Rückgängig, Tastenübersicht.
- Vier neue Meilensteine, zusammen 24.

## Nachtrag: 3D-Bilder, Aufträge und Bodenbeläge (Nacht zum 2026-12-23, freie Hand von Stanis)

Entschieden von Claude, Stanis kann alles ändern:

- **Grafik:** Das Spiel bleibt 2D. Gebäude, Erze, Felsen, Pflanzen, Waren, Bänder, Sternentor und Raumschiff sind jetzt aber 3D-Modelle, die vorab als Bilder gerendert werden: schräg von oben, mit fünf Schattenständen und eigenem Nachtlicht. Quellen in `kernwerk/render/`.
- **Aufträge der Raumstation:** ab 100 gelieferten Barren, immer drei offen, ohne Frist und ohne Strafe. Bezahlt wird aus dem Lager, der Lohn sind Bauteile und Metalle. Ablehnen bringt sofort einen anderen. So bekommen volle Lager einen Zweck.
- **Bodenbeläge:** Stahl, Beton, Warnstreifen, je Feld 1 Barren, beim Aufnehmen zurück. Reine Zierde, alles darf darauf stehen.
- **Freie Sicht:** U blendet die Bedienung aus.
- Zwei neue Meilensteine (5 und 25 Aufträge), zusammen 26.
- **Leben auf der Karte:** ein Wartungsroboter je 7 Maschinen (höchstens 6) fährt zwischen den Gebäuden, Wolkenschatten ziehen über den Boden. Beides hat keinen Einfluss auf das Spiel. Krater von Meteoriten glühen und kühlen ab.
- **Ohne Grafikkarte:** Der Boden wird einmal als Standbild gemalt, statt auf die einfache Fassung zurückzufallen. Dabei behoben: Auf langsamen Rechnern blieb das Spiel nach kurzer Zeit stehen.
