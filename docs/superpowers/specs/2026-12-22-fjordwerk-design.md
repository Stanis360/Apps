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
