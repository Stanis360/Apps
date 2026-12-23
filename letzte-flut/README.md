# Letzte Flut

Kleines Survival-Spiel für den PC (Arbeitstitel). Du strandest auf einer Insel, das Meer steigt jede Nacht. Bau ein Boot, bevor nach der letzten Nacht alles unter Wasser steht. Konzept: `docs/superpowers/specs/2026-12-22-letzte-flut-design.md`.

**Stand: drei Inseln bis zum Festland und eine geheime danach.** Strand (drei Nächte, höchstens 9,5 Minuten), Dschungel (vier Nächte, höchstens 14,5 Minuten) und Vulkan (fünf Nächte, höchstens 19 Minuten). Jede Insel ist zufällig. Dazu kommen Missionen und der Endlos-Urlaub.

## Steuerung

| Taste | Aktion |
|---|---|
| WASD / Pfeiltasten | laufen |
| Umschalt | ausweichen: eine kurze Rolle, dabei unverwundbar. Der erste Schlag direkt danach ist ein Stoß mit mehr Reichweite und Schaden |
| 1, 2, 3, 0 noch einmal | vorhandenes Werkzeug verbessern (gilt für diese Insel): Rettungsaxt, goldene Spitzhacke, brennender Grillspieß, Drillingsschleuder |
| Linksklick halten | schlagen: sammeln und kämpfen (Leertaste zielt selbst) |
| 1 – 3 | Steinaxt, Spitzhacke, Speer herstellen (auf dem Vulkan auf 3 der Obsidianspeer) |
| 4 – 9 | Palisade, Tor, Feuer, Boot, Steinmauer, Stachelfalle wählen, dann Linksklick |
| R | Kokoskanone (Bauplan vom ersten Boss) |
| G | Gummi-Urlauber aufstellen |
| C | Arschbombe, sobald der Balken „Wumms“ voll ist |
| B | Surfbrett bauen, danach im tiefen Wasser surfen |
| 0 / Q | Schleuder herstellen (ab dem Dschungel) / Stein zur Maus schießen |
| E | Kiste öffnen, am Ufer angeln, Boot beladen, reparieren, ablegen |
| T | Knallnuss zur Maus werfen |
| V | Bauwerk verstärken (einmal je Bauwerk) |
| K | Karte der Insel zeigen oder schließen |
| N | Flut sofort rufen, noch einmal N hält sie auf |
| F | essen (Fleisch nur am Feuer; mit zwei Beeren wird daraus ein Grillteller, der eine Weile stärker und schneller macht) |
| L | letzten Brief zeigen oder weglegen |
| Rechtsklick | Bauen abbrechen oder abreißen (halbe Kosten zurück) |
| Esc / M | Pause / Ton |

## Regeln

- **Flut:** Die helle gestrichelte Linie am Boden zeigt, wie weit das Wasser in der nächsten Nacht kommt. Links am Pegel siehst du, wie hoch du stehst.
- **Kein Leerlauf:** Mit N läuft der Rest des Tages im Zeitraffer. Sind nachts alle Angreifer besiegt, kommt der Morgen von selbst früher. Vorgespulte Zeit zählt nicht als Spielzeit.
- **Boot:** Rumpf, Mast, Segel. Für Mast und Segel braucht man Wrackteile, die nach jeder Nacht am Ufer liegen. Deshalb gelingt die Flucht frühestens am letzten Tag.
- **Krabben** greifen dich und das Boot an. Ein zerbissenes Boot hat ein Leck und muss mit 10 Holz geflickt werden.
- **Arschbombe:** Treffer, Siege und knappes Ausweichen füllen den Balken „Wumms“. Voll geladen springt man mit C in die Luft, ist dabei unverwundbar und wirft bei der Landung alle ringsum weg.
- **Tauchgang:** Ab dem zweiten Tag wippt täglich eine Boje am Ufer. E bringt einen hinunter zum Wrack, von der Seite gesehen. Kisten und Tresor bergen, an Luftblasen auftanken, Muränen, Quallen und Seeigeln ausweichen und rechtzeitig auftauchen. Tauchplätze: Wrack (Strand), Hotel Meerblick (Dschungel), Kristallhöhle (Vulkan), auf der Pilzinsel Höhle oder Hotel. Ohne Luft geht die halbe Beute verloren.
- **Krabbentaxi:** Ab dem zweiten Tag wartet täglich ein gelbes Taxi irgendwo auf der Insel, auch über Nacht. E steigt für drei Beeren ein. 40 Sekunden lang ist man viel schneller, wird nur halb so stark verletzt und rennt jeden um, der im Weg steht. Regeln: `src/logic/taxi.ts`, Bild: `src/render/taxi.ts`.
- **Strandball:** Liegt auf jeder Insel nahe beim Start. Ein Schlag schießt ihn in die Angreifer, er prallt von einem zum nächsten und rollt danach zurück. Zahlen: `src/logic/ball.ts`.
- **Pause am Feuer:** Wer ruhig an einem brennenden Lagerfeuer steht, setzt sich hin und röstet etwas. Am Feuer heilt man, die Zahl über dem Kopf zeigt es.
- **Nachtbewertung:** Jeden Morgen gibt es bis zu drei Sterne: höchstens zwei Treffer, kein Bauwerk verloren, alle Angreifer besiegt. Jeder Stern ist ein Stempel fürs Bonusheft. Regeln: `src/logic/rating.ts`.
- **Souvenirs:** 22 verschiedene, nach jeder Nacht drei zur Wahl. Einige arbeiten von selbst, etwa die kreisende Frisbee, das Blitzlicht beim knappen Ausweichen oder der Zimmerservice am Morgen.
- **Nervensägen:** Ab der zweiten Nacht kommen einzelne besondere Gäste. Der Reiseleiter treibt die anderen an, der Liegenreservierer schützt sie mit seinem Handtuch, der Sonnenanbeter erholt sich, und der Doppelbucher bringt drei Mitreisende mit. Alle lassen Beute da.
- **Kampf:** Jeder dritte Treffer in schneller Folge ist ein starker Rundumschlag. Die Ausweichrolle hat eine kurze Pause (Balken „Rolle“).
- **Knapp ausweichen:** Wer erst im letzten Moment rollt, bekommt kurz Zeitlupe, und der nächste Schlag trifft doppelt (`PLAYER.sharp…`).
- **Souvenirs:** Nach jeder Nacht wählt man eines von dreien, etwa Flipflops (schneller) oder Seeigel-Deko (Mauern stechen). Sie gelten bis zum Ende der Insel, im Endlos-Urlaub bis zum Ende des Urlaubs. Regeln: `src/logic/perks.ts`, Texte: `src/texts/souvenirs.ts`.
- **Bosse:** In einer der letzten Nächte jeder Insel kommt ein Boss: Direktor Kneifzange (schlägt im roten Kreis zu), Kapellmeister Quaak (spuckt in alle Richtungen), Sicherheitschef Glut (ruft Lavabrocken). Er lässt Material, Fleisch und ein weiteres Souvenir da, der erste auch den Bauplan der Kokoskanone. Unter halben Lebenspunkten wird er wütend, schneller und ruft Flitzkrabben. Wer ihn nicht besiegt, kann trotzdem entkommen. Jeder Boss hat einen kurzen Auftritt im Kinoformat, jede Taste überspringt ihn. Kostüme: `src/render/boss.ts`.
- **Kokoskanone:** schießt von selbst auf Angreifer in der Nähe, höchstens vier Stück.
- **Verstärken:** V macht das nächste Bauwerk einmalig besser: Palisade, Tor und Mauer halten etwa doppelt so viel aus, Feuer reicht weiter, Falle sticht stärker, Kanone schießt schneller. Zahlen: `UPGRADE` in `src/logic/balance.ts`.
- **Knallnüsse:** fallen aus manchen Palmen (auf der Pilzinsel aus schlanken Pilzen). Sie fliegen über Mauern, treffen alle Angreifer im Umkreis, knacken Häuser und werfen sie zurück. Dem Spieler und Bauten tun sie nichts.
- **Surfen:** Mit dem Surfbrett (`src/logic/surf.ts`) gleitet man am Tag über tiefes Wasser und sammelt Treibgut ein, das jeden Tag neu angeschwemmt wird. Wer länger draußen bleibt, bekommt Besuch von einem Hai: Haken schlagen oder mit Umschalt darüberspringen. Nachts hilft das Brett nicht.
- **Gummi-Urlauber:** kostet kaum etwas, lockt Angreifer zu sich und platzt irgendwann. Der Knall verletzt alle ringsum und wirft sie zurück. Höchstens zwei Stück.
- **Angeln:** Am Tag stehen zwei Fischschwärme am Ufer. E wirft die Angel aus, beim Biss noch einmal E. Wer sofort zieht, bekommt das Doppelte, der letzte Fisch eines Schwarms ist der dickste. Regeln: `src/logic/fishing.ts`.
- **Bonusheft:** Nach jeder Insel gibt es Stempel für Nächte, Siege, Aufgaben, Angeln, Boss und Flucht, auch nach einem Untergang, dazu für jede neu geschaffte Missionsstufe. Im Menü tauscht man sie gegen kleine dauerhafte Vorteile. In Missionen gelten sie nicht. Regeln und Preise: `src/logic/bonus.ts`.
- **Kevin:** Eine Möwe landet am Tag in der Nähe. Mit zwei Beeren (E) gehört sie bis zum Ende der Insel zum Spieler, bringt Beute und stürzt sich auf Angreifer. In Missionen gibt es sie nicht. Regeln: `src/logic/gull.ts`.
- **Musik:** wird im Browser erzeugt (`src/music.ts`), je eine für Tag, Nacht, Disco und Boss. In der Pause lässt sie sich abschalten, M schaltet allen Ton aus.
- **Wetter:** Es steht mit der Insel fest, die Uhr sagt die Nacht voraus. Regen lässt Beeren schneller wachsen und schwächt Feuer, Nebel und Ascheregen nehmen Sicht und bremsen Angreifer, im Gewitter treffen Blitze auch sie. Regeln: `src/logic/weather.ts`.
- **Abendprogramm:** Viele Nächte haben ein Motto, das die Uhr am Tag ansagt: Happy Hour (viele, schwache Angreifer), Krabben-Disco (alle tanzen im Takt und beißen dann nicht), Fleischbuffet, VIP-Nacht (wenige, zähe Gäste mit Material) und Vollmondparty (hell, alle schneller). Regeln: `src/logic/evening.ts`.
- **Animationsprogramm:** Jeden Tag eine andere freiwillige Aufgabe: Muscheln suchen, zum Gipfel laufen, Fahnen gegen die Zeit ablaufen, Bäume fällen oder bauen. Belohnung sind Material, zwei Knallnüsse und Leben. Regeln: `src/logic/tasks.ts`.
- **Fotosafari:** Auf jeder Insel stehen fünf Sehenswürdigkeiten (`src/logic/sights.ts`, Zeichnungen in `src/render/sights.ts`, Texte in `src/texts/sights.ts`). Wer nah herangeht, macht ein Foto und bekommt etwas Material und einen Stempel. Alle fünf bringen ein Souvenir. In Missionen gibt es sie nicht.
- **Besuch am Tag:** Ab dem zweiten Tag (auf späteren Inseln ab dem ersten) kommt jeden Tag etwas anderes: eine Goldkrabbe zum Fangen, ein bewachtes Hilfspaket, Schildkröte Herta, die Material gegen ein Souvenir tauscht, oder eine Flaschenpost mit Schatzkarte (`src/logic/treasure.ts`): zum roten Kreuz laufen, mit Linksklick graben, die Wächter besiegen, Truhe öffnen. Regeln: `src/logic/visits.ts`.
- **Kugelfische** blasen sich an Mauern und beim Spieler auf und platzen. Ein Schlag schickt sie zurück: Beim ersten Angreifer, den sie treffen, knallt es.
- **Flitzkrabben** sind schnell, kommen zu zweit und halten wenig aus. **Einsiedlerkrebse** fangen Schläge von vorn mit ihrem Haus ab, bis der dritte Treffer in Folge oder eine Falle es knackt.
- **Kisten:** Drei am Strand, vier im Dschungel, je zwei davon mit Bauplänen (Steinmauer, Stachelfalle), die man für immer behält.
- **Überfahrt:** Zwischen zwei Inseln (auch im Endlos-Urlaub und auf dem Weg zur Pilzinsel) segelt man rund 35 Sekunden selbst: W und S steuern, A und D bremsen und beschleunigen, die Leertaste springt über Liegestühle, Haie und Quallen, aber nicht über Felsen. Kisten sind Startmaterial für die nächste Insel. Auf dem letzten Drittel wartet **Klaus, der Krake**: Seine Arme kündigen sich mit einem Schatten an, schlagen von einer Seite quer übers Wasser und lassen sich überspringen, dazu spuckt er Tinte. Wer ihm ohne Treffer entkommt, bekommt drei Truhen als Trinkgeld. Kurz davor treibt Flickzeug, das ein Stück Rumpf repariert. Nach drei Treffern ist die Beute weg, ankommen tut man trotzdem. Esc überspringt den Rest. Regeln: `src/logic/voyage.ts`, Bild: `src/render/voyage.ts` und `src/render/kraken.ts`.
- **Nächste Insel:** Wer entkommt, nimmt sein Werkzeug und die Baupläne mit, das Material bleibt zurück. Wer im Dschungel stirbt, beginnt ihn mit dem mitgebrachten Werkzeug neu. Der Strand beginnt immer ohne Werkzeug.
- **Dschungel:** Urwaldriesen (nur mit Steinaxt) geben Hartholz fürs Boot und die Schleuder. Dickicht versperrt Wege und gibt Fasern.
- **Spuckfrösche** halten Abstand und spucken auf dich und das Boot. Die lila Kehle warnt vorher. Mauern und Bäume fangen die Spucke ab.
- **Vulkan:** Lava im Krater verbrennt dich. Der Vulkan wirft Brocken: Ein gelber Kreis zeigt vorher, wo sie landen, und sie beschädigen auch Boot und Bauten. Obsidian (nur mit Spitzhacke) braucht man fürs Boot und den Obsidianspeer.
- **Panzerkrabben** halten viel mehr aus und beißen härter zu als andere Krabben.
- **Geschichte:** Bei der Ankunft und in jeder Kiste kommt ein kurzer Brief vom Reiseveranstalter. Er liegt am Rand und hält das Spiel nicht an. L legt ihn weg oder zeigt ihn wieder, alle gelesenen stehen unter „Post“ in Menü und Pause.
- **Ende:** Wer vom Vulkan entkommt, erreicht das Festland und wählt eines von zwei Enden. Danach lässt sich das Ende im Menü noch einmal ansehen.

## Geheimtipp: Pilzinsel

Vierte Insel, im Menü frei, sobald das Festland einmal erreicht ist. Sie gehört nicht zur Geschichte, kommt aber auch im Endlos-Urlaub vor.

- **Leuchtpilze** statt Bäumen, die nachts Licht geben. Hartholz kommt von den Riesenpilzen.
- **Springpilze** werfen den Spieler in Laufrichtung über Zäune und Bäume und schleudern Angreifer von ihm weg.
- **Leuchtquallen** schweben über Mauern, werden von Feuer angelockt und entladen sich nach einer Warnung im Umkreis.
- **Nachtportier Wabbel** ist der Boss: Sein Ring trifft außen, nah bei ihm ist man sicher.

## Endlos-Urlaub

Wird nach dem Ende der Geschichte im Menü freigeschaltet und hat einen eigenen Spielstand.

- Man startet mit leeren Händen auf einer zufälligen Strand- oder Dschungelinsel. Nach jeder Flucht folgt eine andere Landschaft, eine Stufe schwerer: mehr Angreifer, kürzere Tage, teureres Boot. Eine Insel dauert zwei bis vier Nächte.
- Ab der zweiten Insel hat jede ein Motto (etwa „Reisegruppe“ oder „Meerblick Plus“), das ihre Zahlen verändert. Der Brief zur Ankunft kündigt es an.
- Werkzeug und Baupläne kommen mit. Wer untergeht, beendet den Urlaub. Der Rekord zählt zuerst Nächte, dann Inseln.
- Regeln dazu: `src/logic/endless.ts`.

## Missionen

Zehn kurze Aufträge mit fester Insel, fester Ausrüstung und eigenem Ziel, jeder in drei Schwierigkeiten. Sie sind frei, sobald man ihre Insel in der Geschichte erreicht hat, die vier am Strand also sofort. Die beiden auf der Pilzinsel gibt es nach dem Ende der Geschichte.

| Mission | Insel | Ziel |
|---|---|---|
| Nachtschicht im Leuchtturm | Strand | den Turm drei Nächte halten |
| Sofortabreise | Strand | ein Boot bauen, bevor die erste Flut alles verschluckt |
| Bitte nicht hauen | Strand | überleben, ohne einen Angreifer zu besiegen |
| Berufsverkehr | Strand | mit dem Krabbentaxi Angreifer umrennen |
| Verlorenes Gepäck | Dschungel | Koffer finden, bevor das Meer sie holt |
| Froschkonzert | Dschungel | eine Zahl Angreifer besiegen |
| Beschwerdestelle | Vulkan | drei Bosse in drei Nächten besiegen |
| Souvenirs vom Vulkan | Vulkan | Obsidian sammeln, während es Lava regnet |
| Trampolinpark | Pilzinsel | Angreifer von Springpilzen fliegen lassen |
| Feuerwerk | Pilzinsel | Angreifer mit Knallnüssen besiegen |

- Zahlen und Regeln: `src/logic/missions.ts`, Texte: `src/texts/missionen.ts`. Eigener Spielstand.
- Ein Test lässt den automatischen Spieler jede Mission in jeder Schwierigkeit gewinnen.

## Grafik

- Boden, Wasser und Lava zeichnet ein Shader (`src/render/ground.ts`) aus der Höhenkarte. Ohne Grafikkarte oder auf zu langsamen Rechnern springt das Spiel von selbst auf den gemalten Boden (`terrain.ts`, `water.ts`) zurück. `?boden=shader` erzwingt den Shader.
- Alles andere wird einmal gezeichnet und gemerkt (`sprites.ts`). Kontur, Licht und Schatten kommen für alle Bilder aus derselben Funktion. Zierde am Boden: `decor.ts`.
- Wo man oft läuft, entstehen Trampelpfade, und um jedes Bauwerk ist der Boden abgetreten (`worn.ts`). Das steigende Meer spült beides fort.

## Erfolge und Aussehen

- 40 Erfolge in vier Stufen, zu sehen im Menü. Sie zählen in Story und Endlos-Urlaub und bleiben für immer.
- 17 davon schalten ein neues Aussehen für Hut, Kleidung, Segel oder Feuer frei. Es ändert nie die Stärke.
- Alles „Ohne“ (kein Treffer, kein Leck, kein Werkzeug) wird im Spielstand mitgezählt, siehe `Log` in `state.ts`. Regeln: `src/logic/achievements.ts`, Texte: `src/texts/erfolge.ts`.
- Jeder schwere Erfolg hat einen Test, in dem der automatische Spieler ihn wirklich holt.

## Entwickeln

```bash
npm install
npm run dev             # Spiel lokal starten
npm test                # Spielregeln testen, ein automatischer Spieler spielt je Insel 8 Zufallskarten durch
npm run build && npm run smoke   # Durchlauf im echten Browser (braucht Playwright)
npm run build:artifact  # alles in einer Datei: dist-artifact/index.html
```

Regeln ohne Browser: `src/logic/` (alle Zahlen in `balance.ts`, Inseln in `islands.ts`). Darstellung: `src/render/`. Anzeigen: `src/ui/`. Texte: `src/texts/de.ts`, Briefe und Enden: `src/texts/briefe.ts`.
Nach einem Umbau des Spielstands die Nummer am Ende der Schlüssel in `KEYS` in `save.ts` erhöhen.
