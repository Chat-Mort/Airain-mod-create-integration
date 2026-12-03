#!/usr/bin/env python3
"""Reflets des cristaux, version 2 (retour de Liam, 3 déc. 2026 : le blanc et le jaune se voient, les autres peu, gris et noir presque pas).
- couleurs : teinte saturée à pleine luminosité (le reflet du jeu s'ajoute en « source × source » : une teinte sombre
  devenait un blanc bleuté pâle) et intensité plus forte, qui suit le reflet vanilla sans l'écraser au carré ;
- gris : la bande tire vers un gris argent (assombrit le clair, éclaire le sombre) : visible sur toute armure ;
- noir : bande très sombre bordée d'un liseré clair, pour se voir aussi sur la netherite.
usage : python3 reflets_v2.py <dossier assets/airain du mod> [--apercu fichier.png]"""
import os, sys, colorsys, math
import numpy as np
from PIL import Image
ICI = os.path.dirname(os.path.abspath(__file__))
V = os.path.join(ICI, "..", "mcmeta-assets/assets/minecraft/textures/misc/")
TEINTES = {'white': 'f9fffe', 'light_gray': '9d9d97', 'gray': '474f52', 'black': '1d1d21', 'red': 'b02e26', 'orange': 'f9801d',
           'yellow': 'fed83d', 'lime': '80c71f', 'green': '5e7c16', 'cyan': '169c9c', 'light_blue': '3ab3da', 'blue': '3c44aa',
           'purple': '8932b8', 'magenta': 'c74ebd', 'pink': 'f38baa'}
NOMS = ['white', 'light_gray', 'gray', 'black', 'red', 'orange', 'yellow', 'lime', 'green', 'cyan', 'light_blue', 'blue', 'purple',
        'magenta', 'pink', 'ember', 'abyss', 'aurora', 'eclipse', 'prism']
DEG = {'ember': ['ffd23a', 'ff8a1e', 'ff3b1a', 'b3121a'], 'abyss': ['b8f4ff', '3ab3da', '2050d8', '101e7a'],
       'aurora': ['ffb3e0', 'f06ac0', 'b03ad8', '6a2cc8']}
GAIN = 1.25         # intensité des couleurs (l'ancienne version valait ~0,5 à intensité égale)
def h(c): return np.array([int(c[i:i + 2], 16) / 255 for i in (0, 2, 4)])
def tri(u): return abs((u % 1) * 2 - 1)

def teinte(nom, u):
    """Couleur ajoutée, saturée et à pleine luminosité."""
    if nom == 'prism': c = np.array(colorsys.hsv_to_rgb(u % 1, .9, 1))
    elif nom in DEG:
        p = DEG[nom]; x = tri(u) * (len(p) - 1); i = min(int(x), len(p) - 2); f = x - i
        c = h(p[i]) * (1 - f) + h(p[i + 1]) * f
    else: c = h(TEINTES[nom])
    if nom in ('white', 'light_gray'): return np.ones(3) * (1 if nom == 'white' else .72)
    r, g, b = colorsys.rgb_to_hsv(*c)
    return np.array(colorsys.hsv_to_rgb(r, min(1, g * 1.15 + .1), 1))

def texture(nom, src, force=1.0):
    g = np.asarray(Image.open(V + src).convert('RGB'), dtype=float) / 255
    lum = g.max(axis=2)
    lum = np.clip(lum / np.percentile(lum, 99), 0, 1)              # le reflet d'armure du jeu est 2 fois plus pâle : on normalise
    ls = np.clip((lum - .35) / .5, 0, 1) ** 1.1                    # bandes
    bord = np.clip(np.abs(np.gradient(ls, axis=1)) + np.abs(np.gradient(ls, axis=0)), 0, 1) * 3   # liseré des bandes
    H, W = lum.shape; out = np.zeros((H, W, 4))
    for y in range(H):
        for x in range(W):
            u = x / W; l = lum[y, x]
            if nom == 'gray':                                         # tire vers l'argent : couleur + fond × (1 − a)
                k = min(1, max(0, (l - .15) / .55))
                a = (.08 + .78 * k) * force
                out[y, x] = (.42 * k * force,) * 3 + (a,)
            elif nom == 'black':                                      # bande sombre, liseré clair
                a = min(.96, (.14 + .88 * ls[y, x]) * force)
                c = min(.5, .30 * bord[y, x]) * force
                out[y, x] = (c, c, c * 1.05, a)
            elif nom == 'eclipse':                                    # blanc -> noir -> blanc
                k = tri(u) * 1.35 - .45
                a = max(0, k) * min(1, l * 1.6) * 1.2
                out[y, x] = (a * force, a * force, a * force, min(.9, .12 + max(0, -k) * 1.8 * ls[y, x] * force))
            elif nom == 'purple' and force < 1:                       # violet : reflet vanilla (version douce des cristaux)
                out[y, x, :3] = g[y, x] * math.sqrt(force); out[y, x, 3] = 1
            else:                                                     # additif (source × source) : on stocke √(ajout voulu)
                ajout = teinte(nom, u) * GAIN * force * l ** 1.4
                out[y, x, :3] = np.sqrt(np.clip(ajout, 0, 1)); out[y, x, 3] = 1
    return Image.fromarray((out.clip(0, 1) * 255).round().astype('uint8'), 'RGBA')

DOUX = .42
OMBRE = ('black', 'gray', 'eclipse')

def ecrire(R):
    d = os.path.join(R, 'textures/misc/glint'); os.makedirs(d, exist_ok=True)
    for n in NOMS:
        if n != 'purple':
            texture(n, 'enchanted_glint_item.png').save(os.path.join(d, '%s_item.png' % n))
            texture(n, 'enchanted_glint_entity.png').save(os.path.join(d, '%s_entity.png' % n))
        texture(n, 'enchanted_glint_item.png', DOUX).save(os.path.join(d, '%s_item_soft.png' % n))
        texture(n, 'enchanted_glint_entity.png', DOUX).save(os.path.join(d, '%s_entity_soft.png' % n))

def melange(nom, tex, fond):
    """Ce que le jeu affiche : additif (source²) ou passe « ombre » (couleur + fond × (1 − alpha))."""
    t = np.asarray(tex, dtype=float) / 255
    if nom in OMBRE: return np.clip(t[..., :3] + fond * (1 - t[..., 3:4]), 0, 1)
    return np.clip(fond + t[..., :3] ** 2, 0, 1)

def apercu(R_ancien, sortie):
    from PIL import ImageDraw
    fonds = {'fer': (.72, .72, .74), 'diamant': (.32, .78, .78), 'or': (.95, .78, .25), 'netherite': (.27, .24, .26), 'cuir': (.55, .36, .22)}
    noms = [n for n in NOMS if n != 'purple']
    T = 48; L = 6 + len(fonds) * 2 * (T + 2) + 20
    im = Image.new('RGB', (110 + len(fonds) * 2 * (T + 4) + 10, 30 + len(noms) * (T + 6)), (28, 26, 30)); d = ImageDraw.Draw(im)
    for j, (fn, fc) in enumerate(fonds.items()):
        d.text((110 + j * 2 * (T + 4), 4), fn, fill=(230, 220, 200)); d.text((110 + j * 2 * (T + 4), 15), "avant | après", fill=(160, 150, 140))
    for i, n in enumerate(noms):
        y = 30 + i * (T + 6); d.text((6, y + T // 2 - 5), n, fill=(230, 220, 200))
        nouv = texture(n, 'enchanted_glint_entity.png').resize((T, T))
        anc = Image.open(os.path.join(R_ancien, 'textures/misc/glint/%s_entity.png' % n)).convert('RGBA').resize((T, T))
        for j, fc in enumerate(fonds.values()):
            fond = np.ones((T, T, 3)) * np.array(fc)
            for k, t in enumerate((anc, nouv)):
                c = melange(n, t, fond)
                im.paste(Image.fromarray((c * 255).astype('uint8')), (110 + j * 2 * (T + 4) + k * (T + 2), y))
    im.save(sortie)

if __name__ == "__main__":
    if "--apercu" in sys.argv: apercu(sys.argv[1], sys.argv[sys.argv.index("--apercu") + 1])
    else: ecrire(sys.argv[1])
