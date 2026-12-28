"""Halle 8, elektronik: Scheiben, Licht, Platinen, Spulen."""


def waferschneider(m):
    # Siliziumstab liegt vor der Trennscheibe, fertige Scheiben stehen im Magazin
    m.q((0, 0, 0), (16, 3, 16), 'farbe'); m.q((0, 3, 5), (10, 5.6, 14), 'stahl'); m.q((1, 5.6, 6.4), (2.4, 8, 12.6), 'blech'); m.q((6, 5.6, 6.4), (7.4, 8, 12.6), 'blech')
    m.walze('x', (10, 9.5), .4, 8.4, 5.4, 'glatt:#5a6478', kappe='kappe:#8f9cf0'); m.q((0, 3, 14), (10, 17, 15.9), 'farbe'); m.q((7.4, 15, 8), (10.6, 18, 16), 'farbe', n='warn')
    m.q((11, 3, 4), (16, 5, 15), 'glatt:#e6ebf2'); 
    for z in (5, 7, 9, 11, 13): m.walze('z', (13.5, 8.4), z, z + .7, 6, 'glatt:#6a78c8', kappe='wafer') if z in (5, 9, 13) else m.q((10.9, 5, z), (16, 7, z + .5), 'glatt:#e6ebf2')
    m.pult(1, 3, .4, w=6, h=1.4, tiefe=2.8, schirm='kreis'); m.q((9.6, 3, 1), (15.4, 4.4, 3), 'tasten')
    t = m.teil('scheibe', 'drehen', 'x', (9.2, 12, 9.5), tempo=800); t.walze('x', (12, 9.5), 8.9, 9.4, 11, 'messing', kappe='kappe:#dfe6ee,#1f58a8'); t.walze('x', (12, 9.5), 8.5, 9.9, 2.6, 'stahl')


def lithograf(m):
    # Linsenturm wirft einen Lichtstrahl auf den Wafer
    m.q((0, 0, 0), (16, 3, 16), 'farbe'); m.q((1, 3, 3), (15, 5, 14), 'glatt:#e6ebf2'); m.q((0, 3, 13), (16, 27, 16), 'glatt:#dfe6ee', n='blech'); m.q((3, 25, 4), (13, 28, 13), 'farbe'); m.q((3, 24.6, 3.6), (13, 25, 4.2), 'licht:#6cc4ff')
    for y, y2, d, f in ((22, 25, 7, '#e6ebf2'), (18.4, 22, 5.6, '#3b4048'), (16.4, 18.4, 6.4, '#e0ac1c'), (13.6, 16.4, 4, '#3b4048')): m.walze('y', (8, 8.4), y, y2, d, 'glatt:' + f)
    m.q((6.9, 13.2, 7.3), (9.1, 13.6, 9.5), 'licht:#a080ff'); m.pult(5, 3, 0, w=6, h=1, tiefe=2.4, schirm='punkte'); m.q((1.6, 8, 12), (4.6, 20, 13), 'lueftung:#1f58a8'); m.q((11.4, 8, 12), (14.4, 20, 13), 'schirm:text')
    t = m.teil('tisch', 'heben', 'x', (8, 6, 8.4), tempo=20, weg=1.6); t.q((3, 5.1, 4), (13, 6.2, 12.8), 'blech'); t.walze('y', (8, 8.4), 6.2, 6.9, 8, 'glatt:#6a78c8', kappe='wafer')
    s = m.teil('strahl', 'fest', leuchtet=True); s.q((7.4, 7, 7.8), (8.6, 13.2, 9), 'strahl:#a080ff'); s.q((6.4, 6.95, 6.8), (9.6, 7.1, 10), 'licht:#a080ff')


def bestuecker(m):
    # Portal mit Setzkopf über der Platine, Bauteilrollen an der Seite
    m.q((0, 0, 0), (16, 4, 16), 'farbe'); m.q((3.4, 4, 2.8), (16, 5.6, 15), 'stahl'); m.q((5, 5.6, 3.6), (14.4, 6.4, 11), 'platine')
    for x, z in ((6.4, 5), (11, 4.6), (8.4, 8)): m.q((x, 6.4, z), (x + 1.8, 7.2, z + 1.8), 'glatt:#23252b')
    for z, f in ((4, '#e0ac1c'), (7.6, '#e84a4a'), (11.2, '#4ad07a')): m.walze('z', (2.6, 9.8), z, z + 1.6, 5, 'spule:' + f, kappe='kappe:#e6ebf2,' + f)
    m.q((1.8, 4, 3.4), (3.4, 9, 13.4), 'stahl'); m.q((4, 5.6, 12), (5.6, 17, 14.4), 'glatt:#e6ebf2'); m.q((14.4, 5.6, 12), (16, 17, 14.4), 'glatt:#e6ebf2'); m.q((3.4, 17, 11), (16, 20, 15), 'farbe', n='lauflicht')
    m.q((3.6, 14.4, 11.4), (16, 15.4, 12), 'glatt:#c3cad2'); m.pult(9, 4, 0, w=6, h=1, tiefe=2.6, schirm='punkte')
    t = m.teil('kopf', 'heben', 'x', (7, 14, 9), tempo=50, weg=5.6); t.q((5.6, 12, 6), (9, 17.6, 10.9), 'glatt:#e6ebf2', n='licht:#6cc4ff'); t.q((6.4, 9.4, 7.2), (8.2, 12, 9), 'stahl'); t.q((6.9, 7.8, 7.7), (7.7, 9.4, 8.5), 'messing')


def chipfertigung(m):
    # Reinraum: Verteiler in der Mitte, vier weiße Kammern im Kreuz, gelbes Licht
    m.q((0, 0, 0), (16, 2, 16), 'farbe'); m.walze('y', (8, 8), 2, 12, 7.4, 'glatt:#cfd8e4'); 
    for a, b, s in (((.4, 2, 5), (5, 14, 11), 'w'), ((11, 2, 5), (15.6, 14, 11), 'e'), ((5, 2, 11), (11, 14, 15.8), 's'), ((5, 2, .6), (11, 14, 5), 'n')): m.q(a, b, 'glatt:#e6ebf2', o='glatt:#b9c6d8', **{s: 'fenster:#ffd23a'})
    for x, z in ((1.6, 7), (12.4, 7), (7, 12.4), (7, 2)): m.q((x, 14, z), (x + 2, 17.4 if z > 8 else 16, z + 2), 'ringe:#1f58a8,3')
    m.walze('y', (8, 8), 12, 14.4, 8.6, 'farbe', kappe='kappe:#1f58a8'); m.q((5.6, 4, .3), (10.4, 7, .6), 'schirm:punkte', ohne='s'); m.q((5.6, 2.8, .2), (8.8, 3.8, .6), 'stufe', ohne='s'); m.q((9.4, 2.8, .2), (10.4, 3.8, .6), 'statuslampe', ohne='s')
    for x in (1, 11.6): m.q((x, 2, 1), (x + 3.4, 5, 4), 'glatt:#1f58a8', o='wafer')
    m.q((1, 2, 12.4), (4, 6, 15), 'blech', o='ventilator'); m.q((12, 2, 12.4), (15, 6, 15), 'blech', o='ventilator')
    t = m.teil('karussell', 'drehen', 'y', (8, 17, 8), tempo=40); t.walze('y', (8, 8), 14.4, 19, 2, 'stahl'); t.q((3.2, 16.4, 7.2), (12.8, 17.4, 8.8), 'glatt:#e6ebf2'); t.walze('y', (3.4, 8), 17.4, 18, 4.4, 'glatt:#6a78c8', kappe='wafer'); t.walze('y', (12.6, 8), 17.4, 18, 4.4, 'glatt:#c890e8', kappe='wafer')


def pruefstand(m):
    # Großes Oszilloskop, Nadelkopf senkt sich auf den Chip
    m.q((0, 0, 0), (16, 4, 16), 'farbe'); m.q((0, 4, 11), (16, 6, 16), 'stahl'); m.q((0, 6, 11.4), (16, 20, 15.6), 'glatt:#4a5160'); m.q((1, 9, 10.8), (15, 19, 11.4), 'schirm:kurve,#5cf08a', ohne='s'); m.q((1, 6.4, 10.9), (15, 8.2, 11.4), 'tasten', ohne='s')
    m.q((2, 20, 12), (5, 21.4, 15), 'blech'); m.walze('y', (13.4, 13.6), 20, 26, .9, 'blech'); m.q((12.6, 26, 12.8), (14.2, 27.4, 14.4), 'licht:#ff5a4a'); m.q((3.4, 4, 3), (12.6, 5.4, 10), 'blech'); m.q((5.6, 5.4, 4.4), (10.4, 6.2, 8.8), 'platine'); m.q((7, 6.2, 5.6), (9, 6.8, 7.6), 'glatt:#23252b')
    m.q((.6, 4, 5), (2.6, 14, 9), 'farbe'); m.q((13.4, 4, 5), (15.4, 5.4, 9), 'glatt:#e0ac1c')
    m.q((3, 4, 1), (13, 5.4, 2.6), 'tasten', n='stahl'); m.q((3.4, 4.2, .7), (9, 5.2, 1), 'stufe', ohne='s'); m.q((10, 4.2, .7), (11.2, 5.2, 1), 'statuslampe', ohne='s')
    t = m.teil('nadelkopf', 'heben', 'y', (8, 12, 6.6), tempo=30, weg=-2); t.q((2.4, 12, 5.2), (10, 13.6, 8.2), 'farbe'); t.q((6, 10.6, 4.8), (10, 12, 8.6), 'glatt:#e6ebf2')
    for x, z in ((6.6, 5.4), (8.8, 5.4), (6.6, 7.4), (8.8, 7.4)): t.q((x, 8.8, z), (x + .5, 10.6, z + .5), 'messing')


def aetzbad(m):
    # Zwei Becken nebeneinander, Platinen hängen wie Wäsche am Gestell
    m.q((0, 0, 0), (16, 3, 16), 'farbe'); m.q((0, 3, 4), (16, 9, 5), 'glatt:#e6ebf2'); m.q((0, 3, 14.6), (16, 9, 15.6), 'glatt:#e6ebf2')
    for x in (0, 7.5, 15): m.q((x, 3, 5), (x + 1, 9.4, 14.6), 'glatt:#e6ebf2')
    m.q((1, 3, 5), (7.5, 8, 14.6), 'fluessig:#20c8b0', nur='o'); m.q((8.5, 3, 5), (15, 8, 14.6), 'fluessig:#e0702a', nur='o'); m.q((1.4, 5, 3.7), (6.6, 8, 4), 'scheibe:#20a090', ohne='s'); m.q((9.4, 5, 3.7), (14.6, 8, 4), 'scheibe:#a05020', ohne='s')
    m.q((0, 9, 14.8), (1.4, 22, 16), 'stahl'); m.q((14.6, 9, 14.8), (16, 22, 16), 'stahl'); m.q((0, 22, 14), (16, 24, 16), 'farbe'); m.q((6.8, 22, 8.6), (9.2, 23.6, 14), 'farbe')
    m.pult(5, 3, .4, w=6, h=1, tiefe=2.6, schirm='temperatur'); m.q((.6, 3, .6), (3.6, 6.6, 3.2), 'glatt:#20c8b0', o='flach:#e6ebf2'); m.q((12.4, 3, .6), (15.4, 6.6, 3.2), 'glatt:#e0702a', o='flach:#e6ebf2')
    t = m.teil('gestell', 'heben', 'y', (8, 16, 9.8), tempo=10, weg=-4); t.q((1.4, 19, 9), (14.6, 20.4, 10.4), 'blech'); t.q((7.2, 20.4, 9.1), (8.8, 24.8, 10.3), 'glatt:#d6dbe0')
    for i, x in enumerate((2, 4.2, 9.6, 11.8)): t.q((x, 11, 6.4), (x + .8, 18, 13), 'platine:#1c7a4a' if i < 2 else 'platine:#c08a2a'); t.q((x + .1, 18, 9.2), (x + .7, 19, 10.2), 'stahl')


def loetstrasse(m):
    # Langer Tunnel mit Glashaube, Platinen fahren über die Lötwelle, zwei Abzüge
    m.q((0, 0, 0), (16, 3, 16), 'farbe'); m.q((0, 3, 4), (16, 5.6, 14), 'stahl', o='band'); m.q((6, 5.6, 5), (10, 6.2, 13), 'glut', nur='onswe')
    m.q((3, 5.6, 3.6), (13, 12, 4.2), 'glas:#cfe6ff', nur='ns'); m.q((3, 5.6, 13), (13, 12, 14.4), 'glatt:#e6ebf2')
    for x in (2, 13): m.q((x, 5.6, 3.4), (x + 1, 12, 4.6), 'glatt:#e6ebf2'); m.q((x, 9.4, 4.6), (x + 1, 12, 14.4), 'glatt:#e6ebf2')
    m.q((2, 12, 3), (14, 14, 14.8), 'farbe', u='licht:#ffb060')
    for x in (3.2, 9.8): m.walze('y', (x + 1.5, 9), 14, 19, 3, 'ringe:#c3cad2,2'); m.q((x - .6, 19, 6.4), (x + 3.6, 20.6, 11.6), 'blech')
    for x in (.4, 4, 10.6, 13.4): m.q((x, 6.3 if 3 < x < 12 else 5.6, 6.6), (x + 2.4, 7 if 3 < x < 12 else 6.4, 11.4), 'platine')
    m.pult(5, 3, 0, w=6, h=1, tiefe=2.6, schirm='temperatur'); m.q((12, 3, .8), (15.4, 5, 3.4), 'blech', o='tasten'); m.walze('x', (4.6, 2), .6, 4, 2.6, 'spule:#d6dbe0,1', kappe='kappe:#1f58a8,#e6ebf2')
    for i, x in enumerate((1, 15)): t = m.teil('rad_' + str(i), 'drehen', 'z', (x, 4.3, 3.7), tempo=-140); t.stern('z', (x, 4.3), 3.4, 3.9, 1.9 if x else 2, 'glatt:#e0ac1c')


def kabelwickler(m):
    # Große stehende Spule, bunte Adern laufen vom Gatter zu
    m.q((0, 0, 0), (16, 3, 16), 'farbe'); m.walze('y', (6.6, 7.6), 3, 4, 7, 'stahl')
    m.q((13, 3, 12), (15.6, 26, 15.6), 'farbe'); m.q((0.4, 24.4, 12.4), (13, 26, 15), 'farbe')
    for y, f in ((6, '#e8452c'), (11.4, '#f0c020'), (16.8, '#2fb0f0')): m.walze('z', (14.3, y + 1.6), 8.4, 11.6, 3.2, 'spule:' + f, kappe='kappe:#e6ebf2,' + f); m.q((13.8, y + 1.1, 11.6), (14.8, y + 2.1, 12), 'stahl')
    m.q((6, 21, 7), (7.2, 25.4, 12.4), 'stahl'); m.pult(9.6, 3, 0, w=6, h=1.6, tiefe=2.6, schirm='balken')
    m.q((1, 3, .8), (5, 5.4, 3.2), 'spule:#2fb0f0', o='kappe:#2fb0f0')
    t = m.teil('spule', 'drehen', 'y', (6.6, 12, 7.6), tempo=200); c = (6.6, 7.6); t.walze('y', c, 4.1, 5.4, 12.4, 'glatt:#c3cad2', kappe='kappe:#c3cad2,#1f58a8'); t.walze('y', c, 5.4, 18, 8.6, 'kabel'); t.walze('y', c, 18, 19.4, 12.4, 'glatt:#c3cad2', kappe='kappe:#c3cad2,#1f58a8'); t.walze('y', c, 19.4, 21.4, 2.4, 'stahl'); t.q((2, 19.4, 6.6), (3.6, 20.4, 8.4), 'glatt:#e8452c')
    t = m.teil('fuehrung', 'heben', 'y', (12, 12, 7), tempo=14, weg=6); t.q((11.6, 8, 6.6), (12.8, 9.4, 13), 'messing'); t.q((10.6, 8.3, 7), (11.6, 9.1, 7.8), 'glatt:#e8452c')
