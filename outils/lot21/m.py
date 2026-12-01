# Lot 21 : maquettes horloge d'airain, voyant appairé, plaque de dédicace (textures à la résolution du jeu)
import sys, math; sys.path.insert(0, '/home/claude/travail/lot21'); sys.path.insert(0, '/home/claude/travail/lot8')
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from proj2 import rendre, boite
B_ = '/home/claude/airain-mod-create-integration/src/main/resources/assets/airain/textures/block/'
def V(n): return Image.open(B_ + n + '.png').convert('RGBA').crop((0, 0, 16, 16))
def hx(h, a=255): return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (a,)
TX = {n: V(n) for n in ('airain_block', 'airain_band', 'riveted_airain', 'chiseled_airain', 'enamel', 'slate', 'cut_slate',
                         'furniture_wood', 'airain_fluted', 'slate_bricks', 'polished_white_marble', 'chiseled_slate')}
CREME, ENCRE, ROUGE = hx('efe6cf'), hx('2b2622'), hx('8e1f1c')
AIR = [hx('f6d58a'), hx('e0b45e'), hx('b8873c'), hx('8a5d28')]
def plein(c): return Image.new('RGBA', (16, 16), c)
TX['noir'] = plein(hx('1d1b1a')); TX['acier'] = plein(hx('2c2f36')); TX['air_c'] = plein(AIR[1]); TX['air_s'] = plein(AIR[3])
# --- cadrans
def cadran(n, r, batons, chiffre_rouge=True, anneau=True, embleme=False):
    s = 8; N = n * s; im = Image.new('RGBA', (N, N), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    c = N / 2
    d.ellipse([c - r * s, c - r * s, c + r * s, c + r * s], fill=CREME)
    if anneau: d.ellipse([c - (r - .2) * s, c - (r - .2) * s, c + (r - .2) * s, c + (r - .2) * s], outline=ENCRE, width=s // 2)
    for h in range(12):
        a = math.radians(h * 30); maj = h % 3 == 0
        l0, l1 = r - (batons[1] if maj else batons[0]), r - .9
        col = ROUGE if (h == 0 and chiffre_rouge) else ENCRE
        w = s * (1.6 if maj else .9)
        d.line([c + math.sin(a) * l0 * s, c - math.cos(a) * l0 * s, c + math.sin(a) * l1 * s, c - math.cos(a) * l1 * s], fill=col, width=int(w))
    if embleme:          # rouage de l'Empire gravé au centre, en airain
        R0 = r * .34
        for k in range(10):
            a = math.radians(k * 36)
            d.line([c + math.sin(a) * R0 * .6 * s, c - math.cos(a) * R0 * .6 * s, c + math.sin(a) * R0 * 1.18 * s, c - math.cos(a) * R0 * 1.18 * s], fill=AIR[2], width=int(s * 1.1))
        d.ellipse([c - R0 * s, c - R0 * s, c + R0 * s, c + R0 * s], fill=AIR[1], outline=AIR[3], width=s // 2)
        d.ellipse([c - R0 * .45 * s, c - R0 * .45 * s, c + R0 * .45 * s, c + R0 * .45 * s], fill=CREME)
    return im.resize((n, n), Image.BOX)   # ramené à la résolution du jeu
TX['cadran16'] = cadran(16, 7.6, (1.6, 2.4))
TX['cadran48'] = cadran(48, 23.4, (2.2, 4.6), embleme=True)
# --- verre des voyants : allumé (cœur clair) et éteint
def verre(h, on):
    im = Image.new('RGBA', (16, 16)); p = im.load(); base = hx(h)
    for y in range(16):
        for x in range(16):
            dd = math.hypot(x - 6.5, y - 6.5) / 11
            if on: k = 1.35 - dd * .7; col = tuple(min(255, int(v * k + (60 if dd < .18 else 0))) for v in base[:3])
            else: k = .32 - dd * .12; col = tuple(int(v * k) + 12 for v in base[:3])
            p[x, y] = col + (255,)
    if on: p[5, 5] = p[6, 5] = (255, 255, 240, 255)
    else: p[5, 5] = (150, 150, 150, 255)
    return im
COUL = {'red': 'e0402e', 'amber': 'f0a030', 'green': '58c84a', 'white': 'f2ead8'}
for k, h in COUL.items(): TX[f'v_{k}_on'] = verre(h, True); TX[f'v_{k}_off'] = verre(h, False)
LUM = tuple(f'v_{k}_on' for k in COUL) + ('cadran16', 'cadran48')
# --- police 5 × 7 façon Minecraft (capitales, chiffres)
G = {'A': ' ### #   ##   #######   ##   ##   #', 'B': '#### #   ##### #   ##   ##   #####', 'C': ' ### #   ##    #    #    #   # ### ',
 'D': '#### #   ##   ##   ##   ##   #####', 'E': '######    ###  #    #    #    #####', 'F': '######    ###  #    #    #    #    ',
 'G': ' ####    #  ####   ##   ##   # ####', 'H': '#   ##   #######   ##   ##   ##   #', 'I': '#####  #    #    #    #    #  #####',
 'L': '#    #    #    #    #    #    #####', 'M': '#   ### ### # ##   ##   ##   ##   #', 'N': '#   ###  ## # ##  ###   ##   ##   #',
 'O': ' ### #   ##   ##   ##   ##   # ### ', 'P': '#### #   ######    #    #    #    ', 'R': '#### #   ######  # #   ##   ##   #',
 'S': ' #####    #     ###     #    ##### ', 'T': '#####  #    #    #    #    #    #  ', 'U': '#   ##   ##   ##   ##   ##   # ### ',
 'V': '#   ##   ##   ##   # # #  # #   #  ', 'W': '#   ##   ##   ## # ##### ###   ##   #'[:35], 'Y': '#   # # #   #    #    #    #    #  ',
 'K': '#   ##  # # #  ##   # #  #  # #   #', '1': '  #   ##    #    #    #    #  #####', '7': '#####    #   #   #    #    #    #  ',
 '°': ' ##  #  #  ##                      ', 'X': '#   # # #   #   # #  # # #   ##   #'[:35], ' ': ' ' * 35, '.': ' ' * 30 + '  #  ', '·': ' ' * 15 + '  #  ' + ' ' * 15}
def texte(ligne):
    w = sum(6 for ch in ligne) - 1; im = Image.new('L', (w, 7)); p = im.load(); x = 0
    for ch in ligne:
        g = G[ch]
        for k in range(35):
            if g[k] == '#': p[x + k % 5, k // 5] = 255
        x += 6
    return im
def plaque(nb, lignes, ppb=64, H=None):
    """Plaque gravée nb blocs × 1 : airain, double filet, rivets, lettres creusées (ombre en haut, reflet en bas)."""
    W, H = nb * ppb, H or ppb // 2; im = Image.new('RGBA', (W, H), AIR[1]); d = ImageDraw.Draw(im); p = im.load()
    for y in range(H):                  # légère brillance verticale
        for x in range(W):
            t = 1.06 - .12 * y / H; c = p[x, y]; p[x, y] = tuple(min(255, int(v * t)) for v in c[:3]) + (255,)
    d.rectangle([0, 0, W - 1, H - 1], outline=AIR[3]); d.rectangle([1, 1, W - 2, H - 2], outline=AIR[0])
    d.rectangle([4, 4, W - 5, H - 5], outline=AIR[3]); d.rectangle([5, 5, W - 4, H - 4], outline=AIR[0])
    for x, y in ((2, 2), (W - 4, 2), (2, H - 4), (W - 4, H - 4)):
        d.rectangle([x, y, x + 1, y + 1], fill=AIR[0]); p[x + 1, y + 1] = AIR[3]
    hs = 7 * len(lignes) + 3 * (len(lignes) - 1); y0 = (H - hs) // 2
    for i, l in enumerate(lignes):
        m = texte(l); x0 = (W - m.size[0]) // 2; y = y0 + i * 10
        for yy in range(7):
            for xx in range(m.size[0]):
                if m.getpixel((xx, yy)):
                    p[x0 + xx, y + yy] = AIR[3]
                    if yy == 0 or not m.getpixel((xx, yy - 1)): p[x0 + xx, y + yy] = hx('5a3a18')      # bord haut dans l'ombre
                    if yy == 6 or not m.getpixel((xx, yy + 1)):
                        if y + yy + 1 < H: p[x0 + xx, y + yy + 1] = AIR[0]                               # arête basse éclairée
    return im
def el(f, t, tex, uv=None, faces=None):
    return boite(list(f), list(t), tex, faces=faces, uvs=uv)
UV = {k: (0, 0, 16, 16) for k in ('north', 'south', 'east', 'west', 'up', 'down')}
def rotz(l, ang, org):
    for e in l: e['rotation'] = {'axis': 'z', 'angle': ang, 'origin': org}
    return l
# --- cadrans redessinés au pixel (pas de réduction floue)
def cadran_px(n, r, maj, mineur, embleme=False, minutes=False):
    im = Image.new('RGBA', (n, n), (0, 0, 0, 0)); p = im.load(); c = (n - 1) / 2
    GRIS = hx('a89f8c'); OMB = hx('ddd2b8')
    for y in range(n):
        for x in range(n):
            dx, dy = x - c, y - c; dd = math.hypot(dx, dy)
            if dd > r + .5: continue
            col = CREME
            if dd > r - .6: col = ENCRE                                    # filet du pourtour
            elif dd > r - 1.6: col = OMB                                   # ombre portée de la lunette
            a = (math.degrees(math.atan2(dx, -dy)) + 360) % 360
            h = round(a / 30) % 12; ecart = abs(((a - h * 30 + 180) % 360) - 180) * math.pi / 180 * dd
            L = maj[0] if h % 3 == 0 else mineur[0]; Wd = maj[1] if h % 3 == 0 else mineur[1]
            if r - 1.6 - L < dd <= r - 1.6 and ecart < Wd / 2: col = ROUGE if h == 0 else ENCRE
            elif minutes and abs(dd - (r - 2.6)) < .5:
                m_ = round(a / 6) % 60
                if m_ % 5 and abs(((a - m_ * 6 + 180) % 360) - 180) * math.pi / 180 * dd < .5: col = GRIS
            if embleme:
                R0 = r * .3; dents = (math.cos(math.radians(a) * 10) > .2)
                if dd <= R0 * .42: col = CREME if dd > R0 * .25 else AIR[3]
                elif dd <= R0: col = AIR[1] if dd < R0 - .9 else AIR[3]
                elif dd <= R0 + 1.6 and dents: col = AIR[2]
                if R0 * .42 < dd < R0 - .9 and dx - dy < -R0 * .5: col = AIR[0]   # reflet en haut à gauche
            p[x, y] = col
    return im
TX['cadran16'] = cadran_px(16, 7.0, (2, 2), (1, 1))
TX['cadran12'] = cadran_px(12, 5.3, (2, 1.6), (1, 1))
TX['cadran48'] = cadran_px(48, 23.0, (5, 2.2), (3, 1.2), embleme=True, minutes=True)
# glyphes refaits rangée par rangée (5 × 7)
def _g(*r): return ''.join(x.ljust(5) for x in r).ljust(35)
G.update({'B': _g('#### ', '#   #', '#   #', '#### ', '#   #', '#   #', '#### '), 'D': _g('#### ', '#   #', '#   #', '#   #', '#   #', '#   #', '#### '),
          'P': _g('#### ', '#   #', '#   #', '#### ', '#', '#', '#'), 'R': _g('#### ', '#   #', '#   #', '#### ', '# #', '#  #', '#   #'),
          'W': _g('#   #', '#   #', '#   #', '# # #', '# # #', '## ##', '#   #'), 'X': _g('#   #', '#   #', ' # # ', '  #  ', ' # # ', '#   #', '#   #'),
          'K': _g('#   #', '#  # ', '# #  ', '##   ', '# #  ', '#  # ', '#   #'), 'S': _g(' ####', '#', '#', ' ### ', '    #', '    #', '#### '),
          'N': _g('#   #', '##  #', '# # #', '#  ##', '#   #', '#   #', '#   #'), 'M': _g('#   #', '## ##', '# # #', '#   #', '#   #', '#   #', '#   #'),
          'G': _g(' ####', '#', '#', '#  ##', '#   #', '#   #', ' ####'), '°': _g(' ## ', '#  #', ' ## '), 'V': _g('#   #', '#   #', '#   #', '#   #', '#   #', ' # # ', '  #  '),
          'Y': _g('#   #', '#   #', ' # # ', '  #  ', '  #  ', '  #  ', '  #  '), 'C': _g(' ### ', '#   #', '#', '#', '#', '#   #', ' ### '),
          'U': _g('#   #', '#   #', '#   #', '#   #', '#   #', '#   #', ' ### '), '7': _g('#####', '    #', '   # ', '  #  ', '  #  ', '  #  ', '  #  ')})
