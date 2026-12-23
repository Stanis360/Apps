"""Mischt das Lied wie HeartPlayer.java, damit man es ohne Spiel anhören kann."""
import subprocess, sys, numpy as np
R = 44100; S = sys.argv[1]; ziel = sys.argv[2]
W = {n: np.frombuffer(subprocess.run(['ffmpeg', '-v', 'error', '-i', f'{S}/{n}.ogg', '-f', 'f32le', '-ac', '1', '-ar', str(R), '-'], capture_output=True, check=True).stdout, '<f4') for n in ('chime', 'bass', 'choir', 'sparkle')}
CH = dict(quinte=(0, 7), dur=(0, 4, 7), moll=(0, 3, 7), dur7=(0, 4, 7, 11), moll7=(0, 3, 7, 10), dur9=(0, 2, 4, 7, 11), moll9=(0, 2, 3, 7, 10), penta=(0, 2, 4, 7, 9), leiter=(0, 2, 4, 5, 7, 9, 11), add9=(0, 2, 4, 7), m11=(0, 2, 3, 5, 7, 10))
def k(n, r): return [(r + x) % 12 for x in CH[n]]  # beginnt wie Score.java beim Grundton
teile = [(1, [k('quinte', 0), k('moll', 9)], 2), (2, [k('dur', 0), k('moll7', 9), k('dur7', 5)], 1), (3, [k('dur9', 0), k('moll9', 9), k('penta', 5), k('add9', 7)], 1), (5, [k('leiter', 0), k('m11', 9), k('dur9', 5), k('penta', 7), k('moll9', 2), k('dur7', 0)], 1)]
SP = [1, 0, 1, 1, 1, 0, 1, 0]; st = .3; bars = sum(len(l) * w for _, l, w in teile); x = np.zeros(int(R * (bars * 8 * st + 5)))
def spiel(n, t, v, p):
    w = W[n]; y = np.interp(np.arange(int(len(w) / p)) * p, np.arange(len(w)), w) * v; i = int(t * R); x[i:i + len(y)] += y[:len(x) - i]
t = 0; P = lambda c: 2 ** ((c - 6) / 12)
for stufe, lied, w in teile:
    for ton in lied * w:
        n = len(ton)
        for s in range(8):
            if n >= 4 or SP[s]:
                q = s % (2 * n - 2); v = q if q < n else 2 * n - 2 - q
                spiel('chime', t, .8 if s == 0 else .6 if s == 4 else .42, P(ton[v]) * (2 if s >= 6 and ton[v] < 5 else 1))
            if stufe >= 2 and s == 0: spiel('bass', t, .75, P(ton[0]))
            if stufe >= 3 and s in (0, 1): spiel('choir', t, .3, P(ton[-1] if s == 0 else ton[n // 2]))
            if stufe >= 4 and s in (3, 6): spiel('sparkle', t, .22, P(ton[(1 if s == 3 else 0) % n]))
            if stufe >= 5 and s == 5: spiel('sparkle', t, .18, P(ton[2 % n]))
            t += st
print('Spitze', np.abs(x).max(), 'Dauer', len(x) / R)
subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'f32le', '-ar', str(R), '-ac', '1', '-i', '-', '-b:a', '160k', ziel], input=(x / np.abs(x).max() * .8).astype('<f4').tobytes(), check=True)
