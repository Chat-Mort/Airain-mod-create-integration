# Déco industrielle : textures en gris acier (tôle brossée, rivets), ardoise du pack, airain, émail crème
import sys; sys.path.insert(0, '/home/claude/travail/lot12')
from px import hx, neuf
from PIL import Image
B_ = '/home/claude/airain-mod-create-integration/src/main/resources/assets/airain/textures/block/'
def vrai(n): return Image.open(B_ + n + '.png').convert('RGBA').crop((0, 0, 16, 16))
AC = [hx('c9ced3'), hx('aab0b6'), hx('8f969d'), hx('767d85'), hx('5c636b'), hx('42484f')]   # acier, du reflet à l'ombre
A = dict(h=hx('fff4cf'), c=hx('f3d694'), b=hx('e1ba6e'), m=hx('c99b52'), s=hx('a8763c'), d=hx('704425'))
def t_acier():
    """Tôle brossée : fond uni, quelques longues stries claires ou sombres (comme le fil du noyer, sans bruit)."""
    im = neuf(); p = im.load()
    S = ["2222222222222222", "2222111111122222", "2222222222222222", "2222222222222222", "2222222233333322", "2222222222222222",
         "1111122222222222", "2222222222222222", "2222222222222222", "2222223333332222", "2222222222222222", "2222222222111111",
         "2222222222222222", "2223333222222222", "2222222222222222", "2222222222222222"]
    for y in range(16):
        for x in range(16): p[x, y] = AC[int(S[y][x])]
    return im
def t_plaque():
    """Tôle rivetée : chanfrein d'un texel (clair en haut à gauche), quatre rivets aux coins."""
    im = t_acier(); p = im.load()
    for i in range(16):
        p[i, 0] = AC[0]; p[0, i] = AC[0]; p[i, 15] = AC[4]; p[15, i] = AC[4]
    for (x, y) in ((2, 2), (12, 2), (2, 12), (12, 12)):
        p[x, y] = AC[0]; p[x + 1, y] = AC[1]; p[x, y + 1] = AC[1]; p[x + 1, y + 1] = AC[4]
    return im
def t_rainure():
    """Panneau du pupitre : tôle sombre avec une glissière verticale au milieu (0 à 15 crans)."""
    im = neuf(); p = im.load()
    for y in range(16):
        for x in range(16): p[x, y] = AC[4] if (x + y * 3) % 7 else AC[5]
    for y in range(1, 15):
        p[7, y] = hx('1b1e22'); p[8, y] = hx('1b1e22'); p[6, y] = AC[5]; p[9, y] = AC[3]
    for y in range(2, 15, 2): p[11, y] = A['s']; p[12, y] = A['s'] if y % 4 == 2 else AC[4]   # graduations
    return im
def t_email():
    im = neuf(); p = im.load()
    for y in range(16):
        for x in range(16): p[x, y] = hx('efe6cf') if (x * 5 + y) % 9 else hx('e2d6b8')
    for i in range(16): p[i, 0] = A['s']; p[i, 15] = A['d']; p[0, i] = A['s']; p[15, i] = A['d']
    for x in range(4, 12): p[x, 7] = hx('3a3a44')                                        # inscription
    for x in range(5, 11): p[x, 9] = hx('6a6a74')
    return im
def t_perfore():
    """Panneau à outils : tôle perforée, trous tous les 4 texels."""
    im = t_acier(); p = im.load()
    for y in range(2, 16, 4):
        for x in range(2, 16, 4): p[x, y] = hx('202328'); p[x + 1, y] = AC[4]
    return im
def t_bois():
    # même noyer que le mobilier (texture installée dans le mod)
    return vrai('furniture_wood')
def t_voyant(c):
    im = neuf(); p = im.load(); col = hx(c)
    for y in range(16):
        for x in range(16): p[x, y] = col
    p[4, 4] = hx('ffffff'); p[5, 4] = hx('ffffff')
    return im
def t_jauge():
    """Cadran émaillé crème, graduations, aiguille noire, lunette d'airain."""
    im = neuf(); p = im.load()
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** .5
            p[x, y] = A['c'] if d > 7 else A['s'] if d > 6 else hx('efe6cf')
    for (x, y) in ((3, 9), (4, 5), (7, 3), (11, 5), (12, 9)): p[x, y] = hx('3a3a44')
    for (x, y) in ((7, 8), (8, 7), (9, 6), (10, 5)): p[x, y] = hx('1b1b20')
    p[7, 8] = hx('8e1f1c')
    return im
def t_cuivre():
    return Image.new('RGBA', (16, 16), hx('c9773a'))
TEX = dict(acier=t_acier(), plaque=t_plaque(), rainure=t_rainure(), email=t_email(), perfore=t_perfore(), bois=t_bois(),
           air=vrai('airain_block'), bande=vrai('airain_band'), ardoise=vrai('slate'), cadran=t_jauge(),
           rouge=t_voyant('d8362c'), vert=t_voyant('48c04a'), eteint=t_voyant('4a2a26'), cuivre=t_cuivre(), manche=t_voyant('8e1f1c'), noir=t_voyant('202328'), ombre=t_voyant('3a3f46'))
