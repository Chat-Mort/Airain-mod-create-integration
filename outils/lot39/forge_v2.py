# Maquette v2 de la Forge à vapeur (plan impérial d'Auguste Ferrand), 5 déc. 2026.
# Retour de Liam sur la v1 : « un bâtiment simple avec un toit », trop petit, murs plats, intérieur incompréhensible.
# v2 : une vraie usine (halle de 35 × 17 à toit en dents de scie, deux cheminées, chaufferie, quai de chargement, pont roulant)
# et un intérieur qui se lit : trois couloirs de couleur (rouge lingots, jaune blocs, bleu réserve) fléchés au sol.
# Deux fichiers :
#   airain_plan_casting_hall_v2.nbt        l'usine complète (schéma du canon)
#   casting_hall_machine_v2.nbt            la machine seule : ce que le mod vérifierait (le bâtiment autour devient facultatif)
import sys, os, math
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
from pieces import Piece, AIR

SORTIE = sys.argv[1] if len(sys.argv) > 1 else "/mnt/project-files/modpack/maquettes/forge_v2"
SX, SY, SZ = 47, 31, 30
U = Piece("airain_plan_casting_hall_v2", SX, SY, SZ)
MACH = set()                                       # cases de la machine (vérifiées)

def put(x, y, z, s, m=False):
    U.put(x, y, z, s)
    if m: MACH.add((x, y, z))
    elif (x, y, z) in MACH and s != AIR: raise SystemExit('décor sur la machine en %s : %s' % ((x, y, z), s))
    else: MACH.discard((x, y, z))
def box(x0, y0, z0, x1, y1, z1, s, m=False):
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for y in range(min(y0, y1), max(y0, y1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1): put(x, y, z, s, m)
def get(x, y, z): return U.get(x, y, z)

BRIQUE = "airain:fire_bricks"
SOCLE = "airain:slate_bricks"
CISELE = "airain:chiseled_airain"
TAILLE = "airain:cut_airain"
RIVET = "airain:riveted_airain"
NEUF_RIVET = "airain:riveted_airain"
PILIER = "airain:airain_pillar[axis=y]"
VERRE = "airain:white_square_leaded_glass"
ARDOISE = "airain:slate_shingle_stairs"
def esc(mat, face, haut=False): return "%s[facing=%s,half=%s,shape=straight,waterlogged=false]" % (mat, face, "top" if haut else "bottom")
def tuyau(*f): return "airain:airain_pipe[%s]" % ",".join(k + "=true" for k in f)
def vanne(axe): return "airain:airain_pipe_valve[axis=%s,open=true]" % axe
def ligne(coul, axe): return "airain:%s_floor_line[%s]" % (coul, "east=true,west=true" if axe == "x" else "north=true,south=true")
ROUGE, JAUNE, BLEU = "minecraft:red_concrete", "minecraft:yellow_concrete", "minecraft:light_blue_concrete"

# ------------------------------------------------------------------------------------------------ emprise
X0, X1, Z0, Z1, H = 5, 39, 5, 21, 10          # halle : murs de x 5..39, z 5..21, corniche en y 11
box(0, 0, 0, SX - 1, 0, SZ - 1, "minecraft:gravel")                       # cour de l'usine
box(X0, 0, Z0, X1, 0, Z1, "airain:herringbone_slate")
box(X0 + 1, 0, Z0 + 1, X1 - 1, 0, Z1 - 1, "airain:herringbone_slate")
box(0, 1, 0, SX - 1, SY - 1, SZ - 1, AIR)

# ------------------------------------------------------------------------------------------------ murs, socle, pilastres
for x in range(X0, X1 + 1):
    for z in range(Z0, Z1 + 1):
        if x in (X0, X1) or z in (Z0, Z1):
            for y in range(1, H + 1): put(x, y, z, SOCLE if y <= 2 else BRIQUE)
# peau extérieure (murs longs) : une deuxième épaisseur, percée de baies en retrait
BAIES = [(X0 + 3 + 6 * k, X0 + 4 + 6 * k) for k in range(6)]              # baies de 2 entre les pilastres
for (zf, zo, out) in ((Z0, Z0 - 1, "north"), (Z1, Z1 + 1, "south")):
    for x in range(X0 - 1, X1 + 2):
        put(x, 1, zo, esc("airain:slate_brick_stairs", "south" if out == "north" else "north"))   # socle en glacis
        for y in range(2, H + 1): put(x, y, zo, SOCLE if y == 2 else BRIQUE)
    for (a, b) in BAIES:
        for x in (a, b):
            for y in range(3, 9):
                put(x, y, zo, AIR); put(x, y, zf, VERRE)
            put(x, 2, zo, "airain:slate_brick_slab[type=top,waterlogged=false]")                # appui
        put(a, 9, zo, esc("airain:slate_brick_stairs", "east" , True)); put(b, 9, zo, esc("airain:slate_brick_stairs", "west", True))
        put(a - 1, 9, zo, CISELE); put(b + 1, 9, zo, CISELE)                                   # clé de l'arc
    # pilastres en saillie (z0 - 2), chapiteau ciselé
    zp = zo - 1 if out == "north" else zo + 1
    for x in range(X0, X1 + 1, 6):
        put(x, 1, zp, SOCLE); put(x, 2, zp, SOCLE)
        for y in range(3, H + 1): put(x, y, zp, BRIQUE)
        put(x, H + 1, zp, CISELE)
        put(x, 1, zp + (-1 if out == "north" else 1), esc("airain:slate_brick_stairs", "south" if out == "north" else "north"))
    # corniche : bandeau ciselé, sous-face en escaliers retournés
    for x in range(X0 - 1, X1 + 2):
        put(x, H + 1, zo, CISELE)
        if get(x, H + 1, zp) != CISELE: put(x, H + 1, zp, esc("airain:slate_brick_stairs", "south" if out == "north" else "north", True))
# pignons (murs courts) : contreforts
for xf in (X0, X1):
    xo = xf - 1 if xf == X0 else xf + 1
    for z in range(Z0, Z1 + 1, 4):
        for y in range(1, 8): put(xo, y, z, SOCLE if y <= 2 else BRIQUE)
        put(xo, 8, z, esc("airain:slate_brick_stairs", "east" if xf == X0 else "west"))
    for z in range(Z0, Z1 + 1): put(xf, H + 1, z, CISELE)

# ------------------------------------------------------------------------------------------------ toit en dents de scie
DENTS = [(Z0, Z0 + 5), (Z0 + 6, Z0 + 11), (Z0 + 12, Z1)]
for (za, zb) in DENTS:
    n = zb - za
    for x in range(X0, X1 + 1):
        for y in range(H + 2, H + 7):                                      # vitrage vertical tourné au nord
            put(x, y, za, VERRE if x % 3 else "airain:airain_pillar[axis=y]")
        for dz in range(1, n + 1):
            yh = H + 6 - (dz - 1) * 5 // (n - 1 if n > 1 else 1)
            put(x, yh, za + dz, esc(ARDOISE, "north"))
            for y in range(H + 2, yh):
                if x in (X0, X1): put(x, y, za + dz, BRIQUE)
        put(x, H + 7, za, "airain:slate_shingle_slab[type=bottom,waterlogged=false]")
    for y in range(H + 2, H + 7):
        put(X0, y, za, BRIQUE); put(X1, y, za, BRIQUE)
# fermes en treillis sous chaque dent
for x in range(X0 + 6, X1, 6):
    for z in range(Z0 + 1, Z1): put(x, H + 1, z, "airain:airain_lattice_girder[alt=false,axis=z]")

# ------------------------------------------------------------------------------------------------ cheminées (2), fumée
for cx in (X0 + 9, X0 + 25):
    cz = Z0 - 4
    for y in range(1, 29):
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                if (dx, dz) == (0, 0) and y > 2: continue
                put(cx + dx, y, cz + dz, CISELE if y in (12, 20) else (SOCLE if y <= 3 else BRIQUE))
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            if max(abs(dx), abs(dz)) == 2:
                f = "north" if dz == -2 else "south" if dz == 2 else "west" if dx == -2 else "east"
                put(cx + dx, 27, cz + dz, esc("airain:slate_brick_stairs", {"north": "south", "south": "north", "west": "east", "east": "west"}[f], True))
                put(cx + dx, 28, cz + dz, CISELE)
    put(cx, 2, cz, "minecraft:campfire[facing=north,lit=true,signal_fire=true,waterlogged=false]")
    put(cx, 1, cz, "minecraft:hay_block[axis=y]")
    put(cx, 2, cz + 1, BRIQUE)
    for y in range(4, 11): put(cx, y, cz + 2, "airain:airain_downpipe")          # carneau qui rejoint la halle
    for z in (cz + 2, cz + 3): put(cx, 10, z, RIVET)

# ------------------------------------------------------------------------------------------------ chaufferie (annexe sud-est) et réservoir d'eau
A0, A1, B0, B1 = X0 + 21, X1 - 1, Z1 + 2, Z1 + 7
for x in range(A0, A1 + 1):
    for z in range(B0, B1 + 1):
        if x in (A0, A1) or z == B1:
            for y in range(1, 7): put(x, y, z, SOCLE if y <= 2 else BRIQUE)
        put(x, 7, z, RIVET); put(x, 0, z, "airain:herringbone_slate")
    put(x, 8, B1, "airain:airain_railing[north=false,east=true,south=false,west=true]")
for x in range(A0 + 2, A1 - 1, 4):
    for y in (3, 4, 5): put(x, y, B1, VERRE)
for x in range(A0 + 1, A1):                                            # chaudières : corps rivetés, foyers
    if (x - A0) % 5 in (1, 2, 3):
        box(x, 1, B0 + 2, x, 3, B1 - 1, RIVET)
    if (x - A0) % 5 == 2:
        put(x, 1, B0 + 1, "minecraft:blast_furnace[facing=north,lit=true]"); put(x, 4, B0 + 3, "airain:airain_gauge[face=floor,facing=north]")
cx, cz = A1 - 3, B1 - 2
for y in range(8, 16):
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            if (dx, dz) != (0, 0) or y < 9: put(cx + dx, y, cz + dz, BRIQUE if y < 15 else CISELE)
put(cx, 9, cz, "minecraft:campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]")
# réservoir d'eau sur pieds à l'ouest de la chaufferie
rx, rz = X0 + 3, B1 - 2
for (dx, dz) in ((-2, -2), (2, -2), (-2, 2), (2, 2)):
    for y in range(1, 6): put(rx + dx, y, rz + dz, PILIER)
for y in range(6, 12):
    for dx in range(-3, 4):
        for dz in range(-3, 4):
            d = math.hypot(dx, dz)
            if d <= 3.2 and (d > 2.2 or y in (6, 11)): put(rx + dx, y, rz + dz, CISELE if y in (6, 11) or (y == 8 and d > 2.2) else TAILLE)
put(rx, 12, rz, "airain:airain_vent") if False else None
for y in range(1, 6): put(rx + 3, y, rz, tuyau("up", "down"))
put(rx + 3, 6, rz, tuyau("down", "west"))

# ------------------------------------------------------------------------------------------------ entrée sud : porche, plaque, horloge
EX = X0 + 12                              # axe de la porte, dans une travée
for x in range(EX - 2, EX + 3):
    for y in range(1, 6): put(x, y, Z1, AIR); put(x, y, Z1 + 1, AIR)
for x in (EX - 3, EX + 3):
    for y in range(1, 9): put(x, y, Z1 + 2, PILIER)
    put(x, 9, Z1 + 2, CISELE)
for x in range(EX - 3, EX + 4):
    put(x, 6, Z1 + 1, CISELE); put(x, 6, Z1 + 2, CISELE)
    put(x, 7, Z1 + 2, esc("airain:slate_brick_stairs", "north"))
for k, x in enumerate(range(EX - 3, EX + 4)):
    h = 8 + min(k, 6 - k)
    for y in range(7, h + 1): put(x, y, Z1 + 1, SOCLE)
    put(x, h + 1, Z1 + 1, esc(ARDOISE, "east" if k < 3 else "west") if k != 3 else CISELE)
put(EX, 8, Z1 + 2, "airain:dedication_plaque")
put(EX, 10, Z1 + 2, "airain:station_clock[facing=south]")
for x in range(EX - 2, EX + 3): put(x, 0, Z1 + 1, "airain:small_slate_tiles"); put(x, 0, Z1 + 2, "airain:small_slate_tiles"); put(x, 0, Z1 + 3, "airain:small_slate_tiles")

# ------------------------------------------------------------------------------------------------ quai de chargement (est)
for x in range(X1 + 2, X1 + 7):
    for z in range(Z0 + 2, Z1 - 1):
        put(x, 1, z, "airain:cut_slate")
        if x == X1 + 6: put(x, 2, z, "airain:yellow_hazard_stripes")
for z in range(Z0 + 2, Z1 - 1, 5):
    for y in range(2, 8): put(X1 + 6, y, z, PILIER)
for x in range(X1 + 1, X1 + 8):
    for z in range(Z0 + 1, Z1):
        put(x, 8, z, "airain:slate_shingle_slab[type=bottom,waterlogged=false]" if x < X1 + 7 else esc("airain:slate_shingle_stairs", "west"))
for z in range(Z0 + 2, Z1 - 1): put(X1 + 6, 7, z, TAILLE)
for z in range(11, 16):                                             # grande porte est
    for y in range(1, 7): put(X1, y, z, AIR); put(X1 + 1, y, z, AIR)
for y in range(1, 8): put(X1 + 1, y, 10, CISELE); put(X1 + 1, y, 16, CISELE)
for z in range(10, 17): put(X1 + 1, 7, z, CISELE)
for (x, z) in ((X1 + 3, Z0 + 3), (X1 + 4, Z0 + 3), (X1 + 3, Z0 + 4), (X1 + 3, Z1 - 3), (X1 + 4, Z1 - 3)):
    put(x, 2, z, "minecraft:barrel[facing=up,open=false]")
put(X1 + 3, 3, Z0 + 3, "minecraft:barrel[facing=up,open=false]")

# ------------------------------------------------------------------------------------------------ arrivée de la coulée (ouest) : conduite sur chevalet
CZ = 13                                     # axe de la machine (couloir jaune)
for x in range(0, X0):
    put(x, 5, CZ, tuyau("east", "west"))
    if x % 2 == 0:
        for y in range(1, 5): put(x, y, CZ, PILIER)
    put(x, 6, CZ, "airain:airain_catwalk")
put(X0 - 1, 5, CZ, tuyau("west", "down")) ; put(X0 - 1, 4, CZ, tuyau("up", "down")); put(X0 - 1, 3, CZ, tuyau("up", "down"))
put(X0 - 1, 2, CZ, tuyau("up", "down")); put(X0 - 1, 1, CZ, tuyau("up", "east"))
put(X0, 1, CZ, tuyau("west", "east"))                                     # traversée du mur

# ================================================================================================ LA MACHINE (vérifiée)
CX = X0 + 4                                 # le répartiteur
put(X0 + 1, 1, CZ, tuyau("west", "east"), m=True); put(X0 + 2, 1, CZ, tuyau("west", "east"), m=True)
put(CX, 1, CZ, "airain:casting_hall_core[facing=east]", m=True)
for (dx, dz) in ((-1, -1), (1, -1), (-1, 1), (1, 1)): put(CX + dx, 1, CZ + dz, NEUF_RIVET, m=True)
box(CX - 1, 2, CZ - 1, CX + 1, 3, CZ + 1, NEUF_RIVET, m=True)
box(CX - 1, 4, CZ - 1, CX + 1, 4, CZ + 1, "airain:chiseled_airain", m=True)
for y in (2, 3, 4): put(CX, y, CZ, AIR)
put(CX - 1, 5, CZ - 1, "airain:airain_gauge[face=floor,facing=east]", m=True)
put(CX - 1, 1, CZ, AIR); put(CX - 1, 1, CZ, tuyau("west", "east"), m=True)
# --- couloir ROUGE (nord, z = 8) : lingotières
ZR = 8
put(CX, 1, CZ - 2, tuyau("north", "south"), m=True); put(CX, 1, CZ - 3, vanne("z"), m=True); put(CX, 0, CZ - 3, ROUGE, m=True)
put(CX, 1, CZ - 4, tuyau("south", "north"), m=True); put(CX, 1, ZR, tuyau("south", "up"), m=True)
put(CX, 2, ZR, tuyau("down", "east"), m=True)
for x in range(CX + 1, X1 - 3):
    put(x, 1, ZR, NEUF_RIVET, m=True); put(x, 2, ZR, "create:depot", m=True)
    put(x, 3, ZR, tuyau("east", "west") if x < X1 - 4 else tuyau("west", "down"), m=False) if x == CX + 1 else None
put(X1 - 3, 1, ZR, "minecraft:barrel[facing=up,open=false]", m=True); put(X1 - 3, 0, ZR, ROUGE, m=True)
# --- couloir JAUNE (axe, z = 13) : presse à vapeur et moule à blocs
put(CX + 2, 1, CZ, tuyau("east", "west"), m=True); put(CX + 3, 1, CZ, vanne("x"), m=True); put(CX + 3, 0, CZ, JAUNE, m=True)
put(CX + 4, 1, CZ, tuyau("east", "west"), m=True)
PX = CX + 7
box(PX - 1, 1, CZ - 1, PX + 1, 1, CZ + 1, NEUF_RIVET, m=True)
put(PX, 2, CZ, "create:depot", m=True)
for (dx, dz) in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
    for y in range(2, 6): put(PX + dx, y, CZ + dz, PILIER, m=True)
box(PX - 1, 6, CZ - 1, PX + 1, 6, CZ + 1, "airain:chiseled_airain", m=True)
put(PX, 4, CZ, "create:mechanical_press[facing=north]", m=True)
put(PX + 1, 1, CZ - 2, AIR)
for x in range(PX + 2, X1 - 3): put(x, 1, CZ, "airain:airain_chute[facing=east,flat=true]", m=True)
put(X1 - 3, 1, CZ, "minecraft:barrel[facing=up,open=false]", m=True); put(X1 - 3, 0, CZ, JAUNE, m=True)
# --- couloir BLEU (sud, z = 18) : la réserve ronde
ZB = 18
put(CX, 1, CZ + 2, tuyau("north", "south"), m=True); put(CX, 1, CZ + 3, vanne("z"), m=True); put(CX, 0, CZ + 3, BLEU, m=True)
put(CX, 1, CZ + 4, tuyau("north", "east"), m=True)
for x in range(CX + 1, CX + 5): put(x, 1, ZB - 1, tuyau("east", "west"), m=True)
RX = CX + 7
for y in range(1, 9):
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            d = math.hypot(dx, dz)
            if d > 2.5: continue
            if y in (1, 8): put(RX + dx, y, ZB - 1 + dz, "airain:airain_block", m=True)
            elif d > 1.5: put(RX + dx, y, ZB - 1 + dz, "airain:orange_square_leaded_glass" if dx == 0 and dz == -2 else "airain:cut_airain", m=True)
put(RX - 1, 5, ZB - 3, "airain:airain_gauge[face=wall,facing=north]", m=True)
put(CX + 5, 1, ZB - 1, tuyau("west", "east"), m=True)

# ------------------------------------------------------------------------------------------------ lisibilité : couloirs peints et fléchés
for x in range(CX + 2, X1 - 2):
    for (z, c) in ((ZR - 1, "red"), (ZR + 1, "red"), (CZ - 2, "yellow"), (CZ + 2, "yellow")):
        if get(x, 1, z) == AIR: put(x, 1, z, ligne(c, "x"))
    for (z, c) in ((ZR + 1, "red"), (CZ + 2, "yellow")):
        pass
for x in range(CX + 4, X1 - 4, 6):
    if get(x, 1, ZR + 1) not in (AIR,) or True: put(x, 1, ZR + 1, "airain:white_floor_arrow[facing=east]")
    put(x, 1, CZ + 2, "airain:yellow_floor_arrow[facing=east]")
for x in range(X0 + 1, X1):                                                # allée de circulation dégagée (bandes)
    for z in (Z1 - 2,):
        if get(x, 1, z) == AIR: put(x, 1, z, "airain:white_floor_line[east=true,west=true]")
# tableaux de service au-dessus de chaque vanne : couleur et rôle (texte à mettre dans le mod)
put(CX - 2, 3, CZ - 3, "airain:duty_board[facing=east]")
put(CX - 2, 3, CZ + 3, "airain:duty_board[facing=east]")
put(EX, 3, Z1 - 1, "airain:duty_board[facing=north]")             # mode d'emploi à l'entrée

# ------------------------------------------------------------------------------------------------ pont roulant, passerelle, éclairage
for z in (Z0 + 1, Z1 - 1):
    for x in range(X0 + 1, X1): put(x, 9, z, "airain:airain_beam[axis=x,turned=false]")
PRX = X0 + 18
for z in range(Z0 + 1, Z1): put(PRX, 9, z, "airain:airain_lattice_girder[alt=false,axis=z]")
for y in range(5, 9): put(PRX, y, CZ, "airain:airain_chain[axis=y]")
put(PRX, 4, CZ, "minecraft:cauldron")                                   # poche de coulée au crochet
for x in range(X0 + 1, X1 - 1):                                       # passerelle le long du mur nord
    put(x, 6, Z0 + 1, "airain:airain_catwalk")
    put(x, 7, Z0 + 2, "airain:airain_railing[north=false,east=true,south=false,west=true]")
for y in range(1, 7): put(X1 - 1, y, Z0 + 2, "airain:airain_ladder[facing=west,waterlogged=false]")
for x in range(X0 + 3, X1, 6):
    for z in (ZR + 2, CZ + 3, ZB + 2):
        put(x, 10, z, "airain:airain_chain[axis=y]"); put(x, 9, z, "airain:airain_pendant_lamp")
# tuyauterie de vapeur : de la chaufferie à la presse, sous la corniche
SX_ = PX + 3                                                          # descente de vapeur, à l'est de la réserve
for x in range(SX_, A0 + 2): put(x, 8, Z1 - 1, tuyau("east", "west"))
put(SX_, 8, Z1 - 1, tuyau("east", "north"))
for z in range(CZ + 1, Z1 - 1): put(SX_, 8, z, tuyau("north", "south"))
put(SX_, 8, CZ, tuyau("south", "down")); put(SX_, 7, CZ, tuyau("up", "west"))
put(PX + 2, 7, CZ, tuyau("east", "west")); put(PX + 1, 7, CZ, tuyau("east", "west")); put(PX, 7, CZ, tuyau("east", "down"))
put(A0 + 2, 8, Z1, tuyau("north", "south")); put(A0 + 2, 8, Z1 + 1, tuyau("north", "down"))
# outils au mur
for x in range(X0 + 26, X0 + 31): put(x, 3, Z0 + 1, "airain:tool_board[facing=south]")

# ================================================================================================ écriture
os.makedirs(SORTIE, exist_ok=True)
print("usine", U.ecrire(SORTIE), "blocs")
xs = [p[0] for p in MACH]; ys = [p[1] for p in MACH]; zs = [p[2] for p in MACH]
M = Piece("casting_hall_machine_v2", max(xs) - min(xs) + 1, max(ys) - min(ys) + 1, max(zs) - min(zs) + 1)
for (x, y, z) in MACH: M.put(x - min(xs), y - min(ys), z - min(zs), U.get(x, y, z))
print("machine", M.ecrire(SORTIE), "blocs vérifiés")
