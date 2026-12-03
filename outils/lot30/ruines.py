# Maquettes des nouvelles ruines isolées (atelier effondré, relais brisé) : plus grandes, en airain patiné, avec une histoire.
import sys, math
sys.path.insert(0, '../lot29')
from commun import *
from commun import _h
PAL.update({"bois": (130, 95, 60), "caisse": (150, 110, 65), "tuile": (110, 60, 45)})

def lierre(v, p=.05):
    for (x, y, z), m in list(v.items()):
        if ":" in m and (x, y - 1, z) not in v and y > 1 and _h(x, y, z, 9) < p:
            for k in range(1, 2 + int(_h(x, z, y, 4) * 7)):
                if (x, y - k, z) in v or y - k < 1: break
                v[(x, y - k, z)] = "lierre"

def gravats(v, x0, x1, z0, z1, n, graine=1):
    for k in range(n):
        x = x0 + int(_h(k, 1, graine, 3) * (x1 - x0)); z = z0 + int(_h(k, 2, graine, 3) * (z1 - z0))
        h = 1 + int(_h(k, 3, graine, 3) * 3)
        for y in range(1, h + 1): v.setdefault((x, y, z), "bloc" if _h(x, y, z, 5) < .6 else "cut")

# ======================================================================= ATELIER
def atelier():
    v = V()
    X0, X1, Z0, Z1, H = -16, 16, -10, 10, 12
    # dalle et soubassement
    v.boite(X0 - 1, X1 + 1, 0, 0, Z0 - 1, Z1 + 1, "cisele")
    # murs : pilastres taillés tous les 6, hautes fenêtres, mur effondré sur l'angle nord-est
    for x in range(X0, X1 + 1):
        for z in (Z0, Z1):
            for y in range(1, H + 1):
                pil = (x - X0) % 8 == 0
                fen = not pil and 3 <= y <= 9 and (x - X0) % 8 in (3, 4, 5)
                ecroule = z == Z0 and x > 4 and y > 3 + int(5 * _h(x, 0, 0, 2)) - (x - 4) // 2
                if ecroule: continue
                v[(x, y, z)] = "cut" if pil or y in (1, H) else ("verre" if fen and _h(x, y, z, 7) < .4 else ("air" if fen else "bloc"))
    for z in range(Z0, Z1 + 1):
        for x in (X0, X1):
            for y in range(1, H + 1):
                pil = (z - Z0) % 10 == 0
                porte = x == X0 and abs(z) <= 2 and y <= 6
                if porte: continue
                v[(x, y, z)] = "cut" if pil or y in (1, H) else "bloc"
    for k in list(v): 
        if v[k] == "air": del v[k]
    # fermes de toit en treillis ; la toiture n'existe plus que sur la moitié ouest
    for x in range(X0, X1 + 1, 8):
        v.ligne((x, H + 1, Z0), (x, H + 6, 0), .5, "bloc"); v.ligne((x, H + 6, 0), (x, H + 1, Z1), .5, "bloc")
        v.ligne((x, H + 1, Z0), (x, H + 1, Z1), .5, "cut")
    for x in range(X0, 1):
        for z in range(Z0, Z1 + 1):
            y = H + 1 + int(6 * (1 - abs(z) / 10))
            if _h(x, z, 0, 8) < .85: v[(x, y, z)] = "tuile"
    # poutre effondrée en travers, appuyée au sol
    v.ligne((6, H + 3, Z1), (12, 1, -4), .6, "bloc")
    # cheminée d'usine à l'angle, tête cassée
    for y in range(1, 30):
        for x in range(X1 - 3, X1 + 1):
            for z in range(Z1 - 3, Z1 + 1):
                if (x in (X1 - 3, X1) or z in (Z1 - 3, Z1)) and not (y > 26 and _h(x, y, z, 4) < .5):
                    v[(x, y, z)] = "cisele" if y % 7 == 0 else "bloc"
    # machines mortes : grand volant, presse, arbre de transmission sous le plafond, caisses, établi
    for a in range(0, 360, 4):
        for r in (5, 6):
            v.mettre(-8 + r * math.cos(math.radians(a)), 7 + r * math.sin(math.radians(a)), 4, "fer")
    for k in range(6):
        a = k * math.pi / 3; v.ligne((-8, 7, 4), (-8 + 5 * math.cos(a), 7 + 5 * math.sin(a), 4), .4, "laiton")
    v.boite(-10, -6, 1, 2, 2, 6, "fer")
    v.boite(2, 6, 1, 9, 2, 6, "fer"); v.boite(1, 7, 10, 11, 1, 7, "cut"); v.boite(3, 5, 5, 6, 3, 5, "laiton")
    for x in range(X0 + 1, X1): v[(x, H - 2, -3)] = "fer"
    for x in range(X0 + 2, X1, 6): v[(x, H - 3, -3)] = "laiton"
    for (x, z, h) in [(-14, -8, 2), (-13, -8, 1), (-14, -7, 1), (12, 7, 2), (13, 8, 1)]:
        for y in range(1, h + 1): v[(x, y, z)] = "caisse"
    v.boite(-4, 0, 1, 2, -8, -7, "bois")
    # l'ouvrier-automate effondré contre la presse, la tête sur la poitrine
    v.boite(0, 1, 1, 2, 2, 3, "cisele")          # jambes allongées
    v.boite(0, 1, 3, 5, 0, 1, "cisele")          # buste adossé
    v.mettre(0, 6, 1, "cut"); v.mettre(1, 6, 1, "oeil")
    # trappe vers la cave (coupe) : 10 x 8 sous la moitié ouest, coffre et étagères
    v.boite(-14, -5, -6, -1, -8, -1, "ardoise", creux=True)
    for x in range(-13, -5):
        for z in range(-7, -1):
            for y in range(-5, -1): v.pop((x, y, z), None)
    v.pop((-6, 0, -2), None); v.pop((-6, 0, -3), None)
    for y in range(-5, 1): v[(-6, y, -4)] = "bois"
    v[(-12, -5, -6)] = "caisse"; v[(-11, -5, -6)] = "laiton"
    # gravats autour
    gravats(v, 4, 22, -18, -10, 26, 3); gravats(v, -22, -16, -14, 14, 10, 4)
    v = patiner(v, sol=0, haut=7, trous=.04)
    lierre(v)
    v.mettre(-1, 1, 1, "laiton")
    return v

# ======================================================================= RELAIS
def relais():
    v = V()
    H = 34
    # mât en treillis de transmission, couronne de signal brisée
    def d(y): return 4 - 2.5 * y / H
    for y in range(0, H + 1):
        for sx in (-1, 1):
            for sz in (-1, 1): v.mettre(sx * d(y), y, sz * d(y), "cut")
    for y0 in range(0, H, 6):
        a0, a1 = d(y0), d(y0 + 6)
        for s in (-1, 1):
            v.ligne((-a0, y0, s * a0), (a1, y0 + 6, s * a1), .4, "bloc"); v.ligne((s * a0, y0, -a0), (s * a1, y0 + 6, a1), .4, "bloc")
    for a in range(0, 360, 6):
        if 40 < a < 130: continue
        v.mettre(5 * math.cos(math.radians(a)), H + 1, 5 * math.sin(math.radians(a)), "laiton")
    v[(0, H + 1, 0)] = "feu"; v[(0, H + 2, 0)] = "verre"
    # tronçon du mât tombé, couché au sol
    v.ligne((6, 1, 3), (26, 2, 14), .7, "cut"); v.ligne((6, 2, 5), (26, 3, 16), .7, "cut")
    for k in range(0, 20, 3): v.ligne((6 + k, 1, 3 + k * .55), (6 + k, 2, 5 + k * .55), .4, "bloc")
    # poste de commande : bâtiment 14 x 10 accolé, toit à pans, verrière, porte, coffre
    bx0, bx1, bz0, bz1 = -20, -6, -6, 4
    for x in range(bx0, bx1 + 1):
        for z in range(bz0, bz1 + 1):
            v[(x, 0, z)] = "cisele"
            if x in (bx0, bx1) or z in (bz0, bz1):
                for y in range(1, 8):
                    fen = 3 <= y <= 5 and (x - bx0) % 4 == 2 and z in (bz0, bz1)
                    porte = x == bx1 and abs(z + 1) <= 1 and y <= 4
                    if porte: continue
                    v[(x, y, z)] = "verre" if fen else ("cut" if (x - bx0) % 7 == 0 or y == 7 else "bloc")
            y = 8 + min(z - bz0, bz1 - z) // 2
            if not (x > -11 and _h(x, z, 2, 3) < .55): v[(x, y, z)] = "tuile"
    # pupitre de transmission, rouleaux de câble, le coffre
    v.boite(-18, -15, 1, 2, -4, -3, "laiton"); v.boite(-18, -15, 3, 4, -5, -5, "verre")
    v.cylindre('z', (-10, 3), 2.5, 1, 3, "bois"); v[(-17, 1, 2)] = "caisse"
    # pylônes qui partent vers le lointain, câbles tombés
    for (px, pz, cass) in [(-34, 18, False), (30, -22, True)]:
        h = 14 if not cass else 7
        for y in range(1, h + 1): v[(px, y, pz)] = "cut"; v[(px + 1, y, pz)] = "bloc"
        if not cass: v.ligne((px - 2, h, pz), (px + 3, h, pz), .4, "cisele")
        v.ligne((0, 20, 0), (px, h, pz), .3, "fer") if not cass else v.ligne((0, 18, 0), (px * .5, 1, pz * .5), .3, "fer")
    # dynamo d'appoint : volant et carter
    v.boite(4, 9, 1, 4, -10, -6, "fer")
    for a in range(0, 360, 5):
        v.mettre(6 + 4 * math.cos(math.radians(a)), 6 + 4 * math.sin(math.radians(a)), -11, "laiton")
    # un wagonnet de courrier renversé sur ses rails
    for x in range(-4, 22):
        if x % 2 == 0: v[(x, 0, 12)] = "bois"
        v[(x, 1, 11)] = "rail" if _h(x, 0, 0, 1) < .8 else "fer"
    v.boite(14, 18, 1, 3, 13, 16, "bloc", creux=True)
    gravats(v, -24, 24, -24, 24, 14, 6)
    v = patiner(v, sol=0, haut=12, trous=.05)
    lierre(v)
    return v

for nom, f, titre, sous in [("atelier", atelier, "Nouvel atelier effondré", "36 x 24 blocs : halle d'airain à moitié effondrée, cheminée, volant et presse morts, ouvrier-automate, cave avec coffre"),
                            ("relais", relais, "Nouveau relais brisé", "48 x 48 blocs : mât de transmission de 34 blocs, poste de commande, pylônes et câbles, wagonnet de courrier renversé")]:
    v = f()
    terrain(v, -28, 28, -26, 26, lambda x, z: 0 if (x, 0, z) not in v else 0, joueurs=[(-22, 8)],
            sol_mat=lambda x, z: "gravier" if _h(x, z, 0, 2) < .12 else "herbe")
    rendre(V({p: m for p, m in v.items() if p[1] >= 0 or True}), f"ruine_{nom}_1.png", titre, sous=sous + " (point bleu : un joueur)", lacet=(215 if nom == "atelier" else 35), tangage=24, T=7)
    # intérieur : toit, haut des murs et mur avant ôtés ; plancher ôté au-dessus de la cave
    coupe = V({p: m for p, m in v.items() if not (p[1] > 8 or (p[2] <= -10 and p[1] > 0 and abs(p[0]) < 18) or (-15 <= p[0] <= -4 and -9 <= p[2] <= 0 and p[1] >= 0 and nom == "atelier") or (p[2] <= -7 and nom == "relais" and -21 <= p[0] <= -5 and p[1] > 0))})
    rendre(coupe, f"ruine_{nom}_2.png", titre + " : l'intérieur", sous="Toit et mur avant ôtés pour voir dedans" + (" ; la cave sous le plancher" if nom == "atelier" else ""), lacet=20, tangage=38, T=7)
