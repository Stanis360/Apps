"""Halle 4, chemie: Kessel, Kolonnen, Bäder, Leuchten in Violett."""


def mischreaktor(m):
    # Offener Rührkessel auf Füßen, zwei Zuläufe, drehendes Rührwerk
    m.q((0, 0, 0), (16, 2, 16), 'farbe')
    for x in (2.4, 11.6):
        for z in (3.4, 12.2): m.q((x, 2, z), (x + 2, 6, z + 2), 'stahl')
    m.walze('y', (8, 8.8), 4, 6, 8, 'stahl'); m.walze('y', (8, 8.8), 6, 14, 12, 'fluessig:#a75cf0', kappe='kappe:#3b4048'); m.walze('y', (8, 8.8), 8.6, 10, 12.6, 'blech'); m.walze('y', (8, 8.8), 13, 15, 13.2, 'farbe', kappe='kappe:#5c3494')
    m.q((4, 15, 4.8), (12, 15.2, 12.8), 'fluessig:#b878ff', nur='o')
    m.q((0, 2, 14), (1.8, 20, 15.8), 'ringe:#c0452e,5'); m.q((0, 18.2, 9), (1.8, 20, 14), 'laengs:#c0452e'); m.q((1.8, 18.2, 9), (4.6, 20, 10.8), 'laengs:#c0452e'); m.q((3, 15.6, 9.2), (4.4, 18.2, 10.6), 'glatt:#c0452e')
    m.q((14.2, 2, 14), (16, 20, 15.8), 'ringe:#3a7fc8,5'); m.q((14.2, 18.2, 9), (16, 20, 14), 'laengs:#3a7fc8'); m.q((11.4, 18.2, 9), (14.2, 20, 10.8), 'laengs:#3a7fc8'); m.q((11.6, 15.6, 9.2), (13, 18.2, 10.6), 'glatt:#3a7fc8')
    m.q((6.8, 15, 14.4), (9.2, 24, 16), 'stahl'); m.q((6, 21, 7), (10, 25, 14.4), 'farbe')
    m.pult(5, 2, 0, w=6, h=1.6, tiefe=2.4, schirm='kreis')
    t = m.teil('ruehrer', 'drehen', 'y', (8, 18, 8.8), tempo=200); t.q((7.5, 15.3, 8.3), (8.5, 21, 9.3), 'blech'); t.stern('y', (8, 8.8), 15.4, 16.6, 7, 'glatt:#d6dbe0', dicke=1.2)


def trennsaeule(m):
    # Schlanke Kolonne mit Schaugläsern, drei Abläufe in drei Farben
    m.q((0, 0, 0), (16, 2, 16), 'farbe'); m.walze('y', (8, 9), 2, 7, 9, 'farbe'); m.walze('y', (8, 9), 7, 26, 6, 'ringe:#9aa3ad,4'); m.walze('y', (8, 9), 26, 28, 3.6, 'farbe')
    for y, f in ((8.6, '#7a4a2a'), (14.6, '#e0a020'), (20.6, '#f4e46a')): m.q((6.6, y, 5.6), (9.4, y + 3.4, 6.1), 'fluessig:' + f, nur='nwe')
    for x, z, y, f in ((13, 3.4, 9, '#7a4a2a'), (13, 8, 15, '#e0a020'), (13, 12.6, 21, '#f4e46a')):
        m.q((x, 5, z), (x + 1.8, y, z + 1.8), 'ringe:' + f + ',4'); m.q((x - .5, 2, z - .5), (x + 2.3, 5, z + 2.3), 'blech', o='flach:#3b4048')
    m.q((10, 13.4, 8.2), (13, 14.8, 9.6), 'glatt:#e0a020'); m.q((10, 19.4, 8.6), (14.6, 20.9, 14.2), 'glatt:#f4e46a'); m.q((10, 7.6, 3.6), (13, 8.8, 7.8), 'glatt:#7a4a2a')
    m.q((3, 16.4, 4), (13, 17.2, 14), 'gitter', o='gitter'); m.q((3.1, 17.2, 4), (12.9, 20, 4.02), 'stangen', nur='ns')
    m.q((2.4, 2, 7.6), (3.4, 16.4, 10.4), 'leiter', nur='we'); m.pult(4, 2, .3, w=6, h=2, tiefe=2.6, schirm='temperatur')


def elektrolysebad(m):
    # Platten hängen abwechselnd an roter und blauer Schiene im Bad
    m.q((0, 0, 0), (16, 3, 16), 'farbe'); m.q((.8, 3, 3.1), (15.2, 9, 3.8), 'glas:#d8c8ff'); m.q((.8, 3, 15), (15.2, 11, 15.8), 'farbe'); m.q((0, 3, 3), (.8, 11, 15.8), 'farbe'); m.q((15.2, 3, 3), (16, 11, 15.8), 'farbe')
    m.q((.8, 3, 4.2), (15.2, 8.4, 15), 'fluessig:#7a6cf0', nur='no')
    m.q((0, 11, 4.6), (16, 12.8, 6.2), 'lack:#d8382c'); m.q((0, 11, 12.6), (16, 12.8, 14.2), 'lack:#2f6fd8')
    for i, x in enumerate((2, 4.6, 7.2, 9.8, 12.4)): m.q((x, 6, 5.4), (x + 1.3, 14 if i % 2 else 13.4, 13.4), 'glatt:#c06a3c' if i % 2 else 'glatt:#b9c2cc')
    m.q((1, 12.8, 4.4), (3, 16, 6.4), 'lack:#d8382c'); m.q((13, 12.8, 12.4), (15, 16, 14.4), 'lack:#2f6fd8'); m.q((1.6, 16, 5), (2.4, 19, 5.8), 'spule:#d8382c'); m.q((13.6, 16, 13), (14.4, 19, 13.8), 'spule:#2f6fd8')
    m.pult(9, 3, 0, w=6, h=1, tiefe=2.6, schirm='balken'); m.q((1, 3, .6), (6.5, 5.6, 2.8), 'stahl', n='lueftung')
    b = m.teil('gas', 'fest', leuchtet=True)
    for x in (4, 6.6, 9.2, 11.8): b.q((x, 8.4, 9), (x + .8, 13.6, 9), 'funken:#d8d0ff', nur='ns')


def kristallzuechter(m):
    # Großer Kristall wächst unter einer Glashaube
    m.q((0, 0, 0), (16, 3, 16), 'farbe'); m.q((1.5, 3, 2.5), (14.5, 5, 15.5), 'stahl', o='lochblech:#4a4d55'); m.walze('y', (8, 9), 5, 6.4, 8, 'farbe')
    for x in (1.5, 13.3):
        for z in (2.5, 14.3): m.q((x, 5, z), (x + 1.2, 21, z + 1.2), 'blech')
    m.q((2.7, 5, 2.8), (13.3, 21, 3.4), 'glas:#e6d8ff', nur='ns'); m.q((2.7, 5, 14.6), (13.3, 21, 15.2), 'glas:#e6d8ff', nur='ns'); m.q((1.8, 5, 3.7), (2.4, 21, 14.3), 'glas:#e6d8ff', nur='we'); m.q((13.6, 5, 3.7), (14.2, 21, 14.3), 'glas:#e6d8ff', nur='we')
    m.q((1, 21, 2), (15, 23, 16), 'farbe', u='licht'); m.q((5, 23, 6), (11, 25, 12), 'stahl', o='ventilator')
    m.pult(5, 3, 0, w=6, h=0.6, tiefe=2.3, schirm='text')
    t = m.teil('kristall', 'drehen', 'y', (8, 12, 9), tempo=25); o = (8, 6.4, 9)
    t.q((6.4, 6.4, 7.4), (9.6, 17, 10.6), 'kristall'); t.q((7.2, 17, 8.2), (8.8, 19, 9.8), 'kristall'); t.q((7, 6.4, 8), (9, 14, 10), 'kristall', dreh=('z', 22.5, o)); t.q((7, 6.4, 8), (9, 13, 10), 'kristall', dreh=('z', -22.5, (8, 6.4, 9))) ; t.q((7.1, 6.2, 8.1), (8.9, 12, 9.9), 'kristall', dreh=('x', 22.5, o)); t.q((7.1, 6.2, 8.1), (8.9, 11, 9.9), 'kristall', dreh=('x', -45, o))


def gasverfluessiger(m):
    # Kugeltank mit Reif, Kühlschlange und Lüfter
    m.q((0, 0, 0), (16, 2, 16), 'farbe')
    for x, z in ((2, 4), (12, 4), (2, 12.4), (12, 12.4)): m.q((x, 2, z), (x + 2, 13, z + 2), 'stahl')
    for y, y2, d in ((6, 8, 7), (8, 10, 11), (10, 16, 13.4), (16, 18, 11), (18, 20, 7)): m.walze('y', (8, 9.2), y, y2, d, 'metall:#dfe6ee' if d < 13 else 'reif', kappe='kappe:#dfe6ee')
    m.walze('y', (8, 9.2), 12.4, 13.8, 14, 'farbe'); m.walze('y', (8, 9.2), 20, 23, 2.6, 'messing'); m.q((5.4, 23, 8.4), (10.6, 24, 10), 'glatt:#c8322a')
    m.walze('y', (8, 9.2), 2, 5, 8.6, 'spule:#c06a3c'); m.walze('y', (8, 9.2), 5, 6, 3, 'eis')
    m.q((6.8, 2, 0), (9.2, 3, 3), 'blech', o='eis'); m.pult(9.8, 2, 0, w=6, h=2, tiefe=2.4, schirm='temperatur')
    m.q((.4, 2, .6), (6, 8, 3), 'stahl'); t = m.teil('luefter', 'drehen', 'z', (3.2, 5, .4), tempo=540); t.stern('z', (3.2, 5), .1, .55, 5, 'glatt:#c3cad2', dicke=1)


def cracker(m):
    # Röhrenofen mit Flammen unten und Fackel obenauf
    m.q((0, 0, 0), (16, 2, 16), 'farbe'); m.q((0, 2, 4), (10, 5, 15), 'stahl'); m.q((.5, 5, 4.6), (9.5, 7, 14.4), 'glut', nur='nwe')
    for x in (0, 8.6): m.q((x, 5, 4), (x + 1.4, 18, 5.4), 'farbe'); m.q((x, 5, 13.6), (x + 1.4, 18, 15), 'farbe')
    for x in (2, 4.2, 6.4): m.walze('y', (x + .9, 6.2), 7, 18, 1.8, 'ringe:#c06a3c,3')
    m.q((.6, 7, 8.2), (9.4, 18, 14.2), 'ziegel:#6a5488'); m.q((0, 18, 4), (10, 20, 15), 'farbe'); m.q((2, 20, 6), (8, 22, 13), 'stahl'); m.q((3.4, 22, 7.6), (6.6, 25, 11), 'ringe:#4a4d55,3')
    m.walze('y', (13, 11.5), 2, 21, 4, 'ringe:#9aa3ad,4'); m.walze('y', (13, 11.5), 21, 22.4, 5.4, 'farbe'); m.q((10, 14, 10.6), (11.4, 15.8, 12.4), 'laengs:#c06a3c')
    m.pult(9.6, 2, 0, w=6, h=2.4, tiefe=2.8, schirm='temperatur'); m.q((1, 2, 1), (7.6, 4, 4), 'blech', o='lueftung')
    f = m.teil('fackel', 'fest', leuchtet=True); f.kreuz(13, 22.4, 11.5, 5, 5.5, 'flamme:#ffb02e'); f.q((1.6, 7, 4.8), (8.4, 11, 4.8), 'flamme:#8fb8ff', nur='ns')


def druckreaktor(m):
    # Liegender Autoklav mit runder Luke, Handrad und Bolzen
    m.q((0, 0, 0), (16, 2, 16), 'farbe')
    for z in (4.6, 11.6): m.q((1.6, 2, z), (14.4, 7, z + 2.4), 'stahl')
    m.walze('z', (8, 11.4), 3.4, 15.2, 12.4, 'laengs:#6a6f7a'); m.walze('z', (8, 11.4), 15.2, 15.95, 9, 'stahl'); m.walze('z', (8, 11.4), 1.9, 3.4, 13.8, 'farbe', kappe='kappe:#5c3494'); m.walze('z', (8, 11.4), 1.3, 1.9, 9.6, 'stahl', kappe='kappe:#4a4f58')
    for x, y in ((8, 17), (8, 5.8), (2.4, 11.4), (13.6, 11.4), (4.04, 15.36), (11.96, 15.36), (4.04, 7.44), (11.96, 7.44)): m.q((x - .6, y - .6, 1.5), (x + .6, y + .6, 1.9), 'glatt:#d6dbe0', ohne='s')
    m.q((3, 17.6, 6), (5, 21, 8), 'messing'); m.q((1.6, 20.4, 5.2), (6.4, 25, 6), 'zeiger'); m.q((9.6, 17.6, 9), (12, 20, 11.4), 'blech'); m.q((9, 20, 8.4), (12.6, 21.4, 12), 'glatt:#c8322a')
    m.q((3, 2, .3), (13, 4.4, 4), 'stahl')
    m.q((3.6, 2.9, .05), (8, 4, .3), 'schirm:temperatur', ohne='s'); m.q((8.6, 3.2, .05), (11, 4, .3), 'stufe', ohne='s'); m.q((11.6, 3.1, .05), (12.6, 4.1, .3), 'statuslampe', ohne='s')
    t = m.teil('handrad', 'schwenken', 'z', (8, 11.4, .8), tempo=6, weg=40); t.stern('z', (8, 11.4), .3, .8, 7.4, 'glatt:#c8322a', dicke=1.1); t.walze('z', (8, 11.4), .1, 1.3, 2.2, 'messing')


def filterpresse(m):
    # Plattenpaket, von einem Kolben zusammengedrückt, Rinne darunter
    m.q((0, 0, 0), (16, 2, 16), 'farbe'); m.q((0, 2, 3), (2.4, 16, 15), 'farbe'); m.q((14, 2, 3), (16, 16, 15), 'farbe')
    m.q((2.4, 10, 2.8), (14, 11.6, 4), 'blech'); m.q((2.4, 10, 14), (14, 11.6, 15.2), 'blech')
    for i in range(6): m.q((2.6 + i * 1.3, 5, 4.4), (3.7 + i * 1.3, 15.4 if i % 2 else 14.8, 13.6), 'glatt:#e6e0f0' if i % 2 else 'glatt:#7a50b8')
    m.q((2.4, 2, 4.6), (12, 3.4, 13.4), 'stahl', o='fluessig:#d0b0f8'); m.q((4, 2.6, 1.4), (6.6, 4, 4.6), 'blech', o='fluessig:#d0b0f8')
    m.q((0, 16, 7.6), (2.4, 18, 10.4), 'stahl'); m.walze('y', (1.2, 9), 18, 21, 2.2, 'kupfer'); m.q((1.2, 19.5, 8.1), (8, 21.1, 9.9), 'laengs:#c06a3c')
    m.pult(9, 2, 0, w=6, h=2, tiefe=2.6, schirm='balken')
    t = m.teil('druckplatte', 'heben', 'x', (12, 10, 9), tempo=10, weg=1.2); t.q((10.6, 4, 4), (12, 16, 14), 'farbe'); t.walze('x', (10.6, 9), 12, 14.7, 4, 'glatt:#d6dbe0')
