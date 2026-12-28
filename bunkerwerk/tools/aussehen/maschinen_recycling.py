"""Halle 7, recycling: Trichter, Bänder, Ballen, Wasserwendel."""


def schredder(m):
    # Hoher Stufentrichter voller Schrott, Messerrotor hinter offenem Maul
    m.q((0, 0, 0), (16, 3, 16), 'farbe'); m.q((2, 3, 4), (4, 14, 15), 'farbe'); m.q((12, 3, 4), (14, 14, 15), 'farbe'); m.q((4, 3, 12), (12, 14, 15), 'stahl'); m.q((4, 12.4, 4), (12, 14, 12), 'stahl')
    m.q((3, 14, 5), (13, 17, 14), 'farbe'); m.q((1.6, 17, 3.6), (14.4, 20, 15.4), 'farbe'); m.q((.2, 20, 2.2), (15.8, 23, 16), 'farbe', n='warn', o='brocken:#9aa3ad,#c06a3c,#3a9a90')
    m.q((3, 23, 5), (7, 26, 9), 'glatt:#c06a3c', dreh=('y', 22.5, (5, 23, 7))); m.q((8.6, 23, 8), (13, 25, 13), 'platine', dreh=('y', -22.5, (11, 23, 10))); m.q((9.6, 23, 3.4), (10.6, 27.6, 4.4), 'glatt:#b9c2cc', dreh=('z', 22.5, (10, 23, 4)))
    m.q((4.4, 3, 1), (11.6, 4.4, 12), 'blech', o='brocken:#9aa3ad,#c06a3c,#3a9a90'); m.pult(11, 3, .6, w=4.8, h=2, tiefe=2.4, schirm='balken'); m.q((14, 5, 7), (15.6, 12, 12.6), 'glatt:#4a4d55', e='ventilator')
    t = m.teil('rotor', 'drehen', 'x', (8, 8.4, 8), tempo=300); c = (8.4, 8); t.walze('x', c, 4, 12, 4, 'stahl')
    for x in (4.4, 7, 9.6): t.stern('x', c, x, x + 1.4, 7.6, 'glatt:#d6dbe0', dicke=1.8)


def sortierer(m):
    # Band unter dem Leuchtbogen, Schieber, drei farbige Fächer
    m.q((0, 0, 0), (16, 2, 16), 'farbe'); m.q((0, 2, 8), (16, 7, 9), 'stahl'); m.q((0, 2, 13), (16, 7, 14), 'stahl'); m.q((0, 7, 7.6), (16, 9, 14.4), 'stahl', o='band')
    for x, f in ((.4, '#c8322a'), (5.7, '#e0ac1c'), (11, '#2f80c8')): m.q((x, 2, 3.4), (x + 4.6, 6.4, 7.6), 'glatt:' + f, o='brocken:' + f + ',#9aa3ad,#5c6068')
    for x, f in ((2, '#c06a3c'), (7, '#b9c2cc'), (13, '#58b8a8')): m.q((x, 9, 10), (x + 2, 11, 12), 'glatt:' + f)
    m.q((3.6, 9, 6.6), (6, 18, 8), 'farbe'); m.q((3.6, 9, 14), (6, 18, 15.4), 'farbe'); m.q((3.2, 18, 6), (6.4, 21, 16), 'farbe', u='licht:#5cf0d8', w='lauflicht'); m.q((4.6, 9, 8), (4.7, 18, 14), 'laser', nur='we', nur_an=True)
    m.q((8, 2, 14.4), (15, 13, 16), 'stahl', n='stahl'); m.tafel(4.6, 3, 3.4, w=6, h=3, schirm='punkte')
    m.q((4.2, 2, 1.6), (11, 2.8, 3.4), 'blech')
    for i, x in enumerate((8.4, 12)): t = m.teil('schieber_' + str(i), 'heben', 'z', (x, 10, 13), tempo=24, weg=-3, phase=i / 2); t.q((x, 9.2, 13), (x + 2.6, 11.4, 13.8), 'warn'); t.q((x + .9, 9.8, 13.8), (x + 1.7, 10.8, 15.4), 'glatt:#d6dbe0')


def entloeter(m):
    # Große Platine schräg eingespannt, Heißluftdüse löst die Bauteile
    m.q((0, 0, 0), (16, 3, 16), 'farbe'); m.q((1, 3, 3), (15, 5, 13), 'stahl', o='lochblech:#4a4d55'); o = (8, 9, 9)
    m.q((2, 4.6, 8.4), (14, 17, 9.4), 'platine:#1a8a50', dreh=('x', 22.5, o)); m.q((1, 5, 8), (2, 16, 9.8), 'blech', dreh=('x', 22.5, o)); m.q((14, 5, 8), (15, 16, 9.8), 'blech', dreh=('x', 22.5, o))
    for x, y, f in ((4, 12.6, '#23252b'), (9, 10.4, '#23252b'), (6, 7.6, '#e0ac1c'), (11, 13.4, '#c3cad2')): m.q((x, y, 7.4), (x + 2.4, y + 2, 8.4), 'glatt:' + f, dreh=('x', 22.5, o))
    m.q((0, 3, 13.4), (3, 24, 16), 'farbe'); m.q((.4, 22, 5), (2.6, 24, 13.4), 'farbe'); m.q((12.6, 3, 13.4), (15.8, 10, 16), 'glatt:#4a4d55', o='ventilator')
    m.q((2.6, 3, .8), (6, 4.6, 2.8), 'blech', o='brocken:#23252b,#e0ac1c,#c3cad2'); m.pult(9, 3, 0, w=6, h=1, tiefe=2.6, schirm='temperatur')
    t = m.teil('duese', 'heben', 'x', (3, 20, 6), tempo=14, weg=8); t.q((1.8, 20, 4.6), (4.8, 24.6, 7.6), 'stahl'); t.q((2.3, 16.4, 5.1), (4.3, 20, 7.1), 'messing'); t.q((2.7, 15.6, 5.5), (3.9, 16.4, 6.7), 'licht:#ff8a2a')
    m.q((2.6, 22.4, 5.6), (15.4, 23.4, 6.6), 'glatt:#b9c2cc'); m.q((14.4, 17, 5.4), (15.6, 24, 7), 'farbe'); m.q((14.4, 5, 5.4), (15.6, 17, 7), 'farbe')


def ballenpresse(m):
    # Offene Kammer, liegender Kolben, verschnürter Ballen
    m.q((0, 0, 0), (16, 3, 16), 'farbe'); m.q((6, 3, 3), (16, 5, 14), 'stahl'); m.q((6, 5, 12.8), (16, 15, 14), 'farbe'); m.q((14.8, 5, 3), (16, 15, 12.8), 'farbe', n='warn'); m.q((6, 15, 3), (16, 17, 14), 'farbe', o='gitter')
    m.q((9.6, 5, 4), (14.6, 13, 12.4), 'ballen'); 
    for z in (5.4, 10): m.q((9.4, 4.9, z), (14.7, 13.3, z + 1), 'glatt:#e0ac1c')
    m.q((0, 3, 5), (1.4, 14, 12), 'farbe'); m.walze('x', (9, 8.4), 1.4, 5.4, 6.4, 'laengs:#4a4d55'); m.q((1.4, 3, 6), (5.2, 6, 11), 'stahl'); m.q((2, 12, 7.6), (3.2, 18, 8.8), 'glatt:#c8322a'); m.q((2, 18, 7.6), (7, 19.2, 8.8), 'glatt:#c8322a'); m.q((6.2, 17, 7.4), (7.6, 19.4, 9), 'glatt:#c8322a')
    m.pult(.4, 3, .6, w=5.4, h=2, tiefe=2.8, schirm='balken'); m.q((8, 3, .4), (11.6, 5.4, 2.6), 'ballen'); m.q((12.2, 3, .4), (15.4, 5, 2.6), 'ballen')
    t = m.teil('kolben', 'heben', 'x', (7, 9, 8.4), tempo=16, weg=1.6); t.q((6.4, 5.1, 4), (7.8, 14, 12.6), 'blech', e='warn'); t.walze('x', (9, 8.4), 3, 6.4, 3, 'glatt:#d6dbe0')


def metallfilter(m):
    # Scheibenfilter: Siebscheiben drehen sich durch trübe Brühe
    m.q((0, 0, 0), (16, 2, 16), 'farbe'); m.q((0, 2, 3), (16, 8, 4.4), 'farbe'); m.q((0, 2, 14.4), (16, 8, 15.6), 'farbe'); m.q((0, 2, 4.4), (1.4, 8, 14.4), 'farbe'); m.q((14.6, 2, 4.4), (16, 8, 14.4), 'farbe')
    m.q((1.4, 2, 4.4), (14.6, 7, 14.4), 'fluessig:#6a7a5a', nur='o'); m.q((0, 8, 7.6), (1.4, 14.6, 11.2), 'stahl'); m.q((14.6, 8, 7.6), (16, 14.6, 11.2), 'stahl')
    m.q((1.4, 16, 14), (14.6, 21, 15.4), 'stahl'); m.q((0, 8, 14.4), (1.4, 21, 15.6), 'stahl'); m.q((14.6, 8, 14.4), (16, 21, 15.6), 'stahl'); m.q((1, 21, 12), (15, 22.4, 15.8), 'laengs:#3a7fc8')
    for x in (4.2, 7.6, 11): m.q((x, 19, 11), (x + .9, 21, 13), 'glatt:#3a7fc8')
    m.q((1, 4.6, .8), (6.6, 6.4, 3), 'blech', o='brocken:#c9ced4,#e0ac1c,#c06a3c'); m.q((1.6, 2, 1), (6, 4.6, 3), 'stahl'); m.pult(9, 2, .2, w=6, h=2, tiefe=2.6, schirm='kurve')
    t = m.teil('scheiben', 'drehen', 'x', (8, 12, 9.4), tempo=45); c = (12, 9.4); t.walze('x', c, 1.2, 14.8, 2.4, 'blech')
    for x in (2.8, 6.2, 9.6, 12.6): t.walze('x', c, x, x + .9, 11.4, 'glatt:#2aa89a', kappe='sieb')


def aschewaescher(m):
    # Wasserwendel: eine Rinne windet sich um den Mast nach unten
    m.q((0, 0, 0), (16, 2, 16), 'farbe'); m.walze('y', (8, 8.6), 2, 27, 2.6, 'ringe:#9aa3ad,4'); m.q((4.6, 25.4, 5.4), (11.4, 28, 11.8), 'farbe', o='brocken:#6a6a6e,#85868c,#4c4e54')
    for i in range(16):       # 2 Umläufe
        y = 23.4 - i * 1.3
        if i % 2 == 0:
            q = {0: (9, 5.6, 15.4, 11.6), 2: (5, 9.6, 11, 16), 4: (.6, 5.6, 7, 11.6), 6: (5, 1.2, 11, 7.6)}[i % 8]; d = None
        else:
            q = {1: (9, 5.6, 15.3, 11.6), 3: (5, 9.6, 11, 15.9), 5: (.7, 5.6, 7, 11.6), 7: (5, 1.3, 11, 7.6)}[i % 8]; d = ('y', -45, (8, y, 8.6))
        m.q((q[0], y, q[1]), (q[2], y + 1.9, q[3]), 'glatt:#1f8f84', o='rinne', dreh=d)
    m.pult(10, 2, 0, w=6, h=1.4, tiefe=2.4, schirm='kreis') ; m.q((.6, 2, 10), (4.4, 4.6, 15.4), 'blech', o='fluessig:#58c8e8'); m.q((11.6, 2, 11), (15.6, 4.4, 15.4), 'blech', o='brocken:#c9ced4,#e0ac1c,#85868c'); m.q((.6, 2, .6), (3.6, 4, 3.6), 'blech', o='brocken:#6a6a6e,#85868c,#4c4e54')


def batterieoeffner(m):
    # Riesenbatterie in der Klemme, Greifer zieht den Deckel ab
    m.q((0, 0, 0), (16, 3, 16), 'farbe'); m.walze('y', (8, 8.6), 3, 4.6, 10.6, 'stahl'); m.walze('y', (8, 8.6), 4.6, 12.6, 8.2, 'glatt:#23252b'); m.walze('y', (8, 8.6), 12.6, 15.6, 8.2, 'glatt:#d07a3a', kappe='fluessig:#a8f04a')
    m.q((7.4, 6, 4.2), (8.6, 10, 4.45), 'flach:#ffffff'); m.q((6, 7.4, 4.3), (10, 8.6, 4.4), 'flach:#ffffff')
    for x in (.6, 12.4): m.q((x, 3, 6.6), (x + 3, 9, 10.6), 'farbe')
    m.q((3.4, 9.6, 7), (4.2, 11, 10.2), 'gummi') ; m.q((6, 3, 13.6), (10, 26, 16), 'farbe'); m.q((6.4, 24, 5.4), (9.6, 26.6, 13.6), 'farbe', n='warn'); m.q((3, 24.4, 7), (13, 26, 10.4), 'stahl')
    m.pult(9.8, 3, 0, w=6, h=1.4, tiefe=2.6, schirm='balken'); m.q((.6, 3, .8), (4, 7, 3.4), 'glatt:#c8322a', o='flach:#23252b'); m.q((1.6, 7, 1.4), (3, 8, 2.8), 'messing')
    t = m.teil('greifer', 'heben', 'y', (8, 18, 8.6), tempo=12, weg=4); t.walze('y', (8, 8.6), 15.8, 17.4, 8.4, 'glatt:#d07a3a', kappe='kappe:#d07a3a,#9aa3ad'); t.walze('y', (8, 8.6), 17.4, 18.6, 2.8, 'glatt:#d6dbe0'); t.q((3, 19.4, 7.6), (13, 20.8, 9.6), 'stahl'); t.q((3, 15.4, 7.6), (3.9, 19.4, 9.6), 'blech'); t.q((12.1, 15.4, 7.6), (13, 19.4, 9.6), 'blech'); t.q((7.3, 20.8, 7.9), (8.7, 24.2, 9.3), 'glatt:#d6dbe0')
    t.q((7, 18.6, 7.6), (9, 19.4, 9.6), 'stahl')


def restofen(m):
    # Bauchiger Kanonenofen mit langem Rohr, Gluttür und Müllhaufen
    m.q((0, 0, 0), (16, 2, 16), 'farbe')
    for x, z in ((3, 5), (11, 5), (3, 12), (11, 12)): m.q((x, 2, z), (x + 1.6, 4, z + 1.6), 'stahl')
    m.walze('y', (8, 9.6), 4, 6, 9, 'stahl'); m.walze('y', (8, 9.6), 6, 13, 11.8, 'glatt:#454a54'); m.walze('y', (8, 9.6), 8.6, 9.8, 12.4, 'farbe'); m.walze('y', (8, 9.6), 13, 15.4, 8.6, 'farbe', kappe='kappe:#14716a')
    m.q((4.8, 6, 2.8), (11.2, 12.4, 3.9), 'stahl', n='roste'); m.q((11.2, 8.4, 2.4), (12.2, 9.8, 3.8), 'messing'); m.q((5.6, 4, 2.4), (10.4, 5.4, 5.4), 'stahl', o='glut')
    m.walze('y', (8, 11.4), 15.4, 26, 3.4, 'ringe:#4a4f59,4', kappe='glut'); m.walze('y', (8, 11.4), 26, 27, 5, 'farbe', kappe='kappe:#14716a,#1b1d22')
    m.pult(.2, 2, .4, w=4.8, h=2, tiefe=2.4, schirm='temperatur'); m.q((11.6, 2, .6), (15.6, 4.4, 4.6), 'brocken:#8a6a4a,#5c8a86,#9aa3ad'); m.q((12.6, 4.4, 1.4), (15, 6, 3.6), 'brocken:#8a6a4a,#5c8a86,#9aa3ad')
    r = m.teil('rauch', 'heben', 'y', (8, 27, 11.4), tempo=20, weg=.9, item=False); r.q((6.6, 27.05, 10), (9.4, 27.3, 12.8), 'roste', nur='o')
