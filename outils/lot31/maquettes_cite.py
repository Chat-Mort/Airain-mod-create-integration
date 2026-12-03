# Maquettes des pièces restantes de la cité (3 déc. 2026) : atelier, kiosque, château d'eau, stand de tir, grand marché, tour de guet.
# Même règle que les autres : ossature d'airain patiné, murs du climat (tuf ici), toits d'ardoise, sapin ; rien de médiéval.
# Le laboratoire et l'entrepôt sont des pièces retouchées par Liam : ils restent tels quels.
import sys, os, math
ICI = os.path.dirname(os.path.abspath(__file__))
# on reprend les aides (pilastres, toit, ouvrir, palette) des premières maquettes, sans relancer leurs rendus
_src = open(os.path.join(ICI, "maquettes_avant_poste.py"), encoding="utf-8").read().split("# ================================================================= LA GARE")[0]
exec(_src)
PAL.update({"etabli": (120, 90, 60), "outil": (150, 150, 155), "cible": (225, 215, 195), "cible2": (170, 40, 36), "sac": (175, 155, 110),
            "tole": (95, 98, 104), "jauge": (235, 225, 190), "riveté": (150, 60, 45)})

# ================================================================= L'ATELIER DE QUARTIER (toit en dents de scie, établis, presse)
def atelier():
    v = V()
    X0, X1, Z0, Z1 = 0, 10, 0, 10
    for x in range(X0, X1 + 1):
        for z in range(Z0, Z1 + 1): v[(x, 0, z)] = "tuf2" if (x + z) % 3 else "tuf"
    pilastres(v, X0, X1, Z0, Z1, 1, 5, 5)
    ouvrir(v, [(x, y, Z0) for x in (4, 5, 6) for y in (1, 2, 3)])                     # grande porte côté rue
    for x in (2, 8):
        for y in (2, 3): v[(x, y, Z0)] = "verre"
    # toit en dents de scie : trois sheds, versant vitré au nord (lumière égale pour l'établi)
    for k, z0 in enumerate((0, 4, 8)):
        for x in range(X0, X1 + 1):
            for dz in range(4 if k < 2 else 3):
                z = z0 + dz
                if z > Z1: continue
                h = 6 + dz
                v[(x, h, z)] = "ardoise" if 0 < x < X1 else "cut"
            v[(x, 6, z0)] = "bloc"
            for y in range(6, 10 if k < 2 else 9): v[(x, y, z0)] = "verre" if 0 < x < X1 else "cut"
    # cheminée de forge
    for y in range(1, 12): v[(9, y, 9)] = "tuf" if y < 10 else "bloc"
    v[(8, 1, 9)] = "charbon"; v[(8, 2, 9)] = "feu"
    # établis d'airain, panneaux à outils au mur, presse, tour, pièces en cours
    for x in (2, 3, 4): v[(x, 1, 9)] = "etabli"; v[(x, 2, 10)] = "outil"
    v[(1, 1, 5)] = "fer"; v[(1, 2, 5)] = "laiton"; v[(1, 3, 5)] = "fer"                    # presse
    v[(1, 1, 7)] = "fer"; v[(2, 1, 7)] = "laiton"                                            # tour
    v[(3, 2, 9)] = "laiton"; v[(6, 1, 5)] = "caisse"; v[(7, 1, 5)] = "caisse"; v[(6, 2, 5)] = "caisse"
    v[(9, 1, 2)] = "coffre"; v[(5, 1, 2)] = "tonneau"
    return v

# ================================================================= LE KIOSQUE (colonne d'affichage couverte, lanterne)
def kiosque():
    v = V()
    for x in range(5):
        for z in range(5): v[(x, 0, z)] = "pavé" if (x + z) % 2 else "pavé2"
    v.cylindre('y', (2, 2), 1.3, 1, 4, "affiche")
    v.cylindre('y', (2, 2), 1.6, 1, 1, "cisele")
    v.cylindre('y', (2, 2), 2.4, 5, 5, "ardoise")
    v.cylindre('y', (2, 2), 1.6, 6, 6, "ardoise"); v[(2, 7, 2)] = "bloc"; v[(2, 8, 2)] = "laiton"
    for (x, z) in ((0, 0), (4, 0), (0, 4), (4, 4)):
        for y in range(1, 5): v[(x, y, z)] = "cut"
    v[(2, 4, 0)] = "lanterne"
    return v

# ================================================================= LE CHÂTEAU D'EAU (cuve rivetée sur treillis, jauge, échelle)
def chateau_eau():
    v = V()
    for (x, z) in ((0, 0), (4, 0), (0, 4), (4, 4)):
        for y in range(0, 8): v[(x, y, z)] = "cut"
    for y in (2, 5):                                                                         # croisillons du treillis
        for k in range(5):
            v[(k, y, 0)] = "fer"; v[(k, y, 4)] = "fer"; v[(0, y, k)] = "fer"; v[(4, y, k)] = "fer"
    v.cylindre('y', (2, 2), 2.6, 8, 12, "riveté", r_in=1.6)
    v.cylindre('y', (2, 2), 2.6, 8, 8, "cisele")
    v.cylindre('y', (2, 2), 2.8, 13, 13, "ardoise"); v.cylindre('y', (2, 2), 1.6, 14, 14, "ardoise"); v[(2, 15, 2)] = "bloc"
    for y in range(9, 13): v[(5, y, 2)] = "jauge" if y in (10, 11) else "verre"              # jauge de niveau
    for y in range(0, 13): v[(2, y, -1)] = "fer"                                             # échelle
    for y in range(0, 8): v[(2, y, 2)] = "laiton"                                           # descente d'eau
    v[(2, 0, 3)] = "tonneau"
    return v

# ================================================================= LE STAND DE TIR (cabines, cibles, sacs de sable, tableau des scores)
def stand_tir():
    v = V()
    X0, X1, Z0, Z1 = 0, 8, 0, 16
    for x in range(X0, X1 + 1):
        for z in range(Z0, Z1 + 1): v[(x, 0, z)] = "tuf2" if z < 5 else "gravier"
    pilastres(v, X0, X1, Z0, Z1, 1, 4, 4)
    ouvrir(v, [(4, y, Z0) for y in (1, 2, 3)])
    for z in range(5, Z1): ouvrir(v, [(X0, 3, z), (X1, 3, z)])                             # claire-voie le long du pas de tir
    # couvert sur les cabines, ciel ouvert au-dessus du champ
    for x in range(X0, X1 + 1):
        for z in range(Z0, 6): v[(x, 5, z)] = "ardoise"
    # trois cabines séparées par des cloisons d'airain, comptoir, râtelier
    for x in (3, 6):
        for z in (2, 3, 4):
            for y in (1, 2): v[(x, y, z)] = "cut"
    for x in range(1, 8): v[(x, 1, 5)] = "sapin"
    for x in (1, 7): v[(x, 1, 1)] = "fer"; v[(x, 2, 1)] = "outil"
    # cibles au fond, sacs de sable, butte
    for x in (2, 4, 6):
        v[(x, 1, 15)] = "sapin"; v[(x, 2, 15)] = "cible"; v[(x, 3, 15)] = "cible2"
    for x in range(1, 8):
        v[(x, 1, 16 - 0)] = "sac"; v[(x, 2, 16)] = "sac"
    for x in (1, 7): v[(x, 1, 10)] = "sac"
    v.boite(3, 5, 3, 4, 0, 0, "affiche")                                                      # tableau des scores
    return v

# ================================================================= LE GRAND MARCHÉ (halle à verrière, lanternon, six machines)
def grand_marche():
    v = V()
    N = 14
    for x in range(N + 1):
        for z in range(N + 1): v[(x, 0, z)] = "pavé" if (x * 2 + z) % 3 else "tuf2"
    for x in (0, 7, 14):
        for z in (0, 7, 14):
            for y in range(1, 8): v[(x, y, z)] = "cut"
            v[(x, 1, z)] = "cisele"
    for x in range(N + 1):
        for z in (0, N): v[(x, 8, z)] = "bloc"
    for z in range(N + 1):
        for x in (0, N): v[(x, 8, z)] = "bloc"
    # verrière en pavillon (quatre pans) et lanternon central avec son horloge arrêtée
    for x in range(-1, N + 2):
        for z in range(-1, N + 2):
            k = 8 - max(abs(x - 7), abs(z - 7))
            if k < 0: continue
            bord = x in (-1, N + 1) or z in (-1, N + 1) or max(abs(x - 7), abs(z - 7)) in (7,)
            v[(x, 9 + int(k * .55), z)] = "ardoise" if bord else ("verre" if (x + z) % 7 else "bloc")
    for x in range(5, 10):
        for z in range(5, 10):
            if x in (5, 9) or z in (5, 9):
                for y in range(13, 16): v[(x, y, z)] = "cut" if (x in (5, 9) and z in (5, 9)) else "verre"
            v[(x, 16, z)] = "ardoise"
    v[(7, 17, 7)] = "laiton"; v[(7, 14, 4)] = "bloc"; v[(7, 13, 4)] = "horloge"
    # les six machines (pièces existantes) : deux par côté, à l'ouest, à l'est et au sud
    for (x, z) in ((-1, 3), (-1, 11), (N + 1, 3), (N + 1, 11), (3, N + 1), (11, N + 1)):
        for y in range(1, 5): v[(x, y, z)] = "machine" if y in (2, 3) else "laiton"
    # étals en croix, balance publique au centre, tableau des prix
    for z in (4, 10):
        v.boite(3, 5, 1, 1, z, z, "sapin"); v.boite(9, 11, 1, 1, z, z, "sapin")
    for (x, z) in ((3, 4), (5, 4), (9, 10), (11, 10)): v[(x, 2, z)] = "caisse"
    for (x, z) in ((4, 10), (10, 4)): v[(x, 2, z)] = "tonneau"
    v[(7, 1, 7)] = "fer"; v[(7, 2, 7)] = "laiton"; v[(7, 3, 7)] = "laiton"
    v.boite(5, 9, 3, 5, 0, 0, "affiche")
    return v

# ================================================================= LA TOUR DE GUET (pylône d'airain sur la muraille, projecteur éteint)
def tour():
    v = V()
    for (x, z) in ((0, 0), (4, 0), (0, 4), (4, 4)):
        for y in range(0, 12): v[(x, y, z)] = "cut"
    for y in (3, 7):
        for k in range(5): v[(k, y, 0)] = "fer"; v[(k, y, 4)] = "fer"; v[(0, y, k)] = "fer"; v[(4, y, k)] = "fer"
    for y in range(0, 12): v[(2, y, 4)] = "fer"                                             # échelle
    for x in range(-1, 6):
        for z in range(-1, 6): v[(x, 12, z)] = "tole" if 0 <= x <= 4 and 0 <= z <= 4 else "bloc"
    for x in range(-1, 6):
        for z in (-1, 5): v[(x, 13, z)] = "fer"
    for z in range(-1, 6):
        for x in (-1, 5): v[(x, 13, z)] = "fer"
    v.cylindre('y', (2, 2), 1.2, 13, 14, "laiton"); v[(2, 15, 2)] = "ardoise"; v[(2, 14, 1)] = "verre"   # projecteur
    v[(0, 13, 4)] = "sac"; v[(4, 13, 0)] = "caisse"
    return v

S = commun.S
for nom, f, titre, sous, l, T, joueur in (
        ("cite_atelier", atelier, "Cité : l'atelier de quartier", "11 x 11 blocs : toit en dents de scie vitré au nord, forge et sa cheminée, établis d'airain, panneaux à outils, presse, tour, pièces laissées en cours", 210, 24, (5, -3)),
        ("cite_kiosque", kiosque, "Cité : le kiosque", "5 x 5 blocs : colonne d'affichage couverte d'ordres et d'avis (« Tous au Cœur »), lanterne, poteaux d'airain", 215, 34, (-1, -1)),
        ("cite_chateau_eau", chateau_eau, "Cité : le château d'eau", "Cuve d'airain rivetée sur treillis, jauge de niveau vitrée, échelle, descente d'eau ; encore à moitié pleine", 215, 24, (6, -1)),
        ("cite_stand_tir", stand_tir, "Cité : le stand de tir", "9 x 17 blocs : trois cabines sous auvent, comptoir, râteliers, cibles au fond devant des sacs de sable, tableau des scores", 215, 20, (4, -3)),
        ("cite_grand_marche", grand_marche, "Cité : le grand marché", "15 x 15 blocs : verrière en pavillon, lanternon et son horloge arrêtée, étals, balance publique ; six machines de distribution sur trois côtés", 210, 18, (7, -3)),
        ("cite_tour", tour, "Cité : la tour de guet", "Pylône d'airain à treillis adossé à la muraille, plate-forme de tôle, garde-corps, projecteur éteint, sacs de sable", 215, 24, (6, 6))):
    v = V(patiner(f(), sol=0, haut=9, trous=0))
    xs = [p[0] for p in v]; zs = [p[2] for p in v]
    terrain(v, min(xs) - 3, max(xs) + 3, min(zs) - 3, max(zs) + 3, lambda x, z: 0, joueurs=[joueur])
    rendre(v, nom + ".png", titre, sous=sous + " (point bleu : un joueur)", lacet=l, tangage=26, T=T)
    if nom in ("cite_atelier", "cite_stand_tir", "cite_grand_marche"):
        coupe = V({p: m for p, m in v.items() if p[1] <= 4 or m in ("herbe", "joueur")})
        rendre(coupe, nom + "_dedans.png", titre + " : l'intérieur", sous="Toit et haut des murs ôtés", lacet=200, tangage=50, T=T)
