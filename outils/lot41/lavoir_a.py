# Maquette A du lavoir : laverie en gradins (8 déc. 2026). Trois terrasses : broyage en haut, galerie des tapis au milieu,
# bassin, cœur et réserve en bas. Une cascade descend les gradins et entraîne la roue à aubes. Chevalement de mine en haut.
from commun import *
SORTIE = sys.argv[1] if len(sys.argv) > 1 else "/tmp/lavoir"
SX, SY, SZ = 52, 34, 26
m = Maquette("lavoir_a", SX, SY, SZ)
DS, PL, PO = "minecraft:deepslate_bricks", "minecraft:spruce_planks", log("minecraft:stripped_dark_oak_log")
TOIT, FAITE = "minecraft:deepslate_tile_stairs", "minecraft:deepslate_tile_slab[type=bottom,waterlogged=false]"
VERRE, SOL = "minecraft:glass_pane", "minecraft:spruce_planks"
Z0, Z1, ZL = 5, 19, 12                     # emprise des bâtiments, ligne de la chaîne
# --- terrain : socle et terrasses
m.box(0, 0, 0, SX - 1, 0, SZ - 1, "minecraft:grass_block[snowy=false]")
T = ((0, 18, 14), (19, 34, 7), (35, SX - 1, 0))          # (x0, x1, niveau du sol)
for (x0, x1, yf) in T[:2]:
    m.box(x0, yf - 1, 2, x1, yf - 1, SZ - 3, "minecraft:dirt")
    m.box(x0, yf, 2, x1, yf, SZ - 3, "minecraft:grass_block[snowy=false]")
    for z in range(4, SZ - 4, 6): m.box(x0 + 2, 1, z, x1 - 2, yf - 2, z, "minecraft:cobblestone")   # voiles porteurs
    # murs de soutènement (face est et côtés)
    m.box(x1, 1, 2, x1, yf, SZ - 3, "minecraft:stone_bricks")
    for z in range(2, SZ - 2, 4):
        m.box(x1 + 1, 1, z, x1 + 1, yf - 2, z, "minecraft:stone_bricks"); m.put(x1 + 1, yf - 1, z, esc("minecraft:stone_brick_stairs", "west"))
    for z in (2, SZ - 3): m.box(x0, 1, z, x1, yf, z, "minecraft:mossy_stone_bricks" if x0 else "minecraft:stone_bricks")
    m.box(x0, yf, 2, x1, yf, 2, "minecraft:stone_brick_slab[type=bottom,waterlogged=false]")
    if x0 == 0: m.box(0, 1, 2, 0, yf, SZ - 3, "minecraft:stone_bricks")
    for x in range(x0 + 3, x1, 5):           # contreforts côté sud
        m.box(x, 1, SZ - 2, x, yf - 2, SZ - 2, "minecraft:stone_bricks"); m.put(x, yf - 1, SZ - 2, esc("minecraft:stone_brick_stairs", "north"))
# --- les trois bâtiments
TD = "minecraft:deepslate_tile_slab[type=bottom,waterlogged=false]"
r3 = appentis(m, 6, 19, Z0, Z1, 14, 8, PL, DS, PO, TOIT, TD, VERRE, SOL)
r2 = appentis(m, 20, 35, Z0, Z1, 7, 8, PL, DS, PO, TOIT, TD, VERRE, SOL)
r1 = appentis(m, 36, 50, Z0 - 1, Z1 + 1, 0, 8, "minecraft:bricks", DS, PO, TOIT, TD, VERRE, "minecraft:polished_andesite")
for (r, x) in ((r3, 11), (r2, 26), (r1, 42)): lanterneau(m, x, r(x) + 1, ZL - 3, ZL + 3, TD)
# raccords couverts entre les bâtiments (le tapis passe dessous)
for (xa, ya) in ((19, 14), (35, 7)):
    for y in range(ya + 1, ya + 6):
        for z in range(ZL - 2, ZL + 3): m.put(xa, y, z, PL if z in (ZL - 2, ZL + 2) else AIR)
    for z in range(ZL - 3, ZL + 4): m.put(xa, ya + 6, z, "minecraft:deepslate_tile_slab[type=bottom,waterlogged=false]")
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
m.put(3, 32, 12, "create:large_cogwheel[axis=z]")                         # molette
for y in range(15, 31): m.put(3, y, 12, "minecraft:iron_bars[east=false,north=false,south=false,waterlogged=false,west=false]")
m.box(2, 14, 11, 4, 14, 13, "minecraft:iron_trapdoor[facing=north,half=top,open=false,powered=false,waterlogged=false]")
# wagonnets du puits vers le bâtiment
for x in range(5, 12): m.put(x, 15, ZL, "minecraft:rail[shape=east_west,waterlogged=false]")
m.put(8, 15, ZL, "minecraft:rail[shape=east_west,waterlogged=false]")
m.box(6, 15, ZL - 1, 6, 17, ZL + 1, AIR)
# --- 1. broyage (terrasse haute) : estrade, trémie, roues
m.box(12, 15, ZL - 2, 16, 15, ZL + 5, "minecraft:polished_deepslate")
m.box(12, 16, ZL - 2, 12, 16, ZL + 5, "airain:airain_railing[facing=west]") if False else None
broyeur(m, 13, 17, ZL, "minecraft:polished_deepslate")
m.put(14, 16, ZL, AIR)
for y in (15, 16): m.put(14, y, ZL, AIR)
# escalier d'accès à la trémie
for i, x in enumerate(range(9, 12)): m.put(x, 15 + i, ZL - 2, esc("minecraft:spruce_stairs", "east"))
# --- 2. tapis : sous l'écart des roues, puis descente vers la galerie du milieu, puis vers le bas
ch = [(14, 15, ZL, "h"), (15, 15, ZL, "h"), (16, 15, ZL, "h"), (17, 15, ZL, "h"), (18, 15, ZL, "h")]
ch += [(19 + i, 14 - i, ZL, "d") for i in range(7)]                     # 19..25, y 14..8
ch += [(x, 8, ZL, "h") for x in range(26, 35)]
ch += [(35 + i, 7 - i, ZL, "d") for i in range(7)]                      # 35..41, y 7..1
ch += [(42, 1, ZL, "h")]
for (x, y, z, s) in ch:
    for dz in (-1, 1): pass
tapis(m, ch)
m.put(14, 16, ZL, AIR)
# arbres sous les tapis (galerie du milieu) : transmission depuis la roue à aubes
for x in range(26, 35, 4): m.put(x, 7, ZL, DS)
# cribles décoratifs le long de la galerie
for x in (28, 31):
    m.put(x, 10, ZL, "airain:airain_grate"); m.put(x, 10, ZL - 1, "airain:airain_support"); m.put(x, 10, ZL + 1, "airain:airain_support")
# galerie du milieu : passerelle le long du tapis, arbre de transmission au plafond, établi, wagonnets
for x in range(26, 35):
    m.put(x, 8, ZL - 2, "minecraft:spruce_slab[type=top,waterlogged=false]") if False else None
for x in range(21, 35):
    m.put(x, 13, ZL + 3, "create:shaft[axis=x]")
for x in (23, 29):
    m.put(x, 13, ZL + 3, "create:cogwheel[axis=x]")
    for y in range(8, 13): m.put(x, y, ZL + 3, log("minecraft:stripped_dark_oak_log"))
for x in range(21, 35): m.put(x, 8, ZL - 4, "minecraft:rail[shape=east_west,waterlogged=false]")
m.put(31, 8, ZL + 5, "minecraft:crafting_table"); m.put(32, 8, ZL + 5, "minecraft:smithing_table"); m.put(33, 8, ZL + 5, "minecraft:barrel[facing=up,open=false]")
m.put(22, 8, ZL + 5, "minecraft:barrel[facing=up,open=false]"); m.put(22, 9, ZL + 5, "minecraft:lantern[hanging=false,waterlogged=false]")
for x in range(26, 34):
    if x % 2 == 0: m.put(x, 9, ZL - 1, "minecraft:spruce_fence[east=true,north=false,south=false,waterlogged=false,west=true]")
lampes(m, 22, 33, ZL, 14); lampes(m, 8, 17, ZL + 3, 21); lampes(m, 38, 49, ZL - 2, 8)
# --- 3. bassin, cœur et réserve (terrasse basse)
xe, xs = bassin_coeur(m, 44, 1, ZL, "airain:cut_airain")
tapis_sortie = [(x, 1, ZL, "h") for x in range(46, 49)]
tapis(m, tapis_sortie)
m.put(46, 1, ZL, "create:belt[casing=false,facing=east,part=start,slope=horizontal,waterlogged=false]")
reserve(m, 49, 1, ZL - 4, ZL + 4)
m.put(49, 1, ZL, "minecraft:barrel[facing=west,open=false]", True)
# quai de chargement à l'est (les lingots partent en wagonnet)
m.box(51, 0, ZL - 4, 51, 0, ZL + 4, "minecraft:polished_andesite")
for z in range(2, SZ - 2): m.put(SX - 1, 1, z, "minecraft:rail[shape=north_south,waterlogged=false]") if False else None
# poste du contremaître (pupitre) et caisses
m.put(39, 1, ZL - 5, "minecraft:lectern[facing=south,has_book=false,powered=false]")
for (x, z) in ((38, 6), (39, 6), (47, 6)): m.put(x, 1, z, "minecraft:barrel[facing=up,open=false]")
for x in range(37, 49):
    if m.get(x, 0, ZL - 2) == "minecraft:polished_andesite": m.put(x, 0, ZL - 2, "minecraft:yellow_terracotta")
# --- cascade et roue à aubes (côté nord)
ZC = 3
for (x0, x1, yf) in T[:2]:
    m.box(x0 + 1, yf, ZC - 1, x1 - 1, yf, ZC + 1, "minecraft:stone_bricks")
    m.box(x0 + 1, yf + 1, ZC - 1, x1 - 1, yf + 1, ZC + 1, "minecraft:stone_bricks")
    m.box(x0 + 1, yf + 1, ZC, x1, yf + 1, ZC, "minecraft:water")
m.box(19, 8, ZC, 19, 14, ZC, "minecraft:water"); m.box(35, 1, ZC, 35, 7, ZC, "minecraft:water")
m.box(36, 0, ZC - 1, 42, 0, ZC + 1, "minecraft:stone_bricks")
m.box(36, 1, ZC, 42, 1, ZC, "minecraft:water")
for x in (38, 41):
    m.put(x, 2, ZC, "create:water_wheel[facing=south]"); m.put(x, 2, ZC + 1, "create:shaft[axis=z]")
# --- escaliers extérieurs entre les terrasses (côté sud, contre le mur)
for (xh, yh) in ((19, 14), (35, 7)):
    for i in range(7):
        x = xh + 1 + i; y = yh - i
        m.put(x, y, SZ - 4, esc("minecraft:spruce_stairs", "west")); m.box(x, 1, SZ - 4, x, y - 1, SZ - 4, "minecraft:stone_bricks") if y > 1 else None
        m.put(x, y + 1, SZ - 5, "minecraft:spruce_fence[east=true,north=false,south=false,waterlogged=false,west=true]")
# --- chemin d'accès et lanternes extérieures
for x in range(0, SX): m.put(x, 0, SZ - 2, "minecraft:dirt_path")
def garder(x, y, z, s):
    if z > 18 and y > 0: return False
    for (r, x0, x1) in ((r3, 5, 20), (r2, 20, 36), (r1, 35, 51)):
        if x0 <= x <= x1 and y >= r(min(max(x, x0 + 1), x1 - 1)) and y > (14 if x0 == 5 else 7 if x0 == 20 else 0) + 1: return False
    return True
coupe(m, SORTIE, "lavoir_a_coupe", garder)
m.ecrire_n = m.ecrire(SORTIE, "lavoir_a")
print("A", m.ecrire_n, "blocs ; vérifiés", len(m.machine))
