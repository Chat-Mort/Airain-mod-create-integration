# Vue orthographique libre (lacet, tangage) d'un dictionnaire de voxels, faces ombrées, tri par profondeur.
import math
from PIL import Image, ImageDraw, ImageFont
import numpy as np

def vue(tout, pal, sortie, lacet=30, tangage=18, T=4, titre="", ciel=(178, 206, 232), cote_pal=None):
    ly, lp = math.radians(lacet), math.radians(tangage)
    # axes écran : droite (ex), haut (ey), profondeur (ez, vers la caméra)
    ex = np.array([math.cos(ly), 0, -math.sin(ly)])
    ez = np.array([math.sin(ly) * math.cos(lp), math.sin(lp), math.cos(ly) * math.cos(lp)])
    ey = np.cross(ez, ex)
    lum = {(0, 1, 0): 1.0, (0, -1, 0): .5}
    for d in [(1, 0, 0), (-1, 0, 0), (0, 0, 1), (0, 0, -1)]:
        n = np.array(d); lum[d] = .62 + .28 * max(0, float(np.dot(n, np.array([-.5, 0, .85]) / np.linalg.norm([-.5, 0, .85]))))
    faces = []
    coins = {(1, 0, 0): [(1,0,0),(1,1,0),(1,1,1),(1,0,1)], (-1, 0, 0): [(0,0,0),(0,0,1),(0,1,1),(0,1,0)],
             (0, 1, 0): [(0,1,0),(0,1,1),(1,1,1),(1,1,0)], (0, -1, 0): [(0,0,0),(1,0,0),(1,0,1),(0,0,1)],
             (0, 0, 1): [(0,0,1),(1,0,1),(1,1,1),(0,1,1)], (0, 0, -1): [(0,0,0),(0,1,0),(1,1,0),(1,0,0)]}
    visibles = [d for d in coins if np.dot(np.array(d), ez) > 0]
    for (x, y, z), m in tout.items():
        for d in visibles:
            if (x + d[0], y + d[1], z + d[2]) in tout: continue
            faces.append((x, y, z, d, m))
    P = np.array([[f[0], f[1], f[2]] for f in faces], dtype=float)
    prof = P @ ez
    ordre = np.argsort(prof)
    sx_all = P @ ex; sy_all = -(P @ ey)
    mx, Mx = sx_all.min() * T - 30, sx_all.max() * T + 30
    my, My = sy_all.min() * T - 70, sy_all.max() * T + 30
    img = Image.new("RGB", (int(Mx - mx), int(My - my)), ciel)
    dr = ImageDraw.Draw(img)
    for i in ordre:
        x, y, z, d, m = faces[i]
        c = pal[m] if not (cote_pal and d[1] == 0 and m in cote_pal) else cote_pal[m]
        j = ((x * 73856093) ^ (y * 19349663) ^ (z * 83492791)) % 15 - 7
        k = lum[d]
        col = tuple(max(0, min(255, int((v + j) * k))) for v in c)
        poly = []
        for cx, cy, cz in coins[d]:
            p = np.array([x + cx, y + cy, z + cz], dtype=float)
            poly.append((float(p @ ex) * T - mx, float(-(p @ ey)) * T - my))
        dr.polygon(poly, fill=col)
    if titre:
        f = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 30)
        dr.text((24, 18), titre, fill=(30, 30, 40), font=f)
    img.save(sortie)
