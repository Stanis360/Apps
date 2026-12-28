"""Halle 5, leben: Glas, Grün, Wärme."""


def _glaswand(m, x1, z1, x2, z2, y1, y2, farbe='#cfeedd'):
    m.q((x1, y1, z1), (x2, y2, z1 + .4), 'glas:' + farbe, nur='ns'); m.q((x1, y1, z2 - .4), (x2, y2, z2), 'glas:' + farbe, nur='ns')
    m.q((x1, y1, z1 + .4), (x1 + .4, y2, z2 - .4), 'glas:' + farbe, nur='we'); m.q((x2 - .4, y1, z1 + .4), (x2, y2, z2 - .4), 'glas:' + farbe, nur='we')


def pflanzenkammer(m):
    # Kleines Gewächshaus mit Giebeldach und Reihen von Pflanzen
    m.q((0, 0, 0), (16, 3, 16), 'farbe'); m.q((.6, 3, 2.6), (15.4, 5, 15.6), 'stahl', o='erde'); 
    for x in (.6, 14.4):
        for z in (2.6, 14.6): m.q((x, 5, z), (x + 1, 15, z + 1), 'farbe')
    _glaswand(m, .8, 2.8, 15.2, 15.4, 5, 15)
    m.q((0, 15, 2.2), (1.2, 16.2, 16), 'farbe'); m.q((14.8, 15, 2.2), (16, 16.2, 16), 'farbe')
    m.q((8, 18.6, 2.4), (16.6 - .7, 19.2, 15.8), 'glas:#cfeedd', nur='ou', dreh=('z', -22.5, (8, 18.9, 9))); m.q((.1, 18.6, 2.4), (8, 19.2, 15.8), 'glas:#cfeedd', nur='ou', dreh=('z', 22.5, (8, 18.9, 9)))
    m.q((7.2, 18.2, 2.2), (8.8, 19.8, 16), 'farbe'); m.q((3, 14, 8.4), (13, 15, 9.6), 'stahl', u='licht:#ff8af0', n='licht:#ff8af0', s='licht:#ff8af0')
    for x, z, h, f in ((3.6, 6, 3.4, '#ffd23a'), (8, 6, 2.6, '#e8452c'), (12.4, 6, 3.4, '#ffd23a'), (3.6, 12, 5.4, '#e8452c'), (8, 12, 4.6, '#ffd23a'), (12.4, 12, 5.4, '#e8452c')):
        m.q((x - .5, 5, z - .5), (x + .5, 6.4, z + .5), 'glatt:#4a7a2c'); m.q((x - 1.7, 6.4, z - 1.7), (x + 1.7, 6.4 + h, z + 1.7), 'laub:#5cc23e')
        m.q((x - 1, 6.4 + h * .5, z - 2.2), (x + .4, 7.8 + h * .5, z - 1.7), 'glatt:' + f); m.q((x + 1.7, 6.6 + h * .3, z - .2), (x + 2.2, 8 + h * .3, z + 1.2), 'glatt:' + f)
    m.pult(5, 3, 0, w=6, h=.4, tiefe=2.4, schirm='blatt')
    w = m.teil('sprueher', 'heben', 'x', (8, 13, 9), tempo=8, weg=4); w.q((5.4, 12.6, 8.2), (7, 14, 9.8), 'glatt:#3a9ad8')


def baumkammer(m):
    # Offener Rahmen, darin ein kleiner Baum, Sägering am Stamm
    m.q((0, 0, 0), (16, 3, 16), 'farbe'); m.q((2, 3, 3), (14, 5, 15), 'holz', o='erde')
    for x in (0, 14.4):
        for z in (2, 14.4): m.q((x, 3, z), (x + 1.6, 26, z + 1.6), 'stahl')
    m.q((0, 26, 2), (16, 28, 16), 'farbe', u='licht:#fff2c0', o='lueftung:#2f7a34')
    m.q((6.6, 5, 7.6), (9.4, 14, 10.4), 'rinde'); m.q((3.2, 13, 4.2), (12.8, 18, 13.8), 'laub'); m.q((4.4, 18, 5.4), (11.6, 21, 12.6), 'laub:#5cb846'); m.q((6, 21, 7), (10, 23.4, 11), 'laub:#6ccc52')
    m.q((2.2, 14, 6), (3.2, 16.6, 10), 'laub'); m.q((12.8, 13.6, 7), (13.8, 16, 12), 'laub'); m.q((5, 14, 3.4), (9, 16.4, 4.2), 'laub:#5cb846')
    m.q((10.6, 12, 5), (11.8, 13.2, 6.2), 'glatt:#e8452c'); m.q((4.6, 11.8, 5.4), (5.8, 13, 6.6), 'glatt:#e8452c')
    m.pult(5, 3, 0, w=6, h=1.4, tiefe=2.6, schirm='blatt')
    m.q((14.4, 6, 8), (15.8, 9, 10.4), 'farbe')
    t = m.teil('saege', 'drehen', 'y', (11.3, 7.5, 9), tempo=700); t.stern('y', (11.3, 9), 7.2, 7.8, 4.6, 'glatt:#e6ebf0', dicke=1.6)


def naehrstoffmischer(m):
    # Drei umgedrehte Flaschen über einer Mischtrommel
    m.q((0, 0, 0), (16, 3, 16), 'farbe'); m.q((0, 3, 4), (2, 17, 14), 'stahl'); m.q((14, 3, 4), (16, 17, 14), 'stahl'); m.q((0, 17, 3.6), (16, 19, 14.4), 'farbe')
    for x, f in ((3, '#3aa0f0'), (8, '#f0c020'), (13, '#e84a6a')):
        m.walze('y', (x, 9), 20.4, 26.6, 4.6, 'fluessig:' + f, kappe='kappe:#e8eef0'); m.q((x - 1.1, 19, 7.9), (x + 1.1, 20.4, 10.1), 'glatt:#e8eef0'); m.q((x - 1.4, 26.6, 7.6), (x + 1.4, 27.4, 10.4), 'glatt:#e8eef0'); m.q((x - .5, 15.6, 8.5), (x + .5, 17, 9.5), 'glatt:' + f)
    m.pult(5, 3, 0, w=6, h=1.2, tiefe=2.6, schirm='balken'); m.q((1.4, 3, .8), (4.4, 5.6, 3.4), 'glatt:#8fd06a', o='erde')
    t = m.teil('trommel', 'drehen', 'x', (8, 10, 9), tempo=90); t.walze('x', (10, 9), 2.6, 13.4, 9.6, 'laengs:#c3cad2'); t.walze('x', (10, 9), 6.4, 9.6, 10.4, 'farbe'); t.walze('x', (10, 9), 2, 14, 2.4, 'stahl')


def zelltank(m):
    # Hoher Glaszylinder, rosa Gewebe schwebt in Nährlösung
    m.q((0, 0, 0), (16, 2, 16), 'farbe'); m.walze('y', (8, 9), 2, 6, 12.6, 'stahl', kappe='kappe:#3b4048'); m.walze('y', (8, 9), 22, 25, 12.6, 'farbe', kappe='kappe:#2f7a34'); m.walze('y', (8, 9), 25, 27, 6, 'blech')
    m.q((5.6, 6, 13.6), (10.4, 22, 14.4), 'fluessig:#5ce0b0', nur='n'); o = (8, 14, 9)
    for w in (45, -45): m.q((5.6, 6, 13.6), (10.4, 22, 14.4), 'fluessig:#5ce0b0', nur='n', dreh=('y', w, o))
    m.q((13.4, 6, 6.6), (14, 22, 11.4), 'glas:#c8ffe8', nur='we'); m.q((2, 6, 6.6), (2.6, 22, 11.4), 'glas:#c8ffe8', nur='we'); m.q((5.6, 6, 3), (10.4, 22, 3.6), 'glas:#c8ffe8', nur='ns')
    for w in (45, -45): m.q((5.6, 6, 3), (10.4, 22, 3.6), 'glas:#c8ffe8', nur='ns', dreh=('y', w, o))
    m.q((7.4, 18.6, 8.4), (8.6, 22, 9.6), 'gummi'); m.walze('y', (8, 9), 6, 7.4, 6, 'licht:#a0ffd8')
    m.q((13.4, 2, 13.4), (15.6, 24, 15.6), 'ringe:#c06a3c,5'); m.pult(5, 2, 0, w=6, h=1, tiefe=2.6, schirm='kurve')
    t = m.teil('gewebe', 'heben', 'y', (8, 13, 9), tempo=8, weg=2.4); t.q((5.4, 10, 6.6), (10.6, 15, 11.4), 'gewebe'); t.q((6.2, 15, 7.4), (9.8, 17, 10.6), 'gewebe'); t.q((4.6, 11, 7.6), (5.4, 14, 10.4), 'gewebe'); t.q((10.6, 11.4, 7.4), (11.6, 13.6, 10), 'gewebe'); t.q((6.4, 9, 7.6), (9.4, 10, 10.6), 'gewebe')


def beutesimulator(m):
    # Käfig, darin dreht sich ein Tier aus Licht
    m.q((0, 0, 0), (16, 3, 16), 'farbe'); m.walze('y', (8, 9), 3, 4.4, 12, 'stahl', kappe='kappe:#2b2e36,#8dff6a'); m.walze('y', (8, 9), 4.4, 4.7, 10, 'lack:#23463a', kappe='kappe:#1d3a30')
    for x in (.4, 14):
        for z in (2, 14): m.q((x, 3, z), (x + 1.6, 19, z + 1.6), 'farbe')
    m.q((2, 4.8, 15), (14, 19, 15.4), 'gitter', nur='ns'); m.q((.9, 3, 3.6), (1.3, 19, 14), 'gitter', nur='we'); m.q((14.7, 3, 3.6), (15.1, 19, 14), 'gitter', nur='we')
    m.q((0, 19, 1.6), (16, 21, 16), 'farbe', u='licht'); m.q((4, 21, 5), (12, 22.4, 13), 'stahl', o='lauflicht'); m.walze('y', (13.4, 13.4), 21, 26, 1, 'blech'); m.q((12.6, 26, 12.6), (14.2, 27.4, 14.2), 'licht:#ff6a5a')
    m.pult(5, 3, 0, w=6, h=1.6, tiefe=2.6, schirm='punkte')
    t = m.teil('lichttier', 'drehen', 'y', (8, 10, 9), tempo=50, leuchtet=True); h = 'holo'
    t.q((5.8, 8.6, 6), (10.2, 13, 12.6), h); t.q((6.2, 11, 3.2), (9.8, 14.8, 6), h); t.q((7, 11.4, 2.4), (9, 12.8, 3.2), 'glatt:#ffffff')
    t.q((6.6, 12.8, 3), (7.4, 13.8, 3.2), 'flach:#0c2018'); t.q((8.6, 12.8, 3), (9.4, 13.8, 3.2), 'flach:#0c2018')
    for x in (5.9, 8.7):
        for z in (6.4, 10.8): t.q((x, 5.4, z), (x + 1.4, 8.6, z + 1.4), h)


def algentank(m):
    # Reihe leuchtend grüner Röhren zwischen zwei Sammlern
    m.q((0, 0, 0), (16, 3, 16), 'farbe'); m.q((0, 3, 5), (16, 6, 13), 'stahl'); m.q((0, 20, 5), (16, 22.6, 13), 'farbe')
    for x in (2.2, 6.1, 10, 13.9): m.walze('y', (x, 7.4), 6, 20, 3, 'fluessig:#4ae04a')
    for x in (4.1, 8, 11.9): m.walze('y', (x, 11), 6, 20, 2.8, 'fluessig:#2fc26a')
    m.q((0, 12.4, 5.6), (16, 13.4, 5.8), 'blech') ; m.q((1, 22.6, 8), (3, 25, 10), 'messing'); m.q((1.4, 25, 8.4), (13, 26.2, 9.6), 'laengs:#c06a3c'); m.q((13, 22.6, 8), (15, 26.8, 10), 'ringe:#c06a3c,3')
    m.pult(5, 3, .6, w=6, h=1.4, tiefe=2.8, schirm='blatt'); m.q((.6, 3, 1.4), (4.4, 6.4, 5), 'glatt:#4a4d55', n='ventilator'); m.q((11.8, 3, 1.4), (15.4, 5, 5), 'blech', o='fluessig:#4ae04a')


def pilzkeller(m):
    # Regal mit Pilzen auf drei Böden, feuchter Nebel
    m.q((0, 0, 0), (16, 2, 16), 'farbe'); m.q((0, 2, 14.4), (16, 24, 16), 'ziegel:#6a6258')
    for x in (0, 14.4): m.q((x, 2, 3.4), (x + 1.6, 24, 5), 'holz')
    m.q((0, 24, 3), (16, 26, 16), 'farbe', u='licht:#b08aff')
    for y in (4, 14): m.q((1.2, y, 4), (14.8, y + 1.6, 14.4), 'holz', o='erde:#4a3a2c')
    def pilz(x, y, z, g, f, h): m.q((x - .8, y, z - .8), (x + .8, y + h, z + .8), 'glatt:#f0e4cc'); m.q((x - g, y + h, z - g), (x + g, y + h + 1.6, z + g), 'hut:' + f); m.q((x - g + .8, y + h + 1.6, z - g + .8), (x + g - .8, y + h + 2.6, z + g - .8), 'hut:' + f)
    pilz(4.4, 5.6, 8.4, 2.3, '#d8342a', 3.4); pilz(8.6, 5.6, 6.4, 1.6, '#c08a50', 1.6); pilz(12, 5.6, 8.6, 2, '#58d8c8', 3)
    pilz(3.8, 15.6, 7, 1.7, '#58d8c8', 2); pilz(8, 15.6, 8.6, 2.4, '#d8342a', 4); pilz(12.2, 15.6, 6.8, 1.8, '#c08a50', 2.4)
    m.q((3, 24 - .6, 5.4), (13, 24, 6.4), 'licht:#b08aff'); m.tafel(5, 3.4, 3.2, w=6, h=4, schirm='temperatur'); m.q((4.6, 2, 3.2), (11.4, 8, 3.9), 'stahl')
    n = m.teil('nebel', 'heben', 'x', (8, 9, 6), tempo=6, weg=1.6, item=False); n.q((2, 5.6, 5.6), (12, 9.6, 5.6), 'nebel', nur='ns'); n.q((3, 15.6, 5.2), (13, 19, 5.2), 'nebel', nur='ns')


def gaertank(m):
    # Bauchiges Holzfass mit Zapfhahn und blubberndem Gärröhrchen
    m.q((0, 0, 0), (16, 2, 16), 'farbe')
    for z in (4, 11.6): m.q((1, 2, z), (15, 5, z + 2.4), 'farbe'); m.q((1, 5, z), (3.4, 7.6, z + 2.4), 'farbe'); m.q((12.6, 5, z), (15, 7.6, z + 2.4), 'farbe')
    m.walze('z', (8, 11), 3, 5.4, 11.4, 'daube', kappe='daube'); m.walze('z', (8, 11), 5.4, 13, 13, 'daube', kappe='kappe:#8f6a3e'); m.walze('z', (8, 11), 13, 15.4, 11.4, 'daube')
    for z, d in ((2.8, 12), (5.6, 13.5), (11.8, 13.5), (14.8, 12)): m.walze('z', (8, 11), z, z + .9, d, 'stahl', kappe='leer' if z > 3 else 'leer')
    m.q((7, 6.4, .8), (9, 8, 3), 'messing'); m.q((7.4, 5, .8), (8.6, 6.4, 2), 'messing'); m.q((6.6, 8, 1.2), (9.4, 8.8, 2.2), 'glatt:#c8322a'); m.walze('y', (8, 1.6), 2, 4, 2, 'fluessig:#e0a838')
    m.walze('y', (8, 9), 17.2, 19, 3, 'gummi'); m.q((7.4, 19, 8.4), (8.6, 22, 9.6), 'glas:#e0fff0'); m.q((6.4, 22, 7.4), (9.6, 26, 10.6), 'fluessig:#8fe8c0', o='glatt:#dff4ea')
    m.tafel(9.6, 11, 2.8, w=4.6, h=4, schirm='kreis', d=.8); m.q((3.2, 11, 2.2), (6.8, 14.6, 2.8), 'zeiger')
    t = m.teil('schwimmer', 'heben', 'y', (8, 27, 9), tempo=40, weg=-.8); t.q((7, 26, 8), (9, 27.4, 10), 'glatt:#e8452c')
