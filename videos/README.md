# Videos

Animierte Erklärvideos zu Fabrikspielen, gebaut mit [Remotion](https://www.remotion.dev/) und einer lokalen deutschen Stimme (Supertonic 3). Alle Grafiken, Musik und Geräusche entstehen aus dem Code, es sind keine Spielinhalte dabei.

| Video | Text | Bild |
|---|---|---|
| `Reel` (Hochformat): 5 verstärkte Eisenplatten pro Minute | `texte/reel.json` | `src/Reel.tsx`, `src/Platten.tsx` |
| `Kohle`: Kohlestrom komplett, 600 MW | `texte/kohle.json` | `src/Kohle.tsx` |
| `Stahlfabrik`: Die erste Stahlfabrik | `texte/stahlfabrik.json` | `src/Stahlfabrik.tsx` |
| `Start`: Fahrplan von der Landung bis zur Kohle | `texte/start.json` | `src/Start.tsx` |
| 4 Reels für 24. bis 27.12., Kennungen in `src/advent/liste.tsx` | siehe dort | `src/advent/` |
| 7 Reels für Woche 2, Kennungen in `src/woche2/liste.tsx` | `texte/oel.json` und weitere | `src/woche2/` |
| `Wuerfelweg`: alle sechs Würfel in Dyson Sphere Program | `texte/wuerfelweg.json` | `src/Wuerfelweg.tsx`, `src/dyson.tsx` |
| `Oelfabrik`: erste Ölfabrik in Satisfactory | `texte/oelfabrik.json` | `src/Oelfabrik.tsx` |
| 7 Reels für Woche 1, Kennungen in `src/woche1/liste.ts` | `texte/geschenke.json` und weitere | `src/woche1/` |
| `Tipps`: 10 Satisfactory-Tipps | `texte/tipps.json` | `src/Tipps.tsx` |

## Bauen

```sh
npm install
pip install sherpa-onnx num2words numpy
curl -L https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/sherpa-onnx-supertonic-3-tts-int8-2026-05-11.tar.bz2 | tar xj -C /tmp

python scripts/klang.py                                                            # Musik und Geräusche
python scripts/sprechen.py reel /tmp/sherpa-onnx-supertonic-3-tts-int8-2026-05-11   # Stimme und Zeiten
scripts/bilder.sh Reel 30,300,900                                                  # Prüfbilder nach out/bogen.jpg
scripts/fertig.sh Reel out/reel.mp4                                                # fertiges Video
```

Prüfbilder für jeden Satz eines Videos: `python scripts/standbilder.py Kohle kohle`. Bausteine: `src/Rahmen.tsx` für Reels, `src/Lang.tsx` für lange Videos mit Kapiteln.

Neue Videos bekommen immer den Namen des Spiels: `<ReelRahmen spiel="Satisfactory" …>` oder `<LangRahmen spiel="Dyson Sphere Program" …>`. Er steht dann vom ersten Bild an im Video. Die Videos bis 3.1.2027 haben das Schild noch nicht.

Reels enden mit einer Szene `abspann` im Drehbuch (Like, Folgen, lange Videos auf YouTube). Das Bild dazu zeichnet `src/Abspann.tsx` von selbst.

`CHROME` setzt den Browser fürs Rendern, Standard ist `/opt/pw-browsers/chromium` in der Claude-Umgebung.

Die Bilder richten sich nach `src/*-zeiten.json`. Wer Text ändert, spricht neu ein und prüft danach die Bilder.
