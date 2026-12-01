import sys; sys.path.insert(0, '/home/claude/travail/lot23')
from m23 import *
def murs_octo(cx, cz, r, ep, y0, y1, tex, tex_haut=None):
    """Bassin octogonal : huit pans (rotations de 45°, faisables en modèle), margelle au sommet."""
    l = []
    cote = 2 * r * math.tan(math.pi / 8) + .2
    for k in range(8):
        a = k * 45
        e = B((cx - cote / 2, y0, cz - r), (cx + cote / 2, y1, cz - r + ep), {'*': tex, 'up': tex_haut or tex})
        if a % 90 == 0:
            # pans droits : on tourne à la main (quart de tour)
            q = a // 90
            (x0, y_0, z0), (x1, y_1, z1) = e['from'], e['to']
            for _ in range(q):
                x0, z0, x1, z1 = cx - (z1 - cz), cz + (x0 - cx), cx - (z0 - cz), cz + (x1 - cx)
                x0, x1 = min(x0, x1), max(x0, x1); z0, z1 = min(z0, z1), max(z0, z1)
            e['from'], e['to'] = [x0, y_0, z0], [x1, y_1, z1]; l.append(e)
        else:
            q = (a - 45) // 90
            (x0, y_0, z0), (x1, y_1, z1) = e['from'], e['to']
            for _ in range(q):
                x0, z0, x1, z1 = cx - (z1 - cz), cz + (x0 - cx), cx - (z0 - cz), cz + (x1 - cx)
                x0, x1 = min(x0, x1), max(x0, x1); z0, z1 = min(z0, z1), max(z0, z1)
            e['from'], e['to'] = [x0, y_0, z0], [x1, y_1, z1]
            e['rotation'] = {'axis': 'y', 'angle': -45, 'origin': [cx, y0, cz]}
            l.append(e)
    return l
def disque_octo(cx, cz, r, y0, y1, tex):
    k = r * .414
    return [B((cx - r, y0, cz - k), (cx + r, y1, cz + k), tex), B((cx - k, y0, cz - r), (cx + k, y1, cz + r), tex),
            B((cx - r * .7, y0, cz - r * .7), (cx + r * .7, y1, cz + r * .7), tex)]
def fontaine():
    c = 24; l = []
    l += disque_octo(c, c, 24, 0, 1.5, 'polished_black_marble')                       # dallage du pied
    l += murs_octo(c, c, 23, 2.4, 1.5, 7, 'polished_white_marble', 'chiseled_white_marble')   # margelle de marbre
    l += disque_octo(c, c, 20.3, 1.5, 2.0, 'marble_tiles')                                # fond du bassin
    l += disque_octo(c, c, 20.3, 5.6, 5.8, 'eau')                                         # eau du bassin
    for k in range(8):                                                                  # filet d'or au haut de la margelle
        pass
    # fût central : base noire, colonne cannelée de marbre, bague d'or
    l += disque_octo(c, c, 5, 1.5, 4, 'polished_black_marble') + disque_octo(c, c, 3.6, 4, 19, 'white_marble_pillar') + disque_octo(c, c, 4.2, 12, 13, 'or')
    # quatre bouches d'airain sur le fût, jets en arc vers le bassin
    for dx, dz in ((0, -1), (1, 0), (0, 1), (-1, 0)):
        bx, bz = c + dx * 4, c + dz * 4
        l.append(B((bx - 1, 9.5, bz - 1), (bx + 1, 11.5, bz + 1), 'airain_block'))
        for i in range(5):
            t = (i + 1) / 5; x = c + dx * (5 + 9 * t); z = c + dz * (5 + 9 * t); y = 10.5 + 2.2 * t - 7 * t * t
            l.append(B((x - .45, y - .4, z - .45), (x + .45, y + .4, z + .45), 'jet'))
    # vasque d'airain en haut, eau, rideau d'eau qui retombe, fleuron
    l += disque_octo(c, c, 2.6, 19, 21, 'airain_block') + disque_octo(c, c, 9, 21, 23, 'airain_band') + murs_octo(c, c, 9, 1, 23, 24.2, 'airain_block')
    l += disque_octo(c, c, 8, 23.6, 23.8, 'eau')
    for k in range(8):
        a = math.radians(k * 45 + 22.5); x, z = c + math.sin(a) * 9.6, c + math.cos(a) * 9.6
        l.append(B((x - .4, 5.8, z - .4), (x + .4, 23.4, z + .4), 'jet'))
    l += disque_octo(c, c, 1.6, 23.8, 27, 'airain_fluted') + disque_octo(c, c, 2.4, 27, 28.4, 'or') + [B((c - .8, 28.4, c - .8), (c + .8, 30.4, c + .8), 'or')]
    return l
