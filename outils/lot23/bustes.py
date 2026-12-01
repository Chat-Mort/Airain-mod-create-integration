import sys; sys.path.insert(0, '/home/claude/travail/lot23')
from m23 import *
def anneau(cx, cy, z0, z1, r, ep, tex, n=16):
    """Anneau vertical en 16 pans (rotations de 22,5° : faisable en modèle)."""
    l = []
    for k in range(n):
        a = k * 360 / n; seg = 2 * r * math.tan(math.pi / n) + .15
        l += rot([B((cx - seg / 2, cy + r - ep / 2, z0), (cx + seg / 2, cy + r + ep / 2, z1), tex)], 'z', a, [cx, cy, z0])
    return l
def buste(fig, k=1.0, y0=0.0, socle=True):
    """Buste de marbre, face au nord. k : échelle autour du centre (1 = buste d'un bloc), y0 : hauteur du pied."""
    c = 8
    def b(x0, y_0, z0, x1, y_1, z1, t):
        return B((c + (x0 - c) * k, y0 + y_0 * k, c + (z0 - c) * k), (c + (x1 - c) * k, y0 + y_1 * k, c + (z1 - c) * k), t)
    def rond(x0, y_0, z0, x1, y_1, z1, t, r=.6):
        """Pavé aux arêtes adoucies : trois pavés croisés."""
        return [b(x0 + r, y_0, z0 + r, x1 - r, y_1, z1 - r, t), b(x0, y_0 + r, z0 + r, x1, y_1 - r, z1 - r, t), b(x0 + r, y_0 + r, z0, x1 - r, y_1 - r, z1, t)]
    l = []
    if socle:
        l += rond(3, 0, 3, 13, 2, 13, 'polished_black_marble', .8) + [b(3.6, 2, 3.6, 12.4, 2.4, 12.4, 'or'), b(4.4, 2.4, 4.4, 11.6, 3, 11.6, 'polished_white_marble'),
              b(6, .5, 2.9, 10, 1.6, 3.0, 'or')]                                         # socle octogonal, filet d'or, plaquette
    # buste taillé en piédouche : étroit en bas, large aux épaules
    l += rond(5.2, 3, 5.6, 10.8, 3.9, 10.4, 'statue', .4) + rond(4.0, 3.9, 5.2, 12.0, 5.2, 10.8, 'statue', .6)
    l += rond(3.2, 5.2, 5.0, 12.8, 6.9, 11.0, 'statue', .8) + rond(4.4, 6.9, 5.6, 11.6, 7.7, 10.4, 'statue', .6)
    l += rond(6.6, 7.5, 6.5, 9.4, 9.6, 9.4, 'statue', .4)                                  # cou
    # tête : crâne arrondi, mâchoire plus étroite, oreilles
    l += rond(5.3, 10.4, 5.3, 10.7, 15.4, 10.7, 'statue', .7) + rond(5.8, 9.2, 5.4, 10.2, 10.6, 10.2, 'statue', .5)
    l += [b(5.0, 11.4, 7.4, 5.3, 12.8, 8.8, 'statue'), b(10.7, 11.4, 7.4, 11.0, 12.8, 8.8, 'statue')]
    # visage : arcade, orbites, nez, narines, bouche, menton
    l += [b(5.9, 12.9, 5.0, 10.1, 13.3, 5.3, 'statue'), b(6.3, 12.1, 5.25, 7.5, 12.8, 5.3, 'statue_o'), b(8.5, 12.1, 5.25, 9.7, 12.8, 5.3, 'statue_o'),
          b(6.7, 12.3, 5.2, 7.1, 12.6, 5.25, 'oeil'), b(8.9, 12.3, 5.2, 9.3, 12.6, 5.25, 'oeil'),
          b(7.6, 11.1, 4.75, 8.4, 12.9, 5.3, 'statue'), b(7.3, 11.0, 4.85, 8.7, 11.4, 5.3, 'statue'),
          b(7.2, 10.25, 5.35, 8.8, 10.5, 5.4, 'statue_o'), b(7.3, 9.3, 5.15, 8.7, 9.9, 5.4, 'statue')]
    cheveux = [b(5.15, 14.5, 5.15, 10.85, 15.7, 10.85, 'cheveux'), b(5.15, 10.6, 10.2, 10.85, 15.5, 10.95, 'cheveux'),
               b(5.05, 12.8, 5.6, 5.4, 15.2, 10.4, 'cheveux'), b(10.6, 12.8, 5.6, 10.95, 15.2, 10.4, 'cheveux')]
    if fig == 'emperor':
        l += cheveux
        l += [b(5.0, 13.8, 5.0, 11.0, 14.3, 11.0, 'or_s')]                                  # couronne de laurier : bandeau et feuilles en quinconce
        for i in range(7):
            x = 5.4 + i * .8; up = i % 2
            l.append(b(x, 14.0 + .25 * up, 4.8, x + .6, 14.6 + .25 * up, 5.0, 'or'))
        for z in (6.2, 7.6, 9.0):
            l += [b(4.8, 14.0, z, 5.0, 14.7, z + .7, 'or'), b(11.0, 14.0, z, 11.2, 14.7, z + .7, 'or')]
        l += [b(7.4, 13.4, 10.9, 8.6, 14.4, 11.2, 'or')]                                    # nœud derrière
        # toge : pan sur l'épaule gauche (vue de face : à droite), plis en biais, fibule d'or
        plis = []
        for i in range(4):
            plis.append(B((4.2 + i * 1.6, 3.4 + i * .9, 4.85), (5.4 + i * 1.6, 7.2, 5.05), 'statue_o' if i % 2 else 'statue'))
        l += rot(plis, 'z', -22.5, [8, 5, 5])
        l += [b(4.0, 6.0, 4.9, 6.6, 7.4, 11.1, 'statue'), b(4.6, 6.2, 4.75, 5.8, 7.0, 4.9, 'or')]
    if fig == 'priestess':
        l += [b(4.8, 9.8, 5.9, 11.2, 15.9, 11.3, 'statue'), b(4.9, 15.5, 5.0, 11.1, 15.9, 5.9, 'statue'),        # voile sur la tête
              b(4.6, 9.2, 5.0, 5.4, 15.6, 6.0, 'statue'), b(10.6, 9.2, 5.0, 11.4, 15.6, 6.0, 'statue'),      # pans du voile qui encadrent le visage
              b(3.6, 5.4, 4.8, 12.4, 7.4, 11.2, 'statue')]                                                     # voile tombé sur les épaules
        l += [b(5.4, 14.2, 4.9, 10.6, 14.6, 5.0, 'or'), b(7.6, 14.1, 4.8, 8.4, 14.9, 4.9, 'gemme')]           # diadème, gemme d'Écho
        for i in range(3): l.append(b(5.0 + i * 2.4, 5.6, 4.7, 5.6 + i * 2.4, 7.2, 4.8, 'statue_o'))          # plis du voile
        l += anneau(c, y0 + 12.6 * k, c + 3.3 * k, c + 3.7 * k, 4.7 * k, .7 * k, 'or')                        # auréole
    if fig == 'centurion':
        l += rond(5.0, 13.0, 5.0, 11.0, 15.9, 11.0, 'airain_block', .7)                                      # casque
        l += [b(4.8, 12.9, 4.9, 11.2, 13.4, 11.1, 'or_s'), b(4.7, 10.0, 5.5, 5.3, 13.0, 8.8, 'airain_block'), b(10.7, 10.0, 5.5, 11.3, 13.0, 8.8, 'airain_block'),
              b(5.3, 10.6, 10.6, 10.7, 13.0, 11.4, 'airain_block')]                                         # bord, garde-joues, couvre-nuque
        l += [b(7.4, 15.8, 4.6, 8.6, 16.4, 11.4, 'airain_block'), b(4.2, 16.2, 7.3, 11.8, 18.2, 8.7, 'rouge_plume'), b(4.0, 16.6, 7.5, 4.2, 17.8, 8.5, 'rouge_plume'),
              b(11.8, 16.6, 7.5, 12.0, 17.8, 8.5, 'rouge_plume')]                                            # cimier transversal de centurion
        l += rond(3.3, 3.6, 4.9, 12.7, 7.0, 11.1, 'airain_block', .8)                                       # cuirasse
        l += [b(7.85, 3.9, 4.8, 8.15, 6.6, 4.9, 'or_s'), b(5.0, 5.4, 4.8, 7.2, 5.7, 4.9, 'or_s'), b(8.8, 5.4, 4.8, 11.0, 5.7, 4.9, 'or_s'),   # reliefs de la cuirasse
              b(6.0, 4.0, 4.75, 7.0, 5.0, 4.85, 'or'), b(9.0, 4.0, 4.75, 10.0, 5.0, 4.85, 'or')]             # phalères
    if fig == 'engineer':
        l += cheveux[1:]
        l += rond(5.0, 14.6, 4.8, 11.0, 15.8, 11.2, 'statue', .5) + [b(5.2, 14.6, 3.7, 10.8, 15.0, 5.0, 'statue')]   # casquette et visière
        l += [b(5.0, 13.7, 5.0, 11.0, 14.05, 11.05, 'noir'), b(5.6, 13.3, 4.7, 7.4, 14.6, 5.0, 'airain_block'), b(8.6, 13.3, 4.7, 10.4, 14.6, 5.0, 'airain_block'),
              b(6.0, 13.6, 4.65, 7.0, 14.3, 4.7, 'airain_glass'), b(9.0, 13.6, 4.65, 10.0, 14.3, 4.7, 'airain_glass')]   # lunettes relevées
        l += [b(6.8, 10.5, 5.25, 9.2, 10.85, 5.45, 'statue')]                                                  # moustache
        rev = [B((5.0, 4.0, 4.85), (6.4, 7.4, 5.05), 'statue_o')]; rev2 = [B((9.6, 4.0, 4.85), (11.0, 7.4, 5.05), 'statue_o')]
        l += rot(rev, 'z', 22.5, [5.7, 7.4, 5]) + rot(rev2, 'z', -22.5, [10.3, 7.4, 5])                       # revers du manteau
        l += [b(7.3, 4.6, 4.8, 8.7, 6.0, 4.95, 'or'), b(7.7, 5.0, 4.75, 8.3, 5.6, 4.8, 'or_s')]               # broche en rouage
    return l
def piedestal():
    return [B((2, 0, 2), (14, 2, 14), 'polished_black_marble'), B((2.6, 2, 2.6), (13.4, 2.5, 13.4), 'or'),
            B((3.5, 2.5, 3.5), (12.5, 10.8, 12.5), 'white_marble_pillar'),
            B((2.6, 10.8, 2.6), (13.4, 11.4, 13.4), 'or'), B((2.2, 11.4, 2.2), (13.8, 12.4, 13.8), 'chiseled_white_marble')]
def grand(fig): return piedestal() + buste(fig, k=1.3, y0=12.4 - 3 * 1.3, socle=False)
