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
    for (x, z, f) in ((W0 + 2, 2, "east"), (W0 + 3, 1, "south"), (W0 + 7, 2, "west"), (W0 + 2, 1, "north")):
        g.put(x, 3, z, r.choice(VALISES) % f)
    g.put(W0 + 2, 4, 2, VALISES[2] % "east")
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
    for (x, z, h) in ((8, 12, 2), (9, 12, 1), (10, 13, 1), (14, 12, 3), (15, 12, 2), (15, 13, 1), (21, 13, 2), (26, 12, 2),
                      (27, 12, 1), (36, 13, 2), (37, 13, 1), (42, 12, 1)):
        for y in range(2, 2 + h): g.put(x, y, z, r.choice(VALISES) % r.choice(("north", "east", "south", "west")))
    for x in (18, 19, 20): g.put(x, 2, 12, "create:industrial_iron_block" if x != 19 else "create:andesite_casing")
    g.put(18, 3, 12, VALISES[0] % "east"); g.put(20, 3, 12, VALISES[1] % "west")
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
