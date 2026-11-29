# Maquette : lumière colorée projetée par un grand vitrail (scène 3 x 4 « rouage impérial ») sur le sol d'une salle,
# le matin (soleil bas, taches longues) et à midi (soleil haut, taches courtes)
import sys, math; sys.path.insert(0, '/home/claude/travail/lot9')
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from proj import rendre, boite as _boite
U = {k: (0, 0, 16, 16) for k in ('north', 'south', 'east', 'west', 'up', 'down')}
def boite(f, t, tex): return _boite(f, t, tex, uvs=U)   # uv pleins : chaque bloc a sa texture
B = '/home/claude/airain-mod-create-integration/src/main/resources/assets/airain/textures/block/'
def T(n): return np.array(Image.open(B + n + '.png').convert('RGBA').crop((0, 0, 16, 16)))
VIT = np.array(Image.open('/tmp/jt/scene0.png').convert('RGBA'))      # 48 x 64, rendu par le code du mod
SOL = T('polished_white_marble'); MUR = T('slate_bricks')
CIEL = np.array([150, 190, 225])
WX0, WY0, WW, WH = 2 * 16, 1 * 16, 48, 64                                 # vitrail : x 2..5 blocs, y 1..5 blocs, dans le plan z = -8
def scene(soleil, ombre=0.62, force=0.75):
    d = np.array(soleil, float); d /= np.linalg.norm(d)
    tx, el = {}, []
    tx['mur'] = MUR
    # mur percé de la baie (7 blocs de large, 6 de haut, épaisseur 1 bloc : z -16..0)
    for bx in range(7):
        for by in range(6):
            if 2 <= bx < 5 and 1 <= by < 5: continue
            el.append(boite([bx * 16, by * 16, -16], [bx * 16 + 16, by * 16 + 16, 0], 'mur'))
    # vitrail : chaque bloc sa part, verre mêlé au ciel derrière
    for i in range(3):
        for k in range(4):
            part = VIT[(3 - k) * 16:(4 - k) * 16, i * 16:(i + 1) * 16].astype(float)
            a = part[..., 3:4] / 255.0
            rgb = part[..., :3] * a + CIEL * (1 - a)
            n = 'w%d%d' % (i, k); tx[n] = np.dstack([rgb, np.full((16, 16), 255)]).astype(np.uint8)
            el.append(boite([WX0 + i * 16, WY0 + k * 16, -9], [WX0 + i * 16 + 16, WY0 + k * 16 + 16, -7], {'*': n}))
    # sol : chaque pixel reçoit la couleur du verre que traverse le rayon de soleil
    for bx in range(7):
        for bz in range(7):
            t = SOL[..., :3].astype(float) * ombre
            for v in range(16):
                for u in range(16):
                    P = np.array([bx * 16 + u + .5, 0, bz * 16 + v + .5])
                    s = (P[2] + 8) / d[2]; Q = P - s * d
                    gx, gy = Q[0] - WX0, WY0 + WH - Q[1]
                    if 0 <= gx < WW and 0 <= gy < WH:
                        c = VIT[int(gy), int(gx)].astype(float)
                        if c[3] > 230: continue                          # plomb : ombre
                        # lumière teintée : la couleur du verre, nettement saturée, plus claire que l'ombre de la salle
                        t[v, u] = np.clip(SOL[v, u, :3] * (0.4 + 1.15 * (c[:3] / 255.0)), 0, 255)
            n = 's%d%d' % (bx, bz); tx[n] = np.dstack([t, np.full((16, 16), 255)]).astype(np.uint8)
            el.append(boite([bx * 16, -16, bz * 16], [bx * 16 + 16, 0, bz * 16 + 16], {'*': n}))
    # recentrer la scène (le moteur centre sur 8, 8, 8)
    for e in el:
        e['from'] = [e['from'][0] - 48, e['from'][1] - 24, e['from'][2] - 48]; e['to'] = [e['to'][0] - 48, e['to'][1] - 24, e['to'][2] - 48]
    return rendre(el, tx, {'vue': [32, -28], 'scale': [0.115] * 3}, 560, lumineux=tuple(tx))
F = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 18)
W = Image.new('RGBA', (1140, 600), (139, 139, 139, 255)); dr = ImageDraw.Draw(W)
for i, (nom, sol) in enumerate((('Morning: low sun, long patches', (0.55, -0.55, 1)), ('Noon: high sun, short patches', (0.15, -1.6, 1)))):
    W.alpha_composite(scene(sol), (i * 570, 30)); dr.text((i * 570 + 12, 6), nom, font=F, fill=(255, 255, 255))
W.save('/tmp/mob/light_projection_v1.png'); print('ok')
