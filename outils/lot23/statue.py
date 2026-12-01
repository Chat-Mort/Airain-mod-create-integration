# Statue en pied, proportions de joueur (tête 8, corps 8 × 12 × 4, bras et jambes 4 × 12 × 4), sur piédestal d'un bloc
import sys; sys.path.insert(0, '/home/claude/travail/lot23')
from bustes3 import *
from PIL import Image
I = '/home/claude/airain-mod-create-integration/src/main/resources/assets/airain/textures/item/'
def extrusion(png, x0, y0, z0, taille=16, ep=1.0):
    """Objet tenu : chaque pixel opaque du sprite devient un cube (sprite dressé dans le plan x-y)."""
    im = Image.open(I + png).convert('RGBA'); n = im.size[0]; s = taille / n; out = []
    for y in range(n):
        for x in range(n):
            c = im.getpixel((x, y))
            if c[3] < 128: continue
            k = 'px_%02x%02x%02x' % c[:3]
            if k not in TX: TX[k] = Image.new('RGBA', (16, 16), c[:3] + (255,))
            out.append(B((x0 + x * s, y0 + (n - 1 - y) * s, z0), (x0 + (x + 1) * s, y0 + (n - y) * s, z0 + ep * s * 2), k))
    return out
def statue_empereur():
    l = [B((0, 0, 0), (16, 2, 16), 'polished_black_marble'), B((1, 2, 1), (15, 13, 15), 'white_marble_pillar'),
         B((0.4, 13, 0.4), (15.6, 14.4, 15.6), 'or'), B((0, 14.4, 0), (16, 16, 16), 'chiseled_white_marble'), B((5.5, 6, 0.9), (10.5, 8.5, 1.0), 'or')]
    Y = 16
    # jambes, tunique jusqu'aux genoux, sandales
    l += [B((4, Y, 6), (8, Y + 12, 10), 'statue'), B((8, Y, 6), (12, Y + 12, 10), 'statue')]
    l += [B((3.6, Y + 5, 5.5), (12.4, Y + 12, 10.5), 'statue')] + [B((x, Y + 5, 5.3), (x + .7, Y + 11.5, 5.5), 'statue_o') for x in (5.0, 7.0, 9.2, 11.0)]
    l += [B((3.8, Y, 5.6), (8.2, Y + .6, 10.4), 'or_s'), B((7.8, Y, 5.6), (12.2, Y + .6, 10.4), 'or_s')]
    # corps, toge drapée en relief (pan en biais, rabat sur l'épaule), ceinture
    l += [B((4, Y + 12, 6), (12, Y + 24, 10), 'statue')]
    l += biais((3.6, Y + 13, 5.0), (6.8, Y + 25, 6.0), 'statue', -22.5, [5.2, Y + 18, 5.5])
    l += [B((3.6, Y + 22, 5.4), (8.4, Y + 24.6, 10.6), 'statue'), B((3.6, Y + 15.6, 5.6), (12.4, Y + 16.4, 10.4), 'or_s')]
    l += [B((10, Y + 21, 5.4), (11.4, Y + 22.4, 5.9), 'or')]
    # bras gauche (à droite vu de face) : le long du corps, retient le pan de la toge
    bg = [B((0, Y + 12, 6), (4, Y + 24, 10), 'statue'), B((-0.4, Y + 18, 5.6), (4.4, Y + 24.4, 10.4), 'statue')]
    l += rot(bg, 'x', -11.25, [2, Y + 22, 8])
    # bras droit levé tenant le sceptre impérial
    bd = [B((12, Y + 12, 6), (16, Y + 24, 10), 'statue'), B((11.6, Y + 19, 5.6), (16.4, Y + 24.4, 10.4), 'statue')]
    bd += extrusion('imperial_scepter.png', 6.0, Y + 6, 7.5, taille=20, ep=.5)
    l += rot(bd, 'x', -112.5, [14, Y + 22, 8])
    # tête et couronne d'airain
    TX['t_emperor'] = tete('emperor')
    t = B((4, Y + 24, 4), (12, Y + 32, 12), 't_emperor')
    for k, x0 in (('north', 0), ('east', 8), ('west', 16), ('south', 24), ('up', 32), ('down', 40)): t['faces'][k]['uv'] = UVt(x0)
    l.append(t)
    l += vers_bloc(couronne(), 'couronne', 128, 64, base_y=Y + 24)
    return l
