#!/usr/bin/env python3
"""Refonte des ruines isolées (3 déc. 2026) : atelier (petit et grand), réservoir, conduite, relais brisé.
Ossature et machines en airain patiné, murs et toits dans les matériaux du climat (bible : tempéré, désert, froid, savane).
usage : python3 generer_ruines.py <dossier pack>   (appelé par construire.sh après structures_plus.py)"""
import json, math, os, random, sys, zlib
ICI = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(ICI, '../lot29')); sys.path.insert(0, os.path.join(ICI, '../lot28')); sys.path.insert(0, os.path.join(ICI, '..'))
from commun import V, _h, patiner, poser_tourne
from pieces import Piece, coffre, VOID, AIR
from nbtlib import Compound, List, Int, String, Byte

PACK = sys.argv[1] if len(sys.argv) > 1 else "../../pack"
D = os.path.join(PACK, "kubejs/data/kubejs")
STRUCT = os.path.join(D, "structure")
APERCUS = {}            # nom -> Piece (pour les aperçus de contrôle)

# =============================================================================== matériaux (version tempérée)
STAGE = {"neuf": "", "exposed": "exposed_", "weathered": "weathered_", "oxidized": "oxidized_"}
ROLE = {"bloc": "airain_block", "cut": "cut_airain", "cisele": "chiseled_airain"}
MAT = {
    "mur": "minecraft:tuff_bricks", "mur2": "minecraft:polished_tuff", "socle": "minecraft:tuff",
    "brique": "minecraft:bricks", "gravats": "minecraft:mossy_cobblestone",
    "tuile": "minecraft:oxidized_cut_copper", "cuivre": "minecraft:weathered_copper", "cuivre2": "minecraft:oxidized_copper",
    "bois": "minecraft:spruce_planks", "poutre": "minecraft:stripped_spruce_log[axis=y]",
    "caisse": "minecraft:barrel[facing=up,open=false]",
    "fer": "create:industrial_iron_block", "fer2": "create:weathered_iron_block", "laiton": "create:brass_block",
    "barreaux": "airain:weathered_airain_bars", "ardoise": "minecraft:deepslate_bricks", "ardoise2": "minecraft:polished_deepslate",
    "boue": "minecraft:mud", "gravier": "minecraft:gravel", "terre": "minecraft:coarse_dirt",
    "huile": "minecraft:smooth_basalt", "huile2": "minecraft:coal_block",
    "calcite": "minecraft:calcite", "ame": "minecraft:soul_soil", "sculk": "minecraft:sculk",
    "cristal": "minecraft:amethyst_block", "isolant": "minecraft:white_terracotta", "verre": "minecraft:glass",
    "air": AIR,
}

def etat(m):
    """Matériau abstrait -> état de bloc ; '=...' : état brut ; 'etage:role' : airain patiné."""
    if m.startswith("="): return m[1:]
    if ":" in m and m.split(":")[0] in STAGE:
        e, r = m.split(":"); return "airain:" + STAGE[e] + ROLE[r]
    return MAT[m]

def vers_piece(nom, v, speciaux=None):
    """Voxels -> pièce ; y = 0 du modèle devient la couche posée à la surface. Renvoie (pièce, profondeur sous y = 0)."""
    xs = [p[0] for p in v]; ys = [p[1] for p in v]; zs = [p[2] for p in v]
    x0, y0, z0 = min(xs), min(ys), min(zs)
    pc = Piece("kubejs:ruines/" + nom, max(xs) - x0 + 1, max(ys) - y0 + 2, max(zs) - z0 + 1, fond=VOID)
    for (x, y, z), m in v.items():
        pc.put(x - x0, y - y0, z - z0, etat(m))
    for (x, y, z), (s, n) in (speciaux or {}).items():
        pc.put(x - x0, y - y0, z - z0, s, n)
    pc.origine = (x0, y0, z0)
    return pc, -y0

# ------------------------------------------------------------------------------- toit à demi-pente (escaliers et blocs)
def toit(v, x0, x1, zc, demi, y0, garder=lambda x, z: True, mat="tuile"):
    """Toit à deux pans le long de x, faîtage en z = zc : un escalier puis un bloc, en montant d'un tous les deux."""
    esc = "=minecraft:oxidized_cut_copper_stairs[facing=%s,half=bottom,shape=straight,waterlogged=false]" if mat == "tuile" else mat
    for x in range(x0, x1 + 1):
        for z in range(zc - demi, zc + demi + 1):
            if not garder(x, z): continue
            k = demi - abs(z - zc)                     # 0 à l'avant-toit, demi au faîtage
            y = y0 + k // 2
            if z == zc or k % 2: v[(x, y, z)] = mat
            else: v[(x, y, z)] = esc % ("south" if z > zc else "north") if mat == "tuile" else mat

# ------------------------------------------------------------------------------- débris autour
def gravats(v, x0, x1, z0, z1, n, graine=1):
    for k in range(n):
        x = x0 + int(_h(k, 1, graine, 3) * (x1 - x0)); z = z0 + int(_h(k, 2, graine, 3) * (z1 - z0))
        h = 1 + int(_h(k, 3, graine, 3) * 2)
        for y in range(1, h + 1):
            r = _h(x, y, z, 5)
            v.setdefault((x, y, z), "bloc" if r < .35 else "mur" if r < .7 else "gravats")

def vider(v, x0, x1, y0, y1, z0, z1):
    """Air dans les volumes intérieurs : le terrain ne remplit pas les salles."""
    for x in range(x0, x1 + 1):
        for y in range(y0, y1 + 1):
            for z in range(z0, z1 + 1):
                v.setdefault((x, y, z), "air")

def enseigne(texte, face):
    lignes = ['""', json.dumps({"text": texte}), '""', '""']
    txt = lambda L: Compound({"messages": List[String]([String(l) for l in L]), "color": String("black"), "has_glowing_text": Byte(0)})
    return ("minecraft:spruce_wall_sign[facing=%s,waterlogged=false]" % face,
            Compound({"id": String("minecraft:sign"), "is_waxed": Byte(1), "front_text": txt(lignes), "back_text": txt(['""'] * 4)}))

# =============================================================================== GRAND ATELIER (l'atelier 12 des pages)
def atelier_grand():
    v = V(); sp = {}
    X0, X1, Z0, Z1, H = -16, 16, -10, 10, 12
    # dalle : bordure d'airain ciselé, sol de pierre du climat
    for x in range(X0 - 1, X1 + 2):
        for z in range(Z0 - 1, Z1 + 2):
            v[(x, 0, z)] = "cisele" if x in (X0 - 1, X1 + 1) or z in (Z0 - 1, Z1 + 1) else "mur2"
    # murs longs : pilastres d'airain tous les 8, murs du climat, hautes fenêtres grillagées ; angle nord-est effondré
    for x in range(X0, X1 + 1):
        for z in (Z0, Z1):
            for y in range(1, H + 1):
                pil = (x - X0) % 8 == 0
                fen = not pil and 3 <= y <= 9 and (x - X0) % 8 in (3, 4, 5)
                if z == Z0 and x > 4 and y > 3 + int(5 * _h(x, 0, 0, 2)) - (x - 4) // 2: continue
                if pil or y == H: v[(x, y, z)] = "cut"
                elif fen: v[(x, y, z)] = "barreaux" if _h(x, y, z, 7) < .45 else "air"
                else: v[(x, y, z)] = "socle" if y == 1 else "mur"
    # pignons : pilastres tous les 10, grande porte à l'ouest
    for z in range(Z0, Z1 + 1):
        for x in (X0, X1):
            for y in range(1, H + 1):
                if x == X0 and abs(z) <= 2 and y <= 6: continue
                v[(x, y, z)] = "cut" if (z - Z0) % 10 == 0 or y == H else ("socle" if y == 1 else "mur")
    for z in range(-2, 3): v[(X0, 7, z)] = "cisele"                     # linteau
    sp[(X0 - 1, 9, 0)] = enseigne("ATELIER 12", "west")
    # fermes de toit en treillis d'airain ; la couverture ne tient plus que sur la moitié ouest
    for x in range(X0, X1 + 1, 8):
        v.ligne((x, H + 1, Z0), (x, H + 6, 0), .5, "bloc"); v.ligne((x, H + 6, 0), (x, H + 1, Z1), .5, "bloc")
        v.ligne((x, H + 1, Z0), (x, H + 1, Z1), .5, "cut")
    toit(v, X0 - 1, 1, 0, 11, H + 1, garder=lambda x, z: _h(x, z, 0, 8) < .86 - max(0, x + 4) * .1)
    v.ligne((6, H + 3, Z1), (12, 1, -4), .6, "bloc")                    # poutre effondrée en travers
    # cheminée de briques cerclée d'airain, tête cassée
    for y in range(1, 30):
        for x in range(X1 - 3, X1 + 1):
            for z in range(Z1 - 3, Z1 + 1):
                if (x in (X1 - 3, X1) or z in (Z1 - 3, Z1)) and not (y > 26 and _h(x, y, z, 4) < .5):
                    v[(x, y, z)] = "cisele" if y % 7 == 0 else "brique"
    # la chaudière, froide (« je garde la chaudière chaude, au cas où »), et son carneau vers la cheminée
    v.cylindre('z', (10, 3), 2.4, -7, -1, "fer")
    for z in (-7, -1): v.cylindre('z', (10, 3), 2.6, z, z, "cisele")
    v[(10, 3, -8)] = "=minecraft:iron_trapdoor[facing=north,half=bottom,open=false,powered=false,waterlogged=false]"
    v.ligne((10, 6, -2), (10, 8, 4), .5, "fer"); v.ligne((10, 8, 4), (13, 8, 8), .5, "fer")
    # machines mortes : grand volant, presse, arbre de transmission sous le plafond
    for a in range(0, 360, 4):
        for r in (5, 6): v.mettre(-8 + r * math.cos(math.radians(a)), 7 + r * math.sin(math.radians(a)), 4, "fer")
    for k in range(6):
        a = k * math.pi / 3; v.ligne((-8, 7, 4), (-8 + 5 * math.cos(a), 7 + 5 * math.sin(a), 4), .4, "laiton")
    v.boite(-10, -6, 1, 2, 2, 6, "fer")
    v.boite(2, 6, 1, 9, 2, 6, "fer"); v.boite(1, 7, 10, 11, 1, 7, "cut"); v.boite(3, 5, 5, 6, 3, 5, "laiton")
    for x in range(X0 + 1, X1): v[(x, H - 2, -3)] = "=create:shaft[axis=x]"
    for x in range(X0 + 2, X1, 6): v[(x, H - 1, -3)] = "laiton"
    v[(-8, H - 2, -3)] = "=create:large_cogwheel[axis=x]"
    for (x, z, h) in [(-14, -8, 2), (-13, -8, 1), (-14, -7, 1), (13, 2, 2), (14, 3, 1)]:
        for y in range(1, h + 1): v[(x, y, z)] = "caisse"
    v.boite(-4, 0, 1, 1, -8, -8, "bois"); v[(-2, 1, -7)] = "=minecraft:crafting_table"
    # l'ouvrier-automate effondré contre la presse, la tête sur la poitrine
    v.boite(0, 1, 1, 1, 2, 3, "cisele"); v.boite(0, 1, 2, 4, 1, 1, "cisele")
    v[(0, 5, 1)] = "cut"; v[(1, 5, 1)] = "=minecraft:redstone_lamp[lit=false]"
    # la cave : trappe dans le plancher, échelle, étagères, coffre
    v.boite(-14, -5, -6, -1, -8, -1, "ardoise", creux=True)
    vider(v, -13, -6, -5, -2, -7, -2)
    for x in range(-13, -5): v[(x, -6, -4)] = "ardoise2"
    for y in range(-5, 0): v[(-6, y, -4)] = "=minecraft:ladder[facing=west,waterlogged=false]"
    v[(-6, -1, -4)] = "=minecraft:ladder[facing=west,waterlogged=false]"
    v[(-6, 0, -4)] = "=minecraft:spruce_trapdoor[facing=west,half=top,open=false,powered=false,waterlogged=false]"
    for x in range(-13, -8): v[(x, -3, -7)] = "=minecraft:spruce_slab[type=top,waterlogged=false]"
    v[(-13, -5, -7)] = "caisse"; v[(-12, -5, -7)] = "caisse"; v[(-10, -2, -7)] = "=minecraft:cobweb"
    sp[(-11, -5, -6)] = coffre("kubejs:chests/ruine_atelier", "south")
    gravats(v, 4, 22, -18, -11, 26, 3); gravats(v, -22, -18, -14, 14, 10, 4)
    vider(v, X0 + 1, X1 - 1, 1, H + 6, Z0 + 1, Z1 - 1)
    return V(patiner(v, sol=0, haut=7, trous=.04)), sp

# =============================================================================== PETIT ATELIER (un atelier de quartier)
def atelier_petit(numero, avec_coffre):
    v = V(); sp = {}
    X0, X1, Z0, Z1, H = -6, 6, -5, 5, 6
    for x in range(X0, X1 + 1):
        for z in range(Z0, Z1 + 1): v[(x, 0, z)] = "cisele" if x in (X0, X1) or z in (Z0, Z1) else "mur2"
    for x in range(X0, X1 + 1):
        for z in range(Z0, Z1 + 1):
            if not (x in (X0, X1) or z in (Z0, Z1)): continue
            for y in range(1, H + 1):
                if x > 2 and z == Z0 and y > 2 + (X1 - x) // 1: continue               # l'angle nord-est s'est effondré
                if z == Z1 and abs(x) <= 1 and y <= 3: continue                         # porte au sud
                if z == Z1 and abs(x) == 4 and 2 <= y <= 4: v[(x, y, z)] = "barreaux"; continue
                pil = x in (X0, 0, X1) and z in (Z0, Z1) or z == 0 and x in (X0, X1)
                v[(x, y, z)] = "cut" if pil or y == H else ("socle" if y == 1 else "mur")
    for x in range(-1, 2): v[(x, 4, Z1)] = "cisele"
    sp[(0, 5, Z1 + 1)] = enseigne("ATELIER %d" % numero, "south")
    # pignons et toit, à moitié tombé dans l'atelier
    for z in range(Z0, Z1 + 1):
        for x in (X0, X1):
            for y in range(H + 1, H + 1 + (6 - abs(z)) // 2): v[(x, y, z)] = "mur"
    toit(v, X0 - 1, X1 + 1, 0, 6, H + 1, garder=lambda x, z: not (x > 0 and z < 1) and _h(x, z, 3, 8) < .9)
    for x in range(1, 6):
        for z in range(-4, 0):
            if _h(x, z, 5, 3) < .55: v[(x, 1 + (z + 4) // 2, z)] = "tuile"                  # le pan nord, effondré
    v.ligne((0, H + 3, 0), (5, 1, -3), .5, "bloc")
    # établi, petit tour d'usinage mort, tonneaux
    v.boite(-5, -3, 1, 1, -4, -4, "bois"); v[(-4, 1, -3)] = "=minecraft:crafting_table"
    v[(-5, 1, 2)] = "fer"; v[(-4, 1, 2)] = "=create:shaft[axis=x]"; v[(-3, 1, 2)] = "=create:cogwheel[axis=x]"; v[(-2, 1, 2)] = "fer"
    v[(-5, 2, 2)] = "=create:andesite_casing"
    v[(5, 1, 4)] = "caisse"; v[(4, 1, 4)] = "caisse"; v[(5, 2, 4)] = "caisse"
    v[(-5, 3, -1)] = "=minecraft:cobweb"
    if avec_coffre: sp[(-5, 1, 4)] = coffre("kubejs:chests/ruine_atelier", "east")
    else: v[(-5, 1, 4)] = "=minecraft:barrel[facing=east,open=false]"
    gravats(v, 3, 11, -9, -5, 9, 7)
    vider(v, X0 + 1, X1 - 1, 1, H + 3, Z0 + 1, Z1 - 1)
    return V(patiner(v, sol=0, haut=5, trous=.03)), sp

# =============================================================================== RÉSERVOIR (château d'eau de la voie ferrée)
def reservoir():
    v = V(); sp = {}
    for sx in (-3, 3):
        for sz in (-3, 3):
            for y in range(1, 15): v[(sx, y, sz)] = "cut"
            v.boite(sx - 1, sx + 1, 0, 0, sz - 1, sz + 1, "socle")
    for y0 in (1, 8):
        for s in (-3, 3):
            v.ligne((-3, y0, s), (3, y0 + 6, s), .4, "bloc"); v.ligne((s, y0, -3), (s, y0 + 6, 3), .4, "bloc")
    v.boite(-4, 4, 15, 15, -4, 4, "bois")
    for z in range(-4, 5): v[(-4, 16, z)] = "cisele" if z % 2 == 0 else "=minecraft:spruce_fence"
    for y in range(1, 15): v[(4, y, 3)] = "=minecraft:ladder[facing=east,waterlogged=false]"
    v[(4, 15, 3)] = "=minecraft:ladder[facing=east,waterlogged=false]"
    # la manche à eau qui pend encore, et les colliers de la cuve restés en haut
    v.ligne((0, 15, -4), (0, 9, -8), .5, "laiton")
    for a in range(0, 200, 10): v.mettre(4.5 * math.cos(math.radians(a)), 16, 4.5 * math.sin(math.radians(a)), "cisele")
    # la cuve tombée : cuivre cerclé d'airain, couchée de travers et éventrée
    cuve = V()
    cuve.cylindre('x', (0, 0), 4.5, -6, 6, "cuivre", r_in=3.4)
    for x in (-5, 0, 5): cuve.cylindre('x', (0, 0), 5, x, x, "cisele", r_in=4.4)
    for (x, y, z) in list(cuve):
        if x > 1 and y > 0 and z > -1 and _h(x, y, z, 4) < .7: del cuve[(x, y, z)]
        elif cuve[(x, y, z)] == "cuivre" and _h(x, y, z, 6) < .35: cuve[(x, y, z)] = "cuivre2"
    poser_tourne(v, cuve, (11, 5, 6), tangage=math.radians(8), lacet=math.radians(70))
    for p in [p for p in v if p[1] < 1 and v[p] not in ("socle",)]: del v[p]
    # boue là où l'eau a coulé ; voie envahie, quai et caisse du chef de gare
    for x in range(-2, 16):
        for z in range(10, 18):
            if math.hypot(x - 7, (z - 13) * 1.3) < 6 + 2 * _h(x, z, 0, 3): v[(x, 0, z)] = "boue"
    for x in range(-12, 18):
        if _h(x, 0, 3, 5) < .85:
            for z in (-10, -7): v[(x, 0, z)] = "gravier"; v[(x, 1, z)] = "=minecraft:rail[shape=east_west,waterlogged=false]"
            if x % 2 == 0:
                for z in (-9, -8): v[(x, 0, z)] = "=minecraft:stripped_spruce_log[axis=z]"
    v.boite(-12, 6, 0, 1, -16, -13, "mur2"); v.boite(-12, 6, 1, 1, -13, -13, "cisele")
    for x in (-11, -3, 5):
        for y in (2, 3, 4): v[(x, y, -16)] = "cut"
        v[(x, 5, -16)] = "=airain:weathered_airain_lantern"
    v[(-8, 2, -15)] = "caisse"; v[(-7, 2, -15)] = "caisse"; v[(-8, 3, -15)] = "caisse"
    sp[(-6, 2, -15)] = coffre("kubejs:chests/ruine_reservoir", "north")
    return V(patiner(v, sol=0, haut=8, trous=.05)), sp

# =============================================================================== CONDUITE (orientée vers la cité la plus proche par le mod)
def conduite():
    v = V(); sp = {}
    L = 17
    for x in range(-L, L + 1, 7):
        for y in range(1, 7): v[(x, y, 0)] = "cut"
        v.boite(x, x, 7, 7, -2, 2, "cisele"); v.boite(x - 1, x + 1, 0, 0, -1, 1, "socle")
    for x in range(-L - 3, L + 4):
        if -3 <= x <= 5: continue
        for (dy, dz) in ((0, 0), (1, 0), (0, 1), (1, 1)): v[(x, 8 + dy, -1 + dz)] = "cuivre" if _h(x, dy, dz, 2) < .7 else "cuivre2"
        if x % 7 == 3: v.boite(x, x, 7, 10, -2, 1, "cisele")
    v.ligne((5, 8, 0), (-2, 1, 3), .9, "cuivre")
    # vanne et manomètre figés près de la rupture
    for a in range(0, 360, 30): v.mettre(-5, 11 + 1.6 * math.sin(math.radians(a)), 1.6 * math.cos(math.radians(a)), "laiton")
    v[(-5, 10, 0)] = "fer"; v[(7, 10, -1)] = "verre"; v[(7, 10, 0)] = "laiton"
    # huile séchée sous la rupture ; le campement d'un voyageur à l'abri d'un tronçon
    for x in range(-4, 7):
        for z in range(-3, 5):
            if math.hypot(x - 1, z) < 3.5 + _h(x, z, 0, 2): v[(x, 0, z)] = "huile2" if _h(x, z, 1, 2) < .25 else "huile"
    v[(12, 1, 3)] = "=minecraft:campfire[facing=north,lit=false,signal_fire=false,waterlogged=false]"
    v[(11, 1, 4)] = "=minecraft:stripped_spruce_log[axis=x]"; v[(13, 1, 5)] = "=minecraft:stripped_spruce_log[axis=z]"
    v[(14, 1, 3)] = "=minecraft:white_carpet"; v[(15, 1, 3)] = "=minecraft:white_carpet"
    return V(patiner(v, sol=0, haut=6, trous=.03)), sp

# =============================================================================== RELAIS BRISÉ (relais de transfert n°9)
def relais():
    v = V(); sp = {}
    H = 24
    def d(y): return 4 - 2.2 * y / H
    # sol froid autour de la rupture : calcite, terre des âmes, sculk
    for x in range(-14, 28):
        for z in range(-18, 18):
            dd = math.hypot(x - 6, z)
            if dd < 15 + 4 * _h(x, z, 0, 6):
                r = _h(x, z, 3, 2)
                v[(x, 0, z)] = "ame" if r < .25 else "sculk" if r < .38 else "calcite"
    # le pylône de transfert en treillis, deux consoles à isolateurs
    for y in range(0, H + 1):
        for sx in (-1, 1):
            for sz in (-1, 1): v.mettre(sx * d(y), y, sz * d(y), "cut")
    for y0 in range(0, H, 6):
        a0, a1 = d(y0), d(y0 + 6)
        for s in (-1, 1):
            v.ligne((-a0, y0, s * a0), (a1, y0 + 6, s * a1), .4, "bloc"); v.ligne((s * a0, y0, -a0), (s * a1, y0 + 6, a1), .4, "bloc")
    for yc, L in ((H - 7, 8), (H, 5)):
        v.ligne((-L, yc, 0), (L, yc, 0), .5, "cisele")
        for x in (-L, L):
            for k in range(1, 4): v[(x, yc - k, 0)] = "isolant"
    v[(0, H + 1, 0)] = "=minecraft:lightning_rod[facing=up,powered=false,waterlogged=false]"
    # la bobine de transfert au pied, éventrée du côté de la rupture
    v.cylindre('y', (0, 0), 3, 1, 7, "laiton", r_in=1.5)
    for y in (2, 5): v.cylindre('y', (0, 0), 3.6, y, y, "cisele")
    for y in range(3, 7):
        for x in (2, 3, 4):
            for z in (0, 1): v.pop((x, y, z), None)
    for y in range(1, 8): v[(0, y, 0)] = "=minecraft:chain[axis=y,waterlogged=false]"
    # la ligne : à l'ouest encore tendue vers le pylône voisin ; à l'est rompue, les câbles retombés au sol
    v.ligne((-8, H - 10, 0), (-28, 9, 3), .3, "=airain:weathered_airain_chain[axis=x]")
    for y in range(1, 10): v[(-28, y, 3)] = "cut"
    v.ligne((-31, 10, 3), (-25, 10, 3), .4, "cisele"); v[(-28, 0, 3)] = "socle"
    v.ligne((8, H - 10, 0), (14, 1, 3), .3, "fer"); v.ligne((14, 1, 3), (26, 1, -2), .3, "fer")
    v.ligne((5, H - 3, 0), (11, 1, -6), .3, "fer")
    for y in range(1, 5): v[(24, y, -7)] = "cut"
    v.ligne((24, 5, -7), (27, 1, -12), .6, "bloc")
    # les cristaux de l'Écho poussent sur le métal (récoltables : fragments de résonance)
    cristaux = {}
    for (x, y, z), m in sorted(v.items()):
        if m not in ("cut", "bloc", "cisele", "laiton", "fer") or math.hypot(x - 6, z) > 20 or _h(x, y, z, 21) > .09: continue
        for dx, dy, dz, f in ((0, 1, 0, "up"), (1, 0, 0, "east"), (0, 0, 1, "south"), (-1, 0, 0, "west"), (0, 0, -1, "north")):
            q = (x + dx, y + dy, z + dz)
            if q not in v and q not in cristaux:
                cristaux[q] = "=minecraft:%s[facing=%s,waterlogged=false]" % ("amethyst_cluster" if _h(x, y, z, 5) < .6 else "large_amethyst_bud", f); break
    for k in range(8):
        cx, cz = 6 + 12 * (_h(k, 1, 7, 2) - .5) * 2, 12 * (_h(k, 2, 7, 2) - .5) * 2
        h = 1 + int(_h(k, 3, 7, 2) * 3)
        for y in range(1, h + 1): v.mettre(cx, y, cz, "cristal")
        cristaux[(int(round(cx)), h + 1, int(round(cz)))] = "=minecraft:amethyst_cluster[facing=up,waterlogged=false]"
    for q, m in cristaux.items(): v.setdefault(q, m)
    for (x, z) in ((-4, 6), (11, 5), (4, -9), (15, -6), (9, 12)):
        v[(x, 0, z)] = "ame"; v[(x, 1, z)] = "=minecraft:soul_fire"
    for (x, z) in ((-6, 3), (2, -7), (17, 9)): v[(x, 1, z)] = "=ars_nouveau:sourcestone"
    # le poste de contrôle (airain : bâtiment du réseau) : pupitre « Incident », coffre, armoire de relais éteinte
    bx0, bx1, bz0, bz1 = -20, -11, -14, -6
    for x in range(bx0, bx1 + 1):
        for z in range(bz0, bz1 + 1):
            v[(x, 0, z)] = "cisele" if x in (bx0, bx1) or z in (bz0, bz1) else "=minecraft:polished_deepslate"
            if x in (bx0, bx1) or z in (bz0, bz1):
                for y in range(1, 6):
                    if z == bz1 and abs(x + 15) <= 1 and y <= 3: continue
                    fen = 3 <= y <= 4 and (x - bx0) % 3 == 1 and z in (bz0, bz1)
                    v[(x, y, z)] = "barreaux" if fen else ("cut" if (x in (bx0, bx1) and z in (bz0, bz1)) or y == 5 else "bloc")
            if _h(x, z, 2, 3) < .75: v[(x, 6, z)] = "=airain:weathered_airain_slab[type=bottom,waterlogged=false]"
    vider(v, bx0 + 1, bx1 - 1, 1, 5, bz0 + 1, bz1 - 1)
    for x in range(bx0 + 1, bx0 + 5):
        v[(x, 1, bz0 + 1)] = "=create:andesite_casing"
        v[(x, 2, bz0 + 1)] = "=minecraft:lever[face=floor,facing=south,powered=%s]" % ("true" if x == bx0 + 3 else "false")
    v[(bx0 + 1, 3, bz0 + 1)] = "=minecraft:waxed_oxidized_copper_bulb[lit=false,powered=false]"
    v.boite(bx1 - 1, bx1 - 1, 1, 4, bz0 + 1, bz0 + 3, "laiton")
    v[(bx1 - 2, 3, bz0 + 2)] = "=minecraft:cobweb"
    rapport = Compound({"id": String("minecraft:written_book"), "count": Int(1), "components": Compound({
        "minecraft:written_book_content": Compound({"title": String("Incident"), "author": String("Contrôle"),
            "pages": List[String]([String(json.dumps({"translate": "airain.relais.p%d" % i})) for i in (1, 2, 3)])}),
        "minecraft:custom_data": Compound({"airain_doc": String("incident")})})})
    sp[(bx0 + 4, 1, bz0 + 4)] = ("minecraft:lectern[facing=south,has_book=true,powered=false]",
                                 Compound({"id": String("minecraft:lectern"), "Book": rapport, "Page": Int(0)}))
    sp[(bx0 + 1, 1, bz1 - 1)] = coffre("kubejs:chests/relais_brise", "east")
    v.ligne((bx1 + 1, 1, bz0 + 3), (-3, 1, -2), .2, "=minecraft:chain[axis=x,waterlogged=false]")
    return V(patiner(v, sol=0, haut=12, trous=.05)), sp

# =============================================================================== climats (même table que avant_poste.py, plus les pièces en bois)
CLIMATS = {
 "desert": {"minecraft:tuff_bricks": "minecraft:cut_sandstone", "minecraft:polished_tuff": "minecraft:smooth_sandstone",
            "minecraft:tuff": "minecraft:sandstone", "minecraft:mossy_cobblestone": "minecraft:orange_terracotta",
            "minecraft:coarse_dirt": "minecraft:sand", "minecraft:gravel": "minecraft:sand", "minecraft:mud": "minecraft:sand",
            "minecraft:bricks": "minecraft:terracotta", "minecraft:spruce_planks": "minecraft:jungle_planks",
            "minecraft:spruce_slab": "minecraft:jungle_slab", "minecraft:spruce_trapdoor": "minecraft:jungle_trapdoor",
            "minecraft:stripped_spruce_log": "minecraft:stripped_jungle_log", "minecraft:spruce_fence": "minecraft:jungle_fence",
            "minecraft:spruce_wall_sign": "minecraft:jungle_wall_sign"},
 "froid": {"minecraft:tuff_bricks": "minecraft:stone_bricks", "minecraft:polished_tuff": "minecraft:polished_andesite",
           "minecraft:tuff": "minecraft:cobblestone", "minecraft:mossy_cobblestone": "minecraft:cracked_stone_bricks",
           "minecraft:coarse_dirt": "minecraft:snow_block", "minecraft:mud": "minecraft:packed_ice"},
 "savane": {"minecraft:tuff_bricks": "minecraft:mud_bricks", "minecraft:polished_tuff": "minecraft:packed_mud",
            "minecraft:tuff": "minecraft:mud_bricks", "minecraft:mossy_cobblestone": "minecraft:packed_mud",
            "minecraft:mud": "minecraft:coarse_dirt", "minecraft:bricks": "minecraft:mud_bricks",
            "minecraft:spruce_planks": "minecraft:acacia_planks", "minecraft:spruce_slab": "minecraft:acacia_slab",
            "minecraft:spruce_trapdoor": "minecraft:acacia_trapdoor", "minecraft:stripped_spruce_log": "minecraft:stripped_acacia_log",
            "minecraft:spruce_fence": "minecraft:acacia_fence", "minecraft:spruce_wall_sign": "minecraft:acacia_wall_sign"},
}
SENS = {"desert": 2, "froid": -1, "savane": 1}
def convertir(e, table):
    nom, _, props = e.partition("[")
    if nom in table:
        n2 = table[nom]; return n2 if "[" in n2 or not props else n2 + "[" + props
    return e
def patine_cuivre(e, sens, h):
    """Le climat use le cuivre : le désert le brûle, la savane le dore, le froid humide le verdit."""
    nom = e.split("[")[0]
    if "copper" not in nom or "airain:" in nom or "bulb" in nom: return e
    if sens == 2:
        if "weathered_" in e: return e.replace("weathered_", "exposed_", 1)
        if "oxidized_" in e: return e.replace("oxidized_", "exposed_" if h < .7 else "weathered_", 1)
    if sens == 1:
        if "weathered_" in e and h < .75: return e.replace("weathered_", "exposed_", 1)
        if "oxidized_" in e: return e.replace("oxidized_", "weathered_", 1)
    if sens < 0:
        if "exposed_" in e: return e.replace("exposed_", "weathered_", 1)
        if "weathered_" in e and h < .5: return e.replace("weathered_", "oxidized_", 1)
    return e
NEIGE_NON = ("slab[type=bottom", "stairs", "bars", "chain", "campfire", "trapdoor", "rail", "ladder", "carpet", "cogwheel", "shaft",
             "lantern", "structure_void", "air", "ice", "lootr", "sign", "lectern", "rod", "snow", "fence", "lever", "amethyst",
             "soul_fire", "vine", "cobweb", "lamp", "bulb")
def enneiger(pc):
    sx, sy, sz = pc.size
    for x in range(sx):
        for z in range(sz):
            for y in range(sy - 2, -1, -1):
                s, n = pc.B[(x, y, z)]
                if s in (VOID, AIR): continue
                if not any(k in s for k in NEIGE_NON) and pc.B[(x, y + 1, z)][0] in (VOID, AIR):
                    pc.B[(x, y + 1, z)] = ("minecraft:snow[layers=%d]" % (1 + (x * 7 + z * 3) % 2), None)
                break

def lierre(pc, p, graine):
    """Du lierre pend des murs exposés, attaché par sa face (survit aux mises à jour)."""
    sx, sy, sz = pc.size
    plein = lambda s: s not in (VOID, AIR) and not any(k in s for k in NEIGE_NON)
    for (x, y, z), (s, n) in list(pc.B.items()):
        if y < 3 or not plein(s): continue
        for dx, dz, face in ((1, 0, "west"), (-1, 0, "east"), (0, 1, "north"), (0, -1, "south")):
            if _h(x * 3 + dx, y, z * 3 + dz, graine) > p: continue
            for k in range(0, 2 + int(_h(x, z, y, graine + 1) * 6)):
                q = (x + dx, y - k, z + dz)
                if q not in pc.B or pc.B[q][0] != VOID or y - k < 1 or not plein(pc.get(x, y - k, z)): break
                pc.B[q] = ("minecraft:vine[%s=true]" % face, None)

def variantes(nom, v, sp, p_lierre=.05):
    """Écrit la version tempérée et ses trois climats ; renvoie la profondeur sous le sol."""
    base, prof = vers_piece(nom + "_tempere", v, sp)
    graine = zlib.crc32(nom.encode()) % 997
    lierre(base, p_lierre, graine)
    out = [base]
    for clim, table in CLIMATS.items():
        sx, sy, sz = base.size
        pc = Piece("kubejs:ruines/%s_%s" % (nom, clim), sx, sy + (1 if clim == "froid" else 0), sz, fond=VOID)
        for k, (st, n) in base.B.items():
            if st.startswith("minecraft:vine") and clim != "froid" and (clim == "desert" or _h(*k, 31) < .7):
                st = VOID
            h = random.Random(zlib.crc32(("%s:%d:%d:%d" % ((nom,) + k)).encode())).random()
            pc.B[k] = (patine_cuivre(convertir(st, table), SENS[clim], h), n)
        if clim == "froid": enneiger(pc)
        out.append(pc)
    for pc in out:
        pc.ecrire(STRUCT); APERCUS[pc.nom.split("/")[-1]] = pc
    return prof

# =============================================================================== écriture des pièces
PROF = {}
v, sp = atelier_grand(); PROF["atelier_grand"] = variantes("atelier_grand", v, sp, .04)
for num, coffre_ok, suffixe in ((7, True, ""), (31, False, "_vide")):
    v, sp = atelier_petit(num, coffre_ok); PROF["atelier_petit"] = variantes("atelier_petit" + suffixe, v, sp)
v, sp = reservoir(); PROF["reservoir"] = variantes("reservoir", v, sp, .06)
v, sp = conduite(); PROF["conduite"] = variantes("conduite", v, sp, .07)
v, sp = relais(); pc, PROF["relais"] = vers_piece("relais_brise", v, sp)
pc.ecrire(STRUCT); APERCUS["relais_brise"] = pc
# l'ancienne pièce du relais garde son nom (relais_brise.nbt) : c'est la nouvelle qui le reprend
print("profondeurs :", PROF)

# =============================================================================== worldgen
def w(rel, obj):
    f = os.path.join(D, rel); os.makedirs(os.path.dirname(f), exist_ok=True)
    json.dump(obj, open(f, "w"), indent=2, ensure_ascii=False)
BIOMES = {
 "tempere": ["plains", "sunflower_plains", "swamp", "forest", "flower_forest", "birch_forest", "old_growth_birch_forest",
             "dark_forest", "meadow", "cherry_grove", "windswept_hills", "windswept_gravelly_hills", "windswept_forest",
             "jungle", "sparse_jungle", "bamboo_jungle"],
 "desert": ["desert", "badlands", "eroded_badlands", "wooded_badlands"],
 "froid": ["snowy_plains", "ice_spikes", "taiga", "snowy_taiga", "old_growth_pine_taiga", "old_growth_spruce_taiga", "grove", "snowy_slopes"],
 "savane": ["savanna", "savanna_plateau", "windswept_savanna"]}
for c, bs in BIOMES.items(): w("tags/worldgen/biome/ruines_%s.json" % c, {"values": ["minecraft:" + b for b in bs]})
el = lambda loc, poids=1: {"weight": poids, "element": {"element_type": "minecraft:single_pool_element", "location": loc,
                                                         "processors": "kubejs:ruine_usure", "projection": "rigid"}}
def jigsaw(nom, pool, biomes, prof):
    w("worldgen/structure/%s.json" % nom, {"type": "minecraft:jigsaw", "biomes": biomes, "step": "surface_structures",
      "spawn_overrides": {}, "terrain_adaptation": "beard_thin", "start_pool": pool, "size": 1,
      "start_height": {"absolute": -1 - prof}, "project_start_to_heightmap": "WORLD_SURFACE_WG",
      "max_distance_from_center": 80, "use_expansion_hack": False})
# les identifiants d'origine restent ceux du climat tempéré (prédicat d'ambiance, atlas, quêtes)
IDS = []
for c in BIOMES:
    suf = "" if c == "tempere" else "_" + c
    # atelier : trois petits pour un grand ; le grand a toujours sa cave et son coffre
    w("worldgen/template_pool/ruines/atelier%s.json" % suf, {"fallback": "minecraft:empty", "elements": [
        el("kubejs:ruines/atelier_petit_%s" % c, 3), el("kubejs:ruines/atelier_petit_vide_%s" % c, 3)]})
    w("worldgen/template_pool/ruines/atelier_grand%s.json" % suf, {"fallback": "minecraft:empty", "elements": [
        el("kubejs:ruines/atelier_grand_%s" % c)]})
    w("worldgen/template_pool/ruines/reservoir%s.json" % suf, {"fallback": "minecraft:empty", "elements": [el("kubejs:ruines/reservoir_%s" % c)]})
    jigsaw("ruine_atelier" + suf, "kubejs:ruines/atelier" + suf, "#kubejs:ruines_" + c, PROF["atelier_petit"])
    jigsaw("ruine_atelier_grand" + suf, "kubejs:ruines/atelier_grand" + suf, "#kubejs:ruines_" + c, PROF["atelier_grand"])
    jigsaw("ruine_reservoir" + suf, "kubejs:ruines/reservoir" + suf, "#kubejs:ruines_" + c, PROF["reservoir"])
    # conduite : structure du mod qui la tourne vers la cité mécanique la plus proche
    gab = ["kubejs:ruines/conduite_%s" % c] + (["kubejs:ruines/conduite_rompue"] if c == "tempere" else [])
    w("worldgen/structure/ruine_conduite%s.json" % suf, {"type": "airain:orientee", "biomes": "#kubejs:ruines_" + c,
      "step": "surface_structures", "spawn_overrides": {}, "terrain_adaptation": "beard_thin",
      "templates": gab, "processors": "kubejs:ruine_usure", "toward": "kubejs:cites_mecaniques", "offset_y": -1 - PROF["conduite"]})
    IDS += [("ruine_atelier" + suf, 4), ("ruine_atelier_grand" + suf, 1), ("ruine_reservoir" + suf, 2), ("ruine_conduite" + suf, 2)]
w("worldgen/template_pool/ruines/conduite.json", {"fallback": "minecraft:empty", "elements": [el("kubejs:ruines/conduite_tempere")]})
w("worldgen/structure_set/ruines_isolees.json", {"structures": [{"structure": "kubejs:" + n, "weight": p} for n, p in IDS],
  "placement": {"type": "minecraft:random_spread", "spacing": 26, "separation": 10, "salt": 1793462,
                "exclusion_zone": {"other_set": "kubejs:avant_postes", "chunk_count": 4}}})
w("worldgen/template_pool/ruines/relais.json", {"fallback": "minecraft:empty", "elements": [
    {"weight": 1, "element": {"element_type": "minecraft:single_pool_element", "location": "kubejs:ruines/relais_brise",
                              "processors": "minecraft:empty", "projection": "rigid"}}]})
jigsaw("relais_brise", "kubejs:ruines/relais", "#kubejs:ruines_isolees", PROF["relais"])
amb = os.path.join(D, "predicate/ambiance/empire.json"); j = json.load(open(amb))
j["predicate"]["structures"] = [s for s in j["predicate"]["structures"] if not s.startswith("kubejs:ruine_")] + ["kubejs:" + n for n, _ in IDS]
json.dump(j, open(amb, "w"), indent=2, ensure_ascii=False)
# la ruine_usure abîme aussi les nouveaux matériaux
w("tags/block/ruine_friable.json", {"values": ["minecraft:tuff_bricks", "minecraft:mossy_cobblestone", "minecraft:polished_tuff",
  "minecraft:tuff", "minecraft:weathered_copper", "minecraft:oxidized_copper", "minecraft:cut_sandstone", "minecraft:sandstone",
  "minecraft:stone_bricks", "minecraft:cobblestone", "minecraft:mud_bricks", "minecraft:packed_mud", "minecraft:bricks",
  "minecraft:terracotta", "minecraft:exposed_copper", "minecraft:cobweb", "create:fluid_pipe", "minecraft:weathered_cut_copper"]})

# =============================================================================== butin du réservoir : la carte du chef de gare
n = lambda item, a, b, wgt=1: {"type": "minecraft:item", "name": item, "weight": wgt,
  "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": a, "max": b}}]}
w("loot_table/chests/ruine_reservoir.json", {"type": "minecraft:chest", "pools": [
  {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "minecraft:map", "functions": [
     {"function": "minecraft:exploration_map", "destination": "kubejs:avant_postes", "decoration": "minecraft:target_x",
      "zoom": 2, "search_radius": 40, "skip_existing_chunks": False},
     {"function": "minecraft:set_name", "name": {"translate": "airain.ruine.carte", "italic": False}}]}]},
  {"rolls": {"type": "minecraft:uniform", "min": 2, "max": 4}, "entries": [
    n("minecraft:iron_nugget", 3, 8, 3), n("minecraft:copper_ingot", 2, 5, 3), n("minecraft:rail", 2, 6, 2),
    n("minecraft:coal", 2, 6, 2), n("minecraft:bread", 1, 3, 2), n("numismatics:spur", 3, 8, 2), n("numismatics:bevel", 1, 2, 1)]}]})
L = os.path.join(PACK, "kubejs/assets/kubejs/lang")
for code, t in {"fr_fr": "Carte du chef de gare", "en_us": "Station Master's Map"}.items():
    f = os.path.join(L, code + ".json"); j = json.load(open(f)); j["airain.ruine.carte"] = t
    json.dump(j, open(f, "w"), indent=2, ensure_ascii=False)
json.dump({k: pc.apercu() for k, pc in APERCUS.items()}, open(os.path.join(ICI, "ruines_pieces.json"), "w"))
print(len(APERCUS), "pièces")
