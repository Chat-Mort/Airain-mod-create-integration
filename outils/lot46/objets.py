# Lot 46 : essai de textures de matériaux (16 et 32 px), dessin vectoriel rendu en pixels nets par vote majoritaire.
import sys, math; sys.path.insert(0,'/tmp/tex')
from iso import *
C = {'dessus':(255,220,136),'cote':(218,142,58),'bout':(158,74,38),'arete':(255,250,224),'grave':(214,150,70),'ombre':(160,62,36),
     'bois':(120,74,44),'boisC':(160,104,60),'boisS':(86,50,30),'fil':(236,180,90),'filC':(255,232,160),'filS':(176,108,50)}

def finir(t, n, ombre_min=3):
    im=t.rendu(contour=False); px=im.load(); N=im.size[0]
    for x in range(N):
        col=[px[x,y][:3] for y in range(N)]
        for y in range(1,N):
            if col[y] in (C['cote'],C['bout']) and col[y-1]==C['dessus']: px[x,y-1]=C['arete']+(255,)
        ys=[y for y in range(N) if col[y]==C['cote']]
        if ys and len(ys)>=ombre_min*(n//16): px[x,max(ys)]=C['ombre']+(255,)
    return contour2(im)

def lingot(n):
    t=Toile(n); f,b,u=bloc(t,(2,11),(1,-0.5),(1,0.5),9,4,3,0,(C['dessus'],C['cote'],C['bout']))
    cx,cy=f(4.5,2,3); r=0.9; t.poly([(cx-r*2,cy),(cx,cy-r),(cx+r*2,cy),(cx,cy+r)],C['grave'])
    return finir(t,n)

def pepite(n):
    t=Toile(n)
    bloc(t,(4,11),(1,-0.5),(1,0.5),4,3,3,0,(C['dessus'],C['cote'],C['bout']))
    bloc(t,(8.5,10.5),(1,-0.5),(1,0.5),2,2,2,0,(C['dessus'],C['cote'],C['bout']))
    return finir(t,n,ombre_min=2)

def plaque(n):
    t=Toile(n); f,b,u=bloc(t,(1,9.5),(1,-0.5),(1,0.5),8,6,1.2,0,(C['dessus'],C['cote'],C['bout']))
    # rainures creusées (relief en creux de l'airain) parallèles à la longueur
    for w in (2,4):
        a,bb=f(1,w,1.2),f(7,w,1.2); t.ligne([a,bb],C['grave'],0.5)
    # quatre rivets aux coins
    for l,w in ((0.8,0.8),(7.2,0.8),(0.8,5.2),(7.2,5.2)):
        x,y=f(l,w,1.2); t.ellipse(x-0.45,y-0.35,x+0.45,y+0.35,C['arete'])
    return finir(t,n,ombre_min=1)

def bobine(n, fil, filC, filS, pas):
    """Bobine couchée vue de 3/4 : flasques de bois, fil d'airain enroulé entre elles."""
    t=Toile(n); ax=(1,-0.5); c0=(4.6,10.6); L=6.0; R=4.4; r=3.2
    def pts(c,rr,a0=0,a1=2*math.pi,m=32):
        out=[]
        for i in range(m+1):
            a=a0+(a1-a0)*i/m; x=math.cos(a)*rr*0.6; y=math.sin(a)*rr
            out.append((c[0]+x, c[1]+y-0.5*x))
        return out
    at=lambda k:(c0[0]+ax[0]*k,c0[1]+ax[1]*k)
    t.poly(pts(at(L),R),C['boisS'])                       # flasque arrière
    k=L
    while k>=0:                                            # corps du fil (balayage)
        t.poly(pts(at(k),r),filS if k>L-0.6 else fil); k-=0.25
    k=0.5
    while k<L-0.3:                                         # spires : demi-anneaux visibles, en clair
        t.ligne(pts(at(k),r,-math.pi/2,math.pi/2,12),filC,0.35); k+=pas
    t.poly(pts(at(0),R),C['bois']); t.poly(pts(at(-0.15),R-0.8),C['boisC'])
    t.poly(pts(at(-0.2),1.0),C['boisS'])
    return contour2(t.rendu(contour=False))

def fil(n): return bobine(n,C['fil'],C['filC'],C['filS'],0.9)
def cable(n): return bobine(n,(178,104,54),(232,170,92),(110,56,30),1.6)

OBJ={'airain_ingot':lingot,'airain_nugget':pepite,'airain_sheet':plaque,'airain_wire':fil,'airain_cable':cable}
