"""Halle 6, baustoffe: Trommel, Pressen, Säge, Farben, Webstuhl."""


def betonmischer(m):
    # Bauchige Trommel mit offenem Maul nach vorn, Beton läuft heraus
    m.q((0, 0, 0), (16, 2, 16), 'farbe'); m.q((.5, 2, 6), (2.5, 13, 12), 'farbe'); m.q((13.5, 2, 6), (15.5, 13, 12), 'farbe'); m.q((2.5, 2, 12.5), (13.5, 9, 15.8), 'stahl', o='lueftung')
    m.q((5.4, 2, 0), (10.6, 4, 4.4), 'blech', o='beton:#8d8f92', n='beton:#8d8f92')
    m.q((6.6, 19.4, 9), (9.4, 22, 13), 'stahl'); m.q((4, 22, 7), (12, 24, 15), 'farbe', o='brocken:#c8b48a,#8d8f92,#b0b2b6'); m.q((6, 9, 13), (10, 19.6, 15.6), 'stahl')
    m.pult(.4, 2, .4, w=4.6, h=2, tiefe=2.6, schirm='kreis'); m.q((11.4, 2, 1), (15.4, 4.6, 4.6), 'stoff:#d8d0c0,#b8b0a0')
    t = m.teil('trommel', 'drehen', 'z', (8, 12, 7), tempo=100); c = (8, 12)
    t.walze('z', c, 1.4, 3.2, 8.4, 'glatt:#f0b818', kappe='kappe:#c98a14,#2a2826'); t.walze('z', c, 3.2, 5.6, 11, 'farbe'); t.walze('z', c, 5.6, 10, 13.4, 'laengs:#c9ced4'); t.walze('z', c, 10, 12.4, 10, 'farbe')
    t.stern('z', c, 1.2, 1.6, 5.6, 'beton:#8d8f92', dicke=.8)


def ziegelpresse(m):
    # Vier Säulen, Pressstempel, daneben ein Stapel fertiger Ziegel
    m.q((0, 0, 0), (16, 3, 16), 'farbe'); m.q((0, 3, 4), (10, 7, 14), 'stahl'); m.q((1.4, 7, 5.4), (8.6, 8.4, 12.6), 'ziegel:#c05a3a')
    for x in (0, 8.4):
        for z in (4, 12.4): m.q((x, 7, z), (x + 1.6, 22, z + 1.6), 'glatt:#b9c2cc')
    m.q((0, 22, 3.4), (10, 25, 14.6), 'farbe', n='warn'); m.walze('y', (5, 9), 25, 27.6, 5, 'stahl')
    for i, y in enumerate((3, 5.4, 7.8, 10.2)):
        if i % 2: m.q((10.8, y, 7), (13, y + 2.2, 13), 'glatt:#c05a3a'); m.q((13.4, y, 7), (15.6, y + 2.2, 13), 'glatt:#b04e32')
        else: m.q((10.6, y, 7), (15.8, y + 2.2, 9.6), 'glatt:#b04e32'); m.q((10.6, y, 10.2), (15.8, y + 2.2, 12.8), 'glatt:#c86848')
    m.pult(9.8, 3, .4, w=5.6, h=1.6, tiefe=2.6, schirm='balken'); m.q((1, 3, 1), (7, 4, 4), 'blech', o='ziegel:#c05a3a')
    t = m.teil('stempel', 'heben', 'y', (5, 15, 9), tempo=26, weg=-4.4); t.q((1.8, 13, 5.8), (8.2, 16, 12.2), 'farbe', u='blech'); t.walze('y', (5, 9), 16, 24, 3, 'glatt:#d6dbe0')


def glasblaeser(m):
    # Kuppelofen, Glasmacherpfeife mit glühender Kugel, Flaschen im Regal
    m.q((0, 0, 0), (16, 3, 16), 'farbe'); m.walze('y', (8, 11), 3, 11, 9.8, 'ziegel:#b8644a'); m.walze('y', (8, 11), 11, 14, 7.4, 'ziegel:#a05440'); m.walze('y', (8, 11), 14, 21, 3.4, 'ziegel:#8a4a3a', kappe='kappe:#8a4a3a,#1b1d22')
    m.q((5.8, 5, 5.6), (10.2, 10, 6.4), 'stahl', n='glut')
    m.q((.4, 3, 1.4), (1.8, 8, 4), 'stahl'); m.q((.2, 8, 1.2), (2, 8.8, 4.2), 'stahl'); m.q((6, 3, 1.4), (7.4, 8, 4), 'stahl') 
    m.q((12.8, 3, 8), (16, 4, 15.8), 'holz'); m.q((12.8, 9.9, 8), (15.9, 10.9, 15.7), 'holz'); m.q((13, 4, 15), (16, 18, 15.8), 'holz')
    for z, f, y in ((9, '#4ac0e0', 4), (12.4, '#e8c040', 4), (9, '#58d078', 11), (12.4, '#d86ab0', 11)): m.q((13.3, y, z), (15.5, y + 3.4, z + 2.2), 'glatt:' + f); m.q((13.9, y + 3.4, z + .6), (14.9, y + 5, z + 1.6), 'glatt:' + f)
    m.tafel(9.4, 4, .9, w=5, h=4, schirm='temperatur'); m.q((9.4, 3, .9), (14.4, 5, 3), 'stahl')
    t = m.teil('pfeife', 'drehen', 'x', (6, 9.4, 2.7), tempo=120); c = (9.4, 2.7); t.walze('x', c, .1, 8, .9, 'glatt:#d6dbe0'); t.walze('x', c, 8, 9, 2.6, 'glut'); t.walze('x', c, 9, 12, 4.8, 'glut'); t.walze('x', c, 12, 13, 3, 'glut')


def steinsaege(m):
    # Riesiges Sägeblatt schneidet einen Steinblock
    m.q((0, 0, 0), (16, 3, 16), 'farbe'); m.q((0, 3, 12), (4, 20, 16), 'farbe'); m.q((0, 14, 6), (4, 18, 12), 'farbe'); m.q((0, 20, 12.4), (3.6, 22, 15.6), 'stahl')
    m.q((1, 3, 3), (4, 5, 11), 'stahl'); m.q((11, 3, 3), (14, 5, 11), 'stahl'); m.q((5, 3, 2), (10.4, 3.2, 14), 'fluessig:#5ab0d8', nur='o')
    m.q((6.6, 21.6, 7), (9, 24.6, 14), 'farbe', n='warn'); m.q((3.6, 17, 13), (9, 21.6, 15), 'farbe') ; m.q((3, 18, 9), (3.8, 24.4, 10), 'glatt:#3a7fc8'); m.q((2.9, 24.4, 8.9), (7, 25.4, 10.1), 'glatt:#3a7fc8')
    m.pult(9.8, 3, 0, w=6, h=1.4, tiefe=2.5, schirm='kurve')
    t = m.teil('blatt', 'drehen', 'x', (7.8, 15, 9), tempo=500); t.stern('x', (15, 9), 7.4, 8.2, 14.4, 'glatt:#d8b45a', dicke=3.4); t.walze('x', (15, 9), 7.2, 8.4, 12.4, 'glatt:#c3cad2', kappe='kappe:#c3cad2,#e0ac1c'); t.walze('x', (15, 9), 3.9, 10, 3, 'stahl')
    t = m.teil('tisch', 'heben', 'z', (8, 6, 7), tempo=8, weg=2); t.q((1, 5, 2.6), (7, 6.4, 12), 'blech'); t.q((8.6, 5, 2.6), (15, 6.4, 12), 'blech'); t.q((2, 6.4, 4), (7.1, 11, 10), 'beton:#9a948a'); t.q((8.5, 6.4, 4), (14, 11, 10), 'beton:#9a948a')


def fliesenpresse(m):
    # Flacher Tisch voller Fliesen, eine Walze fährt darüber
    m.q((0, 0, 0), (16, 4, 16), 'farbe'); m.q((1, 4, 2.6), (15, 7, 15.4), 'stahl')
    fl = ('#e8e2d2', '#3a80b8', '#d88a3a')
    for i in range(3):
        for k in range(3): m.q((2.2 + i * 4, 7, 3.4 + k * 4), (5.8 + i * 4, 7.8, 7 + k * 4), 'fliese:' + fl[(i + k) % 3])
    for x in (0, 14.8): m.q((x, 7, 2.6), (x + 1.2, 8.6, 15.4), 'glatt:#b9c2cc')
    m.pult(5, 4, 0, w=6, h=1, tiefe=2.4, schirm='punkte'); m.q((1, 4, .6), (4, 6, 2.4), 'tasten'); m.q((12, 4, .6), (15, 6.4, 2.4), 'fliese:#3a80b8')
    b = m.teil('bruecke', 'heben', 'z', (8, 12, 12), tempo=10, weg=-6); b.q((0, 8.6, 11), (1.2, 16, 14), 'farbe'); b.q((14.8, 8.6, 11), (16, 16, 14), 'farbe'); b.q((0, 16, 10.4), (16, 18.4, 14.6), 'farbe', n='warn'); b.walze('x', (10.4, 12.5), 1.3, 14.7, 4.8, 'laengs:#d6dbe0'); b.q((5, 18.4, 11), (11, 20, 14), 'stahl')


def faerbebad(m):
    # Drei Farbwannen, darüber hängen gefärbte Tuchbahnen
    m.q((0, 0, 0), (16, 3, 16), 'farbe')
    fs = ('#e0364a', '#f0c020', '#2f80e0'); m.q((0, 3, 4), (16, 8, 5), 'holz'); m.q((0, 3, 14.6), (16, 8, 15.6), 'holz')
    for i, x in enumerate((0, 5, 10, 15)): m.q((x, 3, 5), (x + 1, 8.6, 14.6), 'holz')
    for i, f in enumerate(fs): m.q((1 + 5 * i, 3, 5), (5 + 5 * i, 7, 14.6), 'fluessig:' + f, nur='o')
    m.q((0, 3, 15.6), (1.4, 24, 16), 'stahl'); m.q((14.6, 3, 15.6), (16, 24, 16), 'stahl')
    m.q((0, 22, 9), (1, 24, 15.6), 'stahl'); m.q((15, 22, 9), (16, 24, 15.6), 'stahl'); m.walze('x', (23, 9.6), 0.1, 15.9, 2.2, 'glatt:#c3cad2')
    m.pult(5, 3, .6, w=6, h=1, tiefe=2.6, schirm='balken'); m.q((12, 3, .8), (15, 6, 3.4), 'glatt:#e8e0d0', o='flach:#e0364a')
    for i, f in enumerate(fs): t = m.teil('tuch_' + str(i), 'heben', 'y', (3 + 5 * i, 16, 9.6), tempo=9, weg=-2.6, phase=i / 3); t.q((1.5 + 5 * i, 9.8, 8.2), (4.5 + 5 * i, 24.4, 8.5), 'tuch:' + f); t.q((1.5 + 5 * i, 12.6, 10.8), (4.5 + 5 * i, 24.4, 11.1), 'tuch:' + f); t.q((1.5 + 5 * i, 24.4, 8.2), (4.5 + 5 * i, 24.7, 11.1), 'glatt:' + f)


def spritzguss(m):
    # Liegende Schnecke mit Trichter, Form öffnet und schließt
    m.q((0, 0, 0), (16, 3, 16), 'farbe'); m.q((0, 3, 5), (16, 6, 13), 'stahl')
    m.walze('x', (9.4, 9), 8.4, 15.6, 4.6, 'spule:#d08a4a,1'); m.q((13.8, 6, 6), (16, 13, 12), 'farbe'); m.q((9.6, 6, 7), (11, 7.4, 11), 'stahl')
    m.q((11, 11.6, 7.8), (13.2, 14, 10.2), 'stahl'); m.q((10, 14, 6.8), (14, 16.4, 11.2), 'farbe'); m.q((9, 16.4, 5.8), (15, 19, 12.2), 'farbe', o='brocken:#e8452c,#3aa0f0,#f0c020')
    m.q((6, 6, 5), (8.4, 14, 13), 'glatt:#9aa3ad'); m.q((0, 6, 5), (1.6, 14, 13), 'farbe')
    for y, z in ((7, 5.6), (12.4, 11.6)): m.q((1.6, y, z), (6, y + .9, z + .9), 'glatt:#d6dbe0')
    m.q((2, 3, 1), (8, 5, 4.6), 'blech', o='flach:#3b4048')
    for i, f in enumerate(('#e8452c', '#3aa0f0', '#f0c020')): m.q((2.6 + i * 1.8, 5, 2), (4 + i * 1.8, 6.4, 3.6), 'glatt:' + f)
    m.pult(9.4, 3, .6, w=6, h=2, tiefe=2.8, schirm='temperatur')
    t = m.teil('form', 'heben', 'x', (4, 10, 9), tempo=20, weg=-1.8); t.q((3.7, 6.1, 5.3), (5.9, 13.7, 12.7), 'blech', e='licht:#ff9a4a'); t.walze('x', (10, 9), 1.7, 3.7, 3.4, 'glatt:#d6dbe0')


def webmaschine(m):
    # Webstuhl: Kettfäden, Tuch mit Muster, fliegendes Schiffchen
    m.q((0, 0, 0), (16, 2, 16), 'farbe')
    for x in (0, 14.4): m.q((x, 2, 3), (x + 1.6, 10, 5), 'holz'); m.q((x, 2, 13), (x + 1.6, 24, 15), 'holz'); m.q((x, 10, 3), (x + 1.6, 12, 13), 'holz')
    m.q((0, 24, 12), (16, 26, 16), 'farbe'); m.walze('x', (6, 4.6), 1.7, 14.3, 5, 'stoff:#e8dcc0,#a04a34'); m.walze('x', (21, 14), 1.7, 14.3, 4, 'faeden_rolle')
    m.q((2, 10.6, 4.2), (14, 11, 8.4), 'stoff:#e8dcc0,#a04a34'); m.q((2, 8, 2), (14, 11, 2.3), 'stoff:#e8dcc0,#a04a34') 
    m.q((2, 11, 8.4), (14, 11.2, 13.4), 'faeden', nur='ou'); m.q((2, 11, 13.2), (14, 20, 13.3), 'faeden', nur='ns')
    m.tafel(5, 3.4, 1.4, w=6, h=3.2, schirm='punkte'); m.q((5, 2, 1.4), (11, 6.6, 2), 'stahl')
    t = m.teil('schaft', 'heben', 'y', (8, 12, 10), tempo=60, weg=2); t.q((1.7, 15, 9.6), (14.3, 16.4, 10.4), 'holz'); t.q((1.7, 8, 9.6), (14.3, 9, 10.4), 'holz'); t.q((2, 9, 10), (14, 15, 10), 'faeden:#c3cad2', nur='ns')
    t = m.teil('schiffchen', 'heben', 'x', (8, 11.8, 7.4), tempo=60, weg=8); t.q((2.2, 11.1, 6.8), (6, 12.4, 8.2), 'glatt:#c8322a', o='spule:#e8dcc0')
