# Maquette : la foreuse abyssale. Un derrick d'airain en treillis de 110 blocs au-dessus d'un puits de 15 blocs de large
# qui descend jusqu'au fond du monde ; escalier en spirale le long de la paroi, tête de forage abandonnée tout en bas.
import math
from commun import *
from commun import _h

H = 110                 # hauteur du derrick au-dessus du sol
FOND = -128             # fond du puits (sol à Y 70 -> Y -58)
RP = 7                  # rayon du puits
v = V()

# ---- derrick : quatre montants qui convergent, ceintures et croisillons tous les 12 blocs
def demi(y): return 17 - 13 * (y / H)
for y in range(0, H + 1):
    d = demi(y)
    for sx in (-1, 1):
        for sz in (-1, 1):
            for a in (0, 1):
                for b in (0, 1): v.mettre(sx * (d - a), y, sz * (d - b), "cut")
for y0 in range(0, H, 12):
    y1 = min(H, y0 + 12); a0, a1 = demi(y0), demi(y1)
    for x in range(int(-a1), int(a1) + 1):
        for s in (-1, 1): v.mettre(x, y1, s * a1, "cisele"); v.mettre(s * a1, y1, x, "cisele")
    for s in (-1, 1):
        v.ligne((-a0, y0, s * a0), (a1, y1, s * a1), .5, "bloc"); v.ligne((a0, y0, s * a0), (-a1, y1, s * a1), .5, "bloc")
        v.ligne((s * a0, y0, -a0), (s * a1, y1, a1), .5, "bloc"); v.ligne((s * a0, y0, a0), (s * a1, y1, -a1), .5, "bloc")
# plates-formes à 40 et 80 avec garde-corps
for yp in (40, 80):
    d = int(demi(yp)) + 3
    for x in range(-d, d + 1):
        for z in range(-d, d + 1):
            if max(abs(x), abs(z)) >= d - 4 and math.hypot(x, z) > 3: v[(x, yp, z)] = "cut"
            if max(abs(x), abs(z)) == d: v[(x, yp + 1, z)] = "fer"
# couronne : grande roue de poulie (un rouage) et sa cabine, au sommet
v.boite(-6, 6, H, H + 1, -6, 6, "cisele")
for y in range(H + 2, H + 24):
    for z in range(-11, 12):
        r = math.hypot(y - (H + 13), z)
        if 7 < r < 10.5 or (r < 10.5 and abs(math.atan2(y - H - 13, z) % (math.pi / 3)) < .25) or r < 2.5:
            v[(-2, y, z)] = "cut"; v[(-1, y, z)] = "cut"
        a = math.atan2(y - H - 13, z)
        if 10.5 <= r < 12.5 and (a * 24 / (2 * math.pi)) % 1 < .5: v[(-2, y, z)] = "cisele"; v[(-1, y, z)] = "cisele"
# ---- train de tiges qui descend dans le puits, et câbles
for y in range(FOND + 14, H + 13): v[(0, y, 0)] = "fer"; v[(1, y, 0)] = "fer"
# ---- le puits : paroi de pierre, cuvelage d'airain en anneaux tous les 16 blocs, escalier en spirale
for y in range(FOND, 1):
    if (y % 16) in (0, 1):
        for a in range(0, 360, 2):
            r = RP + 1; v.mettre(r * math.cos(math.radians(a)), y, r * math.sin(math.radians(a)), "cisele")
    t = (-y) / 1.0
    ang = t * 2 * math.pi / 36            # un tour tous les 36 blocs
    for k in range(3):                    # marches de 3 blocs de large le long de la paroi
        r = RP - k
        for da in (0, .08, .16):
            v.mettre(r * math.cos(ang + da), y, r * math.sin(ang + da), "cut")
    if y % 3 == 0:                        # rampe
        v.mettre((RP - 3) * math.cos(ang), y + 1, (RP - 3) * math.sin(ang), "fer")
# tête de forage abandonnée au fond : un cône vrillé
for y in range(FOND, FOND + 14):
    rr = 1 + (y - FOND) * .42
    for x in range(-6, 7):
        for z in range(-6, 7):
            r = math.hypot(x, z)
            if r <= rr:
                a = math.atan2(z, x)
                v[(x, y, z)] = "cisele" if ((a + (y - FOND) * .5) % (math.pi / 2)) < .5 else "cut"
# ---- surface : salle des chaudières, deux réservoirs, conduites, deux cheminées
v.boite(26, 48, 1, 16, -12, 12, "bloc", creux=True); v.boite(25, 49, 17, 18, -13, 13, "cut")
for x in range(28, 47, 4):
    for y in (6, 7, 8, 11, 12, 13): v[(x, y, -12)] = "verre"
for cx in (32, 42):
    v.cylindre('y', (cx, 0), 2.5, 19, 44, "bloc"); v.cylindre('y', (cx, 0), 3.2, 44, 46, "cisele")
for cz in (-30, 30):
    v.cylindre('y', (0, cz), 7.5, 1, 22, "bloc", r_in=6.4)
    for y in (6, 12, 18): v.cylindre('y', (0, cz), 8, y, y, "cisele", r_in=7)
    v.ellipsoide((0, 23, cz), 7.5, 4, 7.5, "cut", coque=.25)
    v.ligne((0, 10, cz - 8 * (1 if cz > 0 else -1)), (0, 10, 18 * (1 if cz > 0 else -1)), 1, "laiton")
v.ligne((25, 8, 0), (17, 8, 0), 1.2, "laiton"); v.ligne((17, 8, 0), (8, 3, 0), 1.2, "laiton")
# margelle du puits
for a in range(0, 360, 2):
    for r in (RP + 1, RP + 2):
        v.mettre(r * math.cos(math.radians(a)), 1, r * math.sin(math.radians(a)), "cisele")

v = patiner(v, sol=0, haut=60, trous=.10)

sauver(v, "foreuse", 70)
# ---- terrain : herbe, déblais de forage autour, sous-sol en coupe (pierre puis ardoise profonde)
def h(x, z): return 1.5 * math.sin(x / 13) + 1.2 * math.cos(z / 11)
def mat(x, z):
    if math.hypot(x, z) < RP + 3: return None
    return "gravier" if math.hypot(x - 6, z + 4) < 24 + 4 * math.sin(x / 5) and _h(x, z, 0, 2) < .6 else "herbe"
def sol(x, z):
    m = mat(x, z); return m or "pierre"
w = V()
for x in range(-60, 61):
    for z in range(-60, 61):
        if math.hypot(x, z) < RP + .5: continue
        w[(x, int(round(h(x, z))), z)] = sol(x, z)
for (tx, tz) in [(-50, 40), (-45, -48), (52, 45), (-30, 52), (55, -45), (-55, 5)]:
    terrain(w, 0, -1, 0, -1, h, arbres=[(tx, tz)])
terrain(w, 0, -1, 0, -1, h, joueurs=[(12, -12)])
tout = V(w); tout.update(v)
rendre(tout, "foreuse_1.png", "La foreuse abyssale", sous="Derrick de 110 blocs, puits de 15 blocs de large jusqu'au fond du monde (point bleu : un joueur)", lacet=30, tangage=16, T=3)
# coupe : la moitié avant enlevée pour voir le puits sur toute sa profondeur
coupe = V({p: m for p, m in tout.items() if p[2] <= 0})
for x in range(-40, 41):
    for y in range(FOND - 4, 0):
        if math.hypot(x, 0) < RP + .5 and y >= FOND: continue
        m = "ardoise" if y < -60 + 4 * math.sin(x / 7) else "pierre"
        if _h(x, y, 0, 5) < .015: m = "laiton"          # quelques filons
        coupe.setdefault((x, y, 0), m)
        for z in range(-40, 0):
            if math.hypot(x, z) < RP + .5 and y >= FOND: continue
            if x in (-40, 40) or z == -40 or y == FOND - 4: coupe.setdefault((x, y, z), m)
rendre(coupe, "foreuse_2.png", "La foreuse en coupe", sous="Le puits descend 128 blocs sous la surface ; escalier en spirale et anneaux de cuvelage, tête de forage au fond", lacet=8, tangage=8, T=3)
