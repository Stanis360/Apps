# Geld-App

Eigenständige App für **Einnahmen & Ausgaben, kleine Barausgaben mit Beleg-Foto, Kassenbuch, Rechnungen
(die du schreibst und die du bekommst) und Abos & Verträge**. Läuft auf Handy, Tablet und PC und synchronisiert
zwischen den Geräten.

Ohne Einrichtung startet sie im **Demo-Modus** (Daten nur in diesem Browser, kein Sync).

## Einrichtung (einmalig, ca. 15 Minuten)

**1. Datenbank (Supabase, kostenlos)**
1. Auf **https://supabase.com** ein Konto anlegen → **New project**, Name z.B. `geld`,
   **Region: Central EU (Frankfurt)** (DSGVO).
2. Links **SQL Editor → New query**, den kompletten Inhalt von [`schema.sql`](schema.sql) hineinkopieren → **Run**.
3. **Authentication → Users → Add user → Create new user**: E-Mail und Passwort, **Auto Confirm User** anhaken.
4. **Authentication → Sign In / Providers**: „Allow new users to sign up“ **ausschalten**.

**2. Zugangsdaten** in [`config.js`](config.js) eintragen: Project URL und **anon public** Key
(Supabase → Project Settings → API). Den Namen oben in der App änderst du mit `NAME`.
Den **service_role**-Schlüssel niemals eintragen.

**3. Online stellen:** Auf **https://app.netlify.com/drop** einfach den Ordner **`geld`** ziehen.
Er enthält alles, was die App braucht (`js/`, `css/`, `vendor/`). Alternativ Netlify mit diesem Repository verbinden
und als „Base directory“ `geld` angeben. Ein Build-Schritt ist nicht nötig.

**4. Installieren:** Adresse auf dem Handy öffnen → „Zum Home-Bildschirm“ (iPhone) bzw. „App installieren“ (Android).
Sie bekommt ein eigenes grünes Symbol „Geld“. Auf jedem Gerät mit demselben Benutzer anmelden.

## Bedienung

Unten im Menü: **Übersicht, Buchungen, Rechnungen, Abos, Kasse, Mehr**.

| Was | Wie |
|---|---|
| **Kleine Barausgabe** (Kaffee, Schrauben …) | **„− Ausgabe“** → Betrag, „Wofür?“, Kassenzettel fotografieren → Speichern. Dauert 10 Sekunden. |
| **Bareinnahme** | **„＋ Einnahme“** |
| **Rechnung, die du geschrieben hast** | **Rechnungen → „Ich bekomme Geld“ → ＋** |
| **Rechnung, die du bekommen hast** | **Rechnungen → „Ich muss zahlen“ → ＋**, Rechnung abfotografieren, „Zahlbar bis“ eintragen |
| **Rechnung ist bezahlt** | In der Liste auf **✓** tippen und wählen, wie bezahlt wurde (bar, Karte, Überweisung …). Die Zahlung wird automatisch gebucht; bar bezahlte Rechnungen landen in der Kasse. |
| **Abos & Verträge** (Handy, Strom, Software, Versicherung …) | **Abos → ＋**: Betrag, wie oft, nächste Abbuchung. Die App trägt jede Zahlung am Fälligkeitstag **automatisch als Ausgabe** ein. Mit „Kündigen spätestens bis“ kommt 30 Tage vorher ein Hinweis. |
| **Kasse** | Kassenbuch mit laufendem Kassenstand. Zu Beginn einmal **„Kasse zählen“** (= Anfangsbestand). Später regelmäßig zählen: Weicht der Betrag ab, bucht die App auf Wunsch eine Kassendifferenz. |

**Übersicht:** Einnahmen, Ausgaben und Gewinn pro Monat oder Jahr, was du noch bekommst, was du noch zahlen musst,
Abo-Kosten pro Monat und Ausgaben nach Kategorie. „Privatentnahme“, „Privateinlage“ und „Anfangsbestand“ zählen zur Kasse,
aber nicht zum Gewinn.

**Für den Steuerberater:** **Buchungen → „… als Excel-Tabelle (CSV)“** lädt den gewählten Monat bzw. das Jahr mit Brutto, Netto,
MwSt., Kategorie und Zahlungsart herunter. Die Belege sind in der Datensicherung (mit Fotos) enthalten.

> ⚖️ Die Umsatzsteuer-Anzeige ist nur ein grober Überschlag aus den eingetragenen Beträgen. Die App ersetzt keine
> Buchhaltungssoftware und kein GoBD-konformes Kassenbuch.

## Datensicherung & Papierkorb

- **Mehr → Datensicherung** lädt alles als ZIP herunter (`daten.json`, Tabellen als CSV, auf Wunsch die Beleg-Fotos).
  Einmal im Monat sichern und auf USB-Stick oder in eine Cloud kopieren.
- **Mehr → Sicherung einspielen** stellt alles wieder her, auch in einem neuen Supabase-Projekt.
- Gelöschtes landet zuerst **30 Tage im Papierkorb** (Mehr → Papierkorb).

## Aufbau

Reine statische Web-App ohne Build-Schritt: `index.html`, `app.js` (Rahmen), `js/geld.js` (alle Geld-Ansichten),
`js/db.js` (Supabase bzw. Demo-Speicher), `js/ui.js`, `js/papierkorb.js`, `js/sicherung.js`, `css/style.css`,
`vendor/` (Supabase- und JSZip-Bibliothek), `sw.js` (offline-fähig).
