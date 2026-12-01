import sys; sys.path.insert(0, '/home/claude/travail/lot21')
from scene import *
import scene as S
F = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 17)
f2 = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 14)
W = Image.new('RGBA', (1300, 1250), (139, 139, 139, 255)); d = ImageDraw.Draw(W)
def poser(t, im, x, y):
    W.alpha_composite(im, (x, y + 24)); d.text((x + 8, y), t, font=F, fill=(255, 255, 255))
poser('A · Wall clock (1 block)', vue(mur(1, 1) + horloge_a(), .8, (8, 200), 300), 10, 10)
poser('B · Facade clock (3 × 3)', vue(mur(3, 3) + horloge_b(), .3, (8, 200), 500, dx=-16, dy=-16), 340, 10)
poser('C · Hanging station clock (2 faces)', vue(horloge_c(), .8, (14, 215), 300), 880, 10)
# voyants
y = 560
d.text((10, y), 'Paired indicator light (wall or floor), off / on, 4 colours', font=F, fill=(255, 255, 255))
for i, c in enumerate(('red', 'amber', 'green', 'white')):
    for k, on in enumerate((False, True)):
        bb = vue(voyant(c, on), .9, (12, 205), 270).getbbox(); cx, cy = (bb[0] + bb[2]) // 2, (bb[1] + bb[3]) // 2
        W.alpha_composite(vue(mur(1, 1, 'cut_slate') + voyant(c, on), .9, (12, 205), 270).crop((cx - 64, cy - 64, cx + 64, cy + 64)), (10 + i * 285 + k * 135, y + 30))
    d.text((60 + i * 285, y + 166), c + ' : off / on', font=f2, fill=(255, 255, 255))
sol = voyant('green', True, sol=True) + [el((0, -1, 0), (16, 0, 16), 'cut_slate', UV, faces=['up', 'north', 'east'])]
W.alpha_composite(vue(sol, .75, (35, 205), 240).crop((40, 30, 200, 190)), (1140, y + 10))
d.text((1160, y + 190), 'on the floor', font=f2, fill=(255, 255, 255))
# plaques
y = 790
d.text((10, y), 'Dedication plaque: 1 to 4 blocks wide, 1 or 2 engraved lines', font=F, fill=(255, 255, 255))
W.alpha_composite(vue(mur(3, 1, 'polished_white_marble') + plaque_el(3, ['COUNCIL HALL'], nom='p1'), .3, (6, 196), 440, dx=-16), (0, y + 10))
W.alpha_composite(vue(mur(3, 1) + plaque_el(3, ['IMPERIAL FOUNDRY', 'N° 7 · AIRAIN WORKS'], h=12, y0=2, nom='p2'), .3, (6, 196), 440, dx=-16), (430, y + 10))
W.alpha_composite(vue(mur(1, 1) + plaque_el(1, ['STOCK'], nom='p3'), .8, (8, 200), 260), (900, y + 50))
W.alpha_composite(TX['p2'].resize((TX['p2'].size[0] * 2, TX['p2'].size[1] * 2), 0), (430, y + 380))
d.text((430, y + 360), 'engraving at in-game resolution (×2)', font=f2, fill=(255, 255, 255))
W.save('/home/claude/travail/lot21/clock_light_plaque_mockups.png'); print('ok')
