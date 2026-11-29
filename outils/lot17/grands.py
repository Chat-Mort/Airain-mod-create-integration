# Grands vitraux : un dessin composé comme une bannière (fond + couches de motifs), réparti sur toute la baie ;
# plombs automatiques entre deux zones de couleur, verre texturé, cadre doré sur le pourtour
import sys, math; sys.path.insert(0, '/home/claude/travail/lot12')
from px import hx
from PIL import Image, ImageDraw, ImageFont
PLOMB = [hx('fff0c4'), hx('e1ba6e'), hx('a8763c'), hx('5a3a1e')]
C = dict(white='f9fffe', orange='f9801d', magenta='c74ebd', light_blue='3ab3da', yellow='fed83d', lime='80c71f', pink='f38baa', gray='474f52',
         light_gray='9d9d97', cyan='169c9c', purple='8932b8', blue='3c44aa', brown='835432', green='5e7c16', red='b02e26', black='1d1d21')
# motifs : fonction (u, v) dans [0,1] x [0,1] (u vers la droite, v vers le bas) -> dans le motif ?
def rond(cx, cy, r): return lambda u, v, a: ((u - cx) * a) ** 2 + (v - cy) ** 2 < r * r
M = {
 'border': lambda u, v, a: min(u * a, (1 - u) * a, v, 1 - v) < 0.09,
 'cross': lambda u, v, a: abs(u - .5) * a < .07 or abs(v - .5) < .07,
 'saltire': lambda u, v, a: abs((u - .5) * a - (v - .5)) < .08 or abs((u - .5) * a + (v - .5)) < .08,
 'rhombus': lambda u, v, a: abs(u - .5) * a + abs(v - .5) < .34,
 'circle': rond(.5, .5, .2),
 'chevron': lambda u, v, a: v > .62 + abs(u - .5) * a * .9 - .25 and v > .45,
 'stripes': lambda u, v, a: int(u * 6) % 2 == 0,
 'chief': lambda u, v, a: v < .2,
 'base': lambda u, v, a: v > .82,
}
def rouage(cx, cy, r):
    def f(u, v, a):
        x, y = (u - cx) * a, v - cy; d = math.hypot(x, y); t = math.atan2(y, x)
        dent = r * (1.0 + (0.22 if math.cos(t * 8) > 0.3 else 0))
        return r * 0.38 < d < dent
    return f
def couronne(cx, cy, s):
    def f(u, v, a):
        x, y = (u - cx) * a / s, (v - cy) / s
        if -0.5 < x < 0.5 and 0.15 < y < 0.35: return True                 # bandeau
        if -0.5 < x < 0.5 and -0.3 < y <= 0.15:                              # trois pointes
            for px_ in (-0.4, 0, 0.4):
                if abs(x - px_) < 0.13 * (0.15 - y) / 0.45 + 0.04: return True
        return False
    return f
def flamme(cx, cy, s):
    def f(u, v, a):
        x, y = (u - cx) * a / s, -(v - cy) / s          # pointe vers le haut
        if y > 0.45 or y < -0.6: return False
        w = 0.38 * math.sqrt(max(0, (0.45 - y) / 1.05)) * (1 + 0.18 * math.sin(y * 9))
        return abs(x + 0.07 * math.sin(y * 7)) < w
    return f
def marteau(cx, cy, s):
    """Deux marteaux croisés."""
    def f(u, v, a):
        x, y = (u - cx) * a / s, (v - cy) / s
        for sg in (1, -1):
            xr, yr = (x + sg * y) / 1.414, (y - sg * x) / 1.414
            if abs(xr) < 0.055 and -0.25 < yr < 0.5: return True            # manche
            if abs(xr) < 0.22 and -0.42 < yr < -0.22: return True           # tête
        return False
    return f
def composer(l, h, couches):
    """Index de couleur par pixel de la baie (l x h blocs, 16 pixels par bloc)."""
    W, H = 16 * l, 16 * h; a = W / H
    grille = [[None] * W for _ in range(H)]
    for y in range(H):
        for x in range(W):
            u, v = (x + .5) / W, (y + .5) / H
            for col, motif in couches:
                if motif is None or motif(u, v, a): grille[y][x] = col
    return grille
def verre(c, x, y):
    r, g, b, _ = hx(C[c]); k = ((x * 7 + y * 13) % 11) / 10.0
    f = 1.0 + 0.10 * (k - 0.5)
    return (min(255, int(r * f)), min(255, int(g * f)), min(255, int(b * f)), 150 if c in ('white', 'light_gray') else 200)
def rendre(l, h, couches):
    g = composer(l, h, couches); H, W = len(g), len(g[0])
    im = Image.new('RGBA', (W, H)); p = im.load()
    for y in range(H):
        for x in range(W):
            c = g[y][x]
            # plomb : changement de couleur avec le voisin de droite ou du dessous (trait d'un pixel)
            if (x + 1 < W and g[y][x + 1] != c) or (y + 1 < H and g[y + 1][x] != c): p[x, y] = PLOMB[2]
            else: p[x, y] = verre(c, x, y)
    for i in range(W): p[i, 0] = PLOMB[0]; p[i, 1] = PLOMB[1]; p[i, H - 2] = PLOMB[2]; p[i, H - 1] = PLOMB[3]
    for j in range(H): p[0, j] = PLOMB[0]; p[1, j] = PLOMB[1]; p[W - 2, j] = PLOMB[2]; p[W - 1, j] = PLOMB[3]
    return im
COMPO = [
 ('Imperial gear (3 x 4)', 3, 4, [('red', None), ('yellow', M['border']), ('white', M['rhombus']), ('orange', rouage(.5, .5, .2))]),
 ('Crown (3 x 4)', 3, 4, [('blue', None), ('light_blue', M['saltire']), ('white', M['circle']), ('yellow', couronne(.5, .52, .32)), ('yellow', M['chief'])]),
 ('Furnace flame (2 x 4)', 2, 4, [('black', None), ('red', M['chevron']), ('orange', flamme(.5, .45, .5)), ('yellow', flamme(.5, .52, .28)), ('brown', M['base'])]),
 ('Engineer (4 x 4)', 4, 4, [('green', None), ('lime', M['stripes']), ('white', rond(.5, .5, .3)), ('gray', marteau(.5, .5, .5)), ('yellow', M['border'])]),
]
K = 5; F = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 17)
L = sum(max(c[1] * 16 * K, 240) + 30 for c in COMPO) + 20
S = Image.new('RGBA', (L, 4 * 16 * K + 140), (139, 139, 139, 255)); d = ImageDraw.Draw(S); x0 = 20
for nom, l, h, cs in COMPO:
    v = rendre(l, h, cs).resize((l * 16 * K, h * 16 * K), Image.NEAREST)
    ciel = Image.new('RGBA', v.size, (150, 190, 225, 255)); ciel.alpha_composite(v)
    S.paste(ciel, (x0, 40)); d.text((x0, 12), nom, font=F, fill=(255, 255, 255))
    # grille des blocs en pointillé dessous : chaque bloc porte sa part du dessin
    for i in range(l + 1): d.line([(x0 + i * 16 * K, 40 + h * 16 * K + 8), (x0 + i * 16 * K, 40 + h * 16 * K + 22)], fill=(60, 60, 60), width=2)
    d.text((x0, 40 + h * 16 * K + 28), '%d blocks' % (l * h), font=F, fill=(230, 230, 230))
    x0 += max(l * 16 * K, 240) + 30
S.save('/tmp/mob/stained_glass_large_v1.png'); print(S.size)
