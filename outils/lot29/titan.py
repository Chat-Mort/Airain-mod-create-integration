# Maquette : l'automate titan foudroyé. Un colosse d'airain à genoux, un poing posé au sol, l'autre bras arraché gisant à côté,
# la tête au niveau des nuages. Le torse est une chaudière creuse : salle des machines à visiter, entrée par une trappe du dos.
import math
from commun import *
from commun import _h

v = V()
def membre(p0, p1, r, joint=None):
    v.ligne(p0, p1, r, "bloc")
    # frettes ciselées tous les 8 blocs le long du membre
    L = math.dist(p0, p1); n = int(L // 8)
    for k in range(1, n):
        t = k / n; c = [p0[i] + (p1[i] - p0[i]) * t for i in range(3)]
        v.ligne(c, [c[i] + (p1[i] - p0[i]) / L for i in range(3)], r + .8, "cisele")
    if joint: v.ellipsoide(tuple(int(a) for a in p1), joint, joint, joint, "cisele")

# ---- bassin
v.boite(-19, 19, 38, 52, -11, 11, "bloc")
v.boite(-20, 20, 50, 53, -12, 12, "cisele")
for s in (-1, 1): v.ellipsoide((s * 13, 45, 0), 9, 9, 9, "cisele")
# ---- jambe droite : genou levé, pied à plat devant
membre((13, 45, 0), (13, 42, -38), 8, 9)
membre((13, 42, -38), (13, 7, -42), 7)
v.boite(5, 21, 0, 7, -56, -32, "bloc"); v.boite(5, 21, 7, 9, -40, -32, "cisele")
# ---- jambe gauche : genou au sol, tibia couché vers l'arrière, orteils pliés
membre((-13, 45, 0), (-13, 8, -8), 8, 9)
membre((-13, 8, -8), (-13, 7, 34), 7)
v.boite(-21, -5, 0, 14, 34, 42, "bloc")
# ---- torse : chaudière bombée creuse, penchée en avant
v.ellipsoide((0, 76, -2), 27, 28, 19, "bloc", coque=.14)
v.cylindre('y', (0, 0), 17, 50, 58, "bloc")
for y in (64, 76, 88): v.cylindre('y', (0, -2), 27.6 * math.sqrt(max(0, 1 - ((y - 76) / 28) ** 2)) + .6, y, y, "cisele", r_in=27.6 * math.sqrt(max(0, 1 - ((y - 76) / 28) ** 2)) - 1.2)
# hublots sur la poitrine et grille du foyer qui rougeoie encore
for (hx, hy) in [(-12, 86), (12, 86), (0, 92)]:
    for dx in range(-4, 5):
        for dy in range(-4, 5):
            r = math.hypot(dx, dy)
            z = -2 - 19 * math.sqrt(max(0, 1 - ((hx + dx) / 27) ** 2 - ((hy + dy - 76) / 28) ** 2)) - 1
            if r < 2.6: v.mettre(hx + dx, hy + dy, z + 1, "verre")
            elif r < 4.2: v.mettre(hx + dx, hy + dy, z, "cisele")
for dx in range(-7, 8):
    for dy in range(60, 70):
        z = -2 - 19 * math.sqrt(max(0, 1 - (dx / 27) ** 2 - ((dy - 76) / 28) ** 2))
        v.mettre(dx, dy, z, "feu" if dx % 2 == 0 and dy % 3 else "fer")
# ---- salle des machines dans le torse : plancher, chaudière verticale, deux grands rouages, passerelle annulaire
v.cylindre('y', (0, -2), 16, 57, 57, "cut")
v.cylindre('y', (0, 2), 5.5, 58, 96, "laiton"); v.cylindre('y', (0, 2), 6.2, 58, 60, "cisele")
for y in (70, 84): v.cylindre('y', (0, 2), 6.3, y, y, "cisele")
for (gx, gy, gr) in [(-14, 70, 9), (12, 80, 7)]:
    for dy in range(-gr - 2, gr + 3):
        for dz in range(-gr - 2, gr + 3):
            r = math.hypot(dy, dz); a = math.atan2(dy, dz)
            if r <= gr or (r <= gr + 2 and (a * 12 / (2 * math.pi)) % 1 < .5):
                if not (2 < r < gr - 2 and (a * 6 / (2 * math.pi)) % 1 > .3): v[(gx, gy + dy, -2 + dz)] = "cut"
for a in range(0, 360, 3):
    for r in (19, 20, 21): v.mettre(r * math.cos(math.radians(a)), 76, -2 + r * math.sin(math.radians(a)) * .68, "cut")
# ---- épaules, bras droit posé : le poing au sol
for s in (-1, 1): v.ellipsoide((s * 31, 96, -1), 11, 10, 11, "cisele")
membre((31, 96, -1), (38, 64, -12), 7, 8)
membre((38, 64, -12), (40, 14, -30), 6.5)
v.boite(32, 48, 0, 14, -38, -22, "bloc"); v.boite(32, 48, 14, 16, -38, -22, "cisele")
for k in range(4): v.boite(32 + k * 4, 34 + k * 4, 0, 4, -40, -38, "cisele")
# ---- bras gauche arraché : moignon déchiqueté, câbles qui pendent, le bras gisant à côté
for k in range(14):
    a = k * 2 * math.pi / 14
    v.ligne((-35, 96 + 4 * math.sin(a), -1 + 4 * math.cos(a)), (-40 - 3 * (k % 3), 94 + 6 * math.sin(a), -1 + 6 * math.cos(a)), .6, "cisele")
for z in (-3, 1, 4): v.ligne((-38, 92, z), (-41, 70 + z * 2, z - 2), .4, "fer")
bras = V()
bras.ligne((0, 0, 0), (34, 0, 0), 7, "bloc"); bras.ellipsoide((34, 0, 0), 8, 8, 8, "cisele"); bras.ligne((34, 0, 0), (66, 0, -6), 6.5, "bloc")
bras.boite(64, 80, -7, 7, -14, 2, "bloc")
poser_tourne(v, bras, (-70, 6, 20), tangage=math.radians(-4), lacet=math.radians(-120))
# ---- tête : casque bombé, crête, un œil qui luit encore, l'autre éteint ; affaissée vers l'avant
v.cylindre('y', (0, 2), 7, 100, 106, "cisele")
v.ellipsoide((0, 115, -4), 12, 12, 12, "bloc")
v.boite(-1, 1, 115, 128, -4, 8, "cisele")
for dx in range(-9, 10):
    for dy in (112, 113):
        z = -4 - 12 * math.sqrt(max(0, 1 - (dx / 12) ** 2 - ((dy - 115) / 12) ** 2))
        v.mettre(dx, dy, z, "oeil" if 3 <= dx <= 7 else "charbon")
# ---- dos : deux cheminées, conduites, trappe d'accès et échelle le long du mollet
for s in (-1, 1):
    v.cylindre('y', (s * 10, 16), 3.5, 80, 132, "bloc"); v.cylindre('y', (s * 10, 16), 4.2, 128, 132, "cisele")
    v.ligne((s * 6, 66, 17), (s * 18, 54, 12), 1.5, "laiton")
v.boite(-4, 4, 58, 66, 17, 18, "fer")
for y in range(8, 60): v[(-13, y, 18 if y < 46 else 20)] = "fer"
# ---- la foudre : longues brûlures noires qui descendent du crâne sur la poitrine
for (sx, sz) in [(3, -16), (-6, -18)]:
    x = sx
    for y in range(126, 52, -1):
        x += (1 if _h(y, sx, 1, 3) > .5 else -1) * (1 if _h(y, 1, sx, 4) > .6 else 0)
        for (px, py, pz), m in [((x, y, z), None) for z in range(-24, 0)]:
            if (px, py, pz) in v: v[(px, py, pz)] = "charbon"; break

v = patiner(v, sol=0, haut=70, trous=.06)
sauver(v, "titan", 70)
# ---- terrain, cratère de l'impact du bras, joueurs
def h(x, z): return 1.2 * math.sin(x / 15) + 1.0 * math.cos(z / 13)
terrain(v, -110, 90, -90, 70, h, sol_mat=lambda x, z: "gravier" if math.hypot(x + 70, z - 20) < 22 and _h(x, z, 2, 1) < .5 else "herbe",
        arbres=[(-100, -70), (70, -80), (80, 50), (-95, 55), (-40, -80), (60, 60)], joueurs=[(25, -60), (-13, 40)])
rendre(v, "titan_1.png", "L'automate titan foudroyé", sous="À genoux, 128 blocs du sol au sommet de la crête : la tête arrive au niveau des nuages (points bleus : joueurs)", lacet=150, tangage=10, T=3)
coupe = V({p: m for p, m in v.items() if not (p[0] < 0 and -30 < p[2] < 22 and 50 < p[1] < 106)})
rendre(coupe, "titan_2.png", "Le titan en coupe", sous="Le torse est une chaudière creuse : la salle des machines à visiter, entrée par la trappe du dos", lacet=-125, tangage=12, T=3)
