# Fjordwerk: Entwurf

**Wunsch:** ein richtig gutes Aufbau- und Fabrikspiel mit Forschung, wenig bis gar kein PvE, freie Hand bei allem anderen.

## Entscheidungen

- **Eigenes Spiel** in `fjordwerk/`. `tiefenkolonie/` bleibt unberührt.
- **Kein Kampf, kein Verlieren.** Das Kontor stellt immer 25 Arbeitskräfte und etwas Einkommen. Abreißen gibt alles zurück.
- **Stadt und Fabrik hängen zusammen.** Bewohner sind Arbeitskräfte und Steuerzahler, die Fabrik versorgt sie. Vier Stufen von Fischern bis Visionären verlangen immer längere Ketten.
- **Ziel:** fünf Bauabschnitte des Nordlichtwerks, danach endlos weiter mit drei wiederholbaren Forschungen. Der Computerspieler braucht 3 bis 4 Spielstunden, Menschen eher deutlich länger.
- **Handy zuerst.** Bänder werden gezogen, Kreuzungen und Kurven entstehen von selbst, Kräne wählen ihre Ware selbst.
- **Regeln getrennt von der Darstellung,** damit Tests und ein Computerspieler ohne Browser laufen.
- **Kein Bauschritt.** Reine Module, three.js liegt bei.

## Regeln, die überraschen können

- Ein volles Lager hält ein sortenreines Band an. Auf gemischten Bändern weicht der Überschuss, damit nichts verstopft. Dasselbe gilt vor einer Maschine, der eine andere Zutat fehlt.
- Offline arbeitet die Stadt bis zu 8 Stunden mit halber Kraft.
- Beim Laden werden Spielstände geprüft. `localStorage`-Schlüssel beginnen mit `fjordwerk.` und müssen kompatibel bleiben.

## Erweiterung: rund 50 Stunden und neue Grafik

Stanis wünschte etwa 50 Stunden Spielzeit mit mehr Forschung und Inhalt sowie eine etwas realistischere Grafik.

- **Vier Kapitel.** Das Nordlichtwerk ist nicht mehr das Ende, sondern öffnet Erdöl und Kunststoff. Die Luftschiffwerft öffnet den Weg zu den Sternen, das letzte Bauwerk ist der Polarstern (`PROJECTS`).
- **Betriebsausbau statt Fläche.** Die Karte bleibt gleich groß, weil alte Spielstände Bäume und Gebiete über Feldnummern speichern. Platz entsteht durch Ausbaustufen bis zum dreifachen Tempo (`LEVELS`).
- **Außenposten ohne zweite Karte.** Expeditionen kosten Ladung und Zeit, Außenposten liefern gegen laufende Versorgung (`EXPEDITIONS`).
- **Extrawünsche** (`lux`) bringen mehr Steuern, ihr Fehlen schadet nicht. So bleiben alte Siedlungen nach dem Laden zufrieden.
- **Spielstände** bleiben gültig: neue Waren stehen immer am Ende von `ITEMS`, alte Aufgabennummern werden beim Laden umgerechnet (`qv`).
- **Oberflächen** hängen an einer Materialnummer je Ecke, abgeleitet aus der Farbe (`look.js`). Ein einziger Texturstapel reicht für alle Modelle. „Sparsam“ schaltet Texturen, Relief, Glanz, Schatten und feine Einzelheiten ab.
- **Spielzeit** misst der Computerspieler in `tests/bot.mjs`. Er baut ohne Pause und ist deutlich schneller als ein Mensch.

## Nachtrag: Stadtleben und neue Grafik

- **Jahreszeiten:** je 27 Minuten, nur mit kleinen Vorteilen, nie mit Schaden. Wetter folgt allein aus `year` im Spielstand und lässt sich abschalten.
- **Gäste:** Sehenswürdigkeiten locken, Betten beherbergen. Zierde ringsum erhöht, Betriebe senken die Anziehung. Wiederholungen zählen 50 %, 25 %, dann nichts. Einnahmen ergänzen die Steuern, ersetzen sie aber nicht.
- **Rathaus:** Beschlüsse mit Vor- und Nachteil, 1 bis 5 zugleich. Ratsaufträge ohne Frist zahlen Taler und Siegel, Siegel kaufen bleibende Stadtrechte.
- **Grafik:** Texturen mit echtem Relief (512 Bildpunkte bei „Schön“, 256 bei „Normal“), die feine Fassung entsteht im Hintergrund. Gelände ist nur an Küsten und Bergen unterteilt, gebaut wird weiter auf ebenem Boden. Bleibt es auch bei halber Auflösung zu langsam, schaltet das Spiel eine Grafikstufe herunter.
