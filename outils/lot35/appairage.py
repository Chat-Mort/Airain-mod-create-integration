# Maquette : repère d'appairage. Chaque curseur du pupitre a une couleur et un numéro ; le récepteur ou la lampe
# liés portent une petite pastille émaillée de la même couleur, avec le même numéro (vide = non appairé).
from PIL import Image, ImageDraw, ImageFont
F = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
f, g, p = ImageFont.truetype(F, 26), ImageFont.truetype(F, 18), ImageFont.truetype(F, 15)
COUL = [(214, 60, 50), (230, 170, 40), (60, 140, 220), (80, 170, 90)]
im = Image.new("RGB", (1100, 560), (178, 206, 232)); d = ImageDraw.Draw(im)
d.text((30, 20), "Repère d'appairage : même couleur, même numéro", font=f, fill=(30, 30, 40))
# pupitre vu de dessus
d.rounded_rectangle((40, 90, 470, 420), 14, fill=(150, 88, 52), outline=(90, 52, 30), width=4)
d.text((60, 100), "Pupitre", font=g, fill=(250, 235, 210))
for i, c in enumerate(COUL):
    x = 90 + i * 100
    d.rectangle((x - 6, 150, x + 6, 380), fill=(50, 44, 40))
    y = 200 + i * 40
    d.rounded_rectangle((x - 26, y, x + 26, y + 34), 6, fill=c, outline=(40, 30, 25), width=3)
    d.ellipse((x - 16, 388, x + 16, 412), fill=(240, 236, 226), outline=c, width=4)
    d.text((x - 6, 390), str(i + 1), font=g, fill=(30, 30, 40))
# récepteurs et lampes
def recepteur(x, y, i, nom):
    d.rounded_rectangle((x, y, x + 120, y + 120), 8, fill=(186, 110, 64), outline=(110, 62, 36), width=4)
    for k in range(3): d.line((x + 20, y + 30 + k * 25, x + 100, y + 30 + k * 25), fill=(120, 70, 40), width=5)
    if i is None:
        d.ellipse((x + 82, y - 14, x + 130, y + 34), fill=(200, 196, 188), outline=(90, 90, 90), width=3)
    else:
        d.ellipse((x + 82, y - 14, x + 130, y + 34), fill=COUL[i], outline=(40, 30, 25), width=3)
        d.text((x + 99, y - 2), str(i + 1), font=g, fill=(255, 255, 255))
    d.text((x, y + 130), nom, font=p, fill=(30, 30, 40))
recepteur(560, 120, 0, "Récepteur : pompe")
recepteur(740, 120, 2, "Récepteur : portail")
recepteur(920, 120, None, "Non appairé")
# lampe-voyant
for x, i, nom in ((600, 1, "Voyant : chaudière"), (800, 3, "Voyant : réservoir")):
    d.ellipse((x, 330, x + 90, 420), fill=COUL[i], outline=(60, 40, 30), width=6)
    d.ellipse((x + 62, 316, x + 104, 358), fill=(240, 236, 226), outline=COUL[i], width=4)
    d.text((x + 76, 326), str(i + 1), font=g, fill=(30, 30, 40))
    d.text((x - 10, 430), nom, font=p, fill=(30, 30, 40))
d.text((40, 480), "La pastille est peinte sur le bloc (visible de loin) ; elle se vide quand on libère le curseur.", font=p, fill=(30, 30, 40))
d.text((40, 505), "Tenir le pupitre en main : les blocs appairés à chaque curseur brillent de sa couleur à travers les murs.", font=p, fill=(30, 30, 40))
im.save("/mnt/project-files/modpack/maquettes/appairage_repere.png")
