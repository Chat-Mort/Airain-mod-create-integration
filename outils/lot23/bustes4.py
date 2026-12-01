# Bustes, passe 4 : le haut d'un corps de joueur (tête, poitrine, épaules), pour porter tels quels casque et plastron
# des ensembles déjà en jeu : Empereur (armure impériale), Grande Prêtresse (armure arcanique et nimbe)
import sys; sys.path.insert(0, '/home/claude/travail/lot23')
from bustes3 import *
from geo import *
TX['imperial'] = Image.open(A + 'imperial.png').convert('RGBA'); TX['arcane'] = Image.open(A + 'arcane.png').convert('RGBA')
BAS = 3.2          # le buste est coupé à 3,2 px au-dessus du socle
HT = 8.4           # bas de la tête
def corps_joueur():
    return [B((4, BAS, 6), (12, HT, 10), 'statue'), B((0, BAS, 6), (4, HT, 10), 'statue'), B((12, BAS, 6), (16, HT, 10), 'statue')]
def socle4():
    return [B((1.8, 0, 3), (14.2, 1.6, 13), 'polished_black_marble'), B((1, 0, 3.8), (15, 1.6, 12.2), 'polished_black_marble'),
            B((2, 1.6, 4), (14, 1.9, 12), 'or'), B((2.4, 1.9, 4.4), (13.6, 2.4, 11.6), 'polished_black_marble'), B((6, 0.3, 2.9), (10, 1.3, 3.0), 'or'),
            B((3.4, 2.4, 5.4), (12.6, BAS, 10.6), 'polished_white_marble')]
def ensemble(geo, tex, casque=True):
    l = []
    # plastron : corps gonflé d'un pixel (UV 16,16), bras (UV 40,16), puis les pièces ajoutées ; tout coupé au bas du buste
    l += partie_bloc([(16, 16, -4, 0, -2, 8, 12, 4)], tex, 128, 128, 8, HT, 8, bas=BAS, gonfle=1)
    l += partie_bloc(pieces(geo, 'corps'), tex, 128, 128, 8, HT, 8, bas=BAS)
    l += partie_bloc([(40, 16, -3, -2, -2, 4, 12, 4)], tex, 128, 128, 8 - 5, HT - 2, 8, bas=BAS, gonfle=1)
    l += partie_bloc(pieces(geo, 'bras_d'), tex, 128, 128, 8 - 5, HT - 2, 8, bas=BAS)
    l += partie_bloc([(40, 16, -1, -2, -2, 4, 12, 4)], tex, 128, 128, 8 + 5, HT - 2, 8, bas=BAS, gonfle=1)
    l += partie_bloc(pieces(geo, 'bras_g'), tex, 128, 128, 8 + 5, HT - 2, 8, bas=BAS)
    if casque:
        l.append(tete_gonflee(HT, tex=tex, g=1.0)); l += vers_bloc(pieces(geo, 'tete'), tex, 128, 128, base_y=HT)
    return l
def empereur4():
    TX['t_emperor'] = tete('emperor')
    t = B((4, HT, 4), (12, HT + 8, 12), 't_emperor')
    for k, x0 in (('north', 0), ('east', 8), ('west', 16), ('south', 24), ('up', 32), ('down', 40)): t['faces'][k]['uv'] = UVt(x0)
    return socle4() + corps_joueur() + [t] + ensemble('ImperialeGeo.java', 'imperial')
def pretresse4():
    TX['t_priestess'] = tete('priestess')
    t = B((4, HT, 4), (12, HT + 8, 12), 't_priestess')
    for k, x0 in (('north', 0), ('east', 8), ('west', 16), ('south', 24), ('up', 32), ('down', 40)): t['faces'][k]['uv'] = UVt(x0)
    l = socle4() + corps_joueur() + [t] + ensemble('ArcaniqueGeo.java', 'arcane', casque=False)
    l += vers_bloc(cubes_methode('armure/CoiffesGeo.java', 'nimbe'), 'echo', 64, 96, base_y=HT)
    l += vers_bloc(cubes_methode('armure/CoiffesGeo.java', 'halo'), 'echo', 64, 96, base_y=HT)
    return l
