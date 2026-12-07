# Maquette v2 de la Forge à vapeur (plan impérial d'Auguste Ferrand), 5 déc. 2026.
# Retour de Liam sur la v1 : « un bâtiment simple avec un toit », trop petit, murs plats, intérieur incompréhensible.
# v2 : une vraie usine (halle de 35 × 17 à toit en dents de scie, deux cheminées, chaufferie, quai de chargement, pont roulant)
# et un intérieur qui se lit : trois couloirs de couleur (rouge lingots, jaune blocs, bleu réserve) fléchés au sol.
# Deux fichiers :
#   airain_plan_casting_hall_v4.nbt        l'usine complète (schéma du canon)
#   casting_hall_machine_v2.nbt            la machine seule : ce que le mod vérifierait (le bâtiment autour devient facultatif)
import sys, os, math
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
from pieces import Piece, AIR

SORTIE = sys.argv[1] if len(sys.argv) > 1 and not sys.argv[1].startswith("--") else "/mnt/project-files/modpack/maquettes/forge_v9"
# v7 : trois coques au choix autour de la même machine (Liam : varier les blocs, pas seulement ceux du mod)
STYLE = next((a.split("=")[1] for a in sys.argv if a.startswith("--style=")), "brique")
STYLES = {
    # filature en brique rouge : socle de deepslate, chaînages de pierre, toit en dents de scie en tuiles de deepslate
    "brique": dict(BRIQUE="minecraft:bricks", SOCLE="minecraft:deepslate_bricks", CISELE="minecraft:chiseled_stone_bricks",
                   PILIER="minecraft:polished_basalt[axis=y]", VERRE="airain:white_square_leaded_glass",
                   ARDOISE="minecraft:deepslate_tile_stairs", TOIT_DALLE="minecraft:deepslate_tile_slab", SOC_ESC="minecraft:deepslate_brick_stairs",
                   SOC_DALLE="minecraft:deepslate_brick_slab", BANDEAU="minecraft:stone_bricks", PAVE="minecraft:stone_bricks", TOIT="scie", LARGE=2),
    # halle de fer et de verre : ossature d'acier, grands vitrages, voûte vitrée
    "metal": dict(BRIQUE="create:andesite_casing", SOCLE="minecraft:polished_blackstone_bricks", CISELE="create:industrial_iron_block",
                  PILIER="create:industrial_iron_block", VERRE="create:framed_glass",
                  ARDOISE="minecraft:polished_blackstone_brick_stairs", TOIT_DALLE="minecraft:polished_blackstone_brick_slab", SOC_ESC="minecraft:polished_blackstone_brick_stairs",
                  SOC_DALLE="minecraft:polished_blackstone_brick_slab", BANDEAU="create:industrial_iron_block", PAVE="minecraft:polished_andesite", TOIT="voute", LARGE=5),
    # fonderie de pierre : tuf taillé, soubassement de deepslate poli, toit à deux pentes raides
    "pierre": dict(BRIQUE="minecraft:tuff_bricks", SOCLE="minecraft:polished_deepslate", CISELE="minecraft:chiseled_tuff_bricks",
                   PILIER="minecraft:polished_tuff", VERRE="minecraft:glass",
                   ARDOISE="minecraft:deepslate_tile_stairs", TOIT_DALLE="minecraft:deepslate_tile_slab", SOC_ESC="minecraft:polished_deepslate_stairs",
                   SOC_DALLE="minecraft:polished_deepslate_slab", BANDEAU="minecraft:polished_tuff", PAVE="minecraft:polished_tuff", TOIT="pignon", LARGE=2),
}[STYLE]
SORTIE = os.path.join(SORTIE, STYLE)
BRIQUE2 = "minecraft:bricks" if STYLE == "metal" else STYLES["BRIQUE"]      # cheminées et chaufferie : maçonnées
SX, SY, SZ = 47, 31, 30
OFF = 2                                            # v5 : cour élargie au nord (le couronnement des cheminées était coupé)
U = Piece("airain_plan_casting_hall_v9", SX, SY, SZ + OFF)
MACH = set()                                       # cases de la machine (vérifiées)

def put(x, y, z, s, m=False):
    U.put(x, y, z + OFF, s)
    if m: MACH.add((x, y, z))
    elif (x, y, z) in MACH and s != AIR: raise SystemExit('décor sur la machine en %s : %s' % ((x, y, z), s))
    else: MACH.discard((x, y, z))
def box(x0, y0, z0, x1, y1, z1, s, m=False):
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for y in range(min(y0, y1), max(y0, y1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1): put(x, y, z, s, m)
def get(x, y, z): return U.get(x, y, z + OFF)

BRIQUE = STYLES["BRIQUE"]
SOCLE = STYLES["SOCLE"]
CISELE = STYLES["CISELE"]
SOC_ESC, SOC_DALLE, BANDEAU, PAVE, TOIT_DALLE = STYLES["SOC_ESC"], STYLES["SOC_DALLE"], STYLES["BANDEAU"], STYLES["PAVE"], STYLES["TOIT_DALLE"]
TAILLE = "airain:cut_airain"
RIVET = "airain:riveted_airain"
NEUF_RIVET = "airain:airain_block"                # corps de machine : airain lisse (le riveté ressemble à des tiroirs)
PILIER = STYLES["PILIER"]
VERRE = STYLES["VERRE"]
ARDOISE = STYLES["ARDOISE"]
def esc(mat, face, haut=False): return "%s[facing=%s,half=%s,shape=straight,waterlogged=false]" % (mat, face, "top" if haut else "bottom")
def tuyau(*f): return "airain:airain_pipe[%s]" % ",".join(k + "=true" for k in f)
def vanne(axe): return "airain:airain_pipe_valve[axis=%s,open=true]" % axe
def ligne(coul, axe): return "airain:%s_floor_line[%s]" % (coul, "east=true,west=true" if axe == "x" else "north=true,south=true")
ROUGE, JAUNE, BLEU = "minecraft:red_concrete", "minecraft:yellow_concrete", "minecraft:light_blue_concrete"

# ------------------------------------------------------------------------------------------------ emprise
X0, X1, Z0, Z1, H = 5, 39, 5, 21, 10          # halle : murs de x 5..39, z 5..21, corniche en y 11
box(0, 0, -OFF, SX - 1, 0, SZ - 1, "minecraft:gravel")                       # cour de l'usine
box(X0, 0, Z0, X1, 0, Z1, "airain:herringbone_slate")
box(X0 + 1, 0, Z0 + 1, X1 - 1, 0, Z1 - 1, "airain:herringbone_slate")
box(0, 1, -OFF, SX - 1, SY - 1, SZ - 1, AIR)

# ------------------------------------------------------------------------------------------------ murs, socle, pilastres
for x in range(X0, X1 + 1):
    for z in range(Z0, Z1 + 1):
        if x in (X0, X1) or z in (Z0, Z1):
            for y in range(1, H + 1): put(x, y, z, SOCLE if y <= 2 else BRIQUE)
# peau extérieure (murs longs) : une deuxième épaisseur, percée de baies en retrait
BAIES = [(X0 + 3 + 6 * k, X0 + 4 + 6 * k) if STYLES["LARGE"] == 2 else (X0 + 1 + 6 * k, X0 + 5 + 6 * k) for k in range(6)]
for (zf, zo, out) in ((Z0, Z0 - 1, "north"), (Z1, Z1 + 1, "south")):
    for x in range(X0 - 1, X1 + 2):
        put(x, 1, zo, esc(SOC_ESC, "south" if out == "north" else "north"))   # socle en glacis
        for y in range(2, H + 1): put(x, y, zo, SOCLE if y == 2 else BRIQUE)
    for (a, b) in BAIES:
        for x in range(a, b + 1):
            for y in range(3, 9 if STYLE != "metal" else 10):
                put(x, y, zo, AIR); put(x, y, zf, VERRE)
            put(x, 2, zo, SOC_DALLE + "[type=top,waterlogged=false]")                # appui
        put(a, 9, zo, esc(SOC_ESC, "east" , True)); put(b, 9, zo, esc(SOC_ESC, "west", True))
        put(a - 1, 9, zo, CISELE); put(b + 1, 9, zo, CISELE)                                   # clé de l'arc
    # pilastres en saillie (z0 - 2), chapiteau ciselé
    zp = zo - 1 if out == "north" else zo + 1
    for x in range(X0, X1 + 1, 6):
        if out == "south" and abs(x - (X0 + 12)) <= 3: continue          # v5 : pas de pilastre au milieu de la porte
        put(x, 1, zp, SOCLE); put(x, 2, zp, SOCLE)
        for y in range(3, H + 1): put(x, y, zp, BANDEAU if STYLE == "brique" and (y // 2) % 2 == 0 else BRIQUE)
        put(x, H + 1, zp, CISELE)
        put(x, 1, zp + (-1 if out == "north" else 1), esc(SOC_ESC, "south" if out == "north" else "north"))
    # corniche : bandeau ciselé, sous-face en escaliers retournés
    for x in range(X0 - 1, X1 + 2):
        put(x, H + 1, zo, BANDEAU)
        if get(x, H + 1, zp) != CISELE: put(x, H + 1, zp, esc(SOC_ESC, "south" if out == "north" else "north", True))
# pignons (murs courts) : contreforts
for xf in (X0, X1):
    xo = xf - 1 if xf == X0 else xf + 1
    for z in range(Z0, Z1 + 1, 4):
        for y in range(1, 8): put(xo, y, z, SOCLE if y <= 2 else BRIQUE)
        put(xo, 8, z, esc(SOC_ESC, "east" if xf == X0 else "west"))
    for z in range(Z0, Z1 + 1): put(xf, H + 1, z, CISELE)

# ------------------------------------------------------------------------------------------------ toit (selon le style)
DENTS = [(Z0, Z0 + 5), (Z0 + 6, Z0 + 11), (Z0 + 12, Z1)]
ZC = (Z0 + Z1) // 2
if STYLES["TOIT"] == "scie":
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
            put(x, H + 7, za, TOIT_DALLE + "[type=bottom,waterlogged=false]")
        for y in range(H + 2, H + 7):
            put(X0, y, za, BRIQUE); put(X1, y, za, BRIQUE)

elif STYLES["TOIT"] == "voute":
    # voûte vitrée en plein cintre, arcs d'acier toutes les 6 travées, pignons pleins percés d'un oculus
    def hv(z): return H + 1 + round(7 * math.sqrt(max(0.0, 1 - ((z - ZC) / 8.6) ** 2)))
    for x in range(X0, X1 + 1):
        for z in range(Z0, Z1 + 1):
            h = hv(z); lo = min(h, hv(z - 1) if z > Z0 else h, hv(z + 1) if z < Z1 else h)
            for y in range(lo, h + 1):
                if x in (X0, X1): put(x, y, z, BRIQUE)
                else: put(x, y, z, "create:industrial_iron_block" if (x - X0) % 6 == 0 else VERRE)
            if x in (X0, X1):
                for y in range(H + 1, lo): put(x, y, z, BRIQUE)
        put(x, hv(ZC) + 1, ZC, TOIT_DALLE + "[type=bottom,waterlogged=false]")
    for xf in (X0, X1):
        for (dy, dz) in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)): put(xf, H + 4 + dy, ZC + dz, VERRE)
else:
    # deux pentes raides, faîtage d'ardoise, pignons pleins avec oculus et lucarnes de toit
    def hp(z): return H + 1 + (z - (Z0 - 1) if z <= ZC else (Z1 + 1) - z)
    for x in range(X0 - 1, X1 + 2):
        for z in range(Z0 - 1, Z1 + 2):
            h = hp(z)
            if z == ZC: put(x, h, z, TOIT_DALLE + "[type=bottom,waterlogged=false]"); put(x, h - 1, z, CISELE if x in (X0 - 1, X1 + 1) else BRIQUE)
            else: put(x, h, z, esc(ARDOISE, "south" if z < ZC else "north"))
            if x in (X0, X1):
                for y in range(H + 1, h): put(x, y, z, BRIQUE)
    for xf in (X0, X1):
        for (dy, dz) in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)): put(xf, H + 5 + dy, ZC + dz, VERRE)
    for x in range(X0 + 3, X1, 6):                                       # verrières dans la pente nord
        for z in range(Z0 + 2, ZC - 1): put(x, hp(z), z, VERRE); put(x + 1, hp(z), z, VERRE)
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
                put(cx + dx, y, cz + dz, BANDEAU if y in (12, 20) else (SOCLE if y <= 3 else BRIQUE2))
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            if max(abs(dx), abs(dz)) == 2:
                f = "north" if dz == -2 else "south" if dz == 2 else "west" if dx == -2 else "east"
                put(cx + dx, 27, cz + dz, esc(SOC_ESC, {"north": "south", "south": "north", "west": "east", "east": "west"}[f], True))
                put(cx + dx, 28, cz + dz, CISELE)
    put(cx, 2, cz, "minecraft:campfire[facing=north,lit=true,signal_fire=true,waterlogged=false]")
    put(cx, 1, cz, "minecraft:hay_block[axis=y]")
    put(cx, 2, cz + 1, BRIQUE)
    for y in range(4, 11): put(cx, y, cz + 2, "airain:airain_downpipe")          # carneau qui rejoint la halle
    for z in (cz + 2, cz + 3): put(cx, 10, z, BRIQUE)

# ------------------------------------------------------------------------------------------------ chaufferie (annexe sud-est) et réservoir d'eau
A0, A1, B0, B1 = X0 + 21, X1 - 1, Z1 + 2, Z1 + 7
for x in range(A0, A1 + 1):
    for z in range(B0, B1 + 1):
        if x in (A0, A1) or z == B1:
            for y in range(1, 7): put(x, y, z, SOCLE if y <= 2 else BRIQUE2)
        put(x, 0, z, "airain:herringbone_slate")
        yt = 7 + (B1 - z) // 2                                                   # v8 : appentis
        put(x, yt, z, esc(ARDOISE, "north"))
        for y in range(7, yt): put(x, y, z, BRIQUE2 if x in (A0, A1) else BANDEAU if y == 7 else AIR)
    put(x, 7 + (B1 - B0) // 2 + 1, B0, esc(ARDOISE, "north"))
for x in range(A0 + 2, A1 - 1, 4):
    for y in (3, 4, 5): put(x, y, B1, VERRE)
for x in range(A0 + 1, A1):                                            # chaudières : corps rivetés, foyers
    if (x - A0) % 5 in (1, 2, 3):
        box(x, 1, B0 + 2, x, 3, B1 - 1, RIVET)
    if (x - A0) % 5 == 2:
        put(x, 1, B0 + 1, "minecraft:blast_furnace[facing=north,lit=true]"); put(x, 4, B0 + 3, "airain:airain_gauge[face=floor,facing=north]")
cx, cz = A1 - 3, B1 - 2
for y in range(7, 17):
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            if (dx, dz) != (0, 0) or y < 9: put(cx + dx, y, cz + dz, BRIQUE2 if y < 16 else BANDEAU)
put(cx, 9, cz, "minecraft:campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]")
# réservoir d'eau sur pieds à l'ouest de la chaufferie
rx, rz = A1 + 5, B1 - 2                                   # v8 : à côté de la chaufferie qu'il alimente
for (dx, dz) in ((-2, -2), (2, -2), (-2, 2), (2, 2)):
    for y in range(1, 6): put(rx + dx, y, rz + dz, PILIER)
for y in range(6, 12):
    for dx in range(-3, 4):
        for dz in range(-3, 4):
            d = math.hypot(dx, dz)
            if d <= 3.2 and (d > 2.2 or y in (6, 11)): put(rx + dx, y, rz + dz, CISELE if y in (6, 11) or (y == 8 and d > 2.2) else TAILLE)
put(rx, 12, rz, "airain:airain_vent") if False else None
put(rx - 3, 6, rz, tuyau("east", "down"))
for y in range(4, 6): put(rx - 3, y, rz, tuyau("up", "down"))
put(rx - 3, 3, rz, tuyau("up", "west"))
for x in range(A1 + 1, rx - 3): put(x, 3, rz, tuyau("east", "west"))
# cour à charbon à l'ouest (l'ancienne place du château d'eau)
for x in range(X0 - 1, X0 + 6):
    for z in (B0 + 1, B1):
        put(x, 1, z, "minecraft:stone_brick_wall[east=low,west=low,north=none,south=none,up=true,waterlogged=false]")
for z in range(B0 + 1, B1 + 1):
    put(X0 + 6, 1, z, "minecraft:stone_brick_wall[north=low,south=low,east=none,west=none,up=true,waterlogged=false]")
for x in range(X0 - 1, X0 + 6):
    for z in range(B0 + 2, B1):
        put(x, 0, z, "minecraft:coarse_dirt")
        if (x + z) % 3: put(x, 1, z, "minecraft:coal_block" if (x * 7 + z) % 4 else "minecraft:gravel")
        if (x + z) % 5 == 0: put(x, 2, z, "minecraft:coal_block")

# ------------------------------------------------------------------------------------------------ entrée sud : porche, plaque, horloge
EX = X0 + 12                              # axe de la porte, dans une travée
for x in range(EX - 2, EX + 3):
    for y in range(1, 6): put(x, y, Z1, AIR); put(x, y, Z1 + 1, AIR)
for x in (EX - 3, EX + 3):
    for y in range(1, 9): put(x, y, Z1 + 2, PILIER)
    put(x, 9, Z1 + 2, CISELE)
for x in range(EX - 3, EX + 4):
    put(x, 6, Z1 + 1, CISELE); put(x, 6, Z1 + 2, CISELE)
    put(x, 7, Z1 + 2, esc(SOC_ESC, "north"))
for k, x in enumerate(range(EX - 3, EX + 4)):
    h = 8 + min(k, 6 - k)
    for y in range(7, h + 1): put(x, y, Z1 + 1, SOCLE)
    put(x, h + 1, Z1 + 1, esc(ARDOISE, "east" if k < 3 else "west") if k != 3 else CISELE)
put(EX, 8, Z1 + 2, "airain:dedication_plaque")
put(EX, 10, Z1 + 2, "airain:station_clock[facing=south]")
for x in range(EX - 2, EX + 3): put(x, 0, Z1 + 1, PAVE); put(x, 0, Z1 + 2, PAVE); put(x, 0, Z1 + 3, PAVE)

# ------------------------------------------------------------------------------------------------ quai de chargement (est)
for x in range(X1 + 2, X1 + 7):
    for z in range(Z0 + 2, Z1 - 1):
        put(x, 0, z, PAVE)                                   # v5 : de plain-pied avec la halle (plus de marche)
        if x == X1 + 6 and not 14 <= z <= 18: put(x, 1, z, "airain:yellow_hazard_stripes")
for z in range(Z0 + 2, Z1 - 1, 5):
    for y in range(1, 8): put(X1 + 6, y, z, PILIER)
for x in range(X1 + 1, X1 + 8):
    for z in range(Z0 + 1, Z1):
        put(x, 8, z, TOIT_DALLE + "[type=bottom,waterlogged=false]" if x < X1 + 7 else esc(ARDOISE, "west"))
for z in range(Z0 + 2, Z1 - 1): put(X1 + 6, 7, z, TAILLE)
for z in range(14, 19):                                             # grande porte est, côté magasin
    for y in range(1, 7): put(X1, y, z, AIR); put(X1 + 1, y, z, AIR)
for y in range(1, 8): put(X1 + 1, y, 13, CISELE); put(X1 + 1, y, 19, CISELE)
for z in range(13, 20): put(X1 + 1, 7, z, CISELE)
for (x, z) in ((X1 + 3, Z0 + 3), (X1 + 4, Z0 + 3), (X1 + 3, Z0 + 4), (X1 + 4, Z0 + 4)):
    put(x, 1, z, "minecraft:barrel[facing=up,open=false]")
put(X1 + 3, 2, Z0 + 3, "minecraft:barrel[facing=up,open=false]")

# ------------------------------------------------------------------------------------------------ v3 : la chaufferie devient un vrai moteur à vapeur de Create
for x in range(A0 + 1, A1):
    for z in range(B0, B1):
        for y in range(1, 7): put(x, y, z, AIR)
# v5 : porte de la chaufferie dans le mur ouest, perron d'ardoise
put(A0, 1, B0 + 3, "airain:airain_door[facing=east,half=lower,hinge=left,open=false,powered=false]")
put(A0, 2, B0 + 3, "airain:airain_door[facing=east,half=upper,hinge=left,open=false,powered=false]")
put(A0, 3, B0 + 3, CISELE); put(A0 - 1, 0, B0 + 3, PAVE)
put(A0 - 1, 3, B0 + 2, "airain:airain_wall_lamp[facing=west]")
TX, TZ = A0 + 4, B0 + 2                                   # chaudière : réservoir 3 × 3 × 2 sur trois brûleurs
for dx in (-1, 0, 1):
    for dz in (-1, 0, 1):
        put(TX + dx, 1, TZ + dz, "create:blaze_burner[blaze=kindled,facing=north]" if dx == 0 or dz == 0 else SOCLE)
        for y in (2, 3): put(TX + dx, y, TZ + dz, "create:fluid_tank")
for dx in (-1, 0, 1): put(TX + dx, 3, TZ - 2, "create:steam_engine[face=wall,facing=north]")
put(TX, 3, TZ - 3, "create:shaft[axis=x]")                       # v6 : arbre du moteur (axe x), puis renvoi d'angle
put(TX + 1, 3, TZ - 3, "create:gearbox[axis=y]")
for z in range(Z1, TZ - 3): put(TX + 1, 3, z, "create:shaft[axis=z]")    # arbre qui traverse le mur
put(TX, 6, Z1 - 3, "create:large_cogwheel[axis=y]") if False else None
put(TX + 4, 1, TZ, "create:fluid_pipe"); put(TX + 4, 2, TZ, "create:mechanical_pump[facing=west]")  # eau du château d'eau
put(TX + 3, 4, TZ, "airain:airain_gauge[face=wall,facing=east]")

# v6 : plus d'arrivée par tuyau, la forge puise dans le haut-fourneau de l'usine
CZ = 13
CX = X0 + 4

# ================================================================================================ LA MACHINE (vérifiée)
put(CX, 1, CZ, "airain:casting_hall_core[facing=east]", m=True)
for (dx, dz) in ((-1, -1), (1, -1), (-1, 1), (1, 1)): put(CX + dx, 1, CZ + dz, NEUF_RIVET, m=True)
box(CX - 1, 2, CZ - 1, CX + 1, 3, CZ + 1, NEUF_RIVET, m=True)
box(CX - 1, 4, CZ - 1, CX + 1, 4, CZ + 1, "airain:chiseled_airain", m=True)
for y in (2, 3, 4): put(CX, y, CZ, AIR)
# --- volant JAUNE (nord) : les moules
ZM = 8
put(CX, 1, CZ - 2, tuyau("north", "south"), m=True); put(CX, 1, CZ - 3, vanne("z"), m=True); put(CX, 0, CZ - 3, JAUNE, m=True)
put(CX, 1, CZ - 4, tuyau("south", "east"), m=True)
# banc de coulée : bassin d'airain, coulée visible, qui passe sous la presse
for x in range(CX + 1, CX + 5):
    for z in (ZM - 1, ZM, ZM + 1):
        put(x, 1, z, "airain:cut_airain", m=True)
    U.put(x, 1, ZM + OFF, "airain:molten_airain"); MACH.discard((x, 1, ZM))
put(CX + 1, 1, ZM, tuyau("west", "east"), m=True)
PX = CX + 6
box(PX - 1, 1, ZM - 1, PX + 1, 1, ZM + 1, NEUF_RIVET, m=True)
put(PX, 2, ZM, "create:depot", m=True)
for (dx, dz) in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
    for y in range(2, 6): put(PX + dx, y, ZM + dz, "airain:airain_pillar[axis=y]", m=True)
box(PX - 1, 6, ZM - 1, PX + 1, 6, ZM + 1, "airain:chiseled_airain", m=True)
put(PX, 4, ZM, "create:mechanical_press[facing=east]", m=True)      # v6 : arbre d'axe x, entraîné par le côté est
# --- volant BLEU (sud) : la réserve, vrai réservoir de Create
put(CX, 1, CZ + 2, tuyau("north", "south"), m=True); put(CX, 1, CZ + 3, vanne("z"), m=True); put(CX, 0, CZ + 3, BLEU, m=True)
put(CX, 1, CZ + 4, tuyau("north", "east"), m=True)
RX, RZ = CX + 4, CZ + 4
for x in range(CX + 1, RX - 1): put(x, 1, CZ + 4, tuyau("east", "west"), m=True)
for dx in (-1, 0, 1):
    for dz in (-1, 0, 1):
        for y in range(1, 5): put(RX + dx, y, RZ + dz, "create:fluid_tank", m=True)
put(RX + 2, 3, RZ, "airain:airain_gauge[face=wall,facing=east]", m=True)

import random
RNG = random.Random(38)
def rail(cote):
    """v5 : rambarde seule, sur UN bord (le côté du danger). En v4 j'avais mis deux bords en travers."""
    return "airain:airain_railing[%s]" % ",".join("%s=%s" % (d, "true" if d == cote else "false") for d in ("north", "east", "south", "west"))
DIV = X0 + 16                               # x = 21 : la limite entre la moitié machine et la moitié magasin

# ================================================================================================ MOITIÉ MAGASIN (x 22..38)
# le tapis sort de la presse et entre dans le rayonnage par un entonnoir de laiton
B_X0, B_X1 = PX + 2, DIV
# v9 : le tapis monte au magasin de l'étage. Trois tapis : au sol (17→19), en diagonale (20→26, de y1 à y7), entonnoir sur le rack.
# Les arbres marquent les bouts : tu poses les courroies de Create entre eux.
MY = 6                                                       # plancher de la mezzanine
for x in (B_X0, B_X0 + 2, B_X0 + 3): put(x, 1, ZM, "create:shaft[axis=z]")
put(B_X0 + 9, MY + 1, ZM, "create:shaft[axis=z]")
put(B_X0 + 1, 0, ZM, "airain:cut_airain")
put(B_X0 + 10, MY + 1, ZM, "create:brass_funnel[extracting=false,facing=west,powered=false]")
# ---- la mezzanine sur toute la moitié est
for x in range(DIV + 1, X1):
    for z in range(Z0 + 1, Z1):
        put(x, MY, z, "minecraft:spruce_planks" if (x + z) % 4 else "minecraft:stripped_spruce_log[axis=x]")
for x in (B_X0 + 7, B_X0 + 8): put(x, MY, ZM, AIR)                               # passage du tapis
for x in range(DIV + 1, DIV + 7): put(x, MY, Z1 - 1, AIR)                       # trémie de l'escalier
for (x, z) in ((DIV + 1, ZM + 1), (DIV + 1, CZ + 1), (DIV + 1, Z1 - 2), (DIV + 9, ZM + 1), (DIV + 9, Z1 - 2)):
    for y in range(1, MY): put(x, y, z, PILIER)
for k in range(6): put(DIV + 1 + k, 1 + k, Z1 - 1, esc("minecraft:spruce_stairs", "east"))
# ---- les racks (3 de haut sur la mezzanine), tous à moins de 28 blocs du cœur
def rack(x, y, z, f): put(x, y, z, "airain:airain_rack[facing=%s]" % f)
for z in range(Z0 + 1, CZ + 1):
    for y in range(MY + 1, MY + 4):
        rack(DIV + 7, y, z, "west"); rack(DIV + 8, y, z, "east"); rack(DIV + 10, y, z, "west")
for x in range(DIV + 6, DIV + 14):
    for y in range(MY + 1, MY + 4):
        rack(x, y, CZ + 3, "north"); rack(x, y, CZ + 4, "south")
rack(DIV + 9, MY + 3, Z0 + 1, "south")                                           # ponts : un seul rayonnage
for z in (CZ + 1, CZ + 2): rack(DIV + 7, MY + 3, z, "west")
for x in (DIV + 7, DIV + 8, DIV + 10):
    put(x, MY + 4, Z0 + 1, "airain:enamel_board")
# garde-corps au bord de la mezzanine
for z in range(Z0 + 2, CZ + 1):                                                   # ouvert au bout des deux passerelles
    if get(DIV + 1, MY + 1, z) == AIR: put(DIV + 1, MY + 1, z, rail("west"))
for x in range(DIV + 4, DIV + 7):
    if get(x, MY + 1, Z1 - 2) == AIR: put(x, MY + 1, Z1 - 2, rail("south"))
# ---- rez-de-chaussée est : trémies à minerai le long du mur nord, vestiaire sous la mezzanine, expédition
for x in range(DIV + 3, DIV + 11):
    put(x, 1, Z0 + 1, "minecraft:barrel[facing=up,open=false]")
    put(x, 2, Z0 + 1, "minecraft:hopper[enabled=true,facing=down]")
    put(x, 3, Z0 + 1, ("minecraft:coal_block", "minecraft:raw_copper_block", "minecraft:raw_iron_block")[x % 3])
for x in range(DIV + 2, DIV + 9):
    for z in range(CZ + 2, Z1 - 1):
        if x in (DIV + 2, DIV + 8) or z == CZ + 2:
            put(x, 1, z, "minecraft:dark_oak_planks"); put(x, 2, z, "minecraft:dark_oak_planks"); put(x, 3, z, VERRE)
put(DIV + 5, 1, CZ + 2, "minecraft:dark_oak_door[facing=north,half=lower,hinge=left,open=false,powered=false]")
put(DIV + 5, 2, CZ + 2, "minecraft:dark_oak_door[facing=north,half=upper,hinge=left,open=false,powered=false]")
put(DIV + 5, 3, CZ + 2, "minecraft:dark_oak_planks")
for z in range(CZ + 3, Z1 - 1): put(DIV + 7, 1, z, "minecraft:barrel[facing=west,open=false]")
put(DIV + 4, 1, CZ + 4, "airain:airain_workbench"); put(DIV + 4, 1, CZ + 5, "airain:imperial_chair[facing=west]") if False else None
put(DIV + 3, 1, CZ + 5, "airain:imperial_chair[facing=east]")
for (x, z) in ((X1 - 2, Z1 - 1), (X1 - 3, Z1 - 1), (X1 - 2, Z1 - 2)): put(x, 1, z, "minecraft:barrel[facing=up,open=false]")
for z in range(14, 19):
    if get(X1 - 1, 1, z) == AIR: put(X1 - 1, 1, z, "airain:yellow_hazard_stripes")
put(X1 - 1, 4, 13, "airain:airain_sign_plate[facing=west,level=middle,picto=arrow_right]")

# ================================================================================================ MOITIÉ MACHINE (x 6..20)
# barrières de sécurité autour du banc de coulée et de la presse, ouvertes côté volant
for x in range(CX + 1, PX + 3):
    if get(x, 1, ZM + 2) == AIR: put(x, 1, ZM + 2, rail("north"))
for x in range(CX + 1, PX + 3):
    if get(x, 1, ZM + 3) == AIR: put(x, 1, ZM + 3, "airain:yellow_hazard_stripes")
for z in range(RZ - 2, RZ + 3):                            # garde-corps autour du réservoir
    for (x, c) in ((RX - 2, "east"), (RX + 2, "west")):
        if get(x, 1, z) == AIR: put(x, 1, z, rail(c))
# limite des deux moitiés : bande de danger au sol, piliers d'airain sous la passerelle
for z in range(ZM + 6, Z1):
    if get(DIV, 1, z) == AIR: put(DIV, 1, z, "airain:red_hazard_stripes")
# allée sud et flèches
for x in range(X0 + 1, X1):
    if get(x, 1, Z1 - 1) == AIR: put(x, 1, Z1 - 1, "airain:white_floor_line[east=true,west=true]")


# ------------------------------------------------------------------------------------------------ v9 : salle de contrôle au bord ouest de la mezzanine, vitrée sur la machine
K0, K1, KZ0, KZ1, KY = DIV + 1, DIV + 4, CZ + 2, Z1 - 2, 6
for x in range(K0, K1 + 1):
    for z in range(KZ0, KZ1 + 1):
        put(x, KY + 4, z, BANDEAU)
        if x in (K0, K1) or z in (KZ0, KZ1):
            coin = x in (K0, K1) and z in (KZ0, KZ1)
            put(x, KY + 1, z, BRIQUE if coin else "minecraft:dark_oak_planks")
            for y in (KY + 2, KY + 3): put(x, y, z, BRIQUE if coin else VERRE)
        else:
            for y in (KY + 1, KY + 2, KY + 3): put(x, y, z, AIR)
for x in range(K0 - 1, K1 + 2):
    for z in range(KZ0 - 1, KZ1 + 2):
        if x in (K0 - 1, K1 + 1) or z in (KZ0 - 1, KZ1 + 1): put(x, KY + 4, z, TOIT_DALLE + "[type=bottom,waterlogged=false]") if get(x, KY + 4, z) == AIR else None
put(K1, KY + 1, CZ + 4, AIR); put(K1, KY + 2, CZ + 4, AIR)                               # porte côté magasin
for z in range(KZ0 + 1, KZ1): put(K0 + 1, KY + 1, z, "airain:control_desk[facing=west,part=0]")
put(K0 + 1, KY + 2, KZ0 + 1, "airain:indicator_light[facing=west,face=floor]"); put(K0 + 1, KY + 2, KZ1 - 1, "airain:indicator_light[facing=west,face=floor]")
put(K0 + 2, KY + 1, CZ + 4, "airain:imperial_chair[facing=west]") if False else None
put(K0 + 2, KY + 1, KZ0 + 1, "airain:imperial_chair[facing=west]")
put(K0 + 2, KY + 3, KZ1 - 1, "airain:airain_pendant_lamp")
# l'ancien coin de la salle (sud-ouest) devient l'atelier d'entretien
for x in (X0 + 2, X0 + 3): put(x, 1, Z1 - 1, "airain:airain_workbench")
put(X0 + 4, 1, Z1 - 1, "minecraft:anvil[facing=east]"); put(X0 + 5, 1, Z1 - 1, "minecraft:grindstone[face=floor,facing=north]")
for z in (Z1 - 3, Z1 - 2): put(X0 + 1, 1, z, "minecraft:barrel[facing=east,open=false]")
for x in range(X0 + 2, X0 + 6): put(x, 3, Z1 - 1, "airain:tool_board[facing=north]")
put(X0 + 1, 1, Z1 - 1, "minecraft:smithing_table")

# ------------------------------------------------------------------------------------------------ passerelles suspendues (y = 6), pendues aux fermes
PY = 6
def passerelle(x, z, axe):
    put(x, PY, z, "airain:airain_catwalk")
for x in range(X0 + 1, DIV + 1): passerelle(x, Z0 + 1, "x")                 # le long du mur nord, jusqu'à la mezzanine
for x in range(X0 + 1, DIV + 1): passerelle(x, CZ + 1, "x")               # traversée jusqu'à la mezzanine

for y in range(1, PY + 2): put(X0 + 1, y, CZ + 2, "airain:airain_ladder[facing=east,waterlogged=false]")   # échelle ouest
for x in range(X0 + 5, DIV, 6):                                          # suspentes : chaînes jusqu'aux fermes
    for z in (CZ + 1,):
        for y in range(PY + 1, H + 1):
            if get(x, y, z) == AIR: put(x, y, z, "airain:airain_chain[axis=y]")


# ------------------------------------------------------------------------------------------------ entraînement : vapeur → arbre sous la toiture → presse et tapis
GX = TX + 1                                                     # v6 : renvois d'angle par boîtes de transmission
put(GX, 3, Z1 - 1, "create:gearbox[axis=x]")
for y in range(4, H - 1): put(GX, y, Z1 - 1, "create:shaft[axis=y]")
put(GX, H - 1, Z1 - 1, "create:gearbox[axis=z]")
for x in range(PX + 4, GX): put(x, H - 1, Z1 - 1, "create:shaft[axis=x]")
put(PX + 3, H - 1, Z1 - 1, "create:gearbox[axis=y]")
for z in range(ZM + 1, Z1 - 1): put(PX + 3, H - 1, z, "create:shaft[axis=z]")
put(PX + 3, H - 1, ZM, "create:gearbox[axis=x]")
for y in range(5, H - 1): put(PX + 3, y, ZM, "create:shaft[axis=y]")
put(PX + 3, 4, ZM, "create:gearbox[axis=z]")
for x in (PX + 1, PX + 2): put(x, 4, ZM, "create:shaft[axis=x]")

# ------------------------------------------------------------------------------------------------ pont roulant (côté magasin), éclairage, décor des murs

for x in range(X0 + 3, X1, 6):
    for z in (ZM + 2, Z1 - 3):
        if get(x, H, z) == AIR and get(x, H - 1, z) == AIR:
            put(x, H, z, "airain:airain_chain[axis=y]"); put(x, H - 1, z, "airain:airain_pendant_lamp")
for x in range(X0 + 6, X1, 6):                                            # appliques sur les pilastres intérieurs
    for (z, f, y) in ((Z0 + 1, "south", PY + 2), (Z1 - 1, "north", 4)):
        if z == Z1 - 1 and abs(x - EX) <= 3: continue                    # v5 : rien d'accroché dans l'embrasure de la porte
        if get(x, y, z) == AIR: put(x, y, z, "airain:airain_wall_lamp[facing=%s]" % f)
# tuyauterie technique le long du mur nord (sous la passerelle), vannes et manomètres
for x in range(X0 + 1, X1):
    if get(x, 4, Z0 + 1) == AIR: put(x, 4, Z0 + 1, tuyau("east", "west") if (x - X0) % 8 else vanne("x"))
for x in range(X0 + 2, X1, 8):
    if get(x, 5, Z0 + 1) == AIR: put(x, 5, Z0 + 1, "airain:airain_gauge[face=wall,facing=south]")
# gaine d'air sous la toiture, bouches au-dessus de la presse
for x in range(X0 + 1, DIV):
    if get(x, H, Z0 + 3) in (AIR, None): put(x, H, Z0 + 3, "airain:airain_air_duct[east=true,west=true]")
put(PX, H - 1, Z0 + 3, "airain:airain_air_vent[facing=down]") if False else None
for x in range(X0 + 2, DIV, 4):
    if get(x, 2, X0 * 0 + Z1 - 1) == AIR: put(x, 3, Z1 - 1, "airain:tool_board[facing=north]") if x > K1 + 1 and abs(x - EX) > 3 else None

# ================================================================================================ FAÇADES : texture, relief, gouttières
# texture : briques réfractaires mouchetées d'ardoise, cordon d'ardoise taillée, frise de denticules sous la corniche
for (x, y, z), (s, n) in list(U.B.items()):
    if False:
        put(x, y, z, "airain:slate_bricks")
for (zo, f) in ((Z0 - 1, "north"), (Z1 + 1, "south")):
    for x in range(X0 - 1, X1 + 2):
        if get(x, 6, zo) == BRIQUE: put(x, 6, zo, BANDEAU)
        zd = zo - 1 if f == "north" else zo + 1
        if x % 2 == 0 and get(x, H, zd) == AIR:
            put(x, H, zd, esc(SOC_ESC, "south" if f == "north" else "north", True))
        zg = zo - 2 if f == "north" else zo + 2
        if get(x, H + 1, zg) == AIR: put(x, H + 1, zg, "airain:airain_gutter[axis=x]")
    # allèges : panneaux de grille d'airain sous les baies ; appliques et descentes sur les pilastres
    for (a, b) in BAIES:
        for x in (a, b):
            if get(x, 2, zo) not in (AIR, None): pass
    zp = zo - 1 if f == "north" else zo + 1
    for x in range(X0, X1 + 1, 6):
        zz = zp - 1 if f == "north" else zp + 1
        if f == "south" and abs(x - EX) <= 4: continue
        if get(x, 5, zz) == AIR: put(x, 5, zz, "airain:airain_wall_lamp[facing=%s]" % f)
        if get(x + 1, 3, zp) == AIR:
            for y in range(1, H + 1):
                if get(x + 1, y, zp) == AIR: put(x + 1, y, zp, "airain:airain_downpipe")
# bouches d'aération sur le toit et sur les pignons
for (za, zb) in DENTS:
    for x in range(X0 + 3, X1, 8):
        z = za + 3
        for y in range(H + 12, H + 1, -1):
            if get(x, y, z) not in (AIR, None): put(x, y + 1, z, "airain:airain_air_vent[facing=up]") if get(x, y + 1, z) == AIR else None; break
for xf, f in ((X0 - 1, "west"), (X1 + 1, "east")):
    for z in (Z0 + 6, Z1 - 6):
        if get(xf, 9, z) in (AIR, None): put(xf, 9, z, "airain:airain_air_vent[facing=%s]" % f)
# enseigne émaillée au-dessus du porche
for x in range(EX - 2, EX + 3): put(x, 12, Z1 + 2, "airain:enamel_board") if get(x, 12, Z1 + 2) == AIR else None

# ================================================================================================ v6 : LE HAUT-FOURNEAU de l'usine
# trou de coulée tourné vers le cœur (ouest) ; creuset 5 × 5 à coins coupés sur un socle, cuve 3 × 3, gueulard au sommet.
# Brûleur à blaze sous la grille, atteignable par une fente côté est ; ventilateur sur la tuyère sud, entraîné par l'arbre du toit.
FX, FZ, FY = X1 - 6, CZ - 1, 2                     # v9 : trou de coulée (33, 2, 12), sous la trémie de la mezzanine
def fl(lx, ly, lz): return (FX + lz, FY + ly, FZ + lx)      # avant = ouest : lz vers l'est, lx vers le sud
def emprise(lx, ly, lz):
    if ly <= 1: return abs(lx) <= 2 and 0 <= lz <= 4 and not (abs(lx) == 2 and lz in (0, 4))
    return abs(lx) <= 1 and 1 <= lz <= 3
for lx in range(-2, 3):
    for lz in range(0, 5):
        if emprise(lx, 0, lz):
            x, y, z = fl(lx, -1, lz); U.put(x, y, z + OFF, SOCLE); MACH.discard((x, y, z))
for ly in range(5):
    for lx in range(-2, 3):
        for lz in range(5):
            if not emprise(lx, ly, lz): continue
            inter = abs(lx) <= 1 and 1 <= lz <= 3
            b = "airain:fire_bricks[facing=west,part=none]"
            if ly == 0 and lx == 0 and lz == 0: b = "airain:blast_furnace_taphole[facing=west,lit=false]"
            elif ly == 0 and lx == 0 and lz == 2: b = "airain:airain_grate"
            elif ly == 1 and inter: b = AIR
            elif ly == 1 and lx == -2 and lz == 2: b = "airain:blast_furnace_tuyere[facing=north]"
            elif ly in (2, 3) and lx == 0 and lz == 2: b = AIR
            elif ly == 4 and lx == 0 and lz == 2: b = "airain:blast_furnace_hopper[lit=false]"
            x, y, z = fl(lx, ly, lz); U.put(x, y, z + OFF, b)
bx, by, bz = fl(0, -1, 2); U.put(bx, by, bz + OFF, "create:blaze_burner[blaze=kindled,facing=east]")
for lx in (1, 2): x, y, z = fl(lx, -1, 2); U.put(x, y, z + OFF, AIR)              # fente pour nourrir le brûleur (côté sud)
# trémie : la mezzanine s'ouvre autour de la cuve, le gueulard affleure au plancher
for lx in range(-2, 3):
    for lz in range(5):
        x, y, z = fl(lx, MY - FY, lz)
        if not emprise(lx, MY - FY, lz): U.put(x, MY, z + OFF, AIR)
for lx in range(-3, 4):
    for lz in range(-1, 6):
        if max(abs(lx) - 2, 0) + (1 if lz in (-1, 5) else 0) == 1 and (abs(lx) == 3 or lz in (-1, 5)):
            x, _, z = fl(lx, 0, lz)
            c = "north" if lx == -3 else "south" if lx == 3 else "west" if lz == -1 else "east"
            if get(x, MY + 1, z) == AIR and get(x, MY, z) not in (AIR, None): put(x, MY + 1, z, rail({"north": "south", "south": "north", "west": "east", "east": "west"}[c]))
# ventilateur sur la tuyère nord, entraîné depuis l'arbre du toit
tx, ty, tz = fl(-2, 1, 2)
put(tx, ty, tz - 1, "create:encased_fan[facing=down]")
for y in range(ty + 1, H): put(tx, y, tz - 1, "create:shaft[axis=y]")
put(tx, H, tz - 1, "create:gearbox[axis=x]")
for z in range(tz, Z1 - 1): put(tx, H, z, "create:shaft[axis=z]")
put(tx, H, Z1 - 1, "create:gearbox[axis=x]")
put(tx, H - 1, Z1 - 1, "create:gearbox[axis=z]")
for x in range(GX + 1, tx): put(x, H - 1, Z1 - 1, "create:shaft[axis=x]")
# coulée décorative du trou de coulée au cœur, en hauteur pour ne pas barrer l'allée
put(FX - 1, 2, FZ, tuyau("east", "up"))
for y in (3, 4): put(FX - 1, y, FZ, tuyau("up", "down"))
put(FX - 1, 5, FZ, tuyau("down", "west"))
for x in range(CX + 3, FX - 1): put(x, 5, FZ, tuyau("east", "west")) if get(x, 5, FZ) in (AIR, None) or "rail" in (get(x, 5, FZ) or "") else None
put(CX + 2, 5, FZ, tuyau("east", "down"))
for y in (3, 4): put(CX + 2, y, FZ, tuyau("up", "down"))
put(CX + 2, 2, FZ, tuyau("up", "west"))

# ================================================================================================ v5 : états calculés comme en jeu
DIRS = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}
def nom(b): return (b or "").split("[")[0]
for (x, y, z), (s0, n0) in list(U.B.items()):
    z -= OFF
    if nom(s0) == "airain:airain_catwalk":
        c = {}
        for d, (dx, dz) in DIRS.items():
            v = get(x + dx, y, z + dz)
            c[d] = "railing" if v in (AIR, None) else "none"
        U.put(x, y, z + OFF, "airain:airain_catwalk[top=false,solid=false,retracted=false,%s]" % ",".join("%s=%s" % kv for kv in c.items()))
    elif nom(s0) == "airain:airain_rack":
        f = s0.split("facing=")[1].split("]")[0].split(",")[0]
        dr = {"north": "west", "south": "east", "east": "north", "west": "south"}[f]       # droite de celui qui regarde
        op = {"north": "south", "south": "north", "east": "west", "west": "east"}
        def rack(d): dx, dz = DIRS[d]; return nom(get(x + dx, y, z + dz)) == "airain:airain_rack"
        U.put(x, y, z + OFF, "airain:airain_rack[facing=%s,left_end=%s,right_end=%s,top=%s]" % (f, str(not rack(op[dr])).lower(), str(not rack(dr)).lower(), str(nom(get(x, y + 1, z)) != "airain:airain_rack").lower()))

# ================================================================================================ écriture
os.makedirs(SORTIE, exist_ok=True)
print("usine", U.ecrire(SORTIE), "blocs")
# v9 : seuls les blocs qui servent sont vérifiés (cœur, volants et leur béton, presse, dépôt, réservoir) ; le reste est libre
UTILES = ("airain:casting_hall_core", "airain:airain_pipe_valve", JAUNE, BLEU, "create:mechanical_press", "create:depot", "create:fluid_tank")
MACH = {p for p in MACH if nom(get(*p)) in UTILES}
xs = [p[0] for p in MACH]; ys = [p[1] for p in MACH]; zs = [p[2] for p in MACH]
M = Piece("casting_hall_machine_v9", max(xs) - min(xs) + 1, max(ys) - min(ys) + 1, max(zs) - min(zs) + 1)
for (x, y, z) in MACH: M.put(x - min(xs), y - min(ys), z - min(zs), get(x, y, z))
print("machine", M.ecrire(SORTIE), "blocs vérifiés")
