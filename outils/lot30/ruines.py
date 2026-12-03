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

# ======================================================================= RELAIS (relais de transfert n°9 : la ligne a rompu en charge, l'Écho s'est échappé)
PAL.update({"cristal": (170, 110, 220), "calcite": (222, 222, 216), "ame": (80, 62, 50), "pupitre": (150, 108, 64), "isolant": (225, 225, 200)})
def relais():
    v = V()
    H = 30
    # pylône de transfert en treillis, deux consoles à isolateurs
    def d(y): return 4 - 2.2 * y / H
    for y in range(0, H + 1):
        for sx in (-1, 1):
            for sz in (-1, 1): v.mettre(sx * d(y), y, sz * d(y), "cut")
    for y0 in range(0, H, 6):
        a0, a1 = d(y0), d(y0 + 6)
        for s in (-1, 1):
            v.ligne((-a0, y0, s * a0), (a1, y0 + 6, s * a1), .4, "bloc"); v.ligne((s * a0, y0, -a0), (s * a1, y0 + 6, a1), .4, "bloc")
    for yc, L in ((H - 8, 9), (H, 6)):
        v.ligne((-L, yc, 0), (L, yc, 0), .5, "cisele")
        for x in (-L, L):
            for k in range(1, 4): v[(x, yc - k, 0)] = "isolant"
    # la bobine de transfert au pied du pylône : cylindre de laiton cerclé, éventré d'un côté
    v.cylindre('y', (0, 0), 3, 1, 7, "laiton", r_in=1.5)
    for y in (2, 5): v.cylindre('y', (0, 0), 3.6, y, y, "cisele")
    for y in range(3, 7):
        for x in (2, 3): v.pop((x, y, 0), None); v.pop((x, y, 1), None)
    # la ligne : côté ouest encore tendue vers un pylône debout, côté est rompue, câbles retombés au sol
    v.ligne((-9, H - 11, 0), (-40, 10, 4), .3, "fer")
    for y in range(1, 13): v[(-40, y, 4)] = "cut"; v[(-41, y, 4)] = "bloc"
    v.ligne((-43, 12, 4), (-38, 12, 4), .4, "cisele")
    v.ligne((9, H - 11, 0), (16, 1, 3), .3, "fer"); v.ligne((16, 1, 3), (30, 1, -2), .3, "fer")
    v.ligne((6, H - 3, 0), (12, 1, -6), .3, "fer")
    for y in range(1, 6): v[(34, y, -6)] = "cut"
    v.ligne((34, 6, -6), (38, 1, -12), .6, "bloc")
    # l'Écho : sol froid (calcite, sol des âmes) autour de la rupture, cristaux qui poussent sur le métal
    for (x, y, z), m in list(v.items()):
        if ":" not in m and m not in ("laiton", "fer"): continue
        if _h(x, y, z, 21) < .10 and math.hypot(x - 8, z) < 22:
            for dx, dy, dz in ((0, 1, 0), (1, 0, 0), (0, 0, 1), (-1, 0, 0)):
                if (x + dx, y + dy, z + dz) not in v: v[(x + dx, y + dy, z + dz)] = "cristal"; break
    for k in range(9):
        cx, cz = 8 + 16 * (_h(k, 1, 7, 2) - .5) * 2, 16 * (_h(k, 2, 7, 2) - .5) * 2
        for y in range(1, 2 + int(_h(k, 3, 7, 2) * 4)): v.mettre(cx, y, cz, "cristal")
    # poste de contrôle : pupitre avec le rapport d'incident, coffre, armoire de relais éteinte
    bx0, bx1, bz0, bz1 = -20, -9, -14, -5
    for x in range(bx0, bx1 + 1):
        for z in range(bz0, bz1 + 1):
            v[(x, 0, z)] = "cisele"
            if x in (bx0, bx1) or z in (bz0, bz1):
                for y in range(1, 7):
                    fen = 3 <= y <= 4 and (x - bx0) % 3 == 1 and z in (bz0, bz1)
                    porte = z == bz1 and abs(x + 14) <= 1 and y <= 3
                    if porte: continue
                    v[(x, y, z)] = "verre" if fen else ("cut" if x in (bx0, bx1) and z in (bz0, bz1) or y == 6 else "bloc")
            y = 7 + min(x - bx0, bx1 - x) // 3
            if _h(x, z, 2, 3) < .8: v[(x, y, z)] = "tuile"
    v[(-17, 1, -11)] = "pupitre"; v[(-15, 1, -12)] = "caisse"
    v.boite(-19, -19, 1, 4, -13, -8, "laiton")
    v = patiner(v, sol=0, haut=12, trous=.05)
    sol = {}
    for x in range(-14, 30):
        for z in range(-20, 20):
            dd = math.hypot(x - 8, z)
            if dd < 18 + 4 * _h(x, z, 0, 6): sol[(x, z)] = "ame" if _h(x, z, 3, 2) < .3 else "calcite"
    lierre(v)
    return v, sol

# ======================================================================= RÉSERVOIR (château d'eau de la voie ferrée)
PAL.update({"tuf": (110, 112, 104), "cuivre": (75, 150, 125), "sapin": (115, 85, 52), "boue": (70, 58, 48), "huile": (30, 28, 32)})
def reservoir():
    v = V()
    # pylône : quatre montants d'airain, croisillons, plate-forme de sapin, échelle
    for sx in (-3, 3):
        for sz in (-3, 3):
            for y in range(1, 15): v[(sx, y, sz)] = "cut"
            v.boite(sx - 1, sx + 1, 0, 1, sz - 1, sz + 1, "tuf")
    for y0 in (1, 8):
        for s in (-3, 3):
            v.ligne((-3, y0, s), (3, y0 + 6, s), .4, "bloc"); v.ligne((s, y0, -3), (s, y0 + 6, 3), .4, "bloc")
    v.boite(-4, 4, 15, 15, -4, 4, "sapin")
    for z in range(-4, 5): v[(-4, 16, z)] = "cisele" if z % 2 == 0 else "sapin"
    for y in range(1, 15): v[(4, y, 0)] = "sapin"
    # la manche à eau qui pend encore, et les colliers de la cuve restés en haut
    v.ligne((0, 15, -4), (0, 9, -8), .5, "laiton")
    for a in range(0, 360, 10): v.mettre(4.5 * math.cos(math.radians(a)), 16, 4.5 * math.sin(math.radians(a)), "cisele") if a < 200 else None
    # la cuve tombée : cylindre de cuivre oxydé couché de travers, cerclé d'airain, éventrée
    cuve = V()
    cuve.cylindre('x', (0, 0), 4.5, -6, 6, "cuivre", r_in=3.4)
    for x in (-5, 0, 5): cuve.cylindre('x', (0, 0), 5, x, x, "cisele", r_in=4.4)
    for (x, y, z) in list(cuve):
        if x > 1 and y > 0 and z > -1 and _h(x, y, z, 4) < .7: del cuve[(x, y, z)]
    poser_tourne(v, cuve, (11, 5, 6), tangage=math.radians(8), lacet=math.radians(70))
    # flaque de boue là où l'eau a coulé, voie ferrée envahie d'herbe et quai de tuf
    for x in range(-2, 16):
        for z in range(10, 18):
            if math.hypot(x - 7, (z - 13) * 1.3) < 6 + 2 * _h(x, z, 0, 3): v[(x, 0, z)] = "boue"
    for x in range(-12, 18):
        if _h(x, 0, 3, 5) < .85:
            if x % 2 == 0:
                for z in range(-11, -6): v[(x, 0, z)] = "sapin"
            v[(x, 1, -10)] = "rail"; v[(x, 1, -7)] = "rail"
    v.boite(-12, 6, 0, 1, -16, -13, "tuf")
    v.boite(-12, 6, 2, 2, -16, -16, "cuivre")
    v[(-8, 2, -14)] = "caisse"; v[(-7, 2, -14)] = "caisse"
    v = patiner(v, sol=0, haut=8, trous=.05)
    lierre(v, .07)
    return v

# ======================================================================= CONDUITE (vers le Cœur)
def conduite():
    v = V()
    L = 17
    # pylônes d'airain tous les 7 blocs, traverse ciselée
    for x in range(-L, L + 1, 7):
        for y in range(1, 7): v[(x, y, 0)] = "cut"
        v.boite(x, x, 7, 7, -2, 2, "cisele"); v.boite(x - 1, x + 1, 0, 0, -1, 1, "tuf")
    # la conduite de cuivre oxydé, rompue au milieu : un tronçon est tombé en biais
    for x in range(-L - 3, L + 4):
        if -3 <= x <= 5: continue
        for (dy, dz) in ((0, 0), (1, 0), (0, 1), (1, 1)): v[(x, 8 + dy, -1 + dz)] = "cuivre"
        if x % 7 == 3: v.boite(x, x, 7, 10, -2, 1, "cisele")
    v.ligne((5, 8, 0), (-2, 1, 3), .9, "cuivre")
    # vanne (volant de laiton) et manomètre figés près de la rupture
    for a in range(0, 360, 30): v.mettre(-5, 11 + 1.6 * math.sin(math.radians(a)), 1.6 * math.cos(math.radians(a)), "laiton")
    v[(-5, 10, 0)] = "fer"; v[(7, 10, -1)] = "verre"; v[(7, 10, 0)] = "laiton"
    # flaque d'huile séchée sous la rupture, et le feu de camp d'un voyageur à l'abri d'un tronçon
    for x in range(-4, 7):
        for z in range(-3, 5):
            if math.hypot(x - 1, z) < 3.5 + _h(x, z, 0, 2): v[(x, 0, z)] = "huile"
    v[(12, 1, 3)] = "feu"; v[(11, 1, 4)] = "sapin"; v[(13, 1, 4)] = "sapin"
    v = patiner(v, sol=0, haut=6, trous=.03)
    lierre(v, .08)
    return v

for nom, f, titre, sous in [("reservoir", reservoir, "Nouveau réservoir tombé (château d'eau de la voie ferrée)", "20 x 34 blocs : pylône d'airain et plate-forme de sapin, cuve de cuivre tombée et éventrée, flaque de boue, voie envahie d'herbe, quai de tuf"),
                            ("conduite", conduite, "Nouvelle conduite rompue (vers le Cœur)", "40 x 9 blocs : pylônes d'airain, conduite de cuivre rompue, tronçon tombé, vanne et manomètre figés, flaque d'huile, feu de camp d'un voyageur"),
                            ("atelier", atelier, "Nouvel atelier effondré", "36 x 24 blocs : halle d'airain à moitié effondrée, cheminée, volant et presse morts, ouvrier-automate, cave avec coffre"),
                            ("relais", relais, "Nouveau relais brisé (relais de transfert n°9)", "Pylône de transfert de 30 blocs, bobine éventrée, ligne rompue retombée au sol, cristaux de l'Écho sur le métal et sol froid ; poste de contrôle avec le pupitre « Incident »")]:
    r = f(); v, solm = (r if isinstance(r, tuple) else (r, {}))
    pt = nom in ("reservoir", "conduite")
    terrain(v, *((-24, 24, -20, 20) if pt else (-44, 40, -26, 26)), lambda x, z: 0, joueurs=[(-10, 6) if pt else (-22, 8)],
            sol_mat=lambda x, z: solm.get((x, z)) or ("gravier" if _h(x, z, 0, 2) < .12 else "herbe"))
    rendre(V({p: m for p, m in v.items() if p[1] >= 0 or True}), f"ruine_{nom}_1.png", titre, sous=sous + " (point bleu : un joueur)", lacet=(215 if nom == "atelier" else -40 if nom == "reservoir" else 35), tangage=24, T=(11 if nom in ("reservoir", "conduite") else 7))
    # intérieur : toit, haut des murs et mur avant ôtés ; plancher ôté au-dessus de la cave
    if nom in ("reservoir", "conduite"): continue
    if nom == "atelier":
        coupe = V({p: m for p, m in v.items() if not (p[1] > 8 or (p[2] <= -10 and p[1] > 0 and abs(p[0]) < 18) or (-15 <= p[0] <= -4 and -9 <= p[2] <= 0 and p[1] >= 0))})
    else:   # relais : seul le toit du poste de contrôle est ôté
        coupe = V({p: m for p, m in v.items() if not (-21 <= p[0] <= -8 and -15 <= p[2] <= -4 and (p[1] >= 6 or (p[2] == -5 and p[1] > 0)))})
    rendre(coupe, f"ruine_{nom}_2.png", titre + " : l'intérieur", sous="Toit et mur avant ôtés pour voir dedans" + (" ; la cave sous le plancher" if nom == "atelier" else ""), lacet=20, tangage=38, T=7) if nom == "atelier" else rendre(V({p: m for p, m in coupe.items() if -24 <= p[0] <= -5 and -18 <= p[2] <= -2 and p[1] <= 4}), f"ruine_{nom}_2.png", "Le poste de contrôle du relais", sous="Toit ôté : le pupitre avec le rapport d'incident, le coffre, l'armoire de relais éteinte", lacet=25, tangage=55, T=14)
