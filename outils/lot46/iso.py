from PIL import Image, ImageDraw
from collections import Counter
R = [(58,32,16),(92,58,28),(128,84,40),(166,118,56),(200,153,81),(225,186,110),(243,214,148),(255,240,196)]
OUT = (52,26,14)
SS = 8

class Toile:
    """Dessin vectoriel sur une grille 16 unités, rendu en n px (16 ou 32) par vote majoritaire (pixels nets)."""
    def __init__(s, n): s.n = n; s.k = n * SS / 16; s.im = Image.new('RGBA', (n*SS, n*SS), (0,0,0,0)); s.d = ImageDraw.Draw(s.im)
    def poly(s, pts, col): s.d.polygon([(x*s.k, y*s.k) for x,y in pts], fill=col + (255,))
    def ellipse(s, x0,y0,x1,y1, col): s.d.ellipse([x0*s.k,y0*s.k,x1*s.k,y1*s.k], fill=col+(255,))
    def ligne(s, pts, col, w): s.d.line([(x*s.k,y*s.k) for x,y in pts], fill=col+(255,), width=max(1,int(w*s.k)))
    def rendu(s, contour=True):
        n = s.n; out = Image.new('RGBA', (n,n), (0,0,0,0)); po = out.load(); pi = s.im.load()
        for y in range(n):
            for x in range(n):
                c = Counter(pi[x*SS+i, y*SS+j] for i in range(SS) for j in range(SS))
                col, k = c.most_common(1)[0]
                if col[3] == 0 and k < SS*SS*0.62:          # bord : on garde la matière si elle couvre assez
                    col = [cc for cc in c.most_common() if cc[0][3] > 0][0][0]
                po[x,y] = col
        if contour: contourer(out)
        return out

def contourer(im, col=OUT):
    px = im.load(); w, h = im.size
    pts = [(x,y) for y in range(h) for x in range(w) if px[x,y][3] == 0 and any(
        0 <= x+dx < w and 0 <= y+dy < h and px[x+dx,y+dy][3] > 0 for dx,dy in ((1,0),(-1,0),(0,1),(0,-1)))]
    for p in pts: px[p] = col + (255,)
    # retire les contours isolés en pointe (un seul voisin de contour, aucun voisin de matière en diagonale utile)
    return im

def bloc(t, o, L, W, ln, wd, ht, ins, cols):
    f = lambda l,w,h: (o[0]+L[0]*l+W[0]*w, o[1]+L[1]*l+W[1]*w-h)
    b = [f(0,0,0), f(ln,0,0), f(ln,wd,0), f(0,wd,0)]
    u = [f(ins,ins,ht), f(ln-ins,ins,ht), f(ln-ins,wd-ins,ht), f(ins,wd-ins,ht)]
    t.poly([b[3], b[2], u[2], u[3]], cols[1])     # long côté
    t.poly([b[0], b[3], u[3], u[0]], cols[2])     # bout
    t.poly(u, cols[0])                             # dessus
    return f, b, u

OUT_C = (150,82,48)   # contour côté lumière
OUT_S = (70,24,18)    # contour côté ombre (rouge sombre : signature de l'airain)
def contour2(im):
    """Contour sélectif : clair en haut à gauche, sombre en bas à droite (comme Create)."""
    px = im.load(); w, h = im.size
    pts = []
    for y in range(h):
        for x in range(w):
            if px[x,y][3]: continue
            v = [(dx,dy) for dx,dy in ((1,0),(-1,0),(0,1),(0,-1)) if 0<=x+dx<w and 0<=y+dy<h and px[x+dx,y+dy][3] and px[x+dx,y+dy][:3] not in (OUT_C,OUT_S)]
            if v: pts.append((x,y,v))
    for x,y,v in pts:
        clair = any(dx>0 or dy>0 for dx,dy in v) and not any(dx<0 or dy<0 for dx,dy in v)
        px[x,y] = (OUT_C if clair else OUT_S) + (255,)
    return im
