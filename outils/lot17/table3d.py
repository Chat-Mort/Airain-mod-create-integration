# Table du vitrier : maquette 3D (noyer, airain, plateau de verre éclairé avec un vitrail en cours, râtelier de feuilles de verre)
import sys; sys.path.insert(0, '/home/claude/travail/lot9'); sys.path.insert(0, '/home/claude/travail/lot15'); sys.path.insert(0, '/home/claude/travail/lot12')
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from proj import rendre, boite
from px import hx
import tex as T
import modeles as M
PLOMB = hx('a8763c')
def t_plateau():
    """Verre dépoli éclairé par-dessous ; un vitrail à losanges en cours d'assemblage sur la moitié gauche."""
    im = Image.new('RGBA', (16, 16)); p = im.load()
    cols = [hx('b02e26'), hx('3c44aa'), hx('fed83d'), hx('5e7c16')]
    for y in range(16):
        for x in range(16):
            base = hx('f4efe0') if (x * 5 + y * 3) % 7 else hx('ebe4d0')
            p[x, y] = base
            if x < 9 and 2 <= y < 14:
                if (x + y) % 6 == 0 or (x - y) % 6 == 0: p[x, y] = PLOMB
                else: p[x, y] = cols[((x + y) // 6 + (x - y) // 6) % 4]
    for x in range(10, 15): p[x, 11] = PLOMB                    # baguette de plomb posée, pas encore sertie
    return im
def t_feuille(c):
    im = Image.new('RGBA', (16, 16)); p = im.load()
    for y in range(16):
        for x in range(16):
            r, g, b, _ = hx(c); f = 1 + 0.08 * (((x * 7 + y * 13) % 11) / 10 - .5) + (0.15 if x < 2 else 0)
            p[x, y] = (min(255, int(r * f)), min(255, int(g * f)), min(255, int(b * f)), 255)
    return im
TX = dict(bois=T.t_bois(), boisv=T.t_bois(True), air=T.vrai('airain_block'), bande=T.vrai('airain_band'), plateau=t_plateau(),
          rouge=t_feuille('b02e26'), bleu=t_feuille('3c44aa'), jaune=t_feuille('fed83d'), vert=t_feuille('5e7c16'), clair=t_feuille('dfe9ee'), panneau=T.t_panneau())
def modele():
    el = []
    M.pieds(el, ((1, 1), (13, 1), (1, 13), (13, 13)), 13, cerclage=3)            # pieds de noyer, sabots et cerclages d'airain
    el.append(boite([1, 3, 1], [15, 4, 15], 'bois'))                              # tablette basse
    for i, c in enumerate(('clair', 'bleu', 'rouge')):                            # feuilles de verre empilées
        el.append(boite([2.5 + i * .5, 4 + i * .6, 2.5 + i * .3], [12.5 - i * .5, 4.6 + i * .6, 12 - i * .4], c))
    el.append(boite([0, 12, 0], [16, 14, 16], {'*': 'bois', 'north': 'panneau', 'south': 'panneau'}))   # ceinture (caisson de la lampe)
    el.append(boite([-.3, 13.5, -.3], [16.3, 14, 16.3], 'air'))                   # filet d'airain
    for (f, t) in (([0, 14, 0], [16, 15, 2]), ([0, 14, 14], [16, 15, 16]), ([0, 14, 2], [2, 15, 14]), ([14, 14, 2], [16, 15, 14])):
        el.append(boite(f, t, 'bois'))                                            # cadre du plateau
    el.append(boite([2, 14, 2], [14, 14.6, 14], {'*': 'air', 'up': 'plateau'}))   # plateau de verre éclairé (en retrait)
    # râtelier à l'arrière : montants d'airain et feuilles de verre debout
    for x in (1, 14.5): el.append(boite([x, 15, 13], [x + .5, 23, 15.5], 'air'))
    el.append(boite([1, 22.5, 13], [15, 23, 15.5], 'bande'))
    for i, c in enumerate(('rouge', 'jaune', 'bleu', 'vert', 'clair')):
        x0 = 2.2 + i * 2.5
        el.append(boite([x0, 15, 13.4], [x0 + 2.2, 21.5 - (i % 2) * 1.5, 13.9 + .2 * (i % 2)], c))
    # outils : rouleau de plomb, coupe-verre
    el.append(boite([10.5, 15, 3], [13.5, 16.5, 6], {'*': 'air', 'up': 'bande'}))
    el.append(boite([4, 14.6, 10.5], [8, 15, 11.2], 'boisv')); el.append(boite([8, 14.6, 10.6], [9, 15, 11.1], 'air'))
    return el
tx = {k: np.array(v) for k, v in TX.items()}
W = Image.new('RGBA', (3 * 340, 360), (139, 139, 139, 255))
for i, (v, t) in enumerate(((28, 150), (28, 210), (55, 160))):
    W.alpha_composite(rendre(modele(), tx, {'vue': [v, t], 'scale': [0.5] * 3}, 340, lumineux=('plateau',)), (i * 340, 10))
d = ImageDraw.Draw(W); F = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 16)
d.text((10, 6), "Glazier's Table", font=F, fill=(255, 255, 255))
W.save('/tmp/mob/glazier_table_3d.png')
