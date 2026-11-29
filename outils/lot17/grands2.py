# Grands vitraux, passe 2 : formes dessinées en vectoriel puis rastérisées proprement (sur-échantillonnage, vote majoritaire),
# fonds en losanges de plomb comme les petits vitraux, bordures découpées en segments, médaillon serti,
# chaque pièce de verre en léger relief (clair en haut à gauche, sombre en bas à droite)
import sys, math; sys.path.insert(0, '/home/claude/travail/lot12')
from px import hx
from PIL import Image, ImageDraw, ImageFont
from collections import Counter
PLOMB = [hx('fff0c4'), hx('e1ba6e'), hx('a8763c'), hx('5a3a1e')]
C = dict(white='eef4f6', orange='f08a1c', yellow='f5cf3a', light_blue='3ab3da', blue='34409e', red='a82a24', black='26262c', gray='5b6366',
         green='4f6e14', lime='7fbd22', brown='7a4e2c', light_gray='a3a39c', purple='7c2eaa')
SS = 8
class Toile:
    def __init__(s, W, H): s.W, s.H = W, H; s.im = Image.new('L', (W * SS, H * SS), 0); s.d = ImageDraw.Draw(s.im); s.cols = ['_']
    def k(s, col):
        if col not in s.cols: s.cols.append(col)
        return s.cols.index(col)
    def rect(s, col, x0, y0, x1, y1): s.d.rectangle([x0 * SS, y0 * SS, x1 * SS - 1, y1 * SS - 1], fill=s.k(col))
    def rond(s, col, cx, cy, r): s.d.ellipse([(cx - r) * SS, (cy - r) * SS, (cx + r) * SS, (cy + r) * SS], fill=s.k(col))
    def poly(s, col, pts): s.d.polygon([(x * SS, y * SS) for x, y in pts], fill=s.k(col))
    def ligne(s, col, pts, w): s.d.line([(x * SS, y * SS) for x, y in pts], fill=s.k(col), width=int(w * SS), joint='curve')
    def grille(s):
        g = [[None] * s.W for _ in range(s.H)]; px = s.im.load()
        for y in range(s.H):
            for x in range(s.W):
                c = Counter(px[x * SS + i, y * SS + j] for i in range(1, SS, 2) for j in range(1, SS, 2)).most_common(1)[0][0]
                g[y][x] = s.cols[c]
        return g
def tourne(pts, cx, cy, a):
    ca, sa = math.cos(a), math.sin(a)
    return [(cx + (x - cx) * ca - (y - cy) * sa, cy + (x - cx) * sa + (y - cy) * ca) for x, y in pts]
# ---------------- emblèmes
def rouage(t, col, trou, cx, cy, R, n=8):
    for i in range(n):
        a = 2 * math.pi * i / n
        t.poly(col, tourne([(cx - R * .2, cy - R * 1.32), (cx + R * .2, cy - R * 1.32), (cx + R * .3, cy - R * .8), (cx - R * .3, cy - R * .8)], cx, cy, a))
    t.rond(col, cx, cy, R)
    t.rond(trou, cx, cy, R * .42)
def couronne(t, col, joyau, cx, cy, s):
    w = s
    t.rect(col, cx - w, cy + s * .15, cx + w, cy + s * .55)                                   # bandeau
    t.poly(col, [(cx - w, cy + s * .2), (cx - w, cy - s * .45), (cx - w * .5, cy - s * .05), (cx, cy - s * .6),
                 (cx + w * .5, cy - s * .05), (cx + w, cy - s * .45), (cx + w, cy + s * .2)])
    for x, y in ((cx - w, cy - s * .55), (cx, cy - s * .72), (cx + w, cy - s * .55)): t.rond(col, x, y, s * .13)
    for x in (cx - w * .55, cx, cx + w * .55): t.rond(joyau, x, cy + s * .35, s * .16)
def flamme(t, col, cx, base, h, w):
    pts = []
    for i in range(41):
        v = i / 40; y = base - v * h
        larg = w * math.sin(math.pi * min(1, v * 1.15)) ** 0.8 * (1 - v) ** 0.35
        pts.append((cx + larg + w * .12 * math.sin(v * 7), y))
    for i in range(40, -1, -1):
        v = i / 40; y = base - v * h
        larg = w * math.sin(math.pi * min(1, v * 1.15)) ** 0.8 * (1 - v) ** 0.35
        pts.append((cx - larg + w * .12 * math.sin(v * 7 + 1.5), y))
    t.poly(col, pts)
def marteaux(t, tete, manche, cx, cy, s):
    """Deux marteaux croisés : longs manches de bois, têtes d'acier courtes, bien séparées en haut."""
    for sg in (1, -1):
        a = sg * math.pi / 4
        t.poly(manche, tourne([(cx - s * .05, cy - s * .42), (cx + s * .05, cy - s * .42), (cx + s * .05, cy + s * .55), (cx - s * .05, cy + s * .55)], cx, cy, a))
        t.poly(tete, tourne([(cx - s * .2, cy - s * .6), (cx + s * .13, cy - s * .6), (cx + s * .13, cy - s * .4), (cx - s * .2, cy - s * .4)], cx, cy, a))
        t.poly(tete, tourne([(cx + s * .13, cy - s * .57), (cx + s * .22, cy - s * .55), (cx + s * .22, cy - s * .45), (cx + s * .13, cy - s * .43)], cx, cy, a))   # panne

# ---------------- fonds et cadres
def bordure(t, col, W, H, e):
    t.rect(col, 0, 0, W, e); t.rect(col, 0, H - e, W, H); t.rect(col, 0, 0, e, H); t.rect(col, W - e, 0, W, H)
def medaillon(t, fond, anneau, cx, cy, r):
    t.rond(anneau, cx, cy, r + 2); t.rond(fond, cx, cy, r)
# ---------------- rendu : plombs, relief des pièces, losanges dans les fonds, segments dans les bordures
def verre(c, x, y, d):
    r, g, b, _ = hx(C[c]); k = ((x * 7 + y * 13) % 11) / 10.0
    f = 1.0 + 0.08 * (k - 0.5) + d
    return (max(0, min(255, int(r * f))), max(0, min(255, int(g * f))), max(0, min(255, int(b * f))), 150 if c in ('white', 'light_gray') else 205)
def rendre(t, quadrille=(), segments=()):
    g = t.grille(); W, H = t.W, t.H
    plomb = [[False] * W for _ in range(H)]
    for y in range(H):
        for x in range(W):
            c = g[y][x]
            if (x + 1 < W and g[y][x + 1] != c) or (y + 1 < H and g[y + 1][x] != c): plomb[y][x] = True
            if c in quadrille and ((x + y) % 8 == 0 or (x - y) % 8 == 0): plomb[y][x] = True       # losanges des fonds
            if c in segments and (x % 8 == 0 and (y < 4 or y >= H - 4) or y % 8 == 0 and (x < 4 or x >= W - 4)): plomb[y][x] = True
    im = Image.new('RGBA', (W, H)); p = im.load()
    for y in range(H):
        for x in range(W):
            if plomb[y][x]: p[x, y] = PLOMB[2]; continue
            # relief : près d'un plomb en haut/à gauche = plus clair ; en bas/à droite = plus sombre
            d = 0
            if y > 0 and plomb[y - 1][x] or x > 0 and plomb[y][x - 1]: d += .12
            if y + 1 < H and plomb[y + 1][x] or x + 1 < W and plomb[y][x + 1]: d -= .12
            p[x, y] = verre(g[y][x], x, y, d)
    for i in range(W): p[i, 0] = PLOMB[0]; p[i, 1] = PLOMB[1]; p[i, H - 2] = PLOMB[2]; p[i, H - 1] = PLOMB[3]
    for j in range(H): p[0, j] = PLOMB[0]; p[1, j] = PLOMB[1]; p[W - 2, j] = PLOMB[2]; p[W - 1, j] = PLOMB[3]
    return im
# ---------------- compositions
def v_rouage():
    W, H = 48, 64; t = Toile(W, H)
    t.rect('red', 0, 0, W, H); bordure(t, 'yellow', W, H, 4)
    medaillon(t, 'white', 'yellow', 24, 32, 15)
    rouage(t, 'orange', 'red', 24, 32, 9.5)
    return rendre(t, quadrille=('red',), segments=('yellow',))
def v_couronne():
    W, H = 48, 64; t = Toile(W, H)
    t.rect('blue', 0, 0, W, H)
    t.ligne('light_blue', [(2, 2), (46, 62)], 5); t.ligne('light_blue', [(46, 2), (2, 62)], 5)
    medaillon(t, 'white', 'yellow', 24, 32, 14)
    couronne(t, 'yellow', 'red', 24, 33, 10)
    return rendre(t, quadrille=('blue',))
def v_flamme():
    W, H = 32, 64; t = Toile(W, H)
    t.rect('black', 0, 0, W, H)
    flamme(t, 'red', 16, 50, 40, 12); flamme(t, 'orange', 16, 50, 30, 8.5); flamme(t, 'yellow', 16, 50, 17, 4.5)
    t.rect('brown', 0, 50, W, H)
    for x in range(4, 30, 6): t.rect('black', x, 53, x + 2, 61)                          # grille du foyer
    return rendre(t, quadrille=('black',))
def v_ingenieur():
    W, H = 64, 64; t = Toile(W, H)
    for i in range(8): t.rect('green' if i % 2 else 'lime', i * 8, 0, i * 8 + 8, H)
    bordure(t, 'yellow', W, H, 4)
    medaillon(t, 'white', 'yellow', 32, 32, 18)
    marteaux(t, 'gray', 'brown', 32, 34, 25)
    return rendre(t, segments=('yellow',))
COMPO = [('Imperial gear (3 x 4)', v_rouage), ('Crown (3 x 4)', v_couronne), ('Furnace flame (2 x 4)', v_flamme), ('Engineer (4 x 4)', v_ingenieur)]
if __name__ == '__main__':
    K = 5; F = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 17)
    ims = [(n, f()) for n, f in COMPO]
    L = sum(max(im.width * K, 240) + 30 for _, im in ims) + 20
    S = Image.new('RGBA', (L, 64 * K + 70), (139, 139, 139, 255)); d = ImageDraw.Draw(S); x0 = 20
    for n, im in ims:
        v = im.resize((im.width * K, im.height * K), Image.NEAREST)
        ciel = Image.new('RGBA', v.size, (150, 190, 225, 255)); ciel.alpha_composite(v)
        S.paste(ciel, (x0, 40)); d.text((x0, 12), n, font=F, fill=(255, 255, 255))
        x0 += max(im.width * K, 240) + 30
    S.save('/tmp/mob/stained_glass_large_v2.png'); print(S.size)
