# Maquettes de la refonte des avant-postes (3 déc. 2026) : gare hors les murs, place, dortoir, marché.
# Ossature en airain patiné, murs et sols du climat (ici tempéré : tuf), toits d'ardoise du mod, sapin.
import sys, os, math
ICI = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(ICI, '../lot29')); sys.path.insert(0, os.path.join(ICI, '../lot28'))
os.chdir(os.path.join(ICI, '../lot29'))
import commun
from commun import V, PAL, patiner, rendre, terrain, _h
commun.S = sys.argv[1] if len(sys.argv) > 1 else commun.S
PAL.update({"tuf": (98, 102, 92), "tuf2": (120, 124, 115), "ardoise": (66, 70, 82), "sapin": (115, 85, 52), "sapin2": (90, 66, 40),
            "gravier": (125, 118, 112), "voie": (150, 140, 120), "traverse": (80, 60, 40), "valise": (120, 72, 40), "valise2": (50, 45, 45),
            "banc": (150, 110, 60), "horloge": (230, 190, 90), "lampadaire": (60, 60, 66), "affiche": (232, 226, 205), "lit": (170, 40, 36),
            "drap": (230, 230, 225), "rayure": (230, 190, 40), "tapis": (130, 40, 40), "caisse": (150, 110, 65), "tonneau": (120, 85, 50),
            "coffre": (230, 175, 40), "machine": (205, 160, 60), "eau": (60, 100, 190), "lanterne": (240, 200, 90), "etendard": (150, 30, 30),
            "pavé": (130, 130, 128), "pavé2": (112, 112, 110), "toile": (196, 178, 140)})

def pilastres(v, x0, x1, z0, z1, y0, y1, pas, mur="tuf"):
    """Murs du climat entre des pilastres d'airain taillé ; chaînage d'airain en haut."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if not (x in (x0, x1) or z in (z0, z1)): continue
            for y in range(y0, y1 + 1):
                pil = (x in (x0, x1) and z in (z0, z1)) or (z in (z0, z1) and (x - x0) % pas == 0) or (x in (x0, x1) and (z - z0) % pas == 0)
                v[(x, y, z)] = "cut" if pil or y == y1 else ("cisele" if y == y0 else mur)

def toit(v, x0, x1, z0, z1, y0, mat="ardoise"):
    """Toit à deux pans le long de x (faîtage au milieu en z), avec débord."""
    zc = (z0 + z1) / 2
    for x in range(x0 - 1, x1 + 2):
        for z in range(z0 - 1, z1 + 2):
            k = (z1 + 1 - z0) / 2 + 1 - abs(z - zc)
            v[(x, y0 + int(k * .7), z)] = mat
    for x in (x0 - 1, x1 + 1):           # pignons fermés
        for z in range(z0, z1 + 1):
            k = (z1 + 1 - z0) / 2 + 1 - abs(z - zc)
            for y in range(y0, y0 + int(k * .7)): v.setdefault((x + (1 if x < x0 else -1), y, z), "tuf")

def ouvrir(v, pts):
    for p in pts: v.pop(p, None)

# ================================================================= LA GARE (hors les murs, devant la porte nord)
def gare():
    v = V()
    L = 46
    # la voie : ballast, traverses, rails (des vraies voies de Create, que les joueurs peuvent prolonger)
    for x in range(L):
        for z in range(0, 5): v[(x, 0, z)] = "gravier"
        if x % 2 == 0:
            for z in (1, 2, 3): v[(x, 1, z)] = "traverse"
        v[(x, 1, 1)] = "voie"; v[(x, 1, 3)] = "voie"
    # le wagon resté à quai : caisse de sapin sur châssis d'airain, porte ouverte, des valises dedans
    for x in range(29, 39):
        for z in range(0, 5):
            v[(x, 2, z)] = "bloc"
            if x in (29, 38) or z in (0, 4):
                for y in range(3, 7): v[(x, y, z)] = "cut" if x in (29, 38) and z in (0, 4) else "sapin2"
            v[(x, 7, z)] = "ardoise" if z in (1, 2, 3) else "bloc"
    ouvrir(v, [(x, y, 4) for x in range(32, 36) for y in range(3, 6)])
    for (x, z) in ((31, 2), (32, 1), (36, 2)): v[(x, 3, z)] = "valise"
    v[(31, 4, 2)] = "valise2"
    # le quai : bordure d'airain ciselé, bande jaune, dallage du climat
    for x in range(1, L - 1):
        for z in range(5, 11):
            v[(x, 0, z)] = "tuf"; v[(x, 1, z)] = "cisele" if z == 5 else ("rayure" if z == 6 else "tuf2")
    # la marquise : poteaux d'airain, verrière sur fermes d'airain
    for x in range(4, L - 3, 6):
        for y in range(2, 8): v[(x, y, 10)] = "cut"
        v.ligne((x, 7, 10), (x, 8, 5), .4, "bloc")
    for x in range(3, L - 3):
        for z in range(5, 11):
            v[(x, 8 + (1 if z >= 8 else 0), z)] = "verre" if (x % 6 and z not in (5, 10)) else "bloc"
    # le bâtiment voyageurs : salle des pas perdus, guichet, bancs ; grande arche vers le quai
    X0, X1, Z0, Z1 = 12, 34, 11, 20
    for x in range(X0, X1 + 1):
        for z in range(Z0, Z1 + 1): v[(x, 1, z)] = "tuf2" if (x + z) % 2 else "tuf"
    pilastres(v, X0, X1, Z0, Z1, 2, 9, 5)
    ouvrir(v, [(x, y, Z0) for x in range(21, 26) for y in range(2, 8)])                  # grande arche
    ouvrir(v, [(x, y, Z0) for x in (15, 16, 30, 31) for y in range(2, 6)])
    for x in (21, 25): v[(x, 7, Z0)] = "cisele"
    for x in range(22, 25): v[(x, 8, Z0)] = "cisele"
    for x in range(X0 + 1, X1):
        for y in (4, 5, 6):
            if (x - X0) % 5 in (2, 3) and x not in range(20, 27): v[(x, y, Z1)] = "verre"
    ouvrir(v, [(x, y, Z1) for x in (22, 23, 24) for y in range(2, 5)])                     # porte vers l'avant-poste
    toit(v, X0, X1, Z0, Z1, 10)
    for x in (16, 23, 30):                                                                  # lanterneaux de la verrière
        for z in range(13, 19): v[(x, 14, z)] = "verre"
    # l'horloge de gare sous la marquise, arrêtée à l'heure du départ
    v[(23, 7, 9)] = "bloc"; v[(23, 6, 9)] = "horloge"
    # dedans : guichet, bancs, l'ordre de Transfert affiché, valises abandonnées
    for x in range(13, 19): v[(x, 2, 19)] = "sapin"; v[(x, 3, 19)] = "verre" if x % 2 else "bloc"
    for x in range(26, 33, 3):
        for z in (14, 17): v[(x, 2, z)] = "banc"; v[(x + 1, 2, z)] = "banc"
    v[(20, 4, 20 - 1)] = "affiche"; v[(26, 4, 19)] = "affiche"; v[(10, 3, 10)] = "affiche"
    # sur le quai : bancs, lampadaires éteints, piles de valises que personne n'est venu reprendre
    for x in (6, 18, 30, 40): v[(x, 2, 9)] = "banc"; v[(x + 1, 2, 9)] = "banc"
    for x in (2, L - 3):
        for y in range(2, 7): v[(x, y, 9)] = "lampadaire"
        v[(x, 7, 9)] = "lanterne"
    for k, (x, z, h) in enumerate([(8, 7, 2), (9, 7, 1), (10, 8, 1), (14, 7, 3), (15, 7, 2), (15, 8, 1), (21, 8, 2), (22, 7, 1),
                                   (26, 7, 2), (27, 7, 1), (36, 8, 2), (37, 8, 1), (42, 7, 1)]):
        for y in range(2, 2 + h): v[(x, y, z)] = "valise" if (x + y + k) % 3 else "valise2"
    v.boite(18, 20, 2, 2, 6, 7, "fer"); v[(18, 3, 6)] = "valise"; v[(19, 3, 7)] = "valise2"      # chariot à bagages
    # le chemin pavé vers la porte de l'avant-poste
    for z in range(21, 28):
        for x in range(21, 26): v[(x, 0, z)] = "pavé" if (x + z) % 3 else "pavé2"
    return v

# ================================================================= LA PLACE (fontaine à vapeur à sec, ordre de départ)
def place():
    v = V()
    for x in range(-9, 10):
        for z in range(-9, 10):
            if math.hypot(x, z) < 9.6: v[(x, 0, z)] = "pavé" if (x * 3 + z) % 4 else "pavé2"
    # bassin à sec, chaudière au centre, quatre vasques d'airain
    for a in range(0, 360, 6):
        for r in (4.5, 5.2): v.mettre(r * math.cos(math.radians(a)), 1, r * math.sin(math.radians(a)), "cisele")
    v.cylindre('y', (0, 0), 1.6, 1, 6, "fer"); v.cylindre('y', (0, 0), 2.2, 3, 3, "cisele"); v.cylindre('y', (0, 0), 2.6, 6, 6, "cisele")
    for y in range(7, 11): v[(0, y, 0)] = "laiton"
    v.ellipsoide((0, 11, 0), 2, 1, 2, "cisele")
    for (dx, dz) in ((3, 0), (-3, 0), (0, 3), (0, -3)):
        v.ligne((0, 8, 0), (dx, 5, dz), .4, "laiton")
    # le mât de l'étendard de fondation, le panneau d'affichage avec l'ordre général du jour 412
    for y in range(1, 12): v[(7, y, -5)] = "cut"
    for y in range(6, 11): v[(8, y, -5)] = "etendard"
    v.boite(-8, -5, 1, 1, 6, 6, "cisele")
    for x in range(-8, -4): v[(x, 2, 6)] = "cut"; v[(x, 3, 6)] = "affiche"; v[(x, 4, 6)] = "affiche"; v[(x, 5, 6)] = "ardoise"
    v[(-6, 3, 6)] = "affiche"
    # bancs et lampadaires éteints autour
    for (x, z) in ((6, 6), (-7, -6), (6, -7)):
        v[(x, 1, z)] = "banc"; v[(x + 1, 1, z)] = "banc"
    for (x, z) in ((8, 8), (-8, -8), (8, -8), (-8, 8)):
        for y in range(1, 6): v[(x, y, z)] = "lampadaire"
        v[(x, 6, z)] = "lanterne"
    # une valise oubliée, un manteau sur un banc
    v[(-2, 1, 7)] = "valise"; v[(6, 2, 6)] = "toile"
    return v

# ================================================================= LE DORTOIR (deux niveaux, lits faits, effets personnels)
def dortoir():
    v = V()
    X0, X1, Z0, Z1 = 0, 14, 0, 10
    for x in range(X0, X1 + 1):
        for z in range(Z0, Z1 + 1): v[(x, 0, z)] = "tuf2"
    pilastres(v, X0, X1, Z0, Z1, 1, 5, 7)
    pilastres(v, X0, X1, Z0, Z1, 6, 10, 7)
    for x in range(X0 + 1, X1):
        for z in range(Z0 + 1, Z1): v[(x, 5, z)] = "sapin"                                    # plancher de l'étage
    for x in range(X0 + 1, X1, 3):
        for y in (2, 3, 7, 8):
            if x not in (7,): v[(x, y, Z0)] = "verre"; v[(x, y, Z1)] = "verre"
    ouvrir(v, [(7, y, Z1) for y in (1, 2, 3)])
    toit(v, X0, X1, Z0, Z1, 11)
    for x in (3, 11):
        for y in range(11, 16): v[(x, y, 2)] = "tuf"                                              # cheminée
    # les lits, faits : couvertures tirées, une malle au pied de chacun
    for x in range(2, 13, 3):
        for (z, dz) in ((1, 1), (9, -1)):
            v[(x, 1, z)] = "lit"; v[(x, 1, z + dz)] = "drap"; v[(x, 1, z + 2 * dz)] = "caisse"
    v.boite(5, 9, 1, 1, 5, 5, "sapin"); v[(6, 2, 5)] = "lanterne"                                 # table commune
    v[(1, 1, 4)] = "toile"; v[(1, 2, 4)] = "toile"                                                # manteaux aux patères
    v[(13, 1, 5)] = "coffre"
    for x in range(2, 13, 3):                                                                    # étage : mêmes rangées
        v[(x, 6, 1)] = "lit"; v[(x, 6, 2)] = "drap"; v[(x, 6, 9)] = "lit"; v[(x, 6, 8)] = "drap"
    return v

# ================================================================= LE MARCHÉ (halle couverte, comptoirs sur trois côtés)
def marche():
    v = V()
    N = 14
    for x in range(N + 1):
        for z in range(N + 1): v[(x, 0, z)] = "pavé" if (x + z) % 2 else "tuf2"
    for x in range(0, N + 1, 7):
        for z in range(0, N + 1, 7):
            for y in range(1, 8): v[(x, y, z)] = "cut"
            v[(x, 1, z)] = "cisele"
    for x in range(N + 1):
        for z in (0, N): v[(x, 8, z)] = "bloc"
    for z in range(N + 1):
        for x in (0, N): v[(x, 8, z)] = "bloc"
    for x in range(-1, N + 2):                                       # verrière à deux pans sur fermes d'airain
        for z in range(-1, N + 2):
            k = 8 - abs(z - 7)
            v[(x, 9 + int(k * .6), z)] = "verre" if 0 < x < N and x % 7 and 0 < z < N else "ardoise"
    for x in (0, 7, 14): v.ligne((x, 9, 0), (x, 13, 7), .4, "bloc"); v.ligne((x, 13, 7), (x, 9, 14), .4, "bloc")
    # les machines de distribution (pièces existantes) sur trois côtés
    for (x0, z0, dx, dz) in ((2, -1, 1, 0), (-1, 4, 0, 1), (N + 1, 4, 0, 1)):
        for k in range(7):
            x, z = x0 + dx * k, z0 + dz * k
            for y in range(1, 5): v[(x, y, z)] = "machine" if y in (2, 3) and k % 2 else "laiton"
    # étals, balance, tableau des prix émaillé, caisses
    for z in (5, 9):
        v.boite(4, 10, 1, 1, z, z, "sapin")
    for x in (5, 7, 9): v[(x, 2, 5)] = "caisse"; v[(x, 2, 9)] = "tonneau"
    v[(7, 1, 12)] = "fer"; v[(7, 2, 12)] = "laiton"
    v.boite(5, 9, 3, 5, N, N, "affiche")
    return v

S = commun.S
for nom, f, titre, sous, l, T, joueur in (
        ("ap_gare", gare, "Avant-poste : la gare, hors les murs", "46 x 28 blocs : voie de Create à prolonger, quai, marquise, horloge arrêtée, wagon resté à quai, valises", 160, 13, (6, 12)),
        ("ap_place", place, "Avant-poste : la place", "Fontaine à vapeur à sec, mât de l'étendard, panneau avec l'ordre général du jour 412, bancs, lampadaires éteints, une valise oubliée", 215, 12, (-4, -4)),
        ("ap_dortoir", dortoir, "Avant-poste : le dortoir", "15 x 11 blocs, deux niveaux : lits faits, malles au pied des lits, manteaux aux patères, table commune, coffre", 210, 12, (7, 13)),
        ("ap_marche", marche, "Avant-poste : le marché couvert", "Halle à verrière sur fermes d'airain ; les machines de distribution actuelles s'y accrochent sur trois côtés ; étals, balance, tableau des prix", 210, 11, (7, 18))):
    v = V(patiner(f(), sol=0, haut=9, trous=0))
    xs = [p[0] for p in v]; zs = [p[2] for p in v]
    terrain(v, min(xs) - 3, max(xs) + 3, min(zs) - 3, max(zs) + 3, lambda x, z: 0, joueurs=[joueur])
    rendre(v, nom + ".png", titre, sous=sous + " (point bleu : un joueur)", lacet=l, tangage=26, T=T)
    if nom in ("ap_gare", "ap_dortoir"):
        coupe = V({p: m for p, m in v.items() if p[1] <= (6 if nom == "ap_gare" else 4) or m in ("herbe", "joueur")})
        rendre(coupe, nom + "_dedans.png", titre + " : l'intérieur", sous="Toit et haut des murs ôtés", lacet=200, tangage=50, T=T)
