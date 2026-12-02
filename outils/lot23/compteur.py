import sys; sys.path.insert(0, '/home/claude/travail/lot23')
from m23 import *
def port(z0, z1):
    """Bride d'entrée ou de sortie : cadre d'airain, gorge sombre (objets et fluides)."""
    return [B((3.5, 3.5, z0), (12.5, 12.5, z1), {'*': 'airain_band'}), B((5, 5, z0 - .05), (11, 11, z1 + .05), 'noir'),
            B((3, 3, z0 + .5), (13, 4, z1 - .5), 'airain_block'), B((3, 12, z0 + .5), (13, 13, z1 - .5), 'airain_block')]
def compteur():
    l = [B((2.5, 1.5, 3), (13.5, 13.5, 13), {'*': 'cut_slate', 'up': 'riveted_airain', 'down': 'riveted_airain'}),   # carter d'ardoise
         B((1.5, 0, 2.5), (14.5, 1.5, 13.5), 'riveted_airain'), B((1.5, 13.5, 2.5), (14.5, 14.5, 13.5), 'riveted_airain')]   # semelle et chapeau
    for x in (1.5, 12.5):
        for z in (2.5, 11.5): l.append(B((x, 1.5, z), (x + 2, 13.5, z + 2), 'airain_fluted'))      # montants cannelés aux angles
    l.append(B((2.3, 7, 2.8), (13.7, 8, 13.2), 'airain_band'))                                     # ceinture
    l += port(0, 3) + port(13, 16)
    # côté est : fenêtre des rouleaux (total) ; côté ouest : cadran de cadence
    l += [B((14, 4.2, 4.5), (14.4, 9.8, 11.5), 'airain_band'), B((14.2, 4.8, 4.9), (14.5, 9.2, 11.1), {'*': 'noir', 'east': 'rouleaux'})]
    l[-1]['faces']['east']['uv'] = (0, 3, 16, 11)
    l += [B((1.6, 4.5, 4.5), (2, 11.5, 11.5), 'airain_band'), B((1.4, 5, 5), (1.8, 11, 11), {'*': 'airain_block', 'west': 'gauge_face'})]
    l[-1]['faces']['west']['uv'] = (0, 0, 16, 16)
    # dessus : bouton de remise à zéro (manette d'airain) et petit voyant de passage
    l += [B((7, 14.5, 7), (9, 15.5, 9), 'airain_block'), B((6.5, 15.5, 6.5), (9.5, 16, 9.5), 'sign_plain' if 'sign_plain' in TX else 'or'),
          B((10.5, 14.5, 4.5), (12, 15.3, 6), 'lamp_warm' if 'lamp_warm' in TX else 'or')]
    return l
