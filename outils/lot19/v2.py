# Déco industrielle, passe 2 : matières du pack (airain cannelé et riveté, ardoise taillée, émail, grilles, voyants, cadrans,
# cuivre, noyer, cuir) ; l'acier seulement en appoint
import sys; sys.path.insert(0, '/home/claude/travail/lot9'); sys.path.insert(0, '/home/claude/travail/lot19')
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from proj import rendre, boite
import tex as T
B_ = '/home/claude/airain-mod-create-integration/src/main/resources/assets/airain/textures/block/'
def V(n): return Image.open(B_ + n + '.png').convert('RGBA').crop((0, 0, 16, 16))
TX = dict(T.TEX)
for n in ('airain_panel', 'riveted_airain', 'cut_slate', 'slate', 'enamel', 'airain_grate', 'lamp_red_glass', 'lamp_warm', 'gauge_face',
          'airain_fluted', 'chiseled_slate', 'bench_copper', 'sign_plain', 'furniture_panel', 'furniture_wood', 'furniture_leather_tufted',
          'yellow_hazard_stripes', 'airain_band', 'airain_block'):
    TX[n] = V(n)
PLEIN = {k: (0, 0, 16, 16) for k in ('north', 'south', 'east', 'west', 'up', 'down')}
def b(f, t, tex, plein=False):
    k = int(f[0] // 16) * 16 if f[0] >= 0 else 0; j = 16 if f[1] >= 16 else 0
    e = boite([f[0] - k, f[1] - j, f[2]], [t[0] - k, t[1] - j, t[2]], tex, uvs=PLEIN if plein else None)
    e['from'], e['to'] = list(f), list(t); return e
def tourne(el, axe, ang, org):
    for e in el: e['rotation'] = {'axis': axe, 'angle': ang, 'origin': org}
    return el
def lunette(l, x0, y0, z, s, tex='gauge_face'):
    """Cadran dans une lunette d'airain (face nord)."""
    l.append(b([x0 - 1, y0 - 1, z + .3], [x0 + s + 1, y0 + s + 1, z + .8], 'airain_block'))
    l.append(b([x0, y0, z], [x0 + s, y0 + s, z + .3], {'*': 'airain_block', 'north': tex}, plein=True))
def pupitre(curs=(15, 9, 4, 0, 12, 7)):
    l = []
    for x0 in (0, 16, 32): l.append(b([x0, 0, 2], [x0 + 16, 1, 16], 'chiseled_slate'))
    for x0 in (0, 16, 32):
        l.append(b([x0, 1, 3.5], [x0 + 16, 9.5, 16], {'*': 'cut_slate'}))                                   # caisson d'ardoise
        l.append(b([x0 + 4, 3, 3.2], [x0 + 12, 7, 3.5], {'*': 'airain_block', 'north': 'airain_grate'}, plein=True))   # grille d'aération
        l.append(b([x0 + 6, 7.5, 3.2], [x0 + 10, 8.8, 3.5], 'enamel', plein=True))                      # plaque émaillée
    for x in (0, 15.5, 31.5, 46.5):                                                                      # pilastres cannelés
        l.append(b([max(0, x - .5) if x else 0, 1, 2.8], [min(48, x + 2), 9.5, 16], 'airain_fluted'))
    for x0 in (0, 16, 32): l.append(b([x0, 9.5, 2.5], [x0 + 16, 10.5, 16.3], 'airain_band'))
    # plan incliné : plaque d'ardoise cerclée d'airain ; glissières en lunette d'airain, manettes à poignée rouge, voyants en coupelle
    pl = []
    for x0 in (0, 16, 32):
        pl.append(b([x0, 10, 0.5], [x0 + 16, 11.5, 16.5], {'*': 'airain_band', 'up': 'slate'}))
    for i, v in enumerate(curs):
        x = 2.5 + i * 8
        pl += [b([x - .5, 11.5, 2.5], [x + 5.5, 11.8, 3], 'airain_block'), b([x - .5, 11.5, 12.5], [x + 5.5, 11.8, 13], 'airain_block'),
               b([x - .5, 11.5, 3], [x, 11.8, 12.5], 'airain_block'), b([x + 5, 11.5, 3], [x + 5.5, 11.8, 12.5], 'airain_block')]
        pl.append(b([x + 2, 11.4, 3], [x + 3, 11.6, 12.5], 'noir'))                                     # fente
        z = 11.5 - v * 8 / 15
        pl.append(b([x + 2.2, 11.5, z - .5], [x + 2.8, 13.5, z + .5], 'airain_block'))                  # tige
        pl.append(b([x + .8, 13.5, z - 1], [x + 4.2, 15, z + 1], 'sign_plain', plein=True))              # poignée rouge
        pl.append(b([x, 11.5, 13.5], [x + 5, 11.9, 15.8], {'*': 'airain_block', 'up': 'enamel'}, plein=True))   # étiquette
        pl.append(b([x + 1.5, 11.5, .9], [x + 3.5, 12, 2.3], 'airain_block'))                           # coupelle
        pl.append(b([x + 1.8, 12, 1.1], [x + 3.2, 13, 2.1], 'lamp_red_glass' if v else 'eteint', plein=True))   # voyant
    l += tourne(pl, 'x', -22.5, [24, 10, 0.5])
    # fronton de noyer, corniche d'airain, trois cadrans en lunette, voyants chauds entre eux
    for x0 in (0, 16, 32):
        l.append(b([x0, 16, 14.5], [x0 + 16, 23, 16], {'*': 'furniture_wood', 'north': 'furniture_panel'}, plein=True))
        l.append(b([x0, 23, 14], [x0 + 16, 24, 16.4], 'airain_band'))
    for x0 in (4.5, 20.5, 36.5): lunette(l, x0, 17, 13.6, 7)
    for x0 in (14.5, 30.5): l.append(b([x0, 19.5, 13.8], [x0 + 3, 21, 14.5], 'lamp_warm', plein=True))
    return l
def recepteur():
    l = [b([1.5, 0, 1.5], [14.5, 1.5, 14.5], 'chiseled_slate'), b([1, 1.5, 1], [15, 2.2, 15], 'airain_band'),
         b([2.5, 2.2, 2.5], [13.5, 10, 13.5], {'*': 'cut_slate', 'up': 'slate'})]
    for (x, z) in ((2, 2), (12.5, 2), (2, 12.5), (12.5, 12.5)): l.append(b([x, 2.2, z], [x + 1.5, 10.5, z + 1.5], 'airain_fluted'))
    lunette(l, 4.5, 3.5, 1.6, 7)
    l.append(b([4, 10, 4], [12, 10.8, 12], 'airain_block'))                                             # bobine : flasques, cuivre
    l.append(b([5, 10.8, 5], [11, 14, 11], 'bench_copper', plein=True))
    l.append(b([4, 14, 4], [12, 14.8, 12], 'airain_block'))
    l.append(b([7.3, 14.8, 7.3], [8.7, 16, 8.7], 'lamp_warm', plein=True))                              # filament
    return l
def couteau(ferme):
    l = [b([1.5, .5, 14], [14.5, 15.5, 16], {'*': 'airain_band', 'north': 'slate'}, plein=True)]
    for (f, t) in (([1, 0, 13.6], [15, 1, 16]), ([1, 15, 13.6], [15, 16, 16]), ([1, 1, 13.6], [2, 15, 16]), ([14, 1, 13.6], [15, 15, 16])):
        l.append(b(f, t, 'airain_block'))
    l.append(b([3, 1.2, 13.8], [13, 2.2, 14], 'yellow_hazard_stripes', plein=True))                     # bandeau de danger (en bas)
    for x in (4, 10.5):
        l.append(b([x - .5, 2, 12.5], [x + 2, 4.5, 14], 'enamel'))                                    # isolateurs de porcelaine
        l.append(b([x - .5, 9, 12.5], [x + 2, 11.5, 14], 'enamel'))
        l.append(b([x, 2.5, 11.5], [x + 1.5, 4.5, 12.5], 'bench_copper', plein=True))                 # charnières
        l.append(b([x - .3, 9.5, 11], [x + 1.8, 11.5, 12.5], 'bench_copper', plein=True))             # mâchoires
    # lame d'airain : deux couteaux, traverse, et la poignée isolée qui prolonge la lame vers le haut (dans l'axe, comme un vrai sectionneur)
    lame = [b([4.3, 3.5, 11.6], [5.2, 11, 12.3], 'airain_block'), b([10.8, 3.5, 11.6], [11.7, 11, 12.3], 'airain_block'),
            b([4.3, 10.2, 11.4], [11.7, 11, 12.5], 'airain_block'), b([7.4, 11, 11.5], [8.6, 12, 12.4], 'airain_block'),
            b([6.9, 12, 11.2], [9.1, 15, 12.7], 'sign_plain', plein=True), b([6.7, 14.6, 11], [9.3, 15.2, 12.9], 'airain_block')]
    if not ferme: tourne(lame, 'x', -45, [8, 3.75, 11.95])
    return l + lame
def panneau():
    l = [b([0, 0, 15], [16, 16, 16], {'*': 'furniture_wood', 'north': 'furniture_panel'}, plein=True)]
    for (f, t) in (([0, 0, 14.5], [16, 1, 16]), ([0, 15, 14.5], [16, 16, 16]), ([0, 1, 14.5], [1, 15, 16]), ([15, 1, 14.5], [16, 15, 16])):
        l.append(b(f, t, 'airain_band'))
    l.append(b([5, 13, 14.6], [11, 14.6, 15], 'enamel', plein=True))                                   # plaque d'en-tête
    # silhouettes peintes, à peine plus grandes que l'outil ; la scie est décrochée : on ne voit que sa silhouette
    for (x0, y0, x1, y1) in ((2.6, 3.6, 4.9, 11.4), (1.6, 10.1, 5.9, 12.4), (7.6, 2.6, 9.4, 10.4), (6.1, 9.1, 10.9, 11.9),
                             (12, 3, 13.6, 9.6), (11.4, 9.6, 14.2, 11.6)):
        l.append(b([x0, y0, 14.92], [x1, y1, 15.0], 'enamel'))
    l.append(b([3, 4, 14.3], [4.5, 11, 14.6], 'airain_block')); l.append(b([2, 10.5, 14.3], [5.5, 12, 14.6], 'airain_block'))   # clé
    l.append(b([8, 3, 14.3], [9, 10, 14.6], 'furniture_wood')); l.append(b([6.5, 9.5, 14.3], [10.5, 11.5, 14.6], 'acier'))       # marteau
    for x in (3.4, 8.1, 12.4): l.append(b([x, 12, 14.2], [x + .8, 12.8, 15], 'airain_block'))
    return l
def tabouret():
    l = [b([3, 9.5, 3], [13, 11, 13], {'*': 'furniture_leather', 'up': 'furniture_leather_tufted'}, plein=True),
         b([2.7, 8.8, 2.7], [13.3, 9.5, 13.3], 'airain_band'), b([4, 8.2, 4], [12, 8.8, 12], 'furniture_wood')]
    l.append(b([6.8, 2, 6.8], [9.2, 8.2, 9.2], 'acier')); l.append(b([6.3, 6, 6.3], [9.7, 7, 9.7], 'airain_block'))
    for (f, t) in (([1, 0, 7], [7, 2, 9]), ([9, 0, 7], [15, 2, 9]), ([7, 0, 1], [9, 2, 7]), ([7, 0, 9], [9, 2, 15])): l.append(b(f, t, 'noir'))
    for (x, z) in ((0.5, 6.7), (14, 6.7), (6.7, 0.5), (6.7, 14)): l.append(b([x, 0, z], [x + 1.5, .8, z + 2.6], 'airain_block'))
    for (f, t) in (([4, 4, 4], [12, 4.8, 5]), ([4, 4, 11], [12, 4.8, 12]), ([4, 4, 5], [5, 4.8, 11]), ([11, 4, 5], [12, 4.8, 11])): l.append(b(f, t, 'airain_band'))
    return l
TX['furniture_leather'] = V('furniture_leather')
tx = {k: np.array(v) for k, v in TX.items()}
F = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 17)
LUM = ('lamp_red_glass', 'lamp_warm', 'gauge_face', 'enamel')
def vue(el, sc, ang, N, dx=0, dy=0):
    for e in el:
        e['from'] = [e['from'][0] + dx, e['from'][1] + dy, e['from'][2]]; e['to'] = [e['to'][0] + dx, e['to'][1] + dy, e['to'][2]]
    return rendre(el, tx, {'vue': list(ang), 'scale': [sc] * 3}, N, lumineux=LUM)
W = Image.new('RGBA', (1260, 860), (139, 139, 139, 255)); d = ImageDraw.Draw(W)
items = [('Control desk (3 blocks, 6 sliders)', vue(pupitre(), .3, (30, 200), 540, dx=-16, dy=-9), (0, 10)),
         ('Analog receiver', vue(recepteur(), .62, (28, 200), 340), (560, 10)),
         ('Knife switch (open)', vue(couteau(False), .8, (12, 215), 300), (900, 10)),
         ('Knife switch (closed)', vue(couteau(True), .8, (12, 215), 300), (900, 400)),
         ('Tool board', vue(panneau(), .62, (12, 195), 340), (560, 400)),
         ('Workshop stool', vue(tabouret(), .62, (25, 200), 340), (200, 480))]
for n, im, (x, y) in items:
    W.alpha_composite(im, (x, y + 24)); d.text((x + 10, y), n, font=F, fill=(255, 255, 255))
W.save('/tmp/mob/industrial_v2.png'); print('ok')
