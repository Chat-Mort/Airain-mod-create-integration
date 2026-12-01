# Lot 23 : maquettes compteur de cadence, bustes de l'Empire, fontaine d'airain
import sys, math; sys.path.insert(0, '/home/claude/travail/lot21')
from m import *
import m as M
import numpy as np
for n in ('gauge_face', 'sign_plain', 'lamp_warm', 'polished_white_marble', 'polished_black_marble', 'chiseled_white_marble', 'white_marble_bricks', 'airain_pipe', 'airain_glass', 'riveted_airain',
          'airain_fluted', 'white_marble_pillar', 'marble_tiles', 'cut_slate', 'slate_bricks', 'small_slate_tiles'):
    TX[n] = V(n)
def pl(c): return Image.new('RGBA', (16, 16), c)
OR_ = hx('e8b84a'); TX['or'] = pl(OR_); TX['or_s'] = pl(hx('a8782a'))
# marbre de statuaire : blanc crème, veines très légères, ombre douce
def marbre_statue():
    im = Image.new('RGBA', (16, 16)); p = im.load(); import random; random.seed(7)
    for y in range(16):
        for x in range(16):
            v = 236 - (3 if (x * 3 + y * 5) % 11 == 0 else 0) - random.randint(0, 5)
            p[x, y] = (v, v - 3, v - 10, 255)
    for x, y in ((3, 4), (4, 5), (5, 5), (11, 9), (12, 10), (6, 13)): p[x, y] = (214, 208, 196, 255)
    return im
TX['statue'] = marbre_statue()
def cheveux():
    im = marbre_statue(); p = im.load()
    for y in range(16):
        for x in range(16):
            if (x + (y // 3)) % 3 == 0: r, g, b, a = p[x, y]; p[x, y] = (r - 22, g - 24, b - 28, 255)
    return im
TX['cheveux'] = cheveux(); TX['gemme'] = pl(hx('9a5bd0')); TX['statue_o'] = pl(hx('c9c1b2')); TX['oeil'] = pl(hx('a89f8f'))
TX['rouge_plume'] = pl(hx('9e2a22')); TX['eau'] = None
def eau():
    im = Image.new('RGBA', (16, 16)); p = im.load()
    for y in range(16):
        for x in range(16):
            k = math.sin((x + y * .6) * .9) * .5 + .5
            p[x, y] = (int(40 + 30 * k), int(105 + 40 * k), int(170 + 40 * k), 255)
    for x, y in ((3, 2), (4, 2), (10, 7), (11, 7), (6, 12), (7, 12)): p[x, y] = (190, 225, 245, 255)
    return im
TX['eau'] = eau(); TX['jet'] = pl(hx('9ccbea'))
# afficheur à rouleaux (compteur kilométrique) : chiffres blancs sur noir, 4 rouleaux
def rouleaux(txt='0042'):
    im = Image.new('RGBA', (16, 16), hx('1b1a1c')); p = im.load()
    D = {'0': ['###', '# #', '# #', '# #', '###'], '4': ['# #', '# #', '###', '  #', '  #'], '2': ['###', '  #', '###', '#  ', '###'],
         '1': [' # ', '## ', ' # ', ' # ', '###'], '8': ['###', '# #', '###', '# #', '###'], '7': ['###', '  #', ' # ', ' # ', ' # ']}
    for i, ch in enumerate(txt):
        x0 = 1 + i * 4 - (1 if i > 1 else 0) + (0)
        for yy, row in enumerate(D[ch]):
            for xx, c in enumerate(row):
                if c == '#': p[x0 + xx, 5 + yy] = (236, 230, 214, 255)
    for x in range(16): p[x, 3] = p[x, 11] = (60, 58, 62, 255)
    return im
TX['rouleaux'] = rouleaux('0128')
LUM = M.LUM + ('rouleaux', 'gauge_face', 'eau', 'jet')
def vue(l, sc, ang, N, dx=0, dy=0, dz=0):
    tx = {k: np.array(v) for k, v in TX.items() if v is not None}
    for e in l:
        e['from'] = [e['from'][0] + dx, e['from'][1] + dy, e['from'][2] + dz]; e['to'] = [e['to'][0] + dx, e['to'][1] + dy, e['to'][2] + dz]
        if 'rotation' in e: o = e['rotation']['origin']; e['rotation']['origin'] = [o[0] + dx, o[1] + dy, o[2] + dz]
    return rendre(l, tx, {'vue': list(ang), 'scale': [sc] * 3}, N, lumineux=LUM)
def B(f, t, tex): return el(f, t, tex, UV)
def rot(l, axe, a, o):
    for e in l: e['rotation'] = {'axis': axe, 'angle': a, 'origin': o}
    return l
