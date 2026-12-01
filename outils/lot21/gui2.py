# Lot 21 : écran du voyant d'alerte (sources, sens, deux seuils, trois états, valeur figée, son, test)
import sys; sys.path.insert(0, '/home/claude/travail/lot21')
from gui import *
def filet(e, x, y, w):          # séparateur : ligne gravée
    e.R(x, y, w, 1, (34, 37, 45)); e.R(x, y + 1, w, 1, (74, 79, 92))
def regle(e, x, y, val):
    e.bouton('−', x, y, 12, actif=True); e.creux(x + 14, y, 52, 12); tw = e.d.textlength(val, font=FT) / S
    e.texte(val, x + 14 + (52 - tw) / 2, y + 1.5, OR); e.bouton('+', x + 68, y, 12, actif=True)
def ecran_alerte(src=0, info='Speedometer · 112 RPM', sens=0, att='96 RPM', ala='64 RPM', etats=(('green', 1), ('orange', 1), ('red', 3)),
                 choisi=2, fige='10 s', son=0, apercu=('green', 'orange', 'red'), actif=0):
    e = Ecran(320, 236); e.panneau(0, 0, 320, 236)
    e.texte('Indicator Light', 8, 6, OR, gras=True)
    X = 64
    petit(e, 'Source', 8, 23.5); choix(e, ['Display link', 'Board line', 'Redstone', 'Slider'], X, 22, 58, src)
    e.creux(X, 37, 238, 12); petit(e, info, X + 3, 38.5, BLANC)
    petit(e, 'Bad when', 8, 57.5); choix(e, ['Too low', 'Too high'], X, 56, 58, sens)
    petit(e, 'Warning at', 8, 73.5); regle(e, X, 72, att)
    petit(e, 'Alarm at', 8, 89.5); regle(e, X, 88, ala)
    # aperçu : la lampe dans l'état courant, à droite des seuils
    e.creux(206, 54, 106, 48)
    for i, c in enumerate(apercu):
        im = lampe(c, i == actif, 26 * S, .95)
        e.im.alpha_composite(im, ((210 + i * 34) * S, 56 * S))
    for i, n in enumerate(('OK', 'Warn', 'Alarm')):
        tw = e.d.textlength(n, font=FT) / S; petit(e, n, 210 + i * 34 + (26 - tw) / 2, 87, OR if i == actif else GRIS)
    filet(e, 8, 106, 304)
    petit(e, 'State', 8, 111); petit(e, 'Colour', X - 2, 111); petit(e, 'Effect', X + 26, 111)
    for k, (nom, (coul, eff)) in enumerate(zip(('Normal', 'Warning', 'Alarm'), etats)):
        y = 122 + k * 16
        if k == choisi: e.R(6, y - 2, 308, 16, (66, 71, 84))
        petit(e, nom, 8, y + 1.5, BLANC if k == choisi else GRIS)
        e.R(X, y, 14, 12, (240, 205, 130) if k == choisi else OR_S); e.R(X + 1, y + 1, 12, 10, CREUX); e.R(X + 2, y + 2, 10, 8, M.hx(DYE[coul])[:3])
        choix(e, ['Off', 'Steady', 'Slow', 'Fast', 'Pulse'], X + 26, y, 40, eff)
    petit(e, 'Colour of the selected state', 8, 173)
    for i, k in enumerate(DYE):
        x = 8 + i * 19
        sel = k == etats[choisi][0]
        e.R(x, 183, 17, 13, (240, 205, 130) if sel else OR_S); e.R(x + 1, 184, 15, 11, CREUX); e.R(x + 2, 185, 13, 9, M.hx(DYE[k])[:3])
    filet(e, 8, 201, 304)
    petit(e, 'No data for', 8, 211.5); regle(e, X, 210, fige); petit(e, '→ alarm', X + 84, 211.5)
    petit(e, 'Sound', 186, 211.5); choix(e, ['Off', 'On'], 214, 210, 26, son)
    e.bouton('Test', 274, 210, 38, actif=True)
    return e.im
if __name__ == '__main__':
    F = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 17)
    W = Image.new('RGBA', (980, 1540), (139, 139, 139, 255)); d = ImageDraw.Draw(W)
    d.text((10, 6), 'A · Display link on the lamp: a shaft that slows down (Too low, warning 96, alarm 64 RPM)', font=F, fill=(255, 255, 255))
    W.alpha_composite(ecran_alerte(), (10, 30))
    d.text((10, 770), 'B · Repeating an enamel board line: low stock before empty (warning 256, alarm 0)', font=F, fill=(255, 255, 255))
    W.alpha_composite(ecran_alerte(src=1, info='Enamel board · line 2 · Iron ingots 180', att='256', ala='0',
                                    etats=(('green', 0), ('yellow', 2), ('red', 4)), choisi=1, son=1, apercu=('green', 'yellow', 'red'), actif=1), (10, 794))
    W.save('/home/claude/travail/lot21/alert_light_screen.png'); print('ok')
