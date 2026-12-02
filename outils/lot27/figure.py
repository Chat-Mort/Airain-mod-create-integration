# Mannequin (proportions de joueur) avec armure à couches vanilla ou modèle 3D de l'Empire, et ornement par-dessus
import sys; sys.path.insert(0, '/home/claude/travail/lot27'); sys.path.insert(0, '/home/claude/travail/lot23')
import numpy as np
from PIL import Image
import m23
from m23 import TX, rendre
from geo import pieces, cubes_methode
import motifs as MO
V = '/tmp/mcmeta/assets/minecraft/textures/'
A = '/home/claude/airain-mod-create-integration/src/main/resources/assets/airain/textures/models/armor/'
TX['steve'] = Image.open(V + 'entity/player/wide/steve.png').convert('RGBA')
def boite(x0, y0, z0, w, h, d, tex, TW, TH, u, v, g=0.0):
    """Boîte d'entité (dépliage standard) posée en x0..x0+w, y0..y0+h, z0..z0+d (avant au nord), gonflée de g."""
    U = lambda a: a * 16 / TW; W_ = lambda b: b * 16 / TH
    f = {'up': (u + d, v, u + d + w, v + d), 'down': (u + d + w, v, u + d + 2 * w, v + d), 'north': (u + d, v + d, u + d + w, v + d + h),
         'south': (u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h), 'east': (u, v + d, u + d, v + d + h), 'west': (u + d + w, v + d, u + 2 * d + w, v + d + h)}
    return {'from': [x0 - g, y0 - g, z0 - g], 'to': [x0 + w + g, y0 + h + g, z0 + d + g],
            'faces': {k: {'texture': '#' + tex, 'uv': (U(q[0]), W_(q[1]), U(q[2]), W_(q[3]))} for k, q in f.items()}}
# parties du corps : (x0, y0, z0, w, h, d, u corps, v corps)
TETE, BUSTE = (4, 24, 4, 8, 8, 8), (4, 12, 6, 8, 12, 4)
BRAS_D, BRAS_G = (0, 12, 6, 4, 12, 4), (12, 12, 6, 4, 12, 4)
JAMBE_D, JAMBE_G = (4, 0, 6, 4, 12, 4), (8, 0, 6, 4, 12, 4)
def corps():
    l = [boite(*TETE, 'steve', 64, 64, 0, 0), boite(*BUSTE, 'steve', 64, 64, 16, 16),
         boite(*BRAS_D, 'steve', 64, 64, 40, 16), boite(*BRAS_G, 'steve', 64, 64, 32, 48),
         boite(*JAMBE_D, 'steve', 64, 64, 0, 16), boite(*JAMBE_G, 'steve', 64, 64, 16, 48)]
    return l
def couches(t1, t2, g1=1.0, g2=0.5, casque=True, TW=64, TH=32):
    """Armure à couches (patron 64 × 32) : t1 = casque, plastron, bras, bottes ; t2 = jambières."""
    l = []
    if casque: l.append(boite(*TETE, t1, TW, TH, 0, 0, g1))
    l += [boite(*BUSTE, t1, TW, TH, 16, 16, g1), boite(*BRAS_D, t1, TW, TH, 40, 16, g1), boite(*BRAS_G, t1, TW, TH, 40, 16, g1),
          boite(*BUSTE, t2, TW, TH, 16, 16, g2), boite(*JAMBE_D, t2, TW, TH, 0, 16, g2), boite(*JAMBE_G, t2, TW, TH, 0, 16, g2),
          boite(*JAMBE_D, t1, TW, TH, 0, 16, g1), boite(*JAMBE_G, t1, TW, TH, 0, 16, g1)]
    return l
def ornement(motif, matiere, casque=True, g=0.04):
    """L'ornement se pose sur la silhouette de base de l'armure (mêmes boîtes, un poil plus grandes)."""
    a, b = MO.imperial() if motif == 'imperial' else MO.refractaire()
    # version de Liam : ses masques redessinés remplacent les miens quand ils existent
    import os
    n = 'imperial' if motif == 'imperial' else 'refractory'
    if os.path.exists('liam/%s.png' % n):
        a = Image.open('liam/%s.png' % n).convert('RGBA'); b = Image.open('liam/%s_leggings.png' % n).convert('RGBA')
    # les motifs restent dans la forme de l'armure vanilla
    a, b = MO.caler(a, 1), MO.caler(b, 2)
    pal = MO.AIRAIN if matiere == 'airain' else MO.palette_vanilla(matiere)
    k1, k2 = 'o1_%s_%s' % (motif, matiere), 'o2_%s_%s' % (motif, matiere)
    TX[k1] = MO.teinter(a, pal); TX[k2] = MO.teinter(b, pal)
    return [dict(e) for e in couches(k1, k2, 1.0 + g, 0.5 + g, casque)]
def entite_vers_bloc(cubes, tex, TW, TH, ox, oy, oz):
    """Pièces d'un *Geo.java (repère de la partie : y vers le bas) -> boîtes de bloc ; origine de la partie en (ox, oy, oz)."""
    out = []
    for (u, v, x, y, z, w, h, d) in cubes:
        e = boite(ox + x, oy - (y + h), oz + z, w, h, d, tex, TW, TH, u, v); out.append(e)
    return out
def modele3d(geo, tex, casque_pieces=True):
    """Armure impériale ou arcanique : boîtes de base gonflées (UV de l'armure, texture 128 × 128) et pièces ajoutées."""
    l = couches(tex, tex, 1.0, 0.5, True, 128, 128)
    # les jambières de ces armures utilisent (16,48) et (0,48), les bottes (0,16)
    l[4] = boite(*BUSTE, tex, 128, 128, 16, 48, 0.5); l[5] = boite(*JAMBE_D, tex, 128, 128, 0, 48, 0.5); l[6] = boite(*JAMBE_G, tex, 128, 128, 0, 48, 0.5)
    hy = 24      # bas de la tête ; le cou est à y 24, épaules à 22, hanches à 12
    if casque_pieces: l += entite_vers_bloc(pieces(geo, 'tete'), tex, 128, 128, 8, hy, 8)
    l += entite_vers_bloc(pieces(geo, 'corps'), tex, 128, 128, 8, hy, 8)
    l += entite_vers_bloc(pieces(geo, 'bras_d'), tex, 128, 128, 3, hy - 2, 8)
    l += entite_vers_bloc(pieces(geo, 'bras_g'), tex, 128, 128, 13, hy - 2, 8)
    for n, ox in (('jambe_d', 6.1), ('jambe_g', 9.9), ('pied_d', 6.1), ('pied_g', 9.9)):
        try: l += entite_vers_bloc(pieces(geo, n), tex, 128, 128, ox, 12, 8)
        except ValueError: pass
    return l
def vue(l, ang, N=300, sc=.36):
    tx = {k: np.array(v) for k, v in TX.items() if v is not None}
    return rendre(l, tx, {'vue': list(ang), 'scale': [sc] * 3}, N, lumineux=())
