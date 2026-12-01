# Récepteur analogique plus discret : trois pistes (dalle façon comparateur, plaque murale, petit boîtier)
import sys
src = open('/home/claude/travail/lot19/v2.py').read().split("W = Image.new")[0]
G = {}; exec(src, G)
b, lunette = G['b'], G['lunette']
from PIL import Image, ImageDraw, ImageFont
def dalle():
    """A : dalle de 3 texels, comme un comparateur ; petit cadran couché, bobine de cuivre et filament à l'arrière."""
    l = [b([0, 0, 0], [16, 2, 16], {'*': 'airain_band', 'up': 'cut_slate'}, plein=True)]
    for (f, t) in (([0, 2, 0], [16, 2.5, 1]), ([0, 2, 15], [16, 2.5, 16]), ([0, 2, 1], [1, 2.5, 15]), ([15, 2, 1], [16, 2.5, 15])):
        l.append(b(f, t, 'airain_block'))
    l.append(b([3.5, 2, 2.5], [9.5, 2.6, 8.5], 'airain_block'))                              # lunette du cadran (couché)
    l.append(b([4, 2.6, 3], [9, 2.7, 8], {'*': 'airain_block', 'up': 'gauge_face'}, plein=True))
    l.append(b([10.5, 2, 3], [13.5, 2.6, 13], 'airain_block'))                               # bobine couchée : flasques et cuivre
    l.append(b([10.8, 2.6, 4], [13.2, 4.6, 12], 'bench_copper', plein=True))
    l.append(b([4.5, 2, 11], [7.5, 3.5, 14], 'airain_block')); l.append(b([5.3, 3.5, 11.8], [6.7, 5, 13.2], 'lamp_warm', plein=True))   # filament
    return l
def plaque():
    """B : plaque murale de 2 texels, cadran rond, bobine en saillie sous le cadran."""
    l = [b([3, 2, 14], [13, 14, 16], {'*': 'airain_band', 'north': 'slate'}, plein=True)]
    for (f, t) in (([2.5, 1.5, 13.6], [13.5, 2.5, 16]), ([2.5, 13.5, 13.6], [13.5, 14.5, 16]), ([2.5, 2.5, 13.6], [3.5, 13.5, 16]), ([12.5, 2.5, 13.6], [13.5, 13.5, 16])):
        l.append(b(f, t, 'airain_block'))
    lunette(l, 5, 7, 12.8, 6)
    l.append(b([5.5, 3, 12.5], [10.5, 5.5, 14], 'bench_copper', plein=True))
    l.append(b([5, 3, 12.3], [5.5, 5.5, 14], 'airain_block')); l.append(b([10.5, 3, 12.3], [11, 5.5, 14], 'airain_block'))
    l.append(b([7.3, 14.5, 14.3], [8.7, 15.8, 15.5], 'lamp_warm', plein=True))
    return l
def boitier():
    """C : petit boîtier (8 × 6 × 8) sur socle, cadran en façade, bobine sur le dessus."""
    l = [b([3.5, 0, 3.5], [12.5, 1, 12.5], 'chiseled_slate'), b([4, 1, 4], [12, 6, 12], {'*': 'cut_slate', 'up': 'slate'})]
    for (x, z) in ((3.6, 3.6), (11.4, 3.6), (3.6, 11.4), (11.4, 11.4)): l.append(b([x, 1, z], [x + 1, 6.3, z + 1], 'airain_fluted'))
    lunette(l, 5.5, 1.8, 3.1, 4)
    l.append(b([5, 6, 5], [11, 6.5, 11], 'airain_block')); l.append(b([6, 6.5, 6], [10, 8.5, 10], 'bench_copper', plein=True))
    l.append(b([5, 8.5, 5], [11, 9, 11], 'airain_block')); l.append(b([7.4, 9, 7.4], [8.6, 10, 8.6], 'lamp_warm', plein=True))
    return l
F = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 17)
W = Image.new('RGBA', (3 * 330 + 20, 380), (139, 139, 139, 255)); d = ImageDraw.Draw(W)
for i, (n, el, ang) in enumerate((('A  Floor slab (comparator height)', dalle(), (40, 200)), ('B  Wall plate', plaque(), (12, 200)), ('C  Small box', boitier(), (28, 200)))):
    W.alpha_composite(G['vue'](el, .62, ang, 330), (10 + i * 330, 40)); d.text((20 + i * 330, 10), n, font=F, fill=(255, 255, 255))
W.save('/mnt/user-data/outputs/analog_receiver_small.png'); print('ok')
