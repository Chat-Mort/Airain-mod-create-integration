# Maquette v2 : le titan foudroyé sans sphères. Même pose et même histoire (à genoux, poing au sol, bras arraché, foudre,
# salle des machines), mais une carrosserie de machine : torse en chaudière à pans coupés, membres en poutres-caissons
# à pans, articulations en charnières (axes et flasques), épaules en plaques étagées, tête en cabine rivetée à visière.
import math
from commun import *
from commun import _h

v = V()
def octo(i, j, r): return max(abs(i), abs(j), (abs(i) + abs(j)) / math.sqrt(2)) <= r + .3

def poutre(p0, p1, r, m="bloc", frettes=True):
    """Membre à section octogonale (pans coupés) entre p0 et p1, frettes ciselées tous les 8 blocs."""
    d = [p1[i] - p0[i] for i in range(3)]; L = math.dist(p0, p1); a = [x / L for x in d]
    up = (0, 1, 0) if abs(a[1]) < .9 else (1, 0, 0)
    e1 = [a[1] * up[2] - a[2] * up[1], a[2] * up[0] - a[0] * up[2], a[0] * up[1] - a[1] * up[0]]
    n1 = math.sqrt(sum(x * x for x in e1)); e1 = [x / n1 for x in e1]
    e2 = [a[1] * e1[2] - a[2] * e1[1], a[2] * e1[0] - a[0] * e1[2], a[0] * e1[1] - a[1] * e1[0]]
    lo = [min(p0[i], p1[i]) - r - 2 for i in range(3)]; hi = [max(p0[i], p1[i]) + r + 2 for i in range(3)]
    for x in range(int(lo[0]), int(hi[0]) + 1):
        for y in range(int(lo[1]), int(hi[1]) + 1):
            for z in range(int(lo[2]), int(hi[2]) + 1):
                q = (x - p0[0], y - p0[1], z - p0[2])
                t = q[0] * a[0] + q[1] * a[1] + q[2] * a[2]
                if t < -1 or t > L + 1: continue
                i = q[0] * e1[0] + q[1] * e1[1] + q[2] * e1[2]; j = q[0] * e2[0] + q[1] * e2[1] + q[2] * e2[2]
                if octo(i, j, r):
                    fr = frettes and (t % 8) < 1.2 and 0 < t < L - 2
                    v[(x, y, z)] = "cisele" if fr or (octo(i, j, r) and not octo(i, j, r - 1) and (round(t) % 4 == 0) and abs(abs(i) - abs(j)) < 1) else m
                elif fr_ext(i, j, r, t, L, frettes): v[(x, y, z)] = "cisele"
def fr_ext(i, j, r, t, L, f): return f and (t % 8) < 1.2 and 0 < t < L - 2 and octo(i, j, r + 1)

def charniere(c, r, larg):
    """Articulation : un axe le long de x et deux flasques, au lieu d'une boule."""
    v.cylindre('x', (c[1], c[2]), r, c[0] - larg, c[0] + larg, "cisele")
    v.cylindre('x', (c[1], c[2]), r * .45, c[0] - larg - 2, c[0] + larg + 2, "laiton")
    for s in (-1, 1): v.cylindre('x', (c[1], c[2]), r + 1.5, c[0] + s * (larg - 1), c[0] + s * larg, "bloc")

def chaudiere(y0, y1, demi_x, demi_z, cz, m="bloc", coque=2.2):
    """Torse : prisme à pans coupés, plus large aux épaules, creux (la salle des machines)."""
    for y in range(y0, y1 + 1):
        t = (y - y0) / (y1 - y0); rx = demi_x(t); rz = demi_z(t)
        for x in range(-int(rx) - 2, int(rx) + 3):
            for z in range(-int(rz) - 2, int(rz) + 3):
                X, Z = x / rx, (z - cz) / rz
                f = max(abs(X), abs(Z), (abs(X) + abs(Z)) / 1.42)
                if f <= 1 and f > 1 - coque / max(rx, rz): v[(x, y, z)] = m

# ---- bassin : caisson à pans, charnières de hanches
v.boite(-19, 19, 38, 52, -11, 11, "bloc")
v.boite(-20, 20, 50, 53, -12, 12, "cisele")
for s in (-1, 1): charniere((s * 13, 45, 0), 8, 7)
# ---- jambe droite : genou levé, pied à plat devant ; vérin de laiton sur la cuisse
poutre((13, 45, 0), (13, 42, -38), 7.5); charniere((13, 42, -38), 8, 7)
poutre((13, 42, -38), (13, 7, -42), 6.5)
v.boite(5, 21, 0, 7, -56, -32, "bloc"); v.boite(5, 21, 7, 9, -40, -32, "cisele")
v.ligne((22, 47, -4), (22, 42, -30), 1.6, "laiton")
# ---- jambe gauche : genou au sol, tibia couché, orteils pliés
poutre((-13, 45, 0), (-13, 8, -8), 7.5); charniere((-13, 8, -8), 8, 7)
poutre((-13, 8, -8), (-13, 7, 34), 6.5)
v.boite(-21, -5, 0, 14, 34, 42, "bloc")
v.ligne((-22, 43, -2), (-22, 12, -10), 1.6, "laiton")
# ---- torse : chaudière à pans, évasée vers les épaules, trois ceintures rivetées
chaudiere(54, 100, lambda t: 21 + 9 * t, lambda t: 15 + 4 * t, -2)
for y in (64, 76, 88):
    t = (y - 54) / 46; rx, rz = 21 + 9 * t + .9, 15 + 4 * t + .9
    for x in range(-int(rx) - 1, int(rx) + 2):
        for z in range(-int(rz) - 3, int(rz) + 2):
            X, Z = x / rx, (z + 2) / rz; f = max(abs(X), abs(Z), (abs(X) + abs(Z)) / 1.42)
            if .9 < f <= 1: v[(x, y, z)] = "cisele"
# col : collerette octogonale
for y in range(100, 104):
    for x in range(-10, 11):
        for z in range(-8, 13):
            if octo(x, z - 2, 9) and not octo(x, z - 2, 6): v[(x, y, z)] = "cisele"
# hublots carrés rivetés et grille du foyer
fz = lambda y: -2 - (15 + 4 * (y - 54) / 46) - 1
for (hx, hy) in [(-12, 86), (12, 86), (0, 93)]:
    for dx in range(-4, 5):
        for dy in range(-4, 5):
            z = fz(hy + dy)
            if max(abs(dx), abs(dy)) <= 2: v.mettre(hx + dx, hy + dy, z + 1, "verre")
            else: v.mettre(hx + dx, hy + dy, z, "cisele")
for dx in range(-7, 8):
    for dy in range(60, 70): v.mettre(dx, dy, fz(dy) + 1, "feu" if dx % 2 == 0 and dy % 3 else "fer")
# ---- salle des machines (inchangée)
v.cylindre('y', (0, -2), 16, 57, 57, "cut")
v.cylindre('y', (0, 2), 5.5, 58, 96, "laiton"); v.cylindre('y', (0, 2), 6.2, 58, 60, "cisele")
for y in (70, 84): v.cylindre('y', (0, 2), 6.3, y, y, "cisele")
for (gx, gy, gr) in [(-14, 70, 9), (12, 80, 7)]:
    for dy in range(-gr - 2, gr + 3):
        for dz in range(-gr - 2, gr + 3):
            r = math.hypot(dy, dz); a = math.atan2(dy, dz)
            if r <= gr or (r <= gr + 2 and (a * 12 / (2 * math.pi)) % 1 < .5):
                if not (2 < r < gr - 2 and (a * 6 / (2 * math.pi)) % 1 > .3): v[(gx, gy + dy, -2 + dz)] = "cut"
# ---- épaules : plaques étagées (spalières) au lieu de boules
for s in (-1, 1):
    for k, (w, h) in enumerate(((12, 4), (10, 3), (8, 3))):
        y0 = 98 + k * 3
        v.boite(s * 31 - w, s * 31 + w, y0, y0 + h - 1, -1 - w, -1 + w, "cisele" if k == 1 else "bloc")
    charniere((s * 31, 92, -1), 7, 6)
# ---- bras droit : le poing au sol
poutre((31, 92, -1), (38, 64, -12), 6.5); charniere((38, 64, -12), 7, 6)
poutre((38, 64, -12), (40, 14, -30), 6)
v.boite(32, 48, 0, 14, -38, -22, "bloc"); v.boite(32, 48, 14, 16, -38, -22, "cisele")
for k in range(4): v.boite(32 + k * 4, 34 + k * 4, 0, 4, -40, -38, "cisele")
v.ligne((44, 88, -2), (45, 66, -10), 1.4, "laiton")
# ---- bras gauche arraché : moignon déchiqueté, câbles, le bras gisant à côté
for k in range(14):
    a = k * 2 * math.pi / 14
    v.ligne((-35, 92 + 4 * math.sin(a), -1 + 4 * math.cos(a)), (-40 - 3 * (k % 3), 90 + 6 * math.sin(a), -1 + 6 * math.cos(a)), .6, "cisele")
for z in (-3, 1, 4): v.ligne((-38, 88, z), (-41, 66 + z * 2, z - 2), .4, "fer")
vb = v; v = V()
poutre((0, 0, 0), (34, 0, 0), 6.5); charniere((34, 0, 0), 7, 6)
poutre((34, 0, 0), (66, 0, -6), 6); v.boite(64, 80, -7, 7, -14, 2, "bloc")
bras = v; v = vb
poser_tourne(v, bras, (-70, 6, 20), tangage=math.radians(-4), lacet=math.radians(-120))
# ---- tête : cabine rivetée à pans coupés, visière en fente (un œil qui luit encore), crête, affaissée vers l'avant
for y in range(104, 126):
    t = (y - 104) / 22; r = 11 if t < .75 else 11 - (t - .75) * 4 * 5
    for x in range(-12, 13):
        for z in range(-17, 9):
            if octo(x, z + 4, r): v[(x, y, z)] = "cisele" if y in (104, 105) else "bloc"
for x in range(-9, 10):
    for y in (114, 115):
        for z in range(-17, 0):
            if (x, y, z) in v: v[(x, y, z)] = "oeil" if 3 <= x <= 7 else "charbon"; break
v.boite(-1, 1, 122, 130, -6, 6, "cisele")
# ---- dos : deux cheminées, conduites, trappe et échelle
for s in (-1, 1):
    v.cylindre('y', (s * 10, 18), 3.5, 80, 132, "bloc"); v.cylindre('y', (s * 10, 18), 4.2, 128, 132, "cisele")
    v.ligne((s * 6, 66, 17), (s * 18, 54, 12), 1.5, "laiton")
v.boite(-4, 4, 58, 66, 17, 18, "fer")
for y in range(8, 60): v[(-13, y, 18 if y < 46 else 20)] = "fer"
# ---- la foudre
for sx in (3, -6):
    x = sx
    for y in range(128, 52, -1):
        x += (1 if _h(y, sx, 1, 3) > .5 else -1) * (1 if _h(y, 1, sx, 4) > .6 else 0)
        for z in range(-26, 0):
            if (x, y, z) in v: v[(x, y, z)] = "charbon"; break
v = patiner(v, sol=0, haut=70, trous=.06)
def h(x, z): return 1.2 * math.sin(x / 15) + 1.0 * math.cos(z / 13)
terrain(v, -110, 90, -90, 70, h, sol_mat=lambda x, z: "gravier" if math.hypot(x + 70, z - 20) < 22 and _h(x, z, 2, 1) < .5 else "herbe",
        arbres=[(-100, -70), (70, -80), (80, 50), (-95, 55), (-40, -80), (60, 60)], joueurs=[(25, -60), (-13, 40)])
rendre(v, "titan_v2_1.png", "Le titan v2, sans sphères", sous="Chaudière à pans, membres en poutres-caissons, charnières, épaules en plaques, tête en cabine à visière", lacet=150, tangage=10, T=3)
rendre(v, "titan_v2_2.png", "Le titan v2, de trois quarts", sous="Même pose, même salle des machines, même foudre", lacet=215, tangage=14, T=3)
