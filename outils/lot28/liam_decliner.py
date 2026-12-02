# Lot 28 : déclinaison du cristal dessiné par Liam (gris) en 20 couleurs ; spéciaux : dégradé du cœur vers les bords
import colorsys, math, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from reflets import TEINTES, h
from icones import ton
from textures import DEG
SRC = Image.open('/home/claude/travail/lot28/liam/crystal.png').convert('RGBA')
# gris de Liam -> ton de la rampe (0 contour sombre … 5 éclat)
TONS = {40: 0, 80: 1, 120: 2, 160: 3, 200: 4, 245: 5}
def ton_de(v): return TONS[min(TONS, key=lambda g: abs(g - v))]
# distance de chaque pixel au bord du cristal (pixel vide le plus proche, le cadre compte comme vide), 0 = cœur, 1 = bord
plein = np.array([[SRC.getpixel((x, y))[3] > 0 for x in range(16)] for y in range(16)])
vides = [(x, y) for y in range(-1, 17) for x in range(-1, 17) if not (0 <= x < 16 and 0 <= y < 16) or not plein[y, x]]
D = np.zeros((16, 16))
for y in range(16):
    for x in range(16):
        if plein[y, x]: D[y, x] = min(math.hypot(x - a, y - b) for a, b in vides)
BORD = 1 - (D - 1) / (D.max() - 1)
DEGRADES = dict(DEG, eclipse=['ffffff', 'c8c8d0', '6c6c74', '18181c'])
def base(nom, u):
    if nom in TEINTES: return h(TEINTES[nom])
    if nom == 'prism': return np.array(colorsys.hsv_to_rgb(.85 * u, .62, 1))
    p = DEGRADES[nom]; x = u * (len(p) - 1); i = min(int(x), len(p) - 2); f = x - i
    return h(p[i]) * (1 - f) + h(p[i + 1]) * f
def icone(nom):
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            p = SRC.getpixel((x, y))
            if p[3] == 0: continue
            k = ton_de(p[0])
            c = base(nom, BORD[y, x])
            if nom == 'eclipse':          # éclipse : la lumière du cœur l'emporte sur l'ombre du dessin, les bords restent noirs
                c = ton(c, k) * (1 - BORD[y, x] * .2) if BORD[y, x] < .5 else ton(c, min(k, 3))
            else:
                c = ton(c, k)
            im.putpixel((x, y), tuple(int(v * 255) for v in np.clip(c, 0, 1)) + (255,))
    return im
if __name__ == '__main__':
    noms = sys.argv[1:] or ['red', 'light_blue', 'ember', 'abyss', 'aurora', 'eclipse', 'prism']
    F = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 12)
    W = len(noms) * 120 + 10; p = Image.new('RGB', (W, 150), (139, 139, 139)); d = ImageDraw.Draw(p)
    for i, n in enumerate(noms):
        x = 10 + i * 120
        d.rectangle((x, 10, x + 67, 77), fill=(55, 55, 55)); d.rectangle((x + 2, 12, x + 67, 77), fill=(150, 150, 150))
        ic = icone(n); b = ic.resize((64, 64), Image.NEAREST); p.paste(b, (x + 2, 12), b)
        s = ic.resize((32, 32), Image.NEAREST); p.paste(s, (x + 76, 40), s)
        d.text((x, 86), n.replace('_', ' ').title(), fill='white', font=F)
    p.save('liam_crystal_tests.png'); print('ok')
