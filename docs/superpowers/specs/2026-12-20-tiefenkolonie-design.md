# Tiefenkolonie – Konzept (Arbeitstitel)

Stand: 2026-12-20 · Status: Entwurf, offene Fragen geklärt, wartet auf Freigabe

## Worum es geht und warum

Ein eigenes 2D-Spiel, das zwei Genres verbindet, die Thomas selbst gern spielt:
**Survivors-Kampf** (Richtung Soulstone Survivors / Vampire Survivors) und **Fabrikbau**
(Richtung Factorio / Satisfactory). Dazu ein **Prestige-System**: irgendwann komplett
von vorn, aber schneller und mit Neuem.

Ziel ist ein Spiel, das Spaß macht und später auf **Steam** erscheinen kann. Gebaut wird
in Stufen, damit früh etwas Spielbares da ist und das Projekt nicht ausufert.

## Setting

- Eine **Bohrkolonie auf einem fremden Planeten**. Man landet mit einer kleinen
  Bohrstation.
- Oben gibt es wenig Rohstoffe. Die wertvollen Erze liegen tief im Planeten.
- Man gräbt sich **Schicht für Schicht** nach unten. Jede Schicht bringt bessere Erze und
  gefährlichere Monster.
- **Prestige:** Der Planet ist ausgebeutet, man fliegt zum **nächsten Planeten**. Man
  behält Technik und Baupläne, der neue Planet ist schwerer und bringt Neues.

**Grafikstil:** bunt und comic-haft, mit klaren, gut lesbaren Figuren, auch bei vielen
Gegnern auf dem Bildschirm.

### Monster nach Tiefe (Vorschlag, wird beim Bauen verfeinert)

| Schicht | Monster | Eigenheit |
|---|---|---|
| Oberfläche | kleine Insekten-Schwärme | schnell, schwach, viele |
| Höhlen | Säure-Spucker, Gräber | Fernangriff; tauchen aus dem Boden auf |
| Kristall-Schicht | Kristall-Kreaturen | lassen Schüsse teilweise abprallen |
| Kern | riesige Urwesen | Endbosse |

Jede Schicht hat am Ende einen **Boss**.

## Spielablauf: Basis oben, Einsätze unten

### Basis (Fabrik-Teil, Stufe 2)
- Oben baut man in Ruhe eine Fabrik: Minen, Förderbänder, Schmelzen, Werkbänke, Schmieden.
- Die Fabrik läuft weiter, während man unten kämpft, aber nur solange das Spiel offen ist
  (keine Produktion bei geschlossenem Spiel).
- **Rohstoffe:** Einfache Erze (z. B. Eisen, Kupfer) bauen Minen an der Oberfläche
  automatisch ab. **Seltene Erze aus der Tiefe gibt es nur durch Einsätze.** So bleiben die
  Läufe nötig, und der Geologe ist wertvoll.
- Ketten werden mit der Tiefe länger, zum Beispiel:
  Eisenerz → Schmelze → Eisenbarren → Werkbank → Waffenteile → Waffenschmiede → Gewehr Stufe 2.
- Vor dem Einsatz rüstet man sich aus: Waffe, Rüstung, Verbrauchsgüter.

**Was die Fabrik liefert:**
1. **Ausrüstung:** neue und stärkere Waffen, Rüstung (mehr Leben, Schutz gegen Säure oder Feuer).
2. **Verbrauchsgüter, begrenzt pro Einsatz:** Granaten, Heilpakete, Sprengladungen,
   **Spezial-Munition** (z. B. Brand- oder Säure-Munition für
   eine bestimmte Zeit).
3. **Geschütz-Verbesserungen:** stärkere Geschütze oder mehr Plätze über den Standard hinaus.
4. **Ausbau der Basis:** besserer Bohrer/Aufzug schaltet **tiefere Schichten** frei
   (Hauptfortschritt); bessere Maschinen bringen schnellere Produktion.

**Keine normale Munition:** Die Waffen schießen automatisch und unbegrenzt. Spezial-Munition
ist nur ein Bonus.

### Einsatz (Survivors-Teil, Stufe 1)
- Man steigt per Aufzug in eine Schicht hinab.
- **Begrenzte Höhlenkarte**, unregelmäßig geformt, etwa **3–4 Bildschirme** groß, mit
  **Säulen und Engstellen**. So kommen die Gegner zu einem, und Geschütze lohnen sich.
- Bewegung mit der Tastatur, die Waffen zielen und schießen **automatisch**.
- Die Klasse wählt man **vor jedem Lauf** neu.
- **Hauptwaffe** bringt man aus der Fabrik mit.
- Klassisches Survivors-Hochleveln während des Laufs: Gegner lassen Erfahrung fallen,
  bei jedem Level-up wählt man aus mehreren Verbesserungen. Dazu gehören
  **Zusatzwaffen** (z. B. Kreisel-Laser, Drohnen) und Verbesserungen, die **nur für diesen
  Lauf** gelten.
- **Geschütze (nur Ingenieur, geändert am 2026-12-21):** Der Ingenieur hat **3 Geschütze** pro
  Lauf. Ist das Limit voll und er setzt ein neues, verschwindet das älteste. Zerstörte Geschütze
  geben ihren Platz wieder frei. Mehr und bessere Geschütze über Level-ups gibt es nur für ihn.
- **Erzadern wachsen nach:** etwa alle 40 Sekunden eine neue, höchstens 6 gleichzeitig.
- **Fernkämpfer** bleiben beim Schießen in Bewegung: Abstand halten, seitlich kreisen, zurückweichen.
- **Erzadern** in der Höhle: Abbauen bringt Bonus-Beute, aber man steht still und ist
  verwundbar (Risiko gegen Belohnung).
- Ein Lauf dauert **6 Minuten** (geändert am 2026-12-21), am Ende kommt der **Boss**. Eine neue Schicht braucht
  **beides**: den besiegten Boss und einen ausgebauten Bohrer/Aufzug.
- **Jederzeit zurück zum Aufzug**, um mit der Beute zu flüchten. Wer stirbt, verliert einen
  Teil der Beute.

```
 ████████████████████
 ██░░░░░░░░██░░░░░░██
 █░░◆░░░░░░░░░░░⊓░░░█   ◆ = Erzader
 █░░░░██░░░░@░░░░░░░█   @ = Spieler
 █░░░░██░░░░░░░██░░░█   ⊓ = Geschütz
 ██░░░░░░◆░░░░░██░░██   ▲ = Aufzug
 ████░░░░░░░▲░░░░████
```

## Klassen

Zum Start drei Klassen, jede mit einer eigenen Stärke:

- **Soldat (Waffen):** schießt 25 % schneller, später mehr Waffenschaden und zwei Waffen
  gleichzeitig. **Keine Geschütze.** Spielweise: rennen und ballern.
- **Ingenieur (Geschütze):** als Einziger Geschütze (3 Stück), später repariert er sie im Lauf.
  Eigene Waffe macht 25 % weniger Schaden. Spielweise: verschanzen,
  taktisch aufstellen.
- **Geologe (Erz und Sprengstoff):** baut Erzadern doppelt so schnell ab und bekommt 60 % mehr Erz,
  wirft automatisch Granaten (Flächenschaden), eigene Waffe macht 20 % weniger Schaden. Granaten-Upgrades nur für ihn. Weniger Kampfkraft. Spielweise: sammeln
  und sprengen, bringt am meisten Ressourcen für die Fabrik.

Später per Prestige freischaltbar, zum Beispiel: **Drohnen-Pilot**, **Alien-Überläufer**.

## Prestige (Stufe 3)

- Erst nach einigen Stunden möglich, nicht zu früh.
- Der Neustart bringt **nicht nur Tempo, sondern Neues**: neue Gebäude, Waffen, Klassen,
  Gegner, Planeten.
- Eigene **Prestige-Währung**, auszugeben in einem **Skill-Baum**. Der Spieler entscheidet
  selbst, was schneller wird.
- Gerade der Fabrik-Teil profitiert: Startgebäude, schnellere Förderbänder, Baupläne, die
  man behält.

## Ziele, Nicht-Ziele, No-Gos

**Ziele**
- Schnell etwas Spielbares (Stufe 1), dann Schritt für Schritt erweitern.
- Jeder Teil (Kampf und Fabrik) soll für sich allein Spaß machen.
- Eigene Idee, die heraussticht: Survivors plus echte Fabrik plus Prestige.
- Später für Steam veröffentlichbar.

**Nicht-Ziele (vorerst)**
- Kein 3D, kein Mehrspieler, keine Online-Funktionen.
- Keine Handy-Optimierung in der ersten Fassung. Es soll im Browser laufen, gespielt wird am PC.
- Keine fertige Grafik am Anfang: Zuerst einfache, bunte Platzhalter-Formen, echte Grafik später.

**No-Gos (wäre ein Fehlschlag, auch wenn es technisch läuft)**
- Ein Riesenprojekt, das nie spielbar wird.
- Die Fabrik fühlt sich nur wie ein Menü an statt wie echtes Bauen.
- Prestige ist nur stumpfes Wiederholen ohne Neues.
- Nachbau eines bestehenden Spiels: Namen, Figuren, Grafik und Musik sind eigene.

## Rahmenbedingungen

- **Technik: Phaser (2D-Spiele-Werkzeug) im Browser**, entschieden von Thomas.
- Sprache im Spiel: Deutsch.
- Spielstand wird im Browser gespeichert.
- Liegt im Repository `apps` in einem **eigenen Ordner**, so wie jede App dort.
- Ich (Claude) muss das Spiel selbst starten und testen können (automatisierter Browser).
- Zum Reinspielen bekommt Thomas bei jeder Zwischenstufe einen **privaten Link**.
- Alle Texte liegen getrennt vom Code, damit später eine englische Fassung für Steam leicht geht.
- Später für Steam als Windows-Anwendung verpackt.

## Ansätze, die erwogen wurden

**Technik**
- **A) Phaser im Browser – gewählt.** Sofort per Link spielbar, ich kann es selbst testen,
  später für Steam verpackbar. Nachteil: Bei mehreren tausend Gegnern gleichzeitig muss man
  auf die Leistung achten; für dieses Spiel reicht es.
- B) Godot: etwas mehr Leistung, direkt für Steam. Verworfen, weil jeder Zwischenstand eine
  Installation auf Thomas' PC braucht und ich es schlechter selbst testen kann.
- Unity: für dieses Projekt zu schwerfällig, nicht weiter betrachtet.

**Verbindung Kampf und Fabrik**
- A) Abwechselnd Welle und Baupause: einfach, aber die Fabrik wirkt wie ein Menü.
- B) Alles gleichzeitig, Monster greifen die Fabrik an: am eigenständigsten, aber hektisch
  und am schwersten gut hinzubekommen.
- **C) Basis oben, Einsätze unten – gewählt.** Passt zum Graben; beide Teile bleiben für
  sich gut spielbar.

**Karte im Einsatz**
- Endlose Karte verworfen: Man läuft den Geschützen davon.
- **Begrenzte Höhle – gewählt**, damit Geschütze und Engstellen zählen.

## Stufen

1. **Stufe 1 – Einsatz (Survivors-Kampf):** eine Höhlen-Schicht, Bewegung, automatisches
   Schießen, Gegnerwellen, Erfahrung und Level-up-Auswahl, Erzadern, Geschütze, Boss,
   Aufzug zur Flucht, die drei Klassen. **Erstes spielbares Beispiel**: eine Klasse, eine
   Schicht, wenige Gegnertypen, um früh zu prüfen, ob es Spaß macht.
2. **Stufe 2 – Basis (Fabrik):** Bauraster, Minen, Förderbänder, Schmelzen, Werkbänke,
   Ausrüstung herstellen, Aufzug-Ausbau für tiefere Schichten, Verbindung von Beute zu Fabrik.
3. **Stufe 3 – Prestige:** neuer Planet, Prestige-Währung, Skill-Baum, freischaltbare Klassen.
4. **Später:** echte Grafik und Sound, Feinschliff, Verpackung für Steam.

Jede Stufe wird zuerst als Beispiel gezeigt und erst nach Thomas' Okay ausgebaut.

## Dem Bauenden überlassen

- Genaue Zahlen: Schaden, Leben, Tempo, Wellenstärke, Erfahrungskurve.
- Die konkreten Level-up-Verbesserungen und Waffentypen.
- Wie die Höhlenkarten entstehen (von Hand gebaut oder zufällig erzeugt).
- Aufbau des Codes, Ordnerstruktur innerhalb des Spiel-Ordners, Build-Werkzeug.
- Platzhalter-Grafik (einfache bunte Formen).
