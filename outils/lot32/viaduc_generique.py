# Maquette du viaduc générique (3 déc. 2026, histoire validée par Liam) : le même calcul que le code du mod.
# Un pont de la grande ligne de l'âge d'or ; le jour 412 un train de marchandises reste sur le tablier ;
# pendant le long sommeil une travée rouillée cède : la locomotive pend à son attelage, les wagons chargés restent derrière.
# Le site n'est plus fixe : on sonde deux axes autour du point, on garde celui où le terrain se creuse le plus entre deux rives.
import sys, os, math
ICI = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(ICI, '../lot29')); sys.path.insert(0, os.path.join(ICI, '../lot28'))
os.chdir(os.path.join(ICI, '../lot29'))
import commun
from commun import V, PAL, patiner, rendre, terrain, poser_tourne, _h
commun.S = sys.argv[1] if len(sys.argv) > 1 else commun.S
PAL.update({"caisse": (150, 110, 65), "pierre2": (105, 105, 110)})

DEMI = 128          # portée du sondage de part et d'autre (le pont fait au plus 250 blocs)
PAS = 4

# ---------------------------------------------------------------- le choix du site (même règle que le code Java)
def sonder(h, cx, cz):
    """h(x, z) -> hauteur du sol. Renvoie (axe, a, b, tablier, fond, t_fond) ou None. a < 0 < b : rives le long de l'axe."""
    meilleur = None
    for axe in ("x", "z"):
        P = {t: h(cx + t, cz) if axe == "x" else h(cx, cz + t) for t in range(-DEMI, DEMI + 1, PAS)}
        t_fond = min((t for t in P if abs(t) <= 48), key=lambda t: P[t])        # le creux doit être près du point
        fond = P[t_fond]
        gauche = max(P[t] for t in P if t < t_fond); droite = max(P[t] for t in P if t > t_fond)
        tablier = int(min(gauche, droite)) - 1                                 # au ras de la rive la plus basse
        a = next(t for t in range(t_fond, -DEMI - 1, -PAS) if P[t] >= tablier)
        b = next(t for t in range(t_fond, DEMI + 1, PAS) if P[t] >= tablier)
        prof = tablier - fond
        if prof < 18 or not (60 <= b - a <= 230): continue
        if meilleur is None or prof > meilleur[4]:
            meilleur = (axe, a, b, tablier, prof, t_fond, P)
    return meilleur

# ---------------------------------------------------------------- le viaduc dans son repère (x le long de la voie, y = 0 au tablier)
def viaduc(sol, a, b, t_fond):
    """sol(t) -> hauteur du terrain sous la voie, relative au tablier (négative au-dessus du vide)."""
    v = V()
    n = max(2, round((b - a) / 48))
    piles = [round(a + k * (b - a) / n) for k in range(1, n)]
    appuis = [a] + piles + [b]
    # la travée qui casse : celle au-dessus du point le plus bas, cassée en son tiers central
    i = max(k for k in range(len(appuis) - 1) if appuis[k] <= t_fond)
    pa, pb = appuis[i], appuis[i + 1]
    c0, c1 = pa + (pb - pa) * .3, pa + (pb - pa) * .7
    def casse(x, y, z):
        return c0 + 2 * math.sin(y * 1.7 + z * .9) < x < c1 + 2 * math.sin(y * 1.3 - z * .7)
    # tablier, poutres latérales en treillis, deux voies
    for x in range(a - 10, b + 11):
        for z in range(-7, 8):
            if not casse(x, 0, z): v[(x, 0, z)] = "cut" if abs(z) < 7 else "cisele"
        for zs in (-7, 7):
            for y in range(1, 10):
                if casse(x, y, zs): continue
                ph = (x % 10) / 10
                treillis = abs((y - 1) / 8 - ph) < .13 or abs((y - 1) / 8 - (1 - ph)) < .13
                if y in (1, 9) or x % 10 == 0 or treillis: v[(x, y, zs)] = "cisele" if (x % 10 == 0 and y in (1, 9)) else "bloc"
        for zc in (-3, 3):
            if casse(x, 1, zc): continue
            if x % 2 == 0:
                for dz in range(-2, 3): v[(x, 1, zc + dz)] = "bois"
            v[(x, 1, zc - 1)] = "rail"; v[(x, 1, zc + 1)] = "rail"
        if x % 10 == 5 and not casse(x, -1, 0):
            for z in range(-6, 7): v[(x, -1, z)] = "bloc"
    # culées de pierre sur chaque rive, jusqu'au sol
    for xr in (a, b):
        for x in range(xr - 4, xr + 5):
            for y in range(int(sol(x)) - 2, 0):
                for z in range(-8, 9): v[(x, y, z)] = "pierre2" if (x + y) % 4 else "ardoise"
    # piles en treillis riveté : quatre montants qui s'écartent vers le pied, ceintures, croisillons, socle
    for px in piles:
        pied = int(sol(px)) - 3; H = -pied
        def demi(y): t = -y / H; return 4 + 5 * t, 7 + 6 * t
        for y in range(pied, 0):
            hx, hz = demi(y)
            for sx in (-1, 1):
                for sz in (-1, 1):
                    for dx in (0, 1):
                        for dz in (0, 1): v.mettre(px + sx * (hx - dx), y, sz * (hz - dz), "cut")
            if -y % 12 == 0:
                for x in range(int(px - hx), int(px + hx) + 1):
                    for z in (int(-hz), int(hz)): v[(x, y, z)] = "cisele"
                for z in range(int(-hz), int(hz) + 1):
                    for x in (int(px - hx), int(px + hx)): v[(x, y, z)] = "cisele"
        for y0 in range(0, pied, -12):
            y1 = max(pied, y0 - 12); a0, a1 = demi(y0), demi(y1)
            for sz in (-1, 1):
                v.ligne((px - a0[0], y0, sz * a0[1]), (px + a1[0], y1, sz * a1[1]), .5, "bloc")
                v.ligne((px + a0[0], y0, sz * a0[1]), (px - a1[0], y1, sz * a1[1]), .5, "bloc")
        v.boite(int(px - 11), int(px + 11), pied - 4, pied, -15, 15, "ardoise")
    # arcs entre deux piles (pas contre les rives), aussi bas que le terrain le permet
    for p0, p1 in zip(piles, piles[1:]):
        d = min(30, -max(sol(p0), sol(p1)) - 4)
        if d < 8: continue
        for zs in (-6, 6):
            for k in range(101):
                t = k / 100; x = p0 + (p1 - p0) * t
                y = -d + (d - 4) * (1 - (2 * t - 1) ** 2)
                if casse(x, y, zs) or (p0 == pa and c0 - 6 < x < c1 + 6): continue
                for dy in range(4):
                    for dz in (0, -1 if zs < 0 else 1): v.mettre(x, y + dy, zs + dz, "cut" if dy == 1 else "bloc")
                if k % 10 == 5:
                    for y2 in range(int(y) + 3, 0): v.mettre(x, y2, zs, "fer")
    # contrefiches entre pile et tablier là où il n'y a pas d'arc
    for p in piles:
        for s in (-1, 1):
            v.ligne((p + s * 5, -10, -6), (p + s * 14, -1, -6), .5, "bloc"); v.ligne((p + s * 5, -10, 6), (p + s * 14, -1, 6), .5, "bloc")
    # moignons qui pendent sous la brèche
    v.ligne((c0 - 1, -2, -6), (c0 + 5, -14, -6), 1, "bloc"); v.ligne((c1 + 1, -2, 6), (c1 - 5, -16, 6), 1, "bloc")
    # le train : la locomotive pend au bord de la brèche, tender et deux wagons chargés derrière elle
    loco = V()
    loco.cylindre("x", (4, 0), 3, -18, 0, "fer")
    for x in (-17, -12, -6): loco.cylindre('x', (4, 0), 3.4, x, x, "cisele")
    loco.cylindre('y', (-15, 0), 1.2, 7, 10, "fer"); loco.cylindre('y', (-15, 0), 1.8, 10, 11, "laiton")
    loco.cylindre('y', (-8, 0), 1.3, 7, 8, "laiton")
    loco.boite(1, 7, 0, 10, -4, 4, "bloc", creux=True); loco.boite(1, 7, 11, 11, -5, 5, "cut")
    loco.boite(-19, 7, -1, 0, -3, 3, "fer")
    for x in (-15, -9, -3, 3):
        for z in (-4, 4): loco.cylindre('z', (x, -2), 2.4, z, z, "fer")
    loco.boite(8, 9, 0, 1, -1, 1, "fer")
    poser_tourne(v, loco, (int(c0) + 3, -10, -3), tangage=math.radians(106))
    v.ligne((c0 - 2, 1, -3), (c0 + 1, -2, -3), .5, "fer")
    tender = V(); tender.boite(-6, 6, 0, 6, -4, 4, "bloc", creux=True); tender.boite(-5, 5, 6, 6, -3, 3, "charbon")
    poser_tourne(v, tender, (int(c0) - 8, 3, -3), tangage=math.radians(-12))
    for k, charge in ((0, "caisse"), (1, "laiton")):
        x0 = int(c0) - 24 - k * 16
        v.boite(x0 - 6, x0 + 6, 2, 3, -6, 0, "fer"); v.boite(x0 - 5, x0 + 5, 4, 6, -5, -1, charge)
    # un wagon tombé au fond, couché
    wag = V(); wag.boite(-8, 8, 0, 6, -4, 4, "bloc", creux=True)
    poser_tourne(v, wag, (int(t_fond) + 6, int(sol(t_fond)) + 3, 10), tangage=math.radians(18), lacet=math.radians(35))
    return v, appuis

# ---------------------------------------------------------------- deux reliefs d'essai
def releve_large(x, z):        # large vallée à rivière, rives inégales, le creux un peu décalé
    t = (x - 14) / 112
    return 62 + 44 * min(1, abs(t)) ** 1.8 + (9 if x > 0 else 0) * min(1, abs(t)) + 4 * math.sin(z / 11 + x / 19)
def ravin(x, z):               # ravin étroit et profond qui court selon x : le viaduc doit le franchir selon z
    u = z / 44
    return 70 + 50 * min(1, abs(u)) ** 1.3 - 6 * math.cos(x / 21) + 3 * math.sin(x / 7 + z / 13)

for nom, h, titre in (("viaduc_vallee.png", releve_large, "Viaduc : large vallée"), ("viaduc_ravin.png", ravin, "Viaduc : ravin étroit")):
    s = sonder(h, 0, 0)
    axe, a, b, tab, prof, tf, P = s
    sol = lambda t: (h(t, 0) if axe == "x" else h(0, t)) - tab
    loc, appuis = viaduc(sol, a, b, tf)
    loc = patiner(loc, sol=-60, haut=50, trous=.12)
    v = V()
    for (x, y, z), m in loc.items():                                   # repère local -> monde
        v[(x, y + tab, z) if axe == "x" else (-z, y + tab, x)] = m
    # le sol : tranchée au ras du tablier sur les rives (comme le mod : jusqu'à 6 blocs dégagés)
    lim = max(abs(a), abs(b)) + 18
    def hm(x, z):
        y = h(x, z)
        t, w = (x, z) if axe == "x" else (z, x)
        if abs(w) <= 8 and (t <= a or t >= b) and y > tab - 1: y = tab - 1
        return y
    mat = lambda x, z: "eau" if h(x, z) < min(P.values()) + 2.5 else "herbe"
    terrain(v, -lim if axe == "x" else -40, lim if axe == "x" else 40, -lim if axe == "z" else -40, lim if axe == "z" else 40, hm, sol_mat=mat, joueurs=[])
    sous = "%s ; %d blocs entre les rives, tablier %d blocs au-dessus du fond ; %d piles" % (
        "rives à hauteurs différentes" if "vallee" in nom else "le ravin court dans l'autre sens : le pont s'est tourné pour le franchir", b - a, prof, len(appuis) - 2)
    rendre(v, nom, titre, sous=sous, lacet=24 if axe == "x" else -66, tangage=14, T=3)
