import sys; sys.path.insert(0,'/home/user/rendu'); sys.path.insert(0,'/home/user/sv/outils/lot30')
from iso import textures, forme
from lire_nbt import vers_json
from PIL import Image, ImageDraw, ImageFont
import numpy as np
def dessus(nbt, out, ymax, T=24, notes=()):
    d = vers_json(nbt); SX, SY, SZ = d["size"]
    B = {tuple(map(int, k.split(","))): v for k, v in d["blocks"].items() if v.split("[")[0] not in ("minecraft:air","minecraft:structure_void")}
    can = Image.new("RGB", (SX*T, SZ*T), (200,200,200))
    for x in range(SX):
        for z in range(SZ):
            for y in range(min(ymax, SY-1), -1, -1):
                s = B.get((x,y,z))
                if s is None: continue
                h,_ = textures(s.split("[")[0]); a = (h*255).astype(np.uint8)
                im = Image.fromarray(a).resize((T,T), Image.NEAREST).convert("RGB")
                sh = 0.55 + 0.45 * min(1, y / 8)
                im = Image.eval(im, lambda c: int(c*sh))
                can.paste(im, (x*T, z*T)); break
    dr = ImageDraw.Draw(can); fo = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 17)
    for (x, z, t, n) in notes:
        px, py = x*T+T//2, z*T+T//2
        dr.ellipse((px-13,py-13,px+13,py+13), fill=(255,250,235), outline=(30,20,10), width=3)
        dr.text((px, py), str(n), fill=(30,20,10), font=fo, anchor="mm")
    can.save(out)
