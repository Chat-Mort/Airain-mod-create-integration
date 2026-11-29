# Grands vitraux, motifs exclusifs suivants : étoile, double rouage, dirigeable, étendard (même rendu que grands2)
import sys; sys.path.insert(0, '/home/claude/travail/lot17')
import math
from grands2 import Toile, rendre, rouage, bordure, medaillon, tourne, C
from PIL import Image, ImageDraw, ImageFont
C.update(dict(cyan='169c9c', magenta='b0409e', pink='e9839f'))
def etoile(t, col, cx, cy, R, r, n=8):
    pts = []
    for i in range(2 * n):
        a = math.pi * i / n - math.pi / 2; rr = R if i % 2 == 0 else r
        pts.append((cx + rr * math.cos(a), cy + rr * math.sin(a)))
    t.poly(col, pts)
def v_etoile():
    W, H = 48, 64; t = Toile(W, H)
    t.rect('purple', 0, 0, W, H)
    t.rect('blue', 0, 0, W, 14); t.rect('blue', 0, 50, W, H)                       # chef et base
    medaillon(t, 'white', 'yellow', 24, 32, 15)
    etoile(t, 'yellow', 24, 32, 13, 5.5); etoile(t, 'orange', 24, 32, 6, 2.6)
    for x in (10, 24, 38): t.poly('white', [(x, 3.5), (x + 2.6, 7), (x, 10.5), (x - 2.6, 7)])   # petits losanges d'étoiles au ciel
    return rendre(t, quadrille=('purple', 'blue'))
def v_double():
    W, H = 48, 64; t = Toile(W, H)
    t.rect('brown', 0, 0, W, H); bordure(t, 'orange', W, H, 4)
    t.rect('light_gray', 8, 8, 40, 56)
    rouage(t, 'yellow', 'brown', 20, 26, 8.5, 8)
    rouage(t, 'orange', 'brown', 30, 41, 6.6, 8)
    return rendre(t, quadrille=('brown', 'light_gray'), segments=('orange',))
def v_dirigeable():
    W, H = 48, 64; t = Toile(W, H)
    t.rect('light_blue', 0, 0, W, H)
    t.rect('white', 0, 46, W, 52)                                                    # nuages
    t.rond('white', 9, 46, 5); t.rond('white', 37, 47, 6); t.rond('white', 23, 45, 4)
    t.rect('green', 0, 52, W, H)
    # ballon : ellipse en fuseau, côtes d'airain, nacelle, empennage
    pts = [(24 + 18 * math.cos(a), 24 + 8.5 * math.sin(a)) for a in [i * math.pi / 30 for i in range(60)]]
    t.poly('red', pts)
    t.poly('red', [(38, 22), (45, 15), (45, 22)]); t.poly('red', [(38, 26), (45, 33), (45, 26)])
    t.rect('yellow', 8, 23, 40, 25)                                                  # bande d'airain
    t.rect('brown', 18, 34, 30, 38)                                                  # nacelle
    t.ligne('brown', [(20, 31), (20, 34)], 1); t.ligne('brown', [(28, 31), (28, 34)], 1)
    t.rond('gray', 14, 36, 1.8)                                                      # hélice
    return rendre(t, quadrille=('light_blue', 'green'))
def v_etendard():
    W, H = 48, 64; t = Toile(W, H)
    t.rect('black', 0, 0, W, H); bordure(t, 'yellow', W, H, 4)
    t.rect('yellow', 11, 9, 13, 57)                                                  # hampe
    t.rond('yellow', 12, 9, 2.2)
    t.poly('red', [(13, 12), (38, 12), (38, 40), (25.5, 34), (13, 40)])              # étendard à queue d'aronde
    rouage(t, 'yellow', 'red', 25.5, 23, 5.2, 8)
    t.rect('gray', 8, 55, 16, 58)                                                    # pied
    return rendre(t, quadrille=('black',), segments=('yellow',))
COMPO = [('Eight-point star', v_etoile), ('Twin gears', v_double), ('Airship', v_dirigeable), ('Imperial standard', v_etendard)]
if __name__ == '__main__':
    K = 5; F = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 17)
    ims = [(n, f()) for n, f in COMPO]
    L = sum(im.width * K + 30 for _, im in ims) + 20
    S = Image.new('RGBA', (L, 64 * K + 70), (139, 139, 139, 255)); d = ImageDraw.Draw(S); x0 = 20
    for n, im in ims:
        v = im.resize((im.width * K, im.height * K), Image.NEAREST)
        ciel = Image.new('RGBA', v.size, (150, 190, 225, 255)); ciel.alpha_composite(v)
        S.paste(ciel, (x0, 40)); d.text((x0, 12), n, font=F, fill=(255, 255, 255)); x0 += im.width * K + 30
    S.save('/tmp/mob/stained_glass_large_v3.png'); print(S.size)
