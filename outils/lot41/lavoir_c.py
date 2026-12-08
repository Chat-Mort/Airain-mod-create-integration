# Maquette C du lavoir : carreau de mine (8 déc. 2026). Silo à minerai sur pieds, convoyeur couvert qui monte à l'étage
# de broyage de la laverie (brique, deux niveaux), descente en goulotte vers le bassin du cœur, chaufferie à vapeur
# et grande cheminée, cour pavée, voie de wagonnets et terril.
import math
from commun import *
SORTIE = sys.argv[1] if len(sys.argv) > 1 else "/tmp/lavoir"
SX, SY, SZ = 66, 36, 34
DX = 7
m = Maquette("lavoir_c", SX, SY, SZ)
ZL = 11
BR, DS, PO = "minecraft:bricks", "minecraft:deepslate_bricks", log("minecraft:stripped_dark_oak_log")
TOIT, TD = "minecraft:deepslate_tile_stairs", "minecraft:deepslate_tile_slab[type=bottom,waterlogged=false]"
VERRE = "airain:white_square_leaded_glass"
m.box(0, 0, 0, SX - 1, 0, SZ - 1, "minecraft:grass_block[snowy=false]")
m.box(0, 0, 19, SX - 1, 0, 26, "minecraft:cobblestone")
for x in range(0, SX, 3):
    for z in range(19, 27): m.put(x, 0, z, "minecraft:andesite" if (x + z) % 2 else "minecraft:cobblestone")
# --- silo sur pieds (centre 7, ZL)
CX = 7
for x in range(CX - 5, CX + 6):
    for z in range(ZL - 5, ZL + 6):
        d = math.hypot(x - CX, z - ZL)
        if d <= 4.5:
            for y in range(6, 20):
                if d > 3.5: m.put(x, y, z, "create:industrial_iron_block" if y in (6, 12, 19) else "minecraft:polished_deepslate")
                else: m.put(x, y, z, AIR)
            m.put(x, 6, z, "create:industrial_iron_block")
            # toit conique
            for k in range(5):
                if d <= 4.5 - k and d > 3.5 - k: m.put(x, 20 + k, z, "minecraft:deepslate_tiles" if k < 4 else TD)
for (x, z) in ((CX - 3, ZL - 3), (CX + 3, ZL - 3), (CX - 3, ZL + 3), (CX + 3, ZL + 3)):
    for y in range(1, 6): m.put(x, y, z, "minecraft:polished_deepslate")
m.box(CX - 1, 3, ZL - 1, CX + 1, 5, ZL + 1, "create:industrial_iron_block")
m.put(CX, 3, ZL, AIR); m.put(CX, 4, ZL, AIR); m.put(CX, 5, ZL, "minecraft:hopper[enabled=true,facing=down]")
m.put(CX, 4, ZL, "create:chute[facing=down,shape=normal]")
# échelle et passerelle de remplissage
for y in range(1, 21): m.put(CX - 5, y, ZL, "minecraft:ladder[facing=west,waterlogged=false]") if False else None
for y in range(1, 20): m.put(CX, y, ZL + 5, "minecraft:ladder[facing=south,waterlogged=false]")
# voie de wagonnets qui passe sous le silo et file vers le quai
for x in range(0, SX): m.put(x, 1, 22, "minecraft:rail[shape=east_west,waterlogged=false]")
# --- convoyeur couvert : du pied du silo (y 3) à l'étage de broyage (y 13)
ch = [(CX, 2, ZL, "h"), (CX + 1, 2, ZL, "h"), (CX + 2, 2, ZL, "h")]
ch += [(CX + 3 + i, 2 + i, ZL, "u") for i in range(11)]       # x 10..20, y 2..12
ch += [(x, 13, ZL, "h") for x in range(21, 25 + DX)]
for i, (x, y, z, s) in enumerate(ch):
    part = "start" if i == 0 else ("end" if i == len(ch) - 1 else "middle")
    m.put(x, y, z, "create:belt[casing=false,facing=east,part=%s,slope=%s,waterlogged=false]" % (part, "upward" if s == "u" else "horizontal"))
    m.tapis.append((x, y, z))
    for dy in (1, 2): m.put(x, y + dy, z, AIR)
for (x, y, z, s) in ch:
    if True:
        if x < 18 + DX and x > CX + 2:
            for dz in (-1, 1):
                for dy in range(0, 4): m.put(x, y + dy, z + dz, "minecraft:spruce_planks" if dy != 2 else "minecraft:glass_pane")
                m.put(x, y + 4, z + dz, TD)
            m.put(x, y + 4, z, "minecraft:spruce_planks"); m.put(x, y - 1, z, "minecraft:spruce_planks")
            if x % 3 == 0 or (s == "h" and x % 2 == 0):
                for yy in range(1, y - 1): m.put(x, yy, z - 1, PO); m.put(x, yy, z + 1, PO)
# --- la laverie : deux niveaux en brique (tout ce qui suit est décalé de DX vers l'est)
m.dx = DX
X0, X1, Z0, Z1 = 18, 42, 4, 18
r = batiment(m, X0, X1, Z0, Z1, 0, 18, BR, DS, PO, TOIT, TD, VERRE, "minecraft:polished_andesite", pas=4)
for x in range(X0, X1 + 1):
    for z in (Z0, Z1): m.put(x, 9, z, "minecraft:stone_bricks"); m.put(x, 10, z, "minecraft:stone_bricks") if m.get(x, 10, z) == VERRE else None
# plancher de l'étage de broyage
m.box(X0 + 1, 10, Z0 + 1, 31, 10, Z1 - 1, "minecraft:spruce_planks")
for x in range(X0 + 2, 31, 4):
    for z in (Z0 + 4, Z1 - 4):
        for y in range(1, 10): m.put(x, y, z, PO)
m.put(X0, 13, ZL, AIR); m.put(X0, 14, ZL, AIR); m.put(X0, 12, ZL, AIR)
broyeur(m, 24, 12, ZL, "minecraft:spruce_planks")
m.put(25, 11, ZL, AIR); m.put(25, 12, ZL, AIR)
for y in range(2, 12): m.put(25, y, ZL, "create:chute[facing=down,shape=normal]")
m.put(25, 13, ZL, "minecraft:hopper[enabled=true,facing=down]")
m.put(25, 14, ZL, AIR)
# garde-corps du plancher
for z in range(Z0 + 1, Z1):
    if z != ZL: m.put(31, 11, z, "minecraft:spruce_fence[east=false,north=true,south=true,waterlogged=false,west=false]")
for i in range(9): m.put(32 + i, 1 + i, Z1 - 2, esc("minecraft:spruce_stairs", "east")) if False else None
for i in range(9): m.put(31 - i, 1 + i, Z1 - 1, esc("minecraft:spruce_stairs", "west")) if False else None
# --- rez-de-chaussée : tapis du pied de la goulotte au cœur, bassin, réserve
tapis(m, [(x, 1, ZL, "h") for x in range(25, 34)])
bassin_coeur(m, 36, 1, ZL, "airain:cut_airain")
tapis(m, [(x, 1, ZL, "h") for x in range(38, 41)])
reserve(m, 41, 1, ZL - 4, ZL + 4)
lampes(m, 21, 40, ZL - 3, 9); lampes(m, 21, 30, ZL + 3, 17)
# portail sur la cour
for x in range(28, 33):
    for y in range(1, 6): m.put(x, y, Z1, AIR)
# --- chaufferie à vapeur et cheminée
batiment(m, 44, 54, 4, 14, 0, 8, BR, DS, PO, TOIT, TD, VERRE, "minecraft:polished_andesite", pas=5)
for y in (1, 2, 3): m.put(48, y, 9, "create:fluid_tank")
m.put(48, 0, 9, "create:blaze_burner[blaze=smouldering,facing=north]") if False else None
m.put(47, 2, 9, "create:steam_engine[face=wall,facing=west,waterlogged=false]")
for x in range(42, 47): m.put(x, 2, 9, "create:shaft[axis=x]")
for x in range(31, 42): m.put(x, 8, ZL + 4, "create:shaft[axis=x]")
for y in range(1, 34):
    for x in range(56, 59):
        for z in range(8, 11):
            bord = x in (56, 58) or z in (8, 10)
            if bord: m.put(x, y, z, "minecraft:deepslate_bricks" if y < 4 or y in (20, 33) else BR)
            else: m.put(x, y, z, AIR)
for x in range(55, 60):
    for z in range(7, 12):
        if x in (55, 59) or z in (7, 11): m.put(x, 30, z, "minecraft:deepslate_brick_slab[type=top,waterlogged=false]")
# tas de charbon
m.box(44, 1, 20, 47, 1, 21, "minecraft:coal_block"); m.put(45, 2, 20, "minecraft:coal_block")
m.dx = 0
# --- terril (stériles) derrière le silo
for x in range(0, 16):
    for z in range(27, SZ):
        h = int(7 - math.hypot((x - 7) * 0.8, (z - 32) * 1.2))
        for y in range(1, h + 1): m.put(x, y, z, "minecraft:gravel" if (x + y + z) % 5 else "minecraft:tuff")
# quai : wagonnets et barrière
for x in range(50, 62): m.put(x, 1, 25, "minecraft:spruce_fence[east=true,north=false,south=false,waterlogged=false,west=true]")
def garder(x, y, z, s):
    x -= DX
    if X0 <= x <= X1 and z > 17 and y > 0: return False
    if X0 <= x <= X1 and y >= 19: return False
    return True
coupe(m, SORTIE, "lavoir_c_coupe", garder)
print("C", m.ecrire(SORTIE, "lavoir_c"), "blocs ; vérifiés", len(m.machine))
