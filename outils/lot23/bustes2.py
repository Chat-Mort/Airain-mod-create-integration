# Bustes, passe 2 : formes simples, détails peints au pixel (1 texel = 1 pixel du monde), relief seulement pour le nez et les attributs
import sys; sys.path.insert(0, '/home/claude/travail/lot23')
from m23 import *
M0, M1, M2, M3, M4 = (234, 231, 223, 255), (247, 245, 239, 255), (214, 209, 198, 255), (192, 185, 172, 255), (165, 157, 143, 255)
OR1, OR2, OR3 = hx('f2cc6a'), hx('d9a640'), hx('9c6e22')
AIR1, AIR2, AIR3 = hx('f0cf86'), hx('d6a85a'), hx('94652c')
def atlas(fig):
    im = Image.new('RGBA', (64, 64), M0); p = im.load()
    def r(x, y, w, h, c):
        for yy in range(y, y + h):
            for xx in range(x, x + w): p[xx, yy] = c
    def cheveux(x0, y0, w, h, dense=True):
        for yy in range(y0, y0 + h):
            for xx in range(x0, x0 + w):
                p[xx, yy] = M2 if (xx + yy // 2) % 3 == 0 else (M3 if (xx * 7 + yy * 3) % 11 == 0 else M0)
    # ---- tête : face (0,0) 8x8
    r(0, 0, 8, 8, M0)
    r(1, 2, 2, 1, M1); r(5, 2, 2, 1, M1)                      # arcades éclairées
    r(1, 3, 2, 1, M3); r(5, 3, 2, 1, M3)                      # orbites
    p[1, 3] = M4; p[6, 3] = M4; r(1, 4, 2, 1, M2); r(5, 4, 2, 1, M2)   # coin intérieur sombre, cerne
    r(4, 3, 1, 3, M2); p[4, 5] = M3                           # ombre du nez (lumière à gauche)
    r(3, 6, 2, 1, M3); r(2, 6, 1, 1, M2); r(5, 6, 1, 1, M2)   # bouche
    r(3, 7, 2, 1, M1)                                         # menton
    r(0, 0, 1, 8, M2); r(7, 0, 1, 8, M3)                      # modelé des joues
    # côtés (8,0) gauche du personnage et (16,0) droite ; dos (24,0) ; dessus (32,0) ; dessous (40,0)
    for x0 in (8, 16):
        r(x0, 0, 8, 8, M0); r(x0 + 3, 3, 2, 3, M2); p[x0 + 3, 4] = M3   # oreille
    r(24, 0, 8, 8, M0); r(32, 0, 8, 8, M0); r(40, 0, 8, 8, M2)
    # ---- buste : devant (0,8) 13x5 ; côtés (16,8),(24,8) 6x5 ; dos (32,8) ; dessus (0,16) 13x6 ; dessous (48,8)
    r(0, 8, 13, 5, M0); r(16, 8, 6, 5, M2); r(24, 8, 6, 5, M2); r(32, 8, 13, 5, M2); r(0, 16, 13, 6, M1); r(48, 8, 13, 6, M3)
    r(4, 8, 5, 1, M2)                                         # creux du cou
    # ---- cou (0,24) 4x4
    r(0, 24, 4, 4, M0); r(3, 24, 1, 4, M2)
    if fig in ('emperor', 'engineer', 'centurion'):
        cheveux(0, 0, 8, 1); p[0, 1] = p[7, 1] = M2           # mèches sur le front
        for x0 in (8, 16): cheveux(x0, 0, 8, 3); cheveux(x0 + (5 if x0 == 8 else 0), 3, 3, 3)
        cheveux(24, 0, 8, 7); cheveux(32, 0, 8, 8)
    if fig == 'emperor':
        # toge : pan en biais de l'épaule gauche (à droite vu de face) vers la hanche, plis
        for i in range(5):
            for k in range(4): x = 12 - i - k * 2; y = 8 + i
            for x in range(13):
                if (x + (12 - (8 + i - 8))) % 4 == 0 and x > 6 - i: p[x, 8 + i] = M3
        for i in range(5):
            x = 11 - i * 2
            for d in range(3):
                if 0 <= x + d < 13: p[x + d, 8 + i] = M1 if d == 1 else M3
        p[9, 9] = OR1; p[10, 9] = OR2; p[9, 10] = OR2; p[10, 10] = OR3      # fibule d'or
    if fig == 'priestess':
        for x0 in (8, 16, 24, 32): r(x0, 0, 8, 8, M1 if x0 == 32 else M0)
        for x0 in (8, 16):
            for yy in range(8): p[x0 + (yy % 3) + 2, yy] = M2               # plis du voile
        for yy in range(8): p[24 + (yy % 4) * 2, yy] = M2
        r(0, 0, 8, 1, M2); p[0, 1] = p[7, 1] = M2; r(0, 1, 1, 7, M3); r(7, 1, 1, 7, M3)   # voile autour du visage
        for x in range(13):
            for yy in range(5):
                if (x + yy) % 4 == 0: p[x, 8 + yy] = M2                   # voile tombé en plis
        p[6, 9] = (150, 100, 200, 255)                                       # pendentif d'Écho
    if fig == 'centurion':
        for x in range(13):
            for yy in range(5): p[x, 8 + yy] = AIR2
        r(0, 8, 13, 1, AIR1); r(0, 12, 13, 1, AIR3)
        r(6, 9, 1, 3, AIR3); r(2, 10, 3, 1, AIR3); r(8, 10, 3, 1, AIR3)    # reliefs de la cuirasse
        p[3, 9] = p[9, 9] = OR1                                              # phalères
        for x0 in (16, 24, 32): r(x0, 8, 6 if x0 < 32 else 13, 5, AIR2)
    if fig == 'engineer':
        r(0, 0, 8, 1, M2)
        r(2, 9, 1, 4, M3); r(10, 9, 1, 4, M3); r(3, 8, 1, 2, M4); r(9, 8, 1, 2, M4)   # revers du manteau
        p[6, 10] = OR1; p[5, 10] = p[7, 10] = p[6, 9] = p[6, 11] = OR2                # broche en rouage
        r(3, 5, 3, 1, M3)                                                            # moustache (sur la face)
    # modelé : dégradé vertical (lumière d'en haut) sur la tête et le buste, sans toucher aux couleurs d'or ni d'airain
    def degrade(x0, y0, w, h, fort=10):
        for yy in range(y0, y0 + h):
            k = 1.03 - (yy - y0) / max(1, h - 1) * fort / 100
            for xx in range(x0, x0 + w):
                c = p[xx, yy]
                if abs(c[0] - c[1]) < 20 and abs(c[1] - c[2]) < 25: p[xx, yy] = tuple(min(255, int(v * k)) for v in c[:3]) + (255,)
    for x0 in (0, 8, 16, 24): degrade(x0, 0, 8, 8)
    for (x0, w) in ((0, 13), (16, 6), (24, 6), (32, 13)): degrade(x0, 8, w, 5, 14)
    return im
def boite_uv(f, t, tex, uv):
    e = B(f, t, tex)
    for k, v in uv.items():
        if k in e['faces']: e['faces'][k]['uv'] = tuple(c / 4 for c in v)
    return e
def buste2(fig):
    TX['b_' + fig] = atlas(fig); T = 'b_' + fig
    # socle octogonal de marbre noir, filet d'or, plaquette ; piédouche (pied rond du buste)
    l = [B((2.8, 0, 2), (13.2, 1.6, 14), 'polished_black_marble'), B((2, 0, 2.8), (14, 1.6, 13.2), 'polished_black_marble'),
         B((3, 1.6, 3), (13, 2, 13), 'or'), B((6, 0.3, 1.9), (10, 1.3, 2), 'or'),
         B((5.6, 2, 5.6), (10.4, 2.6, 10.4), 'polished_white_marble'), B((6.4, 2.6, 6.4), (9.6, 3.4, 9.6), 'statue')]
    U = {'north': (0, 8, 13, 13), 'south': (32, 8, 45, 13), 'east': (16, 8, 22, 13), 'west': (24, 8, 30, 13), 'up': (0, 16, 13, 22), 'down': (48, 8, 61, 14)}
    # buste : bas étroit (coupe en piédouche), poitrine, épaules arrondies plus basses
    l.append(boite_uv((4.5, 3.4, 5.6), (11.5, 4.6, 10.4), T, {k: (v[0] + 3, v[1] + 4, v[2] - 3, v[3]) if k in ('north', 'south') else v for k, v in U.items()}))
    l.append(boite_uv((2.5, 4.6, 5), (13.5, 8.6, 11), T, {k: (v[0] + 1, v[1], v[2] - 1, v[3] - 1) if k in ('north', 'south', 'up', 'down') else (v[0], v[1], v[2], v[3] - 1) for k, v in U.items()}))
    for x0, x1 in ((1.6, 2.5), (13.5, 14.4)):
        l.append(boite_uv((x0, 5.2, 5.5), (x1, 8.0, 10.5), T, {'north': (0, 9, 1, 12), 'south': (32, 9, 33, 12), 'east': (16, 9, 21, 12), 'west': (24, 9, 29, 12), 'up': (0, 17, 1, 22), 'down': (48, 8, 49, 13)}))
    l.append(boite_uv((6.4, 8.6, 6.4), (9.6, 9.6, 9.6), T, {k: (0, 24, 3, 27) for k in ('north', 'south', 'east', 'west', 'up', 'down')}))
    l.append(boite_uv((4.5, 9.4, 4.5), (11.5, 16.4, 11.5), T, {'north': (0, 0, 8, 8), 'east': (8, 0, 16, 8), 'west': (16, 0, 24, 8), 'south': (24, 0, 32, 8), 'up': (32, 0, 40, 8), 'down': (40, 0, 48, 8)}))
    l.append(B((7.55, 11.6, 4.0), (8.45, 13.4, 4.5), 'statue'))                              # nez en relief
    if fig == 'emperor':
        l += [B((4.32, 14.3, 4.32), (11.67, 14.82, 11.67), 'or_s')]
        for i in range(8): l.append(B((4.5 + i * .88, 14.6 + .3 * (i % 2), 4.1), (5.1 + i * .88, 15.2 + .3 * (i % 2), 4.3), 'or'))
        for z in (5.4, 7.2, 9.0): l += [B((4.1, 14.6, z), (4.3, 15.3, z + .7), 'or'), B((11.7, 14.6, z), (11.9, 15.3, z + .7), 'or')]
        l.append(B((7.3, 13.95, 11.67), (8.7, 15.0, 12.02), 'or'))
    if fig == 'priestess':
        l += [B((4.15, 10.1, 5.02), (11.85, 16.75, 11.85), 'statue'), B((4.24, 16.4, 4.32), (11.76, 16.75, 5.02), 'statue')]   # voile
        l[-2]['faces']['north']['texture'] = '#statue'
        l += [B((4.68, 15.0, 4.24), (11.33, 15.44, 4.41), 'or'), B((7.65, 14.91, 4.15), (8.35, 15.61, 4.24), 'gemme')]
        l += anneau(8, 12.9, 11.9, 12.3, 5.0, .7, 'or')
    if fig == 'centurion':
        l += [B((4.24, 13.95, 4.24), (11.76, 16.23, 11.76), 'airain_block'), B((4.85, 16.23, 4.85), (11.15, 16.84, 11.15), 'airain_block'), B((4.06, 13.69, 4.06), (11.94, 14.12, 11.94), 'or_s'),
              B((3.98, 10.98, 4.85), (4.5, 13.78, 8.53), 'airain_block'), B((11.5, 10.98, 4.85), (12.02, 13.78, 8.53), 'airain_block'),
              B((4.5, 10.8, 11.33), (11.5, 13.78, 12.02), 'airain_block'),
              B((7.39, 16.84, 7.39), (8.61, 17.36, 8.61), 'airain_block'), B((4.68, 17.36, 7.48), (11.33, 18.94, 8.53), 'rouge_plume'), B((4.15, 17.62, 7.48), (4.68, 18.59, 8.53), 'rouge_plume'), B((11.33, 17.62, 7.48), (11.85, 18.59, 8.53), 'rouge_plume')]
    if fig == 'engineer':
        l += [B((4.32, 15.88, 4.32), (11.67, 16.93, 11.67), 'statue'), B((4.68, 15.88, 3.1), (11.33, 16.23, 4.32), 'statue'),
              B((4.41, 14.82, 4.41), (11.59, 15.18, 11.59), 'noir'), B((5.02, 14.48, 4.06), (7.48, 15.7, 4.41), 'airain_block'), B((8.53, 14.48, 4.06), (10.98, 15.7, 4.41), 'airain_block'),
              B((5.46, 14.74, 4.02), (7.04, 15.44, 4.06), 'airain_glass'), B((8.96, 14.74, 4.02), (10.54, 15.44, 4.06), 'airain_glass')]
    return l
def anneau(cx, cy, z0, z1, r, ep, tex, n=16):
    l = []
    for k in range(n):
        a = k * 360 / n; seg = 2 * r * math.tan(math.pi / n) + .15
        l += rot([B((cx - seg / 2, cy + r - ep / 2, z0), (cx + seg / 2, cy + r + ep / 2, z1), tex)], 'z', a, [cx, cy, z0])
    return l
