# Lot 29 : maquette des noms à reflet (couleur, police impériale, éclat qui passe) dans la bulle d'aide
import sys, math, colorsys
sys.path.insert(0, '/home/claude/travail/lot28')
import numpy as np
from PIL import Image, ImageDraw
from reflets import TEINTES, h
IMP = Image.open('/home/claude/airain-mod-create-integration/src/main/resources/assets/airain/textures/font/imperiale.png').convert('RGBA')
ASC = Image.open('/tmp/mcmeta/assets/minecraft/textures/font/ascii.png').convert('RGBA')
IMP_CH = [" !\"#$%&'()*+,-./", "0123456789:;<=>?", "@ABCDEFGHIJKLMNO", "PQRSTUVWXYZ[\\]^_", "`abcdefghijklmno",
          "pqrstuvwxyz{|}~à", "âäçéèêëîïôöùûüÿœ", "æÀÂÄÇÉÈÊËÎÏÔÖÙÛÜ"]
S = 2   # échelle d'interface de la maquette
def glyphe(ch, imperiale):
    """(masque alpha à l'échelle S, avance en pixels écran)"""
    if imperiale:
        for j, r in enumerate(IMP_CH):
            if ch in r:
                i = r.index(ch); g = IMP.crop((i * 18, j * 18, i * 18 + 18, j * 18 + 18))
                a = np.array(g)[:, :, 3]; cols = np.where(a.max(axis=0) > 0)[0]
                w = cols.max() + 1 if len(cols) else 6
                if ch == ' ': return None, 3 * S
                return g.crop((0, 0, w, 18)).resize((w * S // 2, 18 * S // 2), Image.NEAREST), w * S // 2 + S
    c = ord(ch); i, j = c % 16, c // 16
    g = ASC.crop((i * 8, j * 8, i * 8 + 8, j * 8 + 8)); a = np.array(g)[:, :, 3]; cols = np.where(a.max(axis=0) > 0)[0]
    w = cols.max() + 1 if len(cols) else 3
    if ch == ' ': return None, 4 * S
    return g.crop((0, 0, w, 8)).resize((w * S, 8 * S), Image.NEAREST), (w + 1) * S
def ecrire(p, x, y, texte, couleurs, imperiale=False):
    """couleurs : une couleur (r,g,b 0..1) par caractère ; ombre portée comme le jeu"""
    for ch, c in zip(texte, couleurs):
        g, av = glyphe(ch, imperiale)
        if g is not None:
            m = g.split()[3]
            oy = y + (0 if not imperiale else -S // 2)
            ombre = Image.new('RGBA', g.size, tuple(int(v * 63) for v in c) + (255,)); p.paste(ombre, (x + S, oy + S), m)
            col = Image.new('RGBA', g.size, tuple(int(v * 255) for v in c) + (255,)); p.paste(col, (x, oy), m)
        x += av
    return x
# ---- l'effet : couleur de base par lettre + éclat qui balaie le nom
DEG = {'ember': ['ffd23a', 'ff8a1e', 'ff3b1a', 'c4202a'], 'abyss': ['b8f4ff', '3ab3da', '2f6ae8', '4a5ee0'],
       'aurora': ['ffb3e0', 'f06ac0', 'c05ae8', '8a5cf0']}
def tri(u): return abs((u % 1) * 2 - 1)
def lisible(c):
    """Le texte reste lisible sur le fond sombre de la bulle : couleur éclaircie si trop sombre."""
    l = c @ np.array([.3, .59, .11])
    return c + (1 - c) * max(0, .45 - l) * 1.4 if l < .45 else c
def couleurs(nom, n, t):
    out = []
    eclat = (t * 1.6) % 1.6 * (n + 6) - 3                        # position de l'éclat (en lettres), passe toutes les ~1,6 boucle
    for i in range(n):
        u = i / max(1, n) * .7 - t * .5                          # le dégradé défile avec le temps, comme le reflet
        if nom in TEINTES:
            c = h(TEINTES[nom]) * .8 + .2
            if nom == 'black': c = np.array([.33, .33, .37])
            if nom == 'gray': c = np.array([.58, .58, .62])
            c = lisible(c)
        elif nom == 'prism': c = np.array(colorsys.hsv_to_rgb(u % 1, .55, 1))
        elif nom == 'eclipse':
            v = .3 + .7 * tri(u); c = np.array([v, v, v * 1.03])
        else:
            p = DEG[nom]; x = tri(u) * (len(p) - 1); k = min(int(x), len(p) - 2); f = x - k
            c = lisible(h(p[k]) * (1 - f) + h(p[k + 1]) * f)
        e = max(0, 1 - abs(i - eclat) / 1.6)                     # éclat : la lettre s'éclaire vers le blanc
        c = c + (1 - c) * e * .75
        out.append(np.clip(c, 0, 1))
    return out
def bulle(p, x, y, lignes):
    """Bulle d'aide vanilla : fond sombre, liseré violet en dégradé."""
    w = max(l[0] for l in lignes) + 8 * S; hh = len(lignes) * 10 * S + 6 * S
    d = ImageDraw.Draw(p)
    d.rectangle((x, y, x + w, y + hh), fill=(16, 0, 16))
    for k in range(hh):
        f = k / hh; col = (int(80 * (1 - f) + 40 * f), 0, int(255 * (1 - f) + 127 * f))
        d.point((x + S, y + k), col); d.point((x + w - S, y + k), col)
    d.line((x + S, y + S, x + w - S, y + S), fill=(80, 0, 255)); d.line((x + S, y + hh - S, x + w - S, y + hh - S), fill=(40, 0, 127))
    return w, hh
GRIS = np.array([.66, .66, .66])
EXEMPLES = [('Diamond Sword', None), ('Diamond Sword', 'red'), ('Diamond Sword', 'light_blue'), ('Diamond Sword', 'black'),
            ('Dawnblade', 'ember'), ('Diamond Sword', 'abyss'), ('Diamond Sword', 'aurora'), ('The Last Light', 'eclipse'),
            ('Netherite Pickaxe', 'prism')]
def image(t):
    p = Image.new('RGB', (3 * 300 + 20, 3 * 110 + 20), (70, 90, 60))
    for k, (nom, cristal) in enumerate(EXEMPLES):
        x0, y0 = 10 + (k % 3) * 300, 10 + (k // 3) * 110
        lignes = [nom, 'Sharpness V', 'Unbreaking III', ('Glint: ' + cristal.replace('_', ' ').title()) if cristal else '']
        larg = [0] * 4
        # mesurer
        tmp = Image.new('RGB', (600, 60))
        larg[0] = ecrire(tmp, 0, 0, nom, [GRIS] * len(nom), cristal is not None)
        for i in range(1, 4): larg[i] = ecrire(tmp, 0, 0, lignes[i], [GRIS] * len(lignes[i]))
        bulle(p, x0, y0, [(l, 0) for l in larg])
        xx, yy = x0 + 4 * S, y0 + 4 * S
        if cristal is None: ecrire(p, xx, yy, nom, [np.array([.33, 1, 1])] * len(nom))   # nom vanilla : aqua (enchanté)
        else: ecrire(p, xx, yy, nom, couleurs(cristal, len(nom), t), True)
        ecrire(p, xx, yy + 10 * S + 2 * S, lignes[1], [GRIS] * 20)
        ecrire(p, xx, yy + 20 * S + 2 * S, lignes[2], [GRIS] * 20)
        if lignes[3]: ecrire(p, xx, yy + 30 * S + 2 * S, lignes[3], [np.array([.33, .33, .33])] * 30)
    return p
if __name__ == '__main__':
    fr = [image(k / 48) for k in range(48)]
    fr[0].save('glint_names.gif', save_all=True, append_images=fr[1:], duration=60, loop=0)
    fr[10].save('glint_names.png'); print('ok')
