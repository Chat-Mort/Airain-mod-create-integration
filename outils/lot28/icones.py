# Lot 28 : icônes des cristaux de reflet — gabarit 16×16 en tons (0 contour … 5 éclat), recoloré par cristal
import colorsys
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from reflets import TEINTES, SPECIAUX, h, couleur_u
# gabarit : grand cristal hexagonal (face gauche claire, arête vive, face droite sombre) + petit cristal à gauche
G = ["..........0.....",
     ".........050....",
     "........03420...",
     ".......0334210..",
     "...0..043342210.",
     "..050.043342210.",
     ".03410043342210.",
     ".03410043342210.",
     ".03410043342210.",
     ".03410043342210.",
     ".03410043342210.",
     ".03410043342210.",
     ".03410043342210.",
     "..000..0334210..",
     "........00000...",
     "................"]
FACT = {0: .38, 1: .62, 2: .82, 3: 1.0, 4: 1.3}
def ton(c, k):
    """Ton k (0..5) d'une couleur : assombrie pour les faces d'ombre, éclaircie vers le blanc pour l'arête et l'éclat."""
    if k == 5: return c * .25 + .75
    if k == 4: return np.clip(c * .55 + .45, 0, 1)
    return np.clip(c * FACT[k] + (.06 if k == 3 else 0), 0, 1)
def base(nom, x, y):
    """Couleur de base du pixel : unie pour les classiques, dégradé pour les spéciaux."""
    if nom in TEINTES: return h(TEINTES[nom])
    if nom == 'eclipse':                  # mi-angélique mi-corrompu : moitié gauche blanche, moitié droite noire
        return np.array([.95] * 3) if x <= 9 or (x < 6 and y > 3) else np.array([.16] * 3)
    if nom == 'prism': return np.array(colorsys.hsv_to_rgb((y / 15) * .85, .62, 1))
    return couleur_u(nom, y / 18)
def icone(nom):
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, l in enumerate(G):
        for x, ch in enumerate(l):
            if ch == '.': continue
            c = ton(base(nom, x, y), int(ch))
            im.putpixel((x, y), tuple(int(v * 255) for v in c) + (255,))
    return im
NOMS = [n for n in TEINTES if n != 'brown'] + ['ember', 'abyss', 'aurora', 'eclipse', 'prism']
if __name__ == '__main__':
    F = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 12)
    W = 10 * 84 + 10; p = Image.new('RGB', (W, 2 * 112 + 70), (139, 139, 139)); d = ImageDraw.Draw(p)
    for i, n in enumerate(NOMS):
        x, y = 10 + (i % 10) * 84, 10 + (i // 10) * 112
        d.rectangle((x, y, x + 67, y + 67), fill=(55, 55, 55)); d.rectangle((x + 2, y + 2, x + 67, y + 67), fill=(150, 150, 150))
        ic = icone(n); p.paste(ic.resize((64, 64), Image.NEAREST), (x + 2, y + 2), ic.resize((64, 64), Image.NEAREST))
        d.text((x, y + 72), n.replace('_', ' ').title(), fill='white', font=F)
        ic.save('/home/claude/travail/lot28/icones/%s_glint_crystal.png' % n)
    # taille réelle, comme dans l'inventaire
    d.text((10, 2 * 112 + 12), 'Actual size:', fill='white', font=F)
    for i, n in enumerate(NOMS):
        ic = icone(n).resize((32, 32), Image.NEAREST); p.paste(ic, (100 + i * 36, 2 * 112 + 8), ic)
    p.save('/home/claude/travail/lot28/glint_crystal_icons.png'); print('ok')
