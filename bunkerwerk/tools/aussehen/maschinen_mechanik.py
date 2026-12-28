"""Halle 3, mechanik: Pressen, Spindeln, Arme."""


def stanze(m):
    # C-Gestell mit Schwungrad an der Seite, Stempel schlägt Löcher
    m.q((0, 0, 0), (16, 3, 16), 'farbe'); m.q((2, 3, 9.5), (12.5, 25, 15), 'farbe'); m.q((2, 3, 2.5), (12.5, 8, 9.5), 'farbe'); m.q((2, 17, 3), (12.5, 25, 9.5), 'farbe', n='warn')
    m.q((1, 8, 3), (13.5, 9.2, 9.5), 'blech', o='lochblech'); m.q((3, 25, 5), (11.5, 26.5, 14), 'stahl')
    m.tafel(4, 3.6, 2.5, w=6, h=4, schirm='text'); m.q((3.5, 19, 2.6), (6.5, 22, 3), 'zeiger')
    m.q((12.5, 16, 8), (13.2, 21, 13), 'stahl')
    t = m.teil('stempel', 'heben', 'y', (7, 14, 6), tempo=90, weg=-2.2); t.q((4.6, 12.5, 4.2), (9.9, 17, 8.6), 'stahl'); t.q((5.8, 10.9, 5.2), (8.7, 12.5, 7.8), 'glatt:#d6dbe0')
    t = m.teil('schwungrad', 'drehen', 'x', (14.4, 18.5, 10.5), tempo=200); t.walze('x', (18.5, 10.5), 13.4, 15.6, 9.8, 'gummi', kappe='kappe:#9aa3ad,#e0ac1c'); t.stern('x', (18.5, 10.5), 15.3, 15.9, 7.4, 'glatt:#3b4048', dicke=1.2)


def drehbank(m):
    # Spindelstock, drehendes Werkstück im Futter, Schlitten mit Meißel, Reitstock
    m.q((0, 0, 2), (4.5, 5, 14), 'farbe'); m.q((11.5, 0, 2), (16, 5, 14), 'farbe'); m.q((4.5, 1, 4), (11.5, 3, 12), 'stahl')
    m.q((0, 5, 2), (16, 7, 14), 'stahl', o='glatt:#6a717b'); m.q((5, 7, 5), (16, 7.8, 6.4), 'blech'); m.q((5, 7, 11), (16, 7.8, 12.4), 'blech')
    m.q((0, 7, 3), (4.5, 16, 13), 'farbe', o='tasten'); m.q((13, 7.8, 5.4), (16, 13.5, 11.6), 'farbe'); m.walze('x', (11, 8.5), 11.5, 13, 1.8, 'blech')
    m.tafel(.2, 9.5, 3, w=4, h=5, schirm='kreis'); m.walze('x', (11, 8.5), 16 - .8, 15.9, 1, 'blech')
    m.q((4.6, 7.2, 1.6), (15.6, 8, 2), 'gewinde', nur='nou')
    t = m.teil('spindel', 'drehen', 'x', (8, 11, 8.5), tempo=600); t.walze('x', (11, 8.5), 4.6, 6.6, 7, 'glatt:#9aa3ad', kappe='kappe:#c3cad2,#3b4048'); t.walze('x', (11, 8.5), 6.6, 11.4, 3.2, 'rippen:#c3cad2')
    for a, b in ((-3, -1.6), (1.6, 3)): t.q((6.6, 11 + a, 7.8), (7.6, 11 + b, 9.2), 'stahl')
    t = m.teil('schlitten', 'heben', 'x', (9, 9, 4), tempo=8, weg=2.6); t.q((7.6, 7.9, 2.2), (10.4, 9.4, 6), 'farbe'); t.q((8.3, 9.4, 3), (9.7, 11.4, 5), 'stahl'); t.q((8.6, 10.4, 5), (9.4, 11.2, 6.9), 'messing')


def fraese(m):
    # Säule, Kopf mit drehendem Fräser, wandernder Tisch
    m.q((1, 0, 1), (15, 3, 16), 'farbe'); m.q((4.5, 3, 11), (11.5, 27, 16), 'farbe'); m.q((4, 3, 4), (12, 6, 11), 'stahl')
    m.q((4, 17.5, 3), (12, 25, 11), 'farbe', n='farbe'); m.walze('y', (8, 7), 25, 28, 5, 'rippen:#3b4048'); m.walze('y', (8, 7), 15, 17.5, 4.4, 'blech')
    m.q((12, 18, 4), (13.5, 19.2, 5), 'blech'); m.tafel(5, 19.4, 3, w=6, h=4, schirm='punkte'); m.q((11.5, 8, 12), (13.5, 21, 14), 'spule:#24262b')
    t = m.teil('fraeser', 'drehen', 'y', (8, 12, 7), tempo=900); t.walze('y', (8, 7), 12.6, 15, 2.6, 'glatt:#c3cad2'); t.q((7, 10, 6), (9, 12.6, 8), 'gewinde:#e8d48a')
    t = m.teil('tisch', 'heben', 'x', (8, 7, 7), tempo=10, weg=2); t.q((1.5, 6.05, 3), (12.5, 7.8, 10.8), 'blech', o='lueftung:#9aa3ad'); t.q((5, 7.8, 5), (10, 9.8, 9), 'glatt:#b0642f'); t.q((3.6, 7.8, 5.5), (5, 9.2, 8.5), 'stahl')


def biegemaschine(m):
    # Breite Abkantpresse, V-Klinge knickt ein Blech
    m.q((0, 0, 1), (16, 3, 15), 'farbe'); m.q((0, 3, 4), (2, 20, 14), 'farbe'); m.q((14, 3, 4), (16, 20, 14), 'farbe')
    m.q((2, 3, 5.5), (14, 8, 10.5), 'stahl'); m.q((2, 8, 5.5), (14, 9, 7), 'blech'); m.q((2, 8, 9), (14, 9, 10.5), 'blech')
    m.q((0, 20, 5), (16, 22, 13), 'farbe', n='warn')
    for x in (3, 10): m.walze('y', (x + 1.5, 8), 17, 20, 3, 'blech'); m.walze('y', (x + 1.5, 9), 22, 25, 3.4, 'stahl')
    o = (8, 8.6, 8); m.q((2.6, 8.3, 8), (13.4, 8.9, 14), 'glatt:#d08a4a', dreh=('x', -22.5, o)); m.q((2.6, 8.3, 2), (13.4, 8.9, 8), 'glatt:#d08a4a', dreh=('x', 22.5, o))
    m.tafel(4, 4, 5.5, w=7, h=3.4, schirm='kurve', d=.5)
    m.q((3, 3, 1.5), (6, 4.4, 3.5), 'glatt:#c8322a'); m.q((10, 3, 1.5), (13, 4.4, 3.5), 'glatt:#4a4d55')
    t = m.teil('klinge', 'heben', 'y', (8, 14, 8), tempo=20, weg=-1.8); t.q((2.1, 13.5, 6.4), (13.9, 17, 9.6), 'farbe'); t.q((2.2, 11.4, 7.2), (13.8, 13.5, 8.8), 'blech'); t.q((2.3, 10.4, 7.6), (13.7, 11.4, 8.4), 'glatt:#e6ebf0')


def gewindeschneider(m):
    # Riesiger Gewindebohrer dreht sich in eine Mutter
    m.q((0, 0, 0), (16, 3, 16), 'farbe'); m.walze('y', (8, 7), 3, 5, 11, 'stahl')
    m.walze('y', (8, 7), 5, 9, 8.4, 'glatt:#c3cad2', kappe='kappe:#c3cad2,#1b1d22')
    m.walze('y', (3, 13), 3, 24, 2.6, 'glatt:#b9c2cc'); m.walze('y', (13, 13), 3, 24, 2.6, 'glatt:#b9c2cc'); m.q((1, 24, 11), (15, 27, 15), 'farbe')
    m.q((1, 18.5, 11.2), (15, 21, 14.8), 'farbe'); m.q((5, 18, 4), (11, 22, 11.2), 'farbe', n='warn'); m.walze('y', (8, 7.2), 22, 26, 4, 'rippen:#4a4d55'); m.pult(9.6, 3, .2, w=6, h=2, tiefe=2.2, schirm='kreis')
    m.q((.8, 3, 1), (4, 5, 4), 'blech', o='brocken:#c3cad2,#e0ac1c,#5c6068')
    t = m.teil('bohrer', 'drehen', 'y', (8, 14, 7), tempo=240); t.walze('y', (8, 7), 8.6, 15.4, 4.2, 'gewinde:#d8b45a'); t.walze('y', (8, 7), 15.4, 18, 5.2, 'glatt:#4a4d55')


def schleifmaschine(m):
    # Doppelschleifbock: zwei große Scheiben, Funken
    m.q((1, 0, 2), (15, 3, 15), 'farbe'); m.q((5, 3, 5), (11, 9, 12), 'farbe'); m.walze('x', (13, 8.5), 4.6, 11.4, 6.6, 'laengs:#e0ac1c')
    for a in (0, 12): m.q((a, 3, 12.7), (a + 4, 17, 14), 'stahl'); m.q((a, 17, 6), (a + 4, 18.4, 14), 'stahl'); m.q((a + .5, 3, 2.8), (a + 3.5, 10.4, 4), 'blech'); m.q((a + .3, 10.4, 2), (a + 3.7, 11.2, 4.4), 'blech')
    m.pult(5, 3, 1.4, w=6, h=2, tiefe=2.6, schirm='kurve')
    m.q((7, 16.2, 7), (9, 20, 9), 'stahl'); m.q((5.5, 20, 5), (10.5, 21.4, 10), 'glatt:#e0ac1c', u='licht:#fff2c0')
    t = m.teil('scheiben', 'drehen', 'x', (8, 11.5, 8.5), tempo=900)
    for a, f in ((.8, '#8d6f63'), (12.2, '#5f6f86')): t.walze('x', (11.5, 8.5), a, a + 3, 8, 'laengs:' + f, kappe='kappe:' + f + ',#d6dbe0'); 
    t.walze('x', (11.5, 8.5), .3, 15.7, 1.6, 'blech')
    f = m.teil('funken', 'fest', leuchtet=True)
    for a in (2.3, 13.7): f.q((a, 8.5, .3), (a, 14.5, 4.3), 'funken', nur='we')


def _arm(t, x, z, y, lack, spitze):
    """Gelenkarm nach vorn: Oberarm schräg hoch, Unterarm schräg runter."""
    t.walze('y', (x, z), y, y + 3, 6.4, lack)
    t.q((x - 1.5, y + 2, z - 1.5), (x + 1.5, y + 12, z + 1.5), lack, dreh=('x', 22.5, (x, y + 3, z)))
    t.walze('x', (y + 12, z + 3.6), x - 2.2, x + 2.2, 4, 'stahl', kappe='kappe:#4a4d55,#c3cad2')
    t.q((x - 1.2, y + 10.9, z - 5.4), (x + 1.2, y + 13.1, z + 3.6), lack, dreh=('x', -22.5, (x, y + 12, z + 3.6)))


def schweissroboter(m):
    # Sechsachsarm mit Brenner über dem Werkstück
    m.q((0, 0, 0), (16, 3, 16), 'farbe', o='warn'); m.walze('y', (8, 10), 3, 6, 7.4, 'stahl')
    m.q((3, 3, 1), (13, 6, 6), 'stahl', o='blech'); m.q((4, 6, 2.6), (12, 7, 4.8), 'glatt:#9aa3ad'); m.q((7.6, 7, 2.2), (8.4, 9.4, 5.2), 'glatt:#c3cad2')
    m.tafel(4.4, 3.4, 1, w=5, h=2.4, schirm='text', d=.5) ; m.q((0, 3, 12), (3, 11, 15), 'lack:#2a62b0'); m.q((13, 3, 12), (16, 11, 15), 'lack:#2a62b0')
    t = m.teil('arm', 'schwenken', 'y', (8, 6, 10), tempo=16, weg=12); _arm(t, 8, 10, 6, 'lack:#e2731e', None)
    t.q((7.2, 10.6, 4), (8.8, 15.8, 5.6), 'stahl'); t.q((7.5, 9.8, 3.2), (8.5, 11.4, 4.2), 'messing') ; t.q((9.4, 11, 10), (10.1, 19, 10.8), 'gummi')
    f = m.teil('lichtbogen', 'fest', leuchtet=True, drehpunkt=(8, 9, 4)); f.kreuz(8, 7, 3.6, 5, 4, 'blitz')


def montagearm(m):
    # Säule mit schwenkendem Ausleger und Greifer über einem Drehtisch
    m.q((0, 0, 0), (16, 2, 16), 'farbe'); m.q((1.5, 2, 1.5), (14.5, 4, 11.5), 'stahl')
    m.q((11.5, 2, 11.5), (15.5, 17, 15.5), 'farbe'); m.q((11, 17, 11), (16, 18.4, 16), 'warn')
    m.q((.5, 2, 12), (6, 9, 15.5), 'stahl', n='tasten', o='brocken:#c06a3c,#9aa3ad,#e0ac1c'); m.q((7, 2, 12.5), (10.5, 6, 15.5), 'blech', o='brocken:#4a80c0,#9aa3ad,#e8e8e8')
    m.tafel(3, 2.6, 1.5, w=6, h=2, schirm='text', d=.5); m.q((10, 2.4, 1), (13, 3.6, 1.5), 'licht')
    t = m.teil('drehtisch', 'drehen', 'y', (7, 5, 6.6), tempo=30); t.walze('y', (7, 6.6), 4.05, 5.6, 9.6, 'glatt:#c3cad2', kappe='kappe:#c3cad2,#e0ac1c')
    for x, z, f in ((4, 6.6, '#c06a3c'), (10, 6.6, '#4a80c0'), (7, 3.6, '#e0ac1c'), (7, 9.6, '#c06a3c')): t.q((x - 1, 5.6, z - 1), (x + 1, 7.4, z + 1), 'glatt:' + f)
    t = m.teil('arm', 'schwenken', 'y', (13.5, 20, 13.5), tempo=14, weg=-24); t.walze('y', (13.5, 13.5), 18.4, 23, 4.4, 'stahl'); o = (13.5, 20, 13.5); d = ('y', 45, o)
    t.q((12.2, 20, 4.4), (14.8, 22.4, 13.5), 'farbe', dreh=d); t.q((12.6, 17, 3), (14.4, 25, 5), 'blech', dreh=d); t.q((11.8, 15, 2.4), (15.2, 17, 5.6), 'stahl', dreh=d)
    t.q((11.9, 12, 3), (12.7, 15, 5), 'messing', dreh=d); t.q((14.3, 12, 3), (15.1, 15, 5), 'messing', dreh=d); t.q((12.7, 11.4, 3.2), (14.3, 13.6, 4.8), 'glatt:#4a80c0', dreh=d)
