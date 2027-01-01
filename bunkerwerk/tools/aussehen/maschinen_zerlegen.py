"""Halle 1, zerlegen: grobe Kraft. Walzen, Trommeln, Hämmer, Becken."""


def brecher(m):
    # Zwei gegenläufige Zahnwalzen im offenen Maul
    m.q((0, 0, 0), (16, 3, 16), 'farbe')
    m.q((2, 3, 3), (14, 10, 15), 'stahl')
    m.q((1, 10, 1), (15, 13, 16), 'farbe', o='flach:#1b1d22')
    m.q((0, 8, 1.5), (2, 21, 15.5), 'farbe', e='stahl')
    m.q((14, 8, 1.5), (16, 21, 15.5), 'farbe', w='stahl')
    m.q((2, 19, 14), (14, 25, 15.5), 'stahl')                      # Rückwand, dahinter die Schütte
    m.q((0, 21, 1), (2, 23, 16), 'warn'); m.q((14, 21, 1), (16, 23, 16), 'warn')
    m.q((9, 4, .5), (13.5, 8, 3), 'flach:#15171b', o='stahl', w='stahl', e='stahl')
    m.q((8.5, 3, .3), (14, 4, 3), 'brocken')
    m.pult(2, 3, 0, w=5, h=2, tiefe=2.9, schirm='balken')
    for n, z, t in (('vorn', 4.7, 160), ('hinten', 11.3, -160)):
        w = m.teil('walze_' + n, 'drehen', 'x', (8, 16, z), tempo=t)
        w.walze('x', (16, z), 2.1, 13.9, 5, 'zahn', kappe='kappe:#9aa3ad')
        for x in (3, 6.2, 9.4, 12.2): w.stern('x', (16, z), x, x + 1, 6.8, 'glatt:#c3cad2', dicke=1.4) if x in (3, 9.4) else None


def muehle(m):
    # Liegende Kugelmühle, dreht sich ganz
    m.q((0, 0, 0), (16, 2, 16), 'farbe')
    for x in (1, 12.5):
        m.q((x, 2, 3), (x + 2.5, 6, 13), 'stahl'); m.q((x + .3, 6, 2), (x + 2.2, 9, 4), 'farbe'); m.q((x + .3, 6, 12), (x + 2.2, 9, 14), 'farbe')
    m.pult(5, 2, 0, w=6, h=2, tiefe=2.5, schirm='kreis')
    m.q((0, 10.5, 6.5), (1, 14, 9.5), 'stahl'); m.q((0, 14, 5), (2, 20, 11), 'farbe', o='flach:#1b1d22'); m.q((0, 20, 4), (3, 22, 12), 'warn', o='brocken')
    t = m.teil('trommel', 'drehen', 'x', (8, 12.5, 8), tempo=70)
    t.walze('x', (12.5, 8), 2.5, 15, 12, 'laengs:#9aa3ad')
    t.walze('x', (12.5, 8), 5, 6.5, 13.4, 'farbe'); t.walze('x', (12.5, 8), 11, 12.5, 13.4, 'farbe')
    t.stern('x', (12.5, 8), 8.2, 9.4, 14.8, 'glatt:#3b4048', dicke=2)
    t.walze('x', (12.5, 8), 15, 15.8, 6, 'stahl')


def magnetabscheider(m):
    # Hufeisenmagnet hebt Eisen vom Band
    m.q((0, 0, 0), (16, 2, 16), 'farbe')
    m.q((1, 2, 4), (4, 5, 13), 'stahl'); m.q((12, 2, 4), (15, 5, 13), 'stahl')
    m.q((0, 5, 4), (16, 7, 13), 'stahl', o='band')
    m.walze('z', (1.4, 6), 3.6, 4, 2.2, 'blech'); m.walze('z', (14.6, 6), 3.6, 4, 2.2, 'blech')
    for x, y, z, f in ((2, 7, 7, '#c06a3c'), (6.5, 7, 9, '#8b8e94'), (12, 7, 6, '#c06a3c')): m.q((x, y, z), (x + 2, y + 1.5, z + 2), 'glatt:' + f)
    m.q((0, 2, 14), (2.5, 26, 16), 'farbe'); m.q((13.5, 2, 14), (16, 26, 16), 'farbe')
    m.q((0, 26, 7), (16, 28, 16), 'farbe', n='warn')
    m.pult(5, 2, 0, w=6, h=1.5, tiefe=2.5, schirm='kurve')
    t = m.teil('magnet', 'heben', 'y', (8, 18, 8.5), tempo=30, weg=-3)
    t.q((7.2, 23, 7.7), (8.8, 28, 9.3), 'blech')
    t.q((3, 20, 6.1), (13, 23, 10.9), 'lack:#c8322a')
    t.q((2, 15, 6), (5.5, 21, 11), 'lack:#c8322a'); t.q((10.5, 15, 6), (14, 21, 11), 'lack:#c8322a')
    t.q((2, 12.5, 6), (5.5, 15, 11), 'glatt:#d6dbe0', u='licht:#8fd0ff'); t.q((10.5, 12.5, 6), (14, 15, 11), 'glatt:#d6dbe0', u='licht:#8fd0ff')
    t.q((3, 11.6, 7.5), (4.6, 12.5, 9), 'glatt:#8b8e94'); t.q((11.6, 11.4, 8), (13, 12.5, 10), 'glatt:#8b8e94')


def saeurebad(m):
    # Offenes Becken mit gelbgrüner Säure, ein Korb taucht ein
    m.q((0, 0, 0), (16, 2, 16), 'farbe')
    m.q((1, 2, 3), (15, 10, 4.5), 'farbe'); m.q((1, 2, 12.5), (15, 10, 14), 'farbe')
    m.q((1, 2, 4.5), (2.5, 10, 12.5), 'farbe'); m.q((13.5, 2, 4.5), (15, 10, 12.5), 'farbe')
    m.q((2.5, 2, 4.5), (13.5, 9, 12.5), 'fluessig:#c6e02a', nur='o')
    m.q((.5, 10, 2.5), (15.5, 11, 4.5), 'warn'); m.q((.5, 10, 12.5), (15.5, 11, 14.5), 'warn')
    m.q((.5, 10, 4.5), (2.5, 11, 12.5), 'glatt:#f0b818'); m.q((13.5, 10, 4.5), (15.5, 11, 12.5), 'glatt:#f0b818')
    m.q((6.8, 2, 14.5), (9.2, 24, 16), 'stahl'); m.q((7, 22, 6.5), (9, 24, 14.5), 'farbe')
    m.walze('y', (2.6, 15), 2, 15, 2, 'kupfer'); m.q((1.7, 13, 11.5), (3.5, 14.8, 15), 'kupfer')
    m.q((2, 3.5, 2.6), (7, 8.5, 3), 'zeiger')
    m.tafel(9, 4, 3, w=5, h=5, schirm='temperatur')
    t = m.teil('korb', 'heben', 'y', (8, 12, 8.5), tempo=12, weg=-5)
    t.q((7.6, 17, 8.1), (8.4, 22, 8.9), 'glatt:#c3cad2')
    t.q((4.5, 16, 6), (11.5, 17, 11), 'blech')
    t.q((4.5, 11, 6), (11.5, 16, 11), 'gitter:#9aa3ad', u='blech'); t.q((5, 11.2, 6.5), (11, 14, 10.5), 'brocken')


def zentrifuge(m):
    # Hochkant drehende Trommel in drei Ringen
    m.q((0, 0, 0), (16, 3, 16), 'farbe')
    m.walze('y', (8, 9), 3, 6, 11, 'stahl')
    for x, z in ((.5, 1.8), (13.5, 1.8), (.5, 13.5), (13.5, 13.5)): m.q((x, 3, z), (x + 2, 20, z + 2), 'stahl')
    m.q((.5, 20, 1.8), (15.5, 22, 3.8), 'farbe'); m.q((.5, 20, 13.5), (15.5, 22, 15.5), 'farbe')
    m.q((.5, 20, 3.8), (2.5, 22, 13.5), 'farbe'); m.q((13.5, 20, 3.8), (15.5, 22, 13.5), 'farbe')
    m.q((2.5, 20.4, 7.5), (13.5, 21.6, 10), 'stahl'); m.walze('y', (8, 8.75), 21, 25, 5, 'farbe'); m.walze('y', (8, 8.75), 25, 26, 3, 'blech')
    m.pult(5, 3, 0, w=6, h=2, tiefe=2.8, schirm='kreis')
    t = m.teil('trommel', 'drehen', 'y', (8, 13, 8.75), tempo=720)
    t.walze('y', (8, 8.75), 7, 19, 9, 'rippen:#9aa3ad'); t.walze('y', (8, 8.75), 9, 10.2, 9.8, 'farbe'); t.walze('y', (8, 8.75), 16, 17.2, 9.8, 'farbe')
    t.walze('y', (8, 8.75), 6, 20.4, 2.4, 'stahl')
    t.q((6.8, 10.6, 4), (9.2, 15.6, 4.6), 'licht')


def hammerwerk(m):
    # Hoher Bock, der Hammer fällt auf den Amboss
    m.q((0, 0, 0), (16, 3, 16), 'beton', n='farbe', e='farbe', w='farbe', s='farbe')
    m.q((4, 3, 5), (12, 6, 12), 'stahl'); m.q((3, 6, 4), (13, 8.5, 13), 'blech')
    m.q((5.5, 8.5, 6.5), (10.5, 9.5, 10.5), 'glut')
    m.q((0, 3, 6), (3, 24, 12), 'farbe', n='warn'); m.q((13, 3, 6), (16, 24, 12), 'farbe', n='warn')
    m.q((0, 24, 5), (16, 28, 13), 'farbe', n='farbe'); m.q((5, 25, 4.6), (11, 27, 5), 'licht')
    m.q((3, 10, 8), (3.7, 24, 10), 'glatt:#c3cad2', ohne='w'); m.q((12.3, 10, 8), (13, 24, 10), 'glatt:#c3cad2', ohne='e')
    m.pult(9.5, 3, 0, w=6, h=2, tiefe=3, schirm='balken')
    m.q((1, 3, .8), (5, 6, 4), 'blech', o='brocken')
    t = m.teil('hammer', 'heben', 'y', (8, 18, 9), tempo=50, weg=-5.5)
    t.q((4, 15, 5.5), (12, 21, 12.5), 'stahl'); t.q((5, 14.8, 6), (11, 15.4, 12), 'blech', u='blech'); t.q((3.4, 17, 7), (12.6, 19.5, 11), 'farbe')
    t.q((6.7, 21, 7.7), (9.3, 27.8, 10.3), 'glatt:#c3cad2')


def ultraschallbad(m):
    # Flache Wanne, zwei Schallhörner von oben, Wellen im Wasser
    m.q((0, 0, 0), (16, 4, 16), 'farbe')
    m.q((.5, 4, 3), (15.5, 9, 4.5), 'blech'); m.q((.5, 4, 14), (15.5, 9, 15.5), 'blech')
    m.q((.5, 4, 4.5), (2, 9, 14), 'blech'); m.q((14, 4, 4.5), (15.5, 9, 14), 'blech')
    m.q((2, 4, 4.5), (14, 8, 14), 'fluessig:#38b8f0', nur='o')
    m.q((2.8, 5.2, 2.8), (13.2, 7.6, 3), 'lauflicht:#7fe0ff', nur='n')
    m.q((2, 9, 14.4), (4, 19, 15.6), 'stahl'); m.q((12, 9, 14.4), (14, 19, 15.6), 'stahl'); m.q((2, 17, 8), (14, 19.5, 14.4), 'farbe')
    m.pult(9, 4, 0, w=6, h=1, tiefe=2.7, schirm='kurve')
    m.q((1, 4, 1), (7, 5.5, 2.6), 'tasten')
    for n, x in (('links', 4.7), ('rechts', 11.3)):
        t = m.teil('horn_' + n, 'heben', 'y', (x, 13, 9.5), tempo=600, weg=-.5, phase=0 if x < 8 else .5)
        t.walze('y', (x, 10), 13, 17, 4, 'kupfer'); t.walze('y', (x, 10), 12, 13, 5, 'glatt:#ece6d2'); t.walze('y', (x, 10), 8.6, 12, 2.4, 'glatt:#c3cad2')
        w = m.teil('welle_' + n, 'fest', leuchtet=True, drehpunkt=(x, 8, 10))
        w.q((x - 2.2, 8.15, 7.8), (x + 2.2, 8.3, 12.2), 'ring_licht:#c8f6ff', nur='o')


def flotationsbecken(m):
    # Schaum schwimmt auf, ein Schaufelrad zieht ihn in die Rinne
    m.q((0, 0, 0), (16, 2, 16), 'farbe')
    m.q((0, 2, 6), (16, 11, 7), 'farbe', n='scheibe:#3a6a70'); m.q((0, 2, 15), (16, 13, 16), 'farbe')
    m.q((0, 2, 7), (1.2, 13, 15), 'farbe'); m.q((14.8, 2, 7), (16, 13, 15), 'farbe')
    m.q((1.2, 2, 7), (14.8, 10, 15), 'schaum', nur='o')
    m.q((1, 7, 3), (15, 8, 6), 'blech', o='schaum'); m.q((1, 8, 2.5), (15, 9.4, 3.2), 'blech'); m.q((0, 4, 2.5), (1, 9.4, 6), 'blech'); m.q((15, 4, 2.5), (16, 9.4, 6), 'blech')
    m.q((3, 2, 3), (5, 7, 5.5), 'stahl')
    m.q((0, 13, 9), (1.2, 18, 12), 'stahl'); m.q((14.8, 13, 9), (16, 18, 12), 'stahl')
    m.walze('x', (15.5, 10.5), 12.8, 14.8, 3.4, 'kupfer')
    m.tafel(8, 3, 2.5, w=6, h=4, schirm='punkte'); m.q((7.5, 2, 2.5), (14.5, 7, 4), 'stahl')
    t = m.teil('rad', 'drehen', 'x', (7, 15.5, 10.5), tempo=-60)
    t.walze('x', (15.5, 10.5), 1.3, 12.7, 2, 'blech'); t.stern('x', (15.5, 10.5), 2, 12, 9.6, 'glatt:#e08a3a', dicke=.7)
