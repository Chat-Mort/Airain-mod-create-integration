# Lot 28 : icônes v2, cristal en diagonale (pointe en haut à droite), facettes : face claire, arête vive, face sombre
import colorsys, math
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from reflets import TEINTES, h, couleur_u
from icones import NOMS, ton
# axe du cristal : de la base (en bas à gauche) à la pointe (en haut à droite)
A, B = np.array([2.5, 13.5]), np.array([13.6, 2.4])
L = np.linalg.norm(B - A); U = (B - A) / L; N = np.array([-U[1], U[0]])   # N pointe vers le bas-droite (côté ombre)
def forme(t, d):
    """Demi-largeur du cristal à la position t le long de l'axe (0 base, L pointe)."""
    if t < -.2 or t > L: return -1
    w = 3.05
    if t > L - 4.2: w *= (L - t) / 4.2                        # pointe
    return w
def gabarit():
    """Bandes diagonales : c = x + y traverse la largeur (petit = côté lumière), a = x − y suit l'axe (grand = pointe).
    Deux pans le long du cristal : le pan de la pointe, plus clair, et le pan de la base, plus sombre, séparés par une arête."""
    POINTE = {11: '2', 12: '4', 13: '5', 14: '5', 15: '4', 16: '3', 17: '2', 18: '1', 19: '0'}
    BASE   = {11: '2', 12: '3', 13: '4', 14: '5', 15: '3', 16: '2', 17: '1', 18: '1', 19: '0'}
    AMIN, AMAX, ARETE = -14, 13, 0
    g = [['.'] * 16 for _ in range(16)]; tt = [[0] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            c, a = x + y, x - y
            if c not in POINTE or a < AMIN: continue
            if abs(c - 15) * 2 > AMAX - a: continue                             # pointe effilée (marches de 3 pixels)
            if abs(c - 15) > a - AMIN: continue                                  # talon taillé en pointe courte                                  # pointe : arêtes droites, coin en haut à droite
            # l'arête entre les deux pans est un peu oblique (elle suit la lumière)
            k = (POINTE if a > ARETE + (c - 15) // 2 else BASE)[c]
            if a == ARETE + (c - 15) // 2 + 1 and 12 <= c <= 17: k = str(min(5, int(k) + 1))   # liseré clair de l'arête
            if abs(c - 15) * 2 > AMAX - a - 2 and abs(c - 15) * 2 <= 8: k = '0' if c > 15 else '2' if c < 15 else '5'   # arêtes de la pointe, éclat au sommet
            if abs(c - 15) >= a - AMIN - 1: k = '0' if c >= 15 else '1'         # arêtes du talon, dans l'ombre
            g[y][x] = k; tt[y][x] = (a - AMIN) / (AMAX + 2 - AMIN)
    return g, tt
G, T = gabarit()
def base(nom, t):
    if nom in TEINTES: return h(TEINTES[nom])
    if nom == 'eclipse':                       # pointe blanche lumineuse -> gris -> base noire
        v = .1 + .88 * t ** .9; return np.array([v, v, v * 1.02]).clip(0, 1)
    if nom == 'prism': return np.array(colorsys.hsv_to_rgb(.85 * (1 - t), .62, 1))
    return couleur_u(nom, (1 - t) * .5)
def icone(nom):
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            ch = G[y][x]
            if ch == '.': continue
            c = ton(base(nom, T[y][x]), int(ch))
            im.putpixel((x, y), tuple(int(v * 255) for v in c) + (255,))
    return im
if __name__ == '__main__':
    print('\n'.join(''.join(r) for r in G))
    F = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 12)
    W = 10 * 84 + 10; p = Image.new('RGB', (W, 2 * 112 + 70), (139, 139, 139)); d = ImageDraw.Draw(p)
    for i, n in enumerate(NOMS):
        x, y = 10 + (i % 10) * 84, 10 + (i // 10) * 112
        d.rectangle((x, y, x + 67, y + 67), fill=(55, 55, 55)); d.rectangle((x + 2, y + 2, x + 67, y + 67), fill=(150, 150, 150))
        ic = icone(n).resize((64, 64), Image.NEAREST); p.paste(ic, (x + 2, y + 2), ic)
        d.text((x, y + 72), n.replace('_', ' ').title(), fill='white', font=F)
    d.text((10, 2 * 112 + 12), 'Actual size:', fill='white', font=F)
    for i, n in enumerate(NOMS):
        ic = icone(n).resize((32, 32), Image.NEAREST); p.paste(ic, (100 + i * 36, 2 * 112 + 8), ic)
    p.save('glint_crystal_icons_v2.png')
