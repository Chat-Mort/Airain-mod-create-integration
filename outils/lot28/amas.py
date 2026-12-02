# Lot 28 : cristaux en amas (plusieurs prismes qui partent d'un même talon), pour ne pas ressembler à l'éclat vanilla
import math
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from cristal3 import base as base3, NOMS, ton
LUMIERE = np.array([-1, -1]) / math.sqrt(2)          # lumière venant du haut gauche
class Prisme:
    def __init__(s, x0, y0, angle, longueur, largeur, pointe=None):
        s.o = np.array([x0, y0], float); a = math.radians(angle)
        s.d = np.array([math.cos(a), -math.sin(a)])      # axe (angle compté depuis la droite, vers le haut)
        n = np.array([-s.d[1], s.d[0]])
        s.n = n if n @ LUMIERE > 0 else -n               # normale vers la lumière
        s.L, s.w = longueur, largeur; s.p = pointe or largeur * 1.3
    def local(s, x, y):
        q = np.array([x + .5, y + .5]) - s.o
        return q @ s.d, q @ s.n
    def dedans(s, x, y):
        u, v = s.local(x, y)
        if u < 0 or u > s.L: return False
        lim = s.w if u < s.L - s.p else s.w * (s.L - u) / s.p
        return abs(v) <= lim + .05
    def ton(s, x, y):
        u, v = s.local(x, y)
        if u > s.L - s.p:                                 # pointe : pan éclairé, arête, pan à l'ombre
            return 5 if abs(v) < .5 else 4 if v > 0 else 2
        r = s.w * .38
        if abs(v - r) < .5: k = 5                         # arête vive (face éclairée / face avant)
        elif v > r: k = 4                                 # face éclairée
        elif v > -r: k = 3                                # face avant
        elif abs(v + r) < .5: k = 2                       # arête d'ombre
        else: k = 1                                       # face à l'ombre
        if u < 1.6: k = max(1, k - 1)                     # talon dans l'ombre
        return k
def composer(prismes):
    """Du fond vers l'avant : chaque prisme recouvre les précédents ; son contour reste visible par-dessus."""
    T = [[None] * 16 for _ in range(16)]
    for P in prismes:
        for y in range(16):
            for x in range(16):
                if not P.dedans(x, y): continue
                bord = any(not (0 <= x + dx < 16 and 0 <= y + dy < 16) or not P.dedans(x + dx, y + dy)
                           for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                T[y][x] = 0 if bord else P.ton(x, y)
    return T
VARIANTES = {
    # A : deux cristaux en V depuis le même talon, le grand en diagonale, le second plus redressé derrière
    'A': [Prisme(3.2, 13.2, 72, 11.5, 2.1), Prisme(2.4, 13.6, 45, 15.2, 2.9)],
    # B : grand cristal en diagonale + deux petits au pied, de part et d'autre
    'B': [Prisme(4.0, 14.2, 85, 7.0, 1.7), Prisme(2.0, 12.0, 8, 7.5, 1.7), Prisme(2.6, 13.4, 45, 14.6, 2.7)],
    # C : trois cristaux en éventail depuis le talon
    'C': [Prisme(3.0, 13.5, 78, 10.5, 1.9), Prisme(2.5, 13.0, 15, 10.5, 1.9), Prisme(2.6, 13.4, 45, 14.8, 2.6)],
}
def icone(T, nom):
    plein = [(x, y) for y in range(16) for x in range(16) if T[y][x] is not None]
    vides = [(x, y) for y in range(-1, 17) for x in range(-1, 17) if not (0 <= x < 16 and 0 <= y < 16) or T[y][x] is None]
    D = {(x, y): min(math.hypot(x - a, y - b) for a, b in vides) for x, y in plein}
    m = max(D.values())
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for (x, y) in plein:
        k = T[y][x]; bord = 1 - (D[(x, y)] - 1) / (m - 1)
        b = base3(nom, bord ** (2.2 if nom == 'eclipse' else 1.4))
        if nom == 'eclipse' and bord < .55: k = max(k, 2)
        lum = b @ np.array([.3, .59, .11])
        if lum > .85 and nom != 'eclipse': b = b * (1 - (lum - .85) * .7)
        im.putpixel((x, y), tuple(int(v * 255) for v in np.clip(ton(b, k), 0, 1)) + (255,))
    return im
if __name__ == '__main__':
    import sys
    for k, ps in VARIANTES.items():
        T = composer(ps); print(k)
        for y in range(16): print(''.join('.' if T[y][x] is None else str(T[y][x]) for x in range(16)))
