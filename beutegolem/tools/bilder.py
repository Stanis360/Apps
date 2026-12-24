"""Malt die Hintergründe der Gebiete, 128 x 72 Pixel und seitlich nahtlos."""
import numpy as np

W, H = 128, 72
GROUND = 60


def rgb(code):
    return np.array([int(code[i:i + 2], 16) for i in (1, 3, 5)], float)


class Bild:
    def __init__(self, seed, sky):
        self.rng = np.random.RandomState(seed)
        stops = [rgb(c) for c in sky]
        y = np.linspace(0, len(stops) - 1.001, GROUND + 4)
        rows = [stops[int(v)] * (1 - v % 1) + stops[int(v) + 1] * (v % 1) for v in y]
        rows += [rows[-1]] * (H - len(rows))
        self.p = np.repeat(np.array(rows)[:, None], W, 1)
        # Grobes Raster statt glattem Verlauf, das passt besser zu Minecraft
        dither = np.indices((H, W)).sum(0) % 2
        self.p = np.round(self.p / 9 + dither[..., None] * .5 - .25) * 9

    def set(self, x, y, color):
        if 0 <= y < H:
            self.p[int(y), int(x) % W] = rgb(color) if isinstance(color, str) else color

    def rect(self, x, y, w, h, color, noise=0.0):
        c = rgb(color)
        for j in range(int(y), int(y + h)):
            for i in range(int(x), int(x + w)):
                self.set(i, j, c * (1 + noise * (self.rng.rand() - .5)))

    def line(self, base, amp, freqs=(1, 2, 5)):
        x = np.arange(W) / W * 2 * np.pi
        t = sum(np.sin(x * k + self.rng.rand() * 6.3) / (i + 1) for i, k in enumerate(freqs))
        return np.round(base + t * amp).astype(int)

    def hills(self, base, amp, color, top=None, freqs=(1, 2, 5), noise=.06):
        line = self.line(base, amp, freqs)
        for x in range(W):
            for y in range(max(0, line[x]), H):
                c = rgb(top if top and y - line[x] < 2 else color)
                self.p[y, x] = c * (1 + noise * (self.rng.rand() - .5))
        return line

    def ceiling(self, base, amp, color, edge=None, freqs=(2, 3, 7)):
        line = self.line(base, amp, freqs)
        for x in range(W):
            for y in range(0, max(0, line[x])):
                self.p[y, x] = rgb(edge if edge and line[x] - y < 2 else color) * (1 + .06 * (self.rng.rand() - .5))
        return line

    def ground(self, top, body, dark, speck=None):
        self.rect(0, GROUND, W, 2, top, .12)
        for y in range(GROUND + 2, H):
            for x in range(W):
                c = rgb(body if (x // 4 + y // 4 + self.rng.randint(2)) % 3 else dark)
                self.p[y, x] = c * (1 - (y - GROUND) * .022)
        if speck:
            for _ in range(26):
                self.set(self.rng.randint(W), self.rng.randint(GROUND + 3, H), speck)

    def spread(self, n, jitter=6):
        """Gleichmäßig verteilte Stellen mit etwas Zufall."""
        return [int(i * W / n + self.rng.randint(-jitter, jitter + 1)) for i in range(n)]

    def dots(self, n, colors, y0, y1):
        for _ in range(n):
            self.set(self.rng.randint(W), self.rng.randint(y0, y1), colors[self.rng.randint(len(colors))])

    def tree(self, x, base, h, trunk, leaf, light, r=5):
        self.rect(x - 1, base - h, 2, h, trunk, .1)
        for j in range(-r, r - 1):
            w = int(np.sqrt(max(0, r * r - j * j)) * 1.25)
            for i in range(-w, w + 1):
                if self.rng.rand() < .93:
                    self.set(x + i, base - h + j, light if j < -r // 2 + 1 and self.rng.rand() < .6 else leaf)

    def blob(self, x, y, r, color, edge=None, flat=1.0):
        for j in range(-r, r + 1):
            for i in range(-r, r + 1):
                d = np.hypot(i, j / flat)
                if d <= r:
                    self.set(x + i, y + j, edge if edge and d > r - 1.3 else color)

    def spike(self, x, y, h, w, color, light, up=True):
        for j in range(h):
            half = w * (1 - j / h) / 2
            for i in range(int(-half), int(half) + 1):
                self.set(x + i, y - j if up else y + j, light if i < 0 else color)

    def windows(self, x, y, w, h, color, step=4):
        for j in range(int(y), int(y + h), step + 1):
            for i in range(int(x), int(x + w), step):
                if self.rng.rand() < .6:
                    self.rect(i, j, 2, 2, color)


def home():
    b = Bild(1, ['#5fa8e0', '#8cc8ee', '#cdeaf7'])
    for x in b.spread(4, 8):
        y = b.rng.randint(8, 26)
        b.rect(x, y, 16, 3, '#f7fbff')
        b.rect(x + 3, y - 2, 9, 2, '#ffffff')
    for x in (22, 98):
        b.blob(x, 44, 9, '#7a858c', '#5f6a71', .5)
        b.rect(x - 8, 40, 17, 2, '#6fae4b')
        b.tree(x, 40, 8, '#6b4a2e', '#4f9440', '#7cc05a', 4)
    b.ground('#6fb04a', '#8a6242', '#775237', '#a7a39a')
    return b


def meadow():
    b = Bild(2, ['#58a6e4', '#93cdf0', '#dff2f4'])
    b.blob(104, 13, 6, '#fff3b8', '#ffe27a')
    for x in b.spread(3, 9):
        b.rect(x, b.rng.randint(8, 22), 15, 3, '#f8fcff')
    b.hills(42, 5, '#7fb08a', '#93c49a')
    b.hills(50, 3, '#62a052', '#7cba63')
    for x in b.spread(5):
        b.tree(x, 56, 9, '#6b4a2e', '#3f8238', '#69ad4f', 5)
    for x in range(0, W, 8):
        b.rect(x, 53, 1, 7, '#8f6a42')
    b.rect(0, 55, W, 1, '#a57c50')
    b.ground('#77bb4c', '#8a6242', '#775237')
    b.dots(20, ['#ffe14d', '#ff7a6b', '#ffffff'], 58, 61)
    return b


def night():
    b = Bild(3, ['#0b1030', '#172252', '#2c3a72'])
    b.dots(60, ['#ffffff', '#b9c8ff', '#7f90c8'], 0, 38)
    b.rect(94, 8, 11, 11, '#e9edf7')
    b.rect(96, 10, 3, 3, '#c6cfe3')
    b.rect(101, 14, 2, 2, '#c6cfe3')
    b.hills(44, 5, '#1a2548')
    b.hills(51, 3, '#152038')
    for x in b.spread(6):
        b.tree(x, 58, 12, '#1d1a26', '#122a2c', '#1d3f3a', 6)
    for x in b.spread(4, 10):
        b.rect(x, 54, 5, 6, '#59637a', .1)
        b.rect(x + 1, 53, 3, 1, '#6d7890')
        b.rect(x + 2, 55, 1, 4, '#3d465c')
        b.rect(x + 1, 56, 3, 1, '#3d465c')
    b.ground('#2f5a3c', '#3b2f38', '#30262f')
    return b


def caves():
    b = Bild(4, ['#15181f', '#1e232c', '#282f39'])
    b.hills(40, 6, '#262d36', freqs=(2, 3, 5))
    b.ceiling(12, 5, '#3a424c', '#59646f')
    for x in b.spread(9):
        b.spike(x, 11, b.rng.randint(8, 18), 6, '#3a424c', '#55606b', False)
    for x in b.spread(5):
        b.spike(x, GROUND, b.rng.randint(7, 16), 7, '#3f4852', '#5d6974')
    for x in b.spread(5, 9):
        b.rect(x, 0, 1, b.rng.randint(16, 30), '#3f7a3c')
        b.blob(x, 28, 1, '#ffb84a')
    for x, c in zip(b.spread(7, 8), ['#5fe6e0', '#e8c14d', '#ff6a5a', '#5fe6e0', '#e8b08a', '#6a8dff', '#5fe6e0']):
        y = b.rng.randint(36, 56)
        b.rect(x, y, 2, 2, c)
        b.set(x + 3, y + 1, c)
    b.ground('#626d78', '#4b545e', '#3e464f', '#7f8b96')
    return b


def monument():
    b = Bild(5, ['#0c4a78', '#0a3a63', '#082b4c'])
    for x in b.spread(5, 8):
        for j in range(0, 46):
            for i in range(5):
                q = (x + i + j // 3) % W
                b.p[j, q] = b.p[j, q] * 1.13
    b.hills(48, 3, '#0d3f5a')
    for x, h in ((20, 26), (52, 40), (64, 40), (96, 26)):
        b.rect(x, GROUND - h, 9, h, '#3d8f86', .16)
        b.rect(x - 1, GROUND - h - 2, 11, 3, '#6fc4b4', .1)
        b.windows(x + 2, GROUND - h + 6, 6, h - 12, '#d6fff2')
    b.rect(18, GROUND - 14, 90, 14, '#2f766f', .16)
    b.rect(18, GROUND - 16, 90, 2, '#5cb0a2', .1)
    b.rect(57, GROUND - 11, 12, 11, '#0a2a40')
    for x in b.spread(8, 7):
        for k in range(b.rng.randint(8, 18)):
            b.set(x + (k // 3) % 2, GROUND - k, '#3f8f4a')
    b.dots(26, ['#a8e2f5', '#6fb9da'], 4, 56)
    b.ground('#c7bd8e', '#a99f74', '#968c64', '#ded6ac')
    return b


def mansion():
    b = Bild(6, ['#221a35', '#3d2c4e', '#6b4760'])
    b.rect(16, 9, 9, 9, '#e8d9c8')
    b.hills(46, 4, '#1d2430')
    b.rect(34, 20, 62, 40, '#4a3220', .12)
    for x in range(34, 96, 10):
        b.rect(x, 20, 2, 40, '#33210f')
    b.rect(34, 38, 62, 2, '#33210f')
    for i in range(12):
        b.rect(30 + i, 20 - i, 70 - 2 * i, 1, '#5b6169' if i % 3 else '#474d55')
    for x in range(38, 94, 10):
        for y in (25, 43):
            b.rect(x, y, 5, 8, '#ffcf6b' if b.rng.rand() < .7 else '#2b2230')
            b.rect(x + 2, y, 1, 8, '#33210f')
    for x in (6, 22, 104, 118):
        b.tree(x, 58, 17, '#2a1c14', '#1c3324', '#2c4c31', 8)
    b.ground('#3e5a34', '#4a3a2c', '#3c2f24')
    return b


def ancient_city():
    b = Bild(7, ['#04080d', '#07131a', '#0a1f28'])
    b.ceiling(8, 4, '#10181f', '#1b2a33')
    b.hills(44, 4, '#0c1b22')
    for x, h in ((12, 24), (100, 28), (118, 18), (32, 14)):
        b.rect(x, GROUND - h, 7, h, '#252d35', .2)
        b.rect(x - 1, GROUND - h, 9, 2, '#39444e')
    b.rect(46, 20, 36, 5, '#2c353e', .2)
    b.rect(46, 20, 5, 40, '#2c353e', .2)
    b.rect(77, 20, 5, 40, '#2c353e', .2)
    b.rect(51, 25, 26, 35, '#050a0f')
    for x in b.spread(9, 6):
        y = b.rng.randint(30, 58)
        b.rect(x, y, 2, 2, '#39d6e0')
        b.set(x + 1, y - 1, '#a8fbff')
    for x in b.spread(4, 9):
        b.rect(x, 52, 3, 4, '#5be8f0')
        b.rect(x, 51, 3, 1, '#2a333b')
    b.ground('#0e3a44', '#0a2028', '#081820', '#2fb8c4')
    return b


def wastes():
    b = Bild(8, ['#2b0b0b', '#5a1712', '#9a3418'])
    b.ceiling(10, 4, '#4a1716', '#6d2622')
    b.hills(42, 5, '#561a18', '#7a2a22')
    for x in b.spread(3, 8):
        for j in range(8, GROUND):
            b.rect(x, j, 4, 1, '#ff9a2a' if (j + x) % 4 else '#ffd45a')
    b.rect(0, 55, W, 5, '#ff8a1e', .15)
    b.dots(30, ['#ffd45a', '#fff0a0'], 55, 60)
    for x in b.spread(5):
        b.spike(x, GROUND, b.rng.randint(8, 18), 9, '#6a211d', '#8b342c')
    for x in b.spread(4, 9):
        b.rect(x, 9, 6, 4, '#ffd98a')
        b.rect(x + 1, 13, 4, 2, '#ffb84a')
    b.ground('#8a332c', '#6b2421', '#57201c', '#a94a3c')
    return b


def crimson():
    b = Bild(9, ['#1f0508', '#430c14', '#6e1620'])
    b.ceiling(9, 4, '#3a1013', '#5a191c')
    b.hills(44, 4, '#4a0f18')
    for x in b.spread(7, 5):
        h = b.rng.randint(16, 34)
        b.rect(x, GROUND - h, 3, h, '#7a2440', .15)
        r = b.rng.randint(6, 9)
        b.blob(x + 1, GROUND - h, r, '#a01822', '#7c1018', .55)
        for k in range(3):
            b.rect(x - r + 3 + k * 5, GROUND - h + 2, 2, 2, '#ffb35a')
    for x in b.spread(8, 5):
        b.rect(x, 8, 1, b.rng.randint(6, 22), '#c4243a')
    b.dots(40, ['#ff6a6a', '#ff9d8a'], 10, 58)
    b.ground('#b0202c', '#6b2421', '#57201c', '#8a332c')
    return b


def soul_valley():
    b = Bild(10, ['#0d2a33', '#17495a', '#2f7f8c'])
    b.hills(44, 5, '#1c4350')
    b.hills(52, 3, '#2e2620')
    for x in (18, 58, 96):
        for side in (-1, 1):
            for k in range(22):
                a = k / 21 * np.pi * .8
                b.rect(x + side * (12 - 11 * np.sin(a) * .4 - (1 - np.cos(a)) * 4), GROUND - 26 * np.sin(a * .62) - 1, 3, 3, '#e6dfc8', .06)
        b.rect(x - 1, GROUND - 25, 4, 3, '#d3cab0')
    for x in b.spread(6, 8):
        b.spike(x, GROUND, 9, 5, '#29c7d6', '#9df6fb')
        b.spike(x + 1, GROUND, 5, 2, '#e8ffff', '#e8ffff')
    b.dots(36, ['#8be8ef', '#5fc0ca'], 6, 56)
    b.ground('#6a5140', '#54402f', '#463526', '#7d624e')
    return b


def fortress():
    b = Bild(11, ['#1d0606', '#451010', '#8a2a14'])
    b.ceiling(7, 3, '#3a1011', '#571a19')
    b.rect(0, 26, W, 5, '#3b1a20', .16)
    b.rect(0, 24, W, 2, '#54262e', .1)
    for x in range(0, W, 8):
        b.rect(x, 21, 3, 3, '#54262e')
    for x in range(8, W, 32):
        b.rect(x, 31, 8, 29, '#34161c', .16)
        b.rect(x - 2, 31, 12, 3, '#471f27')
        b.rect(x + 3, 38, 2, 6, '#ff9a2a')
    b.rect(0, 54, W, 6, '#ff7a1a', .15)
    b.dots(30, ['#ffd45a', '#fff0a0'], 54, 60)
    b.ground('#54262e', '#3b1a20', '#2f1419', '#6d343d')
    return b


def bastion():
    b = Bild(12, ['#140c12', '#2c1a22', '#5a2a20'])
    b.ceiling(7, 3, '#221920', '#362a32')
    for x, w, h in ((6, 26, 34), (46, 36, 44), (94, 28, 30)):
        b.rect(x, GROUND - h, w, h, '#2a252e', .22)
        b.rect(x - 1, GROUND - h - 2, w + 2, 3, '#433b48', .1)
        b.windows(x + 4, GROUND - h + 7, w - 7, h - 12, '#ffb03a', 6)
        b.rect(x + w // 2 - 4, GROUND - 12, 8, 12, '#120d12')
        for k in range(6):
            b.set(x + b.rng.randint(w), GROUND - b.rng.randint(h), '#ffd45a')
    b.rect(60, 22, 8, 7, '#f0b429')
    b.rect(62, 24, 1, 2, '#2a252e')
    b.rect(65, 24, 1, 2, '#2a252e')
    b.ground('#413946', '#2c2630', '#231e27', '#e0a530')
    return b


def end_sky(seed):
    b = Bild(seed, ['#07050f', '#120d22', '#1f1836'])
    b.dots(90, ['#5a4a80', '#8a78b8', '#3c3058', '#c9b8ee'], 0, 56)
    return b


def floating(b, x, y, r):
    b.blob(x, y, r, '#cfcf92', '#a7a76c', .45)
    b.rect(x - r + 1, y - max(1, r // 4), 2 * r - 1, 2, '#ecebb4', .08)


def end_isles():
    b = end_sky(13)
    for x, h in ((20, 34), (60, 44), (102, 30)):
        b.rect(x, GROUND - h, 7, h, '#2a2140', .2)
        b.rect(x + 1, GROUND - h - 1, 5, 1, '#6a5a94')
        b.rect(x + 2, GROUND - h - 6, 3, 4, '#ff9df0')
        b.set(x + 3, GROUND - h - 7, '#ffffff')
    floating(b, 42, 30, 7)
    floating(b, 86, 22, 9)
    b.ground('#eeedba', '#d8d79c', '#c4c388', '#f7f6cf')
    return b


def chorus_grove():
    b = end_sky(14)
    floating(b, 26, 20, 8)
    floating(b, 100, 27, 9)
    for x in b.spread(7, 5):
        h = b.rng.randint(16, 34)
        b.rect(x, GROUND - h, 3, h, '#7d5a86', .18)
        for k in range(3):
            y = GROUND - b.rng.randint(8, h)
            s = b.rng.choice([-1, 1])
            b.rect(x + (3 if s > 0 else -5), y, 5, 3, '#7d5a86', .18)
            tip = x + (7 if s > 0 else -6)
            b.rect(tip, y - 5, 2, 6, '#7d5a86', .18)
            b.rect(tip - 1, y - 8, 4, 4, '#d9b3e6')
            b.rect(tip, y - 7, 2, 2, '#f6e4ff')
    b.ground('#eeedba', '#d8d79c', '#c4c388', '#f7f6cf')
    return b


def end_city():
    b = end_sky(15)
    for x, w, h in ((14, 12, 38), (48, 16, 52), (92, 13, 42)):
        b.rect(x, GROUND - h, w, h, '#a878a8', .14)
        for y in range(GROUND - h, GROUND, 12):
            b.rect(x - 2, y, w + 4, 3, '#cfa0cf', .08)
        b.rect(x + 1, GROUND - h - 4, w - 2, 4, '#e8e6b2', .08)
        b.windows(x + 3, GROUND - h + 5, w - 5, h - 8, '#ff9df0', 5)
        b.rect(x + w // 2, GROUND - h - 10, 1, 6, '#ffffff')
    b.rect(72, 28, 14, 3, '#8a5f8c')
    b.rect(74, 31, 10, 2, '#6f4a72')
    b.rect(78, 14, 1, 14, '#6f4a72')
    b.rect(73, 16, 11, 8, '#d8c8e6', .06)
    b.ground('#eeedba', '#d8d79c', '#c4c388', '#f7f6cf')
    return b


def void_edge():
    b = end_sky(16)
    for j in range(H):
        for i in range(W):
            d = np.hypot(i - 64, (j - 26) * 1.2)
            if d < 15:
                b.p[j, i] = 0
            elif d < 24:
                a = np.arctan2(j - 26, i - 64)
                k = (1 - (d - 15) / 9) * (.6 + .4 * np.sin(a * 3 + d * .8))
                b.p[j, i] = b.p[j, i] * (1 - k) + rgb('#c79bff' if d > 18 else '#fff0ff') * k
    for x, y, r in ((14, 40, 6), (30, 18, 4), (104, 16, 5), (116, 42, 7)):
        floating(b, x, y, r)
    for x in b.spread(6, 8):
        b.spike(x, GROUND, b.rng.randint(8, 20), 6, '#2a1c4a', '#5b3f94')
    b.ground('#8f7fb8', '#3a2c5c', '#2d2149', '#c79bff')
    return b


ALLE = dict(home=home, meadow=meadow, night=night, caves=caves, monument=monument, mansion=mansion, ancient_city=ancient_city, wastes=wastes,
            crimson=crimson, soul_valley=soul_valley, fortress=fortress, bastion=bastion, end_isles=end_isles, chorus_grove=chorus_grove,
            end_city=end_city, void_edge=void_edge)
