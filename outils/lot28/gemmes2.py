# Lot 28 : gemmes « travaillées » : vraie lumière par facette (normales 3D), dégradé dans chaque facette, rampe de 8 tons
# avec glissement de teinte (ombres froides, lumières chaudes), tramage aux transitions, reflets internes, éclat,
# lumière de rebond le long du bord d'ombre, contour teinté.
import math, colorsys, random
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from cristal3 import base as base3, NOMS
CX = 7.5
L = np.array([-.55, -.65, .55]); L /= np.linalg.norm(L)
def nrm(v): v = np.array(v, float); return v / np.linalg.norm(v)
# ---------- rampe de 8 tons pour une couleur
def rampe(c):
    h, s, v = colorsys.rgb_to_hsv(*np.clip(c, 0, 1))
    out = []
    for i in range(8):
        t = i / 7
        if t < .55:                                    # ombres : plus sombres, plus saturées, teinte vers le bleu-violet
            k = t / .55
            hh = h + (((0.72 - h + .5) % 1) - .5) * .14 * (1 - k) if s > .08 else h
            out.append(colorsys.hsv_to_rgb(hh % 1, min(1, s * (1.15 - .15 * k) + .05 * (1 - k)), v * (.18 + .82 * k)))
        else:                                          # lumières : vers le blanc chaud
            k = (t - .55) / .45
            hh = h + (((0.14 - h + .5) % 1) - .5) * .06 * k if s > .08 else h
            r = np.array(colorsys.hsv_to_rgb(hh % 1, s * (1 - .75 * k), min(1, v + (1 - v) * k * .9)))
            out.append(r * (1 - .35 * k * k) + np.array([1, .98, .93]) * .35 * k * k)
    return [np.clip(np.array(o), 0, 1) for o in out]
BAYER = [[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]
def quantifier(val, x, y):
    """Valeur 0..1 -> ton 0..7, avec tramage ordonné entre deux tons voisins."""
    f = val * 7; i = int(f); r = f - i
    if r > (BAYER[y % 4][x % 4] + .5) / 16 * .3 + .35: i += 1     # trame seulement autour du milieu de deux tons
    return max(0, min(7, i))
# ---------- formes : chaque pixel -> (facette, normale, position dans la facette 0..1)
def forme_hexa():
    def demi(y): return {1: 1, 2: 2, 3: 3, 4: 4, 12: 4, 13: 3, 14: 2}.get(y, 5) if 1 <= y <= 14 else -1
    def dedans(x, y): return demi(y) > 0 and abs(x - CX) <= demi(y) - .5 + 1e-9
    def facette(x, y):
        dx = x - CX; g = dx < 0
        if y <= 4: return ('cg' if g else 'cd'), nrm((-.45 if g else .45, -.7, .55)), (4 - y) / 4
        if y >= 12: return ('pg' if g else 'pd'), nrm((-.4 if g else .4, .7, .55)), (y - 12) / 3
        if abs(dx) <= 1.5: return 't', nrm((0, 0, 1)), (y - 5) / 7
        return ('lg' if g else 'ld'), nrm((-.75 if g else .75, 0, .6)), (abs(dx) - 2) / 3
    return dedans, facette
def forme_ronde():
    def dedans(x, y):
        dx, dy = abs(x - CX), abs(y - CX)
        return dx <= 6 and dy <= 6 and dx + dy <= 8.6
    def facette(x, y):
        # facettes symétriques : table octogonale au centre, puis 8 pans découpés par des pentes 1:2 (mêmes marches partout)
        dx, dy = x - CX, y - CX
        ax, ay = abs(dx), abs(dy)
        if ax <= 1.5 and ay <= 1.5 and ax + ay <= 2.5: return 't', nrm((0, 0, 1)), 0
        if ay * 2 <= ax: s = 0 if dx > 0 else 4                     # est / ouest
        elif ax * 2 <= ay: s = 2 if dy > 0 else 6                   # sud / nord
        else: s = (1 if dx > 0 else 3) if dy > 0 else (7 if dx > 0 else 5)   # diagonales
        ac = s * math.pi / 4
        return 's%d' % s, nrm((math.cos(ac) * .62, math.sin(ac) * .62, .78)), min(1, math.hypot(dx, dy) / 7)
    return dedans, facette
def forme_prisme():
    # prisme de la v6 : c = x + y (travers), a = x − y (long), coin de la pointe en haut à droite
    def dedans(x, y):
        c, a = x + y, x - y
        return abs(c - 15) <= 5 and abs(c - 15) <= 13 - a and abs(c - 15) <= a + 13
    def facette(x, y):
        c, a = x + y, x - y
        pos = (13 - a) / 26
        if a + abs(c - 15) * .5 >= 8.5:
            return ('pg' if c < 15 else 'pd'), nrm((.35, -.75, .55) if c < 15 else (.75, -.35, .55)), pos
        if c <= 12: return 'l', nrm((-.62, -.62, .48)), pos
        if c <= 16: return 'f', nrm((-.1, -.1, 1)), pos
        return 'o', nrm((.62, .62, .48)), pos
    return dedans, facette
FORMES = {'A': forme_hexa(), 'B': forme_ronde(), 'V6': forme_prisme()}
def icone(forme, nom, graine=7):
    dedans, facette = FORMES[forme]
    rnd = random.Random(graine)
    plein = [(x, y) for y in range(16) for x in range(16) if dedans(x, y)]
    vides = [(x, y) for y in range(-1, 17) for x in range(-1, 17) if not (0 <= x < 16 and 0 <= y < 16) or not dedans(x, y)]
    D = {(x, y): min(math.hypot(x - a, y - b) for a, b in vides) for x, y in plein}
    m = max(D.values())
    # reflets internes : quelques pixels plus clairs / plus sombres, toujours au même endroit
    inclusions = {p: rnd.choice((-1, 1)) for p in rnd.sample(plein, 6)}
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for (x, y) in plein:
        bord = 1 - (D[(x, y)] - 1) / max(1, m - 1)
        contour = D[(x, y)] < 1.01
        f, n, pos = facette(x, y)
        diff = max(0, n @ L); spec = max(0, nrm(L + np.array([0, 0, 1])) @ n) ** 12
        val = .06 + .8 * diff + .3 * spec
        val += (.5 - pos) * .14                             # dégradé dans la facette : plus clair côté lumière
        val -= bord ** 3 * .12                              # bords un peu plus sombres (épaisseur de la pierre)
        if (x, y) in inclusions: val += inclusions[(x, y)] * .1
        # couleur de base (dégradé du cœur vers les bords pour les spéciaux ; une couleur par facette pour Prism rond)
        if nom == 'prism' and forme == 'B' and f.startswith('s'):
            c = np.array(colorsys.hsv_to_rgb(int(f[1:]) / 8, .6, 1))
        else:
            c = base3(nom, bord ** (2.2 if nom == 'eclipse' else 1.4))
        lu = c @ np.array([.3, .59, .11])
        if lu > .85 and nom != 'eclipse': c = c * .8          # blanc : un peu assombri pour garder les facettes
        R = rampe(c)
        if contour:
            # contour teinté : sombre côté ombre, un ton plus clair côté lumière
            lum = (x - CX) + (y - CX) < -2
            k = 1 if lum else 0
        else:
            k = quantifier(min(1, max(0, val)), x, y)
            # arêtes entre facettes : liseré clair côté lumière, sombre côté ombre
            for vx, vy in ((1, 0), (0, 1), (-1, 0), (0, -1)):
                if dedans(x + vx, y + vy) and D.get((x + vx, y + vy), 0) >= 1.01 and facette(x + vx, y + vy)[0] != f:
                    if facette(x + vx, y + vy)[1] @ L < n @ L: k = min(7, k + 1)
                    break
            # lumière de rebond : un ton de plus sur le pixel intérieur collé au contour d'ombre
            if D[(x, y)] < 2.01 and (x - CX) + (y - CX) > 3: k = min(7, k + 1)
        im.putpixel((x, y), tuple(int(v * 255) for v in R[k]) + (255,))
    # éclat : un pixel blanc et sa croix douce, en haut à gauche de la table
    ex, ey = {'A': (6, 6), 'B': (7, 6), 'V6': (11, 3)}[forme]
    R = rampe(base3(nom, 0))
    for (x, y, k) in ((ex, ey, 7), (ex - 1, ey, 6), (ex, ey - 1, 6)):
        if dedans(x, y): im.putpixel((x, y), tuple(int(v * 255) for v in R[k]) + (255,))
    return im
if __name__ == '__main__':
    F = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 14)
    T0 = '/tmp/mcmeta/assets/minecraft/textures/item/'
    noms = ['purple', 'red', 'light_blue', 'lime', 'white', 'black', 'ember', 'abyss', 'aurora', 'eclipse', 'prism']
    p = Image.new('RGB', (40 + (len(noms) + 1) * 80 + 60, 20 + len(FORMES) * 90), (198, 198, 198)); d = ImageDraw.Draw(p)
    def case(x, y, z, im):
        s = 18 * z
        d.rectangle((x, y, x + s - 1, y + s - 1), fill=(139, 139, 139))
        d.rectangle((x, y, x + s - 1, y + z - 1), fill=(55, 55, 55)); d.rectangle((x, y, x + z - 1, y + s - 1), fill=(55, 55, 55))
        d.rectangle((x, y + s - z, x + s - 1, y + s - 1), fill=(255, 255, 255)); d.rectangle((x + s - z, y, x + s - 1, y + s - 1), fill=(255, 255, 255))
        b = im.resize((16 * z, 16 * z), Image.NEAREST); p.paste(b, (x + z, y + z), b)
    for j, k in enumerate(FORMES):
        y = 10 + j * 90
        d.text((10, y + 28), k, fill=(64, 64, 64), font=F)
        case(35, y, 4, Image.open(T0 + 'amethyst_shard.png').convert('RGBA'))
        for i, n in enumerate(noms): case(35 + 80 * (i + 1), y, 4, icone(k, n))
        case(35 + 80 * (len(noms) + 1) + 10, y + 16, 2, icone(k, 'purple'))
    p.save('gemmes2_planche.png')
