# Maquette A détaillée du lavoir (v2, 8 déc. 2026) : laverie en gradins, choisie par Liam.
# Ce qui change par rapport à la v1 :
#  - un bief par terrasse, au nord ; chaque bief fait tourner ses roues à aubes (vraie transmission Create) :
#      terrasse haute : roue 1 -> roues de broyage (rouages + inverseur alimenté pour la roue droite) ; roue 2 -> premier tapis
#      terrasse du milieu : roue 3 -> second tapis ; terrasse basse : roue 4 -> les deux ventilateurs du bassin
#  - le bassin est au nord du cœur, les ventilateurs soufflent vers le sud à travers l'eau jusqu'au cœur
#  - plus de tapis de sortie : le cœur range lui-même chaque lingot dans le tonneau de son métal (mur de 16 tonneaux)
#  - façades : gouttières, plaques, horloge, lampes ; intérieur : passerelle, établi, bureau, marquages
from commun import *
SORTIE = sys.argv[1] if len(sys.argv) > 1 and not sys.argv[1].startswith("--") else "/tmp/lavoir2"
SX, SY, SZ = 53, 34, 26
m = Maquette("airain_plan_washery", SX, SY, SZ)
DS, PL, PO = "minecraft:deepslate_bricks", "minecraft:spruce_planks", log("minecraft:stripped_dark_oak_log")
TOIT, TD = "minecraft:deepslate_tile_stairs", "minecraft:deepslate_tile_slab[type=bottom,waterlogged=false]"
VERRE, SOL = "minecraft:glass_pane", "minecraft:spruce_planks"
Z0, Z1, ZL = 5, 19, 12                     # emprise des bâtiments, ligne de la chaîne
ZC = 2                                     # axe des biefs
def sh(axe, eau=False): return "create:shaft[axis=%s,waterlogged=%s]" % (axe, "true" if eau else "false")
def cog(axe): return "create:cogwheel[axis=%s,waterlogged=false]" % axe
GB = "create:gearbox[axis=y]"
def fence(axe="x"): return "minecraft:spruce_fence[east=%s,north=%s,south=%s,waterlogged=false,west=%s]" % (("true", "false", "false", "true") if axe == "x" else ("false", "true", "true", "false"))

# --- terrain : socle et terrasses (creuses : croûte de terre et voiles porteurs)
m.box(0, 0, 0, SX - 1, 0, SZ - 1, "minecraft:grass_block[snowy=false]")
T = ((0, 18, 14), (19, 34, 7), (35, SX - 1, 0))
for (x0, x1, yf) in T[:2]:
    m.box(x0, yf - 1, 0, x1, yf - 1, SZ - 3, "minecraft:dirt")
    m.box(x0, yf, 0, x1, yf, SZ - 3, "minecraft:grass_block[snowy=false]")
    for z in range(4, SZ - 4, 6): m.box(x0 + 2, 1, z, x1 - 2, yf - 2, z, "minecraft:cobblestone")
    m.box(x1, 1, 0, x1, yf, SZ - 3, "minecraft:stone_bricks")
    for z in range(6, SZ - 2, 4):
        m.box(x1 + 1, 1, z, x1 + 1, yf - 2, z, "minecraft:stone_bricks"); m.put(x1 + 1, yf - 1, z, esc("minecraft:stone_brick_stairs", "west"))
    for z in (0, SZ - 3):
        for x in range(x0, x1 + 1):
            for y in range(1, yf + 1): m.put(x, y, z, "minecraft:mossy_stone_bricks" if (x * 7 + y * 3) % 5 == 0 else "minecraft:stone_bricks")
    if x0 == 0: m.box(0, 1, 0, 0, yf, SZ - 3, "minecraft:stone_bricks")
    for x in range(x0 + 3, x1, 5):
        m.box(x, 1, SZ - 2, x, yf - 2, SZ - 2, "minecraft:stone_bricks"); m.put(x, yf - 1, SZ - 2, esc("minecraft:stone_brick_stairs", "north"))
    for x in range(x0, x1 + 1): m.put(x, yf + 1, SZ - 3, "minecraft:stone_brick_wall[east=low,north=none,south=none,up=false,waterlogged=false,west=low]")

# --- les biefs (nord) et les chutes ; eau courante : sources en tête, le reste coule vers l'est
BIEFS = ((1, 18, 15, (1, 8, 16)), (19, 34, 8, (19, 23, 30)), (35, SX - 1, 1, (35, 39, 46)))
for (x0, x1, y, sources) in BIEFS:
    m.box(x0, y - 1, ZC - 1, x1, y - 1, ZC + 1, "minecraft:stone_bricks")
    for x in range(x0, x1 + 1):
        m.put(x, y, ZC - 2, "minecraft:stone_bricks"); m.put(x, y, ZC + 2, "minecraft:stone_bricks")
        d = min([x - s for s in sources if s <= x] or [0])
        for z in range(ZC - 1, ZC + 2):
            m.put(x, y, z, "minecraft:water" if d == 0 else "minecraft:water[level=%d]" % min(d, 7))
# chutes entre les biefs (le mur de bord est ouvert)
for (x, ytop, ybas) in ((18, 15, 9), (34, 8, 2)):
    for z in range(ZC - 1, ZC + 2):
        m.put(x + 1, ytop, z, "minecraft:water[level=1]")
        for y in range(ybas, ytop): m.put(x + 1, y, z, "minecraft:water[level=8]")
# canal de fuite à l'est
for z in range(ZC - 1, ZC + 2): m.put(SX - 1, 1, z, "minecraft:water[level=7]")

def roue(x, y):
    """Roue à aubes dans le bief (axe z), arbre vers le sud à travers le rebord."""
    m.put(x, y, ZC, "create:water_wheel[facing=south,waterlogged=false]")
    m.put(x, y, ZC + 1, sh("z", True))
    m.put(x, y, ZC + 2, sh("z"))
    for dx in (-1, 1): m.put(x + dx, y + 2, ZC, esc("minecraft:dark_oak_stairs", "east" if dx < 0 else "west"))  # petit chapeau
    m.put(x, y + 2, ZC, "minecraft:dark_oak_slab[type=bottom,waterlogged=false]")

# --- les trois bâtiments en appentis
r3 = appentis(m, 6, 19, Z0, Z1, 14, 8, PL, DS, PO, TOIT, TD, VERRE, SOL)
r2 = appentis(m, 20, 35, Z0, Z1, 7, 8, PL, DS, PO, TOIT, TD, VERRE, SOL)
r1 = appentis(m, 36, 50, Z0 - 1, Z1 + 1, 0, 8, "minecraft:bricks", DS, PO, TOIT, TD, VERRE, "minecraft:polished_andesite")
for (r, x) in ((r3, 11), (r2, 26), (r1, 42)): lanterneau(m, x, r(x) + 1, ZL - 3, ZL + 3, TD)
# gouttières d'airain sous les avant-toits (côtés nord et sud)
for (r, x0, x1, za, zb) in ((r3, 6, 19, Z0 - 2, Z1 + 2), (r2, 20, 35, Z0 - 2, Z1 + 2), (r1, 36, 50, Z0 - 3, Z1 + 3)):
    for x in range(x0, x1 + 1):
        for z in (za, zb):
            if m.get(x, r(x), z) in (AIR, None): m.put(x, r(x), z, "airain:airain_gutter[axis=x]")
# raccords couverts entre les bâtiments
for (xa, ya) in ((19, 14), (35, 7)):
    for y in range(ya + 1, ya + 6):
        for z in range(ZL - 2, ZL + 3): m.put(xa, y, z, PL if z in (ZL - 2, ZL + 2) else AIR)
    for z in range(ZL - 3, ZL + 4): m.put(xa, ya + 6, z, TD)
# portes côté sud (depuis les escaliers) et lampes
for (x, yf) in ((16, 14), (31, 7), (40, 0)):
    zz = Z1 + (1 if yf == 0 else 0)
    m.put(x, yf + 1, zz, "minecraft:spruce_door[facing=north,half=lower,hinge=left,open=false,powered=false]")
    m.put(x, yf + 2, zz, "minecraft:spruce_door[facing=north,half=upper,hinge=left,open=false,powered=false]")
    m.put(x + 1, yf + 3, zz + 1, "airain:airain_wall_lamp[facing=south]")
# horloge sur le pignon est, plaque au-dessus du quai
m.put(50, 7, ZL, "airain:station_clock[facing=east]")

# --- chevalement (tête de puits) sur la terrasse haute
for (x, z) in ((1, 9), (1, 15), (5, 9), (5, 15)):
    for y in range(15, 31): m.put(x, y, z, PO)
for y in range(17, 31, 4):
    for x in range(1, 6):
        m.put(x, y, 9, log("minecraft:stripped_dark_oak_log", "x")); m.put(x, y, 15, log("minecraft:stripped_dark_oak_log", "x"))
    for z in range(9, 16):
        m.put(1, y, z, log("minecraft:stripped_dark_oak_log", "z")); m.put(5, y, z, log("minecraft:stripped_dark_oak_log", "z"))
for y in range(15, 31):
    for (x, z) in ((2, 10), (4, 14), (2, 14), (4, 10)):
        if (y + x) % 4 == 0: m.put(x, y, z, "minecraft:dark_oak_fence[east=false,north=false,south=false,waterlogged=false,west=false]")
m.box(0, 31, 8, 6, 31, 16, "minecraft:dark_oak_planks")
m.put(3, 32, 12, "create:large_cogwheel[axis=z,waterlogged=false]")
for y in range(15, 31): m.put(3, y, 12, "minecraft:chain[axis=y,waterlogged=false]")
m.box(2, 14, 11, 4, 14, 13, "minecraft:iron_trapdoor[facing=north,half=top,open=false,powered=false,waterlogged=false]")
for x in range(5, 12): m.put(x, 15, ZL - 4, "minecraft:rail[shape=east_west,waterlogged=false]")
m.box(6, 15, ZL - 5, 6, 17, ZL - 3, AIR)

# ================================================================ 1. BROYAGE (terrasse haute)
YW = 17                                   # niveau des roues de broyage
m.box(12, 15, ZL - 2, 16, 15, ZL + 3, "minecraft:polished_deepslate")       # estrade
m.box(12, 16, ZL - 2, 16, 16, ZL + 3, "minecraft:polished_deepslate")
m.put(13, YW, ZL, "create:crushing_wheel[axis=z]"); m.put(15, YW, ZL, "create:crushing_wheel[axis=z]")
for y in (15, 16, YW): m.put(14, y, ZL, AIR)
m.put(14, YW + 1, ZL, "minecraft:hopper[enabled=true,facing=down]")
for (dx, f) in ((-1, "west"), (1, "east")):
    for dz in (-1, 0, 1):
        m.put(14 + dx, YW + 1, ZL + dz, "minecraft:spruce_trapdoor[facing=%s,half=bottom,open=true,powered=false,waterlogged=false]" % f) if dz else None
m.put(14, YW + 1, ZL - 1, "minecraft:spruce_trapdoor[facing=north,half=bottom,open=true,powered=false,waterlogged=false]")
m.put(14, YW + 1, ZL + 1, "minecraft:spruce_trapdoor[facing=south,half=bottom,open=true,powered=false,waterlogged=false]")
# transmission : roue 1 (x 11) -> arbre -> trois rouages en colonne -> rangée de rouages (z 9) -> roue gauche ; roue droite par un inverseur alimenté
roue(11, 15)
for z in range(ZC + 3, 9): m.put(11, 15, z, sh("z"))
for y in (15, 16, YW): m.put(11, y, 9, cog("z"))
for x in (12, 13, 14, 15): m.put(x, YW, 9, cog("z"))
for y in (15, 16): m.put(12, y, 9, "minecraft:polished_deepslate")
m.put(13, YW, 10, sh("z")); m.put(13, YW, 11, sh("z"))
m.put(15, YW, 10, "create:gearshift[axis=z,powered=true]"); m.put(15, YW, 11, sh("z"))
m.put(15, YW + 1, 10, "minecraft:redstone_block")
# roue 2 (x 14) -> arbre -> inverseur à levier -> poulie du premier tapis
roue(14, 15)
for z in range(ZC + 3, ZL):
    m.put(14, 15, z, sh("z"))
m.put(14, 15, 7, "create:gearshift[axis=z,powered=false]"); m.put(14, 16, 7, "minecraft:lever[face=floor,facing=north,powered=false]")
for y in (16,): m.put(14, y, 8, AIR)
# escalier d'accès à la trémie
for i, x in enumerate(range(9, 12)): m.put(x, 15 + i, ZL + 4, esc("minecraft:spruce_stairs", "east"))
m.put(12, 17, ZL + 4, "minecraft:spruce_planks"); m.put(12, 17, ZL + 3, "minecraft:spruce_planks")
# bac de minerai et wagonnet
m.put(9, 15, ZL - 4, "minecraft:barrel[facing=up,open=false]"); m.put(10, 15, ZL - 4, "minecraft:barrel[facing=up,open=false]")

# ================================================================ 2. TAPIS
t1 = [(14 + i, 15, ZL, "h") for i in range(5)] + [(19 + i, 14 - i, ZL, "d") for i in range(7)]   # 14..25 : 12 blocs
t2 = [(x, 8, ZL, "h") for x in range(26, 35)] + [(35 + i, 7 - i, ZL, "d") for i in range(7)] + [(42, 1, ZL, "h")]   # 26..42 : 17 blocs
tapis(m, t1); tapis(m, t2)
# roue 3 (bief du milieu, x 26) -> inverseur à levier -> poulie du second tapis
roue(26, 8)
for z in range(ZC + 3, ZL): m.put(26, 8, z, sh("z"))
m.put(26, 8, 8, "create:gearshift[axis=z,powered=false]"); m.put(26, 9, 8, "minecraft:lever[face=floor,facing=north,powered=false]")
# galerie du milieu : passerelle de visite le long du tapis, établi, voie de wagonnets
for x in range(27, 34):
    m.put(x, 8, ZL + 2, "airain:yellow_hazard_stripes") if False else None
    m.put(x, 9, ZL + 1, "airain:airain_railing[north=true,east=false,south=false,west=false]")
for x in range(21, 35): m.put(x, 8, ZL + 5, "minecraft:rail[shape=east_west,waterlogged=false]")
m.put(31, 8, Z1 - 1, "minecraft:crafting_table"); m.put(32, 8, Z1 - 1, "minecraft:smithing_table"); m.put(33, 8, Z1 - 1, "minecraft:barrel[facing=up,open=false]")
m.put(22, 8, Z1 - 1, "minecraft:barrel[facing=up,open=false]"); m.put(22, 9, Z1 - 1, "minecraft:lantern[hanging=false,waterlogged=false]")
m.put(29, 10, Z0 + 1, "airain:tool_board[facing=south]")
m.put(27, 10, Z0 + 1, "airain:airain_gauge[face=wall,facing=south]")
lampes(m, 22, 33, ZL, 14); lampes(m, 8, 17, ZL + 3, 21); lampes(m, 38, 49, ZL - 2, 8); lampes(m, 38, 49, ZL + 4, 8)

# ================================================================ 3. BASSIN, CŒUR, TONNEAUX (terrasse basse)
XC = 44
m.put(XC, 1, ZL, "airain:washery_core[facing=north]", True)
m.put(XC - 1, 1, ZL, "create:andesite_funnel[extracting=false,facing=west,powered=false]")
# bassin au nord du cœur : rebord d'airain, eau, deux ventilateurs au fond qui soufflent vers le sud
m.box(XC - 3, 0, 6, XC + 3, 0, ZL - 1, "airain:cut_airain")
for x in range(XC - 3, XC + 4):
    for z in range(6, ZL):
        bord = x in (XC - 3, XC + 3) or z == 6
        m.put(x, 1, z, "airain:cut_airain" if bord else "minecraft:water", not bord)
for x in (XC - 1, XC + 1): m.put(x, 1, 6, "create:encased_fan[facing=south]", True)
for x in (XC - 2, XC + 2): m.put(x, 1, ZL - 1, "airain:airain_grate")
m.box(XC - 3, 5, 6, XC + 3, 5, ZL - 1, "airain:airain_grate")                                     # hotte
for x in (XC - 3, XC + 3):
    for z in (6, ZL - 1):
        for y in (2, 3, 4): m.put(x, y, z, "airain:airain_support")
# roue 4 (bief bas, x 41) -> boîtes de transmission le long du mur nord -> dos des ventilateurs
roue(41, 1)
m.put(41, 1, ZC + 2, sh("z"))
m.put(41, 1, 5, GB); m.put(42, 1, 5, sh("x")); m.put(43, 1, 5, GB); m.put(44, 1, 5, sh("x")); m.put(45, 1, 5, GB)
m.put(42, 2, 5, "airain:airain_gauge[face=floor,facing=south]")
# marquages : bandes de danger autour du bassin, ligne jaune le long du tapis
for x in range(XC - 4, XC + 5):
    for z in (5, ZL + 1):
        if m.get(x, 0, z) == "minecraft:polished_andesite": m.put(x, 0, z, "minecraft:yellow_terracotta")
for z in range(6, ZL + 1):
    for x in (XC - 4, XC + 4):
        if m.get(x, 0, z) == "minecraft:polished_andesite": m.put(x, 0, z, "minecraft:yellow_terracotta")
# mur de tonneaux : un par métal (Sophisticated Storage conseillé, avec la compression) ; tout contenant convient
for z in range(ZL - 3, ZL + 5):
    for y in (1, 2): m.put(49, y, z, "minecraft:barrel[facing=west,open=false]", True)
    m.put(49, 3, z, "minecraft:spruce_slab[type=bottom,waterlogged=false]")
m.put(48, 4, ZL, "airain:airain_sign_plate[facing=west,level=middle,picto=arrow_right]")
for z in range(ZL - 3, ZL + 5): m.put(48, 0, z, "minecraft:white_terracotta" if z % 2 else "minecraft:polished_andesite")
# bureau du contremaître (sud-ouest) : pupitre, chaise, carte
m.put(38, 1, Z1 - 1, "minecraft:lectern[facing=north,has_book=false,powered=false]")
m.put(39, 1, Z1 - 1, "airain:imperial_chair[facing=west]")
m.put(37, 1, Z1 - 1, "minecraft:barrel[facing=up,open=false]"); m.put(37, 2, Z1 - 1, "minecraft:lantern[hanging=false,waterlogged=false]")
m.put(37, 3, ZL + 2, "airain:tool_board[facing=east]")
# quai de chargement à l'est
m.box(51, 0, ZL - 4, 52, 0, ZL + 4, "minecraft:polished_andesite")
for z in range(ZL - 6, ZL + 7): m.put(52, 1, z, "minecraft:rail[shape=north_south,waterlogged=false]")
for z in range(ZL - 2, ZL + 3):
    for y in (1, 2, 3): m.put(50, y, z, AIR) if z != ZL else None

# --- escaliers extérieurs entre les terrasses (côté sud)
for (xh, yh) in ((19, 14), (35, 7)):
    for i in range(7):
        x = xh + 1 + i; y = yh - i
        m.put(x, y, SZ - 4, esc("minecraft:spruce_stairs", "west")); m.box(x, 1, SZ - 4, x, y - 1, SZ - 4, "minecraft:stone_bricks") if y > 1 else None
        m.put(x, y + 1, SZ - 5, fence())
for x in range(0, SX): m.put(x, 0, SZ - 1, "minecraft:dirt_path")

# ================================================================ coupes et écriture
def garder(x, y, z, s):
    if z > 18 and y > 0: return False
    for (r, x0, x1) in ((r3, 5, 20), (r2, 20, 36), (r1, 35, 51)):
        if x0 <= x <= x1 and y >= r(min(max(x, x0 + 1), x1 - 1)) and y > (14 if x0 == 5 else 7 if x0 == 20 else 0) + 1: return False
    return True
coupe(m, SORTIE, "lavoir_a2_coupe", garder)
def toit_seul(x, y, z, s):
    for (r, x0, x1) in ((r3, 5, 20), (r2, 20, 36), (r1, 35, 51)):
        if x0 <= x <= x1 and y >= r(min(max(x, x0 + 1), x1 - 1)) and y > (14 if x0 == 5 else 7 if x0 == 20 else 0) + 1: return False
    return True
coupe(m, SORTIE, "lavoir_a2_dessus", toit_seul)
print("A2", m.ecrire(SORTIE, "airain_plan_washery"), "blocs ; vérifiés", len(m.machine))

# ================================================================ fichiers du mod
# Le gabarit (data/airain/plans/washery.nbt) ne garde que la machine : cœur, ventilateurs, eau du bassin, tonneaux.
# L'usine entière : schéma du canon (airain_plan_washery.nbt, dans le pack) et structure airain:plans/lavoir_usine.
if "--mod" in sys.argv:
    import shutil
    RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "data", "airain")
    xs = [p[0] for p in m.machine]; ys = [p[1] for p in m.machine]; zs = [p[2] for p in m.machine]
    M = Piece("washery", max(xs) - min(xs) + 1, max(ys) - min(ys) + 1, max(zs) - min(zs) + 1)
    for (x, y, z) in m.machine: M.put(x - min(xs), y - min(ys), z - min(zs), m.P.get(x, y, z))
    print("machine", M.ecrire(os.path.join(RES, "plans")), "blocs vérifiés")
    os.makedirs(os.path.join(RES, "structure", "plans"), exist_ok=True)
    shutil.copy(os.path.join(SORTIE, "airain_plan_washery.nbt"), os.path.join(RES, "structure", "plans", "lavoir_usine.nbt"))
