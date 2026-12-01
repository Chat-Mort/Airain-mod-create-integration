# Lot 21 : maquettes des écrans du voyant et de la plaque, 16 couleurs du voyant, finitions de la plaque
import sys; sys.path.insert(0, '/home/claude/travail/lot13'); sys.path.insert(0, '/home/claude/travail/lot21')
from ecran import Ecran, S, ARD, ARD2, CREUX, ROUGE, ROUGE_S, OR, OR_S, BLANC, FT, FTB
from PIL import Image, ImageDraw, ImageFont
import m as M, math
import scene as SC
DYE = {'white': 'f9fffe', 'orange': 'f9801d', 'magenta': 'c74ebd', 'light_blue': '3ab3da', 'yellow': 'fed83d', 'lime': '80c71f',
       'pink': 'f38baa', 'gray': '6a7478', 'light_gray': 'b8b8b2', 'cyan': '169c9c', 'purple': '8932b8', 'blue': '3c44aa',
       'brown': '835432', 'green': '5e7c16', 'red': 'd0362c', 'black': '3a2f4a'}
for k, h in DYE.items(): M.TX[f'v_{k}_on'] = M.verre(h, True); M.TX[f'v_{k}_off'] = M.verre(h, False)
SC.LUM = tuple(f'v_{k}_on' for k in DYE)
import m
m.LUM = SC.LUM
def lampe(c, on, N=96, sc=1.25):
    import numpy as np
    tx = {k: np.array(v) for k, v in M.TX.items()}
    im = M.rendre(SC.voyant(c, on), tx, {'vue': [10, 200], 'scale': [sc] * 3}, N * 2, lumineux=SC.LUM)
    b = im.getbbox(); cx, cy = (b[0] + b[2]) // 2, (b[1] + b[3]) // 2
    return im.crop((cx - N // 2, cy - N // 2, cx + N // 2, cy + N // 2))
GRIS = (150, 150, 158); OK = (120, 200, 110)
def petit(e, t, x, y, c=GRIS): e.texte(t, x, y, c)
def choix(e, labels, x, y, w, actif, h=12):
    for i, t in enumerate(labels): e.bouton(t, x + i * (w + 2), y, w, h, actif=(i == actif))
# ---------------- écran du voyant
def ecran_voyant(source=2, mode=1, cond=0, seuil='64 RPM', aspect=1, couleur='red'):
    e = Ecran(256, 196); e.panneau(0, 0, 256, 196)
    e.texte('Indicator Light', 8, 6, OR, gras=True)
    X = 62
    petit(e, 'Source', 8, 23.5); choix(e, ['Redstone', 'Slider', 'Rotation'], X, 22, 52, source)
    lien = {0: 'Signal on the block', 1: 'Control desk · slider 3 · 12 m', 2: 'Shaft · 14 m · 128 RPM now'}[source]
    e.creux(X, 37, 160, 12); petit(e, lien, X + 3, 38.5, BLANC)
    petit(e, 'Behaviour', 8, 55.5); choix(e, ['Lamp', 'Alarm'], X, 54, 52, mode)
    if mode == 1:
        petit(e, 'When', 8, 71.5); choix(e, ['Below', 'Above', 'Stopped', 'Overload'], X, 70, 40, cond)
        petit(e, 'Threshold', 8, 87.5)
        e.bouton('−', X, 86, 12, actif=True); e.creux(X + 14, 86, 52, 12); e.texte(seuil, X + 26, 87.5, OR); e.bouton('+', X + 68, 86, 12, actif=True)
        petit(e, 'Display', 8, 103.5); choix(e, ['Steady', 'Blink', 'Fast'], X, 102, 40, aspect)
    else:
        petit(e, 'Brightness follows the signal (0 to 15).', X, 71.5)
    petit(e, 'Colour', 8, 135)
    for i, k in enumerate(DYE):
        x, y = X + (i % 8) * 15, 128 + (i // 8) * 15
        e.R(x, y, 13, 13, (240, 205, 130) if k == couleur else OR_S)
        e.R(x + 1, y + 1, 11, 11, CREUX); e.R(x + 2, y + 2, 9, 9, M.hx(DYE[k])[:3])
    # aperçu, à droite des couleurs
    e.creux(192, 120, 56, 66); im = lampe(couleur, True, 52 * S, .95); e.im.alpha_composite(im, (194 * S, 120 * S))
    petit(e, 'preview', 202, 174)
    return e.im
# ---------------- écran de la plaque
FINIS = {'New': ['f6d58a', 'e0b45e', 'b8873c', '8a5d28'], 'Tarnished': ['d9b77e', 'b98f56', '8e6a3c', '5f4426'],
         'Aged': ['c79f74', 'a07a52', '76563a', '4d3622'], 'Imperial red': ['d98a6a', 'b8644a', '8a4232', '5c2620']}
def plaque_fin(nb, lignes, fini='New', rempl=None, bord=2, coins='rivets', H=None):
    old = M.AIR[:]; M.AIR[:] = [M.hx(h) for h in FINIS[fini]]
    im = M.plaque(nb, lignes, 64, H); p = im.load(); W_, H_ = im.size
    if bord < 2:     # simple filet ou sans filet : on repeint l'intérieur
        d = ImageDraw.Draw(im)
        if bord == 0: d.rectangle([4, 4, W_ - 5, H_ - 5], outline=None); [p.__setitem__((x, y), M.AIR[1]) for x in range(4, W_ - 3) for y in (4, 5, H_ - 5, H_ - 4)]; [p.__setitem__((x, y), M.AIR[1]) for y in range(4, H_ - 3) for x in (4, 5, W_ - 5, W_ - 4)]
        if bord == 1: [p.__setitem__((x, y), M.AIR[1]) for x in range(4, W_ - 3) for y in (4, 5, H_ - 5, H_ - 4)]; [p.__setitem__((x, y), M.AIR[1]) for y in range(4, H_ - 3) for x in (4, 5, W_ - 5, W_ - 4)]
    if coins == 'none':
        for x, y in ((2, 2), (W_ - 4, 2), (2, H_ - 4), (W_ - 4, H_ - 4)):
            for dx in (0, 1):
                for dy in (0, 1): p[x + dx, y + dy] = M.AIR[1]
    if rempl:        # gravure remplie d'émail (noir ou rouge) : les pixels creux prennent l'émail
        c = M.hx(rempl)
        for y in range(H_):
            for x in range(W_):
                if p[x, y] in (M.AIR[3], M.hx('5a3a18')) and 6 < x < W_ - 7 and 6 < y < H_ - 7: p[x, y] = c
    M.AIR[:] = old
    return im
def ecran_plaque():
    e = Ecran(236, 186); e.panneau(0, 0, 236, 186)
    e.texte('Dedication Plaque', 8, 6, OR, gras=True)
    apercu = plaque_fin(3, ['IMPERIAL FOUNDRY', 'N° 7 · AIRAIN WORKS'], 'New', '2b2622', H=40)
    e.creux(20, 18, 196, 44); e.im.alpha_composite(apercu.resize((192 * S, 40 * S), Image.NEAREST), (22 * S, 20 * S))
    petit(e, 'Line 1', 8, 68); e.creux(40, 67, 188, 12); e.texte('IMPERIAL FOUNDRY', 44, 68.5, BLANC)
    petit(e, 'Line 2', 8, 82); e.creux(40, 81, 188, 12); e.texte('N° 7 · AIRAIN WORKS', 44, 82.5, BLANC)
    petit(e, '3 blocks wide: 24 letters per line at most', 40, 95, (120, 120, 128))
    petit(e, 'Finish', 8, 108); choix(e, ['New', 'Tarnished', 'Aged', 'Red'], 48, 107, 42, 0)
    petit(e, 'Lettering', 8, 124); choix(e, ['Bare', 'Black enamel', 'Red enamel'], 48, 123, 57, 1)
    petit(e, 'Border', 8, 140); choix(e, ['Double', 'Single', 'None'], 48, 139, 57, 0)
    petit(e, 'Corners', 8, 156); choix(e, ['Rivets', 'None'], 48, 155, 57, 0)
    e.bouton('Done', 176, 168, 52, actif=True)
    return e.im
if __name__ == '__main__':
    F = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 17); f2 = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 14)
    W = Image.new('RGBA', (1600, 1640), (139, 139, 139, 255)); d = ImageDraw.Draw(W)
    d.text((10, 6), 'Indicator light: the 16 colours, lit', font=F, fill=(255, 255, 255))
    for i, k in enumerate(DYE):
        W.alpha_composite(lampe(k, True, 88, .9), (10 + i * 98, 30)); d.text((14 + i * 98, 118), k.replace('_', ' '), font=f2, fill=(255, 255, 255))
    d.text((10, 150), 'Settings screen (3x): alarm on a shaft (left), lamp on a desk slider (right)', font=F, fill=(255, 255, 255))
    W.alpha_composite(ecran_voyant(), (10, 176)); W.alpha_composite(ecran_voyant(source=1, mode=0, couleur='light_blue'), (800, 176))
    y = 176 + 196 * 3 + 20
    d.text((10, y), 'Dedication plaque screen (3x)', font=F, fill=(255, 255, 255))
    W.alpha_composite(ecran_plaque(), (10, y + 26))
    x0 = 760; d.text((x0, y), 'Finishes and lettering', font=F, fill=(255, 255, 255))
    k = 0
    for fini in FINIS:
        for rempl, nom in ((None, 'bare'), ('2b2622', 'black enamel'), ('8e1f1c', 'red enamel')):
            im = plaque_fin(2, ['COUNCIL HALL'], fini, rempl).resize((256, 64), Image.NEAREST)
            W.alpha_composite(im, (x0 + (k % 3) * 276, y + 30 + (k // 3) * 92)); d.text((x0 + (k % 3) * 276, y + 96 + (k // 3) * 92), f'{fini} · {nom}', font=f2, fill=(255, 255, 255)); k += 1
    for j, (b_, c_, n_) in enumerate(((1, 'rivets', 'single border'), (0, 'none', 'no border, no corners'))):
        im = plaque_fin(2, ['COUNCIL HALL'], 'New', '2b2622', bord=b_, coins=c_).resize((256, 64), Image.NEAREST)
        W.alpha_composite(im, (x0 + j * 276, y + 30 + 4 * 92)); d.text((x0 + j * 276, y + 96 + 4 * 92), n_, font=f2, fill=(255, 255, 255))
    W.save('/home/claude/travail/lot21/light_and_plaque_settings.png'); print('ok')
