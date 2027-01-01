"""Halle 2, schmelzen: Glut, Pfannen, Walzen, Schlote."""


def lichtbogenofen(m):
    # Runder Kessel mit Schmelze, drei Graphitelektroden am Galgen, Lichtbögen
    m.q((0, 0, 0), (16, 3, 16), 'farbe')
    m.walze('y', (8, 8.2), 3, 11, 12.6, 'ringe:#4a3a38,3'); m.walze('y', (8, 8.2), 11, 13, 14.2, 'farbe', kappe='kappe:#8a3d1c')
    m.q((3.5, 13, 3.8), (12.5, 13.3, 12.6), 'glut')
    m.q((6, 4, .9), (10, 8, 2), 'stahl', n='glut'); m.q((6.5, 3, 0), (9.5, 4, 2), 'stahl', o='glut')
    m.q((6.5, 3, 14.6), (9.5, 28, 16), 'stahl'); m.q((6, 25, 6), (10, 27, 14.6), 'farbe')
    m.q((2.5, 24.5, 9.5), (13.5, 26, 11.5), 'kupfer')
    m.tafel(10.6, 4.2, 2.2, w=5, h=5, schirm='temperatur'); m.q((11, 3, 2.2), (15.2, 9, 3.6), 'stahl')
    t = m.teil('elektroden', 'heben', 'y', (8, 18, 8), tempo=20, weg=1.5)
    for x, z in ((8, 5.8), (5, 10.4), (11, 10.4)):
        t.walze('y', (x, z), 15, 24.5, 2.4, 'glatt:#2c2e36'); t.q((x - 1.6, 21, z - 1.6), (x + 1.6, 22.6, z + 1.6), 'kupfer')
        t.q((x - 1, 14.4, z - 1), (x + 1, 15.2, z + 1), 'licht:#ffd27a')
    b = m.teil('bogen', 'fest', leuchtet=True)
    for x, z in ((8, 5.8), (5, 10.4), (11, 10.4)): b.kreuz(x, 13.2, z, 3, 2.6, 'blitz')


def legierungsofen(m):
    # Zwei Kipptiegel gießen in einen gemeinsamen Topf
    m.q((0, 0, 0), (16, 3, 16), 'farbe')
    m.walze('y', (8, 8.5), 3, 10, 9, 'ringe:#4a3a38,3'); m.q((5, 10, 5.5), (11, 10.2, 11.5), 'glut', nur='o')
    m.q((0, 3, 6), (2, 23, 11), 'stahl'); m.q((14, 3, 6), (16, 23, 11), 'stahl')
    m.q((0, 23, 6.5), (16, 25, 10.5), 'farbe'); m.q((7, 20, 7.5), (9, 23, 9.5), 'stahl'); m.q((6.2, 25, 7), (9.8, 27, 10), 'messing')
    m.pult(5, 3, 0, w=6, h=2, tiefe=2.8, schirm='temperatur')
    for n, x, f, s in (('links', 3.6, '#c06a3c', -45), ('rechts', 12.4, '#b9c2cc', 45)):
        t = m.teil('tiegel_' + n, 'schwenken', 'z', (x, 17, 8.5), tempo=12, weg=12 if s > 0 else -12)
        o = (x, 17, 8.5); t.q((x - 2.6, 13.5, 5.8), (x + 2.6, 20, 11.2), 'glatt:' + f, o='glut', dreh=('z', s / 2, o))
        t.q((x - 3, 18, 5.4), (x + 3, 19.4, 11.6), 'stahl', o='flach:#3b4048', dreh=('z', s / 2, o)); t.q((x - .8, 16, 5), (x + .8, 18, 12), 'blech')
        g = m.teil('strahl_' + n, 'fest', leuchtet=True); g.q((x + (1.9 if x < 8 else -2.9), 10.2, 8), (x + (2.9 if x < 8 else -1.9), 18.5, 9), 'glut')


def giesserei(m):
    # Große Gießpfanne im Bock, davor Formen
    m.q((0, 0, 0), (16, 3, 16), 'farbe')
    m.q((0, 3, 8), (2, 22, 13), 'stahl', n='warn'); m.q((14, 3, 8), (16, 22, 13), 'stahl', n='warn')
    m.q((1, 3, 1), (15, 5.5, 6), 'beton')
    for x in (2, 6.6, 11.2): m.q((x, 5.5, 2), (x + 3, 5.7, 5), 'glut', nur='o'); m.q((x - .5, 5.5, 1.5), (x + 3.5, 6.3, 2), 'stahl'); m.q((x - .5, 5.5, 5), (x + 3.5, 6.3, 5.5), 'stahl')
    m.q((2.5, 3, 7.5), (13.5, 5, 15), 'ziegel:#7a5448')
    m.tafel(9, 3.6, 1, w=5, h=2.6, schirm='text', d=.5); m.q((2.5, 22, 9.5), (13.5, 23.5, 11.5), 'farbe'); m.q((0, 22, 8), (2.5, 24, 13), 'farbe'); m.q((13.5, 22, 8), (16, 24, 13), 'farbe')
    t = m.teil('pfanne', 'schwenken', 'x', (8, 16.5, 10.5), tempo=10, weg=6); o = (8, 16.5, 10.5); d = ('x', -22.5, o)
    t.q((3.4, 10, 6.5), (12.6, 19, 14), 'ziegel:#5a4a48', o='flach:#1b1d22', dreh=d); t.q((3, 17.5, 6), (13, 20, 14.4), 'farbe', o='glut', dreh=d)
    t.q((3, 12, 6.1), (13, 13.5, 14.3), 'stahl', dreh=d); t.q((6.5, 18, 4), (9.5, 19.6, 6.1), 'stahl', o='glut', dreh=d); t.q((2, 15.2, 9.2), (14, 17.8, 11.8), 'blech')
    g = m.teil('guss', 'fest', leuchtet=True); g.q((7.4, 5.7, 3), (8.6, 17.5, 4), 'glut')


def walzwerk(m):
    # Zwei schwere Walzen, dazwischen glühendes Blech
    m.q((0, 0, 0), (16, 2, 16), 'farbe')
    m.q((0, 2, 3), (3, 21, 13), 'farbe', n='farbe'); m.q((13, 2, 3), (16, 21, 13), 'farbe')
    m.q((3, 18.5, 5), (13, 21, 11), 'stahl')
    m.walze('y', (1.5, 8), 21, 25, 2.4, 'gewinde'); m.walze('y', (14.5, 8), 21, 25, 2.4, 'gewinde'); m.q((.2, 23, 6.7), (2.8, 24.2, 9.3), 'messing'); m.q((13.2, 23, 6.7), (15.8, 24.2, 9.3), 'messing')
    m.q((3.5, 9.6, .5), (12.5, 10.4, 15.5), 'glut'); m.q((3.2, 2, 13.4), (12.8, 9.4, 14.6), 'stangen'); m.q((3.2, 2, 1.2), (12.8, 9.4, 2.2), 'stangen')
    m.tafel(12.8, 12, 3, w=3, h=4, schirm='kurve'); m.q((.7, 9, 2.6), (2.3, 11, 3), 'licht'); m.q((.5, 4, 2.7), (2.5, 7, 3), 'warn')
    for n, y, s in (('oben', 14.2, 90), ('unten', 5.8, -90)):
        t = m.teil('walze_' + n, 'drehen', 'x', (8, y, 8), tempo=s); t.walze('x', (y, 8), 3.1, 12.9, 7.4, 'laengs:#b9c2cc')


def drahtzieher(m):
    # Kupferdraht läuft von der Haspel durch den Ziehstein auf die Trommel
    m.q((0, 0, 0), (16, 3, 16), 'farbe')
    m.q((2.6, 3, 11), (5.4, 13, 13.5), 'stahl'); m.q((10.6, 3, 11), (13.4, 11, 13.5), 'stahl')
    m.q((6.8, 3, 4.5), (9.6, 9, 9.5), 'farbe', w='zeiger', e='stahl'); m.q((7.2, 9, 5.5), (9.2, 13, 8.5), 'messing')
    m.q((4, 11.4, 6.8), (12, 11.8, 7.2), 'kupfer'); m.q((3.8, 3, 1.4), (12.2, 4.2, 3.6), 'stahl')
    m.pult(5, 3, .2, w=6, h=1.6, tiefe=2.4, schirm='kurve')
    a = m.teil('haspel', 'drehen', 'z', (4, 11, 7), tempo=-120); b = m.teil('trommel', 'drehen', 'z', (12, 9.5, 7), tempo=170)
    for t, x, y, d in ((a, 4, 11, 7.9), (b, 12, 9.5, 7)):
        t.walze('z', (x, y), 4.6, 9.4, d - 2.6, 'spule:#d97a40,1'); t.walze('z', (x, y), 3.8, 4.6, d, 'glatt:#9aa3ad', kappe='kappe:#9aa3ad,#8a3d1c'); t.walze('z', (x, y), 9.4, 10.2, d, 'glatt:#9aa3ad')
        t.q((x - .7, y + d / 2 - 1.8, 3.6), (x + .7, y + d / 2 - .5, 3.8), 'flach:#24262b')


def hochofen(m):
    # Hoher Schacht mit Bauch, Abstich vorn, Gichtgasrohr
    m.q((0, 0, 0), (16, 2, 16), 'farbe')
    m.walze('y', (8, 9), 2, 7, 11, 'ziegel:#7a5448'); m.walze('y', (8, 9), 7, 13, 13, 'ringe:#8a3d1c,3', kappe='kappe:#8a3d1c')
    m.walze('y', (8, 9), 13, 19, 10.6, 'ringe:#8a3d1c,3'); m.walze('y', (8, 9), 19, 25, 8.2, 'ringe:#8a3d1c,3')
    m.walze('y', (8, 9), 25, 26.4, 10, 'stahl')
    m.q((6, 2, 1.8), (10, 6.5, 4), 'stahl', n='glut'); m.q((6.6, 2, 0), (9.4, 2.8, 1.8), 'glut')
    m.walze('y', (14.6, 14.6), 2, 26, 2.4, 'ringe:#9aa3ad,5'); m.q((11, 24.4, 11), (15.6, 26.6, 15.6), 'blech')
    for x in (1.9, 12.7): m.q((x, 9, 5), (x + 1.4, 11, 7), 'licht:#ffb02e')
    m.pult(.3, 2, .4, w=5, h=2, tiefe=2.6, schirm='temperatur')
    m.q((11, 2, .5), (15, 4.5, 3), 'blech', o='glut')
    f = m.teil('gichtflamme', 'fest', leuchtet=True); f.kreuz(8, 26.4, 9, 6, 5, 'flamme')
    t = m.teil('glocke', 'heben', 'y', (8, 26, 9), tempo=8, weg=1.4); t.walze('y', (8, 9), 26.3, 27.4, 4.4, 'messing')


def sinterofen(m):
    # Langer Tunnelofen: Teile fahren auf dem Netzband durch die Glut
    m.q((0, 0, 0), (16, 3, 16), 'farbe'); m.q((0, 3, 5), (16, 5, 13), 'stahl', o='band')
    m.q((3, 3.5, 3), (13, 5.5, 5), 'ziegel:#7a5448'); m.q((3, 3.5, 13), (13, 5.5, 15), 'ziegel:#7a5448')
    m.q((3, 5.5, 3), (13, 11, 5), 'ziegel:#7a5448'); m.q((3, 5.5, 13), (13, 11, 15), 'ziegel:#7a5448')
    m.q((3, 9, 5), (13, 11, 13), 'ziegel:#7a5448', u='glut', w='glut', e='glut'); m.q((3.4, 11, 4), (12.6, 13, 14), 'farbe'); m.q((4, 13, 5.5), (12, 14.4, 12.5), 'stahl')
    for x in (4.6, 7, 9.4): m.q((x, 14.4, 7.6), (x + 1.8, 19 if x != 7 else 21, 10.4), 'ringe:#4a4d55,2', o='glut')
    for x, f in ((.6, '#9aa3ad'), (13.8, '#ffb02e')): m.q((x, 5, 7.5), (x + 1.6, 6.6, 10.5), 'glatt:' + f)
    m.tafel(4, 6, 3, w=5, h=4, schirm='temperatur'); m.q((10, 6, 2.6), (12, 9, 3), 'licht:#ff8a2a')
    t = m.teil('rolle_l', 'drehen', 'z', (1.2, 4, 9), tempo=-150); t.walze('z', (1.2, 4), 4.2, 5, 2.2, 'blech', kappe='zahn'); t = m.teil('rolle_r', 'drehen', 'z', (14.8, 4, 9), tempo=-150); t.walze('z', (14.8, 4), 4.2, 5, 2.2, 'blech', kappe='zahn')


def stranggussanlage(m):
    # Glühender Strang fließt im Bogen aus der Kokille in die Waagerechte
    m.q((0, 0, 0), (16, 2, 16), 'farbe')
    m.q((1.2, 2, 13), (3.2, 17.5, 14.8), 'stahl'); m.q((8, 2, 13), (10, 17.5, 14.8), 'stahl'); m.q((0, 17.5, 4), (10.5, 19, 15), 'gitter')
    m.q((.5, 21, 4.5), (10, 26, 12.5), 'farbe', o='flach:#3b4048'); m.q((1.5, 26, 5.5), (9, 26.2, 11.5), 'glut', nur='o'); m.q((2.6, 19, 6), (7.4, 21, 11), 'stahl'); m.q((2.4, 14.5, 5.8), (7.6, 17.5, 11.2), 'kupfer')
    m.q((3.6, 9.4, 7), (6.4, 14.5, 10), 'glut'); m.q((4, 6.8, 7.02), (6.8, 11, 9.98), 'glut', dreh=('z', 22.5, (5.4, 9, 8.5))); m.q((5.2, 4.4, 7.04), (8, 9, 9.96), 'glut', dreh=('z', 45, (6.6, 6.4, 8.5))); m.q((7.4, 3.6, 7), (16, 6, 10), 'glut')
    for x in (9.2, 12.4): m.q((x, 2, 5.4), (x + 2.4, 5, 6.4), 'stahl'); m.q((x, 2, 10.6), (x + 2.4, 5, 11.6), 'stahl')
    m.pult(1, 2, 0, w=6, h=2, tiefe=2.8, schirm='kurve'); m.q((11, 2, 1), (15, 5, 4), 'blech', o='tasten')
    for n, x in (('a', 10.4), ('b', 13.6)):
        t = m.teil('rolle_' + n, 'drehen', 'z', (x, 7.1, 8.5), tempo=-90, item=True); t.walze('z', (x, 7.1), 5.2, 11.8, 2.2, 'laengs:#9aa3ad')
