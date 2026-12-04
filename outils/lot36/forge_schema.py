# Schéma de la maquette de la forge à vapeur, en vrais blocs, pour la voir en jeu (canon à schéma ou créatif).
# Décor seulement : rien ne fonctionne encore. Même disposition que forge.py.
import sys; sys.path.insert(0, '..')
from pieces import Piece, AIR

O = 1                                   # décalage : la conduite d'arrivée dépasse d'un bloc à l'ouest
P = Piece("airain_plan_forge_vapeur", 21, 15, 11)
def put(x, y, z, s): P.put(x + O, y, z, s)
def box(x0, y0, z0, x1, y1, z1, s):
    for x in range(x0, x1 + 1):
        for y in range(y0, y1 + 1):
            for z in range(z0, z1 + 1): put(x, y, z, s)

# ---- vide intérieur, sol (chevrons d'ardoise, bordure d'airain taillé)
box(1, 1, 1, 17, 13, 9, AIR)
box(0, 0, 0, 18, 0, 10, "airain:cut_airain")
box(1, 0, 1, 17, 0, 9, "airain:herringbone_slate")
# ---- murs en briques réfractaires, piliers d'airain
for x in range(19):
    for z in range(11):
        if x in (0, 18) or z in (0, 10):
            for y in range(1, 8): put(x, y, z, "airain:fire_bricks")
for x in (0, 6, 12, 18):
    for z in (0, 10):
        for y in range(1, 8): put(x, y, z, "airain:airain_pillar[axis=y]")
for x in (0, 18):
    for y in range(1, 8): put(x, y, 5, "airain:airain_pillar[axis=y]")
# corniche
for x in range(19):
    for z in (0, 10): put(x, 8, z, "airain:chiseled_airain")
for z in range(11):
    for x in (0, 18): put(x, 8, z, "airain:chiseled_airain")
# fenêtres en verre serti
for x in (3, 9, 15):
    for y in (3, 4, 5):
        put(x, y, 0, "airain:white_square_leaded_glass"); put(x, y, 10, "airain:white_square_leaded_glass")
# toit à deux pans en bardeaux d'ardoise, pignons en briques
for k in range(5):
    for x in range(-1 + 1, 19):
        put(x, 9 + k, k, "airain:slate_shingle_stairs[facing=south]")
        put(x, 9 + k, 10 - k, "airain:slate_shingle_stairs[facing=north]")
for x in range(19): put(x, 14, 5, "airain:slate_shingle_slab[type=bottom]")
for x in (0, 18):
    for k in range(5):
        for z in range(k + 1, 10 - k): put(x, 9 + k, z, "airain:fire_bricks")
# poutres sous le toit et suspensions
for x in (4, 10, 15):
    for z in range(1, 10): put(x, 8, z, "airain:airain_beam[axis=z]")
    put(x, 7, 3, "airain:airain_pendant_lamp"); put(x, 7, 7, "airain:airain_pendant_lamp")
# grande porte côté sortie (est)
for z in (4, 5, 6):
    for y in (1, 2, 3): put(18, y, z, AIR)
put(18, 4, 4, "airain:chiseled_airain"); put(18, 4, 5, "airain:chiseled_airain"); put(18, 4, 6, "airain:chiseled_airain")

# ---- la conduite qui arrive du haut-fourneau (à brancher sur son trou de coulée)
for x in range(-1, 2): put(x, 2, 5, "airain:airain_pipe[east=true,west=true]")

# ---- le répartiteur (cœur) : corps riveté, couronne ciselée, vanne et manomètre sur le dessus
box(2, 1, 4, 4, 3, 6, "airain:riveted_airain")
box(2, 4, 4, 4, 4, 6, "airain:chiseled_airain")
put(3, 5, 5, "airain:airain_pipe_valve[axis=y,open=true]")
put(3, 6, 5, "airain:airain_gauge[face=floor,facing=east]")
# pastilles de couleur incrustées et manettes sur la face est
for z, c in ((4, "red"), (5, "yellow"), (6, "light_blue")):
    put(4, 3, z, "minecraft:%s_concrete" % c)
    put(5, 2, z, "minecraft:lever[face=wall,facing=east]")
# plaque du répartiteur
put(3, 1, 3, "airain:airain_grate")

# ---- sortie rouge : chaîne de lingotières le long du mur nord (z = 2)
for y in (4,): put(3, y, 3, "airain:airain_pipe[north=true,south=true]")
put(3, 4, 2, "airain:airain_pipe[south=true,east=true]")
put(4, 4, 2, "airain:airain_pipe[west=true,down=true]")
for x in range(4, 17):
    put(x, 1, 2, "airain:riveted_airain")
    put(x, 2, 2, "create:depot")
put(17, 1, 2, "minecraft:barrel[facing=up]")

# ---- sortie jaune : presse à vapeur au centre, moule à blocs dessous
for x in (5, 6): put(x, 1, 5, "airain:airain_pipe[east=true,west=true]")
box(7, 1, 4, 9, 1, 6, "airain:riveted_airain")
put(8, 2, 5, "create:depot")
for x in (7, 9):
    for z in (4, 6):
        for y in range(2, 6): put(x, y, z, "airain:airain_pillar[axis=y]")
box(7, 6, 4, 9, 6, 6, "airain:chiseled_airain")
put(8, 4, 5, "create:mechanical_press[facing=north]")
put(8, 5, 5, "create:shaft[axis=y]")
for x in range(10, 17): put(x, 1, 5, "airain:airain_chute[facing=east,flat=true]")
put(17, 1, 5, "minecraft:barrel[facing=up]")

# ---- sortie bleue : la réserve d'airain liquide (cuve ronde), voyant de niveau, jauge
put(3, 4, 7, "airain:airain_pipe[north=true,south=true]")
put(3, 4, 8, "airain:airain_pipe[north=true,east=true]")
for x in (4, 5, 6): put(x, 4, 8, "airain:airain_pipe[east=true,west=true]")
for y in range(1, 7):
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            if abs(dx) + abs(dz) < 2 or y in (1, 6):
                put(8 + dx, y, 8 + dz, "airain:airain_block" if y in (1, 6) else "airain:cut_airain")
for y in (2, 3, 4, 5): put(8, y, 7, "airain:orange_square_leaded_glass")
put(7, 4, 7, "airain:airain_gauge[face=wall,facing=west]")
put(8, 7, 8, "airain:airain_pipe_valve[axis=y,open=true]")
for x in (10, 11): put(x, 3, 8, "airain:airain_pipe[east=true,west=true]")

# ---- la chaudière (vapeur de la presse) et sa cheminée
box(13, 1, 7, 16, 3, 9, "airain:riveted_airain")
for z in (7, 9):
    for x in (13, 16): put(x, 3, z, AIR)
put(13, 1, 8, "airain:airain_grate"); put(13, 2, 8, "minecraft:blast_furnace[facing=west]")
for y in range(4, 15): put(15, y, 8, "airain:fire_bricks")
put(15, 14, 8, "airain:airain_bars")
for x in range(9, 13): put(x, 5, 6, "airain:airain_pipe[east=true,west=true]")
put(13, 5, 6, "airain:airain_pipe[west=true,down=true]")
put(13, 4, 6, "airain:airain_pipe[up=true,down=true]")
# soute à charbon et coffre de sortie
put(17, 1, 8, "minecraft:chest[facing=west]")
put(14, 1, 6, "minecraft:coal_block")

n = P.ecrire("/home/user/sv/pack/schematics")
print("blocs :", n)
