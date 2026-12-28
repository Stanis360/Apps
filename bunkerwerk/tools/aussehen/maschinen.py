"""Baut das Aussehen aller 72 Maschinen.  python3 maschinen.py [halle|maschine ...] [--tafel pfad] [--nur-tafel]"""
import importlib, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import kasten as K

HALLEN = {
    'zerlegen': 'brecher muehle magnetabscheider saeurebad zentrifuge hammerwerk ultraschallbad flotationsbecken',
    'schmelzen': 'lichtbogenofen legierungsofen giesserei walzwerk drahtzieher hochofen sinterofen stranggussanlage',
    'mechanik': 'stanze drehbank fraese biegemaschine gewindeschneider schleifmaschine schweissroboter montagearm',
    'chemie': 'mischreaktor trennsaeule elektrolysebad kristallzuechter gasverfluessiger cracker druckreaktor filterpresse',
    'leben': 'pflanzenkammer baumkammer naehrstoffmischer zelltank beutesimulator algentank pilzkeller gaertank',
    'baustoffe': 'betonmischer ziegelpresse glasblaeser steinsaege fliesenpresse faerbebad spritzguss webmaschine',
    'recycling': 'schredder sortierer entloeter ballenpresse metallfilter aschewaescher batterieoeffner restofen',
    'elektronik': 'waferschneider lithograf bestuecker chipfertigung pruefstand aetzbad loetstrasse kabelwickler',
    'hochtechnik': 'laserschneider vakuumkammer kaeltekammer teilchenring materiedrucker plasmaschneider magnetpresse nanodrucker'}
HALLEN = {k: v.split() for k, v in HALLEN.items()}


def baue(halle, nur=None):
    mod = importlib.import_module('maschinen_' + halle); aus = []
    for i in HALLEN[halle]:
        if nur and i not in nur or not hasattr(mod, i): continue
        m = K.Maschine(i, halle); getattr(mod, i)(m); m.backe(); aus.append(m)
    return aus


if __name__ == '__main__':
    a = sys.argv[1:]; ziel = a[a.index('--tafel') + 1] if '--tafel' in a else None
    wahl = [x for x in a if not x.startswith('--') and x != ziel]
    alle = []
    for h, ids in HALLEN.items():
        nur = None if not wahl or h in wahl else [x for x in ids if x in wahl]
        if nur is None or nur: alle += baue(h, nur)
    for m in alle:
        for f in m.fehler: print('!', f)
    if '--nur-tafel' not in a:
        for m in alle: m.schreibe()
        f = K.pruefe([m.id for m in alle]); print('\n'.join(f) or f'{len(alle)} Maschinen geschrieben, alles vollständig')
    if ziel: K.tafel(alle, ziel, spalten=8 if len(alle) > 8 else 4, skala=6 if len(alle) > 8 else 12)
    print('Elemente:', ' '.join(f'{m.id}={sum(len(g.el) for g in [m, *m.teile])}' for m in alle))
