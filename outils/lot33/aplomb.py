#!/usr/bin/env python3
"""Passe d'aplomb sur toutes les pièces .nbt du pack (retours du test en jeu de Liam, 3 déc. 2026).
Dernière passe sur les structures, après garnissage.py :
- blocs accrochés (appliques, manomètres, pancartes, échelles, plaques, panneaux à outils...) sans appui : retournés vers un mur, sinon retirés ;
- blocs suspendus (suspensions, horloges, lanternes) sans appui au-dessus, blocs posés (marquages, tapis, rails) sans sol : retirés ;
- marquages au sol (bandes jaunes, lignes) posés à la place du sol : le sol est refait dessous et le marquage remonte d'un bloc ;
- garde-corps d'airain : un côté = un bord ; on les recalcule pour border le vide, plus le passage (pièces générées seulement) ;
- tableaux et affiches : cases libres et mur derrière, sinon on retire ce qui gêne (ajouts du garnissage) ou l'affiche ;
- boîtes à outils Create : deux au plus par pièce.
usage : python3 aplomb.py <dossier pack> [--rapport]"""
import os, sys, glob, collections
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))
from garnissage import Piece, props, DIRS, OPP, VIDE
import nbtlib

HORIZ = ("north", "east", "south", "west")
D2 = {0: "south", 1: "west", 2: "north", 3: "east"}             # sens des tableaux (valeur 2D)
CCW = {"south": "east", "west": "south", "north": "west", "east": "north"}
TAILLES = {"airain:affiche_": (2, 3), "airain:embleme_": (2, 2)}

def avec(s, **kv):
    nom, pr = s.split("[")[0], props(s); pr.update(kv)
    return nom + ("[" + ",".join("%s=%s" % (k, v) for k, v in pr.items()) + "]" if pr else "")

# un sol ou un mur : plein au sens du garnissage, mais pas une couche de neige (posée sur le vrai sol)
_plein = Piece.plein
def _plein_strict(self, p):
    n = self.nom(p)
    return _plein(self, p) and not (n and (n.endswith(":snow") or "layer" in n or n.endswith("_carpet")))
Piece.plein = _plein_strict

def plus(p, d, n=1):
    dx, dy, dz = DIRS[d] if d in DIRS else ((0, 1, 0) if d == "up" else (0, -1, 0))
    return (p[0] + dx * n, p[1] + dy * n, p[2] + dz * n)

# ------------------------------------------------------------------ règles d'appui : quel bloc porte celui-ci
def regle(s):
    n = s.split("[")[0]; pr = props(s)
    if n.endswith("_wall_sign") or n.endswith("wall_banner") or n.endswith("_wall_torch") or n.endswith("ladder") \
       or n.endswith("wall_lamp") or n.endswith("sign_plate") or n in ("airain:tool_board", "airain:dedication_plaque"):
        return "mur"
    if "face" in pr and pr.get("face") in ("wall", "floor", "ceiling") and "facing" in pr:      # manomètres, leviers, boutons
        return {"wall": "mur", "floor": "sol", "ceiling": "plafond"}[pr["face"]]
    if n.endswith("pendant_lamp") or n == "airain:station_clock" or n.endswith("hanging_sign"):
        return "plafond"
    if n.endswith("lantern") and "hanging" in pr:
        return "plafond" if pr["hanging"] == "true" else "sol"
    if n.endswith("carpet") or n.endswith("rail") or "floor_line" in n or "hazard_stripes" in n or "floor_arrow" in n \
       or "floor_crossing" in n or n.endswith("pressure_plate") or n.endswith("candle"):
        return "sol"
    return None

MARQUAGE = lambda n: n and ("floor_line" in n or "hazard_stripes" in n or "floor_arrow" in n or "floor_crossing" in n)

def porteur(pc, p, s):
    """Case qui porte le bloc, ou None s'il ne dépend de rien."""
    r = regle(s)
    if r == "mur": return plus(p, OPP[props(s)["facing"]])
    if r == "plafond": return plus(p, "up")
    if r == "sol": return plus(p, "down")
    return None

def appui(pc, p, s):
    q = porteur(pc, p, s)
    if q is None: return True
    t = pc.get(q)
    if t is None or t.startswith("minecraft:jigsaw") or t.startswith("minecraft:structure_void"): return True   # hors pièce : inconnu
    if regle(s) == "mur" or MARQUAGE(s.split("[")[0]): return pc.plein(q)            # face pleine exigée
    return not pc.vide(q)                                                               # tapis, lanternes, suspensions : tout sauf l'air

def libre(pc, q):
    """Case d'air (une case absente de la pièce est laissée telle quelle en jeu : de l'air le plus souvent)."""
    return pc.get(q) is None or pc.vide(q) or pc.get(q).startswith("minecraft:structure_void")

def materiau(pc, p):
    """Bloc plein le plus courant autour : sert d'appui ajouté derrière une échelle ou une pancarte."""
    C = collections.Counter()
    for dx in range(-3, 4):
        for dy in range(-2, 3):
            for dz in range(-3, 4):
                q = (p[0] + dx, p[1] + dy, p[2] + dz)
                if pc.plein(q) and not MARQUAGE(pc.nom(q)): C[pc.get(q)] += 1
    return C.most_common(1)[0][0] if C else "airain:weathered_cut_airain"

# ------------------------------------------------------------------ 1. blocs accrochés, suspendus, posés
def accroches(pc, R):
    for p, (s, nbt) in sorted(pc.B.items()):
        r = regle(s)
        if not r or appui(pc, p, s): continue
        if p[1] == 0 and r == "sol": continue                                          # posé sur le terrain, hors pièce
        if r == "mur":
            for d in sorted(HORIZ, key=lambda d: d != OPP[props(s)["facing"]]):      # d'abord le demi-tour
                q = plus(p, OPP[d])
                if pc.plein(q) and not pc.plein(plus(p, d)):
                    pc.B[p][0] = avec(s, facing=d); R["réorientés"] += 1; break
            else:
                q = porteur(pc, p, s)                                                  # pas de mur : on en pose un derrière
                if pc.vide(q) and q not in getattr(pc, "reserve", ()):                  # jamais devant un tableau
                    pc.B[q] = [materiau(pc, q), None]; R["appuis ajoutés"] += 1
                else:
                    pc.B[p] = ["minecraft:air", None]; R["retirés (sans mur)"] += 1
        elif r == "plafond" and s.split("[")[0].endswith("lantern") and pc.plein(plus(p, "down")):
            pc.B[p][0] = avec(s, hanging="false"); R["lanternes reposées"] += 1
        else:
            pc.B[p] = ["minecraft:air", None]; R["retirés (sans appui)"] += 1

# ------------------------------------------------------------------ 2. marquages enfoncés dans le sol
def marquages(pc, R):
    for p, (s, nbt) in sorted(pc.B.items()):
        if not MARQUAGE(s.split("[")[0]): continue
        haut = plus(p, "up")
        if not libre(pc, haut): continue
        sols = collections.Counter()
        for d in HORIZ:
            q = plus(p, d)
            if pc.plein(q) and libre(pc, plus(q, "up")) and not MARQUAGE(pc.nom(q)): sols[pc.get(q)] += 1
        if not sols:                                                                  # bande entière : on regarde la rangée d'à côté
            for d in HORIZ:
                q = plus(p, d)
                while MARQUAGE(pc.nom(q)): q = plus(q, d)
                if pc.plein(q) and libre(pc, plus(q, "up")): sols[pc.get(q)] += 1
        if not sols: continue
        pc.B[p] = [sols.most_common(1)[0][0], None]
        pc.B[haut] = [s, nbt]; R["marquages remontés"] += 1

# ------------------------------------------------------------------ 3. garde-corps : bords vers le vide
def garde_corps(pc, R):
    cases = {p for p, (s, _) in pc.B.items() if s.split("[")[0].endswith("airain_railing")}
    if not cases or pc.liam: return
    sx, _, sz = pc.size; cx, cz = sx / 2, sz / 2
    def dedans(q):                       # on peut y marcher : case libre posée sur un sol
        return libre(pc, q) and (pc.plein(plus(q, "down")) or pc.nom(plus(q, "down")) and "slab" in pc.nom(plus(q, "down")))
    for p in sorted(cases):
        s = pc.B[p][0]
        voisins = [d for d in HORIZ if plus(p, d) in cases]
        bords = [d for d in HORIZ if plus(p, d) not in cases and not pc.plein(plus(p, d)) and not dedans(plus(p, d))]
        if not bords:                    # au milieu d'un sol : le côté le plus loin du centre, en travers de la ligne
            cand = [d for d in HORIZ if plus(p, d) not in cases] or list(HORIZ)
            bords = [max(cand, key=lambda d: (plus(p, d)[0] - cx) ** 2 + (plus(p, d)[2] - cz) ** 2)]
        neuf = avec(s, **{d: ("true" if d in bords else "false") for d in HORIZ})
        if neuf != s: pc.B[p][0] = neuf; R["garde-corps recalculés"] += 1

# ------------------------------------------------------------------ 4. tableaux et affiches
def taille(v):
    for k, t in TAILLES.items():
        if v.startswith(k): return t
    return (1, 1)

def cases_tableau(e):
    d = e["nbt"]; f = D2[int(d["facing"])]; w, h = taille(str(d.get("variant", "")))
    x, y, z = (int(v) for v in e["blockPos"]); cx, _, cz = DIRS[CCW[f]]
    dw = [0, 1] if w == 2 else list(range(-(w // 2), w - w // 2))
    dh = [0, 1] if h == 2 else list(range(-(h // 2), h - h // 2))
    return f, [(x + i * cx, y + j, z + i * cz) for i in dw for j in dh]

def reserver(pc):
    """Cases occupées par les tableaux : rien ne doit y être ajouté."""
    pc.reserve = set()
    for e in pc.n.get("entities", []):
        if str(e["nbt"].get("id")) == "minecraft:painting": pc.reserve.update(cases_tableau(e)[1])

def tableaux(pc, R):
    ents = pc.n.get("entities")
    if not ents: return
    garde = []
    for e in ents:
        d = e["nbt"]
        if str(d.get("id")) != "minecraft:painting": garde.append(e); continue
        f, cases = cases_tableau(e)
        for c in cases:                                         # ce que le garnissage a posé devant : on l'enlève
            s = pc.get(c)
            if s and not pc.vide(c) and any(k in s for k in ("wall_lamp", "gauge", "pendant_lamp")):
                pc.B[c] = ["minecraft:air", None]; R["ajouts ôtés devant un tableau"] += 1
        ok = all(libre(pc, c) for c in cases) and all(pc.plein(plus(c, OPP[f])) for c in cases)
        if ok: garde.append(e)
        else:
            R["tableaux retirés"] += 1
            if os.environ.get("APLOMB_DEBUG"):
                print("  tableau retiré", pc.f, [(c, pc.get(c), pc.get(plus(c, OPP[f]))) for c in cases])
    pc.n["entities"] = nbtlib.List[nbtlib.Compound](garde)

# ------------------------------------------------------------------ 5. boîtes à outils
def boites(pc, R):
    maxi = max(2, pc.size[0] * pc.size[2] // 250)                                     # une pour 250 cases de sol, deux au moins
    b = sorted(p for p, (s, _) in pc.B.items() if s.split("[")[0].endswith("_toolbox"))
    for k, p in enumerate(b):
        if k % max(1, -(-len(b) // maxi)) == 0: continue                               # on en garde une sur n, réparties
        pc.B[p] = ["minecraft:air", None]; R["boîtes à outils retirées"] += 1

def main(pack, rapport=False):
    base = os.path.join(pack, "kubejs/data")
    T = collections.Counter()
    for f in sorted(glob.glob(os.path.join(base, "*/structure/**/*.nbt"), recursive=True)):
        pc = Piece(f); R = collections.Counter()
        reserver(pc); accroches(pc, R); marquages(pc, R); garde_corps(pc, R); tableaux(pc, R); boites(pc, R)
        if R:
            if rapport: print("%-55s %s" % (os.path.relpath(f, base), dict(R)))
            if not rapport: pc.ecrire()
            T.update(R)
    print("aplomb :", dict(T))

if __name__ == "__main__":
    main(sys.argv[1], "--rapport" in sys.argv)
