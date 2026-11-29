# Déco industrielle : pupitre de commande (3 blocs), récepteur analogique, interrupteur à couteau, panneau à outils, tabouret
import sys; sys.path.insert(0, '/home/claude/travail/lot9'); sys.path.insert(0, '/home/claude/travail/lot15')
from proj import boite
def b(f, t, tex):
    """Élément ; dans les meubles de plusieurs blocs, uv repris dans le bloc où commence l'élément (un texel = un pixel)."""
    k = int(f[0] // 16) * 16 if f[0] >= 0 else 0
    j = 16 if f[1] >= 16 else 0
    if k == 0 and j == 0: return boite(f, t, tex)
    e = boite([f[0] - k, f[1] - j, f[2]], [t[0] - k, t[1] - j, t[2]], tex); e['from'], e['to'] = list(f), list(t); return e
def tourne(el, axe, ang, org):
    for e in el: e['rotation'] = {'axis': axe, 'angle': ang, 'origin': org}
    return el
def pupitre(curseurs=(15, 9, 4, 0, 12, 7)):
    """3 blocs de large (x 0..48) ; caisson riveté, plan incliné à 22,5° portant 6 glissières (2 par bloc), voyants, cadrans au fronton."""
    l = []
    l.append(b([0, 0, 2], [48, 1, 16], 'noir'))                                           # socle
    for x0 in (0, 16, 32): l.append(b([x0, 1, 3], [x0 + 16, 10, 16], {'*': 'plaque'}))    # caisson
    for x0 in (0, 16, 32): l.append(b([x0, 9.5, 2.7], [x0 + 16, 10.5, 16.3], 'bande'))     # filet d'airain
    # plan incliné : de l'avant (z 1, y 10) vers l'arrière (z 16, y 16)
    pl = [b([x0, 10, 0.5], [x0 + 16, 11.5, 16.5], {'*': 'acier', 'up': 'acier'}) for x0 in (0, 16, 32)]
    for i, v in enumerate(curseurs):
        x = 3 + i * 8
        pl.append(b([x, 11.5, 3], [x + 5, 11.6, 13], {'*': 'rainure'}))                   # glissière
        z = 12 - v * 8 / 15                                                               # bouton : 0 en bas (avant), 15 en haut
        pl.append(b([x + 1, 11.5, z - 1], [x + 4, 13, z + 1], {'*': 'air', 'up': 'bande'}))
        pl.append(b([x + 0.5, 11.5, 13.5], [x + 4.5, 11.8, 15.5], 'email'))                # étiquette
        pl.append(b([x + 1.5, 11.5, 1.2], [x + 3.5, 12.5, 2.6], 'vert' if v > 0 else 'eteint'))   # voyant
    l += tourne(pl, 'x', -22.5, [24, 10, 0.5])
    # fronton : trois cadrans et une plaque
    for x0 in (0, 16, 32): l.append(b([x0, 16, 14.5], [x0 + 16, 23, 16], 'plaque'))      # fronton au-dessus du plan incliné
    for x0 in (0, 16, 32): l.append(b([x0, 22.5, 14], [x0 + 16, 23.5, 16.3], 'bande'))
    for x0 in (5, 21, 37):                                                                # trois cadrans (texture entière)
        e = b([x0, 16.5, 14], [x0 + 6, 22.5, 14.5], {'*': 'air', 'north': 'cadran'}); e['faces']['north']['uv'] = (0, 0, 16, 16); l.append(e)
    return l
def recepteur(v=9):
    l = [b([2, 0, 2], [14, 2, 14], 'ardoise'), b([3, 2, 3], [13, 10, 13], {'*': 'plaque', 'up': 'acier'})]
    e = b([4.5, 3.5, 2.5], [11.5, 10.5, 3], 'cadran'); e['faces']['north']['uv'] = (0, 0, 16, 16); l.append(e)   # cadran de puissance
    l.append(b([6, 10, 6], [10, 11, 10], 'air')); l.append(b([7.5, 11, 7.5], [8.5, 16, 8.5], 'cuivre'))   # bobine et antenne
    for y in (12, 14): l.append(b([6.5, y, 6.5], [9.5, y + 1, 9.5], 'cuivre'))
    l.append(b([3, 2.5, 12.6], [13, 4, 13.2], 'email'))
    return l
def couteau(ferme=False):
    """Interrupteur à couteau mural : planche d'ardoise, pinces de cuivre ; lame d'airain qui pivote en bas, poignée isolée rouge."""
    l = [b([2, 1, 14], [14, 15, 16], 'ardoise'), b([1.7, 0.7, 15.6], [14.3, 1.5, 16], 'bande'), b([1.7, 14.5, 15.6], [14.3, 15.3, 16], 'bande')]
    for x in (4, 10.5):
        l.append(b([x, 2.5, 12], [x + 1.5, 5, 14], 'cuivre'))                             # charnières (en bas)
        l.append(b([x - .3, 10.5, 12], [x + 1.8, 13, 14], 'cuivre'))                     # mâchoires (en haut)
    lame = [b([4.3, 3.5, 12.5], [5.2, 12.5, 13.4], 'air'), b([10.8, 3.5, 12.5], [11.7, 12.5, 13.4], 'air'),
            b([4.3, 11.5, 12.3], [11.7, 12.5, 13.6], 'air'), b([7, 11, 9], [9, 13, 12.3], 'manche'), b([6.5, 11.5, 7.5], [9.5, 12.5, 9], 'manche')]
    if not ferme: tourne(lame, 'x', -45, [8, 3.75, 12.95])
    return l + lame
def panneau():
    """Panneau à outils : tôle perforée cerclée d'airain ; outils accrochés (rendus par le jeu) et silhouettes peintes aux places vides."""
    l = [b([0, 0, 15], [16, 16, 16], 'perfore'), b([0, 0, 14.6], [16, 1, 16], 'bande'), b([0, 15, 14.6], [16, 16, 16], 'bande'),
         b([0, 1, 14.6], [1, 15, 16], 'bande'), b([15, 1, 14.6], [16, 15, 16], 'bande')]
    # silhouettes peintes derrière chaque place (gris sombre) ; outils accrochés devant
    for (x0, y0, x1, y1) in ((2.5, 5.5, 5, 13.5), (1.5, 12, 6, 14.5), (7.5, 4.5, 9.5, 12.5), (6, 11, 11, 14), (11.5, 4, 14, 12), (11, 12, 14.5, 14)):
        l.append(b([x0, y0, 14.95], [x1, y1, 15.0], 'ombre'))
    l.append(b([3, 6, 14.3], [4.5, 13, 14.6], 'air')); l.append(b([2, 12.5, 14.3], [5.5, 14, 14.6], 'air'))             # clé d'airain
    l.append(b([8, 5, 14.3], [9, 12, 14.6], 'bois')); l.append(b([6.5, 11.5, 14.3], [10.5, 13.5, 14.6], 'noir'))         # marteau
    for x in (3.4, 8.2, 12.4): l.append(b([x, 13.6, 14.4], [x + .8, 14.4, 15], 'air'))                                   # crochets
    return l
def tabouret():
    l = [b([3, 9, 3], [13, 10.5, 13], {'*': 'bois', 'up': 'bois'}), b([3.5, 8.5, 3.5], [12.5, 9, 12.5], 'acier')]
    l.append(b([6.5, 3, 6.5], [9.5, 8.5, 9.5], 'noir'))                                  # colonne
    l.append(b([6.5, 5, 6.5], [9.5, 6, 9.5], 'air'))                                     # bague de réglage
    for (x, z) in ((3, 7), (11, 7), (7, 3), (7, 11)): l.append(b([x, 0, z], [x + 2, 3, z + 2], 'acier'))   # pied en croix
    l.append(b([3, 2, 7.5], [13, 3, 8.5], 'acier')); l.append(b([7.5, 2, 3], [8.5, 3, 13], 'acier'))
    for (f, t) in (([4, 4, 4], [12, 4.8, 5]), ([4, 4, 11], [12, 4.8, 12]), ([4, 4, 5], [5, 4.8, 11]), ([11, 4, 5], [12, 4.8, 11])):
        l.append(b(f, t, 'air'))                                                         # repose-pieds en anneau
    l.append(b([6, 4.2, 7.5], [10, 4.6, 8.5], 'noir')); l.append(b([7.5, 4.2, 6], [8.5, 4.6, 10], 'noir'))
    return l
