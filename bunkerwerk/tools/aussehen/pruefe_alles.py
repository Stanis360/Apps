"""Prüft, ob jeder Block, Gegenstand, Eimer und jede Anlage aus inhalt.json ein Aussehen hat.

    python3 pruefe_alles.py            Fehlerliste, Rückgabewert 1 bei Fehlern
    python3 pruefe_alles.py --dateien anlagen|bloecke|gegenstaende|fluide     alle Dateien, die dazu gehören
"""
import glob, json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from PIL import Image
from kasten import ASSETS, NS, WURZEL

ANLAGEN = 'tunnelbohrer schrottschacht tiefbrunnen schwungrad erdwaerme dieselblock gasturbine plasmakraftwerk akku tank weltmaschine'.split()
D = json.load(open(os.path.join(WURZEL, 'src/generated/resources/bunkerwerk/inhalt.json'), encoding='utf-8'))
TREPPE = [f'facing={f},half={h},shape={s}' for f in ('north', 'east', 'south', 'west') for h in ('top', 'bottom') for s in ('straight', 'inner_left', 'inner_right', 'outer_left', 'outer_right')]
GERAET = [f'facing={f},an={a}' for f in ('north', 'east', 'south', 'west') for a in ('true', 'false')]
ZUSTAND = {'treppe': TREPPE, 'stufe': [f'type={t}' for t in ('bottom', 'top', 'double')], 'saeule': [f'axis={a}' for a in 'xyz']}


class Pruefer:
    def __init__(self): self.fehler, self.dateien, self.fertig = [], set(), set()

    def datei(self, rel, wer):
        p = os.path.join(ASSETS, rel)
        if not os.path.exists(p): self.fehler.append(f'{wer}: fehlt {rel}'); return None
        self.dateien.add(p); return p

    def lies(self, rel, wer):
        p = self.datei(rel, wer)
        try: return json.load(open(p, encoding='utf-8')) if p else None
        except ValueError as x: self.fehler.append(f'{wer}: {rel} kaputt ({x})')

    def textur(self, t, wer):
        if ':' not in t or not t.startswith(NS + ':'): return
        rel = 'textures/' + t.split(':')[1] + '.png'
        if rel in self.fertig: return
        self.fertig.add(rel); p = self.datei(rel, wer)
        if not p: return
        w, h = Image.open(p).size; meta = os.path.exists(p + '.mcmeta')
        if meta: self.datei(rel + '.mcmeta', wer)
        if h != w and not meta and h % w and w % h: self.fehler.append(f'{wer}: Größe {w}x{h} von {rel}')
        if h > w * 2 and not meta: self.fehler.append(f'{wer}: {rel} hat mehrere Bilder, aber keine mcmeta')
        if '/item/' in rel and (w != 16 or h % 16): self.fehler.append(f'{wer}: Icon {rel} ist {w}x{h}')

    def modell(self, name, wer, tex=None):
        """Folgt Eltern und Texturen, prüft #-Verweise."""
        if name.startswith('minecraft:') or ':' not in name: return
        rel = 'models/' + name.split(':')[1] + '.json'
        if rel in self.fertig: return
        self.fertig.add(rel); d = self.lies(rel, wer)
        if d is None: return
        t = d.get('textures', {})
        for v in t.values():
            if not v.startswith('#'): self.textur(v, wer)
        if 'parent' in d: self.modell(d['parent'], wer)
        for e in d.get('elements', []):
            for f in e['faces'].values():
                if f['texture'][1:] not in t: self.fehler.append(f'{wer}: Verweis {f["texture"]} in {rel}')

    def zustaende(self, id, soll):
        d = self.lies(f'blockstates/{id}.json', id)
        if d is None: return
        v = d.get('variants', {})
        if set(v) != set(soll): self.fehler.append(f'{id}: Zustände {sorted(set(soll) ^ set(v))[:4]} passen nicht')
        for x in v.values():
            for y in x if isinstance(x, list) else [x]: self.modell(y['model'], id)

    def item(self, id):
        if self.datei(f'models/item/{id}.json', id): self.modell(f'{NS}:item/{id}', id)

    def anlagen(self):
        for i in ANLAGEN:
            self.zustaende(i, GERAET); self.item(i)
            for b in self.lies(f'bewegung/{i}.json', i) or []:
                self.modell(b['modell'], i)
                if 'modell_aus' in b: self.modell(b['modell_aus'], i)
        self.zustaende('anlagenteil', ['']); self.item('anlagenteil')

    def bloecke(self):
        for b in D['bloecke']: self.zustaende(b['id'], ZUSTAND.get(b['art'], [''])); self.item(b['id'])

    def gegenstaende(self):
        for g in D['gegenstaende']: self.item(g['id'])

    def fluide(self):
        for t in ('still', 'fluss', 'gas'): self.textur(f'{NS}:block/fluid_{t}', 'fluide')
        for f in D['fluide']: self.zustaende(f['id'], ['']); self.item(f['id'] + '_eimer')


if __name__ == '__main__':
    p = Pruefer(); wahl = sys.argv[2:] if '--dateien' in sys.argv else ['anlagen', 'bloecke', 'gegenstaende', 'fluide']
    for w in wahl: getattr(p, w)()
    if '--dateien' in sys.argv: print('\n'.join(sorted(p.dateien))); sys.exit()
    print('\n'.join(p.fehler) or f'Alles da: {len(ANLAGEN)} Anlagen, {len(D["bloecke"])} Blöcke, {len(D["gegenstaende"])} Gegenstände, {len(D["fluide"])} Flüssigkeiten ({len(p.dateien)} Dateien)')
    sys.exit(bool(p.fehler))
