# Maquette B du lavoir : halle à canal (8 déc. 2026). Une longue halle de tuf traversée par un canal ; quatre roues à aubes
# dans le canal entraînent l'arbre de couche ; le minerai part d'une estrade à l'ouest, longe le canal sur un tapis
# et arrive au bassin du cœur, à l'est, que le canal alimente.
from commun import *
SORTIE = sys.argv[1] if len(sys.argv) > 1 else "/tmp/lavoir"
SX, SY, SZ = 58, 28, 32
m = Maquette("lavoir_b", SX, SY, SZ)
X0, X1, Z0, Z1, ZL = 3, 54, 4, 20, 10
PO = log("minecraft:stripped_spruce_log")
m.box(0, 0, 0, SX - 1, 0, SZ - 1, "minecraft:grass_block[snowy=false]")
top = batiment(m, X0, X1, Z0, Z1, 0, 11, "minecraft:tuff_bricks", "minecraft:polished_deepslate", PO,
               "airain:slate_shingle_stairs", "airain:slate_shingle_slab[type=bottom,waterlogged=false]",
               "airain:white_square_leaded_glass", "minecraft:polished_tuff", pas=5)
# chaînages ciselés aux angles et bandeau
for x in (X0, X1):
    for z in (Z0, Z1):
        for y in range(1, 12, 2): m.put(x, y, z, "minecraft:chiseled_tuff_bricks")
# corniche de brique sous l'avant-toit
for x in range(X0, X1 + 1):
    for z in (Z0, Z1): m.put(x, 11, z, "minecraft:bricks")
# lanterneau vitré sur le faîtage
zc = Z0 + (Z1 - Z0) // 2
for x in range(X0 + 4, X1 - 3):
    for z in (zc - 1, zc + 1): m.put(x, top, z, "airain:white_square_leaded_glass")
    m.put(x, top + 1, zc - 1, esc("airain:slate_shingle_stairs", "south")); m.put(x, top + 1, zc + 1, esc("airain:slate_shingle_stairs", "north"))
    m.put(x, top + 1, zc, "airain:slate_shingle_slab[type=bottom,waterlogged=false]"); m.put(x, top, zc, AIR)
# --- le canal longe la façade sud ; quatre roues à aubes entraînent l'arbre de couche par des arbres qui traversent le mur
ZC0, ZC1 = 24, 26
for x in range(SX):
    for z in range(ZC0 - 1, ZC1 + 2):
        bord = z in (ZC0 - 1, ZC1 + 1)
        m.put(x, 0, z, "minecraft:stone_bricks" if bord else "minecraft:water")
        m.put(x, 1, z, "minecraft:stone_brick_slab[type=bottom,waterlogged=false]" if bord else AIR)
# vanne d'entrée à l'ouest (passerelle et chaîne)
for z in range(ZC0 - 1, ZC1 + 2): m.put(1, 3, z, "minecraft:spruce_planks"); m.put(1, 4, z, "minecraft:spruce_fence[east=false,north=true,south=true,waterlogged=false,west=false]")
for y in (1, 2): m.put(1, y, ZC0 - 1, log("minecraft:stripped_dark_oak_log")); m.put(1, y, ZC1 + 1, log("minecraft:stripped_dark_oak_log"))
for x in (12, 21, 30, 39):
    m.put(x, 1, 25, "create:water_wheel[facing=north]")
    for z in range(Z1 + 1, 25): m.put(x, 1, z, "create:shaft[axis=z]")
    m.put(x, 1, Z1, "create:shaft[axis=z]"); m.put(x, 1, Z1 - 1, "create:cogwheel[axis=z]")
    # petit auvent sur chaque roue
    for z in range(Z1 + 1, ZC1 + 2): m.put(x - 1, 4, z, "airain:slate_shingle_slab[type=bottom,waterlogged=false]"); m.put(x, 4, z, "airain:slate_shingle_slab[type=bottom,waterlogged=false]"); m.put(x + 1, 4, z, "airain:slate_shingle_slab[type=bottom,waterlogged=false]")
    for y in (1, 2, 3): m.put(x - 1, y, ZC1 + 1, log("minecraft:stripped_dark_oak_log")); m.put(x + 1, y, ZC1 + 1, log("minecraft:stripped_dark_oak_log"))
for x in range(9, 42):
    if m.get(x, 1, Z1 - 1) == AIR: m.put(x, 1, Z1 - 1, "create:shaft[axis=x]")
# chemin de halage
for x in range(SX): m.put(x, 0, 22, "minecraft:dirt_path")
# --- 1. estrade de broyage à l'ouest
m.box(6, 1, ZL - 3, 12, 3, ZL + 3, "minecraft:polished_deepslate")
m.box(6, 1, ZL - 1, 12, 3, ZL + 1, AIR)
for (x, z) in ((6, ZL - 1), (12, ZL - 1), (6, ZL + 1), (12, ZL + 1)): m.box(x, 1, z, x, 3, z, log("minecraft:stripped_dark_oak_log"))
m.box(6, 4, ZL - 3, 12, 4, ZL + 3, "minecraft:spruce_planks")
broyeur(m, 8, 5, ZL, "minecraft:spruce_planks")
for y in (2, 3, 4): m.put(9, y, ZL, AIR)
m.put(9, 3, ZL, "create:chute[facing=down,shape=normal]"); m.put(9, 4, ZL, "create:chute[facing=down,shape=normal]")
for i in range(3): m.put(13 + i, 3 - i, ZL - 3, esc("minecraft:spruce_stairs", "west"))
for x in range(6, 13):
    for z in (ZL - 3, ZL + 3): m.put(x, 5, z, "minecraft:spruce_fence[east=true,north=false,south=false,waterlogged=false,west=true]")
# wagonnets de minerai depuis le portail ouest
for x in range(0, 6): m.put(x, 1, ZL - 5, "minecraft:rail[shape=east_west,waterlogged=false]")
for z in range(ZL - 6, ZL - 3):
    for y in range(1, 5): m.put(X0, y, z, AIR)
# --- 2. le long tapis
tapis(m, [(x, 1, ZL, "h") for x in range(9, 43)])
for x in range(14, 42, 6):
    m.put(x, 1, ZL - 1, "minecraft:polished_tuff"); m.put(x, 2, ZL - 1, "airain:airain_wall_lamp[facing=north]") if False else None
# --- 3. bassin et cœur à l'est (le canal longe le bassin)
bassin_coeur(m, 46, 1, ZL, "airain:cut_airain")
tapis(m, [(x, 1, ZL, "h") for x in range(48, 51)])
reserve(m, 51, 1, ZL - 4, ZL + 4)
# portail de chargement à l'est et quai
for z in range(ZL - 6, ZL - 3):
    for y in range(1, 5): m.put(X1, y, z, AIR)
for z in range(1, SZ - 1): m.put(SX - 2, 1, z, "minecraft:rail[shape=north_south,waterlogged=false]") if not (ZC0 - 1 <= z <= ZC1 + 1) else None
m.put(SX - 2, 2, ZL - 5, "minecraft:minecart") if False else None
# bureau du contremaître (nord-ouest) et râteliers
m.box(14, 1, Z0 + 1, 19, 4, Z0 + 4, "minecraft:spruce_planks"); m.box(15, 1, Z0 + 1, 18, 3, Z0 + 3, AIR)
for x in range(15, 19): m.put(x, 3, Z0 + 4, "minecraft:glass_pane")
m.put(16, 1, Z0 + 4, AIR); m.put(16, 2, Z0 + 4, AIR)
m.put(17, 1, Z0 + 2, "minecraft:lectern[facing=south,has_book=false,powered=false]")
for (x, z) in ((30, 5), (31, 5), (32, 5), (40, 5)): m.put(x, 1, z, "minecraft:barrel[facing=up,open=false]")
lampes(m, 7, 52, ZL, 10, 5); lampes(m, 7, 52, ZL + 6, 10, 5)
def garder(x, y, z, s):
    if z >= Z1 and y > 0 and z < ZC0 - 1: return False
    return y < 11 or (z < Z0 + 2)
coupe(m, SORTIE, "lavoir_b_coupe", garder)
print("B", m.ecrire(SORTIE, "lavoir_b"), "blocs ; vérifiés", len(m.machine))
