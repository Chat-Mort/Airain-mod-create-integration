# Maquette : le viaduc brisé. Un pont ferroviaire d'airain à poutres en treillis au-dessus d'une vallée, une travée effondrée,
# une locomotive suspendue dans le vide par son attelage, un wagon resté sur le tablier.
import math
from commun import *
from commun import _h

L = 125                    # demi-longueur (le pont fait 250 blocs, la limite d'une structure)
TAB = 48                   # hauteur du tablier au-dessus du fond de la vallée... repère : fond de vallée = 0
PILES = [-100, -50, 0, 50, 100]
CASSE = (9, 41)            # la travée effondrée (entre les piles 0 et 50), bords déchiquetés

def vallee(x, z):
    t = min(1, abs(x) / 118)
    return -2 + 40 * t ** 2.2 + 3 * math.sin(z / 9 + x / 23)

v = V()
# ---- tablier : deux poutres latérales en treillis, plancher, deux voies
def casse(x, y, z):
    a, b = CASSE
    bord_a = a + 3 * math.sin(y * 1.7 + z * .9) + 2 * math.sin(z * .4)
    bord_b = b + 3 * math.sin(y * 1.3 - z * .7)
    return bord_a < x < bord_b
for x in range(-L, L + 1):
    for z in range(-7, 8):
        if casse(x, TAB, z): continue
        v[(x, TAB, z)] = "cut" if abs(z) < 7 else "cisele"
    for zs in (-7, 7):
        for y in range(TAB + 1, TAB + 10):
            if casse(x, y, zs): continue
            pas = 10
            ph = (x % pas) / pas
            treillis = abs((y - TAB - 1) / 8 - ph) < .13 or abs((y - TAB - 1) / 8 - (1 - ph)) < .13
            if y in (TAB + 1, TAB + 9) or x % pas == 0 or treillis:
                v[(x, y, zs)] = "cisele" if (x % pas == 0 and y in (TAB + 1, TAB + 9)) else "bloc"
    # voies : traverses de bois et rails de fer
    for zc in (-3, 3):
        if casse(x, TAB + 1, zc): continue
        if x % 2 == 0:
            for dz in range(-2, 3): v[(x, TAB + 1, zc + dz)] = "bois"
        v[(x, TAB + 1, zc - 1)] = "rail"; v[(x, TAB + 1, zc + 1)] = "rail"
    # contreventement en croix sous le tablier
    if x % 10 == 5:
        for z in range(-6, 7): v[(x, TAB - 1, z)] = "bloc"
# ---- piles : tours en treillis riveté (quatre montants qui s'écartent vers le pied, ceintures et croisillons)
for px in PILES:
    pied = int(vallee(px, 0)) - 3
    H = TAB - pied
    def demi(y): t = (TAB - y) / H; return 4 + 5 * t, 7 + 6 * t
    for y in range(pied, TAB):
        hx, hz = demi(y)
        for sx in (-1, 1):
            for sz in (-1, 1):                        # montants 2 x 2
                for dx in (0, 1):
                    for dz in (0, 1):
                        v.mettre(px + sx * (hx - dx), y, sz * (hz - dz), "cut")
        if (TAB - y) % 12 == 0:                       # ceinture ciselée
            for x in range(int(px - hx), int(px + hx) + 1):
                for z in (int(-hz), int(hz)): v[(x, y, z)] = "cisele"
            for z in range(int(-hz), int(hz) + 1):
                for x in (int(px - hx), int(px + hx)): v[(x, y, z)] = "cisele"
    # croisillons en X sur les quatre faces, entre deux ceintures
    for y0 in range(TAB, pied, -12):
        y1 = max(pied, y0 - 12)
        a0, a1 = demi(y0), demi(y1)
        for sz in (-1, 1):
            v.ligne((px - a0[0], y0, sz * a0[1]), (px + a1[0], y1, sz * a1[1]), .5, "bloc")
            v.ligne((px + a0[0], y0, sz * a0[1]), (px - a1[0], y1, sz * a1[1]), .5, "bloc")
        for sx in (-1, 1):
            v.ligne((px + sx * a0[0], y0, -a0[1]), (px + sx * a1[0], y1, a1[1]), .5, "bloc")
            v.ligne((px + sx * a0[0], y0, a0[1]), (px + sx * a1[0], y1, -a1[1]), .5, "bloc")
    # socle de pierre noyé dans la berge
    v.boite(int(px - 11), int(px + 11), pied - 4, pied, -15, 15, "ardoise")
# ---- arcs paraboliques en caisson entre les piles, sous le tablier
for a, b in zip(PILES, PILES[1:]):
    for zs in (-6, 6):
        for k in range(0, 101):
            t = k / 100
            x = a + (b - a) * t
            y = TAB - 3 - 26 * (1 - (2 * t - 1) ** 2) * -1 - 26
            y = TAB - 30 + 26 * (1 - (2 * t - 1) ** 2)
            if casse(x, y, zs) or (CASSE[0] - 6 < x < CASSE[1] + 6 and a == 0): continue
            for dy in range(0, 4):
                for dz in (0, -1 if zs < 0 else 1):
                    v.mettre(x, y + dy, zs + dz, "cut" if dy == 1 else "bloc")
            # suspentes verticales entre l'arc et le tablier
            if k % 10 == 5:
                for y2 in range(int(y) + 3, TAB): v.mettre(x, y2, zs, "fer")
# ---- moignons de l'arc cassé qui pendent sous la brèche
v.ligne((3, TAB - 8, -6), (11, TAB - 20, -6), 1, "bloc"); v.ligne((3, TAB - 8, 6), (9, TAB - 17, 6), 1, "bloc")
v.ligne((47, TAB - 8, -6), (40, TAB - 22, -6), 1, "bloc")

# ---- la locomotive, suspendue nez en bas par l'attelage au bord de la brèche
loco = V()
loco.cylindre("x", (4, 0), 3, -18, 0, "fer")                 # chaudière
for x in (-17, -12, -6): loco.cylindre('x', (4, 0), 3.4, x, x, "cisele")
loco.cylindre('x', (4, 0), 3.6, -19, -19, "fer")               # porte de boîte à fumée
loco.cylindre('y', (-15, 0), 1.2, 7, 10, "fer")                # cheminée
loco.cylindre('y', (-15, 0), 1.8, 10, 11, "laiton")
loco.cylindre('y', (-8, 0), 1.3, 7, 8, "laiton")               # dôme
loco.boite(1, 7, 0, 10, -4, 4, "bloc", creux=True)             # cabine
loco.boite(1, 7, 11, 11, -5, 5, "cut")
for x in range(2, 7): loco[(x, 6, -4)] = "verre"; loco[(x, 6, 4)] = "verre"
loco.boite(-19, 7, -1, 0, -3, 3, "fer")                        # châssis
for x in (-15, -9, -3, 3):                                    # roues
    for z in (-4, 4): loco.cylindre('z', (x, -2), 2.4, z, z, "fer")
for x in (-15, -9, -3): loco.ligne((x, -2, 4), (x + 6, -2, 4), .4, "laiton")   # bielles
loco.boite(-21, -20, -2, 1, -3, 3, "cisele")                   # chasse-pierres
loco.boite(8, 9, 0, 1, -1, 1, "fer")                          # attelage
# repère : l'attelage est à l'arrière (x = 9) ; il pend au bord gauche de la brèche
poser_tourne(v, loco, (CASSE[0] + 3, TAB - 10, -3), tangage=math.radians(106))
v.ligne((CASSE[0] - 2, TAB + 1, -3), (CASSE[0] + 1, TAB - 2, -3), .5, "fer")   # chaîne d'attelage tendue
# ---- le tender, encore sur le tablier, retenu de justesse
tender = V()
tender.boite(-6, 6, 0, 6, -4, 4, "bloc", creux=True); tender.boite(-5, 5, 6, 6, -3, 3, "charbon")
for x in (-4, 4):
    for z in (-4, 4): tender.cylindre('z', (x, -1), 1.8, z, z, "fer")
poser_tourne(v, tender, (CASSE[0] - 8, TAB + 3, -3), tangage=math.radians(-12))
# ---- un wagon tombé dans la rivière, couché, et des poutres tordues
wag = V()
wag.boite(-8, 8, 0, 6, -4, 4, "bloc", creux=True)
for x in range(-7, 8, 3): wag[(x, 4, -4)] = "verre"
poser_tourne(v, wag, (30, 4, 12), tangage=math.radians(18), lacet=math.radians(35))
v.ligne((20, 1, -10), (38, 9, -2), 1, "bloc"); v.ligne((24, 0, 6), (34, 2, 20), 1, "bloc")

v = patiner(v, sol=0, haut=45, trous=.14)
# ---- lierre qui pend des piles et du tablier
for (x, y, z), m in list(v.items()):
    if ":" in m and (x, y - 1, z) not in v and _h(x, y, z, 9) < .05:
        for k in range(1, 3 + int(_h(x, z, y, 4) * 10)):
            if (x, y - k, z) in v: break
            v[(x, y - k, z)] = "lierre"

sauver(v, "viaduc", 62)
# ---- vallée, rivière, arbres, deux joueurs pour l'échelle
def mat(x, z):
    if abs(x - 25) < 9 + 3 * math.sin(z / 6) : return "eau"
    return "gravier" if abs(x - 25) < 12 else "herbe"
terrain(v, -L - 15, L + 15, -45, 45, vallee, sol_mat=mat,
        arbres=[(-115, 25), (-108, -30), (112, 28), (118, -22), (-70, 30), (70, -32), (-40, 38), (60, 36)],
        joueurs=[(-5, 20), (CASSE[0] - 20, -3)])
v[(CASSE[0] - 20, TAB + 2, -3)] = "joueur"; v[(CASSE[0] - 20, TAB + 3, -3)] = "joueur"
rendre(v, "viaduc_1.png", "Le viaduc brisé", sous="250 blocs de long, tablier à 48 blocs au-dessus de la rivière, piles en treillis", lacet=24, tangage=12, T=3)
proche = V({p: m for p, m in v.items() if -14 < p[0] < 58 and -30 < p[2] < 30})
rendre(proche, "viaduc_2.png", "La brèche et la locomotive suspendue", sous="Points bleus : un joueur sur le tablier, un autre au bord de la rivière", lacet=18, tangage=6, T=5)
