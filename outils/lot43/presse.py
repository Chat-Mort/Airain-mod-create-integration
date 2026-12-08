# Maquettes de la presse à monnaie en usine (8 déc. 2026), sans code du mod : trois silhouettes autour du même poste de frappe.
#   A  chambre forte (tambour de marbre noir cerclé d'airain, porte ronde de coffre-fort ouverte, chaudière à vapeur derrière)
#   B  grand balancier (tour-vis torsadée, balancier à boules qui tourne au vent en tête de tour, aile de frappe au pied)
#   C  roue des monnaies (l'hôtel bâti dans un engrenage géant posé sur la tranche, roue à aubes dans un canal)
# Poste commun : tonneaux de blocs d'airain -> tapis -> dépôt Create sous une presse mécanique (le balancier) ;
#   le cœur collé au dépôt prend le bloc frappé et range l'engrenage dans les tonneaux de la caisse (collés au cœur).
# usage : python3 presse.py <dossier de sortie> [abc]
import sys, os, math
ICI = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(ICI, '..', 'lot41')); sys.path.insert(0, os.path.join(ICI, '..', 'lot42'))
from commun import *
from pieces import VOID, Piece
import raffinerie as R
from raffinerie import tonneau, arbre, CATWALK, tuyau, cuve, sol, vide

SORTIE = sys.argv[1] if len(sys.argv) > 1 else "/tmp/presse"
R.SORTIE = SORTIE
BRUT = "airain:airain_block"
GOUJON = "airain:airain_pillar[axis=%s,negative_end=false,positive_end=false]"

def poste(m, x, y, z, arrivee=4):
    """Le poste vérifié : dépôt (x, y, z), presse deux blocs au-dessus (arbre selon z), cœur à l'est du dépôt,
    caisse de 6 tonneaux à l'est du cœur. Tonneaux de blocs d'airain et tapis à l'ouest (non vérifiés)."""
    m.put(x, y, z, "create:depot", True)
    m.put(x, y + 1, z, AIR)
    m.put(x, y + 2, z, "create:mechanical_press[facing=north]", True)
    m.put(x + 1, y, z, "airain:mint_core[facing=east]", True)
    for dz in (-1, 0, 1):
        for dy in (0, 1): m.put(x + 2, y + dy, z + dz, tonneau("west"), True)
    m.put(x + 1, y + 1, z, "airain:airain_gauge[facing=east]") if False else None
    # arrivée des blocs d'airain : tonneaux, entonnoir, tapis qui finit sur le dépôt
    x0 = x - arrivee - 1
    for dz in (-1, 0, 1):
        for dy in (0, 1): m.put(x0, y + dy, z + dz, tonneau("east"))
    tapis(m, [(x0 + 1 + i, y, z, "h") for i in range(arrivee)])
    m.put(x0 + 1, y + 1, z, "create:andesite_funnel[extracting=true,facing=down,powered=false]")
    # un bloc d'airain posé sur le dépôt, pour la lecture
    return (x + 1, y, z)

def boule(m, cx, cy, cz, r, s):
    for x in range(cx - r, cx + r + 1):
        for y in range(cy - r, cy + r + 1):
            for z in range(cz - r, cz + r + 1):
                if (x - cx) ** 2 + (y - cy) ** 2 + (z - cz) ** 2 <= r * r + r: m.put(x, y, z, s)

# =====================================================================================================================
def maquette_a():
    """A. Chambre forte : tambour rond de marbre noir (R 10) cerclé de bandes rivetées, coupole basse,
    porte ronde de coffre-fort (R 5) ouverte à 90° sur ses gonds, chaudière et cheminée dans une annexe au nord."""
    SX, SY, SZ = 36, 28, 40
    m = Maquette("presse_a", SX, SY, SZ); sol(m, SX, SZ)
    CX, CZ, RR, H = 17, 18, 10, 13
    for x in range(CX - RR - 1, CX + RR + 2):
        for z in range(CZ - RR - 1, CZ + RR + 2):
            d = math.hypot(x - CX, z - CZ)
            if d <= RR + 0.5: m.put(x, 0, z, "airain:marble_tiles" if d < RR - 0.5 else "minecraft:polished_blackstone_bricks")
            if RR - 0.5 <= d <= RR + 0.5:
                for y in range(1, H + 1):
                    s = "airain:riveted_airain" if y in (1, 5, 9, H) else "airain:polished_black_marble"
                    if y in (3, 7, 11) and (round(math.degrees(math.atan2(z - CZ, x - CX))) % 30) < 9: s = "airain:yellow_square_leaded_glass"
                    m.put(x, y, z, s)
            elif d < RR - 0.5:
                for y in range(1, H + 1): m.put(x, y, z, AIR)
    # coupole basse en gradins : anneaux d'ardoise qui montent vers un oculus de verre
    for k in range(0, 7):
        r0 = RR - k * 1.5
        for x in range(CX - RR, CX + RR + 1):
            for z in range(CZ - RR, CZ + RR + 1):
                d = math.hypot(x - CX, z - CZ)
                if r0 - 1.5 < d <= r0 + 0.5: m.put(x, H + 1 + k, z, "airain:slate_shingles" if k < 5 else "airain:riveted_airain")
                if k == 6 and d <= r0 - 1.5: m.put(x, H + 1 + k, z, "create:framed_glass")
    m.put(CX, H + 8, CZ, "airain:airain_pillar[axis=y,negative_end=false,positive_end=false]")
    m.put(CX, H + 9, CZ, "airain:airain_lantern") if False else m.put(CX, H + 9, CZ, "minecraft:lantern[hanging=false,waterlogged=false]")
    # baie ronde au sud (R 4) et porte de coffre-fort ouverte : disque de 2 d'épaisseur dans le plan y-z, gond à l'est de la baie
    PY = 5; ZS = CZ + RR
    for x in range(CX - 4, CX + 5):
        for y in range(1, PY + 5):
            if math.hypot(x - CX, y - PY) <= 4.3:
                for z in (ZS - 1, ZS, ZS + 1): m.put(x, y, z, AIR)
                if (x - CX) ** 2 + (y - PY) ** 2 > 3.3 ** 2:
                    m.put(x, y, ZS, "airain:riveted_airain") if y > 1 else None
    for x in range(CX - 4, CX + 5): m.put(x, 0, ZS, "airain:cut_airain")
    GX = CX + 5                                                     # plan de la porte ouverte
    for z in range(ZS + 1, ZS + 12):
        for y in range(0, PY + 6):
            d = math.hypot(z - (ZS + 6), y - PY)
            if d <= 5.4:
                m.put(GX, y, z, "airain:riveted_airain" if d > 4.3 else ("airain:chiseled_airain" if d < 1.5 else "airain:polished_black_marble"))
                m.put(GX + 1, y, z, "airain:riveted_airain" if d > 3.2 else "airain:chiseled_airain")
                if 2.2 < d < 3.3 and (z + y) % 2 == 0: m.put(GX - 1, y, z, GOUJON % "x")   # pênes
    for z in (ZS + 3, ZS + 9): m.put(GX - 1, PY, z, GOUJON % "x")
    for dz in (-2, 0, 2):                                         # volant de manœuvre, côté extérieur
        m.put(GX + 2, PY + dz, ZS + 6, GOUJON % "x"); m.put(GX + 2, PY, ZS + 6 + dz, GOUJON % "x")
    m.put(GX + 3, PY, ZS + 6, "airain:chiseled_airain")
    for y in (PY - 3, PY + 3): m.put(GX, y, ZS + 1, "airain:airain_beam[axis=x,turned=false]")   # gonds
    # perron de marbre devant la porte
    for k in range(4):
        for x in range(CX - 5 + k, CX + 5 - k): m.put(x, 0, ZS + 1 + k, "airain:white_marble_bricks")
    for z in range(ZS + 1, SZ): m.put(CX, 0, z, "airain:marble_tiles") if z > ZS + 4 else None
    # le poste vérifié au centre, face à la porte ; caisse à l'est
    c = poste(m, CX, 1, CZ, 4)
    for x in range(CX - 6, CX + 4):
        for z in (CZ - 2, CZ + 2): m.put(x, 0, z, "minecraft:yellow_terracotta")
    for y in range(4, H + 1): m.put(CX, y, CZ - 1, arbre("y")) if y > 4 else None
    m.put(CX, 3, CZ - 1, "create:gearbox[axis=y]"); m.put(CX, 4, CZ - 1, arbre("y"))
    for y in range(5, H): m.put(CX, y, CZ - 1, arbre("y"))
    m.put(CX, H - 1, CZ - 1, "create:gearbox[axis=y]")
    for z in range(CZ - RR - 4, CZ - 1): m.put(CX, H - 1, z, arbre("z"))
    # annexe de la chaudière au nord : massif de brique, brûleur, cuve, moteur à vapeur, cheminée de 24
    ZN = CZ - RR - 1
    m.box(CX - 3, 0, 0, CX + 3, 0, ZN, "minecraft:polished_blackstone_bricks")
    m.box(CX - 3, 1, 1, CX + 3, H - 3, ZN - 1, "minecraft:bricks")
    m.box(CX - 2, 1, 2, CX + 2, H - 4, ZN - 1, AIR)
    m.box(CX - 3, H - 2, 1, CX + 3, H - 2, ZN, "airain:slate_shingle_slab[type=bottom,waterlogged=false]")
    m.put(CX, 1, 4, "create:blaze_burner[blaze=kindled,facing=south]")
    for y in range(2, H - 2): m.put(CX, y, 4, "create:fluid_tank[bottom=%s,top=%s,shape=window]" % (str(y == 2).lower(), str(y == H - 3).lower()))
    m.put(CX, H - 1, 4, "create:steam_engine[face=floor,facing=south,waterlogged=false]") if False else m.put(CX, H - 4, 5, "create:steam_engine[face=wall,facing=south,waterlogged=false]")
    for z in range(6, CZ - RR - 4): m.put(CX, H - 4, z, arbre("z"))
    m.put(CX, H - 4, CZ - RR - 4, "create:gearbox[axis=y]");
    for y in range(H - 3, H - 1): m.put(CX, y, CZ - RR - 4, arbre("y"))
    m.put(CX, H - 1, CZ - RR - 4, "create:gearbox[axis=y]")
    m.box(CX + 4, 1, 1, CX + 6, 24, 3, "minecraft:bricks"); m.box(CX + 5, 1, 2, CX + 5, 24, 2, AIR)
    for y in (8, 16): m.box(CX + 4, y, 1, CX + 6, y, 3, "airain:riveted_airain")
    m.box(CX + 4, 25, 1, CX + 6, 25, 3, "minecraft:polished_blackstone_bricks"); m.put(CX + 5, 25, 2, "minecraft:campfire[facing=north,lit=true,signal_fire=true,waterlogged=false]")
    # pupitre du trésorier, lampes, citerne d'eau de la chaudière
    m.put(CX - 6, 1, CZ - 5, "minecraft:lectern[facing=south,has_book=false,powered=false]")
    for (x, z) in ((CX - 5, CZ), (CX + 6, CZ), (CX, CZ + 6), (CX, CZ - 6)): m.put(x, H, z, "airain:airain_pendant_lamp")
    m.box(CX - 9, 0, 1, CX - 5, 0, 5, "minecraft:stone_bricks"); m.box(CX - 8, 0, 2, CX - 6, 0, 4, "minecraft:water")
    m.put(CX - 4, 1, 3, "create:mechanical_pump[facing=east]"); m.put(CX - 5, 1, 3, "create:fluid_pipe")
    tuyau(m, [(CX - 3, 1, 3), (CX - 1, 1, 3), (CX - 1, 2, 3), (CX - 1, 2, 4)])
    def garder(x, y, z, s): return not (z > CZ and y > 0 and z < ZS + 1) and not (y > H)
    R.rendus(m, "presse_a", garder, "A. Chambre forte",
             ("Vue d'ensemble : tambour cerclé, porte ronde ouverte", "Côté nord : chaudière et cheminée", "Coupe : tonneaux, tapis, balancier, cœur, caisse"),
             notes_coupe=((CX - 5, 2, CZ, "blocs d'airain"), (CX, 3, CZ, "presse"), (CX + 2, 2, CZ + 1, "cœur et caisse")))
    if "--mod" in sys.argv: R.fichiers_mod(m, "mint", "airain_plan_mint", "presse_usine")

# =====================================================================================================================
def maquette_b():
    """B. Grand balancier : la presse à vis d'autrefois à l'échelle d'un bâtiment. Tour ronde torsadée (la vis, R 4, 26 de haut),
    balancier de 25 en tête monté sur un palier de moulin (ailes au milieu, boules d'airain aux bouts) qui tourne au vent,
    aile de frappe en marbre blanc au pied (perron, colonnade)."""
    SX, SY, SZ = 44, 40, 34
    m = Maquette("presse_b", SX, SY, SZ); sol(m, SX, SZ)
    TX, TZ, RT, HT = 26, 15, 4, 26
    # la vis : anneau de marbre où une hélice noire monte (pas de 8), meurtrières vitrées sur l'hélice blanche
    for x in range(TX - RT - 1, TX + RT + 2):
        for z in range(TZ - RT - 1, TZ + RT + 2):
            d = math.hypot(x - TX, z - TZ)
            if d <= RT + 0.5: m.put(x, 0, z, "airain:marble_tiles")
            if RT - 0.5 <= d <= RT + 0.5:
                a = (math.degrees(math.atan2(z - TZ, x - TX)) + 360) % 360
                for y in range(1, HT + 1):
                    phase = (a / 360 * 8 + y) % 8
                    s = "airain:polished_black_marble" if phase < 3 else "airain:white_marble_bricks"
                    if phase >= 5 and phase < 6 and y % 4 == 2: s = "airain:yellow_square_leaded_glass"
                    m.put(x, y, z, s)
            elif d < RT - 0.5:
                for y in range(1, HT + 1): m.put(x, y, z, AIR)
    # écrou : couronne rivetée débordante en tête, puis palier
    for x in range(TX - RT - 2, TX + RT + 3):
        for z in range(TZ - RT - 2, TZ + RT + 3):
            d = math.hypot(x - TX, z - TZ)
            if d <= RT + 1.6:
                m.put(x, HT + 1, z, "airain:riveted_airain")
                if d > RT + 0.4: m.put(x, HT, z, "airain:riveted_airain")
            if d <= RT + 0.5: m.put(x, HT + 2, z, "airain:polished_black_marble" if d > RT - 1 else "airain:chiseled_airain")
    m.put(TX, HT + 3, TZ, "create:windmill_bearing[facing=up]")
    # le balancier (contraption du palier) : longeron le long de x, ailes au milieu, une boule de 3 de rayon à chaque bout
    YB = HT + 4
    for dx in range(-14, 15): m.put(TX + dx, YB, TZ, "airain:airain_beam[axis=x,turned=false]")
    for dx in list(range(-9, -1)) + list(range(2, 10)):
        for dz in (-1, 1): m.put(TX + dx, YB, TZ + dz, "create:white_sail[facing=up]")
    m.box(TX - 1, YB, TZ - 1, TX + 1, YB, TZ + 1, "airain:chiseled_airain")
    m.put(TX, YB + 1, TZ, "airain:airain_pillar[axis=y,negative_end=false,positive_end=false]")
    for sx in (-1, 1): boule(m, TX + sx * 16, YB, TZ, 3, "airain:airain_block")
    # l'arbre descend dans la vis jusqu'au poste
    for y in range(4, HT + 3): m.put(TX, y, TZ, arbre("y"))
    m.put(TX, 3, TZ, "create:gearbox[axis=y]")
    for x in range(TX - 5, TX): m.put(x, 3, TZ, arbre("x"))
    # aile de frappe : nef de marbre blanc à l'ouest de la tour, toit d'ardoise, colonnade noire, fronton
    X0, X1, Z0, Z1 = 3, TX - RT, TZ - 5, TZ + 5
    batiment(m, X0, X1, Z0, Z1, 0, 7, "airain:white_marble_bricks", "airain:polished_black_marble", "airain:black_marble_pillar[axis=y]",
             "airain:slate_shingle_stairs", "airain:slate_shingle_slab[type=bottom,waterlogged=false]", "airain:yellow_square_leaded_glass", "airain:marble_tiles", pas=4)
    m.box(X1, 1, TZ - 1, X1 + 1, 3, TZ + 1, AIR)                   # passage dans la vis
    for z in range(Z1 + 1, Z1 + 4):                                # perron sud et colonnade
        for x in range(X0, X1 + 1): m.put(x, 0, z, "airain:white_marble_bricks")
    for x in range(X0 + 2, X1, 4):
        for y in range(1, 8): m.put(x, y, Z1 + 2, "airain:black_marble_pillar[axis=y]")
    for x in range(X0 - 1, X1 + 1): m.put(x, 8, Z1 + 2, "airain:riveted_airain"); m.put(x, 8, Z1 + 1, "airain:riveted_airain")
    m.box(X0 + 8, 1, Z1, X0 + 10, 4, Z1, AIR)
    # le poste dans la nef, l'arbre de la vis arrive par l'est et descend à la presse par un renvoi
    PX, PZ = TX - 9, TZ
    c = poste(m, PX, 1, PZ, 4)
    m.put(PX, 3, PZ - 1, arbre("z")); m.put(PX, 3, PZ - 2, "create:gearbox[axis=y]")
    for x in range(PX + 1, TX - 5): m.put(x, 3, PZ - 2, arbre("x"))
    m.put(TX - 5, 3, PZ - 2, "create:gearbox[axis=y]") ; m.put(TX - 5, 3, PZ - 1, arbre("z")); m.put(TX - 5, 3, PZ, "create:gearbox[axis=y]")
    for x in range(PX - 6, PX + 4):
        for z in (PZ - 3, PZ + 3): m.put(x, 0, z, "minecraft:yellow_terracotta")
    lampes(m, X0 + 3, X1 - 2, TZ, 7, 5)
    m.put(X0 + 2, 1, TZ + 3, "minecraft:lectern[facing=east,has_book=false,powered=false]")
    for z in range(0, SZ): m.put(SX - 3, 0, z, "minecraft:dirt_path")
    def garder(x, y, z, s): return not ((z > TZ and y > 0 and y < 26 and x < TX + RT + 2) or (x <= X1 and y > 7 and y < 20))
    R.rendus(m, "presse_b", garder, "B. Grand balancier",
             ("Vue d'ensemble : la vis, le balancier au vent, l'aile de frappe", "Côté nord : arrière de la vis", "Coupe : arbre de la vis, balancier, cœur, caisse"),
             notes_coupe=((PX - 5, 2, PZ, "blocs d'airain"), (PX, 3, PZ, "presse"), (PX + 2, 2, PZ + 1, "cœur et caisse"), (TX, HT + 3, TZ, "palier du balancier")))

# =====================================================================================================================
def maquette_c():
    """C. Roue des monnaies : l'hôtel est un engrenage géant (le cog des pièces) posé sur la tranche dans un berceau de pierre,
    axe nord-sud ; 16 dents, moyeu vitré ; plancher sur une corde du cercle. Grande roue à aubes dans un canal à l'est."""
    SX, SY, SZ = 46, 38, 26
    m = Maquette("presse_c", SX, SY, SZ); sol(m, SX, SZ)
    CX, CY, Z0, Z1 = 20, 17, 8, 16
    RE, RD, RM = 13, 16, 3                                          # rayon de la jante, des dents, du moyeu
    PL = 4                                                          # plancher
    for x in range(CX - RD - 1, CX + RD + 2):
        for y in range(1, CY + RD + 2):
            d = math.hypot(x - CX, y - CY)
            a = math.degrees(math.atan2(y - CY, x - CX)) % 22.5
            dent = RE < d <= RD + 0.3 and 5 < a < 17.5
            for z in range(Z0, Z1 + 1):
                face = z in (Z0, Z1)
                if dent: m.put(x, y, z, "airain:riveted_airain" if d > RD - 1 else "airain:cut_airain")
                elif RE - 1 < d <= RE: m.put(x, y, z, "airain:riveted_airain")
                elif d <= RE - 1:
                    if face:
                        if d <= RM: s = "airain:chiseled_airain" if d <= 1.2 else "create:framed_glass"
                        elif d <= RM + 1: s = "airain:riveted_airain"
                        elif round(math.degrees(math.atan2(y - CY, x - CX))) % 45 < 6: s = "airain:black_marble_pillar[axis=y]"   # rayons
                        elif d > RE - 3 and y > PL + 1: s = "airain:yellow_square_leaded_glass"
                        else: s = "airain:polished_black_marble"
                        m.put(x, y, z, s)
                    else:
                        m.put(x, y, z, "airain:marble_tiles" if y == PL else AIR) if y >= PL else m.put(x, y, z, "minecraft:polished_blackstone_bricks")
    # berceau : deux massifs de pierre qui tiennent la roue
    for sx in (-1, 1):
        for x in range(CX + sx * 6, CX + sx * 15, sx):
            for z in range(Z0 - 3, Z1 + 4):
                for y in range(1, 6):
                    if math.hypot(x - CX, y - CY) > RD + 0.3 or y <= 2:
                        if y <= 5 - abs(x - CX - sx * 6) // 3 or y <= 2: m.put(x, y, z, "minecraft:stone_bricks" if y > 1 else "minecraft:polished_blackstone_bricks")
    # portes au sud (dans la face) et perron
    m.box(CX - 1, PL + 1, Z1, CX + 1, PL + 3, Z1, AIR)
    for k in range(PL):
        for x in range(CX - 2, CX + 3): m.put(x, PL - k, Z1 + 1 + k, "airain:white_marble_bricks")
        for x in range(CX - 2, CX + 3): m.put(x, PL - k - 1, Z1 + 1 + k, "airain:white_marble_bricks")
    # canal à l'est, grande roue à aubes (rayon 3 : bloc de 3x3 au centre), arbre jusqu'au moyeu de la jante
    m.box(CX + RD + 2, 0, 0, CX + RD + 6, 0, SZ - 1, "minecraft:stone_bricks"); m.box(CX + RD + 3, 0, 0, CX + RD + 5, 0, SZ - 1, "minecraft:water")
    for z in range(0, SZ):
        for x in (CX + RD + 2, CX + RD + 6): m.put(x, 1, z, "minecraft:stone_brick_wall[east=none,north=low,south=low,up=false,waterlogged=false,west=none]")
    WX, WY, WZ = CX + RD + 4, 2, (Z0 + Z1) // 2
    m.put(WX, WY, WZ, "create:large_water_wheel[axis=x,extension=false,waterlogged=false]")
    for dz in range(-2, 3):
        for dy in range(-2, 3):
            if (dz, dy) != (0, 0) and abs(dz) + abs(dy) < 4 and WY + dy >= 1: m.put(WX, WY + dy, WZ + dz, "minecraft:stripped_spruce_log[axis=x]")
    for x in range(CX + 4, WX): m.put(x, PL + 1, WZ, arbre("x")) if x > CX + RD else None
    m.put(WX - 1, WY, WZ, arbre("x")); m.put(WX - 2, WY, WZ, "create:gearbox[axis=y]")
    for y in range(WY + 1, PL + 1): m.put(WX - 2, y, WZ, arbre("y"))
    m.put(WX - 2, PL + 1, WZ, "create:gearbox[axis=y]")
    for x in range(CX + 3, WX - 2): m.put(x, PL + 1, WZ, arbre("x"))
    # poste sur le plancher, l'arbre arrive à la presse par l'est
    PX = CX - 2
    c = poste(m, PX, PL + 1, WZ, 4)
    m.put(PX, PL + 3, WZ - 1, arbre("z")); m.put(PX, PL + 3, WZ - 2, "create:gearbox[axis=y]")
    for x in range(PX + 1, CX + 3): m.put(x, PL + 3, WZ - 2, arbre("x"))
    m.put(CX + 3, PL + 3, WZ - 2, "create:gearbox[axis=y]"); m.put(CX + 3, PL + 2, WZ - 2, arbre("y")); m.put(CX + 3, PL + 1, WZ - 2, "create:gearbox[axis=y]")
    m.put(CX + 3, PL + 1, WZ - 1, arbre("z")); m.put(CX + 3, PL + 1, WZ, "create:gearbox[axis=y]")
    # mezzanine du trésorier au niveau du moyeu, échelle, lampes
    for x in range(CX - 7, CX + 8):
        for z in range(Z0 + 1, Z1):
            if math.hypot(x - CX, 13 - CY) < RE - 1.5 and vide(m.get(x, 13, z)) and abs(x - CX) > 2: m.put(x, 13, z, CATWALK)
    for y in range(PL + 1, 13): m.put(CX - 7, y, Z0 + 1, "minecraft:ladder[facing=south,waterlogged=false]")
    m.put(CX + 6, 14, Z0 + 2, "minecraft:lectern[facing=south,has_book=false,powered=false]")
    for x in (CX - 5, CX + 5): m.put(x, CY + 7, (Z0 + Z1) // 2, "airain:airain_pendant_lamp")
    for x in range(0, SX): m.put(x, 0, SZ - 2, "minecraft:dirt_path")
    def garder(x, y, z, s): return not (z > WZ and y > PL - 1 and z <= Z1 + 1)
    R.rendus(m, "presse_c", garder, "C. Roue des monnaies",
             ("Vue d'ensemble : l'engrenage géant dans son berceau", "Côté nord : canal et roue à aubes", "Coupe : poste sur le plancher, mezzanine au moyeu"),
             notes_coupe=((PX, PL + 3, WZ, "presse"), (PX + 2, PL + 2, WZ + 1, "cœur et caisse"), (WX, WY + 2, WZ, "roue à aubes")))

if __name__ == "__main__":
    os.makedirs(SORTIE, exist_ok=True)
    for f in (maquette_a, maquette_b, maquette_c):
        if len(sys.argv) < 3 or f.__name__[-1] in sys.argv[2]: f()
