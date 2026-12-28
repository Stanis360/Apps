"""Halle 9, hochtechnik: Licht, Leere, Kälte, Felder."""
CY, VI = '#7cf4ff', '#d89bff'


def laserschneider(m):
    # Portal mit Laserkopf, die Stahlplatte fährt unter dem Strahl hindurch
    m.q((0, 0, 0), (16, 3, 16), 'farbe'); m.q((0, 3, 2.6), (16, 6, 15.6), 'stahl', o='lueftung'); m.q((0, 6, 7), (2, 19, 11), 'farbe'); m.q((14, 6, 7), (16, 19, 11), 'farbe'); m.q((0, 19, 6), (16, 22.4, 12), 'glatt:#dfe3ee', n='lauflicht:' + CY)
    m.q((5, 17, 6.4), (11, 19, 11.6), 'stahl'); m.walze('y', (8, 9), 13, 17, 4, 'glatt:#dfe3ee'); m.walze('y', (8, 9), 11.6, 13, 2.4, 'messing'); m.q((4, 22.4, 7), (12, 25, 11), 'farbe', o='ventilator'); m.q((12, 22.4, 8), (13.4, 24, 10), 'licht:' + CY)
    m.pult(5, 3, 0, w=6, h=1, tiefe=2.5, schirm='kreis,' + CY); m.q((2, 6, 7), (2.6, 10, 11), 'licht:' + CY, nur='e'); m.q((13.4, 6, 7), (14, 10, 11), 'licht:' + CY, nur='w')
    t = m.teil('platte', 'heben', 'x', (8, 7, 9), tempo=8, weg=3); t.q((2.7, 6.3, 3.4), (10.4, 7.2, 14.6), 'schnittblech:' + CY)
    s = m.teil('strahl', 'fest', leuchtet=True); s.q((7.5, 6, 8.5), (8.5, 11.6, 9.5), 'strahl:' + CY); s.kreuz(8, 7.2, 9, 5, 3, 'funken:' + CY)


def vakuumkammer(m):
    # Kugelige Kammer mit Bullaugen und Flanschen, Turbopumpe darunter
    m.q((0, 0, 0), (16, 2, 16), 'farbe')
    for x in (1.4, 12.2): m.q((x, 2, 4), (x + 2.4, 9, 6.4), 'stahl'); m.q((x, 2, 12), (x + 2.4, 9, 14.4), 'stahl')
    c = (8, 9.2)
    for y, y2, d in ((9, 11, 11), (11, 17, 13), (17, 19, 11), (19, 21, 8)): m.walze('y', c, y, y2, d, 'glatt:#d3d9e6', kappe='kappe:#d3d9e6')
    m.walze('z', (8, 14), 1.6, 3, 7.6, 'glatt:#8f97ac', kappe='kappe:#8f97ac'); m.q((5.8, 11.8, 1.3), (10.2, 16.2, 1.6), 'fluessig:' + VI, ohne='s')
    m.walze('x', (14, 9.2), 14.2, 15.9, 5, 'glatt:#8f97ac', kappe='kappe:#8f97ac,#3b3f63'); m.walze('x', (14, 9.2), .1, 1.8, 5, 'glatt:#8f97ac', kappe='kappe:#8f97ac,#3b3f63')
    m.walze('y', c, 21, 23.4, 5, 'farbe', kappe='kappe:#3b3f63'); m.q((7.2, 23.4, 8.4), (8.8, 26, 10), 'messing'); m.q((4.4, 7, 5.6), (11.6, 9, 12.8), 'glatt:#d3d9e6'); m.q((5.8, 2, 7), (10.2, 7, 11.4), 'rippen:#6a6f8a')
    m.pult(9.6, 2, 0, w=6, h=1.4, tiefe=2.4, schirm='temperatur'); m.q((1, 2, .8), (4.6, 5, 3), 'stahl', n='zeiger')
    t = m.teil('ventil', 'drehen', 'y', (8, 26.4, 9.2), tempo=60); t.q((5, 26, 8.7), (11, 27, 9.7), 'glatt:#c8322a'); t.q((7.5, 26.05, 6.2), (8.5, 26.95, 12.2), 'glatt:#c8322a')


def kaeltekammer(m):
    # Goldener Kronleuchter eines Kryostaten im offenen Gestell
    m.q((0, 0, 0), (16, 3, 16), 'farbe'); m.walze('y', (8, 9), 3, 5, 11, 'eis', kappe='eis')
    for x in (.4, 13.8):
        for z in (2.6, 14): m.q((x, 3, z), (x + 1.8, 24, z + 1.8), 'glatt:#dfe3ee')
    m.q((0, 24, 2), (16, 28, 16), 'farbe', n='farbe'); m.q((3, 25, 1.7), (13, 26.6, 2), 'lauflicht:' + CY, ohne='s'); m.walze('y', (8, 9), 21.6, 24, 10.4, 'eis')
    g = 'glatt:#e8b848'; k = 'kappe:#e8b848'; c = (8, 9)
    m.walze('y', c, 18.4, 19.4, 9.4, g, kappe=k); m.walze('y', c, 14.2, 15.2, 7.6, g, kappe=k); m.walze('y', c, 10.2, 11.2, 5.8, g, kappe=k)
    for x, z, y1, y2 in ((5, 7, 19.4, 21.6), (10.2, 7, 19.4, 21.6), (7.6, 11.6, 19.4, 21.6), (5.6, 7.4, 15.2, 18.4), (9.6, 7.4, 15.2, 18.4), (7.6, 11, 15.2, 18.4), (6.4, 7.8, 11.2, 14.2), (9, 7.8, 11.2, 14.2)): m.q((x, y1, z), (x + .8, y2, z + .8), 'spule:#d08a4a')
    m.q((6.6, 7.4, 7.6), (9.4, 10.2, 10.4), 'glatt:#dfe3ee', n='licht:' + CY, e='licht:' + CY, w='licht:' + CY)
    m.pult(5, 3, 0, w=6, h=1, tiefe=2.5, schirm='temperatur,' + CY)
    n = m.teil('reif', 'heben', 'y', (8, 6, 9), tempo=8, weg=1.4, item=False); n.q((2.4, 5.2, 4), (13.6, 5.2, 14), 'nebel', nur='ou'); n.q((3, 5.2, 4), (13, 8.4, 4), 'nebel', nur='ns')


def teilchenring(m):
    # Stehender Beschleunigerring, das Licht läuft im Kreis
    m.q((0, 0, 1), (16, 3, 16), 'farbe'); m.q((3, 3, 7), (13, 6, 13), 'stahl'); m.q((0, 3, 7), (2.6, 9, 13), 'farbe'); m.q((13.4, 3, 7), (16, 9, 13), 'farbe'); o = (8, 14, 10)
    for w in (0, 45):
        d = ('z', w, o); e = w / 1500
        for a, b in (((4.65, 19.8), (11.35, 22)), ((4.65, 6), (11.35, 8.2)), ((0.02, 10.65), (2.2, 17.35)), ((13.8, 10.65), (15.98, 17.35))): m.q((a[0], a[1], 7.6 + e), (b[0], b[1], 12.4 - e), 'glatt:#7f88b8' if w else 'glatt:#dfe3ee', dreh=d)
    for a, b in (((6.4, 19.4), (9.6, 23)), ((-.0 + 0, 12.4), (2.4, 15.6)), ((13.6, 12.4), (16, 15.6))): m.q((a[0], a[1], 7), (b[0], b[1], 13), 'spule:#c06a3c')
    m.walze('z', (8, 14), 8.6, 11.4, 5, 'glatt:#3b3f63', kappe='fluessig:' + VI); m.q((7.4, 6, 9.4), (8.6, 11.6, 10.6), 'stahl')
    m.pult(5, 3, 1, w=6, h=1, tiefe=2.6, schirm='atom')
    t = m.teil('teilchen', 'drehen', 'z', o, tempo=540, leuchtet=True)
    for w, l in ((0, VI), (45, CY)):
        t.q((5.6, 18.2, 8.4), (10.4, 19.6, 11.6), 'licht:' + l, dreh=('z', w, o)); t.q((5.6, 8.4, 8.4), (10.4, 9.8, 11.6), 'licht:' + l, dreh=('z', w, o))


def materiedrucker(m):
    # Offener Lichtrahmen, ein Ring baut den Würfel Schicht für Schicht auf
    m.q((0, 0, 0), (16, 3, 16), 'farbe'); m.q((1.4, 3, 2.6), (14.6, 5, 15.4), 'stahl', o='lochblech:#565c7c'); m.q((3.6, 5, 4.6), (12.4, 5.6, 13.4), 'licht:' + VI, o='flach:#20222e')
    for x in (.4, 14):
        for z in (2.2, 14.2): m.q((x, 3, z), (x + 1.6, 23, z + 1.6), 'glatt:#dfe3ee'); m.q((x + .4, 6, z - .3 if z < 8 else z + 1.6), (x + 1.2, 22, z if z < 8 else z + 1.9), 'lauflicht:' + VI + ',1', nur='nweou' if z < 8 else 'sweou')
    m.q((0, 23, 1.8), (16, 26, 16), 'farbe', u='licht:' + VI, o='lueftung:#3b3f63'); m.q((6, 21, 7), (10, 23, 11), 'messing')
    m.q((4.6, 5.6, 5.6), (11.4, 10, 12.4), 'metall:#e8b848'); m.q((4.6, 10, 5.6), (11.4, 14, 12.4), 'holo:' + VI); m.pult(5, 3, 0, w=6, h=1, tiefe=2.4, schirm='atom')
    t = m.teil('ring', 'heben', 'y', (8, 8, 9), tempo=16, weg=9); f = 'licht:' + CY
    t.q((2.4, 8.4, 3.6), (13.6, 9.6, 4.6), f); t.q((2.4, 8.4, 13.4), (13.6, 9.6, 14.4), f); t.q((2.4, 8.4, 4.6), (3.4, 9.6, 13.4), f); t.q((12.6, 8.4, 4.6), (13.6, 9.6, 13.4), f)


def plasmaschneider(m):
    # Waagerechter Brenner schneidet ein drehendes Stahlrohr
    m.q((0, 0, 0), (16, 3, 16), 'farbe'); m.walze('y', (5.6, 8.6), 3, 5, 9.6, 'stahl', kappe='kappe:#2b2e36'); m.q((12, 3, 6), (16, 20, 13), 'farbe', n='warn'); m.q((12, 20, 5), (16, 22, 14), 'stahl', o='lueftung')
    m.q((11, 11, 7), (12, 16, 11), 'blech'); m.walze('x', (13.4, 8.9), 9.8, 13, 3.6, 'glatt:#dfe3ee', kappe='kappe:#c06a3c'); m.walze('x', (13.4, 8.9), 9, 9.8, 2, 'kupfer')
    m.q((13, 16.4, 4), (14.6, 18, 6), 'glatt:#e8452c'); m.q((13.2, 4, 4), (14.4, 16.4, 5.2), 'spule:#e8452c'); m.pult(9.6, 3, 0, w=6, h=1.2, tiefe=2.6, schirm='temperatur')
    m.q((.6, 3, .6), (3.4, 9, 3), 'glatt:#8a5cd8', o='messing'); m.q((3.8, 3, .6), (6.4, 8, 3), 'glatt:#4a9ad0', o='messing')
    t = m.teil('rohr', 'drehen', 'y', (5.6, 14, 8.6), tempo=50); c = (5.6, 8.6); t.walze('y', c, 5.1, 12.8, 7, 'laengs:#9aa3b4', kappe='kappe:#9aa3b4,#16181f'); t.walze('y', c, 12.8, 14, 6.6, 'glut'); t.walze('y', c, 14, 22, 7, 'laengs:#9aa3b4', kappe='kappe:#9aa3b4,#16181f')
    s = m.teil('plasma', 'fest', leuchtet=True); s.q((7.6, 13, 8.4), (9, 13.8, 9.4), 'strahl:#b08aff'); s.q((9.2, 10.6, 5), (9.2, 16.4, 12), 'funken:#d0b8ff', nur='we')
    m.spiegle()


def magnetpresse(m):
    # Zwei gewaltige Kupferspulen pressen im Magnetfeld
    m.q((0, 0, 0), (16, 3, 16), 'farbe')
    for x in (0, 14):
        for z in (1.6, 14): m.q((x, 3, z), (x + 2, 25, z + 2), 'glatt:#5a6090')
    m.q((0, 25, 1.4), (16, 28, 16), 'farbe', n='farbe'); m.q((5, 25.8, 1), (11, 27.2, 1.4), 'lauflicht')
    c = (8, 8.8); m.walze('y', c, 3, 8, 11.6, 'spule:#d07a3a', kappe='kappe:#d07a3a'); m.walze('y', c, 8, 9, 7, 'glatt:#dfe3ee'); m.walze('y', c, 9, 10, 3.6, 'glatt:#e8b848')
    m.pult(5, 3, 0, w=6, h=1, tiefe=2.4, schirm='kurve')
    t = m.teil('spule', 'heben', 'y', (8, 18, 8.8), tempo=18, weg=-2.4); t.walze('y', c, 15.6, 20.6, 11.6, 'spule:#d07a3a', kappe='kappe:#d07a3a'); t.walze('y', c, 14.4, 15.6, 7, 'glatt:#dfe3ee'); t.walze('y', c, 20.6, 27, 4, 'glatt:#dfe3ee')
    f = m.teil('feld', 'fest', leuchtet=True); f.kreuz(8, 9.2, 8.8, 12, 6, 'feldlinien')


def nanodrucker(m):
    # Drei Säulen, drei Arme, eine Spitze: Deltadrucker über leuchtender Platte
    m.q((0, 0, 0), (16, 3, 16), 'farbe'); m.walze('y', (8, 8.8), 3, 5, 11, 'stahl', kappe='kappe:#2b2e36'); m.walze('y', (8, 8.8), 5, 5.8, 8.4, 'glatt:#dfe3ee', kappe='lauflicht:' + CY)
    s = ((7, 13.8), (.8, 3), (13.2, 3))
    for x, z in s: m.q((x, 3, z), (x + 2, 25, z + 2), 'glatt:#dfe3ee')
    m.q((6, 25, 2.4), (10, 27, 16), 'farbe'); m.q((.4, 25.1, 2.6), (15.6, 26.9, 5.6), 'farbe'); m.walze('y', (8, 8.8), 24.6, 27.4, 6, 'stahl', kappe='kappe:#3b4048,' + CY)
    m.q((6.6, 5.8, 7.4), (9.4, 6.6, 10.2), 'kristall:#7cd4ff'); m.q((7.2, 6.6, 8), (8.8, 7.6, 9.6), 'kristall:#7cd4ff'); m.pult(5, 3, 0, w=6, h=1, tiefe=2.4, schirm='atom,' + CY)
    t = m.teil('kopf', 'heben', 'y', (8, 14, 8.8), tempo=24, weg=2.6); t.walze('y', (8, 8.8), 11, 12.4, 5, 'messing'); t.q((7.3, 9.4, 8.1), (8.7, 11, 9.5), 'stahl'); t.q((7.7, 8.2, 8.5), (8.3, 9.4, 9.1), 'strahl:' + CY)
    for x, z in s: t.q((x - .4, 17.6, z - .4), (x + 2.4, 20, z + 2.4), 'glatt:#8a5cd8')
    t.q((7.4, 11.4, 9), (8.6, 12.4, 17.5), 'blech', dreh=('x', -45, (8, 12, 9))); o = (8, 12, 8.8); t.q((7.6, 12, 4), (8.4, 21, 4.8), 'blech', dreh=('z', 45, (8, 12, 4.4))); t.q((7.6, 12, 4), (8.4, 21, 4.8), 'blech', dreh=('z', -45, (8, 12, 4.4))); t.q((7, 11.2, 3.8), (9, 12.4, 6.6), 'blech')
