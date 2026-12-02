import sys
from PIL import Image, ImageDraw, ImageFont
from amas import *
F = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 13)
noms = ['purple', 'ember', 'light_blue', 'eclipse', 'prism']
T0 = '/tmp/mcmeta/assets/minecraft/textures/item/'
def case(p, d, x, y, z, im):
    s = 18 * z
    d.rectangle((x, y, x + s - 1, y + s - 1), fill=(139, 139, 139))
    d.rectangle((x, y, x + s - 1, y + z - 1), fill=(55, 55, 55)); d.rectangle((x, y, x + z - 1, y + s - 1), fill=(55, 55, 55))
    d.rectangle((x, y + s - z, x + s - 1, y + s - 1), fill=(255, 255, 255)); d.rectangle((x + s - z, y, x + s - 1, y + s - 1), fill=(255, 255, 255))
    b = im.resize((16 * z, 16 * z), Image.NEAREST); p.paste(b, (x + z, y + z), b)
var = sys.argv[1:] or list(VARIANTES)
p = Image.new('RGB', (10 + 90 * (len(noms) + 1) + 6 * 60, 30 + len(var) * 100), (198, 198, 198)); d = ImageDraw.Draw(p)
for j, k in enumerate(var):
    T = composer(VARIANTES[k]); y = 10 + j * 100
    d.text((10, y + 30), k, fill=(64, 64, 64), font=F)
    case(p, d, 30, y, 4, Image.open(T0 + 'amethyst_shard.png').convert('RGBA'))
    for i, n in enumerate(noms):
        ic = icone(T, n); ic.save('amas_%s_%s.png' % (k, n)) if False else None
        case(p, d, 30 + 90 * (i + 1), y, 4, ic)
    for i, n in enumerate(['amethyst'] + noms):
        im = Image.open(T0 + 'amethyst_shard.png').convert('RGBA') if n == 'amethyst' else icone(T, n)
        case(p, d, 30 + 90 * (len(noms) + 1) + i * 58, y + 10, 3, im)
p.save('amas_planche.png')
