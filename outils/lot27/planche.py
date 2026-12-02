import sys; sys.path.insert(0, '/home/claude/travail/lot27')
from figure import *
from PIL import ImageDraw, ImageFont
for n in ('iron', 'diamond', 'netherite'):
    for k in (1, 2): TX['%s%d' % (n, k)] = Image.open(V + 'models/armor/%s_layer_%d.png' % (n, k)).convert('RGBA')
for n in ('sacred', 'runic'):
    for k in (1, 2): TX['%s%d' % (n, k)] = Image.open(A + '%s_layer_%d.png' % (n, k)).convert('RGBA')
TX['imperial'] = Image.open(A + 'imperial.png').convert('RGBA'); TX['arcane'] = Image.open(A + 'arcane.png').convert('RGBA')
TX['echo'] = Image.open(A + 'echo_headpieces.png').convert('RGBA')
def dec(l, dy=-9):
    for e in l:
        e['from'][1] += dy; e['to'][1] += dy
        if 'rotation' in e: e['rotation']['origin'][1] += dy
    return l
def armure(n):
    if n in ('iron', 'diamond', 'netherite', 'sacred'): return couches(n + '1', n + '2')
    if n == 'runic':
        l = couches('runic1', 'runic2', casque=False)
        from geo import vers_bloc
        l += [dict(e) for e in vers_bloc(cubes_methode('armure/CoiffesGeo.java', 'tiare'), 'echo', 64, 96, base_y=24)] if 'tiare' in open('/home/claude/airain-mod-create-integration/src/main/java/fr/chatmort/airain/armure/CoiffesGeo.java').read() else []
        return l
    if n == 'imperial': return modele3d('ImperialeGeo.java', 'imperial')
    if n == 'arcane':
        l = modele3d('ArcaniqueGeo.java', 'arcane', casque_pieces=False)
        from geo import vers_bloc
        l += vers_bloc(cubes_methode('armure/CoiffesGeo.java', 'nimbe'), 'echo', 64, 96, base_y=24)
        return l
def figure(n, motif, mat, ang=(10, 200), N=260, sc=.42):
    casque = n not in ('runic', 'arcane')
    return vue(dec(corps() + armure(n) + ornement(motif, mat, casque)), ang, N, sc)
if __name__ == '__main__':
    F = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 17); f2 = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 13)
    AR = ['iron', 'diamond', 'netherite', 'sacred', 'imperial', 'runic', 'arcane']
    NOM = {'iron': 'Iron', 'diamond': 'Diamond', 'netherite': 'Netherite', 'sacred': 'Sacred', 'imperial': 'Imperial', 'runic': 'Runic', 'arcane': 'Arcane'}
    W = Image.new('RGBA', (7 * 230 + 20, 1260), (139, 139, 139, 255)); d = ImageDraw.Draw(W)
    y = 8
    for motif, mat, autre, titre in (('imperial', 'airain', 'amethyst', 'Imperial pattern · airain'), ('refractaire', 'amethyst', 'airain', 'Refractory pattern · amethyst')):
        d.text((10, y), titre + '  (front, then back)', font=F, fill=(255, 255, 255)); y += 24
        for i, n in enumerate(AR):
            W.alpha_composite(figure(n, motif, mat), (i * 230 - 10, y)); d.text((i * 230 + 90, y + 250), NOM[n], font=f2, fill=(240, 240, 240))
        y += 268
        for i, n in enumerate(AR):
            W.alpha_composite(figure(n, motif, mat, (10, 20)), (i * 230 - 10, y))
        y += 270
    W.save('/home/claude/travail/lot27/armor_trims.png'); print('ok')
