# Lot 28 : formes de gemmes vues de face (d'après les exemples de Liam) : gemme hexagonale allongée, gemme ronde à
# facettes rayonnantes, taille émeraude (rectangle à pans coupés), pyramide. Tons 0 (contour) … 5 (éclat).
import math, colorsys
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from cristal3 import base as base3, NOMS, ton
CX = 7.5
def grille(dedans, ton_de):
    T = [[None] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            if not dedans(x, y): continue
            bord = any(not (0 <= x + dx < 16 and 0 <= y + dy < 16) or not dedans(x + dx, y + dy)
                       for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            T[y][x] = 0 if bord else ton_de(x, y)
    return T
# --- A : gemme hexagonale allongée (couronne, table, pavillon)
def hexa():
    def demi(y): return {1: 1, 2: 2, 3: 3, 4: 4, 12: 4, 13: 3, 14: 2}.get(y, 5) if 1 <= y <= 14 else -1
    def dedans(x, y): return abs(x - CX) <= demi(y) - .5 + 1e-9 if demi(y) > 0 else False
    def t(x, y):
        dx = x - CX; g = dx < 0
        if y <= 4: return 5 if g else 3                           # couronne
        if y >= 12: return 2 if g else 1                          # pavillon
        if abs(dx) <= 1.5: return 4 if (g and y <= 6) else 3      # table, reflet en haut à gauche
        if abs(dx) <= 2.5: return 5 if g else 2                   # arêtes de la table
        return 4 if g else 2                                      # pans latéraux
    return grille(dedans, t)
# --- B : gemme ronde à facettes rayonnantes (octogone)
def ronde():
    def dedans(x, y):
        dx, dy = abs(x - CX), abs(y - CX)
        return dx <= 6 and dy <= 6 and dx + dy <= 8.6
    def t(x, y):
        dx, dy = x - CX, y - CX
        if abs(dx) <= 1 and abs(dy) <= 1: return 5                # table au centre
        a = (math.degrees(math.atan2(-dy, dx)) + 360) % 360
        secteur = int(((a - 135 + 22.5) % 360) // 45)              # 0 = face au haut gauche (la lumière)
        return [5, 4, 3, 2, 1, 2, 3, 4][secteur]
    return grille(dedans, t), (lambda x, y: int((((math.degrees(math.atan2(-(y - CX), x - CX)) + 360) % 360) // 45)))
# --- C : taille émeraude (rectangle à pans coupés, biseau autour d'une table)
def emeraude():
    def dedans(x, y):
        dx, dy = abs(x - CX), abs(y - CX)
        return dx <= 5 and dy <= 6.5 and dx + dy <= 10
    def t(x, y):
        dx, dy = x - CX, y - CX
        if abs(dx) <= 2.5 and abs(dy) <= 4:                       # table
            return 4 if dx <= -2 or dy <= -3.5 else 3
        # biseau : haut éclairé, gauche clair, droite et bas à l'ombre
        if dy <= -4.5 and abs(dx) < 4: return 5
        if dy >= 4.5 and abs(dx) < 4: return 1
        return 4 if dx < 0 else 2
    return grille(dedans, t)
# --- D : pyramide (deux pans et une arête, socle)
def pyramide():
    def dedans(x, y): return 1 <= y <= 14 and abs(x - CX) <= (y - 1) * .5 + .5 + 1e-9 and abs(x - CX) <= 6.5
    def t(x, y):
        dx = x - CX
        if y >= 12: return 3 if dx < 0 else 1                     # socle
        if abs(dx) < .6: return 5                                 # arête
        return 4 if dx < 0 else 2
    return grille(dedans, t)
FORMES = {'A': hexa(), 'B': ronde()[0], 'C': emeraude(), 'D': pyramide()}
SECTEUR = ronde()[1]
def icone(T, nom, forme=None):
    plein = [(x, y) for y in range(16) for x in range(16) if T[y][x] is not None]
    vides = [(x, y) for y in range(-1, 17) for x in range(-1, 17) if not (0 <= x < 16 and 0 <= y < 16) or T[y][x] is None]
    D = {(x, y): min(math.hypot(x - a, y - b) for a, b in vides) for x, y in plein}
    m = max(D.values())
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for (x, y) in plein:
        k = T[y][x]; bord = 1 - (D[(x, y)] - 1) / max(1, (m - 1))
        if nom == 'prism' and forme == 'B' and k != 0 and not (abs(x - CX) <= 1 and abs(y - CX) <= 1):
            b = np.array(colorsys.hsv_to_rgb(SECTEUR(x, y) / 8, .55, 1))   # une couleur par facette
        else:
            b = base3(nom, bord ** (2.2 if nom == 'eclipse' else 1.4))
        if nom == 'eclipse' and bord < .55: k = max(k, 2)
        lum = b @ np.array([.3, .59, .11])
        if lum > .85 and nom != 'eclipse': b = b * (1 - (lum - .85) * .7)
        im.putpixel((x, y), tuple(int(v * 255) for v in np.clip(ton(b, k), 0, 1)) + (255,))
    return im
if __name__ == '__main__':
    F = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 14)
    T0 = '/tmp/mcmeta/assets/minecraft/textures/item/'
    noms = ['purple', 'red', 'light_blue', 'lime', 'ember', 'abyss', 'aurora', 'eclipse', 'prism']
    p = Image.new('RGB', (40 + (len(noms) + 1) * 80 + 120, 20 + len(FORMES) * 90), (198, 198, 198)); d = ImageDraw.Draw(p)
    def case(x, y, z, im):
        s = 18 * z
        d.rectangle((x, y, x + s - 1, y + s - 1), fill=(139, 139, 139))
        d.rectangle((x, y, x + s - 1, y + z - 1), fill=(55, 55, 55)); d.rectangle((x, y, x + z - 1, y + s - 1), fill=(55, 55, 55))
        d.rectangle((x, y + s - z, x + s - 1, y + s - 1), fill=(255, 255, 255)); d.rectangle((x + s - z, y, x + s - 1, y + s - 1), fill=(255, 255, 255))
        b = im.resize((16 * z, 16 * z), Image.NEAREST); p.paste(b, (x + z, y + z), b)
    for j, (k, T) in enumerate(FORMES.items()):
        y = 10 + j * 90
        d.text((10, y + 28), k, fill=(64, 64, 64), font=F)
        case(35, y, 4, Image.open(T0 + 'amethyst_shard.png').convert('RGBA'))
        for i, n in enumerate(noms): case(35 + 80 * (i + 1), y, 4, icone(T, n, k))
        case(35 + 80 * (len(noms) + 1) + 10, y + 16, 2, icone(T, 'purple', k)); case(35 + 80 * (len(noms) + 1) + 60, y + 16, 2, icone(T, 'prism', k))
        for yy in range(16): print(''.join('.' if T[yy][x] is None else str(T[yy][x]) for x in range(16)))
        print()
    p.save('gemmes_planche.png')
