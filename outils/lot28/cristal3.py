# Lot 28 : cristal v3 d'après le croquis de Liam (contours) : prisme couché en diagonale, dessus carré en haut à droite,
# arête proche qui sépare la face claire (haut gauche) de la face sombre (bas droite)
import colorsys, math, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from reflets import TEINTES, h
from icones import ton, NOMS
C = ["................",
     "........#######.",
     ".......#......#.",
     "......##......#.",
     ".....#.#......#.",
     "....#...#.....#.",
     "...#....#.....#.",
     "..#.....###...#.",
     ".#.....#...###..",
     ".#....#.....#...",
     ".#...#.....#....",
     ".#..#.....#.....",
     ".#.#.....#......",
     ".##.....#.......",
     ".#######........",
     "................"]
def remplir(g, x, y, v):
    pile = [(x, y)]
    while pile:
        x, y = pile.pop()
        if not (0 <= x < 16 and 0 <= y < 16) or g[y][x] != '.': continue
        g[y][x] = v; pile += [(x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)]
g = [list(r) for r in C]
remplir(g, 11, 4, 'D')      # dessus carré
remplir(g, 3, 9, 'L')       # face claire
remplir(g, 8, 10, 'S')      # face sombre
# traits intérieurs : arête proche (face claire / face sombre) et bords du dessus
ARETE = {(7, 8), (6, 9), (5, 10), (4, 11), (3, 12), (2, 13)}
DESSUS_G = {(7, 3), (7, 4), (8, 5), (8, 6), (8, 7)}     # dessus / face claire
DESSUS_B = {(9, 7), (10, 7)}                             # dessus / face sombre
def tons():
    t = [[None] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            v = g[y][x]
            if v == '.': continue
            if (x, y) in ARETE: k = 5 if 13 <= x + y <= 15 else 4          # arête vive au milieu, adoucie aux deux bouts
            elif (x, y) in DESSUS_G: k = 4                                  # bords du dessus fondus dans le dessus (pas de trait)
            elif (x, y) in DESSUS_B: k = 3
            elif v == '#': k = 0
            elif v == 'D': k = 5 if (x + y <= 10) else 4 if x + y <= 17 else 3   # dessus : petit éclat en haut à gauche, ombre douce en bas à droite
            elif v == 'L':
                # face claire : liseré lumineux contre le bord haut gauche, plus terne vers le talon
                k = 4 if g[y][x - 1] == '#' or g[y - 1][x] == '#' else 3
                if x - y <= -10: k -= 1
            else:
                # face sombre : ton moyen, liseré d'ombre contre le bord bas droite
                k = 1 if g[y][x + 1] == '#' or g[y + 1][x] == '#' else 2
            t[y][x] = k
    return t
T = tons()
# distance au bord (0 = cœur, 1 = bord) pour les dégradés des spéciaux
plein = np.array([[T[y][x] is not None for x in range(16)] for y in range(16)])
vides = [(x, y) for y in range(-1, 17) for x in range(-1, 17) if not (0 <= x < 16 and 0 <= y < 16) or not plein[y, x]]
D = np.zeros((16, 16))
for y in range(16):
    for x in range(16):
        if plein[y, x]: D[y, x] = min(math.hypot(x - a, y - b) for a, b in vides)
BORD = 1 - (D - 1) / (D.max() - 1)
DEG = {'ember': ['ffd23a', 'ff8a1e', 'ff3b1a', 'b3121a'], 'abyss': ['b8f4ff', '3ab3da', '2050d8', '101e7a'],
       'aurora': ['ffb3e0', 'f06ac0', 'b03ad8', '6a2cc8'], 'eclipse': ['ffffff', 'c8c8d0', '6c6c74', '18181c']}
def base(nom, u):
    if nom in TEINTES: return h(TEINTES[nom])
    if nom == 'prism': return np.array(colorsys.hsv_to_rgb(.85 * u, .62, 1))
    p = DEG[nom]; x = u * (len(p) - 1); i = min(int(x), len(p) - 2); f = x - i
    return h(p[i]) * (1 - f) + h(p[i + 1]) * f
def icone(nom):
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            k = T[y][x]
            if k is None: continue
            u = BORD[y, x] ** (2.2 if nom == 'eclipse' else 1.4)
            if nom == 'eclipse' and BORD[y, x] < .55: k = max(k, 2)
            b = base(nom, u)
            lum = b @ np.array([.3, .59, .11])
            if lum > .85 and nom != 'eclipse': b = b * (1 - (lum - .85) * .7)
            c = ton(b, k)
            im.putpixel((x, y), tuple(int(v * 255) for v in np.clip(c, 0, 1)) + (255,))
    return im
if __name__ == '__main__':
    F = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 12)
    gris = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            if T[y][x] is not None: v = [40, 80, 120, 160, 200, 245][T[y][x]]; gris.putpixel((x, y), (v, v, v, 255))
    gris.save('liam/crystal_v3_gray.png')
    noms = NOMS
    p = Image.new('RGB', (10 * 120 + 10, 2 * 120 + 30), (139, 139, 139)); d = ImageDraw.Draw(p)
    for i, n in enumerate(noms):
        x = 10 + (i % 10) * 120; y0 = (i // 10) * 120
        d.rectangle((x, y0 + 10, x + 67, y0 + 77), fill=(55, 55, 55)); d.rectangle((x + 2, y0 + 12, x + 67, y0 + 77), fill=(150, 150, 150))
        ic = icone(n); ic.save('icones_v3/%s_glint_crystal.png' % n)
        b = ic.resize((64, 64), Image.NEAREST); p.paste(b, (x + 2, y0 + 12), b)
        s = ic.resize((32, 32), Image.NEAREST); p.paste(s, (x + 76, y0 + 40), s)
        d.text((x, y0 + 86), n.replace('_', ' ').title(), fill='white', font=F)
    p.save('glint_crystal_icons_v4.png')
    for y in range(16): print(''.join('.' if T[y][x] is None else str(T[y][x]) for x in range(16)))
