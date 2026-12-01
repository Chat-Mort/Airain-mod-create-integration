import sys; sys.path.insert(0, '/home/claude/travail/lot21')
from m import *
TX['cadran48'] = cadran_px(48, 23.0, (5, 2.2), (3, 1.6), embleme=True, minutes=True)
def aiguilles(cx, cy, z, lh, lm, w=1.0, ah=-60, am=60, pointe=True):
    """Aiguilles d'acier bleui à 10 h 10, contrepoids d'airain, pointe en fer de lance."""
    l = []
    h = [el((cx - w / 2, cy - lh * .2, z), (cx + w / 2, cy + lh, z + .25), 'acier', UV)]
    m_ = [el((cx - w * .4, cy - lm * .22, z - .25), (cx + w * .4, cy + lm, z), 'acier', UV)]
    if pointe:
        h.append(el((cx - w, cy + lh * .62, z), (cx + w, cy + lh * .8, z + .25), 'acier', UV))
        m_.append(el((cx - w * .75, cy - lm * .22, z - .25), (cx + w * .75, cy - lm * .1, z), 'air_c', UV))
    l += rotz(h, ah, [cx, cy, z]) + rotz(m_, am, [cx, cy, z])
    l.append(el((cx - w * .8, cy - w * .8, z - .6), (cx + w * .8, cy + w * .8, z + .3), 'air_c', UV))
    return l
def octo(cx, cy, r, z0, z1, tex):
    """Octogone en trois boîtes (comme un modèle de bloc)."""
    k = r * .41
    return [el((cx - r, cy - k, z0), (cx + r, cy + k, z1), tex, UV), el((cx - k, cy - r, z0), (cx + k, cy + r, z1), tex, UV),
            el((cx - r * .72, cy - r * .72, z0), (cx + r * .72, cy + r * .72, z1), tex, UV)]
def mur(nx, ny, tex='slate_bricks'):
    return [el((x * 16, y * 16, 16), (x * 16 + 16, y * 16 + 16, 17), tex, UV, faces=['north']) for x in range(nx) for y in range(ny)]
# A : horloge murale (1 bloc)
def horloge_a():
    l = octo(8, 8, 7.5, 15, 16, 'airain_band')
    l += octo(8, 8, 6.9, 14.2, 15, 'airain_block')
    l.append(el((1.5, 1.5, 14), (14.5, 14.5, 14.2), 'cadran16', UV, faces=['north']))
    l += [el((6.5, 14.6, 14.4), (9.5, 16, 15.6), 'airain_block', UV), el((7.25, 15.2, 14.1), (8.75, 16.6, 15.9), 'chiseled_airain', UV)]
    l += aiguilles(8, 8, 13.6, 3.6, 5.2, w=.8)
    return l
# B : grande horloge de façade (3 × 3), lunette d'airain en 16 pans, plaque rivetée derrière
def horloge_b():
    l = [el((x * 16, y * 16, 15), (x * 16 + 16, y * 16 + 16, 16), 'riveted_airain', UV) for x in range(3) for y in range(3)]
    cx = cy = 24; r = 23.6
    for k in range(16):
        a = k * 22.5; seg = 2 * r * math.tan(math.radians(11.25)) + .2
        s = [el((cx - seg / 2, cy + r - .2, 12.6), (cx + seg / 2, cy + r + 1.6, 15), 'airain_band', UV)]
        l += rotz(s, a, [cx, cy, 13])
    l.append(el((cx - 23.2, cy - 23.2, 13.4), (cx + 23.2, cy + 23.2, 13.6), 'cadran48', UV, faces=['north']))
    l += aiguilles(cx, cy, 13.0, 11, 17, w=1.6)
    return l
# C : horloge de gare suspendue, deux faces
def horloge_c():
    l = octo(8, 7, 6.4, 6, 10, 'airain_band')
    l.append(el((1.6, .6, 5.8), (14.4, 13.4, 6), 'cadran16', UV, faces=['north']))
    l += aiguilles(8, 7, 5.4, 3.2, 4.6, w=.7)
    l += [el((7.4, 13.2, 7.4), (8.6, 16, 8.6), 'airain_block', UV), el((5.5, 13, 6.5), (10.5, 14, 9.5), 'chiseled_airain', UV),
          el((5, 15.4, 5), (11, 16, 11), 'airain_band', UV)]
    return l
# voyant : lunette d'airain, globe de verre, cage en croix
def voyant(c, on, sol=False):
    t = f'v_{c}_{"on" if on else "off"}'
    l = [el((4, 4, 15), (12, 12, 16), 'airain_band', UV), el((4.6, 4.6, 14), (11.4, 11.4, 15), 'airain_block', UV),
         el((5.2, 5.2, 11.2), (10.8, 10.8, 14), t, UV), el((6, 6, 10.6), (10, 10, 11.2), t, UV),
         el((7.7, 5, 10.3), (8.3, 11, 10.7), 'air_c', UV), el((5, 7.7, 10.3), (11, 8.3, 10.7), 'air_c', UV),
         el((4.8, 7.7, 10.5), (5.2, 8.3, 14), 'air_c', UV), el((10.8, 7.7, 10.5), (11.2, 8.3, 14), 'air_c', UV),
         el((7.7, 4.8, 10.5), (8.3, 5.2, 14), 'air_c', UV), el((7.7, 10.8, 10.5), (8.3, 11.2, 14), 'air_c', UV)]
    for x, y in ((4.3, 4.3), (11, 4.3), (4.3, 11), (11, 11)): l.append(el((x, y, 14.7), (x + .7, y + .7, 15), 'air_s', UV))
    if sol:     # posé au sol : la face avant regarde le ciel (x, y, z) -> (x, 16 - z, y)
        for e in l:
            f, t_ = e['from'], e['to']
            e['from'] = [f[0], 16 - t_[2], f[1]]; e['to'] = [t_[0], 16 - f[2], t_[1]]
            fs = e['faces']; e['faces'] = {'up': fs.get('north'), 'down': fs.get('south'), 'north': fs.get('down'), 'south': fs.get('up'),
                                            'east': fs.get('east'), 'west': fs.get('west')}
            e['faces'] = {k: v for k, v in e['faces'].items() if v}
    return l
def plaque_el(nb, lignes, h=8, y0=4, nom='plaque'):
    TX[nom] = plaque(nb, lignes, 64, h * 4)
    return [el((0, y0, 15), (nb * 16, y0 + h, 16), {'*': 'airain_band', 'north': nom}, UV)]
tx = None
def vue(l, sc, ang, N, dx=0, dy=0):
    global tx
    tx = {k: np.array(v) for k, v in TX.items()}
    for e in l:
        e['from'] = [e['from'][0] + dx, e['from'][1] + dy, e['from'][2]]; e['to'] = [e['to'][0] + dx, e['to'][1] + dy, e['to'][2]]
        if 'rotation' in e: o = e['rotation']['origin']; e['rotation']['origin'] = [o[0] + dx, o[1] + dy, o[2]]
    return rendre(l, tx, {'vue': list(ang), 'scale': [sc] * 3}, N, lumineux=LUM)
if __name__ == '__main__':
    F = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 17)
    W = Image.new('RGBA', (1300, 960), (139, 139, 139, 255)); d = ImageDraw.Draw(W)
    items = [('A · Wall clock (1 block)', vue(mur(1, 1) + horloge_a(), .8, (8, 200), 300), (10, 10)),
             ('B · Facade clock (3 × 3)', vue(mur(3, 3) + horloge_b(), .3, (8, 200), 520, dx=-16, dy=-16), (330, 10)),
             ('C · Hanging station clock', vue(horloge_c(), .8, (14, 215), 300), (880, 10))]
    for n, im, (x, y) in items:
        W.alpha_composite(im, (x, y + 24)); d.text((x + 10, y), n, font=F, fill=(255, 255, 255))
    W.save('/tmp/horloges.png')
