# Lot 27 : ornements d'armure — motifs Impérial et Réfractaire (masques en gris, patron 64 × 32 des armures), matière airain
from PIL import Image
G = {1: 224, 2: 192, 3: 160, 4: 128, 5: 96, 6: 64}            # niveaux de la palette d'ornement (clair -> sombre)
def toile(): return Image.new('RGBA', (64, 32), (0, 0, 0, 0))
def px(im, x, y, n):
    if 0 <= x < 64 and 0 <= y < 32: im.putpixel((x, y), (G[n], G[n], G[n], 255))
def ligne(im, x0, x1, y, n):
    for x in range(x0, x1): px(im, x, y, n)
def col(im, x, y0, y1, n):
    for y in range(y0, y1): px(im, x, y, n)
# zones du patron (couche 1) : tête (0,0) 8³ ; buste (16,16) 8×12×4 ; bras (40,16) 4×12×4 ; jambe/botte (0,16) 4×12×4
def faces_tete():   # (x0, y0, largeur) des 4 faces latérales de la tête, rangée du bas en y 8..15
    return [(0, 8, 8), (8, 8, 8), (16, 8, 8), (24, 8, 8)]
def faces_membre(u):  # 4 faces latérales d'un membre 4×12×4 dont le dépliage commence en (u, 16)
    return [(u, 20, 4), (u + 4, 20, 4), (u + 8, 20, 4), (u + 12, 20, 4)]
def faces_buste():
    return [(16, 20, 4), (20, 20, 8), (28, 20, 4), (32, 20, 8)]
def rivets_bande(im, faces, y, pas=3):
    for x0, _, w in faces:
        ligne(im, x0, x0 + w, y, 3); ligne(im, x0, x0 + w, y + 1, 5)
        for x in range(x0 + 1, x0 + w, pas): px(im, x, y, 1)
def rouage(im, cx, cy):
    """Rouage de l'Empire, 5 × 5 : moyeu creux, couronne, quatre dents en croix et quatre en biais."""
    for dx, dy in ((-1, -1), (0, -1), (1, -1), (-1, 0), (1, 0), (-1, 1), (0, 1), (1, 1)): px(im, cx + dx, cy + dy, 2)
    px(im, cx - 1, cy - 1, 1); px(im, cx, cy - 1, 1)
    for dx, dy in ((0, -2), (0, 2), (-2, 0), (2, 0)): px(im, cx + dx, cy + dy, 3)
    for dx, dy in ((-2, -2), (2, -2), (-2, 2), (2, 2)): px(im, cx + dx, cy + dy, 5)
    px(im, cx, cy, 6)
def imperial():
    a = toile()
    # casque : bandeau riveté au front, rouage au-dessus des yeux, cimier en arête sur le dessus
    rivets_bande(a, faces_tete(), 9)
    px(a, 11, 8, 2); px(a, 12, 8, 1); px(a, 12, 7, 1)            # pointe au-dessus du front
    col(a, 12, 0, 8, 3); col(a, 11, 0, 8, 5)                     # arête du cimier (dessus)
    # plastron : rouage au cœur, bande rivetée à la taille, bretelles vers les épaules
    rouage(a, 24, 23)
    rivets_bande(a, faces_buste(), 29)
    col(a, 21, 20, 26, 3); col(a, 26, 20, 26, 3); px(a, 21, 20, 1); px(a, 26, 20, 1)
    col(a, 33, 20, 29, 4); col(a, 38, 20, 29, 4)                 # bretelles dans le dos
    # bras : frise de laurier à l'épaule (feuilles en quinconce), manchette rivetée
    for x0, y0, w in faces_membre(40):
        for x in range(x0, x0 + w):
            px(a, x, 21 + (x % 2), 2 if x % 2 else 4)
        ligne(a, x0, x0 + w, 20, 3)
    rivets_bande(a, faces_membre(40), 30)
    # bottes : revers riveté
    rivets_bande(a, faces_membre(0), 26)
    b = toile()
    # jambières : ceinture rivetée, genouillère (anneau) sur chaque jambe
    for x0, y0, w in faces_membre(0):
        ligne(b, x0, x0 + w, 23, 3); ligne(b, x0, x0 + w, 24, 5)
    for x in (5, 6): px(b, x, 23, 1)
    return a, b
def refractaire():
    a = toile()
    # casque : rune au front (losange ouvert) posée sur le bandeau, traînées runiques sur les tempes et la nuque
    for dx, dy in ((0, -1), (-1, 0), (1, 0), (0, 1)): px(a, 12 + dx, 9 + dy, 2)
    px(a, 12, 9, 6)
    for x0 in (0, 16, 24):
        px(a, x0 + 2, 9, 3); px(a, x0 + 3, 10, 4); px(a, x0 + 4, 11, 5)
    # plastron : deux courants runiques qui partent des épaules, se croisent au cœur et coulent vers la taille
    for i in range(7):
        px(a, 20 + i // 2 + 1, 20 + i, 2 if i % 3 else 1); px(a, 27 - i // 2 - 1, 20 + i, 2 if i % 3 else 1)
    for dx, dy in ((0, -1), (-1, 0), (1, 0), (0, 1)): px(a, 24 + dx, 27 + dy, 3)
    col(a, 24, 28, 32, 4); px(a, 24, 31, 5)
    for y in range(21, 31, 3): px(a, 34, y, 3); px(a, 37, y + 1, 3)   # dos : glyphes en échelle
    # bras : spirale qui s'enroule (une marque décalée d'une face à l'autre), glyphe au poignet
    for k, (x0, y0, w) in enumerate(faces_membre(40)):
        for i in range(3): px(a, x0 + (k + i) % w, 21 + k * 2 + i, 2 + i % 2)
        px(a, x0 + 1, 30, 3); px(a, x0 + 2, 30, 4)
    # bottes : rune à la cheville
    for k, (x0, y0, w) in enumerate(faces_membre(0)):
        px(a, x0 + 1, 28, 2); px(a, x0 + 2, 29, 3); px(a, x0 + 1, 30, 4)
    b = toile()
    # jambières : canaux runiques qui descendent le long des cuisses, nœud à la ceinture
    for x0, y0, w in faces_membre(0):
        for y in range(20, 30): px(b, x0 + 1 + (y // 3) % 2, y, 3 if y % 4 else 2)
    for dx, dy in ((0, -1), (-1, 0), (1, 0), (0, 1)): px(b, 24 + dx, 29 + dy, 2)
    return a, b
# matières : airain (doré, patine rouge) et améthyste (vanilla)
AIRAIN = ['f8dc96', 'eec06a', 'd99a48', 'c07a34', 'a35c2a', '844222', '632d1a', '421c12']
# découpe : on ne garde que les pixels couverts par le casque/l'armure vanilla (comme les masques d'origine)
def caler(masque, couche):
    ref = Image.open('/tmp/mcmeta/assets/minecraft/textures/models/armor/iron_layer_%d.png' % couche).convert('RGBA')
    m = masque.copy()
    for y in range(32):
        for x in range(64):
            if ref.getpixel((x, y))[3] == 0: m.putpixel((x, y), (0, 0, 0, 0))
    return m
def palette_vanilla(n):
    p = Image.open('/tmp/mcmeta/assets/minecraft/textures/trims/color_palettes/%s.png' % n).convert('RGBA')
    return ['%02x%02x%02x' % p.getpixel((i, 0))[:3] for i in range(8)]
def teinter(masque, pal):
    """Gris -> couleur de la palette (224 = 1re teinte … 0 = 8e), comme le jeu."""
    out = Image.new('RGBA', masque.size, (0, 0, 0, 0)); p = masque.load(); q = out.load()
    for y in range(masque.size[1]):
        for x in range(masque.size[0]):
            c = p[x, y]
            if c[3] < 10: continue
            i = min(7, max(0, round((224 - c[0]) / 32)))
            h = pal[i]; q[x, y] = (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)
    return out
