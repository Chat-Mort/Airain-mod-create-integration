# Bustes, passe 3 (retours de Liam) : tête de joueur sans nez, coiffes déjà en jeu, tenues en relief d'au moins 1 pixel
import sys; sys.path.insert(0, '/home/claude/travail/lot23')
from m23 import *
from geo import *
from PIL import Image
A = '/home/claude/airain-mod-create-integration/src/main/resources/assets/airain/textures/models/armor/'
TX['couronne'] = Image.open(A + 'crown_layer_1.png').convert('RGBA'); TX['echo'] = Image.open(A + 'echo_headpieces.png').convert('RGBA')
C = '/tmp/src5/create/src/main/resources/assets/create/textures/'
TX['c_laiton'] = Image.open(C + 'block/brass_casing.png').convert('RGBA'); TX['c_sangle'] = Image.open(C + 'item/goggles_model.png').convert('RGBA')
TX['c_verre'] = Image.new('RGBA', (16, 16), (40, 42, 50, 255))
M0, M1, M2, M3, M4 = (234, 231, 223, 255), (247, 245, 239, 255), (214, 209, 198, 255), (192, 185, 172, 255), (165, 157, 143, 255)
def tete(fig):
    """Atlas de la tête 8 × 8 par face (devant, droite, gauche, dos, dessus, dessous), sans nez, à la manière des joueurs."""
    im = Image.new('RGBA', (48, 8), M0); p = im.load()
    def r(x, y, w, h, c):
        for yy in range(y, y + h):
            for xx in range(x, x + w): p[xx, yy] = c
    def mèches(x0, y0, w, h):
        for yy in range(y0, y0 + h):
            for xx in range(x0, x0 + w): p[xx, yy] = M2 if (xx + yy) % 3 == 0 else (M3 if (xx * 5 + yy * 3) % 7 == 0 else M1)
    # visage : arcades, yeux (orbites creusées), joues modelées, bouche, menton
    r(1, 3, 2, 1, M1); r(5, 3, 2, 1, M1)
    r(1, 4, 2, 1, M2); r(5, 4, 2, 1, M2); p[2, 4] = M3; p[5, 4] = M3
    r(3, 4, 2, 2, M0); p[3, 5] = M2                                 # arête du nez peinte (pas de relief)
    r(3, 6, 2, 1, M2)
    r(0, 1, 1, 7, M2); r(7, 1, 1, 7, M3); r(1, 7, 6, 1, M2)
    for x0 in (8, 16): r(x0, 0, 8, 8, M0); r(x0 + 3, 4, 2, 2, M2); p[x0 + 3, 4] = M3
    r(40, 0, 8, 8, M3)
    if fig in ('emperor', 'centurion', 'engineer'):
        mèches(0, 0, 8, 2 if fig == 'emperor' else 1); mèches(8, 0, 8, 3); mèches(16, 0, 8, 3); mèches(24, 0, 8, 8); mèches(32, 0, 8, 8)
        p[0, 2] = p[7, 2] = M2
    if fig == 'priestess':
        mèches(0, 0, 8, 1); r(0, 1, 1, 7, M2); r(7, 1, 1, 7, M2)
        mèches(8, 0, 8, 8); mèches(16, 0, 8, 8); mèches(24, 0, 8, 8); mèches(32, 0, 8, 8)
        for x0 in (8, 16): r(x0 + 2, 3, 4, 4, M0); r(x0 + 3, 4, 2, 2, M2)   # l'oreille dégagée
    if fig == 'engineer':
        r(2, 7, 4, 1, M3)                                           # barbe courte
    # modelé vertical
    for yy in range(8):
        k = 1.03 - yy * .012
        for xx in range(48):
            c = p[xx, yy]; p[xx, yy] = tuple(min(255, int(v * k)) for v in c[:3]) + (255,)
    return im
def UVt(x0):     # une face 8 × 8 de l'atlas 48 × 8
    return (x0 / 3, 0, (x0 + 8) / 3, 16)
def socle():
    return [B((2.8, 0, 2), (13.2, 1.6, 14), 'polished_black_marble'), B((2, 0, 2.8), (14, 1.6, 13.2), 'polished_black_marble'),
            B((3, 1.6, 3), (13, 1.9, 13), 'or'), B((3.4, 1.9, 3.4), (12.6, 2.1, 12.6), 'polished_black_marble'), B((6, 0.3, 1.9), (10, 1.3, 2), 'or'),
            B((5.4, 2.1, 5.4), (10.6, 2.8, 10.6), 'polished_white_marble'), B((6.2, 2.8, 6.2), (9.8, 3.6, 9.8), 'statue')]
def corps():
    """Buste nu : bas étroit, poitrine, épaules arrondies (tout à 1 texel par pixel, marbre de statuaire)."""
    return [B((4.5, 3.6, 5.5), (11.5, 4.6, 10.5), 'statue'), B((2.5, 4.6, 5), (13.5, 8, 11), 'statue'),
            B((1.5, 5.0, 5.6), (2.5, 7.6, 10.4), 'statue'), B((13.5, 5.0, 5.6), (14.5, 7.6, 10.4), 'statue'),
            B((3.0, 8, 5.4), (13.0, 8.4, 10.6), 'statue')]
def tete_el(fig):
    TX['t_' + fig] = tete(fig)
    e = B((4, 8.4, 4), (12, 16.4, 12), 't_' + fig)
    for k, x0 in (('north', 0), ('east', 8), ('west', 16), ('south', 24), ('up', 32), ('down', 40)): e['faces'][k]['uv'] = UVt(x0)
    return [e]
def biais(f, t, tex, a, o):
    return rot([B(f, t, tex)], 'z', a, o)
def buste3(fig):
    l = socle() + corps() + tete_el(fig)
    if fig == 'emperor':
        l += vers_bloc(couronne(), 'couronne', 128, 64, base_y=8.4)
        # toge : pan drapé de l'épaule droite (à gauche vu de face) jusqu'au bas, plis en relief, fibule d'or
        l += biais((3.0, 3.8, 4.0), (6.0, 9.2, 5.0), 'statue', -45, [4.5, 6.5, 4.5])
        l += biais((5.2, 3.8, 4.2), (6.4, 8.0, 5.0), 'statue_o', -45, [5.8, 6.0, 4.5])
        l += [B((2.4, 7.6, 4.8), (6.6, 8.6, 11.2), 'statue'), B((1.4, 6.4, 5.4), (2.6, 8.4, 10.6), 'statue')]   # drapé sur l'épaule
        l += [B((10.4, 6.2, 4.4), (11.8, 7.6, 5.0), 'or'), B((10.8, 6.6, 4.2), (11.4, 7.2, 4.4), 'or_s')]           # fibule
        for x in (8.2, 10.0): l.append(B((x, 4.4, 4.6), (x + .6, 7.2, 5.0), 'statue_o'))                            # plis de la tunique
    if fig == 'priestess':
        l += vers_bloc(cubes_methode('armure/CoiffesGeo.java', 'nimbe'), 'echo', 64, 96, base_y=8.4)
        l += vers_bloc(cubes_methode('armure/CoiffesGeo.java', 'halo'), 'echo', 64, 96, base_y=8.4)
        # cheveux longs sur la nuque et les épaules, étole croisée, col montant, pendentif d'Écho
        l += [B((4, 7.2, 11.6), (12, 15.4, 12.6), 'cheveux'), B((3.4, 7.6, 7), (4, 13.6, 12.4), 'cheveux'), B((12, 7.6, 7), (12.6, 13.6, 12.4), 'cheveux')]
        l += [B((5.0, 8.0, 4.4), (11.0, 8.8, 6.0), 'statue'), B((2.4, 6.6, 4.4), (13.6, 8.0, 5.0), 'statue')]       # col et bord de l'étole
        l += biais((3.6, 3.8, 4.2), (5.0, 7.6, 5.0), 'statue', 22.5, [4.3, 7.6, 4.5]) + biais((11.0, 3.8, 4.2), (12.4, 7.6, 5.0), 'statue', -22.5, [11.7, 7.6, 4.5])
        l += [B((7.4, 5.0, 4.0), (8.6, 6.4, 4.4), 'gemme'), B((7.7, 6.4, 4.1), (8.3, 8.0, 4.4), 'or')]
        for x in (6.0, 9.4): l.append(B((x, 4.0, 4.6), (x + .6, 6.4, 5.0), 'statue_o'))
    if fig == 'centurion':
        # casque de centurion (galea) : calotte d'airain, bandeau, garde-joues, couvre-nuque, cimier transversal rouge
        l += [B((3.6, 13.6, 3.6), (12.4, 16.4, 12.4), 'airain_block'), B((4.4, 16.4, 4.4), (11.6, 17.0, 11.6), 'airain_block'),
              B((3.4, 13.2, 3.4), (12.6, 13.7, 12.6), 'or_s'), B((3.3, 9.6, 4.4), (4.0, 13.0, 8.4), 'airain_block'), B((12.0, 9.6, 4.4), (12.7, 13.0, 8.4), 'airain_block'),
              B((3.6, 10.0, 11.6), (12.4, 13.0, 12.8), 'airain_block'), B((3.6, 10.0, 12.6), (12.4, 10.6, 13.6), 'airain_block'),
              B((7.3, 17.0, 7.3), (8.7, 17.5, 8.7), 'or'), B((4.4, 17.5, 7.5), (11.6, 19.2, 8.5), 'rouge_plume'), B((3.8, 17.8, 7.5), (4.4, 18.8, 8.5), 'rouge_plume'),
              B((11.6, 17.8, 7.5), (12.2, 18.8, 8.5), 'rouge_plume')]
        # cuirasse musclée en relief, épaulières en lames, phalères
        l += [B((3.0, 4.4, 4.0), (13.0, 8.2, 5.0), 'airain_block'), B((7.6, 4.4, 3.8), (8.4, 8.0, 4.0), 'or_s'),
              B((3.6, 6.4, 3.8), (7.4, 6.8, 4.0), 'or_s'), B((8.6, 6.4, 3.8), (12.4, 6.8, 4.0), 'or_s')]
        for i in range(3):
            l += [B((1.2, 7.6 - i * 1.0, 5.2 + i * .2), (3.4, 8.4 - i * 1.0, 10.8 - i * .2), 'airain_block'),
                  B((12.6, 7.6 - i * 1.0, 5.2 + i * .2), (14.8, 8.4 - i * 1.0, 10.8 - i * .2), 'airain_block')]
        l += [B((4.6, 5.0, 3.7), (5.8, 6.2, 4.0), 'or'), B((10.2, 5.0, 3.7), (11.4, 6.2, 4.0), 'or'), B((7.4, 7.2, 3.6), (8.6, 8.2, 3.8), 'or')]
    if fig == 'engineer':
        l += lunettes_create(dy=8.4)                            # les lunettes de Create, relevées sur le front
        # manteau de travail : col, revers en relief, poche, broche en rouage, sangle porte-outil en travers
        l += [B((3.6, 7.6, 4.6), (12.4, 8.6, 6.0), 'statue')]
        l += biais((3.8, 4.4, 4.2), (5.4, 8.0, 5.0), 'statue', -22.5, [4.6, 8.0, 4.5]) + biais((10.6, 4.4, 4.2), (12.2, 8.0, 5.0), 'statue', 22.5, [11.4, 8.0, 4.5])
        l += [B((9.4, 4.6, 4.5), (11.4, 5.6, 5.0), 'statue_o'), B((5.0, 5.6, 4.4), (6.2, 6.8, 4.6), 'or'), B((5.3, 5.9, 4.3), (5.9, 6.5, 4.4), 'or_s')]
        l += biais((2.6, 5.8, 4.3), (13.4, 6.6, 4.9), 'cuir' if 'cuir' in TX else 'statue_o', 45, [8, 6.2, 4.5])
    return l
