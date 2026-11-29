import sys; sys.path.insert(0, '/home/claude/travail/lot9'); sys.path.insert(0, '/home/claude/travail/lot19')
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from proj import rendre
from tex import TEX
import modeles as M
tx = {k: np.array(v) for k, v in TEX.items()}
F = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 17)
def vue(el, sc, ang=(30, 150), N=340, dx=0, dy=0, lum=()):
    for e in el:
        e['from'] = [e['from'][0] + dx, e['from'][1] + dy, e['from'][2]]; e['to'] = [e['to'][0] + dx, e['to'][1] + dy, e['to'][2]]
    return rendre(el, tx, {'vue': list(ang), 'scale': [sc] * 3}, N, lumineux=lum)
P = [('Control desk (3 blocks, 6 sliders)', vue(M.pupitre(), .3, ang=(30, 200), N=520, dx=-16, dy=-6, lum=('vert', 'email')), 520),
     ('Analog receiver', vue(M.recepteur(), .55, ang=(28, 200), lum=('vert',)), 340),
     ('Knife switch (open / closed)', None, 340), ('Tool board', vue(M.panneau(), .55, ang=(12, 195)), 340), ('Workshop stool', vue(M.tabouret(), .6, ang=(25, 200)), 340)]
cs = Image.new('RGBA', (340, 340)); a = vue(M.couteau(False), .85, ang=(12, 215), N=240); bb = vue(M.couteau(True), .85, ang=(12, 215), N=240)
cs.alpha_composite(a, (-30, 40)); cs.alpha_composite(bb, (130, 40))
P[2] = (P[2][0], cs, 340)
W = Image.new('RGBA', (520 + 340 * 2 + 40, 2 * 370 + 20), (139, 139, 139, 255)); d = ImageDraw.Draw(W)
pos = [(10, 10), (540, 10), (890, 10), (540, 380), (890, 380)]
for (n, im, s), (x, y) in zip(P, pos):
    W.alpha_composite(im, (x, y + 24)); d.text((x + 6, y), n, font=F, fill=(255, 255, 255))
W.save('/tmp/mob/industrial_v1.png'); print(W.size)
