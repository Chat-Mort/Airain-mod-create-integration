# 1.81 : icônes des hauts faits (police bitmap airain:hauts_faits, 8 × 8 par glyphe)
# Lumière en haut à gauche comme partout dans le pack. Écrit le png de la police et un aperçu agrandi.
import sys
from PIL import Image

PAL = {
    'W': (255, 255, 255), 'S': (206, 210, 222), 's': (128, 134, 150), 'k': (74, 78, 92),     # acier
    'G': (226, 178, 98), 'g': (150, 102, 48), 'Y': (250, 222, 150),                            # airain
    'H': (122, 70, 38), 'h': (82, 46, 26),                                                    # cuir de poignée
    'R': (206, 66, 48), 'r': (130, 34, 30), 'P': (255, 140, 110),                              # cramoisi
    'B': (236, 228, 208), 'b': (166, 156, 134), 'K': (30, 22, 22),                             # os
}

ICONES = {
    # épées croisées : créatures vaincues
    'victimes': [
        ".......W",
        "......WS",
        ".....SSs",
        "..G.SSs.",
        "...GSs..",
        "...hGG..",
        "..H..G..",
        ".G......",
    ],
    # crâne aux yeux cramoisis : boss abattus
    'boss': [
        "..BBBB..",
        ".BBBBBB.",
        "BBBBBBBb",
        "BKRBBKRb",
        "BKKBBKKb",
        ".BBBbBb.",
        "..BbBb..",
        "..b.b...",
    ],
    # pioche : blocs extraits
    'blocs': [
        "..SSSs..",
        ".S..ksS.",
        "....HkSs",
        "...H..Ss",
        "..H....s",
        ".H......",
        "h.......",
        "........",
    ],
    # écrou d'acier (comme l'armure du HUD) : dégâts amortis
    'amortis': [
        "..SSSS..",
        ".SSSSSs.",
        "SSSkkSss",
        "SSk..kss",
        "SSk..kss",
        "SSSkksss",
        ".sssssk.",
        "..skkk..",
    ],
    # bouclier d'airain à champ cramoisi : coups parés
    'pares': [
        "YGGGGGGg",
        "GPRRRRrg",
        "GRRYGRrg",
        "GRRGgRrg",
        "GRRRRRrg",
        ".GRRRrg.",
        "..GRrg..",
        "...gg...",
    ],
    # engrenage cramoisi (vie du HUD) : boss affrontés en armure
    'affrontes': [
        "..P..R..",
        ".PRRRRr.",
        "PRR..Rrr",
        ".R....r.",
        ".R....r.",
        "RRr..rrr",
        ".Rrrrrr.",
        "..r..r..",
    ],
    # couronne brisée : régicide
    'regicide': [
        "........",
        "Y..Y....",
        "GY.GY..G",
        "GGGGG.YG",
        "GRGGG.GG",
        "GGGGg.RG",
        "ggggg.gg",
        "......gg",
    ],
}
ORDRE = ['victimes', 'boss', 'blocs', 'amortis', 'pares', 'affrontes', 'regicide']

def dessiner():
    img = Image.new('RGBA', (8 * len(ORDRE), 8), (0, 0, 0, 0))
    for i, nom in enumerate(ORDRE):
        for y, ligne in enumerate(ICONES[nom]):
            assert len(ligne) == 8, (nom, y)
            for x, c in enumerate(ligne):
                if c != '.':
                    img.putpixel((i * 8 + x, y), PAL[c] + (255,))
    return img

if __name__ == '__main__':
    img = dessiner()
    img.save(sys.argv[1])
    if len(sys.argv) > 2:
        fond = Image.new('RGBA', (img.width * 2 + 16, 24), (24, 18, 30, 255))
        fond.alpha_composite(img.resize((img.width * 2, 16), Image.NEAREST), (8, 4))
        fond.resize((fond.width * 6, fond.height * 6), Image.NEAREST).save(sys.argv[2])
