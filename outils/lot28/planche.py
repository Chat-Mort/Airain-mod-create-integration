# planche fixe + animation du lot 28
import sys; sys.path.insert(0, '/home/claude/travail/lot28')
from reflets import *
F = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 13)
FB = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 17)
OBJ = ['diamond_sword.png', 'netherite_pickaxe.png', 'diamond_chestplate.png', 'bow.png']
FOND, CASE = (139, 139, 139), (198, 198, 198)
def carte(nom, t=.12, cr=True):
    c = Image.new('RGBA', (5 * 72 + 8, 100), FOND); d = ImageDraw.Draw(c)
    items = ([cristal(nom)] if cr else []) + [objet(o, nom, t) for o in OBJ]
    for i, im in enumerate(items):
        x = 4 + i * 72; d.rectangle((x, 4, x + 67, 71), fill=(55, 55, 55)); d.rectangle((x + 2, 6, x + 67, 71), fill=(150, 150, 150))
        c.alpha_composite(im, (x + 2, 6))
    d.text((6, 78), nom.replace('_', ' ').title(), fill='white', font=F)
    return c
def planche():
    W, cols = 2 * 376 + 20, 2
    noms = list(TEINTES)
    H = 40 + 8 * 104 + 40 + 3 * 104 + 10
    p = Image.new('RGBA', (W, H), FOND); d = ImageDraw.Draw(p)
    d.text((10, 10), 'Classic crystals - the 16 dye colours', fill='white', font=FB)
    for i, n in enumerate(noms): p.alpha_composite(carte(n), (10 + (i % cols) * 376, 40 + (i // cols) * 104))
    y0 = 40 + 8 * 104 + 6
    d.text((10, y0), 'Special crystals - gradients that flow with the glint', fill='white', font=FB)
    for i, n in enumerate(['ember', 'abyss', 'aurora', 'prism']):
        p.alpha_composite(carte(n), (10 + (i % cols) * 376, y0 + 30 + (i // cols) * 104))
    p.alpha_composite(carte('vanilla', cr=False), (10, y0 + 30 + 2 * 104))
    d.text((10 + 376, y0 + 30 + 2 * 104 + 30), '<- vanilla glint, for comparison', fill='white', font=F)
    p.convert('RGB').save('/home/claude/travail/lot28/glint_crystals.png')
def anim():
    noms = ['vanilla', 'red', 'light_blue', 'lime', 'ember', 'abyss', 'aurora', 'prism']
    im = []
    for k in range(40):
        t = k / 40
        f = Image.new('RGBA', (len(noms) * 100 + 10, 200), FOND); d = ImageDraw.Draw(f)
        for i, n in enumerate(noms):
            f.alpha_composite(objet('diamond_sword.png', n, t, 5), (10 + i * 100, 10))
            f.alpha_composite(objet('diamond_chestplate.png', n, t, 5), (10 + i * 100, 96))
            d.text((12 + i * 100, 180), n.replace('_', ' ').title(), fill='white', font=F)
        im.append(f.convert('RGB'))
    im[0].save('/home/claude/travail/lot28/glint_crystals.gif', save_all=True, append_images=im[1:], duration=70, loop=0)
planche(); anim(); print('ok')
