# Lot 28 : maquette des cristaux de reflet (couleur du glint d'enchantement)
import colorsys, math
import numpy as np
from PIL import Image, ImageDraw, ImageFont
T = '/tmp/mcmeta/assets/minecraft/textures/'
GLINT = np.asarray(Image.open(T + 'misc/enchanted_glint_item.png').convert('RGB'), dtype=float)
# intensité du glint vanilla (0..1) : la texture est violette, on n'en garde que la luminosité
LUM = GLINT.max(axis=2) / GLINT.max()
def h(c): return np.array([int(c[i:i + 2], 16) for i in (0, 2, 4)], dtype=float) / 255
# couleurs des 16 teintures vanilla (valeurs de texte des colorants)
TEINTES = {'white': 'f9fffe', 'light_gray': '9d9d97', 'gray': '474f52', 'black': '1d1d21', 'brown': '835432',
           'red': 'b02e26', 'orange': 'f9801d', 'yellow': 'fed83d', 'lime': '80c71f', 'green': '5e7c16',
           'cyan': '169c9c', 'light_blue': '3ab3da', 'blue': '3c44aa', 'purple': '8932b8', 'magenta': 'c74ebd',
           'pink': 'f38baa'}
# dégradés spéciaux : liste de couleurs parcourue le long de la texture (le dégradé défile avec le reflet)
SPECIAUX = {'ember': ['ffd23a', 'ff8a1e', 'ff3b1a', 'b3121a', 'ff8a1e'],
            'abyss': ['b8f4ff', '3ab3da', '2050d8', '101e7a', '3ab3da'],
            'aurora': ['ffb3e0', 'f06ac0', 'b03ad8', '6a2cc8', 'f06ac0'],
            'eclipse': None, 'prism': None}
# reflets « ombre » : ils assombrissent l'objet au lieu de l'éclairer (teinte vers laquelle on assombrit, force)
OMBRE = {'black': '262626', 'gray': '8c8c8c', 'brown': 'c88850'}
# bandes du reflet contrastées pour l'ombre (sinon tout l'objet s'assombrit d'un bloc)
LS = np.clip((LUM - .38) / .55, 0, 1) ** 1.3
def eclipse(u):
    """Éclipse : blanc -> gris clair -> gris foncé -> noir -> gris foncé -> gris clair -> blanc, en boucle.
    Renvoie (éclairage, assombrissement) entre 0 et 1."""
    s = abs((u % 1) * 2 - 1)            # 1 = blanc, 0 = noir
    k = s * 1.35 - .45
    return (max(0, k), max(0, -k) * 1.6)
def couleur_u(nom, u):
    """Couleur du reflet à la position u (0..1) de la texture."""
    if nom == 'vanilla': return None
    if nom == 'prism': return np.array(colorsys.hsv_to_rgb(u % 1, .85, 1))
    if nom in TEINTES:
        c = h(TEINTES[nom])
        # les teintes trop sombres seraient invisibles en additif : on les éclaircit un peu
        return np.clip(c * 1.25 + .08, 0, 1)
    p = SPECIAUX[nom]; x = (u % 1) * (len(p) - 1); i = int(x); f = x - i
    a, b = h(p[i]), h(p[min(i + 1, len(p) - 1)]); return a * (1 - f) + b * f
def objet(png, nom, t=0.0, Z=4):
    """Objet 16×16 enchanté, agrandi Z fois, avec le reflet de la couleur choisie à l'instant t (0..1)."""
    im = np.asarray(Image.open(T + 'item/' + png).convert('RGBA'), dtype=float) / 255
    out = im.copy()
    ca, sa = math.cos(math.pi / 18), math.sin(math.pi / 18)
    for y in range(16):
        for x in range(16):
            if im[y, x, 3] == 0: continue
            # coordonnées de texture comme le jeu : rotation 10°, défilement dans le temps
            u = (x * ca - y * sa) / 16 * .5 - t; v = (x * sa + y * ca) / 16 * .5 + t * .27
            gx, gy = int(u * 128) % 128, int(v * 128) % 128
            L = LUM[gy, gx]
            # violet = reflet vanilla (le cristal violet remet le reflet d'origine)
            if nom in ('vanilla', 'purple'): out[y, x, :3] = np.clip(out[y, x, :3] + GLINT[gy, gx] / 255, 0, 1); continue
            if nom in OMBRE:
                c = h(OMBRE[nom]); l = LS[gy, gx]
                # passe ombre : couleur × mélange(1, teinte, reflet) — en jeu, mélange multiplicatif DST_COLOR / ZERO
                out[y, x, :3] = out[y, x, :3] * (1 - l + l * c); continue
            if nom == 'eclipse':
                a, o = eclipse(u)
                l = LS[gy, gx]
                out[y, x, :3] = np.clip(out[y, x, :3] * (1 - l * min(.85, o)) + L * a * .9, 0, 1); continue
            c = couleur_u(nom, u)
            out[y, x, :3] = np.clip(out[y, x, :3] + L * c * .75, 0, 1)
    return Image.fromarray((out * 255).astype('uint8'), 'RGBA').resize((16 * Z, 16 * Z), Image.NEAREST)
def cristal(nom, Z=4):
    """Icône du cristal : éclat d'améthyste recoloré (rampe claire -> foncée de la couleur)."""
    im = np.asarray(Image.open(T + 'item/amethyst_shard.png').convert('RGBA'), dtype=float) / 255
    out = im.copy()
    for y in range(16):
        for x in range(16):
            if im[y, x, 3] == 0: continue
            l = im[y, x, :3].mean()
            if nom == 'vanilla': continue
            if nom == 'eclipse':
                v = abs(((x + y) / 30 % 1) * 2 - 1) * .9 + .05; c = np.array([v, v, v])
            else:
                c = couleur_u(nom, (x + y) / 30) if nom in SPECIAUX else h(TEINTES[nom])
            out[y, x, :3] = np.clip(c * (.35 + l * 1.1) + max(0, l - .75) * 1.2, 0, 1)
    return Image.fromarray((out * 255).astype('uint8'), 'RGBA').resize((16 * Z, 16 * Z), Image.NEAREST)
