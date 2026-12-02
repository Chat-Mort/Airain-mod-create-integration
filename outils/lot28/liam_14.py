# Lot 28 : cristal de Liam ramené à 14 × 14 (1 pixel de marge) en gardant sa forme : on retire deux tranches en travers
# du cristal (une dans chaque moitié) et on recolle, pour que les bandes diagonales restent continues.
import sys
from PIL import Image
src = Image.open('/home/claude/travail/lot28/liam/crystal.png').convert('RGBA')
H1, H2 = int(sys.argv[1]) if len(sys.argv) > 1 else 3, int(sys.argv[2]) if len(sys.argv) > 2 else -5
out = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
for y in range(16):
    for x in range(16):
        p = src.getpixel((x, y))
        if p[3] == 0: continue
        c, a = x + y, x - y
        if a in (H1, H1 + 1) or a in (H2, H2 + 1): continue      # tranches retirées
        if a > H1 + 1: a -= 2                                      # moitié de la pointe : recollée vers le centre
        elif a < H2: a += 2                                        # moitié du talon : idem
        nx, ny = (c + a) // 2, (c - a) // 2
        out.putpixel((nx, ny), p)
out.save('/home/claude/travail/lot28/liam/crystal_14.png')
xs = [x for y in range(16) for x in range(16) if out.getpixel((x, y))[3]]; ys = [y for y in range(16) for x in range(16) if out.getpixel((x, y))[3]]
print('cadre', min(xs), max(xs), min(ys), max(ys))
for y in range(16): print(''.join('  .' if out.getpixel((x, y))[3] == 0 else '%3d' % out.getpixel((x, y))[0] for x in range(16)))
