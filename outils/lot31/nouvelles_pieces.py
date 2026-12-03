"""Refonte des avant-postes (3 déc. 2026, maquettes validées par Liam) : place, dortoir, marché, gare hors les murs.
Appelé par avant_poste.py AVANT les retouches de Liam, les copies « cité » et les variantes de climat (qui en héritent).
Pièces écrites en version tempérée (tuf, sapin) ; le cuivre éventuel devient de l'airain dans la passe finale (airain_sans_cuivre.py).
Mêmes accroches (blocs puzzle) que les anciennes pièces, pour que l'assemblage ne change pas."""
import json, math, random
from nbtlib import Compound, String, Double
from pieces import Piece, VOID, AIR, coffre, panneau
from style import lampadaire, tuyau, SOL, MUR_SOCLE, VAPEUR, AMPOULE_ETEINTE, TOILE, MOUSSE, FENETRE

ETAGES = ("", "exposed_", "weathered_", "oxidized_")
def airain(r, role, y, haut=8):
    """Airain patiné : le pied rougit (étage plus avancé en bas), un peu de hasard."""
    t = max(0.0, min(1.0, 1 - y / haut)) * .6 + r.random() * .55
    e = ETAGES[3 if t > .8 else 2 if t > .55 else 1 if t > .3 else 0]
    return "airain:" + e + {"bloc": "airain_block", "cut": "cut_airain", "cisele": "chiseled_airain"}[role]

ESC = "airain:slate_shingle_stairs[facing=%s,half=bottom,shape=straight,waterlogged=false]"
ARDOISE = "airain:slate_shingles"
VERRE = "create:framed_glass"
BANC = "airain:imperial_bench[facing=%s,left=false,legs=true,right=false]"
VALISES = ("create:brown_toolbox[facing=%s,waterlogged=false]", "create:black_toolbox[facing=%s,waterlogged=false]",
           "create:gray_toolbox[facing=%s,waterlogged=false]")
PLANCHE = "minecraft:spruce_planks"
TABLE = "minecraft:spruce_slab[type=top,waterlogged=false]"

def toit(pc, x0, x1, z0, z1, y0, r, trous=0.0):
    """Toit d'ardoise à deux pans le long de x (faîtage au milieu en z) : escalier puis bloc, en montant d'un tous les deux."""
    zc = (z0 + z1) / 2
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if r.random() < trous: continue
            k = int((z1 - z0) / 2 - abs(z - zc) + .5)
            y = y0 + k // 2
            if abs(z - zc) < .6 or k % 2: pc.put(x, y, z, ARDOISE)
            else: pc.put(x, y, z, ESC % ("south" if z > zc else "north"))

def pignon(pc, x, z0, z1, y0):
    zc = (z0 + z1) / 2
    for z in range(z0, z1 + 1):
        k = int((z1 - z0) / 2 - abs(z - zc) + .5)
        for y in range(y0, y0 + k // 2): pc.put(x, y, z, "minecraft:tuff_bricks")

def murs(pc, r, x0, x1, z0, z1, y0, y1, pas=5):
    """Murs du climat entre des pilastres d'airain taillé ; socle en bas, chaînage d'airain en haut."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if not (x in (x0, x1) or z in (z0, z1)): continue
            for y in range(y0, y1 + 1):
                pil = (x in (x0, x1) and z in (z0, z1)) or (z in (z0, z1) and (x - x0) % pas == 0) or (x in (x0, x1) and (z - z0) % pas == 0)
                pc.put(x, y, z, airain(r, "cut", y) if pil or y == y1 else (MUR_SOCLE() if y == y0 else "minecraft:tuff_bricks"))

def ordre(face):
    """Panneau : l'ordre général du jour 412."""
    return panneau(None, face=face, couleur="black", lignes=[json.dumps({"translate": "airain.ordre.l%d" % i}) for i in (1, 2, 3, 4)])

def lit(pc, x, z, face, coul):
    """Lit fait : la tête vers `face`."""
    d = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}[face]
    pc.put(x, 1 if True else 0, z, "minecraft:%s_bed[facing=%s,occupied=false,part=head]" % (coul, face))
    pc.put(x - d[0], 1, z - d[1], "minecraft:%s_bed[facing=%s,occupied=false,part=foot]" % (coul, face))

# =========================================================================== LA PLACE
def place(NS, grand_etendard):
    r = random.Random(4121)
    c = Piece(NS + "centre_fontaine", 15, 14, 15, fond=AIR)
    for x in range(15):
        for z in range(15):
            bord = x in (0, 14) or z in (0, 14)
            c.put(x, 0, z, "minecraft:tuff_bricks" if bord else ("minecraft:polished_tuff" if (x * 3 + z) % 4 else "minecraft:cobbled_deepslate"))
    # bassin à sec cerclé d'airain ciselé
    for x in range(15):
        for z in range(15):
            d = math.hypot(x - 7, z - 7)
            if 3.6 < d <= 4.6: c.put(x, 1, z, airain(r, "cisele", 1))
            elif d <= 3.6: c.put(x, 0, z, r.choice(("minecraft:coarse_dirt", "minecraft:mud", "minecraft:gravel", "minecraft:coarse_dirt")))
    # la chaudière de la fontaine, colliers, chapiteau de laiton, quatre becs vers les vasques
    for y in range(1, 7): c.put(7, y, 7, "create:industrial_iron_block")
    for y in (3, 6):
        for (dx, dz) in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, -1), (1, -1), (-1, 1)):
            c.put(7 + dx, y, 7 + dz, airain(r, "cisele", y))
    for (dx, dz) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        for y in (4, 5): c.put(7 + dx, y, 7 + dz, "create:industrial_iron_block")
    for y in (7, 8): c.put(7, y, 7, "create:brass_block")
    c.put(7, 9, 7, airain(r, "cisele", 9)); c.put(7, 10, 7, VAPEUR)          # un filet de vapeur s'échappe encore
    for (dx, dz) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        ax = "x" if dx else "z"
        c.put(7 + 2 * dx, 6, 7 + 2 * dz, tuyau(ax)); c.put(7 + 3 * dx, 6, 7 + 3 * dz, tuyau("y" if False else ax))
        c.put(7 + 3 * dx, 5, 7 + 3 * dz, "create:brass_casing")
    # le grand étendard de l'Empire, et le panneau d'affichage avec l'ordre général
    grand_etendard(c, 12, 1, 2, "south", r)
    for x in (1, 4):
        for y in (1, 2, 3): c.put(x, y, 12, airain(r, "cut", y))
    for x in (2, 3): c.put(x, 1, 12, "minecraft:tuff_bricks"); c.put(x, 2, 12, "minecraft:spruce_planks"); c.put(x, 3, 12, "minecraft:spruce_planks")
    for x in range(1, 5): c.put(x, 4, 12, ESC % "south")
    c.put(*(2, 3, 11), *ordre("north")); c.put(*(3, 2, 11), *panneau("airain.ordre.affiche", face="north"))
    c.put(7, 1, 2, "airain:weathered_airain_bars"); c.put(7, 2, 2, airain(r, "cut", 2))   # le nom de la place
    c.put(*(7, 2, 1), *panneau("airain.avant_poste.place", face="north"))
    # bancs, lampadaires éteints, une valise oubliée, de la mousse
    for (x, z, f) in ((3, 3, "south"), (11, 11, "north"), (11, 4, "west")):
        c.put(x, 1, z, BANC % f)
    for (x, z) in ((2, 2), (12, 12), (2, 9), (12, 9)): lampadaire(c, x, z)
    c.put(5, 1, 11, VALISES[0] % "north")
    for x in range(1, 14):
        for z in range(1, 14):
            if c.get(x, 1, z) == AIR and c.get(x, 0, z) not in (VOID, AIR) and r.random() < .04: c.put(x, 1, z, MOUSSE)
    c.jigsaw(7, 1, 0, "north", "kubejs:rue", "kubejs:rue", NS + "rues", VOID)
    c.jigsaw(14, 1, 7, "east", "kubejs:rue", "kubejs:rue", NS + "rues", VOID)
    c.jigsaw(0, 0, 7, "west", "kubejs:batiment", "kubejs:batiment", NS + "marches", "minecraft:tuff_bricks")
    c.jigsaw(7, 0, 14, "south", "kubejs:salle", "kubejs:salle", NS + "salles_scellees", "minecraft:tuff_bricks")
    c.jigsaw(7, 1, 7, "south", "kubejs:place", "kubejs:coeur", "minecraft:empty", "create:industrial_iron_block")
    return c

# =========================================================================== LE DORTOIR
def dortoir(NS):
    r = random.Random(4122)
    S = 11
    d = Piece(NS + "dortoir", S, 15, S, fond=AIR)
    for x in range(S):
        for z in range(S): d.put(x, 0, z, "minecraft:polished_tuff")
    murs(d, r, 0, S - 1, 0, S - 1, 1, 4, pas=5)
    murs(d, r, 0, S - 1, 0, S - 1, 5, 8, pas=5)
    for x in range(1, S - 1):
        for z in range(1, S - 1): d.put(x, 5, z, PLANCHE)                           # plancher de l'étage
    for (x, z) in ((2, 0), (8, 0), (2, S - 1), (8, S - 1), (0, 3), (0, 7), (S - 1, 3), (S - 1, 7)):
        for y in (2, 3, 6, 7): d.put(x, y, z, FENETRE)
    for y in (1, 2, 3): d.put(5, y, 0, AIR)                                         # porte, côté rue
    toit(d, -0 , S - 1, 0, S - 1, 9, r, trous=.04)
    pignon(d, 0, 1, S - 2, 9); pignon(d, S - 1, 1, S - 2, 9)
    for y in range(9, 14): d.put(2, y, 8, "minecraft:bricks")                       # conduit du poêle
    # rez-de-chaussée : lits faits, une malle au pied de chaque lit, table commune, poêle, coffre
    for x in (1, 3, 7, 9):
        coul = r.choice(("gray", "brown", "light_gray", "red"))
        d.put(x, 1, 1, "minecraft:%s_bed[facing=north,occupied=false,part=head]" % coul)
        d.put(x, 1, 2, "minecraft:%s_bed[facing=north,occupied=false,part=foot]" % coul)
        d.put(x, 1, 3, "minecraft:barrel[facing=up,open=false]")
        coul = r.choice(("gray", "brown", "light_gray", "red"))
        d.put(x, 1, 9, "minecraft:%s_bed[facing=south,occupied=false,part=head]" % coul)
        d.put(x, 1, 8, "minecraft:%s_bed[facing=south,occupied=false,part=foot]" % coul)
        d.put(x, 1, 7, "minecraft:barrel[facing=up,open=false]")
    for x in (4, 5, 6): d.put(x, 1, 5, TABLE)
    d.put(5, 2, 5, "minecraft:lantern[hanging=false,waterlogged=false]")
    d.put(2, 1, 5, "airain:workshop_stool"); d.put(8, 1, 5, "airain:workshop_stool")
    d.put(2, 1, 8, "minecraft:blast_furnace[facing=south,lit=false]")                # le poêle, éteint
    d.put(*(1, 1, 5), *coffre("kubejs:chests/avant_poste_dortoir", "east"))
    # l'échelle vers l'étage, et l'étage : mêmes rangées de lits, une valise prête sous un lit
    for y in range(1, 6): d.put(9, y, 5, "minecraft:ladder[facing=west,waterlogged=false]")
    for x in (1, 3, 7):
        coul = r.choice(("gray", "brown", "light_gray"))
        d.put(x, 6, 1, "minecraft:%s_bed[facing=north,occupied=false,part=head]" % coul)
        d.put(x, 6, 2, "minecraft:%s_bed[facing=north,occupied=false,part=foot]" % coul)
        coul = r.choice(("gray", "brown", "light_gray"))
        d.put(x, 6, 9, "minecraft:%s_bed[facing=south,occupied=false,part=head]" % coul)
        d.put(x, 6, 8, "minecraft:%s_bed[facing=south,occupied=false,part=foot]" % coul)
    d.put(4, 6, 2, VALISES[1] % "north"); d.put(6, 6, 8, VALISES[0] % "south")
    d.put(5, 8, 5, "minecraft:chain[axis=y,waterlogged=false]"); d.put(5, 7, 5, AMPOULE_ETEINTE)
    d.put(5, 4, 5, "minecraft:chain[axis=y,waterlogged=false]"); d.put(5, 3, 5, AMPOULE_ETEINTE)
    d.put(1, 7, 9, TOILE); d.put(9, 3, 1, TOILE)
    d.jigsaw(5, 0, 0, "north", "kubejs:batiment", "kubejs:batiment", "minecraft:empty", "minecraft:polished_tuff")
    d.jigsaw(5, 0, S - 1, "south", "kubejs:mur", "kubejs:mur", NS + "murs", "minecraft:tuff_bricks")
    return d

# =========================================================================== LE MARCHÉ COUVERT
def marche(NS):
    r = random.Random(4123)
    m = Piece(NS + "marche", 11, 13, 11, fond=AIR)
    for x in range(11):
        for z in range(11):
            m.put(x, 0, z, "minecraft:tuff_bricks" if x in (0, 10) or z in (0, 10) else ("minecraft:polished_tuff" if (x + z) % 2 else "minecraft:cobbled_deepslate"))
    for (x, z) in ((0, 0), (10, 0), (0, 10), (10, 10)):                             # piliers d'airain
        m.put(x, 1, z, airain(r, "cisele", 1))
        for y in range(2, 7): m.put(x, y, z, airain(r, "cut", y))
    for x in range(11):
        for z in (0, 10): m.put(x, 7, z, airain(r, "bloc", 7))
    for z in range(11):
        for x in (0, 10): m.put(x, 7, z, airain(r, "bloc", 7))
    # verrière à deux pans sur fermes d'airain, rives d'ardoise
    for x in range(11):
        for z in range(11):
            k = 5 - abs(z - 5); y = 8 + k * 3 // 5
            m.put(x, y, z, ARDOISE if x in (0, 10) or z in (0, 10) else (VERRE if x % 5 else airain(r, "bloc", y)))
    for x in (0, 5, 10):
        for z in range(11):
            k = 5 - abs(z - 5); m.put(x, 8 + k * 3 // 5, z, airain(r, "bloc", 9))
    # étals, balance, tableau des prix, caisses ; la lanterne de la halle, éteinte
    for z in (3, 7):
        for x in range(3, 8): m.put(x, 1, z, TABLE)
    for (x, z) in ((3, 3), (5, 3), (7, 7)): m.put(x, 2, z, "minecraft:barrel[facing=up,open=false]")
    m.put(4, 2, 7, "create:depot"); m.put(6, 2, 3, "minecraft:composter[level=0]")
    m.put(5, 1, 9, "create:industrial_iron_block"); m.put(5, 2, 9, "create:brass_block"); m.put(5, 3, 9, "minecraft:chain[axis=y,waterlogged=false]")
    m.put(*(5, 5, 9), *panneau("airain.marche.prix", face="north"))
    for y in (8, 7): m.put(5, y, 5, "minecraft:chain[axis=y,waterlogged=false]")
    m.put(5, 6, 5, AMPOULE_ETEINTE)
    for x in range(1, 10):
        for z in range(1, 10):
            if m.get(x, 1, z) == AIR and r.random() < .05: m.put(x, 1, z, MOUSSE)
    m.jigsaw(5, 0, 0, "north", "kubejs:batiment", "kubejs:batiment", "minecraft:empty", "minecraft:polished_tuff")
    m.jigsaw(0, 0, 5, "west", "kubejs:machine", "kubejs:machine", NS + "machines", "minecraft:tuff_bricks")
    m.jigsaw(10, 0, 5, "east", "kubejs:machine", "kubejs:machine", NS + "machines", "minecraft:tuff_bricks")
    m.jigsaw(5, 0, 10, "south", "kubejs:machine", "kubejs:machine", NS + "machines", "minecraft:tuff_bricks")
    return m

# =========================================================================== LA GARE (hors les murs, devant la porte nord)
GX, GZ = 46, 34
def gare(NS):
    """z = 0 : côté campagne (voie de garage, voie principale) ; z = GZ - 1 : côté porte de l'avant-poste."""
    r = random.Random(4124)
    g = Piece(NS + "gare", GX, 16, GZ, fond=VOID)
    # voie de garage (rails simples, heurtoir) avec le wagon resté à quai
    for x in range(24, GX):
        for z in range(0, 5): g.put(x, 0, z, "minecraft:gravel")
        g.put(x, 1, 2, "minecraft:rail[shape=east_west,waterlogged=false]")
    g.put(23, 0, 2, "minecraft:gravel"); g.put(23, 1, 2, airain(r, "cisele", 1))                       # heurtoir
    W0 = 32
    for x in range(W0, W0 + 10):
        for z in range(0, 5):
            g.put(x, 2, z, airain(r, "bloc", 2))
            for y in range(3, 7):
                if x in (W0, W0 + 9) or z in (0, 4):
                    g.put(x, y, z, airain(r, "cut", y) if x in (W0, W0 + 9) and z in (0, 4) else "minecraft:stripped_spruce_log[axis=x]" if z in (0, 4) else "minecraft:spruce_planks")
                else: g.put(x, y, z, AIR)
            g.put(x, 7, z, ARDOISE if 0 < z < 4 else airain(r, "bloc", 7))
    for x in range(W0 + 3, W0 + 7):
        for y in range(3, 6): g.put(x, y, 4, AIR)                                                       # porte coulissante ouverte
    for (x, z, f) in ((W0 + 2, 2, "east"), (W0 + 7, 2, "west")):                     # retour de Liam : moins de boîtes à outils
        g.put(x, 3, z, r.choice(VALISES) % f)
    g.put(W0 + 3, 3, 1, "minecraft:barrel[facing=up,open=false]")
    # le wagon repose sur deux bogies (roues sur la voie) au lieu de flotter au-dessus des rails
    for x in (W0 + 1, W0 + 2, W0 + 7, W0 + 8):
        g.put(x, 1, 2, "create:cogwheel[axis=z,waterlogged=false]")
    # la voie principale : une vraie voie de Create, à prolonger jusqu'à sa base
    for x in range(GX):
        for z in range(5, 10): g.put(x, 0, z, "minecraft:gravel")
        g.put(x, 1, 7, "create:track[has_be=false,shape=xo,turn=false,waterlogged=false]")
        for z in (5, 6, 8, 9):
            for y in range(1, 4): g.put(x, y, z, AIR)
        for y in (2, 3): g.put(x, y, 7, AIR)
    # le quai : bordure d'airain ciselé, bande jaune, dallage
    for x in range(1, GX - 1):
        for z in range(10, 16):
            g.put(x, 0, z, "minecraft:tuff_bricks")
            g.put(x, 1, z, airain(r, "cisele", 1) if z == 10 else ("airain:yellow_hazard_stripes" if z == 11 else ("minecraft:polished_tuff" if (x + z) % 5 else "minecraft:cobbled_deepslate")))
            for y in range(2, 7): g.put(x, y, z, AIR)
    # la marquise : poteaux d'airain, fermes, verrière
    for x in range(4, GX - 3, 6):
        for y in range(2, 8): g.put(x, y, 15, airain(r, "cut", y))
        for z in range(10, 16): g.put(x, 8 if z < 13 else 8, z, airain(r, "bloc", 8))
    for x in range(3, GX - 3):
        for z in range(10, 16): g.put(x, 8, z, VERRE if x % 6 != 4 and z not in (10, 15) else airain(r, "bloc", 8))
    # le bâtiment voyageurs
    X0, X1, Z0, Z1 = 12, 34, 16, 25
    for x in range(X0, X1 + 1):
        for z in range(Z0, Z1 + 1):
            g.put(x, 0, z, "minecraft:tuff_bricks")
            g.put(x, 1, z, "minecraft:polished_tuff" if (x + z) % 2 else "minecraft:cobbled_deepslate")
            for y in range(2, 10): g.put(x, y, z, AIR)
    murs(g, r, X0, X1, Z0, Z1, 2, 9, pas=5)
    for x in range(21, 26):
        for y in range(2, 8): g.put(x, y, Z0, AIR)                                       # grande arche vers le quai
    for x in (21, 25): g.put(x, 7, Z0, airain(r, "cisele", 7))
    for x in range(22, 25): g.put(x, 8, Z0, airain(r, "cisele", 8))
    for x in (15, 16, 30, 31):
        for y in range(2, 6): g.put(x, y, Z0, AIR)
    for x in range(X0 + 1, X1):
        if (x - X0) % 5 in (2, 3) and not 20 <= x <= 26:
            for y in (4, 5, 6): g.put(x, y, Z1, FENETRE)
    for x in (22, 23, 24):
        for y in (2, 3, 4): g.put(x, y, Z1, AIR)                                        # porte vers l'avant-poste
    toit(g, X0 - 1, X1 + 1, Z0 - 1, Z1 + 1, 10, r)
    pignon(g, X0, Z0, Z1, 10); pignon(g, X1, Z0, Z1, 10)
    for x in (17, 23, 29):                                                              # lanterneaux
        for z in range(Z0 + 2, Z1 - 1):
            k = int((Z1 - Z0 + 2) / 2 - abs(z - (Z0 + Z1) / 2) + .5); g.put(x, 10 + k // 2, z, VERRE)
    # l'horloge de gare sous la marquise, arrêtée à 4 h 12 (le jour 412)
    g.put(23, 7, 13, airain(r, "bloc", 7))
    g.put(23, 6, 13, "airain:station_clock[facing=north]", Compound({"id": String("airain:station_clock"), "Figee": Double(4.2)}))
    # dedans : guichet, bancs, l'ordre affiché, valises, coffre du chef de gare
    for x in range(13, 19):
        g.put(x, 2, 23, PLANCHE); g.put(x, 3, 23, FENETRE if x % 2 else airain(r, "cut", 3))
    g.put(*(15, 2, 24), *coffre("kubejs:chests/avant_poste_dortoir", "north"))
    for x in range(26, 34, 3):
        for z in (19, 22): g.put(x, 2, z, BANC % "north"); g.put(x + 1, 2, z, BANC % "north")
    g.put(*(20, 4, Z1 - 1), *ordre("north")); g.put(*(26, 4, Z1 - 1), *ordre("north"))
    g.put(*(11, 3, 15), *ordre("north"))
    g.put(23, 9, 20, "minecraft:chain[axis=y,waterlogged=false]"); g.put(23, 8, 20, AMPOULE_ETEINTE)
    # sur le quai : bancs, lampadaires éteints, valises que personne n'est venu reprendre, chariot à bagages
    for x in (6, 18, 30, 40): g.put(x, 2, 14, BANC % "north"); g.put(x + 1, 2, 14, BANC % "north")
    for x in (2, GX - 3):
        g.put(x, 2, 14, "minecraft:tuff_bricks")
        for y in range(3, 6): g.put(x, y, 14, "airain:weathered_airain_bars")
        g.put(x, 6, 14, AMPOULE_ETEINTE)
    for (x, z, h) in ((9, 12, 1), (15, 12, 2), (36, 13, 1)):                     # retour de Liam : trois piles seulement
        for y in range(2, 2 + h): g.put(x, y, z, r.choice(VALISES) % r.choice(("north", "east", "south", "west")))
    for x in (18, 19, 20): g.put(x, 2, 12, "create:industrial_iron_block" if x != 19 else "create:andesite_casing")
    g.put(18, 3, 12, VALISES[0] % "east")
    # le chemin pavé vers la porte de l'avant-poste
    for z in range(Z1 + 1, GZ):
        for x in range(21, 26):
            g.put(x, 0, z, "minecraft:polished_tuff" if (x + z) % 3 else "minecraft:cobbled_deepslate")
            for y in (1, 2, 3): g.put(x, y, z, AIR)
    g.jigsaw(23, 0, GZ - 1, "south", "kubejs:gare", "kubejs:porte", "minecraft:empty", "minecraft:polished_tuff")
    return g

def porte_vers_gare(enc, NS):
    """Accroche de la gare devant la porte nord de l'enceinte (ajoutée après les retouches de Liam, sans toucher à ses blocs)."""
    MIL = enc.size[0] // 2
    enc.jig.append((MIL, 0, 0, "north", "kubejs:porte", "kubejs:gare", NS + "gares", enc.get(MIL, 0, 0) or "minecraft:cobbled_deepslate"))


def horloge_arretee(tour):
    """La tour d'horloge de la cité (retouchée par Liam) reçoit, côté sud, sous les aiguilles, une horloge de gare figée à 4 h 12 :
    l'heure où tout le monde est descendu au Cœur. Une console d'airain la porte ; rien d'autre n'est touché."""
    if tour.get(12, 11, 15) not in (VOID, AIR) or tour.get(12, 12, 15) not in (VOID, AIR):
        return False
    tour.put(12, 12, 15, "airain:cut_airain_slab[type=top,waterlogged=false]")
    tour.put(12, 11, 15, "airain:station_clock[facing=south]", Compound({"id": String("airain:station_clock"), "Figee": Double(4.2)}))
    return True


# =========================================================================== PIÈCES DE LA CITÉ (maquettes validées le 3 déc. 2026)
LAMPE = "airain:weathered_airain_pendant_lamp"
def applique(face): return "airain:weathered_airain_wall_lamp[facing=%s]" % face
def plaque(face, picto): return "airain:weathered_airain_sign_plate[facing=%s,level=middle,picto=%s]" % (face, picto)
def rivete(r, y, haut=12):
    t = max(0.0, min(1.0, 1 - y / haut)) * .6 + r.random() * .55
    return "airain:" + ETAGES[3 if t > .8 else 2 if t > .55 else 1 if t > .3 else 0] + "riveted_airain"
def garde_corps(n, s, e, w):
    b = lambda v: "true" if v else "false"
    return "airain:weathered_airain_railing[north=%s,south=%s,east=%s,west=%s]" % (b(n), b(s), b(e), b(w))

# --------------------------------------------------------------------------- l'atelier de quartier
def atelier(NS):
    """Toit en dents de scie vitré au nord, forge, établis d'airain, panneaux à outils, presse, tour ; pièces laissées en cours."""
    r = random.Random(4125)
    S = 11
    a = Piece(NS + "atelier", S, 13, S, fond=AIR)
    for x in range(S):
        for z in range(S): a.put(x, 0, z, "minecraft:polished_tuff" if (x + z) % 3 else "minecraft:tuff")
    murs(a, r, 0, S - 1, 0, S - 1, 1, 5, pas=5)
    for x in (4, 5, 6):
        for y in (1, 2, 3): a.put(x, y, 0, AIR)                                       # grande porte côté rue
    for x in (2, 8):
        for y in (2, 3): a.put(x, y, 0, FENETRE)
    a.put(5, 4, 0, plaque("north", "gear"))
    # trois sheds (retour de Liam, 3 déc. : le vitrage était en façade, toit à l'envers) : la pente d'ardoise monte
    # depuis la rue, le vitrage vertical redescend derrière chaque faîtage ; pignons pleins sur les côtés
    for z0, n in ((0, 4), (4, 4), (8, 3)):
        for x in range(S):
            bord = x in (0, S - 1)
            for dz in range(n - 1):                                                       # versant d'ardoise
                y = 6 + dz
                a.put(x, y, z0 + dz, airain(r, "cut", y) if bord else ESC % "south")
                if bord:
                    for yy in range(6, y): a.put(x, yy, z0 + dz, airain(r, "cut", yy))
            zv = z0 + n - 1                                                               # vitrage derrière le faîtage
            for y in range(6, 6 + n - 1): a.put(x, y, zv, airain(r, "cut", y) if bord else VERRE)
            a.put(x, 6 + n - 1, zv, airain(r, "bloc", 6 + n - 1))                         # faîtage
    # la forge et sa cheminée de briques
    for y in range(1, 12): a.put(9, y, 9, "minecraft:bricks" if y < 11 else airain(r, "bloc", 11))
    a.put(8, 1, 9, "minecraft:blast_furnace[facing=west,lit=false]"); a.put(8, 1, 8, "minecraft:anvil[facing=north]")
    # établis d'airain contre le mur du fond, panneaux à outils au-dessus, une pièce en cours sur l'établi
    for x in (2, 3, 4):
        a.put(x, 1, 9, "airain:airain_workbench[facing=north]")
        a.put(x, 2, 9, "airain:tool_board[facing=north,left=%s,right=%s]" % ("true" if x > 2 else "false", "true" if x < 4 else "false"))
    a.put(3, 3, 9, applique("north"))
    # la presse sur son dépôt, le tour (arbre entre deux boîtiers), caisses et tonneaux
    a.put(1, 1, 5, "create:depot"); a.put(1, 3, 5, "create:mechanical_press[facing=east]")
    a.put(1, 1, 7, "create:andesite_casing"); a.put(2, 1, 7, "create:shaft[axis=x,waterlogged=false]"); a.put(3, 1, 7, "create:brass_casing")
    a.put(6, 1, 5, "minecraft:barrel[facing=up,open=false]"); a.put(7, 1, 5, "minecraft:barrel[facing=up,open=false]")
    a.put(6, 2, 5, VALISES[2] % "south"); a.put(5, 1, 2, "minecraft:barrel[facing=up,open=false]")
    a.put(*(9, 1, 2), *coffre("kubejs:chests/avant_poste_atelier", "west"))
    a.put(1, 4, 3, applique("east")); a.put(9, 4, 3, applique("west"))
    a.put(5, 5, 4, LAMPE) if a.get(5, 6, 4) not in (AIR, VOID) else None                # sous le bas du 2e versant
    for x in range(1, S - 1):
        for z in range(1, S - 1):
            if a.get(x, 1, z) == AIR and r.random() < .03: a.put(x, 1, z, MOUSSE)
    a.jigsaw(5, 0, 0, "north", "kubejs:batiment", "kubejs:batiment", "minecraft:empty", "minecraft:polished_tuff")
    a.jigsaw(5, 0, S - 1, "south", "kubejs:mur", "kubejs:mur", NS + "murs", "minecraft:tuff_bricks")
    return a

# --------------------------------------------------------------------------- le kiosque
def kiosque(NS):
    """Colonne d'affichage couverte des ordres et des avis, sous un petit toit d'ardoise, lanterne suspendue."""
    r = random.Random(4126)
    k = Piece(NS + "kiosque", 5, 9, 5, fond=AIR)
    for x in range(5):
        for z in range(5): k.put(x, 0, z, "minecraft:polished_tuff" if (x + z) % 2 else "minecraft:cobbled_deepslate")
    for (x, z) in ((0, 0), (4, 0), (0, 4), (4, 4)):
        for y in range(1, 5): k.put(x, y, z, airain(r, "cut", y))
    for x in (1, 2, 3):
        for z in (1, 2, 3):
            k.put(x, 1, z, airain(r, "cisele", 1))
            for y in (2, 3, 4): k.put(x, y, z, "minecraft:spruce_planks")
    for (x, z, f) in ((2, 0, "north"), (2, 4, "south"), (0, 2, "west"), (4, 2, "east")):
        k.put(*(x, 3, z), *ordre(f))
    k.put(*(1, 2, 0), *panneau("airain.ordre.affiche", face="north"))
    for x in range(5):
        for z in range(5): k.put(x, 5, z, ARDOISE if x in (0, 4) or z in (0, 4) else airain(r, "bloc", 5))
    for x in (1, 2, 3):
        for z in (1, 2, 3): k.put(x, 6, z, ARDOISE)
    k.put(2, 7, 2, airain(r, "bloc", 7)); k.put(2, 8, 2, "create:brass_block")
    k.put(2, 4, 0, LAMPE) if False else None
    k.put(3, 4, 4, LAMPE)
    k.jigsaw(2, 0, 0, "north", "kubejs:batiment", "kubejs:batiment", "minecraft:empty", "minecraft:tuff_bricks")
    k.jigsaw(2, 0, 4, "south", "kubejs:mur", "kubejs:mur", "minecraft:empty", "minecraft:tuff_bricks")
    return k

# --------------------------------------------------------------------------- le château d'eau
def chateau_eau(NS):
    """Cuve d'airain rivetée sur quatre pieds, encore à moitié pleine ; descente d'eau, vanne et manomètre en bas."""
    r = random.Random(4127)
    c = Piece(NS + "chateau_eau", 5, 16, 5, fond=VOID)
    for x in range(5):
        for z in range(5): c.put(x, 0, z, "minecraft:polished_tuff")
    for (x, z) in ((0, 0), (4, 0), (0, 4), (4, 4)):
        for y in range(1, 13): c.put(x, y, z, airain(r, "cut", y, 12))
    for y in (3, 6):                                                                  # ceintures du treillis
        for i in (1, 2, 3):
            for (x, z) in ((i, 0), (i, 4), (0, i), (4, i)): c.put(x, y, z, "airain:weathered_cut_airain_slab[type=top,waterlogged=false]")
    for y in range(8, 13):                                                            # la cuve
        for x in range(5):
            for z in range(5):
                if (x, z) in ((0, 0), (4, 0), (0, 4), (4, 4)): continue
                bord = x in (0, 4) or z in (0, 4)
                if y == 8: c.put(x, y, z, airain(r, "cisele", y, 12))
                elif bord: c.put(x, y, z, rivete(r, y))
                else: c.put(x, y, z, "minecraft:water[level=0]" if y <= 10 else AIR)
    for x in range(5):
        for z in range(5): c.put(x, 13, z, ARDOISE if x in (0, 4) or z in (0, 4) else airain(r, "bloc", 13))
    for x in (1, 2, 3):
        for z in (1, 2, 3): c.put(x, 14, z, ARDOISE)
    c.put(2, 15, 2, airain(r, "bloc", 15))
    for y in range(1, 8): c.put(2, y, 2, "airain:weathered_airain_pipe[up=true,down=true,north=false,south=false,east=false,west=false]")
    c.put(2, 1, 2, "airain:weathered_airain_pipe_valve[axis=y,open=false]")
    c.put(2, 4, 1, "airain:weathered_airain_gauge[face=wall,facing=north]")
    c.put(1, 1, 3, "minecraft:barrel[facing=up,open=false]")
    c.jigsaw(2, 0, 0, "north", "kubejs:batiment", "kubejs:batiment", "minecraft:empty", "minecraft:tuff_bricks")
    c.jigsaw(2, 0, 4, "south", "kubejs:mur", "kubejs:mur", "minecraft:empty", "minecraft:tuff_bricks")
    return c

# --------------------------------------------------------------------------- le stand de tir
def stand_tir(NS):
    """Trois cabines sous auvent, comptoir, ligne de tir marquée au sol, cibles devant des sacs de sable."""
    r = random.Random(4128)
    X1, Z1 = 8, 16
    s = Piece(NS + "stand_tir", 9, 7, 17, fond=AIR)
    for x in range(9):
        for z in range(17): s.put(x, 0, z, "minecraft:polished_tuff" if z < 6 else "minecraft:gravel")
    murs(s, r, 0, X1, 0, Z1, 1, 4, pas=4)
    for y in (1, 2, 3): s.put(4, y, 0, AIR)
    for z in range(6, Z1):
        for x in (0, X1): s.put(x, 3, z, "airain:weathered_airain_bars")                # claire-voie le long du pas de tir
    for x in range(9):
        for z in range(0, 6): s.put(x, 5, z, ARDOISE if x in (0, X1) or z == 0 else "airain:slate_shingle_slab[type=bottom,waterlogged=false]")
    for x in (3, 6):                                                                    # cloisons des cabines
        for z in (2, 3, 4):
            for y in (1, 2): s.put(x, y, z, airain(r, "cut", y))
    for x in range(1, 8): s.put(x, 1, 5, TABLE); s.put(x, 0, 6, "airain:yellow_hazard_stripes")
    for x in (2, 5): s.put(x, 4, 3, LAMPE)
    for (x, f) in ((1, "east"), (7, "west")): s.put(x, 2, 1, "airain:tool_board[facing=south,left=false,right=false]")
    s.put(*(1, 1, 1), *coffre("kubejs:chests/stand_tir", "south"))
    s.put(*(4, 3, 1), *panneau("airain.cite.stand_tir", face="south", couleur="white"))
    s.put(4, 4, 1, plaque("south", "danger"))
    for x in (2, 4, 6):                                                                 # cibles sur poteaux
        s.put(x, 1, 14, "minecraft:spruce_fence"); s.put(x, 2, 14, "minecraft:target[power=0]")
    for x in range(1, 8):
        for y in (1, 2): s.put(x, y, 15, "minecraft:smooth_sandstone")                  # sacs de sable
    for x in (1, 7): s.put(x, 1, 10, "minecraft:smooth_sandstone")
    s.jigsaw(4, 0, 0, "north", "kubejs:batiment", "kubejs:batiment", "minecraft:empty", "minecraft:polished_tuff")
    s.jigsaw(4, 0, Z1, "south", "kubejs:mur", "kubejs:mur", NS + "murs", "minecraft:tuff_bricks")
    return s

# --------------------------------------------------------------------------- le grand marché
def grand_marche(NS):
    """Halle à verrière en pavillon sur piliers d'airain, lanternon et son horloge arrêtée ; six machines sur trois côtés."""
    r = random.Random(4129)
    N = 14
    g = Piece(NS + "grand_marche", 15, 18, 15, fond=AIR)
    for x in range(15):
        for z in range(15):
            bord = x in (0, N) or z in (0, N)
            g.put(x, 0, z, "minecraft:tuff_bricks" if bord else ("minecraft:polished_tuff" if (x * 2 + z) % 3 else "minecraft:cobbled_deepslate"))
    for x in (0, 7, N):
        for z in (0, 7, N):
            if (x, z) == (7, 7): continue
            g.put(x, 1, z, airain(r, "cisele", 1))
            for y in range(2, 8): g.put(x, y, z, airain(r, "cut", y))
    for i in range(15):
        for (x, z) in ((i, 0), (i, N), (0, i), (N, i)): g.put(x, 8, z, airain(r, "bloc", 8))
    # verrière en pavillon : arêtiers et faîtages d'airain, rives d'ardoise
    for x in range(15):
        for z in range(15):
            m = max(abs(x - 7), abs(z - 7)); k = 7 - m
            y = 9 + int(k * .55)
            nervure = x == 7 or z == 7 or x == z or x + z == N
            g.put(x, y, z, ARDOISE if m == 7 else (airain(r, "bloc", y) if nervure else VERRE))
    # le lanternon : vitré, coiffé d'ardoise ; l'horloge de la halle arrêtée à 4 h 12
    for x in range(5, 10):
        for z in range(5, 10):
            if x in (5, 9) or z in (5, 9):
                for y in range(13, 16): g.put(x, y, z, airain(r, "cut", y) if x in (5, 9) and z in (5, 9) else VERRE)
            g.put(x, 16, z, ARDOISE)
    g.put(7, 17, 7, "create:brass_block")
    g.put(7, 14, 4, airain(r, "bloc", 14))
    g.put(7, 13, 4, "airain:station_clock[facing=north]", Compound({"id": String("airain:station_clock"), "Figee": Double(4.2)}))
    # étals, balance publique, tableau des prix, suspensions
    for z in (4, 10):
        for x in (3, 4, 5, 9, 10, 11): g.put(x, 1, z, TABLE)
    for (x, z) in ((3, 4), (5, 4), (9, 10), (11, 10)): g.put(x, 2, z, "minecraft:barrel[facing=up,open=false]")
    for (x, z) in ((4, 10), (10, 4)): g.put(x, 2, z, VALISES[0] % "north")
    g.put(7, 1, 12, "create:industrial_iron_block"); g.put(7, 2, 12, "create:brass_block"); g.put(7, 3, 12, "minecraft:chain[axis=y,waterlogged=false]")
    g.put(*(7, 2, 11), *panneau("airain.marche.prix", face="north"))
    for (x, z) in ((3, 3), (11, 3), (3, 11), (11, 11)):
        k = 7 - max(abs(x - 7), abs(z - 7)); top = 9 + int(k * .55)
        for y in range(9, top): g.put(x, y, z, "minecraft:chain[axis=y,waterlogged=false]")
        g.put(x, 8, z, AMPOULE_ETEINTE) if top > 9 else g.put(x, 8, z, AMPOULE_ETEINTE)
    for x in range(1, N):
        for z in range(1, N):
            if g.get(x, 1, z) == AIR and r.random() < .03: g.put(x, 1, z, MOUSSE)
    g.jigsaw(7, 0, 0, "north", "kubejs:batiment", "kubejs:batiment", "minecraft:empty", "minecraft:polished_tuff")
    for (x, z, f) in ((0, 3, "west"), (0, 11, "west"), (N, 3, "east"), (N, 11, "east"), (3, N, "south"), (11, N, "south")):
        g.jigsaw(x, 0, z, f, "kubejs:machine", "kubejs:machine", NS + "machines", "minecraft:tuff_bricks")
    return g

# --------------------------------------------------------------------------- la tour de guet
def tour(NS):
    """Pylône d'airain adossé à la muraille : plate-forme en caillebotis, garde-corps, projecteur éteint, échelle contre le mur."""
    r = random.Random(4130)
    t = Piece(NS + "tour", 5, 16, 5, fond=VOID)
    for x in range(5):
        for z in range(5): t.put(x, 0, z, "minecraft:polished_tuff")                    # dalle au pied du pylône
    for (x, z) in ((0, 0), (4, 0), (0, 4), (4, 4)):
        for y in range(0, 12): t.put(x, y, z, airain(r, "cut", y, 12))
    for y in (3, 7):
        for i in (1, 2, 3):
            for (x, z) in ((i, 0), (0, i), (4, i)): t.put(x, y, z, "airain:weathered_cut_airain_slab[type=top,waterlogged=false]")
    for y in range(1, 12): t.put(2, y, 4, "airain:weathered_airain_ladder[facing=north,waterlogged=false]")   # contre la muraille
    for x in range(5):
        for z in range(5): t.put(x, 12, z, "airain:weathered_airain_grate[waterlogged=false]")
    t.put(2, 12, 4, "airain:weathered_airain_trapdoor[facing=north,half=top,open=true,powered=false,waterlogged=false]")
    rampe = {(x, z) for x in range(5) for z in range(5) if x in (0, 4) or z == 0}         # le côté sud touche la muraille
    for (x, z) in rampe:
        t.put(x, 13, z, garde_corps((x, z - 1) in rampe, (x, z + 1) in rampe, (x + 1, z) in rampe, (x - 1, z) in rampe))
    t.put(2, 13, 2, "create:brass_casing"); t.put(2, 14, 2, "airain:airain_beacon_light[lit=false]")   # projecteur éteint
    t.put(3, 13, 3, "minecraft:barrel[facing=up,open=false]")
    t.jigsaw(2, 0, 4, "south", "kubejs:mur", "kubejs:mur", "minecraft:empty", "minecraft:tuff_bricks")
    return t

# =========================================================================== RUES ET ABORDS (maquettes validées le 3 déc. 2026)
# Mêmes accroches qu'avant (largeur 5, façades à z=3/8 ou 4/14) ; les rues prennent seulement de la hauteur pour les réverbères.
# Le monde s'est vidé d'un coup au Transfert : travaux interrompus, wagonnets à l'arrêt, ferraille en attente de refonte.
from style import PAVE
GRILLE = "airain:weathered_airain_grate[waterlogged=false]"
RAIL = "minecraft:rail[shape=north_south,waterlogged=false]"
def tuyau_z(): return "airain:weathered_airain_pipe[up=false,down=false,north=true,south=true,east=false,west=false]"

def reverbere(pc, x, z, r, h=4):
    """Réverbère impérial du mod : socle en bas, lanterne en haut (états posés à la main, le gabarit ne les recalcule pas)."""
    e = ETAGES[r.choice((1, 2, 2, 3))]
    for y in range(1, h + 1):
        pc.put(x, y, z, "airain:%sairain_lamppost[axis=z,bottom=%s,double=false,top=%s]" % (e, "true" if y == 1 else "false", "true" if y == h else "false"))

def chaussee(pc, r, L, rails):
    """Pavés au milieu, bordure d'airain ciselé, grille d'égout tous les 6 blocs ; rails de wagonnet au centre."""
    for x in range(5):
        for z in range(L):
            pc.put(x, 0, z, airain(r, "cisele", 0) if x in (0, 4) else (GRILLE if x == 1 and z % 6 == 3 else PAVE()))
    if rails:
        for z in range(2, L - 2):
            if r.random() < .75: pc.put(2, 1, z, RAIL)

def conduite(pc, L):
    """Conduite d'airain sur consoles le long du trottoir est, une vanne et un manomètre au milieu."""
    for z in range(1, L - 1): pc.put(4, 2, z, tuyau_z())
    for z in range(1, L - 1, 4): pc.put(4, 1, z, "airain:weathered_cut_airain_slab[type=top,waterlogged=false]")
    m = L // 2
    pc.put(4, 2, m, "airain:weathered_airain_pipe_valve[axis=z,open=false]")
    pc.put(4, 3, m + 1, "airain:weathered_airain_gauge[face=floor,facing=west]")

def rue(NS, nom, L, rails, tuyau, debut, pas, lampes, pool="rues", pool_bat="batiments"):
    r = random.Random(hash(nom) & 0xffff)
    pc = Piece(NS + nom, 5, 6, L, fond=VOID)
    chaussee(pc, r, L, rails)
    if tuyau: conduite(pc, L)
    for k, z in enumerate(lampes):                   # en quinconce ; côté conduite laissé libre
        reverbere(pc, 4 if (k % 2 and not tuyau) else 0, z, r)
    pc.jigsaw(2, 1, 0, "north", "kubejs:rue", "kubejs:rue", NS + pool, VOID)
    pc.jigsaw(2, 1, L - 1, "south", "kubejs:rue", "kubejs:rue", NS + pool, VOID)
    for z in range(debut, L - 2, pas):
        pc.jigsaw(0, 1, z, "west", "kubejs:batiment", "kubejs:batiment", NS + pool_bat, VOID)
        pc.jigsaw(4, 1, z, "east", "kubejs:batiment", "kubejs:batiment", NS + pool_bat, VOID)
    return pc

def carrefour(NS):
    r = random.Random(4140)
    pc = Piece(NS + "carrefour", 5, 6, 5, fond=VOID)
    for x in range(5):
        for z in range(5): pc.put(x, 0, z, PAVE())
    pc.put(2, 0, 2, GRILLE)
    # poteau indicateur à l'angle nord-ouest : deux flèches en haut, une en bas
    pc.put(0, 1, 0, "airain:airain_signpost[bottom=true,lower=none,top=false,upper=none]")
    pc.put(0, 2, 0, "airain:airain_signpost[bottom=false,lower=e,top=true,upper=s]")
    reverbere(pc, 4, 4, r)
    for (x, z, f) in ((2, 0, "north"), (2, 4, "south"), (0, 2, "west"), (4, 2, "east")):
        pc.jigsaw(x, 1, z, f, "kubejs:rue", "kubejs:rue", NS + "rues", VOID)
    return pc

def barricade(NS):
    """Rue barrée : les travaux de la conduite se sont arrêtés au Transfert. Barrière rayée, feu de chantier éteint, wagonnet couché."""
    pc = Piece(NS + "barricade", 5, 4, 3, fond=VOID)
    for x in range(5):
        for z in range(3): pc.put(x, 0, z, PAVE())
    for x in range(5):                               # grillage de chantier d'un trottoir à l'autre
        pc.put(x, 1, 1, "airain:weathered_airain_mesh_fence[bottom=true,east=%s,frame_east=false,frame_north=false,frame_south=false,"
               "frame_west=false,north=false,south=false,top=true,waterlogged=false,west=%s]" % ("true" if x < 4 else "false", "true" if x > 0 else "false"))
    for x in (0, 4): pc.put(x, 2, 1, plaque("north", "danger"))
    pc.put(2, 2, 1, "airain:airain_beacon_light[lit=false]")
    for x in (1, 3): pc.put(x, 1, 0, "airain:yellow_hazard_stripes")
    pc.put(0, 1, 2, "create:weathered_iron_block"); pc.put(1, 1, 2, "create:andesite_casing")
    pc.put(1, 2, 2, "airain:weathered_cut_airain_slab[type=bottom,waterlogged=false]")
    for x in (3, 4): pc.put(x, 1, 2, "airain:weathered_airain_pipe[up=false,down=false,north=false,south=false,east=true,west=true]")
    pc.put(4, 2, 2, "airain:weathered_airain_pipe[up=false,down=false,north=false,south=false,east=true,west=true]")
    pc.jigsaw(2, 1, 0, "north", "kubejs:rue", "kubejs:rue", "minecraft:empty", AIR)
    return pc

def abord(NS, nom, sy):
    pc = Piece(NS + nom, 7, sy, 5, fond=VOID)
    pc.jigsaw(3, 0, 4, "south", "kubejs:mur", "kubejs:mur", "minecraft:empty", "minecraft:coarse_dirt")
    return pc

def depot_caisses(NS):
    """Palettes, barils, marquage de quai, grue de chargement à volant ; une caisse encore au crochet."""
    pc = abord(NS, "depot_caisses", 7)
    for x in range(7):
        for z in range(5):
            if (x, z) != (3, 4): pc.put(x, 0, z, PAVE())
    for x in range(1, 6): pc.put(x, 1, 0, "airain:yellow_hazard_stripes")
    BARIL = "minecraft:barrel[facing=up,open=false]"
    for (x, z, h, b) in ((0, 4, 2, BARIL), (1, 4, 1, BARIL), (0, 3, 1, "create:andesite_casing"), (2, 4, 3, "create:andesite_casing"),
                         (3, 4, 2, "create:copper_casing"), (4, 4, 1, "create:andesite_casing"), (1, 2, 1, BARIL), (3, 3, 1, "create:copper_casing")):
        pc.put(x, 1, z, "minecraft:spruce_trapdoor[facing=north,half=bottom,open=false,powered=false,waterlogged=false]")
        for y in range(2, h + 2): pc.put(x, y, z, b)
    for y in range(1, 6): pc.put(6, y, 4, "create:industrial_iron_block")
    for z in range(1, 5): pc.put(6, 6, z, airain(random.Random(z), "cut", 6))
    pc.put(5, 5, 4, "create:hand_crank[facing=west]")
    pc.put(6, 5, 1, "airain:weathered_airain_chain[axis=y,waterlogged=false]"); pc.put(6, 4, 1, "airain:weathered_airain_chain[axis=y,waterlogged=false]")
    pc.put(6, 3, 1, "create:copper_casing")
    pc.put(5, 2, 4, plaque("west", "storage"))
    return pc

def ferraille(NS):
    """Automates démontés en attente de refonte : têtes éteintes, un torse dressé, engrenages, tuyaux."""
    pc = abord(NS, "ferraille", 6)
    R = random.Random(5)
    for x in range(7):
        for z in range(5):
            pc.put(x, 0, z, R.choice(("minecraft:gravel", "minecraft:coarse_dirt", "minecraft:tuff")))
            h = max(0, 3 - abs(x - 3) - (4 - z) // 2 + R.randint(-1, 0))
            for y in range(1, h + 1):
                pc.put(x, y, z, R.choice(("create:weathered_iron_block", "airain:weathered_airain_block", "airain:oxidized_cut_airain",
                                          "minecraft:coal_block", GRILLE, "create:industrial_iron_block")))
    pc.put(1, 1, 1, "create:large_cogwheel[axis=y]"); pc.put(5, 1, 1, "airain:weathered_airain_pipe[up=false,down=false,north=false,south=false,east=true,west=true]")
    pc.put(6, 1, 1, "airain:weathered_airain_pipe[up=false,down=false,north=false,south=false,east=true,west=true]")
    pc.put(2, 1, 0, AMPOULE_ETEINTE); pc.put(4, 1, 0, AMPOULE_ETEINTE)                   # deux têtes d'automate éteintes
    pc.put(3, 4, 4, "create:weathered_iron_block"); pc.put(3, 5, 4, AMPOULE_ETEINTE)         # un torse dressé
    pc.put(4, 2, 2, "create:shaft[axis=x]"); pc.put(3, 3, 3, "create:cogwheel[axis=z]")
    pc.put(5, 1, 3, plaque("north", "danger"))
    return pc

def abri(NS):
    """Appentis de réparation : toit de tôle, établi d'airain, panneau à outils, enclume, meule, dépôt, suspension."""
    pc = abord(NS, "abri", 6)
    r = random.Random(4142)
    for x in range(7):
        for z in range(5):
            pc.put(x, 0, z, PLANCHE if x % 2 else "minecraft:polished_tuff")
            if z == 4:
                for y in range(1, 5): pc.put(x, y, z, MUR_SOCLE() if y == 1 else rivete(r, y, 6))
            if x in (0, 6) and z == 0:
                for y in range(1, 4): pc.put(x, y, z, airain(r, "cut", y, 6))
            pc.put(x, 4, z, "airain:weathered_cut_airain_slab[type=bottom,waterlogged=false]" if z < 4 else airain(r, "cut", 4, 6))
    pc.put(1, 1, 3, "airain:airain_workbench[facing=north]"); pc.put(2, 1, 3, "airain:airain_workbench[facing=north]")
    pc.put(1, 2, 3, "airain:tool_board[facing=north,left=false,right=true]"); pc.put(2, 2, 3, "airain:tool_board[facing=north,left=true,right=false]")
    pc.put(3, 1, 3, "minecraft:chipped_anvil[facing=east]"); pc.put(4, 1, 3, "minecraft:grindstone[face=floor,facing=north]")
    pc.put(5, 1, 3, "minecraft:barrel[facing=up,open=false]"); pc.put(5, 2, 3, "minecraft:barrel[facing=up,open=false]")
    pc.put(3, 1, 1, "create:depot")
    pc.put(3, 3, 2, LAMPE); pc.put(4, 2, 3, "airain:weathered_airain_gauge[face=wall,facing=north]")
    return pc

def rues_et_abords(NS):
    return [rue(NS, "rue_rails", 13, True, False, 3, 5, (5, 11)), rue(NS, "rue_pavee", 13, False, True, 3, 5, (5, 11)),
            rue(NS, "rue_courte", 8, True, False, 3, 5, (6,)),
            rue(NS, "avenue", 19, True, False, 4, 10, (1, 9, 17)), rue(NS, "avenue_pavee", 19, False, True, 4, 10, (1, 9, 17)),
            carrefour(NS), barricade(NS), depot_caisses(NS), ferraille(NS), abri(NS)]
