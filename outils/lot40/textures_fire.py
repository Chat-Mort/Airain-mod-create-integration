"""Lot 40 (1.94.0) : textures des déclinaisons de la brique réfractaire et des colonnes d'airain raccordées.
Usage : python3 outils/lot40/textures_fire.py <dossier textures/block>"""
import random, sys
from PIL import Image

D = sys.argv[1].rstrip('/') + '/'
random.seed(40)
MORTIER = (36, 25, 28)

def ton(v, b=(88, 62, 69)):
    k = v / 88
    return tuple(max(0, min(255, round(c * k))) for c in b) + (255,)

def img():
    return Image.new('RGBA', (16, 16))

def bruit(base, amp=4):
    return base + random.randint(-amp, amp)

def poli():
    im = img()
    for y in range(16):
        for x in range(16):
            v = bruit(88, 3)
            if x == 0 or y == 0: v = 102
            if x == 15 or y == 15: v = 66
            if (x == 1 or y == 1) and x < 15 and y < 15: v = 95
            im.putpixel((x, y), ton(v))
    return im

def carreaux():
    im = img()
    for y in range(16):
        for x in range(16):
            if x % 8 == 0 or y % 8 == 0:
                im.putpixel((x, y), MORTIER + (255,)); continue
            lx, ly = x % 8, y % 8
            v = bruit(84 + 6 * ((x // 8 + y // 8) % 2), 3)
            if lx == 1 or ly == 1: v += 14
            if lx == 7 or ly == 7: v -= 16
            im.putpixel((x, y), ton(v))
    return im

def fendue(src):
    im = src.copy()
    for pts in ([(2, 0), (3, 2), (5, 3), (6, 6), (5, 8), (7, 10)], [(15, 9), (12, 10), (11, 12), (9, 13), (9, 15)], [(9, 4), (11, 5)]):
        for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
            n = max(abs(x1 - x0), abs(y1 - y0))
            for i in range(n + 1):
                x = round(x0 + (x1 - x0) * i / n); y = round(y0 + (y1 - y0) * i / n)
                im.putpixel((x, y), MORTIER + (255,))
    return im

def ciselee():
    im = poli()
    for y in range(16):
        for x in range(16):
            if x in (2, 13) and 2 <= y <= 13 or y in (2, 13) and 2 <= x <= 13:
                im.putpixel((x, y), MORTIER + (255,))
            d = abs(x - 7.5) + abs(y - 7.5)
            if 3 <= x <= 12 and 3 <= y <= 12:
                if d > 5.5: im.putpixel((x, y), ton(bruit(76, 2)))
                elif d > 4.5: im.putpixel((x, y), MORTIER + (255,))
                elif d > 3.5: im.putpixel((x, y), ton(104))
                else: im.putpixel((x, y), ton(bruit(70, 2)))
    # braise au centre
    for (x, y), c in {(7, 7): (236, 140, 58), (8, 8): (236, 140, 58), (7, 8): (200, 96, 40), (8, 7): (200, 96, 40),
                      (7, 6): (160, 70, 36), (8, 9): (160, 70, 36), (6, 7): (150, 64, 34), (9, 8): (150, 64, 34)}.items():
        im.putpixel((x, y), c + (255,))
    return im

def colonne(haut, bas):
    """Flanc : cannelures verticales ; bandeau (assise de brique et joint) en haut et/ou en bas."""
    im = img()
    for y in range(16):
        for x in range(16):
            r = x % 4
            v = {0: 66, 1: 108, 2: 98, 3: 86}[r] + random.randint(-2, 2)
            if x == 0: v = 58
            if x == 15: v = 60
            im.putpixel((x, y), ton(v))
    if haut:
        for x in range(16):
            im.putpixel((x, 0), ton(112))
            for y in (1, 2): im.putpixel((x, y), MORTIER + (255,) if x % 5 == 2 else ton(bruit(98 - 6 * (y - 1), 2)))
            im.putpixel((x, 3), MORTIER + (255,))
    if bas:
        for x in range(16):
            im.putpixel((x, 12), MORTIER + (255,))
            for y in (13, 14): im.putpixel((x, y), MORTIER + (255,) if x % 5 == 2 else ton(bruit(98 - 6 * (y - 13), 2)))
            im.putpixel((x, 15), ton(60))
    return im

def bout():
    im = poli()
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if 5.2 < d < 6.3: im.putpixel((x, y), MORTIER + (255,))
            elif 4.2 < d <= 5.2: im.putpixel((x, y), ton(100))
    return im

T = Image.Transpose
def avec_horizontal(nom, im):
    im.save(D + nom + '.png'); im.transpose(T.TRANSPOSE).save(D + nom + '_horizontal.png')

src = Image.open(D + 'fire_bricks.png').convert('RGBA')
poli().save(D + 'polished_fire_bricks.png')
carreaux().save(D + 'fire_brick_tiles.png')
fendue(src).save(D + 'cracked_fire_bricks.png')
ciselee().save(D + 'chiseled_fire_bricks.png')
bout().save(D + 'fire_brick_pillar_end.png')
for nom, h, b in (('', 1, 1), ('_top', 1, 0), ('_middle', 0, 0), ('_bottom', 0, 1)):
    avec_horizontal('fire_brick_pillar' + nom, colonne(h, b))

# colonnes d'airain : flancs raccordés tirés de la texture existante (bandeau = lignes 0-2 et 13-15)
for st in ('', 'exposed_', 'weathered_', 'oxidized_'):
    a = Image.open(D + st + 'airain_pillar.png').convert('RGBA')
    def sans(haut, bas):
        im = a.copy()
        for x in range(16):
            if not haut:
                for y in range(3): im.putpixel((x, y), a.getpixel((x, 3 + y)))
            if not bas:
                for y in range(13, 16): im.putpixel((x, y), a.getpixel((x, y - 3)))
        return im
    a.transpose(T.TRANSPOSE).save(D + st + 'airain_pillar_horizontal.png')
    for nom, h, b in (('_upper', 1, 0), ('_middle', 0, 0), ('_lower', 0, 1)):
        avec_horizontal(st + 'airain_pillar' + nom, sans(h, b))
