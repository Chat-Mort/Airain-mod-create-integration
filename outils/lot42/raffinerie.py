# Maquettes de la raffinerie en usine (8 déc. 2026), sans code du mod : trois silhouettes autour du même procédé.
#   A  colonne de distillation (tour de cuves cerclée de passerelles, chaufferie à vapeur)
#   B  halle des alambics (trois alambics en ligne, trois cheminées, roues à aubes sur un bief)
#   C  mât d'avitaillement (hangar voûté au pied d'un mât d'amarrage, moulin à vent en tête de mât)
# Procédé commun : tonneaux à charbon -> tapis -> bassin Create (malaxeur au-dessus, brûleur à blaze surchauffé dessous)
#   -> cœur (alambic) qui prend le charbon dans le bassin et l'eau de la pompe -> huile poussée dans la réserve (cuves Create).
# usage : python3 raffinerie.py <dossier de sortie>
import sys, os
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'lot41'))
from commun import *
from pieces import VOID, Piece
def vide(v): return v in (AIR, VOID, None)

SORTIE = sys.argv[1] if len(sys.argv) > 1 else "/tmp/raffinerie"

def tonneau(face="up"): return "minecraft:barrel[facing=%s,open=false]" % face
def arbre(axe): return "create:shaft[axis=%s]" % axe
def pilier(mat, axe="y"): return "%s[axis=%s,negative_end=false,positive_end=false]" % (mat, axe)
CATWALK = "airain:airain_catwalk"

def alambic(m, x, y, z, coeur="east"):
    """Le poste vérifié : brûleur (y), bassin (y+1), vide, malaxeur (y+3), arbre (y+4). Cœur collé au bassin, côté `coeur`."""
    m.put(x, y, z, "create:blaze_burner[blaze=seething,facing=north]", True)
    m.put(x, y + 1, z, "create:basin[facing=down]", True)
    m.put(x, y + 2, z, AIR)
    m.put(x, y + 3, z, "create:mechanical_mixer", True)
    m.put(x, y + 4, z, arbre("y"))
    dx, dz = {"east": (1, 0), "west": (-1, 0), "north": (0, -1), "south": (0, 1)}[coeur]
    m.put(x + dx, y + 1, z + dz, "airain:refinery_core[facing=%s]" % coeur, True)
    return (x + dx, y + 1, z + dz)

def tremie_charbon(m, x, y, z, n=4):
    """Tonneaux à charbon (stockage local du poste) déversés par un entonnoir sur un tapis qui finit dans le bassin en (x+n+1, y, z)."""
    for dz in (-1, 1):
        for dy in (0, 1): m.put(x, y + dy, z + dz, tonneau("east"))
    m.put(x, y, z, tonneau("east")); m.put(x, y + 1, z, tonneau("east"))
    m.put(x + 1, y + 1, z, "create:andesite_funnel[extracting=true,facing=east,powered=false]")
    tapis(m, [(x + 1 + i, y, z, "h") for i in range(n)])
    m.put(x + 1, y + 1, z, "create:andesite_funnel[extracting=true,facing=down,powered=false]")

def cuve(m, x0, y0, z0, w, h, verif=True):
    for x in range(x0, x0 + w):
        for z in range(z0, z0 + w):
            for y in range(y0, y0 + h):
                m.put(x, y, z, "create:fluid_tank[bottom=%s,top=%s,shape=window]" % (str(y == y0).lower(), str(y == y0 + h - 1).lower()), verif)

def tuyau(m, pts):
    """Tuyau Create le long d'une ligne brisée de points (segments alignés)."""
    for (a, b) in zip(pts, pts[1:]):
        (x0, y0, z0), (x1, y1, z1) = a, b
        n = max(abs(x1 - x0), abs(y1 - y0), abs(z1 - z0))
        for i in range(n + 1):
            p = (x0 + (x1 - x0) * i // n, y0 + (y1 - y0) * i // n, z0 + (z1 - z0) * i // n)
            m.put(*p, "create:fluid_pipe")

LIENS = ("create:fluid_pipe", "create:mechanical_pump", "create:fluid_tank", "airain:refinery_core", "create:spout", "create:fluid_valve")
def finir(m):
    """États calculés : tuyaux raccordés à leurs voisins, passerelles bordées de garde-corps côté vide."""
    D = {"north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0), "west": (-1, 0, 0), "up": (0, 1, 0), "down": (0, -1, 0)}
    for (x, y, z), (s, n) in list(m.P.B.items()):
        b = (s or "").split("[")[0]
        if b == "create:fluid_pipe":
            c = {d: str((m.P.get(x + dx, y + dy, z + dz) or "").split("[")[0] in LIENS).lower() for d, (dx, dy, dz) in D.items()}
            m.P.put(x, y, z, "create:fluid_pipe[%s,waterlogged=false]" % ",".join("%s=%s" % kv for kv in c.items()))
        elif b == CATWALK:
            c = {}
            for d in ("north", "south", "east", "west"):
                dx, dy, dz = D[d]; v = m.P.get(x + dx, y, z + dz)
                c[d] = "railing" if vide(v) or (v or "").startswith("minecraft:ladder") else "none"
            m.P.put(x, y, z, "airain:airain_catwalk[top=false,solid=false,retracted=false,%s]" % ",".join("%s=%s" % kv for kv in c.items()))

def sol(m, SX, SZ, s="minecraft:grass_block[snowy=false]"): m.box(0, 0, 0, SX - 1, 0, SZ - 1, s)

def rendus(m, nom, garder, titre, legendes, notes_coupe=()):
    finir(m)
    coupe(m, SORTIE, nom + "_coupe", garder)
    n = m.ecrire(SORTIE, nom)
    import iso
    from PIL import Image, ImageDraw, ImageFont
    T = "/tmp/" + nom
    iso.rendre(os.path.join(SORTIE, nom + "_vue.nbt"), T + "_1.png", 0, 12)
    iso.rendre(os.path.join(SORTIE, nom + "_vue.nbt"), T + "_2.png", 2, 12)
    iso.rendre(os.path.join(SORTIE, nom + "_coupe.nbt"), T + "_3.png", 0, 12, notes=notes_coupe)
    os.remove(os.path.join(SORTIE, nom + "_coupe.nbt")); os.remove(os.path.join(SORTIE, nom + "_vue.nbt"))
    ims = [Image.open(T + "_%d.png" % i) for i in (1, 2, 3)]
    H = max(i.height for i in ims); W = sum(i.width for i in ims) + 40 * 4
    can = Image.new("RGB", (W, H + 110), (196, 214, 232)); dr = ImageDraw.Draw(can)
    fb = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 30)
    fr = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 21)
    dr.text((20, 12), titre, fill=(25, 25, 30), font=fb)
    x = 40
    for im, lg in zip(ims, legendes):
        dr.text((x, 62), lg, fill=(25, 25, 30), font=fr)
        can.paste(im, (x, 100 + (H - im.height) // 2)); x += im.width + 40
    can.save(os.path.join(SORTIE, nom + ".png"))
    print(nom, n, "blocs ; vérifiés", len(m.machine), sorted({m.P.get(*p).split("[")[0] for p in m.machine}))


def fichiers_mod(m, id_plan, nom_schema, nom_structure):
    """Gabarit du mod (data/airain/plans/<id>.nbt : la machine vérifiée seule), schéma de l'usine pour le canon
    (<SORTIE>/schematics/<nom_schema>.nbt et uploaded/airain) et structure airain:plans/<nom_structure>."""
    import shutil
    RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "data", "airain")
    xs = [p[0] for p in m.machine]; ys = [p[1] for p in m.machine]; zs = [p[2] for p in m.machine]
    M = Piece(id_plan, max(xs) - min(xs) + 1, max(ys) - min(ys) + 1, max(zs) - min(zs) + 1)
    for (x, y, z) in m.machine: M.put(x - min(xs), y - min(ys), z - min(zs), m.P.get(x, y, z))
    print("gabarit", M.ecrire(os.path.join(RES, "plans")), "blocs vérifiés")
    sch = os.path.join(SORTIE, "schematics"); os.makedirs(os.path.join(sch, "uploaded", "airain"), exist_ok=True)
    m.P.nom = nom_schema; m.P.ecrire(sch)
    shutil.copy(os.path.join(sch, nom_schema + ".nbt"), os.path.join(sch, "uploaded", "airain", nom_schema + ".nbt"))
    os.makedirs(os.path.join(RES, "structure", "plans"), exist_ok=True)
    shutil.copy(os.path.join(sch, nom_schema + ".nbt"), os.path.join(RES, "structure", "plans", nom_structure + ".nbt"))

# =====================================================================================================================
def maquette_a():
    """A. Colonne de distillation : appentis à charbon, chaufferie-alambic en brique, pont de tuyaux, colonne de cuves de 20 cerclée de passerelles."""
    SX, SY, SZ = 46, 36, 28
    m = Maquette("raffinerie_a", SX, SY, SZ); sol(m, SX, SZ)
    m.dx = 6
    ZL = 13
    PO = log("minecraft:stripped_dark_oak_log")
    batiment(m, 2, 22, 7, 19, 0, 9, "minecraft:bricks", "minecraft:polished_blackstone_bricks", PO, "minecraft:deepslate_tile_stairs",
             "minecraft:deepslate_tile_slab[type=bottom,waterlogged=false]", "minecraft:glass_pane", "minecraft:polished_andesite")
    lanterneau(m, 12, 17, ZL - 2, ZL + 2, "minecraft:deepslate_tile_slab[type=bottom,waterlogged=false]")
    # appentis à charbon contre le pignon ouest (tas de charbon, wagonnet)
    for (x, z) in ((-5, 8), (-5, 18), (1, 8), (1, 18), (-2, 8), (-2, 18)):
        for y in range(1, 5): m.put(x, y, z, log("minecraft:stripped_spruce_log"))
    m.box(-6, 5, 7, 1, 5, 19, "minecraft:spruce_slab[type=bottom,waterlogged=false]")
    m.box(-5, 0, 8, 1, 0, 18, "minecraft:coarse_dirt")
    for (x, z, h) in ((-4, 10, 2), (-3, 10, 1), (-4, 11, 1), (-4, 16, 2), (-3, 16, 1), (-4, 15, 1), (-3, 15, 1)):
        for y in range(1, h + 1): m.put(x, y, z, "minecraft:coal_block")
    for z in range(9, 18): m.put(0, 1, z, "minecraft:rail[shape=north_south,waterlogged=false]")
    m.put(0, 1, 12, "minecraft:rail[shape=north_south,waterlogged=false]")
    m.box(2, 1, ZL - 1, 2, 3, ZL + 1, AIR)                                 # porte ouest
    # chaudière à vapeur (moteur) au fond ouest, sur un massif de four
    m.box(4, 1, ZL - 1, 6, 3, ZL + 1, "airain:fire_bricks")
    m.put(5, 4, ZL, "create:blaze_burner[blaze=kindled,facing=east]")
    for y in (5, 6): m.put(5, y, ZL, "create:fluid_tank[bottom=%s,top=%s,shape=window]" % (str(y == 5).lower(), str(y == 6).lower()))
    m.put(6, 6, ZL, "create:steam_engine[face=wall,facing=east,waterlogged=false]")
    for x in range(7, 14): m.put(x, 6, ZL, arbre("x"))
    m.put(14, 6, ZL, "create:gearbox[axis=y]"); m.put(14, 5, ZL, arbre("y"))
    # le poste vérifié : alambic au centre, charbon à l'ouest, cœur à l'est
    c = alambic(m, 14, 1, ZL, "east")
    m.box(8, 1, ZL - 1, 13, 1, ZL + 1, "airain:cut_airain")
    tremie_charbon(m, 8, 2, ZL, 5)
    # eau : citerne au nord-est dehors, pompe, conduite jusqu'au cœur par le nord
    m.box(24, 0, 1, 30, 0, 5, "minecraft:stone_bricks"); m.box(25, 0, 2, 29, 0, 4, "minecraft:water")
    for x in range(24, 31):
        for z in (1, 5): m.put(x, 1, z, "minecraft:stone_brick_wall[east=low,north=none,south=none,up=false,waterlogged=false,west=low]")
    m.put(24, 1, 3, "create:mechanical_pump[facing=west]")
    tuyau(m, [(23, 1, 3), (15, 1, 3), (15, 1, ZL - 1), (15, 2, ZL - 1)])
    # huile : le cœur la monte et la porte par un pont de tuyaux jusqu'au haut de la colonne... au pied, pour remplir
    tuyau(m, [(16, 2, ZL), (17, 2, ZL), (17, 8, ZL), (25, 8, ZL)])
    for x in (23, 25):
        for y in range(1, 8): m.put(x, y, ZL, "airain:airain_support")
    m.box(22, 7, ZL - 1, 25, 7, ZL + 1, "airain:airain_grate")
    cuve(m, 26, 1, ZL - 1, 3, 26)
    m.box(24, 0, ZL - 4, 30, 0, ZL + 4, "airain:cut_airain")
    # ossature de la colonne : quatre poteaux en treillis, ceintures de passerelles tous les 6 blocs, échelle à crinoline
    for (x, z) in ((25, ZL - 2), (29, ZL - 2), (25, ZL + 2), (29, ZL + 2)):
        for y in range(1, 28): m.put(x, y, z, "airain:airain_lattice_girder[alt=%s,axis=y]" % str(y % 2 == 0).lower())
    for y in (7, 13, 19, 25):
        for x in range(24, 31):
            for z in range(ZL - 3, ZL + 4):
                if vide(m.get(x, y, z)) and not (26 <= x <= 28 and ZL - 1 <= z <= ZL + 1): m.put(x, y, z, CATWALK)
    for y in range(1, 26): m.put(31, y, ZL, "minecraft:ladder[facing=east,waterlogged=false]")
    m.box(31, 0, ZL, 31, 0, ZL, "airain:cut_airain")
    for y in range(1, 20): m.put(30, y, ZL, "minecraft:stone_bricks") if y < 7 else None
    # couronne et torchère
    m.box(25, 27, ZL - 2, 29, 27, ZL + 2, "airain:airain_grate")
    for y in (28, 29, 30): m.put(27, y, ZL, "airain:airain_pillar[axis=y,negative_end=false,positive_end=false]")
    m.put(27, 31, ZL, "minecraft:campfire[facing=north,lit=true,signal_fire=true,waterlogged=false]")
    # cheminée de la chaudière
    m.box(4, 10, ZL + 3, 6, 18, ZL + 5, "minecraft:bricks"); m.box(5, 10, ZL + 4, 5, 18, ZL + 4, AIR)
    m.box(4, 19, ZL + 3, 6, 19, ZL + 5, "minecraft:polished_blackstone_bricks")
    m.put(5, 19, ZL + 4, "minecraft:campfire[facing=north,lit=true,signal_fire=true,waterlogged=false]")
    # décor : marquage au sol, lampes, pupitre du contremaître, chemin
    lampes(m, 5, 20, ZL, 8)
    for x in range(10, 20): m.put(x, 0, ZL + 3, "minecraft:yellow_terracotta")
    m.put(19, 1, ZL + 4, "minecraft:lectern[facing=west,has_book=false,powered=false]")
    for x in range(-6, SX - 6): m.put(x, 0, 24, "minecraft:dirt_path")
    def garder(x, y, z, s): return not (z > ZL and y > 0) or x >= 30
    rendus(m, "raffinerie_a", garder, "A. Colonne de distillation",
           ("Vue d'ensemble : appentis à charbon, chaufferie, colonne", "Côté nord : citerne, pompe, pont de tuyaux", "Coupe : charbon, alambic, cœur, huile vers la colonne"),
           notes_coupe=((20, 4, ZL, "malaxeur"), (22, 2, ZL, "cœur"), (11, 1, ZL - 4, "moteur à vapeur")))

# =====================================================================================================================
def maquette_b():
    """B. Halle des alambics : trois alambics en ligne, trois cuves en façade, trois cheminées, arbre commun entraîné par roues à aubes."""
    SX, SY, SZ = 50, 24, 32
    m = Maquette("raffinerie_b", SX, SY, SZ); sol(m, SX, SZ)
    ZL = 15
    TD = "airain:slate_shingle_slab[type=bottom,waterlogged=false]"
    batiment(m, 4, 44, 9, 21, 0, 8, "minecraft:tuff_bricks", "minecraft:polished_tuff", log("minecraft:stripped_spruce_log"), "airain:slate_shingle_stairs",
             TD, "minecraft:glass_pane", "minecraft:bricks", pas=5)
    for x in (8, 30): lanterneau(m, x, 16, ZL - 2, ZL + 2, TD)
    # bief au nord, trois roues à aubes, arbres qui entrent dans la halle
    m.box(2, 0, 4, 47, 0, 6, "minecraft:stone_bricks"); m.box(2, 0, 5, 47, 0, 5, "minecraft:water")
    for x in range(2, 48): m.put(x, 1, 4, "minecraft:stone_brick_wall[east=low,north=none,south=none,up=false,waterlogged=false,west=low]")
    for x in (12, 24, 36):
        m.put(x, 1, 5, "create:water_wheel[facing=south]")
        for z in range(6, 9): m.put(x, 1, z, arbre("z"))
        for y in range(2, 7): m.put(x, y, 10, arbre("y"))
        m.put(x, 1, 9, AIR); m.put(x, 1, 10, "create:gearbox[axis=y]"); m.put(x, 1, 9, arbre("z"))
        m.put(x, 7, 10, "create:gearbox[axis=y]")
        for z in range(11, ZL): m.put(x, 7, z, arbre("z"))
        m.put(x, 7, ZL, "create:gearbox[axis=y]"); m.put(x, 6, ZL, arbre("y")); m.put(x, 5, ZL, arbre("y"))
    # trois alambics ; un seul cœur au milieu, que les trois bassins servent
    for i, x in enumerate((12, 24, 36)):
        v = x == 24                                                       # seul l'alambic collé au cœur est vérifié
        m.put(x, 1, ZL, "create:blaze_burner[blaze=seething,facing=north]", v)
        m.put(x, 2, ZL, "create:basin[facing=down]", v); m.put(x, 3, ZL, AIR)
        m.put(x, 4, ZL, "create:mechanical_mixer", v)
        m.box(x - 5, 1, ZL, x - 1, 1, ZL, "airain:cut_airain")
        tremie_charbon(m, x - 5, 2, ZL, 4)
        # cuve propre à l'alambic, dehors contre la façade sud, et tuyau qui traverse le mur
        cuve(m, x - 1, 1, 22, 2, 6, verif=False)
        tuyau(m, [(x, 2, ZL + 1), (x, 2, 21)])
        m.put(x, 2, ZL + 2, "create:mechanical_pump[facing=south]")      # la pompe tire l'huile du bassin vers la cuve
        m.box(x - 2, 0, 22, x + 1, 0, 24, "airain:cut_airain")
        # cheminée de brique qui perce le toit
        for y in range(1, 21):
            for (ex, ez) in ((0, 0), (1, 0), (0, 1), (1, 1)): m.put(x + 2 + ex, y, ZL + 3 + ez, "minecraft:bricks")
        m.put(x + 2, 21, ZL + 3, "minecraft:campfire[facing=north,lit=true,signal_fire=true,waterlogged=false]")
        for ex in (-1, 0, 1, 2):
            for ez in (-1, 0, 1, 2):
                if ex in (-1, 2) or ez in (-1, 2): m.put(x + 2 + ex, 20, ZL + 3 + ez, "minecraft:brick_slab[type=bottom,waterlogged=false]")
    m.put(24, 2, ZL - 1, "airain:refinery_core[facing=north]", True)
    for x in (12, 36):                                                   # bassins latéraux reliés au cœur (charbon par entonnoirs) : symbolisé par un tapis haut
        pass
    # eau : une pompe sur le bief, conduite le long du mur nord jusqu'au cœur
    m.put(30, 1, 7, "create:mechanical_pump[facing=north]"); m.put(30, 1, 6, "create:fluid_pipe")
    tuyau(m, [(30, 1, 8), (30, 1, 13), (24, 1, 13), (24, 2, 13)])
    # passerelle le long des cuves, côté sud, à mi-hauteur
    for x in range(8, 41): m.put(x, 7, 24, CATWALK)
    for x in (8, 40):
        for y in range(1, 7): m.put(x, y, 24, "airain:airain_support")
    for y in range(1, 7): m.put(41, y, 24, "minecraft:ladder[facing=east,waterlogged=false]")
    lampes(m, 8, 40, ZL - 2, 7, 6)
    m.put(40, 1, 11, "minecraft:lectern[facing=south,has_book=false,powered=false]")
    for x in range(0, SX): m.put(x, 0, 28, "minecraft:dirt_path")
    for (x, z) in ((46, 12), (46, 13), (47, 12)): m.put(x, 1, z, "minecraft:coal_block")
    def garder(x, y, z, s): return not (z > ZL and y > 0 and z < 22)
    rendus(m, "raffinerie_b", garder, "B. Halle des alambics",
           ("Vue d'ensemble : trois cheminées, trois cuves en façade", "Côté nord : bief et roues à aubes", "Coupe : trois alambics sur un arbre commun, un seul cœur"),
           notes_coupe=((24, 2, ZL - 1, "cœur"),))
    if "--mod" in sys.argv: fichiers_mod(m, "refinery", "airain_plan_refinery", "raffinerie_usine")

# =====================================================================================================================
def maquette_c():
    """C. Mât d'avitaillement : hangar voûté au pied d'un mât d'amarrage de 34, moulin en tête de mât, poste de burettes."""
    SX, SY, SZ = 48, 40, 30
    m = Maquette("raffinerie_c", SX, SY, SZ); sol(m, SX, SZ)
    ZL = 15
    import math
    X0, X1, R = 4, 28, 7
    m.box(X0, 0, ZL - R, X1, 0, ZL + R, "minecraft:smooth_stone")
    H = {dz: int(round(math.sqrt(R * R - dz * dz) * 1.3)) + 2 for dz in range(-R, R + 1)}   # hauteur intérieure de la voûte
    def dedans(dz, y): return abs(dz) <= R and 1 <= y <= H[dz]
    for x in range(X0, X1 + 1):
        nervure = (x - X0) % 4 == 0
        for dz in range(-R, R + 1):
            for y in range(1, H[dz] + 1):
                coque = abs(dz) == R or not dedans(dz, y + 1) or not dedans(dz - 1, y) or not dedans(dz + 1, y)
                if x in (X0, X1):
                    s = "minecraft:polished_andesite" if y <= 2 or coque else ("create:framed_glass" if (dz + y) % 1 == 0 else "")
                    m.put(x, y, ZL + dz, "airain:cut_airain" if coque and y > 2 else s)
                elif coque:
                    if nervure: s = "airain:cut_airain"
                    elif y <= 2: s = "minecraft:polished_andesite"
                    elif abs(dz) <= 3: s = "create:framed_glass"
                    else: s = "minecraft:light_gray_terracotta"
                    m.put(x, y, ZL + dz, s)
                else: m.put(x, y, ZL + dz, AIR)
    m.box(X0, 1, ZL - 2, X0, 5, ZL + 2, AIR)                          # grande porte ouest
    m.box(X1, 1, ZL - 1, X1, 3, ZL + 1, AIR)                          # porte est vers le mât
    # poste vérifié dans le hangar, charbon à l'ouest, réserve à l'est
    c = alambic(m, 16, 1, ZL, "east")
    m.box(10, 1, ZL - 1, 15, 1, ZL + 1, "airain:cut_airain")
    tremie_charbon(m, 10, 2, ZL, 5)
    cuve(m, 19, 1, ZL - 1, 3, 5)
    m.put(18, 2, ZL, "create:fluid_pipe")
    for y in (6, 7): m.put(16, y, ZL, arbre("y"))
    # eau : château d'eau sur pilotis au sud du hangar
    for (dx, dz) in ((0, 0), (2, 0), (0, 2), (2, 2)):
        for y in range(1, 7): m.put(8 + dx, y, ZL + R + 2 + dz, log("minecraft:stripped_spruce_log"))
    cuve(m, 8, 7, ZL + R + 2, 3, 3, verif=False)
    m.put(9, 1, ZL + R + 3, "create:mechanical_pump[facing=up]")
    tuyau(m, [(9, 6, ZL + R + 3), (9, 2, ZL + R + 3)])
    tuyau(m, [(9, 1, ZL + R + 2), (9, 1, ZL + 4), (17, 1, ZL + 4), (17, 1, ZL + 1), (17, 2, ZL + 1)])
    m.put(9, 1, ZL + R + 3, "create:mechanical_pump[facing=north]")
    for z in range(ZL + 1, ZL + R + 1):
        if not vide(m.get(9, 1, z)) and "pipe" not in m.get(9, 1, z): m.put(9, 1, z, "create:fluid_pipe")
    # mât d'amarrage à l'est : treillis, plateforme en tête, moulin à vent qui entraîne l'arbre central
    MX, MZ = 38, ZL
    m.box(MX - 4, 0, MZ - 4, MX + 4, 0, MZ + 4, "minecraft:polished_andesite")
    for (dx, dz) in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
        for y in range(1, 34): m.put(MX + dx, y, MZ + dz, "airain:airain_lattice_girder[alt=%s,axis=y]" % str(y % 2 == 0).lower())
        for y in range(1, 9):                                        # jambes de force
            k = 3 - (y - 1) // 3
            if k > 1: m.put(MX + k * dx, y, MZ + k * dz, "airain:airain_lattice_girder[alt=false,axis=y]")
        m.box(MX + 3 * dx, 0, MZ + 3 * dz, MX + 3 * dx, 0, MZ + 3 * dz, "minecraft:polished_blackstone_bricks")
    for y in range(1, 34): m.put(MX, y, MZ, arbre("y"))
    m.box(MX - 3, 34, MZ - 3, MX + 3, 34, MZ + 3, "airain:airain_grate")
    for x in range(MX - 3, MX + 4):
        for z in range(MZ - 3, MZ + 4):
            if x in (MX - 3, MX + 3) or z in (MZ - 3, MZ + 3):
                m.put(x, 35, z, "airain:airain_railing[north=%s,east=%s,south=%s,west=%s]" % (str(z == MZ - 3).lower(), str(x == MX + 3).lower(), str(z == MZ + 3).lower(), str(x == MX - 3).lower()))
    m.put(MX, 34, MZ, "create:gearbox[axis=y]")
    m.put(MX, 35, MZ, arbre("y")); m.put(MX, 36, MZ, "create:windmill_bearing[facing=up]")
    for k in range(1, 7):                                                 # ailes du moulin (à assembler en jeu)
        for (dx, dz) in ((k, 0), (-k, 0), (0, k), (0, -k)):
            m.put(MX + dx, 37, MZ + dz, "create:white_sail[facing=up]" if k > 1 else "create:sail_frame[facing=up]")
    m.put(MX, 37, MZ, "minecraft:stripped_spruce_log[axis=y]")
    # bras d'amarrage vers le nord avec la manche à huile (le tuyau monte le long du mât)
    for z in range(MZ - 9, MZ - 3): m.put(MX, 33, z, "airain:airain_beam[axis=z,turned=false]")
    for y in (30, 31, 32): m.put(MX, y, MZ - 9, "airain:airain_chain[axis=y]")
    tuyau(m, [(22, 2, ZL - 1), (MX - 2, 2, ZL - 1), (MX - 2, 32, ZL - 1), (MX - 2, 32, MZ - 8)])
    m.put(MX - 2, 31, MZ - 8, "create:spout")
    # l'arbre du mât entre dans le hangar en hauteur et descend au malaxeur
    m.put(MX, 8, MZ, "create:gearbox[axis=y]")
    for x in range(17, MX): m.put(x, 8, ZL, arbre("x"))
    m.put(16, 8, ZL, "create:gearbox[axis=y]")
    # poste des burettes, au pied de la réserve : bec verseur au-dessus d'un dépôt
    m.put(23, 1, ZL + 3, "create:depot"); m.put(23, 3, ZL + 3, "create:spout"); m.put(23, 2, ZL + 3, AIR)
    tuyau(m, [(22, 3, ZL + 1), (22, 3, ZL + 3)])
    m.put(24, 1, ZL + 3, tonneau("up")); m.put(24, 1, ZL + 4, tonneau("up"))
    lampes(m, 8, 24, ZL, 9)
    m.put(8, 1, ZL + 4, "minecraft:lectern[facing=north,has_book=false,powered=false]")
    for x in range(0, SX): m.put(x, 0, 28, "minecraft:dirt_path")
    def garder(x, y, z, s): return not (z > ZL and y > 0 and x <= X1 and z <= ZL + R)
    rendus(m, "raffinerie_c", garder, "C. Mât d'avitaillement",
           ("Vue d'ensemble : hangar voûté, château d'eau, mât à moulin", "Côté nord : bras d'amarrage et manche à huile", "Coupe : charbon, alambic, cœur, réserve, poste des burettes"),
           notes_coupe=((16, 4, ZL, "malaxeur"), (20, 5, ZL, "réserve"), (23, 3, ZL + 3, "burettes")))

if __name__ == "__main__":
    os.makedirs(SORTIE, exist_ok=True)
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    for f in (maquette_a, maquette_b, maquette_c):
        if len(sys.argv) < 3 or f.__name__[-1] in sys.argv[2]: f()
