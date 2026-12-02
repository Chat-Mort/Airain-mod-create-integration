# Lot 28 : cristal dessiné de zéro, même forme et orientation que le croquis de Liam.
# Prisme hexagonal couché en diagonale : trois faces longues visibles (haut gauche éclairée, face avant, bas droite à
# l'ombre), terminaison taillée en deux pans dans le coin haut droit, talon carré en bas à gauche.
# Repère : c = x + y (travers, 15 = axe), a = x − y (long, 13 = coin haut droit, −13 = coin bas gauche).
import math, colorsys
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from cristal3 import base as base3, NOMS, TEINTES, h, ton
def dans(c, a): return abs(c - 15) <= 5 and abs(c - 15) <= 13 - a and abs(c - 15) <= a + 13
def tons():
    T = [[None] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            c, a = x + y, x - y
            if not dans(c, a): continue
            bord = any(not dans(c + dc, a + da) for dc, da in ((1, 1), (1, -1), (-1, 1), (-1, -1)))
            if bord: T[y][x] = 0; continue
            pointe = a + abs(c - 15) * .5 >= 8.5                     # terminaison : chevron dans le coin
            if pointe:
                if c < 15: k = 5 if c >= 13 else 4                     # pan éclairé
                elif c == 15: k = 5                                    # arête de la pointe
                else: k = 3 if c <= 17 else 2                          # pan à l'ombre
            else:
                k = {11: 4, 12: 4, 13: 5, 14: 3, 15: 3, 16: 3, 17: 2, 18: 1, 19: 1}[c]
                if c == 11 and a < -4: k = 3                           # bord éclairé qui se ternit vers le talon
                if c == 13 and (a < -8 or a > 5): k = 4                # arête adoucie aux deux bouts
                if c in (14, 15, 16) and a < -6: k = 2                 # face avant plus sombre près du talon
                if c == 15 and a in (1, 3): k = 4                      # reflet sur la face avant
            T[y][x] = k
    return T
T = tons()
plein = np.array([[T[y][x] is not None for x in range(16)] for y in range(16)])
vides = [(x, y) for y in range(-1, 17) for x in range(-1, 17) if not (0 <= x < 16 and 0 <= y < 16) or not plein[y, x]]
D = np.zeros((16, 16))
for y in range(16):
    for x in range(16):
        if plein[y, x]: D[y, x] = min(math.hypot(x - a, y - b) for a, b in vides)
BORD = 1 - (D - 1) / (D.max() - 1)
def icone(nom):
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            k = T[y][x]
            if k is None: continue
            b = base3(nom, BORD[y, x] ** (2.2 if nom == 'eclipse' else 1.4))
            if nom == 'eclipse' and BORD[y, x] < .55: k = max(k, 2)
            lum = b @ np.array([.3, .59, .11])
            if lum > .85 and nom != 'eclipse': b = b * (1 - (lum - .85) * .7)
            c = ton(b, k)
            im.putpixel((x, y), tuple(int(v * 255) for v in np.clip(c, 0, 1)) + (255,))
    return im
if __name__ == '__main__':
    for y in range(16): print(''.join('.' if T[y][x] is None else str(T[y][x]) for x in range(16)))
    F = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 12)
    p = Image.new('RGB', (10 * 120 + 10, 2 * 120 + 30), (139, 139, 139)); d = ImageDraw.Draw(p)
    import os; os.makedirs('icones_libre', exist_ok=True)
    for i, n in enumerate(NOMS):
        x = 10 + (i % 10) * 120; y0 = (i // 10) * 120
        d.rectangle((x, y0 + 10, x + 67, y0 + 77), fill=(55, 55, 55)); d.rectangle((x + 2, y0 + 12, x + 67, y0 + 77), fill=(150, 150, 150))
        ic = icone(n); ic.save('icones_libre/%s_glint_crystal.png' % n)
        b = ic.resize((64, 64), Image.NEAREST); p.paste(b, (x + 2, y0 + 12), b)
        s = ic.resize((32, 32), Image.NEAREST); p.paste(s, (x + 76, y0 + 40), s)
        d.text((x, y0 + 86), n.replace('_', ' ').title(), fill='white', font=F)
    p.save('glint_crystal_icons_libre.png')
