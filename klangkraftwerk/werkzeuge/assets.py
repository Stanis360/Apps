"""Erzeugt Texturen, Modelle, Rezepte, Fortschritte und Texte. Aufruf: python3 assets.py <src/main/resources>"""
import json, os, sys, numpy as np
from PIL import Image, ImageDraw
R = sys.argv[1].rstrip('/') + '/'; M = 'klangkraftwerk'; rng = np.random.RandomState(11)
def w(p, o):
    p = R + p; os.makedirs(os.path.dirname(p), exist_ok=True); open(p, 'w').write(json.dumps(o, ensure_ascii=False, indent=2) + '\n')
def png(p, a):
    p = R + f'assets/{M}/textures/{p}.png'; os.makedirs(os.path.dirname(p), exist_ok=True)
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).save(p)
def h(c): return np.array([int(c[i:i + 2], 16) for i in (1, 3, 5)], float)
# ---------------- Blocktexturen
def metall(cols, noise=.05):
    t = np.array([h(c) for c in cols])[(np.indices((16, 16)).sum(0) // 4) % len(cols)] * (1 - noise + 2 * noise * rng.rand(16, 16, 1))
    t[0] *= 1.22; t[:, 0] *= 1.12; t[15] *= .66; t[:, 15] *= .74; return t
MES = ['#c99a48', '#d9ad5c', '#b98a3c', '#cfa250']; NACHT = ['#23263c', '#282c45', '#1f2236']
png('block/brass', metall(MES))
d = metall(NACHT, .04); png('block/night', d)
o = metall(NACHT, .04)  # Deckplatte: zwölf Marken im Kreis
yy, xx = np.indices((16, 16)) - 7.5; q = np.hypot(xx, yy); a = (np.degrees(np.arctan2(xx, -yy)) + 360) % 360
import colorsys
ton = lambda i, s=.62: np.array(colorsys.hsv_to_rgb((i % 12) / 12, s, 1)) * 255
png('block/night_ring', np.where(((q > 5.6) & (q < 6.9))[..., None], np.stack([[ton(int(round(v / 30))) * .8 for v in r] for r in a]), np.where(((q > 4.4) & (q <= 5.6))[..., None], h('#c99a48') * .9, o)))
s = metall(NACHT, .04); s[6:10] = h('#c99a48')
for x in range(16): s[7:9, x] = ton(x * .75)
png('block/night_band', s)
b = np.full((16, 16, 3), 0.); b[:] = h('#141728'); b[(q < 7)] = h('#2b3052'); b[(q < 5)] = h('#5b66a8'); b[q < 3] = h('#c9d4ff'); png('block/bowl', b)
g = np.zeros((16, 16, 3))
for y in range(16): g[y] = h('#8fa0ff') * (1 - y / 26) + h('#ffffff') * .15 * (y % 4 == 0)
png('block/glow', g)
# ---------------- Texturen der gezeichneten Körper
def facette(n, k):
    """Zwei Facetten nebeneinander, oben die Spitze (0 bis 0,3), darunter der Schaft."""
    r = np.random.RandomState(k); t = np.zeros((n, n, 4)); t[..., 3] = 255; hb = n // 2
    for x in range(n):
        for y in range(n):
            f = (x % hb) / (hb - 1); side = x // hb
            v = (.93 if side == 0 else .8) + .07 * (1 - y / n)
            if f < .12: v = 1.12
            if f > .9: v *= .8
            if abs(((x + y * .55) % (n * .7)) - n * .3) < 1: v += .1 if side == 0 else .06
            if y == int(n * .3): v += .08
            t[y, x, :3] = 238 * v + r.randint(-5, 6)
    return t
for tier in range(1, 6):
    t = facette(16, tier)
    if tier == 1: t[..., 3] = 205
    if tier == 2:
        for y in range(3, 16, 5): t[y, :, :3] *= .93
    if tier == 3:
        m = rng.rand(16, 16) > .93; t[m, :3] = h('#ffe08a') * 1.05
    if tier == 4: t[..., :3] = np.where((np.indices((16, 16)).sum(0) % 7 == 0)[..., None], 255, t[..., :3])
    if tier == 5:
        m = rng.rand(16, 16) > .9; t[m, :3] = 255; t[..., :3] *= np.array([1, .98, .93])
    png(f'entity/crystal_{tier}', t)
c = np.zeros((16, 16, 4)); c[..., 3] = 255
for y in range(16):
    for x in range(16):
        f = (x % 8) / 7; c[y, x, :3] = 250 * (.8 + .2 * (1 - y / 15) if x < 8 else .68 + .2 * (1 - y / 15)) + (18 if f < .15 else 0) + (12 if (x + y) % 6 == 0 else 0)
png('entity/core', c)
br = np.dstack([metall(MES, .06), np.full((16, 16), 255)]); br[:, ::4, :3] *= .72; png('entity/brass', br)
sp = np.zeros((16, 32, 4)); sp[..., 3] = 255; base = rng.rand(16, 32)
for _ in range(2): base = (base + np.roll(base, 1, 1) + np.roll(base, -1, 1)) / 3
for y in range(16): sp[y, :, :3] = (205 + 90 * (base[y] - .5) + 22 * np.sin(y * 1.3 + base[y] * 3))[:, None]
png('entity/sphere', sp)
# ---------------- Gegenstände: Vielecke, auf 16x16 gerastert und mit dunklem Rand
def bild(name, teile, rand='#161a2c'):
    k = 16; a = np.zeros((16, 16, 4))
    for pts, farbe in teile:
        im = Image.new('L', (16 * k, 16 * k)); dr = ImageDraw.Draw(im)
        if isinstance(pts, tuple) and pts[0] == 'ring':
            _, cx, cy, r0, r1 = pts; dr.ellipse([(cx - r1) * k, (cy - r1) * k, (cx + r1) * k, (cy + r1) * k], fill=255); dr.ellipse([(cx - r0) * k, (cy - r0) * k, (cx + r0) * k, (cy + r0) * k], fill=0)
        else: dr.polygon([(x * k, y * k) for x, y in pts], fill=255)
        m = np.asarray(im).reshape(16, k, 16, k).mean((1, 3)) > 120
        a[m, :3] = h(farbe) if isinstance(farbe, str) else farbe; a[m, 3] = 255
    voll = a[..., 3] > 0; n = np.zeros_like(voll)
    for dy, dx in ((0, 1), (0, -1), (1, 0), (-1, 0)): n |= np.roll(np.roll(voll, dy, 0), dx, 1)
    n &= ~voll; a[n, :3] = h(rand); a[n, 3] = 255; png('item/' + name, a)
def splitter(x, y, br, ho, win, hell, mitte, dunkel):
    """Kristall mit Fuß bei x, y, geneigt um win Grad."""
    c_, s_ = np.cos(np.radians(win)), np.sin(np.radians(win))
    f = lambda px, py: (x + px * c_ - py * s_, y + px * s_ + py * c_); b = br / 2; sch = -ho * .7
    return [([f(-b, 0), f(-b, sch), f(0, -ho), f(-b * .1, sch), f(-b * .1, 0)], hell), ([f(-b * .1, 0), f(-b * .1, sch), f(0, -ho), f(b, sch), f(b, 0)], mitte), ([f(b * .5, 0), f(b * .5, sch), f(b, sch), f(b, 0)], dunkel)]
FARBE = [('#f6ffff', '#c4e4ea', '#8fb9c4'), ('#fff6f0', '#f3cfc8', '#cf9c96'), ('#b4c8ff', '#5379ee', '#2f48ae'), ('#dcfffa', '#5fe3d6', '#2f9f9a'), ('#fffbe0', '#ffd76a', '#d18f2e')]
for i, f in enumerate(FARBE, 1):
    t = splitter(5, 13, 3, 6 + i * .4, -24, *f) + splitter(11, 13, 3, 6.5 + i * .3, 22, *f) + splitter(8, 13, 4, 10 + i * .4, 0, *f)
    bild(f'crystal_{i}', t + [([(3, 12.6), (13, 12.6), (13, 14), (3, 14)], '#c99a48'), ([(4, 14), (12, 14), (12, 15), (4, 15)], '#3a3f62')])
    if i > 1:
        bild(f'heart_tier_{i}', [(('ring', 8, 8, 5.2, 6.9), '#d9ad5c'), ([(1.4, 9), (3.2, 9), (4.6, 12), (3.4, 12.8)], '#9a6f30'), ([(8, 1.6), (4.6, 8), (8, 8)], f[0]), ([(8, 1.6), (8, 8), (11.4, 8)], f[1]), ([(4.6, 8), (8, 14.4), (8, 8)], f[1]), ([(8, 8), (8, 14.4), (11.4, 8)], f[2])] + [([(x, y), (x + 1, y), (x + 1, y + 1), (x, y + 1)], ton(j * 3)) for j, (x, y) in enumerate(((3, 3), (12, 3), (12, 12), (3, 12))[:i - 1])])
f = ('#ffffff', '#c9b8ff', '#8a74dd'); bild('sound_shard', splitter(6.4, 13.6, 4, 11, 28, *f) + splitter(4.5, 13.6, 3, 5, -12, *f))
bild('mallet', [([(2.2, 12.6), (3.6, 14), (10, 7.6), (8.6, 6.2)], '#a9743f'), ([(2.2, 12.6), (2.9, 13.3), (9.3, 6.9), (8.6, 6.2)], '#c8935a'), ([(7, 5), (10, 2), (14, 6), (11, 9)], '#e9e2ff'), ([(8.6, 6.6), (11.8, 3.8), (14, 6), (11, 9)], '#b7a4f4'), ([(9.7, 7.7), (13, 5), (14, 6), (11, 9)], '#8a74dd')])
# Trompete, Echo, Trieb, Taktstock
bild('power_upgrade', [([(1.5, 7), (9, 7), (9, 9), (1.5, 9)], '#d9ad5c'), ([(8.5, 7), (13, 3), (14, 3), (14, 13), (13, 13), (8.5, 9)], '#f0c878'), ([(8.5, 8.6), (13, 11), (14, 11), (14, 13), (13, 13), (8.5, 9)], '#b98a3c'), ([(3.5, 9), (7.5, 9), (7.5, 12), (3.5, 12)], '#b98a3c'), ([(4.5, 9), (6.5, 9), (6.5, 11), (4.5, 11)], '#23263c'), ([(4, 5), (5, 5), (5, 7), (4, 7)], '#ffe6ac'), ([(6, 5), (7, 5), (7, 7), (6, 7)], '#ffe6ac')])
bild('echo_upgrade', [(('ring', 4, 8, 9.2, 10.6), '#5f86e8'), (('ring', 4, 8, 6, 7.4), '#7fb0ff'), (('ring', 4, 8, 2.8, 4.2), '#b9dcff'), (('ring', 4, 8, 0, 1.6), '#ffffff'), ])
a = np.array(Image.open(R + f'assets/{M}/textures/item/echo_upgrade.png')); yy, xx = np.indices((16, 16)); weg = np.abs(yy - 7.5) > (xx - 1.5) * .95 + 1.2; a[weg] = 0; a[:, 14:] = 0; Image.fromarray(a).save(R + f'assets/{M}/textures/item/echo_upgrade.png')
bild('growth_upgrade', splitter(8, 11, 3.4, 8.5, 0, '#dcffe6', '#7ee2a0', '#3f9f66') + [([(7, 11), (2, 8.6), (3, 12), (6.5, 13)], '#66c46f'), ([(9, 11), (14, 8.6), (13, 12), (9.5, 13)], '#4aa65a'), ([(5, 13), (11, 13), (10, 15), (6, 15)], '#c99a48')])
bild('conductor', [([(2, 13), (3.2, 14.2), (12.6, 3.4), (12, 2.8)], '#fbf7ea'), ([(2, 11.6), (4.4, 14), (5.6, 12.6), (3.4, 10.4)], '#a9743f'), ([(9, 9), (12.2, 8.2), (12.2, 13), (11.2, 13), (11.2, 9.8), (10, 10.1), (10, 13.4), (9, 13.4)], '#ffd98a'), ([(7.6, 12.6), (10, 12.6), (10, 14.4), (7.6, 14.4)], '#ffd98a'), ([(10, 12), (12.2, 12), (12.2, 13.8), (10, 13.8)], '#ffc45c')])
# ---------------- Modelle
F = ['north', 'south', 'east', 'west', 'up', 'down']; B = lambda s: f'{M}:block/{s}'
def el(a, b, tex, glow=False, rot=None, **ov):
    e = {'from': a, 'to': b, 'faces': {f: {'texture': '#' + ov.get(f, tex)} for f in F}}
    if glow: e['shade'] = False; e['neoforge_data'] = {'block_light': 15, 'sky_light': 15}
    if rot: e['rotation'] = rot
    return e
T = dict(particle=B('night'), night=B('night'), brass=B('brass'), ring=B('night_ring'), band=B('night_band'), bowl=B('bowl'), glow=B('glow'))
herz = [el([1, 0, 1], [15, 2, 15], 'night', up='ring'), el([0.5, 0, 0.5], [3, 3, 3], 'brass'), el([13, 0, 0.5], [15.5, 3, 3], 'brass'), el([0.5, 0, 13], [3, 3, 15.5], 'brass'), el([13, 0, 13], [15.5, 3, 15.5], 'brass'),
  el([4, 2, 4], [12, 4, 12], 'brass'), el([5.5, 4, 5.5], [10.5, 10, 10.5], 'night'), el([6.5, 4, 5.2], [9.5, 10, 10.8], 'glow', True), el([5.2, 4, 6.5], [10.8, 10, 9.5], 'glow', True), el([4, 9, 4], [12, 10.5, 12], 'brass'),
  el([2, 10, 2], [14, 12, 14], 'band', up='night'), el([3, 11.9, 3], [13, 12.2, 13], 'bowl', True)] + [el(a, b, 'brass') for a, b in (([1.5, 11.5, 1.5], [14.5, 13.2, 3]), ([1.5, 11.5, 13], [14.5, 13.2, 14.5]), ([1.5, 11.5, 3], [3, 13.2, 13]), ([13, 11.5, 3], [14.5, 13.2, 13]))]
w(f'assets/{M}/models/block/heart.json', {'parent': 'minecraft:block/block', 'textures': T, 'elements': herz})
w(f'assets/{M}/models/item/heart.json', {'parent': 'minecraft:block/block', 'textures': T | {'gem': f'{M}:entity/core'}, 'elements': herz + [el([5.5, 16, 5.5], [10.5, 21, 10.5], 'glow', True, {'origin': [8, 18.5, 8], 'axis': 'z', 'angle': 45}), el([6.5, 14.5, 6.5], [9.5, 22.5, 9.5], 'bowl', True)],
  'display': {'gui': {'rotation': [30, 225, 0], 'translation': [0, -1.8, 0], 'scale': [.52] * 3}, 'ground': {'translation': [0, 3, 0], 'scale': [.25] * 3}, 'fixed': {'translation': [0, -2, 0], 'scale': [.45] * 3}}})
w(f'assets/{M}/models/block/crystal.json', {'parent': 'minecraft:block/block', 'textures': T, 'elements': [el([3.5, 0, 3.5], [12.5, 1.5, 12.5], 'night', up='ring'), el([5, 1.5, 5], [11, 3, 11], 'brass')] + [el(a, b, 'brass') for a, b in (([3, 0, 3], [5, 2.2, 5]), ([11, 0, 3], [13, 2.2, 5]), ([3, 0, 11], [5, 2.2, 13]), ([11, 0, 11], [13, 2.2, 13]))]})
w(f'assets/{M}/blockstates/heart.json', {'variants': {'': {'model': B('heart')}}})
KR = [f'crystal_{i}' for i in range(1, 6)]
for k in KR:
    w(f'assets/{M}/blockstates/{k}.json', {'variants': {'facing=up': {'model': B('crystal')}, 'facing=down': {'model': B('crystal'), 'x': 180}, 'facing=north': {'model': B('crystal'), 'x': 90}, 'facing=south': {'model': B('crystal'), 'x': 90, 'y': 180}, 'facing=west': {'model': B('crystal'), 'x': 90, 'y': 270}, 'facing=east': {'model': B('crystal'), 'x': 90, 'y': 90}}})
IT = [f'heart_tier_{i}' for i in range(2, 6)] + ['power_upgrade', 'echo_upgrade', 'growth_upgrade', 'conductor', 'sound_shard', 'mallet']
for i in IT + KR: w(f'assets/{M}/models/item/{i}.json', {'parent': 'minecraft:item/handheld' if i in ('mallet', 'conductor') else 'minecraft:item/generated', 'textures': {'layer0': f'{M}:item/{i}'}})
for b_ in ['heart'] + KR: w(f'data/{M}/loot_table/blocks/{b_}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{M}:{b_}', **({'functions': [{'function': 'minecraft:copy_components', 'source': 'block_entity', 'include': [f'{M}:song']}]} if b_ == 'heart' else {})}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
w('data/minecraft/tags/block/mineable/pickaxe.json', {'values': [f'{M}:{b_}' for b_ in ['heart'] + KR]})
w('pack.mcmeta', {'pack': {'description': 'Klangkraftwerk', 'pack_format': 34}})
# ---------------- Rezepte
def rec(n, p, k, c=1):
    w(f'data/{M}/recipe/{n}.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': p, 'key': {a: ({'tag': v[1:]} if v[0] == '#' else {'item': v}) for a, v in k.items()}, 'result': {'id': f'{M}:{n}', 'count': c}})
m = lambda s: 'minecraft:' + s; c = lambda s: '#c:' + s; e = lambda s: f'{M}:{s}'; S = e('sound_shard')
rec('heart', ['GCG', 'CIC', 'KKK'], dict(G=c('glass_blocks'), C=c('ingots/copper'), I=c('ingots/iron'), K=c('cobblestones')))
rec('crystal_1', [' G ', 'GCG', 'KCK'], dict(G=c('glass_blocks'), C=c('ingots/copper'), K=c('cobblestones')), 2)
rec('crystal_2', ['QSQ', 'QXQ', ' I '], dict(Q=c('gems/quartz'), S=S, X=e('crystal_1'), I=c('ingots/iron')))
rec('crystal_3', ['LSL', 'LXL', 'GSG'], dict(L=c('gems/lapis'), S=S, X=e('crystal_2'), G=c('ingots/gold')))
rec('crystal_4', ['DSD', 'SXS', 'DSD'], dict(D=c('gems/diamond'), S=S, X=e('crystal_3')))
rec('crystal_5', ['SGS', 'SXS', 'SNS'], dict(G=m('glowstone'), S=S, X=e('crystal_4'), N=c('ingots/netherite')))
rec('heart_tier_2', ['SCS', 'RBR', 'SCS'], dict(S=S, C=c('ingots/copper'), R=c('dusts/redstone'), B=c('storage_blocks/copper')))
rec('heart_tier_3', ['SGS', 'QXQ', 'SGS'], dict(S=S, G=c('storage_blocks/gold'), Q=c('gems/quartz'), X=e('heart_tier_2')))
rec('heart_tier_4', ['SDS', 'LXL', 'SDS'], dict(S=S, D=c('storage_blocks/diamond'), L=c('storage_blocks/lapis'), X=e('heart_tier_3')))
rec('heart_tier_5', ['SNS', 'DXD', 'STS'], dict(S=S, N=c('ingots/netherite'), D=c('storage_blocks/diamond'), X=e('heart_tier_4'), T=m('nether_star')))
rec('power_upgrade', ['RGR', 'GSG', 'RGR'], dict(R=c('dusts/redstone'), G=c('ingots/gold'), S=S))
rec('echo_upgrade', ['QLQ', 'LSL', 'QLQ'], dict(Q=c('gems/quartz'), L=c('gems/lapis'), S=S))
rec('growth_upgrade', ['GBG', 'BSB', 'GBG'], dict(G=c('dusts/glowstone'), B=m('bone_meal'), S=S))
rec('conductor', [' DS', 'GTD', 'TG '], dict(D=c('gems/diamond'), G=c('ingots/gold'), T=c('rods/wooden'), S=S))
rec('mallet', [' GC', ' TG', 'T  '], dict(G=c('glass_blocks'), C=c('ingots/copper'), T=c('rods/wooden')))
# ---------------- Texte
L = {}
def t(k, de, en): L[k] = (de, en)
b = f'block.{M}.'; i = f'item.{M}.'; g = f'gui.{M}.'; me = f'message.{M}.'
t(f'itemGroup.{M}', 'Klangkraftwerk', 'Sound Power Plant')
t(b + 'heart', 'Klangherz', 'Sound Heart'); t(b + 'heart.hint', 'Spielt dein Lied auf den Klangkristallen im Umkreis von 8 Blöcken und macht daraus Strom.', 'Plays your song on the sound crystals within 8 blocks and turns it into power.'); t(b + 'heart.song', 'Merkt sich dein Lied mit %s Takten', 'Remembers your song with %s bars')
for n, (de, en) in enumerate((('Glaskristall', 'Glass Crystal'), ('Quarzkristall', 'Quartz Crystal'), ('Lapiskristall', 'Lapis Crystal'), ('Diamantkristall', 'Diamond Crystal'), ('Sternkristall', 'Star Crystal')), 1): t(b + f'crystal_{n}', de, en)
t(b + 'crystal.hint', 'Hält an Boden, Wand und Decke. Wächst, solange das Klangherz spielt. Strom gibt es auch hier.', 'Sticks to floors, walls and ceilings. Grows while the sound heart plays. Power comes out here too.')
ST = (('Stille', 'Silence'), ('Summen', 'Humming'), ('Klingen', 'Ringing'), ('Chor', 'Choir'), ('Sinfonie', 'Symphony'), ('Sphärenklang', 'Music of the Spheres'))
for n in range(2, 6): t(i + f'heart_tier_{n}', f'Resonanzkern {n}: {ST[n][0]}', f'Resonance Core {n}: {ST[n][1]}')
for k, de, en in (('power_upgrade', 'Verstärker', 'Amplifier'), ('echo_upgrade', 'Echo-Upgrade', 'Echo Upgrade'), ('growth_upgrade', 'Wachstums-Upgrade', 'Growth Upgrade'), ('conductor', 'Dirigent', 'Conductor'), ('sound_shard', 'Klangsplitter', 'Sound Shard'), ('mallet', 'Klangklöppel', 'Sound Mallet')): t(i + k, de, en)
t(i + 'sound_shard.hint', 'Reife Kristalle werfen ihn ab. Er landet im Klangherz.', 'Shed by ripe crystals. It ends up in the sound heart.')
t(i + 'mallet.hint', 'Ein Schlag auf das Klangherz bringt 5 % Resonanz.', 'Striking the sound heart adds 5% resonance.')
u = f'tooltip.{M}.upgrade.'
t(u + 'heart', 'Mehr Kristalle, mehr Töne pro Takt und mehr Takte', 'More crystals, more tones per bar and more bars'); t(u + 'power', '25 % mehr Strom', '25% more power'); t(u + 'echo', '15 % mehr Strom, wird mit dem Verstärker malgenommen', '15% more power, multiplied with the amplifier')
t(u + 'growth', 'Kristalle wachsen 30 % schneller und werfen 30 % mehr Splitter ab', 'Crystals grow 30% faster and shed 30% more shards'); t(u + 'conductor', 'Schreibt auf Knopfdruck das beste Lied aus deinen Klängen', 'Writes the best song from your chords at the push of a button'); t(u + 'max', 'Höchstens %s pro Klangherz', 'At most %s per sound heart')
for n, (de, en) in enumerate(zip('C Cis D Dis E F Fis G Gis A Ais H'.split(), 'C C# D D# E F F# G G# A A# B'.split())): t(f'tone.{M}.{n}', de, en)
CH = [('fifth', 'Quinte', 'Fifth', 'Zwei Töne, sieben Schritte auseinander. Klar und leer.', 'Two tones, seven steps apart. Clear and open.'),
 ('major_third', 'Große Terz', 'Major Third', 'Zwei Töne, vier Schritte auseinander. Freundlich.', 'Two tones, four steps apart. Friendly.'),
 ('minor_third', 'Kleine Terz', 'Minor Third', 'Zwei Töne, drei Schritte auseinander. Etwas traurig.', 'Two tones, three steps apart. A little sad.'),
 ('tritone', 'Teufelsintervall', "Devil's Interval", 'Zwei Töne, die sich genau gegenüberliegen.', 'Two tones exactly opposite each other.'),
 ('major', 'Dur', 'Major', 'Eine Quinte mit einer großen Terz darin.', 'A fifth with a major third inside.'),
 ('minor', 'Moll', 'Minor', 'Eine Quinte mit einer kleinen Terz darin.', 'A fifth with a minor third inside.'),
 ('suspended', 'Vorhalt', 'Suspended', 'Zwei Quinten hintereinander: Geh zweimal sieben Schritte.', 'Two fifths in a row: go seven steps twice.'),
 ('diminished', 'Vermindert', 'Diminished', 'Zwei kleine Terzen übereinander.', 'Two minor thirds stacked.'),
 ('augmented', 'Übermäßig', 'Augmented', 'Ein Dreieck mit drei gleich langen Seiten.', 'A triangle with three equal sides.'),
 ('major_7', 'Dur mit großer Sieben', 'Major 7', 'Dur, dazu der Ton direkt vor dem Grundton.', 'Major plus the tone right before the root.'),
 ('minor_7', 'Moll mit Sieben', 'Minor 7', 'Moll, dazu der Ton zwei Schritte vor dem Grundton.', 'Minor plus the tone two steps before the root.'),
 ('dominant_7', 'Dur mit Sieben', 'Dominant 7', 'Dur, dazu der Ton zwei Schritte vor dem Grundton.', 'Major plus the tone two steps before the root.'),
 ('add_9', 'Dur mit None', 'Add 9', 'Dur, dazu der Ton zwei Schritte nach dem Grundton.', 'Major plus the tone two steps after the root.'),
 ('half_diminished', 'Halb vermindert', 'Half-diminished', 'Vermindert, dazu der Ton zwei Schritte vor dem Grundton.', 'Diminished plus the tone two steps before the root.'),
 ('diminished_7', 'Ganz vermindert', 'Diminished 7', 'Ein Quadrat.', 'A square.'),
 ('pentatonic', 'Pentatonik', 'Pentatonic', 'Vier Quinten hintereinander. So klingen die schwarzen Tasten am Klavier.', 'Four fifths in a row. The black keys of a piano.'),
 ('major_9', 'Dur-Neunklang', 'Major 9', 'Dur mit großer Sieben und None zugleich.', 'Major 7 and add 9 at once.'),
 ('minor_9', 'Moll-Neunklang', 'Minor 9', 'Moll mit Sieben, dazu zwei Schritte nach dem Grundton.', 'Minor 7 plus the tone two steps after the root.'),
 ('dominant_9', 'Septnonakkord', 'Dominant 9', 'Dur mit Sieben, dazu zwei Schritte nach dem Grundton.', 'Dominant 7 plus the tone two steps after the root.'),
 ('blues', 'Blues', 'Blues', 'Schritte vom Grundton aus: 3, 2, 1, 1, 3.', 'Steps from the root: 3, 2, 1, 1, 3.'),
 ('minor_11', 'Moll-Elfklang', 'Minor 11', 'Fünf Quinten hintereinander.', 'Five fifths in a row.'),
 ('whole_tone', 'Ganztonleiter', 'Whole Tone', 'Ein Sechseck: jeder zweite Ton.', 'A hexagon: every second tone.'),
 ('major_scale', 'Dur-Tonleiter', 'Major Scale', 'Sechs Quinten hintereinander. Alle weißen Tasten am Klavier.', 'Six fifths in a row. All white keys of a piano.'),
 ('harmonic_minor', 'Harmonisch Moll', 'Harmonic Minor', 'Schritte vom Grundton aus: 2, 1, 2, 2, 1, 3.', 'Steps from the root: 2, 1, 2, 2, 1, 3.')]
for k, de, en, hd, he in CH: t(f'chord.{M}.{k}', de, en); t(f'chord.{M}.{k}.hint', hd, he)
for k, de, en in (('page.song', 'Lied', 'Song'), ('page.book', 'Klangbuch', 'Chords'), ('page.build', 'Ausbau', 'Upgrades'),
 ('turn_left', '◀', '◀'), ('turn_left.hint', 'Alle Töne einen Schritt zurück', 'All tones one step back'), ('turn_right', '▶', '▶'), ('turn_right.hint', 'Alle Töne einen Schritt weiter', 'All tones one step on'), ('listen', '♪', '♪'), ('listen.hint', 'Anhören', 'Listen'), ('clear', '✖', '✖'), ('clear.hint', 'Takt leeren', 'Clear bar'),
 ('conduct', 'Dirigent', 'Conductor'), ('conduct.hint', 'Schreibt das beste Lied aus allen bekannten Klängen', 'Writes the best song from all known chords'), ('conduct.missing', 'Braucht das Upgrade „Dirigent“ auf der Seite Ausbau', 'Needs the "Conductor" upgrade on the upgrades page'),
 ('chord', '%s %s', '%s %s'), ('noise', 'Kein bekannter Klang', 'No known chord'), ('empty', 'Leerer Takt', 'Empty bar'), ('factor', 'x%s', 'x%s'), ('bar', 'Takt %s/%s', 'Bar %s/%s'), ('tones', 'Töne %s/%s', 'Tones %s/%s'),
 ('advice.empty', 'Klick Töne auf dem Rad an.', 'Click tones on the wheel.'), ('advice.crystals', 'Braucht %s Kristalle, da sind %s.', 'Needs %s crystals, there are %s.'), ('advice.leap', 'Kein Ton gemeinsam mit dem Takt davor. Drehen bringt mehr.', 'No tone shared with the bar before. Turning it helps.'), ('advice.same', 'Genau wie der Takt davor. Abwechslung bringt mehr.', 'Same as the bar before. Variety pays off.'), ('advice.known', 'Passt gut zum Takt davor.', 'Fits the bar before.'),
 ('advice.none', 'Klingt schief. Probier andere Abstände.', 'Sounds off. Try other distances.'), ('advice.move_one', 'Fast! Ein Ton liegt daneben.', 'Almost! One tone is off.'), ('advice.add_one', 'Da fehlt nur noch ein Ton.', 'Only one tone is missing.'),
 ('book', 'Entdeckt: %s von %s', 'Discovered: %s of %s'), ('book.bonus', '+%s %% Strom', '+%s%% power'), ('book.click', 'Klick legt den Klang in Takt %s.', 'Click puts the chord into bar %s.'), ('book.tier', 'Braucht ein Klangherz für %s Töne.', 'Needs a sound heart for %s tones.'), ('tone_count', '%s Töne', '%s tones'), ('unknown', 'Unbekannter Klang', 'Unknown chord'),
 ('crystals', 'Kristalle: %s/%s', 'Crystals: %s/%s'), ('surplus', '%s spielen nicht mit', '%s are not playing'), ('song_bonus', 'Liedbonus x%s', 'Song bonus x%s'), ('bar.locked', 'Mehr Takte gibt es mit dem nächsten Resonanzkern.', 'The next resonance core adds more bars.'), ('bar.empty', 'Leer, wird übersprungen', 'Empty, will be skipped'), ('bar.hint', 'Rechtsklick leert den Takt', 'Right-click clears the bar'),
 ('output', '%s FE/t', '%s FE/t'), ('energy', '%s / %s FE', '%s / %s FE'), ('volume', 'Lautstärke der Musik: %s %%', 'Music volume: %s%%'), ('stage', '%s: %s', '%s: %s'),
 ('status.no_song', 'Kein Lied. Klick Töne auf dem Rad an.', 'No song. Click tones on the wheel.'), ('status.no_crystals', 'Stell Klangkristalle in die Nähe', 'Place sound crystals nearby'), ('status.few_crystals', 'Ein Takt braucht mehr Kristalle', 'A bar needs more crystals'), ('status.full', 'Speicher voll', 'storage full'), ('status.rising', 'Resonanz %s %%', 'resonance %s%%'), ('status.stable', 'volle Resonanz', 'full resonance'),
 ('discovered', 'Neuer Klang entdeckt', 'New chord discovered'), ('discovered.bonus', '+4 % Strom', '+4% power'),
 ('slot.heart', 'Platz für einen Resonanzkern', 'Slot for a resonance core'), ('slot.power', 'Platz für Verstärker', 'Slot for amplifiers'), ('slot.echo', 'Platz für Echo-Upgrades', 'Slot for echo upgrades'), ('slot.growth', 'Platz für Wachstums-Upgrades', 'Slot for growth upgrades'), ('slot.conductor', 'Platz für einen Dirigenten', 'Slot for a conductor'), ('slot.shards', 'Hier sammeln sich Klangsplitter von reifen Kristallen. Rohre und Trichter holen sie ab.', 'Sound shards from ripe crystals collect here. Pipes and hoppers can pick them up.')): t(g + k, de, en)
for n, (de, en) in enumerate(ST): t(g + f'stage.{n}', de, en)
t(me + 'crystal', 'Gewachsen: %s %%  |  Grundstrom: %s FE/t', 'Grown: %s%%  |  Base power: %s FE/t'); t(me + 'crystal.ripe', 'Reif (%s %%), wirft Klangsplitter ab  |  Grundstrom: %s FE/t', 'Ripe (%s%%), sheds sound shards  |  Base power: %s FE/t')
t(me + 'crystal.no_heart', 'Kein Klangherz im Umkreis von %s Blöcken', 'No sound heart within %s blocks'); t(me + 'crystal.surplus', 'Spielt nicht mit: Das Klangherz hat nur Platz für %s Kristalle', 'Not playing: the sound heart only has room for %s crystals')
t(me + 'discovered', 'Neuer Klang: %s (%s von %s)', 'New chord: %s (%s of %s)')
t(f'subtitles.{M}.song', 'Klangkristalle klingen', 'Sound crystals ring'); t(f'subtitles.{M}.gong', 'Klangherz dröhnt', 'Sound heart booms')
for k, de, en in (('energy', 'Strom', 'Power'), ('growth_speed', 'Wachstumstempo', 'Growth speed'), ('resonance_speed', 'Resonanztempo', 'Resonance speed'), ('volume', 'Lautstärke in Prozent', 'Volume in percent'), ('show_strings', 'Saiten und Wellen zeichnen', 'Show strings and waves'), ('show_sky', 'Himmelslichter zeichnen', 'Show sky lights')): t(f'{M}.configuration.{k}', de, en)
# ---------------- Fortschritte
def adv(n, icon, parent, frame, de, en, dd, de_, crit=None):
    t(f'advancements.{M}.{n}', de, en); t(f'advancements.{M}.{n}.description', dd, de_)
    o = {'display': {'icon': {'id': f'{M}:{icon}'}, 'title': {'translate': f'advancements.{M}.{n}'}, 'description': {'translate': f'advancements.{M}.{n}.description'}, 'frame': frame}, 'criteria': crit or {'reached': {'trigger': 'minecraft:impossible'}}}
    if parent: o['parent'] = f'{M}:{parent}'
    else: o['display']['background'] = f'{M}:textures/block/night.png'
    w(f'data/{M}/advancement/{n}.json', o)
adv('root', 'heart', None, 'task', 'Klangkraftwerk', 'Sound Power Plant', 'Bau ein Klangherz', 'Craft a sound heart', {'heart': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': f'{M}:heart'}]}}})
adv('first_song', 'crystal_1', 'root', 'task', 'Der erste Ton', 'The First Tone', 'Lass Kristalle um ein Klangherz klingen', 'Make crystals ring around a sound heart')
adv('resonance', 'sound_shard', 'first_song', 'task', 'Alles schwingt', 'Everything Vibrates', 'Erreiche volle Resonanz', 'Reach full resonance')
adv('book_half', 'echo_upgrade', 'first_song', 'goal', 'Gutes Gehör', 'Good Ear', 'Entdecke 12 Klänge', 'Discover 12 chords')
adv('book_full', 'conductor', 'book_half', 'challenge', 'Absolutes Gehör', 'Perfect Pitch', 'Entdecke alle 24 Klänge', 'Discover all 24 chords')
adv('megawatt', 'power_upgrade', 'resonance', 'goal', 'Volle Lautstärke', 'Full Volume', 'Erzeuge 1 Million FE pro Tick mit einem Lied', 'Produce 1 million FE per tick with one song')
adv('sphere', 'heart_tier_5', 'megawatt', 'challenge', 'Musik der Sphären', 'Music of the Spheres', 'Bring ein Klangherz bis zum Sphärenklang', 'Bring a sound heart to the music of the spheres')
for n, f in ((0, 'de_de'), (1, 'en_us')): w(f'assets/{M}/lang/{f}.json', {k: v[n] for k, v in L.items()})
