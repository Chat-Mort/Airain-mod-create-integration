# Lot 28 : textures de reflet en jeu (une par cristal, version objet et version entité) + icônes et modèles des cristaux
import colorsys, json, os, math
import numpy as np
from PIL import Image
from reflets import TEINTES, h
from icones import NOMS
import shutil
R = '/home/claude/airain-mod-create-integration/src/main/resources/assets/airain/'
V = '/tmp/mcmeta/assets/minecraft/textures/misc/'
# dégradés des spéciaux, parcourus aller-retour pour que la texture reste raccordée en boucle
DEG = {'ember': ['ffd23a', 'ff8a1e', 'ff3b1a', 'b3121a'], 'abyss': ['b8f4ff', '3ab3da', '2050d8', '101e7a'],
       'aurora': ['ffb3e0', 'f06ac0', 'b03ad8', '6a2cc8']}
# reflets ombre : force d'assombrissement (passe « prémultipliée » : couleur + fond × (1 − alpha))
OMBRE = {'black': .78, 'gray': .42}
def tri(u): return abs((u % 1) * 2 - 1)        # 0 -> 1 -> 0 : aller-retour
def couleur(nom, u):
    if nom == 'prism': return np.array(colorsys.hsv_to_rgb(u % 1, .85, 1))
    if nom in DEG:
        p = DEG[nom]; x = tri(u) * (len(p) - 1); i = min(int(x), len(p) - 2); f = x - i
        return h(p[i]) * (1 - f) + h(p[i + 1]) * f
    return np.clip(h(TEINTES[nom]) * 1.25 + .08, 0, 1)
def texture(nom, src, force=1.0):
    g = np.asarray(Image.open(V + src).convert('RGB'), dtype=float) / 255
    lum = g.max(axis=2)                                   # intensité du reflet vanilla
    ls = np.clip((lum - .38) / .55, 0, 1) ** 1.3          # bandes contrastées (pour l'ombre)
    H, W = lum.shape; out = np.zeros((H, W, 4))
    for y in range(H):
        for x in range(W):
            u = x / W; l = lum[y, x]
            if nom in OMBRE:                               # ombre seule
                out[y, x] = (0, 0, 0, .105 + OMBRE[nom] * ls[y, x] * force)
            elif nom == 'eclipse':                         # blanc -> noir -> blanc : éclaire puis assombrit
                k = tri(u) * 1.35 - .45
                a = max(0, k) * l * l * 1.3
                out[y, x] = (a * force, a * force, a * force, min(.85, .105 + max(0, -k) * 1.6 * ls[y, x] * force))
            elif nom == 'purple':                          # violet : reflet vanilla (seulement en version douce)
                out[y, x, :3] = g[y, x] * math.sqrt(force); out[y, x, 3] = 1
            else:                                          # additif comme le jeu (source × source + fond) : on stocke √(teinte) × intensité
                out[y, x, :3] = np.sqrt(couleur(nom, u) * 1.6 * force).clip(0, 1.25) * l
                out[y, x, 3] = 1
    return Image.fromarray((out.clip(0, 1) * 255).round().astype('uint8'), 'RGBA')
DOUX = .42      # reflet des cristaux eux-mêmes : discret
os.makedirs(R + 'textures/misc/glint', exist_ok=True)
for n in NOMS:
    if n != 'purple':                                     # le violet rend le reflet vanilla
        texture(n, 'enchanted_glint_item.png').save(R + 'textures/misc/glint/%s_item.png' % n)
        texture(n, 'enchanted_glint_entity.png').save(R + 'textures/misc/glint/%s_entity.png' % n)
    texture(n, 'enchanted_glint_item.png', DOUX).save(R + 'textures/misc/glint/%s_item_soft.png' % n)
    texture(n, 'enchanted_glint_entity.png', DOUX).save(R + 'textures/misc/glint/%s_entity_soft.png' % n)
# icônes : gemme ronde (lot 28, gemmes2.py forme B)
for n in NOMS:
    shutil.copy('/home/claude/travail/lot28/icones_ronde/%s_glint_crystal.png' % n, R + 'textures/item/%s_glint_crystal.png' % n)
print('ok', len(NOMS))
